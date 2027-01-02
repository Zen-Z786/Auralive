package com.auralive.app.data

import androidx.compose.ui.graphics.Color
import com.auralive.app.ui.theme.AuraOrange
import com.auralive.app.ui.theme.AuraPink
import com.auralive.app.ui.theme.AuraPurple

data class BannerItem(
    val id: Int,
    val title: String,
    val subtitle: String,
    val badge: String,
    val gradientColors: List<Color>,
    val hiTitle: String = title,
    val hiSubtitle: String = subtitle,
    val imageUrl: String = "",
    val clickAction: String = "none",
    val clickValue: String = "",
    val country: String = ""
)

data class LiveRoom(
    val id: String,
    val name: String,
    val hostName: String,
    val category: String,
    val listenerCount: String,
    val emoji: String,
    val gradientIndex: Int,
    val badge: String? = null,
    val hostAvatarIndex: Int = 0,
    val hostAvatarUrl: String = "",
    val isUserCreated: Boolean = false,
    val seatCount: Int = 8,
    val hasPassword: Boolean = false,
    val password: String = "",
    val isFull: Boolean = false,
    val uid: String = "",
    val ownerId: String = "",
    val ownerUid: String = "",
    val country: String = "",
    val isLive: Boolean = true,
    val photoPath: String? = null,
    val announcement: String = "",
    val language: String = "English",
    val seatPermission: String = "Everyone",
    val micPermission: String = "Everyone",
    val isPrivateRoom: Boolean = false,
    val hostFrameId: String? = null,
    val activeMusicTitle: String = "",
    val activeMusicArtist: String = "",
    val isMusicActive: Boolean = false,
    val musicStartedBy: String = "",
    val musicStartedByUid: String = "",
    val wallpaperUrl: String = "",
    val memberCount: Int = 0,
    val createdAt: Long = 0L,
    val giftScoreTotal: Long = 0L,
    val giftScoreToday: Long = 0L,
    val giftScoreWeek: Long = 0L,
    val giftScoreMonth: Long = 0L,
    val isBlocked: Boolean = false,
    val hiddenFromRanking: Boolean = false
)

data class DiscoverUser(
    val id: String,
    val name: String,
    val bio: String,
    val uid: String,
    val category: String,
    val followersCount: Int,
    val followingCount: Int,
    val avatarIndex: Int,
    val isTrending: Boolean,
    val isOnline: Boolean,
    val avatarUrl: String = "",
    val equippedFrameId: String? = null
)

data class ChatMessage(
    val id: String,
    val text: String,
    val isFromMe: Boolean,
    val timestampLabel: String,
    val bubbleId: String? = null
)

data class ChatThread(
    val userId: String,
    val userName: String,
    val uid: String,
    val avatarIndex: Int,
    val isOnline: Boolean,
    val unreadCount: Int,
    val lastTimeLabel: String,
    val messages: List<ChatMessage>,
    val avatarUrl: String = "",
    val equippedFrameId: String? = null,
    val equippedBubbleId: String? = null,
    val lastTimestamp: Long = 0L,
    val lastMessageText: String = ""
)

object RoomCatalog {

    val categories: List<String> = listOf(
        "All",
        "Music",
        "Comedy",
        "Poetry",
        "Gaming",
        "Friendship",
        "Singing",
        "Chatting"
    )

    val createRoomCategories: List<String> = categories.filter { it != "All" }

    val homeBanners: List<BannerItem> = listOf(
        BannerItem(
            id = 1,
            title = "Join Live Rooms & Make New Friends",
            subtitle = "Jump into your favorite voice room and chat 24/7",
            badge = "LIVE NOW",
            gradientColors = listOf(AuraPurple, AuraPink, AuraOrange),
            hiTitle = "लाइव रूम जॉइन करें, नए दोस्त बनाएं",
            hiSubtitle = "अपनी पसंद के वॉइस रूम में आएं और 24/7 बातें करें"
        ),
        BannerItem(
            id = 2,
            title = "Poetry, Music & Late Night Vibes",
            subtitle = "Turn on your mic, sing a song, and grow your fans",
            badge = "VOICE ROOM",
            gradientColors = listOf(Color(0xFF6D28D9), Color(0xFFDB2777), Color(0xFFF59E0B)),
            hiTitle = "शायरी, संगीत और लेट नाइट वाइब्स",
            hiSubtitle = "माइक चालू करें, गाना सुनाएं और नए प्रशंसक बनाएं"
        ),
        BannerItem(
            id = 3,
            title = "Start Your Own Voice Room",
            subtitle = "Host your own hangout with up to 20 mic seats",
            badge = "CREATE",
            gradientColors = listOf(Color(0xFFEC4899), Color(0xFFF97316), Color(0xFF8B5CF6)),
            hiTitle = "अपना खुद का वॉइस रूम शुरू करें",
            hiSubtitle = "माइक सीटों के साथ अपनी महफ़िल सजाएं"
        )
    )

    val roomCardGradients: List<List<Color>> = listOf(
        listOf(Color(0xFF7C3AED), Color(0xFFEC4899)),
        listOf(Color(0xFFEC4899), Color(0xFFF97316)),
        listOf(Color(0xFF4F46E5), Color(0xFF06B6D4)),
        listOf(Color(0xFF9333EA), Color(0xFFF59E0B)),
        listOf(Color(0xFFE11D48), Color(0xFF8B5CF6)),
        listOf(Color(0xFF059669), Color(0xFF0EA5E9))
    )

    fun emojiForCategory(category: String): String = when (category) {
        "Music" -> "🎵"
        "Comedy" -> "😂"
        "Shayari" -> "🎙️"
        "Gaming" -> "🎮"
        "Friendship" -> "☕"
        "Singing" -> "🎤"
        "Dating Chat" -> "💜"
        else -> "✨"
    }

    fun formatCompactCount(count: Int): String = formatCompactCount(count.toLong())

    fun formatCompactCount(count: Long): String {
        return when {
            count >= 1_000_000L -> {
                val m = count / 1_000_000.0
                if (m % 1.0 == 0.0) "${m.toInt()}M" else String.format("%.1fM", m)
            }
            count >= 1000L -> {
                val k = count / 1000.0
                if (k % 1.0 == 0.0) "${k.toInt()}K" else String.format("%.1fK", k)
            }
            else -> count.toString()
        }
    }

    fun parseListenerCount(raw: String): Long {
        val clean = raw.trim().uppercase()
        if (clean.isEmpty()) return 0L
        return if (clean.endsWith("K")) {
            val num = clean.dropLast(1).toDoubleOrNull() ?: 0.0
            (num * 1000.0).toLong()
        } else if (clean.endsWith("M")) {
            val num = clean.dropLast(1).toDoubleOrNull() ?: 0.0
            (num * 1_000_000.0).toLong()
        } else {
            clean.filter { it.isDigit() }.toLongOrNull() ?: 0L
        }
    }
}
