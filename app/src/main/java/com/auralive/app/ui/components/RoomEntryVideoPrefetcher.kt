package com.auralive.app.ui.components

import android.content.Context
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Downloads equipped entry media (MP4 or SVGA) into app cache ahead of time so
 * the entry starts immediately when the user joins a room.
 */
object RoomEntryVideoPrefetcher {
    private const val TAG = "RoomEntryVideo"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val client = OkHttpClient.Builder()
        .followRedirects(true)
        .followSslRedirects(true)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()
    private val inFlight = ConcurrentHashMap<String, Boolean>()

    private fun appContextOf(context: Context): Context = context.applicationContext ?: context

    private fun fileNameFor(url: String): String {
        val cleanPath = url.trim().substringBefore('?').substringBefore('#').lowercase()
        val ext = when {
            cleanPath.endsWith(".mp4") -> "mp4"
            cleanPath.endsWith(".m4v") -> "m4v"
            cleanPath.endsWith(".webm") -> "webm"
            cleanPath.endsWith(".svga") -> "svga"
            cleanPath.endsWith(".svg") -> "svg"
            cleanPath.endsWith(".json") -> "json"
            cleanPath.endsWith(".webp") -> "webp"
            cleanPath.endsWith(".gif") -> "gif"
            else -> "media"
        }
        return "entry_${url.trim().hashCode()}.$ext"
    }

    private fun saveAtomic(tempFile: File, targetFile: File): Boolean {
        if (targetFile.exists()) targetFile.delete()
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
        } catch (e: Exception) {
            Log.e(TAG, "saveAtomic copy fallback failed for ${targetFile.absolutePath}", e)
            tempFile.delete()
            false
        }
    }

    private fun downloadToCache(appContext: Context, clean: String): File? {
        cachedFile(appContext, clean)?.let { return it }
        val request = Request.Builder()
            .url(clean)
            .header("User-Agent", "Mozilla/5.0 (Linux; Android) AuraLive/1.0")
            .get()
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful || response.body == null) {
                Log.e(TAG, "Entry media download failed HTTP ${response.code}: $clean")
                return null
            }
            val dir = File(appContext.cacheDir, "entry_videos").apply { mkdirs() }
            val tmp = File(dir, "dl_${clean.hashCode()}_${System.nanoTime()}.tmp")
            return try {
                tmp.outputStream().use { out ->
                    response.body!!.byteStream().copyTo(out)
                }
                val finalFile = File(dir, fileNameFor(clean))
                if (saveAtomic(tmp, finalFile)) {
                    Log.d(
                        TAG,
                        "Entry media cached: HTTP ${response.code}, size=${finalFile.length()} bytes, " +
                            "contentType=${response.header("Content-Type")}, path=${finalFile.absolutePath}, url=$clean"
                    )
                    finalFile
                } else {
                    Log.e(TAG, "Failed to save entry media atomically (HTTP ${response.code}) for $clean")
                    null
                }
            } catch (e: Exception) {
                tmp.delete()
                throw e
            }
        }
    }

    fun prefetch(context: Context, url: String) {
        val appContext = appContextOf(context)
        val clean = url.trim()
        if (!clean.startsWith("http://", true) && !clean.startsWith("https://", true)) return
        if (inFlight.putIfAbsent(clean, true) != null) return
        scope.launch {
            try {
                val cached = cachedFile(appContext, clean)
                if (cached != null && cached.length() > 0L) {
                    Log.d(TAG, "Entry media already cached: ${cached.absolutePath}")
                    return@launch
                }
                downloadToCache(appContext, clean)
            } catch (e: Exception) {
                Log.e(TAG, "Entry media prefetch error for $clean", e)
            } finally {
                inFlight.remove(clean)
            }
        }
    }

    /** Downloads immediately on the calling (IO) thread and returns the local path, or null on failure. */
    fun downloadNow(context: Context, url: String): String? {
        val appContext = appContextOf(context)
        val clean = url.trim()
        if (!clean.startsWith("http://", true) && !clean.startsWith("https://", true)) return null
        return try {
            downloadToCache(appContext, clean)?.absolutePath
        } catch (e: Exception) {
            Log.e(TAG, "downloadNow failed for $clean", e)
            null
        }
    }

    /** Returns a local file path if the media has already been downloaded. */
    suspend fun cachedPath(context: Context, url: String): String? = withContext(Dispatchers.IO) {
        val appContext = appContextOf(context)
        val clean = url.trim()
        if (clean.isBlank()) return@withContext null
        val file = cachedFile(appContext, clean)
        if (file != null && file.length() > 0L) file.absolutePath else null
    }

    private fun cachedFile(context: Context, url: String): File? {
        val appContext = appContextOf(context)
        return try {
            val file = File(File(appContext.cacheDir, "entry_videos"), fileNameFor(url))
            if (file.exists() && file.length() > 0L) file else null
        } catch (_: Exception) {
            null
        }
    }
}
