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
    val isUserCreated: Boolean = false,
    val seatCount: Int = 8,
    val hasPassword: Boolean = false,
    val password: String = "",
    val isFull: Boolean = false,
    val uid: String = "1002",
    val ownerId: String = "user_1",
    val photoPath: String? = null,
    val announcement: String = "",
    val language: String = "Hindi",
    val seatPermission: String = "Sab",
    val micPermission: String = "Sab",
    val isPrivateRoom: Boolean = false,
    val hostFrameId: String? = null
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

    val discoverCategories: List<String> = listOf(
        "All",
        "Music",
        "Comedy",
        "Shayari",
        "Gaming",
        "Singing"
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
            category = "Music",
            listenerCount = "1.2K",
            emoji = "🎵",
            gradientIndex = 0,
            badge = "Hot",
            hostAvatarIndex = 0,
            seatCount = 8,
            uid = "1002",
            ownerId = "user_1",
            hostFrameId = "frame_sample_aura"
        ),
        LiveRoom(
            id = "room_2",
            name = "Desi Standup & Hassi",
            hostName = "Riya Verma",
            category = "Comedy",
            listenerCount = "845",
            emoji = "😂",
            gradientIndex = 1,
            badge = "New",
            hostAvatarIndex = 1,
            seatCount = 8,
            uid = "1004",
            ownerId = "user_3"
        ),
        LiveRoom(
            id = "room_3",
            name = "Dil Se Shayari Mehfil",
            hostName = "Kabir Khan",
            category = "Shayari",
            listenerCount = "2.4K",
            emoji = "🎙️",
            gradientIndex = 4,
            badge = "Hot",
            hostAvatarIndex = 2,
            seatCount = 12,
            uid = "1003",
            ownerId = "user_2",
            hostFrameId = "frame_vip_3"
        ),
        LiveRoom(
            id = "room_4",
            name = "BGMI Squad Voice Hub",
            hostName = "Vikram Rao",
            category = "Gaming",
            listenerCount = "960",
            emoji = "🎮",
            gradientIndex = 2,
            badge = null,
            hostAvatarIndex = 3,
            seatCount = 8,
            uid = "1006",
            ownerId = "user_5"
        ),
        LiveRoom(
            id = "room_5",
            name = "Chai Pe Gupshup Club",
            hostName = "Ananya Roy",
            category = "Friendship",
            listenerCount = "1.8K",
            emoji = "☕",
            gradientIndex = 3,
            badge = "Hot",
            hostAvatarIndex = 4,
            seatCount = 12,
            uid = "1009",
            ownerId = "user_8"
        ),
        LiveRoom(
            id = "room_6",
            name = "Bollywood Unplugged",
            hostName = "Zoya Sheikh",
            category = "Singing",
            listenerCount = "690",
            emoji = "🎤",
            gradientIndex = 5,
            badge = "New",
            hostAvatarIndex = 5,
            seatCount = 8,
            uid = "1005",
            ownerId = "user_4"
        ),
        LiveRoom(
            id = "room_7",
            name = "Heartbeats Late Night",
            hostName = "Rohan Mehta",
            category = "Dating Chat",
            listenerCount = "1.5K",
            emoji = "💜",
            gradientIndex = 0,
            badge = "Hot",
            hostAvatarIndex = 1,
            seatCount = 8,
            uid = "1008",
            ownerId = "user_7"
        ),
        LiveRoom(
            id = "room_8",
            name = "Lofi Beats & Chill Talk",
            hostName = "Meera Joshi",
            category = "Music",
            listenerCount = "530",
            emoji = "🎧",
            gradientIndex = 2,
            badge = null,
            hostAvatarIndex = 2,
            seatCount = 8,
            uid = "1007",
            ownerId = "user_6"
        ),
        LiveRoom(
            id = "room_9",
            name = "Naye Dost Banao Room",
            hostName = "Sana Ali",
            category = "Friendship",
            listenerCount = "780",
            emoji = "✨",
            gradientIndex = 1,
            badge = "New",
            hostAvatarIndex = 4,
            seatCount = 12,
            uid = "1010",
            ownerId = "user_9"
        ),
        LiveRoom(
            id = "room_10",
            name = "Sunday Roast Battle",
            hostName = "Dev Kapoor",
            category = "Comedy",
            listenerCount = "1.1K",
            emoji = "🔥",
            gradientIndex = 3,
            badge = null,
            hostAvatarIndex = 0,
            seatCount = 8,
            uid = "1011",
            ownerId = "user_7"
        ),
        LiveRoom(
            id = "room_11",
            name = "VIP Secret Lounge",
            hostName = "Naina Gupta",
            category = "Dating Chat",
            listenerCount = "42",
            emoji = "🔒",
            gradientIndex = 4,
            badge = "Locked",
            hostAvatarIndex = 1,
            seatCount = 8,
            hasPassword = true,
            password = "1234",
            uid = "2001",
            ownerId = "user_9"
        ),
        LiveRoom(
            id = "room_12",
            name = "Housefull Mega Party",
            hostName = "Arjun Patel",
            category = "Music",
            listenerCount = "8/8 Full",
            emoji = "🎉",
            gradientIndex = 1,
            badge = "Full",
            hostAvatarIndex = 3,
            seatCount = 8,
            isFull = true,
            uid = "2002",
            ownerId = "user_10"
        )
    )

    val discoverUsers: List<DiscoverUser> = listOf(
        DiscoverUser(
            id = "user_1",
            name = "Aarav Sharma",
            bio = "Acoustic guitar, late night jamming & soulful melodies",
            uid = "1002",
            category = "Music",
            followersCount = 14200,
            followingCount = 185,
            avatarIndex = 0,
            isTrending = true,
            isOnline = true
        ),
        DiscoverUser(
            id = "user_2",
            name = "Kabir Khan",
            bio = "Alfaaz jo dil ko chhoo jaayein — daily shayari room 9 PM",
            uid = "1003",
            category = "Shayari",
            followersCount = 24800,
            followingCount = 92,
            avatarIndex = 2,
            isTrending = true,
            isOnline = true
        ),
        DiscoverUser(
            id = "user_3",
            name = "Riya Verma",
            bio = "Standup, mimicry aur nonstop hasi ka adda",
            uid = "1004",
            category = "Comedy",
            followersCount = 9600,
            followingCount = 240,
            avatarIndex = 1,
            isTrending = true,
            isOnline = false
        ),
        DiscoverUser(
            id = "user_4",
            name = "Zoya Sheikh",
            bio = "Unplugged Bollywood singer | Request your favourite song",
            uid = "1005",
            category = "Singing",
            followersCount = 18300,
            followingCount = 150,
            avatarIndex = 5,
            isTrending = true,
            isOnline = true
        ),
        DiscoverUser(
            id = "user_5",
            name = "Vikram Rao",
            bio = "BGMI & Valorant squad rooms | Pro calls & chill vibes",
            uid = "1006",
            category = "Gaming",
            followersCount = 11400,
            followingCount = 310,
            avatarIndex = 3,
            isTrending = true,
            isOnline = true
        ),
        DiscoverUser(
            id = "user_6",
            name = "Meera Joshi",
            bio = "Lofi producer & late night study voice host",
            uid = "1007",
            category = "Music",
            followersCount = 1240,
            followingCount = 88,
            avatarIndex = 2,
            isTrending = false,
            isOnline = true
        ),
        DiscoverUser(
            id = "user_7",
            name = "Dev Kapoor",
            bio = "Weekend roast battles & funny stories with friends",
            uid = "1008",
            category = "Comedy",
            followersCount = 890,
            followingCount = 140,
            avatarIndex = 0,
            isTrending = false,
            isOnline = false
        ),
        DiscoverUser(
            id = "user_8",
            name = "Ishaan Malhotra",
            bio = "Urdu & Hindi ghazals, poetry nights every evening",
            uid = "1009",
            category = "Shayari",
            followersCount = 670,
            followingCount = 64,
            avatarIndex = 4,
            isTrending = false,
            isOnline = true
        ),
        DiscoverUser(
            id = "user_9",
            name = "Naina Gupta",
            bio = "New singer here! Let's duet together",
            uid = "1010",
            category = "Singing",
            followersCount = 540,
            followingCount = 112,
            avatarIndex = 1,
            isTrending = false,
            isOnline = true
        ),
        DiscoverUser(
            id = "user_10",
            name = "Arjun Patel",
            bio = "Looking for ranked teammates and chill voice rooms",
            uid = "1011",
            category = "Gaming",
            followersCount = 430,
            followingCount = 95,
            avatarIndex = 3,
            isTrending = false,
            isOnline = false
        )
    )

    val initialChatThreads: List<ChatThread> = listOf(
        ChatThread(
            userId = "user_1",
            userName = "Aarav Sharma",
            uid = "1002",
            avatarIndex = 0,
            isOnline = true,
            unreadCount = 3,
            lastTimeLabel = "2 min pehle",
            messages = listOf(
                ChatMessage("m1_1", "Hey! Aaj raat wala acoustic room mast tha", false, "10 min pehle"),
                ChatMessage("m1_2", "Haan yaar, tumhara guitar cover kamaal tha!", true, "6 min pehle"),
                ChatMessage("m1_3", "Thanks bhai! Kal phir jam karein?", false, "3 min pehle"),
                ChatMessage("m1_4", "Haan bhai, room me aao na", false, "2 min pehle")
            )
        ),
        ChatThread(
            userId = "user_2",
            userName = "Kabir Khan",
            uid = "1003",
            avatarIndex = 2,
            isOnline = true,
            unreadCount = 2,
            lastTimeLabel = "8 min pehle",
            messages = listOf(
                ChatMessage("m2_1", "Nayi shayari likhi hai aaj ke live ke liye", false, "15 min pehle"),
                ChatMessage("m2_2", "Wah! Zara sunao ya room me milte hain", true, "11 min pehle"),
                ChatMessage("m2_3", "9 baje mehfil start hogi, mic seat reserve hai tumhari", false, "8 min pehle")
            )
        ),
        ChatThread(
            userId = "user_4",
            userName = "Zoya Sheikh",
            uid = "1005",
            avatarIndex = 5,
            isOnline = true,
            unreadCount = 1,
            lastTimeLabel = "18 min pehle",
            messages = listOf(
                ChatMessage("m3_1", "Next song kaunsa gaayein room me?", false, "20 min pehle"),
                ChatMessage("m3_2", "Koi retro romantic gaana rakho!", true, "19 min pehle"),
                ChatMessage("m3_3", "Done! Tum bhi duet ke liye mic on karna", false, "18 min pehle")
            )
        ),
        ChatThread(
            userId = "user_5",
            userName = "Vikram Rao",
            uid = "1006",
            avatarIndex = 3,
            isOnline = true,
            unreadCount = 0,
            lastTimeLabel = "35 min pehle",
            messages = listOf(
                ChatMessage("m4_1", "Squad ready hai kya BGMI ke liye?", false, "42 min pehle"),
                ChatMessage("m4_2", "Bas 5 min me aa raha hoon", true, "35 min pehle")
            )
        ),
        ChatThread(
            userId = "user_3",
            userName = "Riya Verma",
            uid = "1004",
            avatarIndex = 1,
            isOnline = false,
            unreadCount = 4,
            lastTimeLabel = "1 hr pehle",
            messages = listOf(
                ChatMessage("m5_1", "Kal ka standup clip dekha kya? 😂", false, "1 hr pehle"),
                ChatMessage("m5_2", "Abhi voice room me sab has has ke pagal ho gaye", false, "1 hr pehle")
            )
        ),
        ChatThread(
            userId = "user_6",
            userName = "Meera Joshi",
            uid = "1007",
            avatarIndex = 2,
            isOnline = true,
            unreadCount = 0,
            lastTimeLabel = "2 hr pehle",
            messages = listOf(
                ChatMessage("m6_1", "Lofi chill playlist link bheja hai", false, "2 hr pehle"),
                ChatMessage("m6_2", "Mil gaya, bahut soothing beats hain!", true, "2 hr pehle")
            )
        ),
        ChatThread(
            userId = "user_8",
            userName = "Ishaan Malhotra",
            uid = "1009",
            avatarIndex = 4,
            isOnline = true,
            unreadCount = 1,
            lastTimeLabel = "3 hr pehle",
            messages = listOf(
                ChatMessage("m7_1", "Aaj sham ko ghazal session rakhein?", false, "3 hr pehle")
            )
        ),
        ChatThread(
            userId = "user_9",
            userName = "Naina Gupta",
            uid = "1010",
            avatarIndex = 1,
            isOnline = true,
            unreadCount = 0,
            lastTimeLabel = "Kal",
            messages = listOf(
                ChatMessage("m8_1", "Aaj naya account banaya!", false, "Kal"),
                ChatMessage("m8_2", "Welcome! Music room join karo", true, "Kal")
            )
        )
    )

    val autoReplies: List<String> = listOf(
        "Haan bhai, room me aao na",
        "Bilkul! Abhi live room me milte hain 🎙️",
        "Sahi kaha yaar, full vibe chal rahi hai 🔥",
        "Haha mast! Mic on rakhna aaj raat 😄",
        "Aaja bhai, seat khali rakhi hai tere liye!"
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
