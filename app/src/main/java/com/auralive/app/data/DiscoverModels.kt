package com.auralive.app.data

import androidx.compose.ui.graphics.Color
import com.auralive.app.room.RoomController

enum class RankingKind {
    USER,
    ROOM,
    FAMILY
}

enum class RankingPeriod(val enLabel: String, val hiLabel: String) {
    TODAY("Today", "आज"),
    THIS_WEEK("This Week", "इस हफ्ते"),
    THIS_MONTH("This Month", "इस महीने");

    fun displayLabel(): String = runtimeStr(enLabel, hiLabel)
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
    val authorAvatarUrl: String = "",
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
            metricLabel = "Family Points",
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
        MomentGiftItem("mg_heart", "Heartfelt", "💖", 25, "gifts/dil_se.svga"),
        MomentGiftItem("mg_mic", "Golden Mic", "🎤", 60, "gifts/golden_mic.svga"),
        MomentGiftItem("mg_crown", "King Crown", "👑", 100, "gifts/king_crown.svga"),
        MomentGiftItem("mg_rocket", "Rocket", "🚀", 200, "gifts/rocket.svga"),
        MomentGiftItem("mg_castle", "Castle", "🏰", 350, "gifts/castle.svga")
    )

    val allUsersForLookup: List<DiscoverUser> = emptyList()

    fun findUserById(userId: String): DiscoverUser? {
        return allUsersForLookup.firstOrNull { it.id == userId }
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
     * Aggregates real active rooms, current user scores, and joined family data without fake/dummy users.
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
        return when (option.kind) {
            RankingKind.USER -> computeUserLeaderboard(
                option = option,
                period = period,
                currentProfile = currentProfile,
                myGiftActivityScore = myGiftActivityScore
            )
            RankingKind.ROOM -> computeRoomLeaderboard(
                option = option,
                period = period,
                activeRooms = activeRooms,
                currentProfile = currentProfile
            )
            RankingKind.FAMILY -> computeFamilyLeaderboard(
                option = option,
                period = period,
                currentProfile = currentProfile,
                familyState = familyState
            )
        }
    }

    private fun computeUserLeaderboard(
        option: RankingOption,
        period: RankingPeriod,
        currentProfile: UserProfile,
        myGiftActivityScore: Long
    ): LeaderboardResult {
        val myUid = currentProfile.uid.ifBlank { "1001" }
        val myScore = when (option.id) {
            "gift" -> myGiftActivityScore
            "wealth" -> currentProfile.wealthXp.toLong()
            "host" -> (currentProfile.followers * 10L) + myGiftActivityScore / 2L
            else -> myGiftActivityScore
        }
        val myFrame = frameColorsForId(currentProfile.equippedFrameId)
        val myEntry = RankedEntry(
            rank = if (myScore > 0L) 1 else 0,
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
        val entries = if (myScore > 0L) listOf(myEntry) else emptyList()
        return LeaderboardResult(option = option, period = period, entries = entries, myEntry = myEntry)
    }

    private fun computeRoomLeaderboard(
        option: RankingOption,
        period: RankingPeriod,
        activeRooms: List<LiveRoom>,
        currentProfile: UserProfile
    ): LeaderboardResult {
        val sorted = activeRooms
            .mapIndexed { _, room ->
                val score = (room.seatCount * 20L) + if (room.isUserCreated) 140L else 60L
                RankedEntry(
                    rank = 0,
                    entityId = room.id,
                    title = room.name,
                    subtitle = "Room ID: ${room.uid}",
                    uid = room.uid,
                    level = room.seatCount,
                    avatarIndex = room.hostAvatarIndex,
                    frameColors = option.frameColorsByTier,
                    score = score,
                    livePeopleLabel = "${room.listenerCount} ${runtimeStr("inside", "अंदर")}",
                    roomEmoji = room.emoji,
                    room = room,
                    isCurrentUser = room.ownerId == RoomController.LOCAL_USER_ID
                )
            }
            .sortedByDescending { it.score }
            .mapIndexed { idx, entry ->
                entry.copy(
                    rank = idx + 1,
                    frameColors = frameColorsForRank(idx, option)
                )
            }

        val myUid = currentProfile.uid.ifBlank { "1001" }
        val myEntry = sorted.firstOrNull { it.isCurrentUser } ?: RankedEntry(
            rank = 0,
            entityId = "my_personal_room",
            title = "${currentProfile.name.ifBlank { runtimeStr("My", "मेरा") }}'s Room",
            subtitle = "Room ID: $myUid",
            uid = myUid,
            level = currentProfile.level,
            avatarIndex = currentProfile.avatarIndex,
            frameColors = frameColorsForId(currentProfile.equippedFrameId),
            score = 0L,
            livePeopleLabel = runtimeStr("Not live right now", "अभी लाइव नहीं"),
            roomEmoji = "🎙️",
            room = null,
            isCurrentUser = true
        )
        return LeaderboardResult(option = option, period = period, entries = sorted, myEntry = myEntry)
    }

    private fun computeFamilyLeaderboard(
        option: RankingOption,
        period: RankingPeriod,
        currentProfile: UserProfile,
        familyState: FamilyState?
    ): LeaderboardResult {
        if (familyState == null) {
            val myUid = currentProfile.uid.ifBlank { "1001" }
            val myEntry = RankedEntry(
                rank = 0,
                entityId = "no_family",
                title = runtimeStr("No Family yet", "अभी कोई फैमिली नहीं"),
                subtitle = runtimeStr("Join from Profile > Family", "प्रोफ़ाइल > फैमिली से जुड़ें"),
                uid = myUid,
                level = currentProfile.level,
                avatarIndex = currentProfile.avatarIndex,
                frameColors = option.frameColorsByTier,
                score = 0L,
                memberCount = 0,
                isCurrentUser = true
            )
            return LeaderboardResult(option = option, period = period, entries = emptyList(), myEntry = myEntry)
        }

        val myFamilyEntry = RankedEntry(
            rank = 1,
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
        return LeaderboardResult(
            option = option,
            period = period,
            entries = listOf(myFamilyEntry),
            myEntry = myFamilyEntry
        )
    }
}
