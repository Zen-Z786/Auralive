package com.auralive.app.ui.components

import android.content.Context
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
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
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()
    private val inFlight = ConcurrentHashMap<String, Boolean>()

    private fun fileNameFor(url: String): String = "entry_${url.trim().hashCode()}.media"

    fun prefetch(context: Context, url: String) {
        val clean = url.trim()
        if (!clean.startsWith("http://", true) && !clean.startsWith("https://", true)) return
        if (inFlight.putIfAbsent(clean, true) != null) return
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val cached = cachedFile(context, clean)
                if (cached != null && cached.length() > 0L) {
                    Log.d(TAG, "Entry media already cached: ${cached.absolutePath}")
                    return@launch
                }
                val request = Request.Builder()
                    .url(clean)
                    .header("User-Agent", "Mozilla/5.0 (Linux; Android) AuraLive/1.0")
                    .get()
                    .build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful || response.body == null) {
                        Log.e(TAG, "Entry media download failed HTTP ${response.code}: $clean")
                        return@launch
                    }
                    val dir = File(context.cacheDir, "entry_videos").apply { mkdirs() }
                    val tmp = File(dir, "dl_${clean.hashCode()}.media")
                    tmp.outputStream().use { out ->
                        response.body!!.byteStream().copyTo(out)
                    }
                    val finalFile = File(dir, fileNameFor(clean))
                    if (finalFile.exists()) finalFile.delete()
                    tmp.renameTo(finalFile)
                    Log.d(TAG, "Entry media cached: ${finalFile.absolutePath} (${finalFile.length()} bytes)")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Entry media prefetch error for $clean", e)
            } finally {
                inFlight.remove(clean)
            }
        }
    }

    /** Downloads immediately on the calling (IO) thread and returns the local path, or null on failure. */
    fun downloadNow(context: Context, url: String): String? {
        val clean = url.trim()
        if (!clean.startsWith("http://", true) && !clean.startsWith("https://", true)) return null
        return try {
            cachedFile(context, clean)?.let { return it.absolutePath }
            val request = Request.Builder()
                .url(clean)
                .header("User-Agent", "Mozilla/5.0 (Linux; Android) AuraLive/1.0")
                .get()
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful || response.body == null) {
                    Log.e(TAG, "downloadNow HTTP ${response.code} for $clean")
                    return null
                }
                val dir = File(context.cacheDir, "entry_videos").apply { mkdirs() }
                val tmp = File(dir, "dl_${clean.hashCode()}.media")
                tmp.outputStream().use { out -> response.body!!.byteStream().copyTo(out) }
                val finalFile = File(dir, fileNameFor(clean))
                if (finalFile.exists()) finalFile.delete()
                tmp.renameTo(finalFile)
                Log.d(TAG, "downloadNow saved ${finalFile.length()} bytes -> ${finalFile.absolutePath}")
                finalFile.absolutePath
            }
        } catch (e: Exception) {
            Log.e(TAG, "downloadNow failed for $clean", e)
            null
        }
    }

    /** Returns a local file path if the media has already been downloaded. */
    suspend fun cachedPath(context: Context, url: String): String? = withContext(Dispatchers.IO) {
        val clean = url.trim()
        if (clean.isBlank()) return@withContext null
        val file = cachedFile(context, clean)
        if (file != null && file.length() > 0L) file.absolutePath else null
    }

    private fun cachedFile(context: Context, url: String): File? {
        return try {
            val file = File(File(context.cacheDir, "entry_videos"), fileNameFor(url))
            if (file.exists() && file.length() > 0L) file else null
        } catch (_: Exception) {
            null
        }
    }
}
