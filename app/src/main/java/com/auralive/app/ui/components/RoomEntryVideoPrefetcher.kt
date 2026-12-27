package com.auralive.app.ui.components

import android.content.Context
import android.net.Uri
import android.util.Log
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * Persistent, size-capped media cache backed by `filesDir` subfolders:
 * - `aura_gift_video` (max 120 MB): MP4 / WebM / MOV / M4V / MKV gift & entry videos
 * - `aura_svga`       (max 40 MB):  SVGA frames / gifts / entries / pattis
 * - `aura_chat_bgs`   (max 30 MB):  SVG / WebP / PNG chat bubbles, backgrounds, images
 *
 * Uses atomic temp-file writes, LRU eviction via `lastModified()`, and a single IO scope.
 */
object RoomEntryVideoPrefetcher {
    private const val TAG = "AuraMediaCache"

    private const val DIR_GIFT_VIDEO = "aura_gift_video"
    private const val DIR_SVGA = "aura_svga"
    private const val DIR_CHAT_BGS = "aura_chat_bgs"
    private const val LEGACY_CACHE_DIR = "entry_videos"

    private const val CAP_GIFT_VIDEO_BYTES = 120L * 1024L * 1024L
    private const val CAP_SVGA_BYTES = 40L * 1024L * 1024L
    private const val CAP_CHAT_BGS_BYTES = 30L * 1024L * 1024L
    private const val TMP_STALE_MS = 60L * 60L * 1000L
    private const val TOUCH_THROTTLE_MS = 60L * 1000L

    private data class CacheBucket(val dirName: String, val maxBytes: Long)

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val inFlight = ConcurrentHashMap<String, CompletableDeferred<File?>>()
    private val cacheLock = Any()
    private val legacyCleaned = AtomicBoolean(false)

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .followRedirects(true)
            .followSslRedirects(true)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .build()
    }

    private fun appContextOf(context: Context): Context =
        context.applicationContext ?: context

    private fun extensionFor(url: String): String {
        val rawPath = try {
            Uri.parse(url).lastPathSegment.orEmpty()
        } catch (_: Exception) {
            ""
        }
        val cleanPath = rawPath
            .substringBefore('?')
            .substringBefore('#')
            .lowercase()
        val ext = cleanPath.substringAfterLast('.', "")
        return when (ext) {
            "mp4", "webm", "mov", "m4v", "mkv",
            "svga", "svg", "png", "webp", "jpg", "jpeg", "gif", "json" -> ext
            else -> "mp4"
        }
    }

    private fun bucketFor(url: String): CacheBucket {
        return when (extensionFor(url)) {
            "mp4", "webm", "mov", "m4v", "mkv" -> CacheBucket(DIR_GIFT_VIDEO, CAP_GIFT_VIDEO_BYTES)
            "svga" -> CacheBucket(DIR_SVGA, CAP_SVGA_BYTES)
            else -> CacheBucket(DIR_CHAT_BGS, CAP_CHAT_BGS_BYTES)
        }
    }

    private fun fileNameFor(url: String): String {
        val ext = extensionFor(url)
        return "entry_${url.trim().hashCode()}.$ext"
    }

    private fun saveAtomic(tempFile: File, targetFile: File): Boolean {
        if (!tempFile.exists() || tempFile.length() <= 0L) {
            tempFile.delete()
            return false
        }
        if (targetFile.exists() && !targetFile.delete()) {
            Log.w(TAG, "Could not remove old target before overwrite: ${targetFile.absolutePath}")
        }
        if (tempFile.renameTo(targetFile)) {
            return targetFile.exists() && targetFile.length() > 0L
        }
        return try {
            tempFile.inputStream().use { input ->
                targetFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            tempFile.delete()
            targetFile.exists() && targetFile.length() > 0L
        } catch (t: Throwable) {
            Log.e(TAG, "saveAtomic fallback copy failed for ${targetFile.absolutePath}: ${t.message}")
            tempFile.delete()
            targetFile.delete()
            false
        }
    }

    private fun touchLru(file: File) {
        val now = System.currentTimeMillis()
        if (now - file.lastModified() > TOUCH_THROTTLE_MS) {
            runCatching { file.setLastModified(now) }
        }
    }

    private fun enforceDirCap(dir: File, maxBytes: Long) {
        synchronized(cacheLock) {
            val now = System.currentTimeMillis()
            val children = dir.listFiles()?.toList().orEmpty()
            val active = mutableListOf<File>()
            var totalBytes = 0L

            for (file in children) {
                if (!file.isFile) continue
                if (file.name.endsWith(".tmp")) {
                    if (now - file.lastModified() > TMP_STALE_MS) {
                        file.delete()
                    }
                    continue
                }
                val len = file.length()
                if (len <= 0L) {
                    file.delete()
                    continue
                }
                active.add(file)
                totalBytes += len
            }

            if (totalBytes <= maxBytes) return

            val targetBytes = (maxBytes * 85L) / 100L
            active.sortBy { it.lastModified() }
            for (oldest in active) {
                if (totalBytes <= targetBytes) break
                val size = oldest.length()
                if (oldest.delete()) {
                    totalBytes -= size
                }
            }
            Log.d(TAG, "Evicted ${dir.name} to ${totalBytes / (1024 * 1024)} MB (cap=${maxBytes / (1024 * 1024)} MB)")
        }
    }

    private fun cleanupLegacyCacheOnce(appContext: Context) {
        if (!legacyCleaned.compareAndSet(false, true)) return
        scope.launch {
            runCatching {
                val legacyDir = File(appContext.cacheDir, LEGACY_CACHE_DIR)
                if (legacyDir.exists() && legacyDir.isDirectory) {
                    legacyDir.listFiles()?.forEach { it.delete() }
                    legacyDir.delete()
                }
            }
        }
    }

    private fun targetFileFor(appContext: Context, cleanUrl: String): Pair<CacheBucket, File> {
        val bucket = bucketFor(cleanUrl)
        val dir = File(appContext.filesDir, bucket.dirName).apply { mkdirs() }
        return bucket to File(dir, fileNameFor(cleanUrl))
    }

    private fun downloadToCache(appContext: Context, clean: String): File? {
        cachedFile(appContext, clean)?.let { return it }
        cleanupLegacyCacheOnce(appContext)

        val owner = CompletableDeferred<File?>()
        val existing = inFlight.putIfAbsent(clean, owner)
        if (existing != null) {
            return runCatching {
                kotlinx.coroutines.runBlocking { existing.await() }
            }.getOrNull()
        }

        val (bucket, finalFile) = targetFileFor(appContext, clean)
        val dir = finalFile.parentFile ?: File(appContext.filesDir, bucket.dirName).apply { mkdirs() }
        val tmp = File(dir, "dl_${clean.hashCode()}_${System.nanoTime()}.tmp")

        var result: File? = null
        try {
            val req = Request.Builder().url(clean).get().build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    Log.w(TAG, "HTTP ${resp.code} while caching url=$clean")
                    return null
                }
                val body = resp.body ?: run {
                    Log.w(TAG, "Empty response body for url=$clean")
                    return null
                }
                tmp.outputStream().use { out ->
                    body.byteStream().use { inp -> inp.copyTo(out) }
                }
                val savedOk = synchronized(cacheLock) { saveAtomic(tmp, finalFile) }
                if (savedOk) {
                    touchLru(finalFile)
                    enforceDirCap(dir, bucket.maxBytes)
                    Log.d(TAG, "Cached [${bucket.dirName}] ${finalFile.length()} bytes: ${finalFile.name}")
                    result = finalFile
                } else {
                    Log.w(TAG, "saveAtomic returned false for url=$clean")
                }
            }
        } catch (t: Throwable) {
            Log.e(TAG, "Failed caching url=$clean: ${t.message}")
            tmp.delete()
        } finally {
            inFlight.remove(clean, owner)
            owner.complete(result)
        }
        return result
    }

    fun prefetch(context: Context, url: String?) {
        val clean = url?.trim().orEmpty()
        if (!clean.startsWith("http://", true) && !clean.startsWith("https://", true)) return
        val appContext = appContextOf(context)
        if (cachedFile(appContext, clean) != null) return
        if (inFlight.containsKey(clean)) return

        scope.launch {
            downloadToCache(appContext, clean)
        }
    }

    suspend fun downloadNow(context: Context, url: String?): String? {
        val clean = url?.trim().orEmpty()
        if (!clean.startsWith("http://", true) && !clean.startsWith("https://", true)) return null
        val appContext = appContextOf(context)
        return cachedFile(appContext, clean)?.absolutePath
            ?: kotlinx.coroutines.withContext(Dispatchers.IO) {
                downloadToCache(appContext, clean)?.absolutePath
            }
    }

    fun cachedPath(context: Context, url: String?): String? {
        val clean = url?.trim().orEmpty()
        if (clean.isEmpty()) return null
        return cachedFile(appContextOf(context), clean)?.absolutePath
    }

    private fun cachedFile(context: Context, url: String): File? {
        val appContext = appContextOf(context)
        return try {
            val clean = url.trim()
            val (bucket, primaryFile) = targetFileFor(appContext, clean)
            if (primaryFile.exists() && primaryFile.length() > 0L) {
                touchLru(primaryFile)
                return primaryFile
            }
            // Fallback check for legacy cacheDir/entry_videos; promote into capped filesDir bucket
            val legacyFile = File(File(appContext.cacheDir, LEGACY_CACHE_DIR), fileNameFor(clean))
            if (legacyFile.exists() && legacyFile.length() > 0L) {
                val moved = synchronized(cacheLock) { saveAtomic(legacyFile, primaryFile) }
                if (moved) {
                    touchLru(primaryFile)
                    enforceDirCap(primaryFile.parentFile!!, bucket.maxBytes)
                    return primaryFile
                }
                return legacyFile
            }
            null
        } catch (_: Exception) {
            null
        }
    }
}
