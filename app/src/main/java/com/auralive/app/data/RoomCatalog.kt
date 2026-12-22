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
    val gradientColors: List<Color>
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
    val uid: String = "1001",
    val ownerId: String = "me",
    val ownerUid: String = uid,
    val country: String = "India",
    val isLive: Boolean = true,
    val photoPath: String? = null,
    val announcement: String = "",
    val language: String = "Hindi",
    val seatPermission: String = "Sab",
    val micPermission: String = "Sab",
    val isPrivateRoom: Boolean = false,
    val hostFrameId: String? = null,
    val activeMusicTitle: String = "",
    val activeMusicArtist: String = "",
    val isMusicActive: Boolean = false,
    val musicStartedBy: String = ""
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
    val isOnline: Boolean
)

data class ChatMessage(
    val id: String,
    val text: String,
    val isFromMe: Boolean,
    val timestampLabel: String
)

data class ChatThread(
    val userId: String,
    val userName: String,
    val uid: String,
    val avatarIndex: Int,
    val isOnline: Boolean,
    val unreadCount: Int,
    val lastTimeLabel: String,
    val messages: List<ChatMessage>
)

object RoomCatalog {

    val categories: List<String> = listOf(
        "All",
        "Music",
        "Comedy",
        "Shayari",
        "Gaming",
        "Friendship",
        "Singing",
        "Dating Chat"
    )

    val createRoomCategories: List<String> = categories.filter { it != "All" }

    val homeBanners: List<BannerItem> = listOf(
        BannerItem(
            id = 1,
            title = "Live Room Join Karo, Naye Dost Banao",
            subtitle = "Apni pasand ke voice room me aao aur 24/7 baatein karo",
            badge = "LIVE NOW",
            gradientColors = listOf(AuraPurple, AuraPink, AuraOrange)
        ),
        BannerItem(
            id = 2,
            title = "Shayari, Music aur Late Night Vibes",
            subtitle = "Mic on karo, gaana sunao aur naye fans banao",
            badge = "VOICE ROOM",
            gradientColors = listOf(Color(0xFF6D28D9), Color(0xFFDB2777), Color(0xFFF59E0B))
        ),
        BannerItem(
            id = 3,
            title = "Apna Voice Room Shuru Karo",
            subtitle = "8 mic seats ke saath apni khud ki mehfil jamao",
            badge = "CREATE",
            gradientColors = listOf(Color(0xFFEC4899), Color(0xFFF97316), Color(0xFF8B5CF6))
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

    fun formatCompactCount(count: Int): String {
        return when {
            count >= 1000 -> {
                val k = count / 1000.0
                if (k % 1.0 == 0.0) "${k.toInt()}K" else String.format("%.1fK", k)
            }
            else -> count.toString()
        }
    }
}
