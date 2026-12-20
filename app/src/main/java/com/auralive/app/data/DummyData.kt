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
    val hostUsername: String,
    val category: String,
    val listenerCount: String,
    val emoji: String,
    val gradientIndex: Int,
    val badge: String? = null,
    val hostAvatarIndex: Int = 0,
    val isUserCreated: Boolean = false
)

object DummyData {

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

    val banners: List<BannerItem> = listOf(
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
            badge = "TRENDING",
            gradientColors = listOf(Color(0xFF6D28D9), Color(0xFFDB2777), Color(0xFFF59E0B))
        ),
        BannerItem(
            id = 3,
            title = "Apna Voice Room Shuru Karo",
            subtitle = "8 mic seats ke saath apni khud ki mehfil jamao",
            badge = "HOST LIVE",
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

    val initialLiveRooms: List<LiveRoom> = listOf(
        LiveRoom(
            id = "room_1",
            name = "Midnight Acoustic Jam",
            hostName = "Aarav Sharma",
            hostUsername = "aarav_music",
            category = "Music",
            listenerCount = "1.2K",
            emoji = "🎵",
            gradientIndex = 0,
            badge = "Hot",
            hostAvatarIndex = 0
        ),
        LiveRoom(
            id = "room_2",
            name = "Desi Standup & Hassi",
            hostName = "Riya Verma",
            hostUsername = "riya_comedy",
            category = "Comedy",
            listenerCount = "845",
            emoji = "😂",
            gradientIndex = 1,
            badge = "New",
            hostAvatarIndex = 1
        ),
        LiveRoom(
            id = "room_3",
            name = "Dil Se Shayari Mehfil",
            hostName = "Kabir Khan",
            hostUsername = "kabir_shayari",
            category = "Shayari",
            listenerCount = "2.4K",
            emoji = "🎙️",
            gradientIndex = 4,
            badge = "Hot",
            hostAvatarIndex = 2
        ),
        LiveRoom(
            id = "room_4",
            name = "BGMI Squad Voice Hub",
            hostName = "Vikram Rao",
            hostUsername = "vikram_op",
            category = "Gaming",
            listenerCount = "960",
            emoji = "🎮",
            gradientIndex = 2,
            badge = null,
            hostAvatarIndex = 3
        ),
        LiveRoom(
            id = "room_5",
            name = "Chai Pe Gupshup Club",
            hostName = "Ananya Roy",
            hostUsername = "ananya_vibes",
            category = "Friendship",
            listenerCount = "1.8K",
            emoji = "☕",
            gradientIndex = 3,
            badge = "Hot",
            hostAvatarIndex = 4
        ),
        LiveRoom(
            id = "room_6",
            name = "Bollywood Unplugged",
            hostName = "Zoya Sheikh",
            hostUsername = "zoya_sings",
            category = "Singing",
            listenerCount = "690",
            emoji = "🎤",
            gradientIndex = 5,
            badge = "New",
            hostAvatarIndex = 5
        ),
        LiveRoom(
            id = "room_7",
            name = "Heartbeats Late Night",
            hostName = "Rohan Mehta",
            hostUsername = "rohan_aura",
            category = "Dating Chat",
            listenerCount = "1.5K",
            emoji = "💜",
            gradientIndex = 0,
            badge = "Hot",
            hostAvatarIndex = 1
        ),
        LiveRoom(
            id = "room_8",
            name = "Lofi Beats & Chill Talk",
            hostName = "Meera Joshi",
            hostUsername = "meera_lofi",
            category = "Music",
            listenerCount = "530",
            emoji = "🎧",
            gradientIndex = 2,
            badge = null,
            hostAvatarIndex = 2
        ),
        LiveRoom(
            id = "room_9",
            name = "Naye Dost Banao Room",
            hostName = "Sana Ali",
            hostUsername = "sana_live",
            category = "Friendship",
            listenerCount = "780",
            emoji = "✨",
            gradientIndex = 1,
            badge = "New",
            hostAvatarIndex = 4
        ),
        LiveRoom(
            id = "room_10",
            name = "Sunday Roast Battle",
            hostName = "Dev Kapoor",
            hostUsername = "dev_roasts",
            category = "Comedy",
            listenerCount = "1.1K",
            emoji = "🔥",
            gradientIndex = 3,
            badge = null,
            hostAvatarIndex = 0
        )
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
}
