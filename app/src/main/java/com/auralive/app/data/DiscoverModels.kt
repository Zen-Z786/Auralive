package com.auralive.app.data

import androidx.compose.ui.graphics.Color
import com.auralive.app.room.RoomController

enum class RankingKind {
    USER,
    ROOM,
    FAMILY
}

enum class RankingPeriod(val label: String) {
    TODAY("Aaj"),
    THIS_WEEK("Is Hafte"),
    THIS_MONTH("Is Mahine")
}

/**
 * Modular definition for a Discover Ranking card & screen.
 * Naya ranking option jodne ya naam badalne ke liye sirf [RankingCatalog.options]
 * list me entry add/edit karein — UI aur calculator automatically adapt kar lenge.
 */
data class RankingOption(
    val id: String,
    val title: String,
    val metricLabel: String,
    val metricUnit: String,
    val kind: RankingKind,
    val iconKey: String,
    val gradientColors: List<Color>,
    val frameColorsByTier: List<Color>
)

data class RankedEntry(
    val rank: Int,
    val entityId: String,
    val title: String,
    val subtitle: String,
    val uid: String,
    val level: Int,
    val avatarIndex: Int,
    val frameColors: List<Color>,
    val score: Long,
    val memberCount: Int = 0,
    val livePeopleLabel: String = "",
    val roomEmoji: String = "🎙️",
    val room: LiveRoom? = null,
    val user: DiscoverUser? = null,
    val isCurrentUser: Boolean = false
)

data class LeaderboardResult(
    val option: RankingOption,
    val period: RankingPeriod,
    val entries: List<RankedEntry>,
    val myEntry: RankedEntry
)

data class MomentComment(
    val id: String,
    val authorId: String,
    val authorName: String,
    val authorUid: String,
    val authorAvatarIndex: Int,
    val text: String,
    val timeLabel: String
)

data class MomentPost(
    val id: String,
    val authorId: String,
    val authorName: String,
    val authorUid: String,
    val authorLevel: Int,
    val authorAvatarIndex: Int,
    val authorFrameId: String? = null,
    val caption: String,
    val photoFilePath: String? = null,
    val photoPresetIndex: Int = 0,
    val timeLabel: String,
    val likesCount: Int,
    val isLikedByMe: Boolean,
    val giftCount: Int,
    val shareCount: Int,
    val comments: List<MomentComment> = emptyList(),
    val isReported: Boolean = false
)

data class MomentGiftItem(
    val id: String,
    val name: String,
    val emoji: String,
    val diamondsCost: Int,
    val svgaAssetPath: String? = null
)

private data class RankingEventRecord(
    val entityId: String,
    val rankingId: String,
    val period: RankingPeriod,
    val delta: Long
)

private data class DemoFamilySeed(
    val id: String,
    val name: String,
    val memberCount: Int,
    val avatarIndex: Int,
    val level: Int,
    val baseDaily: Long
)

object DiscoverCatalog {

    /**
     * Central Registry of Rankings shown on Discover.
     * Yahan naya item add karein ya title badlein — poori app me turant dikhega.
     */
    val options: List<RankingOption> = listOf(
        RankingOption(
            id = "gift",
            title = "Gift Ranking",
            metricLabel = "Diamonds",
            metricUnit = "💎",
            kind = RankingKind.USER,
            iconKey = "gift",
            gradientColors = listOf(Color(0xFFEC4899), Color(0xFFF97316)),
            frameColorsByTier = listOf(Color(0xFFFBBF24), Color(0xFFEC4899))
        ),
        RankingOption(
            id = "room",
            title = "Room Ranking",
            metricLabel = "Room Heat",
            metricUnit = "🔥",
            kind = RankingKind.ROOM,
            iconKey = "room",
            gradientColors = listOf(Color(0xFF8B5CF6), Color(0xFFEC4899)),
            frameColorsByTier = listOf(Color(0xFFA855F7), Color(0xFFEC4899))
        ),
        RankingOption(
            id = "wealth",
            title = "Wealth Ranking",
            metricLabel = "Wealth XP",
            metricUnit = "⭐",
            kind = RankingKind.USER,
            iconKey = "wealth",
            gradientColors = listOf(Color(0xFFF59E0B), Color(0xFFEF4444)),
            frameColorsByTier = listOf(Color(0xFFFBBF24), Color(0xFFF97316))
        ),
        RankingOption(
            id = "host",
            title = "Host Ranking",
            metricLabel = "Host Stars",
            metricUnit = "🎙️",
            kind = RankingKind.USER,
            iconKey = "host",
            gradientColors = listOf(Color(0xFFD946EF), Color(0xFF6366F1)),
            frameColorsByTier = listOf(Color(0xFFE879F9), Color(0xFF6366F1))
        ),
        RankingOption(
            id = "family",
            title = "Family Ranking",
            metricLabel = "Family Ank",
            metricUnit = "🛡️",
            kind = RankingKind.FAMILY,
            iconKey = "family",
            gradientColors = listOf(Color(0xFF06B6D4), Color(0xFF8B5CF6)),
            frameColorsByTier = listOf(Color(0xFF22D3EE), Color(0xFF8B5CF6))
        )
    )

    fun getOption(id: String): RankingOption {
        return options.firstOrNull { it.id == id } ?: options.first()
    }

    val momentGifts: List<MomentGiftItem> = listOf(
        MomentGiftItem("mg_rose", "Red Rose", "🌹", 10, "gifts/red_rose.svga"),
        MomentGiftItem("mg_heart", "Dil Se", "💖", 25, "gifts/dil_se.svga"),
        MomentGiftItem("mg_mic", "Golden Mic", "🎤", 60, "gifts/golden_mic.svga"),
        MomentGiftItem("mg_crown", "King Crown", "👑", 100, "gifts/king_crown.svga"),
        MomentGiftItem("mg_rocket", "Rocket", "🚀", 200, "gifts/rocket.svga"),
        MomentGiftItem("mg_castle", "Castle", "🏰", 350, "gifts/castle.svga")
    )

    val extraRankingUsers: List<DiscoverUser> = listOf(
        DiscoverUser("user_11", "Sanya Mirza", "Sufi vibes & acoustic nights", "1012", "Singing", 380, 72, 1, false, true),
        DiscoverUser("user_12", "Karan Verma", "Shayari aur ghazal ki mehfil", "1013", "Shayari", 310, 64, 2, false, false),
        DiscoverUser("user_13", "Pooja Singh", "Chai pe gupshup & fun games", "1014", "Friendship", 295, 90, 4, false, true),
        DiscoverUser("user_14", "Aditya Joshi", "Late night chill beats", "1015", "Music", 260, 58, 0, false, true),
        DiscoverUser("user_15", "Tanya Sharma", "Standup & mimicry artist", "1016", "Comedy", 240, 81, 5, false, false),
        DiscoverUser("user_16", "Raghav Nair", "BGMI squad leader & host", "1017", "Gaming", 220, 77, 3, false, true),
        DiscoverUser("user_17", "Simran Kaur", "Punjabi hits & duet rooms", "1018", "Singing", 198, 63, 1, false, true),
        DiscoverUser("user_18", "Yash Tiwari", "Storytelling & poetry club", "1019", "Shayari", 175, 49, 2, false, false),
        DiscoverUser("user_19", "Priya Chauhan", "Positive talks & daily vibes", "1020", "Friendship", 160, 52, 4, false, true),
        DiscoverUser("user_20", "Nikhil Bansal", "Retro Bollywood lover", "1021", "Music", 145, 40, 0, false, false),
        DiscoverUser("user_21", "Kritika Rao", "Acoustic guitar & soulful nights", "1022", "Singing", 128, 38, 5, false, true),
        DiscoverUser("user_22", "Harsh Vardhan", "Roast battles & comedy rooms", "1023", "Comedy", 112, 31, 3, false, false),
        DiscoverUser("user_23", "Mehek Khan", "Poetry, coffee aur baatein", "1024", "Shayari", 96, 28, 1, false, true),
        DiscoverUser("user_24", "Siddharth Sen", "Gaming voice hub co-host", "1025", "Gaming", 82, 24, 2, false, false)
    )

    val allUsersForLookup: List<DiscoverUser> = DummyData.discoverUsers + extraRankingUsers

    fun findUserById(userId: String): DiscoverUser? {
        return allUsersForLookup.firstOrNull { it.id == userId }
    }

    private val extraRankingRooms: List<LiveRoom> = listOf(
        LiveRoom("room_13", "Sufi Mehfil Nights", "Sanya Mirza", "Singing", "410", "🌙", 0, null, 1, seatCount = 8, uid = "1012", ownerId = "user_11"),
        LiveRoom("room_14", "Ghazal Corner", "Karan Verma", "Shayari", "365", "📜", 3, null, 2, seatCount = 8, uid = "1013", ownerId = "user_12"),
        LiveRoom("room_15", "Dostana Express", "Pooja Singh", "Friendship", "320", "🤝", 1, null, 4, seatCount = 8, uid = "1014", ownerId = "user_13"),
        LiveRoom("room_16", "Midnight Lo-Fi Café", "Aditya Joshi", "Music", "290", "☕", 2, null, 0, seatCount = 8, uid = "1015", ownerId = "user_14"),
        LiveRoom("room_17", "Comedy Express Live", "Tanya Sharma", "Comedy", "255", "🎭", 4, null, 5, seatCount = 8, uid = "1016", ownerId = "user_15"),
        LiveRoom("room_18", "Pro Gamers Lobby", "Raghav Nair", "Gaming", "230", "🎯", 5, null, 3, seatCount = 8, uid = "1017", ownerId = "user_16"),
        LiveRoom("room_19", "Punjabi Beats Adda", "Simran Kaur", "Singing", "210", "🥁", 0, null, 1, seatCount = 8, uid = "1018", ownerId = "user_17"),
        LiveRoom("room_20", "Dil Ki Baatein", "Yash Tiwari", "Shayari", "185", "💌", 1, null, 2, seatCount = 8, uid = "1019", ownerId = "user_18"),
        LiveRoom("room_21", "Morning Coffee Talks", "Priya Chauhan", "Friendship", "160", "🌞", 2, null, 4, seatCount = 8, uid = "1020", ownerId = "user_19"),
        LiveRoom("room_22", "90s Retro Gold", "Nikhil Bansal", "Music", "140", "📻", 3, null, 0, seatCount = 8, uid = "1021", ownerId = "user_20"),
        LiveRoom("room_23", "Unplugged Stage", "Kritika Rao", "Singing", "122", "🎸", 4, null, 5, seatCount = 8, uid = "1022", ownerId = "user_21"),
        LiveRoom("room_24", "Hassna Zaroori Hai", "Harsh Vardhan", "Comedy", "98", "😄", 5, null, 3, seatCount = 8, uid = "1023", ownerId = "user_22")
    )

    private val demoFamilies: List<DemoFamilySeed> = listOf(
        DemoFamilySeed("fam_1", "Royal Aura Warriors", 48, 0, 10, 4200L),
        DemoFamilySeed("fam_2", "Dilwale Shayari Club", 42, 2, 9, 3650L),
        DemoFamilySeed("fam_3", "Midnight Melodies", 39, 5, 9, 3180L),
        DemoFamilySeed("fam_4", "Desi Rockstar Squad", 35, 1, 8, 2790L),
        DemoFamilySeed("fam_5", "Crown Tigers", 31, 3, 8, 2440L),
        DemoFamilySeed("fam_6", "Mehfil-e-Khaas", 29, 4, 7, 2190L),
        DemoFamilySeed("fam_7", "BGMI Legends", 27, 3, 7, 1960L),
        DemoFamilySeed("fam_8", "Sufi Soul Family", 25, 1, 6, 1740L),
        DemoFamilySeed("fam_9", "Chai & Gupshup", 23, 4, 6, 1580L),
        DemoFamilySeed("fam_10", "Golden Voices", 21, 5, 5, 1420L),
        DemoFamilySeed("fam_11", "Starlight Crew", 19, 0, 5, 1290L),
        DemoFamilySeed("fam_12", "Neon Hearts", 18, 2, 5, 1140L),
        DemoFamilySeed("fam_13", "Bollywood Beats", 16, 1, 4, 990L),
        DemoFamilySeed("fam_14", "Moonlight Vibes", 15, 4, 4, 880L),
        DemoFamilySeed("fam_15", "Laugh Factory", 14, 0, 4, 760L),
        DemoFamilySeed("fam_16", "Phoenix Rising", 13, 3, 3, 670L),
        DemoFamilySeed("fam_17", "Velvet Notes", 12, 5, 3, 590L),
        DemoFamilySeed("fam_18", "Silent Poets", 11, 2, 3, 510L),
        DemoFamilySeed("fam_19", "Friendship Forever", 10, 4, 2, 430L),
        DemoFamilySeed("fam_20", "Acoustic Hub", 9, 0, 2, 360L),
        DemoFamilySeed("fam_21", "Night Owls", 8, 1, 2, 290L),
        DemoFamilySeed("fam_22", "Dream Chasers", 7, 3, 2, 230L),
        DemoFamilySeed("fam_23", "Harmony Clan", 6, 5, 1, 180L),
        DemoFamilySeed("fam_24", "Fresh Beats", 5, 2, 1, 120L)
    )

    val initialMoments: List<MomentPost> = listOf(
        MomentPost(
            id = "moment_1",
            authorId = "user_1",
            authorName = "Aarav Sharma",
            authorUid = "1002",
            authorLevel = 9,
            authorAvatarIndex = 0,
            authorFrameId = "frame_vip_5",
            caption = "Aaj raat 10 baje Midnight Acoustic Jam me naya guitar cover bajega! Sab log room me zaroor aana 🎸✨",
            photoFilePath = null,
            photoPresetIndex = 0,
            timeLabel = "12 min pehle",
            likesCount = 128,
            isLikedByMe = false,
            giftCount = 19,
            shareCount = 14,
            comments = listOf(
                MomentComment("c1", "user_4", "Zoya Sheikh", "1005", 5, "Main zaroor aaungi! Meri request ready rakhna 🔥", "8 min pehle"),
                MomentComment("c2", "user_2", "Kabir Khan", "1003", 2, "Kamaal ki vibe rehti hai bhai tumhare room me", "4 min pehle")
            )
        ),
        MomentPost(
            id = "moment_2",
            authorId = "user_2",
            authorName = "Kabir Khan",
            authorUid = "1003",
            authorLevel = 10,
            authorAvatarIndex = 2,
            authorFrameId = "frame_vip_6",
            caption = "\"Waqt ne sikhaya hai khamosh rehna, warna alfaaz aaj bhi toofan rakhte hain...\" Nayi shayari aaj ke live ke liye ❤️🎙️",
            photoFilePath = null,
            photoPresetIndex = 1,
            timeLabel = "35 min pehle",
            likesCount = 246,
            isLikedByMe = false,
            giftCount = 42,
            shareCount = 31,
            comments = listOf(
                MomentComment("c3", "user_8", "Ishaan Malhotra", "1009", 4, "Wah wah! Dil jeet liya bhai 👏", "20 min pehle")
            )
        ),
        MomentPost(
            id = "moment_3",
            authorId = "user_4",
            authorName = "Zoya Sheikh",
            authorUid = "1005",
            authorLevel = 8,
            authorAvatarIndex = 5,
            authorFrameId = "frame_vip_2",
            caption = "Aaj ke Bollywood Unplugged session me kis song ka duet sunna chahoge? Comment me batao! 🎤💜",
            photoFilePath = null,
            photoPresetIndex = 2,
            timeLabel = "1 ghante pehle",
            likesCount = 184,
            isLikedByMe = false,
            giftCount = 27,
            shareCount = 18,
            comments = listOf(
                MomentComment("c4", "user_3", "Riya Verma", "1004", 1, "Tum Hi Ho unplugged please! 😍", "42 min pehle")
            )
        ),
        MomentPost(
            id = "moment_4",
            authorId = "user_3",
            authorName = "Riya Verma",
            authorUid = "1004",
            authorLevel = 7,
            authorAvatarIndex = 1,
            authorFrameId = "frame_vip_3",
            caption = "Weekend Roast Battle ke liye mic seats garam hain 😂 Kaun aayega aaj stage par?",
            photoFilePath = null,
            photoPresetIndex = 3,
            timeLabel = "3 ghante pehle",
            likesCount = 95,
            isLikedByMe = false,
            giftCount = 11,
            shareCount = 9,
            comments = emptyList()
        )
    )

    private val demoEvents: List<RankingEventRecord> by lazy {
        buildList {
            // Generate structured contribution ledger records per user, room & family
            allUsersForLookup.forEachIndexed { idx, user ->
                val tierScore = ((24 - idx) * 280L) + ((user.followersCount / 40L) % 500L)
                // Gift Ranking events
                add(RankingEventRecord(user.id, "gift", RankingPeriod.TODAY, tierScore))
                add(RankingEventRecord(user.id, "gift", RankingPeriod.THIS_WEEK, tierScore * 4))
                add(RankingEventRecord(user.id, "gift", RankingPeriod.THIS_MONTH, tierScore * 14))
                // Wealth Ranking events
                val wealthDaily = ((24 - idx) * 340L) + (idx % 3) * 120L
                add(RankingEventRecord(user.id, "wealth", RankingPeriod.TODAY, wealthDaily))
                add(RankingEventRecord(user.id, "wealth", RankingPeriod.THIS_WEEK, wealthDaily * 3))
                add(RankingEventRecord(user.id, "wealth", RankingPeriod.THIS_MONTH, wealthDaily * 11))
                // Host Ranking events
                val hostDaily = ((24 - idx) * 195L) + if (user.isTrending) 600L else 0L
                add(RankingEventRecord(user.id, "host", RankingPeriod.TODAY, hostDaily))
                add(RankingEventRecord(user.id, "host", RankingPeriod.THIS_WEEK, hostDaily * 5))
                add(RankingEventRecord(user.id, "host", RankingPeriod.THIS_MONTH, hostDaily * 16))
            }

            // Room Ranking events
            (DummyData.initialLiveRooms + extraRankingRooms).forEachIndexed { idx, room ->
                val roomDaily = ((25 - idx) * 310L) + (room.seatCount * 25L)
                add(RankingEventRecord(room.id, "room", RankingPeriod.TODAY, roomDaily))
                add(RankingEventRecord(room.id, "room", RankingPeriod.THIS_WEEK, roomDaily * 4))
                add(RankingEventRecord(room.id, "room", RankingPeriod.THIS_MONTH, roomDaily * 12))
            }

            // Family Ranking events
            demoFamilies.forEach { fam ->
                add(RankingEventRecord(fam.id, "family", RankingPeriod.TODAY, fam.baseDaily))
                add(RankingEventRecord(fam.id, "family", RankingPeriod.THIS_WEEK, fam.baseDaily * 5))
                add(RankingEventRecord(fam.id, "family", RankingPeriod.THIS_MONTH, fam.baseDaily * 18))
            }
        }
    }

    fun frameColorsForId(frameId: String?): List<Color> {
        val item = ProfileStoreData.frameItemById(frameId)
        return if (item != null && item.colorHexList.isNotEmpty()) {
            item.colorHexList.map { Color(it) }
        } else {
            listOf(Color(0xFF9333EA), Color(0xFFEC4899), Color(0xFFF97316))
        }
    }

    private fun frameColorsForRank(index: Int, option: RankingOption): List<Color> {
        return when (index) {
            0 -> listOf(Color(0xFFFBBF24), Color(0xFFF59E0B), Color(0xFFFEF08A)) // Gold Crown
            1 -> listOf(Color(0xFFE2E8F0), Color(0xFF94A3B8), Color(0xFFCBD5E1)) // Silver
            2 -> listOf(Color(0xFFD97706), Color(0xFF92400E), Color(0xFFFDBA74)) // Bronze
            else -> option.frameColorsByTier
        }
    }

    /**
     * Real Ranking Aggregation Engine:
     * Combines event records for [period] (cumulative TODAY -> THIS_WEEK -> THIS_MONTH)
     * plus live local scores (moments gift boosts, wealth XP, family points), sorts descending,
     * assigns 1-based rank, and extracts [LeaderboardResult.myEntry].
     */
    fun computeLeaderboard(
        option: RankingOption,
        period: RankingPeriod,
        activeRooms: List<LiveRoom>,
        currentProfile: UserProfile,
        familyState: FamilyState?,
        giftScoreBoosts: Map<String, Long>,
        myGiftActivityScore: Long
    ): LeaderboardResult {
        val includedPeriods = when (period) {
            RankingPeriod.TODAY -> setOf(RankingPeriod.TODAY)
            RankingPeriod.THIS_WEEK -> setOf(RankingPeriod.TODAY, RankingPeriod.THIS_WEEK)
            RankingPeriod.THIS_MONTH -> setOf(RankingPeriod.TODAY, RankingPeriod.THIS_WEEK, RankingPeriod.THIS_MONTH)
        }

        val aggregatedEvents = demoEvents
            .asSequence()
            .filter { it.rankingId == option.id && it.period in includedPeriods }
            .groupingBy { it.entityId }
            .fold(0L) { acc, rec -> acc + rec.delta }

        return when (option.kind) {
            RankingKind.USER -> computeUserLeaderboard(
                option = option,
                period = period,
                aggregatedEvents = aggregatedEvents,
                currentProfile = currentProfile,
                giftScoreBoosts = giftScoreBoosts,
                myGiftActivityScore = myGiftActivityScore
            )
            RankingKind.ROOM -> computeRoomLeaderboard(
                option = option,
                period = period,
                aggregatedEvents = aggregatedEvents,
                activeRooms = activeRooms,
                currentProfile = currentProfile
            )
            RankingKind.FAMILY -> computeFamilyLeaderboard(
                option = option,
                period = period,
                aggregatedEvents = aggregatedEvents,
                currentProfile = currentProfile,
                familyState = familyState
            )
        }
    }

    private fun computeUserLeaderboard(
        option: RankingOption,
        period: RankingPeriod,
        aggregatedEvents: Map<String, Long>,
        currentProfile: UserProfile,
        giftScoreBoosts: Map<String, Long>,
        myGiftActivityScore: Long
    ): LeaderboardResult {
        val rawRows = allUsersForLookup.mapIndexed { idx, user ->
            val baseScore = aggregatedEvents[user.id] ?: 0L
            val liveBoost = if (option.id == "gift") giftScoreBoosts[user.id] ?: 0L else 0L
            val totalScore = baseScore + liveBoost
            val lv = (10 - (idx / 3)).coerceIn(2, 10)
            RankedEntry(
                rank = 0,
                entityId = user.id,
                title = user.name,
                subtitle = "UID: ${user.uid}",
                uid = user.uid,
                level = lv,
                avatarIndex = user.avatarIndex,
                frameColors = option.frameColorsByTier,
                score = totalScore,
                user = user,
                isCurrentUser = false
            )
        }.toMutableList()

        val myUid = currentProfile.uid.ifBlank { "1001" }
        val myScore = when (option.id) {
            "gift" -> myGiftActivityScore
            "wealth" -> currentProfile.wealthXp.toLong()
            "host" -> (currentProfile.followers * 10L) + myGiftActivityScore / 2L
            else -> myGiftActivityScore
        }
        val myFrame = frameColorsForId(currentProfile.equippedFrameId)
        rawRows.add(
            RankedEntry(
                rank = 0,
                entityId = RoomController.LOCAL_USER_ID,
                title = currentProfile.name.ifBlank { "Aura User" },
                subtitle = "UID: $myUid",
                uid = myUid,
                level = currentProfile.level,
                avatarIndex = currentProfile.avatarIndex,
                frameColors = myFrame,
                score = myScore,
                isCurrentUser = true
            )
        )

        val sorted = rawRows
            .sortedWith(compareByDescending<RankedEntry> { it.score }.thenBy { if (it.isCurrentUser) 1 else 0 })
            .mapIndexed { idx, entry ->
                entry.copy(
                    rank = idx + 1,
                    frameColors = if (entry.isCurrentUser && currentProfile.equippedFrameId != null) {
                        myFrame
                    } else {
                        frameColorsForRank(idx, option)
                    }
                )
            }

        val myEntry = sorted.first { it.isCurrentUser }
        return LeaderboardResult(option = option, period = period, entries = sorted, myEntry = myEntry)
    }

    private fun computeRoomLeaderboard(
        option: RankingOption,
        period: RankingPeriod,
        aggregatedEvents: Map<String, Long>,
        activeRooms: List<LiveRoom>,
        currentProfile: UserProfile
    ): LeaderboardResult {
        val mergedRooms = (activeRooms + extraRankingRooms)
            .distinctBy { it.id }

        val rawRows = mergedRooms.mapIndexed { idx, room ->
            val baseScore = aggregatedEvents[room.id] ?: ((room.seatCount * 20L) + if (room.isUserCreated) 140L else 60L)
            val isMine = room.ownerId == RoomController.LOCAL_USER_ID
            RankedEntry(
                rank = 0,
                entityId = room.id,
                title = room.name,
                subtitle = "Room ID: ${room.uid}",
                uid = room.uid,
                level = room.seatCount,
                avatarIndex = room.hostAvatarIndex,
                frameColors = option.frameColorsByTier,
                score = baseScore,
                livePeopleLabel = "${room.listenerCount} andar",
                roomEmoji = room.emoji,
                room = room,
                isCurrentUser = isMine
            )
        }.toMutableList()

        val hasMyRoom = rawRows.any { it.isCurrentUser }
        if (!hasMyRoom) {
            val myUid = currentProfile.uid.ifBlank { "1001" }
            rawRows.add(
                RankedEntry(
                    rank = 0,
                    entityId = "my_personal_room",
                    title = "${currentProfile.name.ifBlank { "Mera" }} ka Room",
                    subtitle = "Room ID: $myUid",
                    uid = myUid,
                    level = currentProfile.level,
                    avatarIndex = currentProfile.avatarIndex,
                    frameColors = frameColorsForId(currentProfile.equippedFrameId),
                    score = 0L,
                    livePeopleLabel = "Abhi Live nahi",
                    roomEmoji = "🎙️",
                    room = null,
                    isCurrentUser = true
                )
            )
        }

        val sorted = rawRows
            .sortedWith(compareByDescending<RankedEntry> { it.score }.thenBy { if (it.isCurrentUser) 1 else 0 })
            .mapIndexed { idx, entry ->
                entry.copy(
                    rank = idx + 1,
                    frameColors = frameColorsForRank(idx, option)
                )
            }

        val myEntry = sorted.first { it.isCurrentUser }
        return LeaderboardResult(option = option, period = period, entries = sorted, myEntry = myEntry)
    }

    private fun computeFamilyLeaderboard(
        option: RankingOption,
        period: RankingPeriod,
        aggregatedEvents: Map<String, Long>,
        currentProfile: UserProfile,
        familyState: FamilyState?
    ): LeaderboardResult {
        val rawRows = demoFamilies.map { fam ->
            val score = aggregatedEvents[fam.id] ?: fam.baseDaily
            RankedEntry(
                rank = 0,
                entityId = fam.id,
                title = fam.name,
                subtitle = "${fam.memberCount} Members",
                uid = "",
                level = fam.level,
                avatarIndex = fam.avatarIndex,
                frameColors = option.frameColorsByTier,
                score = score,
                memberCount = fam.memberCount,
                isCurrentUser = false
            )
        }.toMutableList()

        val myFamilyEntry = if (familyState != null) {
            RankedEntry(
                rank = 0,
                entityId = "my_family",
                title = familyState.name,
                subtitle = "${familyState.members.size} Members",
                uid = currentProfile.uid.ifBlank { "1001" },
                level = currentProfile.level,
                avatarIndex = currentProfile.avatarIndex,
                frameColors = frameColorsForId(currentProfile.equippedFrameId),
                score = familyState.points.toLong(),
                memberCount = familyState.members.size,
                isCurrentUser = true
            )
        } else {
            RankedEntry(
                rank = 0,
                entityId = "no_family",
                title = "Abhi koi Family nahi",
                subtitle = "Profile > Family se join karo",
                uid = currentProfile.uid.ifBlank { "1001" },
                level = currentProfile.level,
                avatarIndex = currentProfile.avatarIndex,
                frameColors = option.frameColorsByTier,
                score = 0L,
                memberCount = 0,
                isCurrentUser = true
            )
        }
        rawRows.add(myFamilyEntry)

        val sorted = rawRows
            .sortedWith(compareByDescending<RankedEntry> { it.score }.thenBy { if (it.isCurrentUser) 1 else 0 })
            .mapIndexed { idx, entry ->
                entry.copy(
                    rank = idx + 1,
                    frameColors = frameColorsForRank(idx, option)
                )
            }

        val myEntry = sorted.first { it.isCurrentUser }
        return LeaderboardResult(option = option, period = period, entries = sorted, myEntry = myEntry)
    }
}
