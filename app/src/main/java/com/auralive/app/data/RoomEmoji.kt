package com.auralive.app.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue

enum class EmojiMediaType {
    SVGA,
    MP4,
    WEBM,
    LOTTIE,
    SVG,
    WEBP,
    GIF
}

/**
 * Resolves the effective emoji format from the media URL extension first, then the declared type.
 */
fun resolveEmojiMediaType(rawType: String?, url: String?): EmojiMediaType {
    val cleanPath = url.orEmpty().trim().substringBefore('?').substringBefore('#').lowercase()
    when {
        cleanPath.endsWith(".webm") -> return EmojiMediaType.WEBM
        cleanPath.endsWith(".mp4") || cleanPath.endsWith(".m4v") -> return EmojiMediaType.MP4
        cleanPath.endsWith(".json") -> return EmojiMediaType.LOTTIE
        cleanPath.endsWith(".svg") -> return EmojiMediaType.SVG
        cleanPath.endsWith(".svga") -> return EmojiMediaType.SVGA
        cleanPath.endsWith(".webp") -> return EmojiMediaType.WEBP
        cleanPath.endsWith(".gif") -> return EmojiMediaType.GIF
    }
    return when (rawType.orEmpty().trim().lowercase()) {
        "webm" -> EmojiMediaType.WEBM
        "mp4", "video" -> EmojiMediaType.MP4
        "lottie", "json" -> EmojiMediaType.LOTTIE
        "svg" -> EmojiMediaType.SVG
        "webp" -> EmojiMediaType.WEBP
        "gif" -> EmojiMediaType.GIF
        else -> EmojiMediaType.SVGA
    }
}

/**
 * An animated emoji stored in the Cloudflare R2 `auralive-media` bucket under the `emoji/` folder.
 * WebM, MP4, Lottie JSON, SVG, SVGA, WebP, and GIF files are supported.
 */
data class RoomEmoji(
    val id: String,
    val name: String,
    val mediaType: EmojiMediaType,
    val url: String
)

object RoomEmojiCatalog {
    @Volatile
    private var remoteEmojis: List<RoomEmoji> = emptyList()

    var catalogRevision by mutableIntStateOf(0)
        private set

    val emojis: List<RoomEmoji>
        get() = remoteEmojis

    fun emojiById(id: String?): RoomEmoji? {
        if (id.isNullOrBlank()) return null
        return remoteEmojis.firstOrNull { it.id == id }
    }

    fun mergeRemote(items: List<RoomEmoji>) {
        remoteEmojis = items
            .filter { it.url.isNotBlank() }
            .distinctBy { it.id }
        catalogRevision++
    }
}
