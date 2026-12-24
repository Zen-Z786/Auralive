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
 * Downloads equipped entry videos into app cache ahead of time so the entry
 * plays immediately when the user joins a room.
 */
object RoomEntryVideoPrefetcher {
    private const val TAG = "RoomEntryVideo"
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .build()
    private val inFlight = ConcurrentHashMap<String, Boolean>()

    fun prefetch(context: Context, url: String) {
        val clean = url.trim()
        if (!clean.startsWith("http://", true) && !clean.startsWith("https://", true)) return
        if (inFlight.putIfAbsent(clean, true) != null) return
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val cached = cachedFile(context, clean)
                if (cached != null && cached.length() > 0L) {
                    Log.d(TAG, "Entry video already cached: ${cached.absolutePath}")
                    return@launch
                }
                val request = Request.Builder().url(clean).get().build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful || response.body == null) {
                        Log.e(TAG, "Entry video download failed HTTP ${response.code}: $clean")
                        return@launch
                    }
                    val dir = File(context.cacheDir, "entry_videos").apply { mkdirs() }
                    val tmp = File(dir, "dl_${clean.hashCode()}.mp4")
                    tmp.outputStream().use { out ->
                        response.body!!.byteStream().copyTo(out)
                    }
                    val finalFile = File(dir, "entry_${clean.hashCode()}.mp4")
                    if (finalFile.exists()) finalFile.delete()
                    tmp.renameTo(finalFile)
                    Log.d(TAG, "Entry video cached: ${finalFile.absolutePath} (${finalFile.length()} bytes)")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Entry video prefetch error for $clean", e)
            } finally {
                inFlight.remove(clean)
            }
        }
    }

    /** Returns a local file path if the video has already been downloaded. */
    suspend fun cachedPath(context: Context, url: String): String? = withContext(Dispatchers.IO) {
        val clean = url.trim()
        if (clean.isBlank()) return@withContext null
        val file = cachedFile(context, clean)
        if (file != null && file.length() > 0L) file.absolutePath else null
    }

    private fun cachedFile(context: Context, url: String): File? {
        return try {
            val file = File(File(context.cacheDir, "entry_videos"), "entry_${url.trim().hashCode()}.mp4")
            if (file.exists() && file.length() > 0L) file else null
        } catch (_: Exception) {
            null
        }
    }
}
