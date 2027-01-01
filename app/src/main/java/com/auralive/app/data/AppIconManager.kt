package com.auralive.app.data

import android.content.Context
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class CachedAppIcon(
    val slotKey: String,
    val file: File,
    val mediaType: String,
    val etag: String,
    val size: Long,
    val sourceUrl: String
)

private data class RemoteAppIconEntry(
    val slotKey: String,
    val mediaType: String,
    val size: Long,
    val etag: String,
    val url: String
)

/**
 * Progressively downloads app UI icons from Cloudflare R2 (`app_icon/` via `/app-icons`)
 * into private, hidden internal app storage (`filesDir/.aura_sys_icons`) with `.nomedia`
 * and opaque `.dat` filenames. Already-installed icons load 100% locally without
 * re-fetching from Cloudflare unless updated (etag/size change).
 */
object AppIconManager {

    private const val TAG = "AppIconManager"
    private const val DIR_NAME = ".aura_sys_icons"
    private const val MANIFEST_NAME = ".manifest.json"

    private val syncMutex = Mutex()
    private val iconsBySlot = ConcurrentHashMap<String, CachedAppIcon>()

    @Volatile
    private var diskLoaded = false

    @Volatile
    private var lastSyncedAtMs = 0L

    var iconRevision by mutableIntStateOf(0)
        private set

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private fun iconStorageDir(context: Context): File {
        val dir = File(context.applicationContext.filesDir, DIR_NAME)
        if (!dir.exists()) {
            dir.mkdirs()
        }
        val nomedia = File(dir, ".nomedia")
        if (!nomedia.exists()) {
            runCatching { nomedia.createNewFile() }
        }
        return dir
    }

    private fun normalizeSlotKey(raw: String): String {
        return raw.trim()
            .lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
    }

    private fun opaqueFileName(slotKey: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(slotKey.toByteArray(Charsets.UTF_8))
        val hex = digest.take(10).joinToString("") { "%02x".format(it) }
        return "ic_$hex.dat"
    }

    /** Loads already-installed local icons from private app storage into memory immediately. */
    suspend fun initFromDisk(context: Context) {
        if (diskLoaded) return
        withContext(Dispatchers.IO) {
            if (diskLoaded) return@withContext
            val dir = iconStorageDir(context)
            val manifestFile = File(dir, MANIFEST_NAME)
            if (manifestFile.exists()) {
                runCatching {
                    val arr = JSONArray(manifestFile.readText(Charsets.UTF_8))
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val slot = normalizeSlotKey(obj.optString("slotKey"))
                        val fileName = obj.optString("fileName").trim()
                        val mediaType = obj.optString("mediaType", "image").lowercase()
                        if (slot.isBlank() || fileName.isBlank()) continue
                        val file = File(dir, fileName)
                        if (file.exists() && file.length() > 0L) {
                            iconsBySlot[slot] = CachedAppIcon(
                                slotKey = slot,
                                file = file,
                                mediaType = mediaType,
                                etag = obj.optString("etag"),
                                size = obj.optLong("size", file.length()),
                                sourceUrl = obj.optString("sourceUrl")
                            )
                        }
                    }
                }
            }
            diskLoaded = true
            if (iconsBySlot.isNotEmpty()) {
                withContext(Dispatchers.Main) { iconRevision++ }
            }
        }
    }

    private fun persistManifest(dir: File) {
        runCatching {
            val arr = JSONArray()
            iconsBySlot.values
                .sortedBy { it.slotKey }
                .forEach { entry ->
                    arr.put(
                        JSONObject().apply {
                            put("slotKey", entry.slotKey)
                            put("fileName", entry.file.name)
                            put("mediaType", entry.mediaType)
                            put("etag", entry.etag)
                            put("size", entry.size)
                            put("sourceUrl", entry.sourceUrl)
                        }
                    )
                }
            val target = File(dir, MANIFEST_NAME)
            val tmp = File(dir, "$MANIFEST_NAME.tmp")
            tmp.writeText(arr.toString(), Charsets.UTF_8)
            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
                tmp.delete()
            }
        }
    }

    /**
     * Checks Cloudflare `/app-icons` once in background and slowly installs only new or modified
     * icons into private internal app storage so they never need to be re-fetched on future opens.
     */
    suspend fun syncInBackground(
        context: Context,
        workerUrl: String = CloudflareR2Uploader.DEFAULT_WORKER_URL,
        forceRefresh: Boolean = false
    ) {
        initFromDisk(context)
        val now = System.currentTimeMillis()
        if (!forceRefresh && lastSyncedAtMs > 0L && (now - lastSyncedAtMs) < 60_000L) {
            return
        }
        withContext(Dispatchers.IO) {
            syncMutex.withLock {
                val curNow = System.currentTimeMillis()
                if (!forceRefresh && lastSyncedAtMs > 0L && (curNow - lastSyncedAtMs) < 60_000L) {
                    return@withLock
                }
                val endpoint = workerUrl.trim().trimEnd('/') + "/app-icons"
                val remoteItems = fetchManifest(endpoint) ?: return@withLock
                lastSyncedAtMs = System.currentTimeMillis()

                val dir = iconStorageDir(context)
                val remoteSlots = remoteItems.map { it.slotKey }.toSet()

                // Remove icons deleted from R2
                var manifestDirty = false
                val removedKeys = iconsBySlot.keys.filter { it !in remoteSlots }
                for (rk in removedKeys) {
                    val removed = iconsBySlot.remove(rk)
                    if (removed != null) {
                        runCatching { removed.file.delete() }
                        manifestDirty = true
                    }
                }
                if (manifestDirty) {
                    persistManifest(dir)
                    withContext(Dispatchers.Main) { iconRevision++ }
                }

                // Download missing or updated icons gently without starving UI/voice
                var downloadedSinceRefresh = 0
                for (item in remoteItems) {
                    val existing = iconsBySlot[item.slotKey]
                    val upToDate = existing != null &&
                        existing.file.exists() &&
                        existing.file.length() > 0L &&
                        existing.sourceUrl == item.url &&
                        (item.etag.isBlank() || existing.etag == item.etag) &&
                        (item.size <= 0L || existing.size == item.size)
                    if (upToDate) continue

                    val savedFile = downloadToHiddenStorage(dir, item)
                    if (savedFile != null) {
                        iconsBySlot[item.slotKey] = CachedAppIcon(
                            slotKey = item.slotKey,
                            file = savedFile,
                            mediaType = item.mediaType,
                            etag = item.etag,
                            size = item.size.takeIf { it > 0L } ?: savedFile.length(),
                            sourceUrl = item.url
                        )
                        downloadedSinceRefresh++
                        if (downloadedSinceRefresh >= 3) {
                            persistManifest(dir)
                            withContext(Dispatchers.Main) { iconRevision++ }
                            downloadedSinceRefresh = 0
                        }
                        delay(35L)
                    }
                }
                if (downloadedSinceRefresh > 0) {
                    persistManifest(dir)
                    withContext(Dispatchers.Main) { iconRevision++ }
                }
            }
        }
    }

    private fun fetchManifest(endpoint: String): List<RemoteAppIconEntry>? {
        return try {
            val req = Request.Builder().url(endpoint).get().build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val body = resp.body?.string().orEmpty()
                if (body.isBlank()) return null
                val json = JSONObject(body)
                if (!json.optBoolean("ok", false)) return null
                val arr = json.optJSONArray("items") ?: return emptyList()
                buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val slot = normalizeSlotKey(o.optString("slotKey"))
                        val url = o.optString("url").trim()
                        if (slot.isBlank() || url.isBlank()) continue
                        add(
                            RemoteAppIconEntry(
                                slotKey = slot,
                                mediaType = o.optString("mediaType", "image").lowercase(),
                                size = o.optLong("size", 0L),
                                etag = o.optString("etag"),
                                url = url
                            )
                        )
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "fetchManifest failed: ${e.message}")
            null
        }
    }

    private fun downloadToHiddenStorage(dir: File, item: RemoteAppIconEntry): File? {
        val target = File(dir, opaqueFileName(item.slotKey))
        val tmp = File(dir, "${target.name}.tmp")
        return try {
            val req = Request.Builder().url(item.url).get().build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val stream = resp.body?.byteStream() ?: return null
                FileOutputStream(tmp).use { out ->
                    stream.copyTo(out)
                    out.fd.sync()
                }
            }
            if (!tmp.exists() || tmp.length() == 0L) {
                runCatching { tmp.delete() }
                return null
            }
            if (target.exists()) target.delete()
            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
                tmp.delete()
            }
            target
        } catch (e: Exception) {
            runCatching { tmp.delete() }
            Log.w(TAG, "download icon failed (${item.slotKey}): ${e.message}")
            null
        }
    }

    fun resolve(slotKey: String, aliases: List<String> = emptyList()): CachedAppIcon? {
        val primary = normalizeSlotKey(slotKey)
        iconsBySlot[primary]?.takeIf { it.file.exists() && it.file.length() > 0L }?.let { return it }
        for (alias in aliases) {
            val norm = normalizeSlotKey(alias)
            iconsBySlot[norm]?.takeIf { it.file.exists() && it.file.length() > 0L }?.let { return it }
        }
        return null
    }
}
