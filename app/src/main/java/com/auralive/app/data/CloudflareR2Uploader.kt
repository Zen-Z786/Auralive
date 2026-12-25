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
            "gift_patti", "patti/", "gifts/", "gift/"
        )
        if (forbiddenFolders.any { clean.contains(it) }) return false
        return clean.startsWith("wallpapers/") || clean.contains("/wallpapers/")
    }

    private const val CACHE_TTL_MS = 60_000L

    private data class CachedHttpResult<out T : Any>(
        val value: T,
        val etag: String?,
        val fetchedAtMs: Long
    )

    private val responseCache = ConcurrentHashMap<String, CachedHttpResult<Any>>()
    private val inFlightRequests = ConcurrentHashMap<String, CompletableDeferred<Any?>>()

    @Suppress("UNCHECKED_CAST")
    private suspend fun <T : Any> fetchCachedJson(
        endpoint: String,
        forceRefresh: Boolean,
        fallback: T?,
        parser: (JSONObject) -> T?
    ): T? = withContext(Dispatchers.IO) {
        val existingCache = responseCache[endpoint] as? CachedHttpResult<T>
        val now = System.currentTimeMillis()
        if (!forceRefresh && existingCache != null && (now - existingCache.fetchedAtMs) < CACHE_TTL_MS) {
            return@withContext existingCache.value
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
                        responseCache[endpoint] = existingCache.copy(fetchedAtMs = System.currentTimeMillis())
                        existingCache.value
                    }
                    resp.isSuccessful -> {
                        val raw = resp.body?.string().orEmpty()
                        val data = parser(JSONObject(raw))
                        if (data != null) {
                            responseCache[endpoint] = CachedHttpResult(
                                value = data,
                                etag = resp.header("ETag") ?: existingCache?.etag,
                                fetchedAtMs = System.currentTimeMillis()
                            )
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

    suspend fun fetchEmojiCatalog(
        workerUrl: String = DEFAULT_WORKER_URL,
        forceRefresh: Boolean = false
    ): List<RoomEmoji> {
        val cleanEndpoint = workerUrl.trim().trimEnd('/') + "/emojis"
        return fetchCachedJson(
            endpoint = cleanEndpoint,
            forceRefresh = forceRefresh,
            fallback = emptyList<RoomEmoji>()
        ) { json ->
            val arr = json.optJSONArray("emojis") ?: return@fetchCachedJson emptyList()
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val url = o.optString("url").trim()
                    if (url.isBlank()) continue
                    val typeRaw = o.optString("mediaType").lowercase()
                    add(
                        RoomEmoji(
                            id = o.optString("id").ifBlank { o.optString("key") },
                            name = o.optString("name").ifBlank { "Emoji ${i + 1}" },
                            mediaType = if (typeRaw == "mp4" || typeRaw == "video") {
                                EmojiMediaType.MP4
                            } else {
                                EmojiMediaType.SVGA
                            },
                            url = url
                        )
                    )
                }
            }
        } ?: emptyList()
    }

    suspend fun fetchR2Catalog(
        workerUrl: String = DEFAULT_WORKER_URL,
        forceRefresh: Boolean = false
    ): R2CatalogResult? {
        val cleanEndpoint = workerUrl.trim().trimEnd('/') + "/catalog"
        return fetchCachedJson(
            endpoint = cleanEndpoint,
            forceRefresh = forceRefresh,
            fallback = null
        ) { json ->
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

            R2CatalogResult(
                publicItems = parseArray("items", forceHidden = false),
                hiddenItems = parseArray("hiddenItems", forceHidden = true)
            )
        }
    }
}
