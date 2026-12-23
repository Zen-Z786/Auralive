package com.auralive.app.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue

enum class EmojiMediaType {
    SVGA,
    MP4
}

/**
 * An animated emoji stored in the Cloudflare R2 `auralive-media` bucket under the `emoji/` folder.
 * SVGA and MP4 files are both supported.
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
