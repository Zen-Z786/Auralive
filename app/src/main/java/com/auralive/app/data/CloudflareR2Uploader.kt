package com.auralive.app.data

import android.content.Context
import android.net.Uri
import com.auralive.app.utils.MomentImageHelper
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class R2UploadResult(
    val urlOrPath: String,
    val uploadedToR2: Boolean,
    val r2Key: String,
    val byteSize: Int,
    val message: String? = null
)

data class RoomWallpaper(
    val key: String,
    val name: String,
    val url: String,
    val mediaType: String = "image",
    val size: Long = 0L,
    val fileName: String = "",
    val priceDiamonds: Int = 0,
    val isPaid: Boolean = false
) {
    val isVideo: Boolean
        get() = mediaType.equals("video", ignoreCase = true) ||
            CloudflareR2Uploader.isVideoWallpaperUrl(url)

    val itemId: String
        get() = key.ifBlank { url }
}

data class R2CatalogItem(
    val id: String,
    val key: String,
    val name: String,
    val category: String,
    val priceDiamonds: Int,
    val url: String,
    val mediaType: String,
    val isHidden: Boolean
)

data class R2CatalogResult(
    val publicItems: List<R2CatalogItem>,
    val hiddenItems: List<R2CatalogItem>
)

data class R2VipAsset(
    val id: String,
    val key: String,
    val name: String,
    val slot: String,
    val vipLevel: Int,
    val mediaType: String,
    val url: String
)

data class R2LevelAsset(
    val id: String,
    val key: String,
    val name: String,
    val slot: String,
    val minLevel: Int,
    val mediaType: String,
    val url: String
)

data class R2FamilyAsset(
    val id: String,
    val key: String,
    val name: String,
    val slot: String,
    val minLevel: Int,
    val tag: String = "",
    val mediaType: String,
    val url: String
)

object CloudflareR2Uploader {

    const val DEFAULT_WORKER_URL = "https://auralive-upload.dangerking0d.workers.dev"

    fun isVideoWallpaperUrl(rawUrl: String?): Boolean {
        val clean = rawUrl?.trim()?.substringBefore('?')?.substringBefore('#')?.lowercase().orEmpty()
        return clean.endsWith(".mp4") ||
            clean.endsWith(".webm") ||
            clean.endsWith(".mov") ||
            clean.endsWith(".m4v")
    }

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    fun sanitizeFolderSegment(raw: String, fallback: String): String {
        val clean = raw.trim()
            .lowercase()
            .replace(Regex("\\s+"), "_")
            .replace(Regex("[^a-z0-9_-]"), "")
            .take(36)
        return clean.ifBlank { fallback }
    }

    /**
     * Builds per-user folder path inside R2 `auralive-media` bucket:
     * users/{uid}_{userName}/{folder}/{folder}_{timestamp}.webp
     */
    fun buildObjectKey(uid: String, userName: String, folder: String): String {
        val safeUid = sanitizeFolderSegment(uid, "1001")
        val safeName = sanitizeFolderSegment(userName, "user")
        val safeFolder = sanitizeFolderSegment(folder, "photos")
        return "users/${safeUid}_${safeName}/$safeFolder/${safeFolder}_${System.currentTimeMillis()}.webp"
    }

    suspend fun uploadImageUri(
        context: Context,
        uri: Uri,
        uid: String,
        userName: String,
        folder: String,
        workerUrl: String = DEFAULT_WORKER_URL
    ): R2UploadResult? = withContext(Dispatchers.IO) {
        val isAvatar = folder.equals("avatar", ignoreCase = true) || folder.equals("avatars", ignoreCase = true)
        val webpBytes = if (isAvatar) {
            MomentImageHelper.compressAvatarToWebpBytes(context, uri)
        } else {
            MomentImageHelper.compressPhotoToWebpBytes(context, uri)
        } ?: return@withContext null

        val r2Key = buildObjectKey(uid = uid, userName = userName, folder = folder)
        val localFallbackPath = MomentImageHelper.persistWebpBytesToFile(
            context = context,
            bytes = webpBytes,
            subDir = folder,
            filePrefix = "${sanitizeFolderSegment(uid, "1001")}_$folder"
        )

        val cleanEndpoint = workerUrl.trim().trimEnd('/') + "/upload"
        return@withContext try {
            val fileBody = webpBytes.toRequestBody("image/webp".toMediaType())
            val multipart = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("file", r2Key.substringAfterLast('/'), fileBody)
                .addFormDataPart("name", r2Key)
                .addFormDataPart("uid", uid.ifBlank { "1001" })
                .addFormDataPart("userName", userName.ifBlank { "user" })
                .addFormDataPart("folder", folder)
                .build()

            val request = Request.Builder()
                .url(cleanEndpoint)
                .post(multipart)
                .build()

            httpClient.newCall(request).execute().use { resp ->
                val rawBody = resp.body?.string().orEmpty()
                if (resp.isSuccessful) {
                    val json = JSONObject(rawBody)
                    val remoteUrl = json.optString("url")
                    if (remoteUrl.startsWith("http://") || remoteUrl.startsWith("https://")) {
                        return@withContext R2UploadResult(
                            urlOrPath = remoteUrl,
                            uploadedToR2 = true,
                            r2Key = r2Key,
                            byteSize = webpBytes.size
                        )
                    }
                }
                R2UploadResult(
                    urlOrPath = localFallbackPath ?: return@withContext null,
                    uploadedToR2 = false,
                    r2Key = r2Key,
                    byteSize = webpBytes.size,
                    message = runtimeStr(
                        "Cloud upload pending (R2 Worker ${resp.code}); saved locally as WebP",
                        "क्लाउड अपलोड लंबित (R2 ${resp.code}); फ़ोटो लोकल WebP में सेव हुई"
                    )
                )
            }
        } catch (_: Exception) {
            localFallbackPath?.let {
                R2UploadResult(
                    urlOrPath = it,
                    uploadedToR2 = false,
                    r2Key = r2Key,
                    byteSize = webpBytes.size,
                    message = runtimeStr(
                        "R2 server unreachable; saved locally as WebP",
                        "R2 सर्वर उपलब्ध नहीं है; फ़ोटो लोकल WebP में सेव हुई"
                    )
                )
            }
        }
    }

    fun isValidWallpaperAsset(urlOrKey: String): Boolean {
        val clean = urlOrKey.trim().lowercase()
        if (clean.isEmpty()) return true
        val forbiddenFolders = listOf(
            "chat_bubble", "chat_buble", "bubble/", "bubbles/",
            "frames/", "frame/", "entry/", "entries/",
            "gift_patti", "patti/", "gifts/", "gift/", "vip/"
        )
        if (forbiddenFolders.any { clean.contains(it) }) return false
        return clean.startsWith("wallpapers/") || clean.contains("/wallpapers/")
    }

    private const val CACHE_TTL_MS = 60_000L
    private const val DATA_CACHE_DIR = "aura_data"
    private const val DATA_CACHE_CAP_BYTES = 5L * 1024L * 1024L
    private const val DATA_TMP_STALE_MS = 60L * 60L * 1000L

    private data class CachedHttpResult<out T : Any>(
        val value: T,
        val etag: String?,
        val fetchedAtMs: Long
    )

    private val responseCache = ConcurrentHashMap<String, CachedHttpResult<Any>>()
    private val inFlightRequests = ConcurrentHashMap<String, CompletableDeferred<Any?>>()
    private val diskLock = Any()

    @Volatile
    private var dataCacheDir: File? = null

    fun initDiskCache(context: Context) {
        if (dataCacheDir != null) return
        val appContext = context.applicationContext ?: context
        dataCacheDir = File(appContext.filesDir, DATA_CACHE_DIR).apply { mkdirs() }
    }

    private fun diskFileFor(endpoint: String): File? {
        val dir = dataCacheDir ?: return null
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "cache_${endpoint.hashCode()}.json")
    }

    private fun enforceDataCacheCap(dir: File) {
        synchronized(diskLock) {
            val now = System.currentTimeMillis()
            val children = dir.listFiles()?.toList().orEmpty()
            val active = mutableListOf<File>()
            var totalBytes = 0L

            for (file in children) {
                if (!file.isFile) continue
                if (file.name.endsWith(".tmp")) {
                    if (now - file.lastModified() > DATA_TMP_STALE_MS) file.delete()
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
            if (totalBytes <= DATA_CACHE_CAP_BYTES) return

            val targetBytes = (DATA_CACHE_CAP_BYTES * 80L) / 100L
            active.sortBy { it.lastModified() }
            for (oldest in active) {
                if (totalBytes <= targetBytes) break
                val size = oldest.length()
                if (oldest.delete()) totalBytes -= size
            }
        }
    }

    private fun <T : Any> readDiskCache(
        endpoint: String,
        parser: (JSONObject) -> T?
    ): CachedHttpResult<T>? {
        val file = diskFileFor(endpoint) ?: return null
        if (!file.exists() || file.length() <= 0L) return null
        return try {
            val wrapper = JSONObject(file.readText(Charsets.UTF_8))
            val rawBody = wrapper.optString("body")
            if (rawBody.isBlank()) return null
            val parsed = parser(JSONObject(rawBody)) ?: return null
            val etag = wrapper.optString("etag").ifBlank { null }
            val fetchedAt = wrapper.optLong("fetchedAt", file.lastModified())
            runCatching { file.setLastModified(System.currentTimeMillis()) }
            CachedHttpResult(value = parsed, etag = etag, fetchedAtMs = fetchedAt)
        } catch (_: Throwable) {
            runCatching { file.delete() }
            null
        }
    }

    private fun writeDiskCache(endpoint: String, rawJson: String, etag: String?, fetchedAtMs: Long) {
        val target = diskFileFor(endpoint) ?: return
        val dir = target.parentFile ?: return
        val wrapper = JSONObject().apply {
            put("etag", etag.orEmpty())
            put("fetchedAt", fetchedAtMs)
            put("body", rawJson)
        }
        val tmp = File(dir, "tmp_${endpoint.hashCode()}_${System.nanoTime()}.tmp")
        try {
            tmp.writeText(wrapper.toString(), Charsets.UTF_8)
            synchronized(diskLock) {
                if (target.exists()) target.delete()
                if (!tmp.renameTo(target)) {
                    tmp.copyTo(target, overwrite = true)
                    tmp.delete()
                }
            }
            enforceDataCacheCap(dir)
        } catch (_: Throwable) {
            tmp.delete()
        }
    }

    @Suppress("UNCHECKED_CAST")
    private suspend fun <T : Any> fetchCachedJson(
        endpoint: String,
        forceRefresh: Boolean,
        fallback: T?,
        parser: (JSONObject) -> T?
    ): T? = withContext(Dispatchers.IO) {
        val memCache = responseCache[endpoint] as? CachedHttpResult<T>
        val diskCache = if (memCache == null) readDiskCache(endpoint, parser)?.also {
            responseCache.putIfAbsent(endpoint, it)
        } else null
        val existingCache = memCache ?: diskCache
        val now = System.currentTimeMillis()
        if (!forceRefresh && memCache != null && (now - memCache.fetchedAtMs) < CACHE_TTL_MS) {
            return@withContext memCache.value
        }

        val mine = CompletableDeferred<Any?>()
        val existingFlight = inFlightRequests.putIfAbsent(endpoint, mine)
        if (existingFlight != null) {
            return@withContext (existingFlight.await() as? T) ?: existingCache?.value ?: fallback
        }

        try {
            val reqBuilder = Request.Builder().url(endpoint).get()
            if (!existingCache?.etag.isNullOrBlank()) {
                reqBuilder.header("If-None-Match", existingCache!!.etag!!)
            }
            val parsed: T? = httpClient.newCall(reqBuilder.build()).execute().use { resp ->
                when {
                    resp.code == 304 && existingCache != null -> {
                        val updatedAt = System.currentTimeMillis()
                        responseCache[endpoint] = existingCache.copy(fetchedAtMs = updatedAt)
                        existingCache.value
                    }
                    resp.isSuccessful -> {
                        val raw = resp.body?.string().orEmpty()
                        val data = parser(JSONObject(raw))
                        if (data != null) {
                            val newEtag = resp.header("ETag") ?: existingCache?.etag
                            val fetchedAt = System.currentTimeMillis()
                            responseCache[endpoint] = CachedHttpResult(
                                value = data,
                                etag = newEtag,
                                fetchedAtMs = fetchedAt
                            )
                            writeDiskCache(endpoint, raw, newEtag, fetchedAt)
                        }
                        data ?: existingCache?.value
                    }
                    else -> existingCache?.value
                }
            }
            val result = parsed ?: fallback
            mine.complete(result)
            result
        } catch (_: Exception) {
            val result = existingCache?.value ?: fallback
            mine.complete(result)
            result
        } finally {
            inFlightRequests.remove(endpoint, mine)
        }
    }

    suspend fun fetchRoomWallpapers(
        workerUrl: String = DEFAULT_WORKER_URL,
        forceRefresh: Boolean = false
    ): List<RoomWallpaper> {
        val cleanEndpoint = workerUrl.trim().trimEnd('/') + "/wallpapers"
        return fetchCachedJson(
            endpoint = cleanEndpoint,
            forceRefresh = forceRefresh,
            fallback = emptyList<RoomWallpaper>()
        ) { json ->
            val arr = json.optJSONArray("wallpapers") ?: return@fetchCachedJson emptyList()
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val key = o.optString("key")
                    val url = o.optString("url")
                    if (url.isNotBlank() && isValidWallpaperAsset(key.ifBlank { url })) {
                        val typeRaw = o.optString("mediaType", "")
                            .ifBlank { if (isVideoWallpaperUrl(url)) "video" else "image" }
                        val price = o.optInt("priceDiamonds", 0)
                        add(
                            RoomWallpaper(
                                key = key,
                                name = o.optString("name", "Wallpaper ${i + 1}"),
                                url = url,
                                mediaType = typeRaw,
                                size = o.optLong("size", 0L),
                                fileName = o.optString("fileName"),
                                priceDiamonds = price,
                                isPaid = o.optBoolean("isPaid", typeRaw == "video" || price > 0)
                            )
                        )
                    }
                }
            }
        } ?: emptyList()
    }

    private fun parseEmojiCatalogJson(json: JSONObject): List<RoomEmoji> {
        val arr = json.optJSONArray("emojis") ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val url = o.optString("url").trim()
                if (url.isBlank()) continue
                val typeRaw = o.optString("mediaType").lowercase()
                add(
                    RoomEmoji(
                        id = o.optString("id").ifBlank { o.optString("key") },
                        name = o.optString("name").ifBlank { "Emoji ${i + 1}" },
                        mediaType = resolveEmojiMediaType(typeRaw, url),
                        url = url
                    )
                )
            }
        }
    }

    private fun parseR2CatalogJson(json: JSONObject): R2CatalogResult {
        fun parseArray(key: String, forceHidden: Boolean): List<R2CatalogItem> {
            val arr = json.optJSONArray(key) ?: return emptyList()
            return buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id").trim()
                    val url = o.optString("url").trim()
                    if (id.isNotBlank() && url.isNotBlank()) {
                        add(
                            R2CatalogItem(
                                id = id,
                                key = o.optString("key"),
                                name = o.optString("name", "Item"),
                                category = o.optString("category"),
                                priceDiamonds = o.optInt("priceDiamonds", 100),
                                url = url,
                                mediaType = o.optString("mediaType", "image"),
                                isHidden = forceHidden || o.optBoolean("hidden", false)
                            )
                        )
                    }
                }
            }
        }
        return R2CatalogResult(
            publicItems = parseArray("items", forceHidden = false),
            hiddenItems = parseArray("hiddenItems", forceHidden = true)
        )
    }

    suspend fun readCachedEmojiCatalog(
        context: Context,
        workerUrl: String = DEFAULT_WORKER_URL
    ): List<RoomEmoji> = withContext(Dispatchers.IO) {
        initDiskCache(context)
        val cleanEndpoint = workerUrl.trim().trimEnd('/') + "/emojis"
        readDiskCache(cleanEndpoint, ::parseEmojiCatalogJson)?.value ?: emptyList()
    }

    suspend fun readCachedR2Catalog(
        context: Context,
        workerUrl: String = DEFAULT_WORKER_URL
    ): R2CatalogResult? = withContext(Dispatchers.IO) {
        initDiskCache(context)
        val cleanEndpoint = workerUrl.trim().trimEnd('/') + "/catalog"
        readDiskCache(cleanEndpoint, ::parseR2CatalogJson)?.value
    }

    suspend fun fetchEmojiCatalog(
        workerUrl: String = DEFAULT_WORKER_URL,
        forceRefresh: Boolean = false
    ): List<RoomEmoji> {
        val cleanEndpoint = workerUrl.trim().trimEnd('/') + "/emojis"
        return fetchCachedJson(
            endpoint = cleanEndpoint,
            forceRefresh = forceRefresh,
            fallback = emptyList<RoomEmoji>(),
            parser = ::parseEmojiCatalogJson
        ) ?: emptyList()
    }

    suspend fun fetchR2Catalog(
        workerUrl: String = DEFAULT_WORKER_URL,
        forceRefresh: Boolean = false
    ): R2CatalogResult? {
        val cleanEndpoint = workerUrl.trim().trimEnd('/') + "/catalog"
        return fetchCachedJson(
            endpoint = cleanEndpoint,
            forceRefresh = forceRefresh,
            fallback = null,
            parser = ::parseR2CatalogJson
        )
    }

    private fun parseVipCatalogJson(json: JSONObject): List<R2VipAsset> {
        val arr = json.optJSONArray("items") ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val url = o.optString("url").trim()
                val slot = o.optString("slot").trim().lowercase()
                val vipLevel = o.optInt("vipLevel", 0)
                if (url.isBlank() || slot.isBlank() || vipLevel !in 1..7) continue
                add(
                    R2VipAsset(
                        id = o.optString("id").ifBlank { "r2_vip_${vipLevel}_$slot" },
                        key = o.optString("key"),
                        name = o.optString("name").ifBlank { "VIP $vipLevel $slot" },
                        slot = slot,
                        vipLevel = vipLevel,
                        mediaType = o.optString("mediaType", "image").lowercase(),
                        url = url
                    )
                )
            }
        }
    }

    suspend fun readCachedVipCatalog(
        context: Context,
        workerUrl: String = DEFAULT_WORKER_URL
    ): List<R2VipAsset> = withContext(Dispatchers.IO) {
        initDiskCache(context)
        val cleanEndpoint = workerUrl.trim().trimEnd('/') + "/vip"
        readDiskCache(cleanEndpoint, ::parseVipCatalogJson)?.value ?: emptyList()
    }

    suspend fun fetchVipCatalog(
        workerUrl: String = DEFAULT_WORKER_URL,
        forceRefresh: Boolean = false
    ): List<R2VipAsset> {
        val cleanEndpoint = workerUrl.trim().trimEnd('/') + "/vip"
        return fetchCachedJson(
            endpoint = cleanEndpoint,
            forceRefresh = forceRefresh,
            fallback = emptyList<R2VipAsset>(),
            parser = ::parseVipCatalogJson
        ) ?: emptyList()
    }

    private fun parseLevelCatalogJson(json: JSONObject): List<R2LevelAsset> {
        val arr = json.optJSONArray("items") ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val url = o.optString("url").trim()
                val slot = o.optString("slot").trim().lowercase()
                val minLevel = o.optInt("minLevel", -1)
                if (url.isBlank() || slot.isBlank() || minLevel !in 0..200) continue
                add(
                    R2LevelAsset(
                        id = o.optString("id").ifBlank { "r2_level_${slot}_$minLevel" },
                        key = o.optString("key"),
                        name = o.optString("name").ifBlank { "Lv.$minLevel $slot" },
                        slot = slot,
                        minLevel = minLevel,
                        mediaType = o.optString("mediaType", "image").lowercase(),
                        url = url
                    )
                )
            }
        }
    }

    suspend fun readCachedLevelCatalog(
        context: Context,
        workerUrl: String = DEFAULT_WORKER_URL
    ): List<R2LevelAsset> = withContext(Dispatchers.IO) {
        initDiskCache(context)
        val cleanEndpoint = workerUrl.trim().trimEnd('/') + "/level"
        readDiskCache(cleanEndpoint, ::parseLevelCatalogJson)?.value ?: emptyList()
    }

    suspend fun fetchLevelCatalog(
        workerUrl: String = DEFAULT_WORKER_URL,
        forceRefresh: Boolean = false
    ): List<R2LevelAsset> {
        val cleanEndpoint = workerUrl.trim().trimEnd('/') + "/level"
        return fetchCachedJson(
            endpoint = cleanEndpoint,
            forceRefresh = forceRefresh,
            fallback = emptyList<R2LevelAsset>(),
            parser = ::parseLevelCatalogJson
        ) ?: emptyList()
    }

    private fun parseFamilyCatalogJson(json: JSONObject): List<R2FamilyAsset> {
        val arr = json.optJSONArray("items") ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val url = o.optString("url").trim()
                val slot = o.optString("slot").trim().lowercase()
                val minLevel = o.optInt("minLevel", 1).coerceAtLeast(1)
                if (url.isBlank() || slot.isBlank()) continue
                add(
                    R2FamilyAsset(
                        id = o.optString("id").ifBlank { "r2_family_${slot}_$minLevel" },
                        key = o.optString("key"),
                        name = o.optString("name").ifBlank { "Family $slot" },
                        slot = slot,
                        minLevel = minLevel,
                        tag = o.optString("tag").trim().lowercase(),
                        mediaType = o.optString("mediaType", "image").lowercase(),
                        url = url
                    )
                )
            }
        }
    }

    suspend fun readCachedFamilyCatalog(
        context: Context,
        workerUrl: String = DEFAULT_WORKER_URL
    ): List<R2FamilyAsset> = withContext(Dispatchers.IO) {
        initDiskCache(context)
        val cleanEndpoint = workerUrl.trim().trimEnd('/') + "/family"
        readDiskCache(cleanEndpoint, ::parseFamilyCatalogJson)?.value ?: emptyList()
    }

    suspend fun fetchFamilyCatalog(
        workerUrl: String = DEFAULT_WORKER_URL,
        forceRefresh: Boolean = false
    ): List<R2FamilyAsset> {
        val cleanEndpoint = workerUrl.trim().trimEnd('/') + "/family"
        return fetchCachedJson(
            endpoint = cleanEndpoint,
            forceRefresh = forceRefresh,
            fallback = emptyList<R2FamilyAsset>(),
            parser = ::parseFamilyCatalogJson
        ) ?: emptyList()
    }
}
