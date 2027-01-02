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
    val avatarUrl: String = "",
    val equippedFrameId: String? = null,
    val frameColors: List<Color>,
    val score: Long,
    val memberCount: Int = 0,
    val livePeopleLabel: String = "",
    val roomEmoji: String = "🎙️",
    val room: LiveRoom? = null,
    val user: DiscoverUser? = null,
    val isCurrentUser: Boolean = false,
    val isHiddenFromRanking: Boolean = false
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
    val isReported: Boolean = false,
    val country: String = ""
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
     * Aggregates live Firebase users, rooms, and families alongside local session updates.
     */
    fun computeLeaderboard(
        option: RankingOption,
        period: RankingPeriod,
        activeRooms: List<LiveRoom>,
        currentProfile: UserProfile,
        familyState: FamilyState?,
        giftScoreBoosts: Map<String, Long>,
        myGiftActivityScore: Long,
        remoteUsers: List<FirebaseUserRankRecord> = emptyList(),
        remoteFamilies: List<FirebaseFamilyRankRecord> = emptyList(),
        roomStatsMap: Map<String, FirebaseRoomStatRecord> = emptyMap(),
        myAuthUid: String = ""
    ): LeaderboardResult {
        return when (option.kind) {
            RankingKind.USER -> computeUserLeaderboard(
                option = option,
                period = period,
                currentProfile = currentProfile,
                myGiftActivityScore = myGiftActivityScore,
                giftScoreBoosts = giftScoreBoosts,
                remoteUsers = remoteUsers,
                myAuthUid = myAuthUid
            )
            RankingKind.ROOM -> computeRoomLeaderboard(
                option = option,
                period = period,
                activeRooms = activeRooms,
                currentProfile = currentProfile,
                remoteUsers = remoteUsers,
                roomStatsMap = roomStatsMap
            )
            RankingKind.FAMILY -> computeFamilyLeaderboard(
                option = option,
                period = period,
                currentProfile = currentProfile,
                familyState = familyState,
                remoteFamilies = remoteFamilies,
                remoteUsers = remoteUsers
            )
        }
    }

    private fun computeUserLeaderboard(
        option: RankingOption,
        period: RankingPeriod,
        currentProfile: UserProfile,
        myGiftActivityScore: Long,
        giftScoreBoosts: Map<String, Long>,
        remoteUsers: List<FirebaseUserRankRecord>,
        myAuthUid: String = ""
    ): LeaderboardResult {
        val myUid = currentProfile.uid.ifBlank { "1001" }
        val myCountry = currentProfile.country.trim()
        val isCurrentUserHidden = remoteUsers.any { rec ->
            rec.hiddenFromRanking && (
                (myUid.isNotBlank() && rec.uid == myUid) ||
                    (myAuthUid.isNotBlank() && rec.userId == myAuthUid)
                )
        }
        val dedupedRemote = remoteUsers
            .filter { !it.hiddenFromRanking }
            .filter { myCountry.isBlank() || it.country.isBlank() || it.country.equals(myCountry, ignoreCase = true) }
            .groupBy { it.uid.ifBlank { it.userId } }
            .values
            .map { group ->
                group.maxByOrNull { it.wealthXp + it.giftTotal + it.hostTotal + if (!it.userId.startsWith("uid_")) 1L else 0L }
                    ?: group.first()
            }

        val combinedEntries = mutableListOf<RankedEntry>()
        var foundCurrentUser = false

        dedupedRemote.forEach { rec ->
            val isMe = rec.uid == myUid
            if (isMe) foundCurrentUser = true
            val resolvedName = if (isMe) currentProfile.name.ifBlank { rec.name } else rec.name
            val resolvedAvatar = if (isMe) currentProfile.avatarUrl.ifBlank { rec.avatarUrl } else rec.avatarUrl
            val resolvedFrame = if (isMe) currentProfile.equippedFrameId ?: rec.equippedFrameId else rec.equippedFrameId
            val resolvedLevel = if (isMe) maxOf(currentProfile.level, rec.level) else rec.level
            val boost = giftScoreBoosts[rec.userId] ?: giftScoreBoosts[rec.uid] ?: 0L

            val score = when (option.id) {
                "gift" -> {
                    val base = when (period) {
                        RankingPeriod.TODAY -> rec.giftToday
                        RankingPeriod.THIS_WEEK -> rec.giftWeek
                        RankingPeriod.THIS_MONTH -> maxOf(rec.giftMonth, rec.giftTotal)
                    }
                    val meFloor = if (isMe) myGiftActivityScore else 0L
                    maxOf(base, meFloor) + boost
                }
                "wealth" -> {
                    val base = when (period) {
                        RankingPeriod.TODAY -> rec.wealthToday
                        RankingPeriod.THIS_WEEK -> rec.wealthWeek
                        RankingPeriod.THIS_MONTH -> maxOf(rec.wealthMonth, rec.wealthXp)
                    }
                    val meFloor = if (isMe) currentProfile.wealthXp.toLong() else 0L
                    maxOf(base, meFloor)
                }
                "host" -> {
                    val baseHost = when (period) {
                        RankingPeriod.TODAY -> rec.hostToday
                        RankingPeriod.THIS_WEEK -> rec.hostWeek
                        RankingPeriod.THIS_MONTH -> maxOf(rec.hostMonth, rec.hostTotal)
                    }
                    val followers = if (isMe) maxOf(currentProfile.followers, rec.followersCount) else rec.followersCount
                    baseHost + (followers * 10L) + boost
                }
                else -> maxOf(rec.giftTotal, if (isMe) myGiftActivityScore else 0L)
            }

            val discoverUser = if (isMe) null else DiscoverUser(
                id = rec.userId,
                name = resolvedName,
                bio = "Aura Live User • Lv.$resolvedLevel",
                uid = rec.uid,
                category = "All",
                followersCount = rec.followersCount,
                followingCount = 0,
                avatarIndex = 0,
                isTrending = score > 0L,
                isOnline = true,
                avatarUrl = resolvedAvatar,
                equippedFrameId = resolvedFrame
            )

            combinedEntries.add(
                RankedEntry(
                    rank = 0,
                    entityId = if (isMe) RoomController.LOCAL_USER_ID else rec.userId,
                    title = resolvedName.ifBlank { "Aura User" },
                    subtitle = "UID: ${rec.uid}",
                    uid = rec.uid,
                    level = resolvedLevel,
                    avatarIndex = if (isMe) currentProfile.avatarIndex else 0,
                    avatarUrl = resolvedAvatar,
                    equippedFrameId = resolvedFrame,
                    frameColors = frameColorsForId(resolvedFrame),
                    score = score,
                    user = discoverUser,
                    isCurrentUser = isMe
                )
            )
        }

        val mySelfScore = when (option.id) {
            "gift" -> myGiftActivityScore
            "wealth" -> currentProfile.wealthXp.toLong()
            "host" -> (currentProfile.followers * 10L)
            else -> myGiftActivityScore
        }
        val selfFallbackEntry = RankedEntry(
            rank = 0,
            entityId = RoomController.LOCAL_USER_ID,
            title = currentProfile.name.ifBlank { "Aura User" },
            subtitle = "UID: $myUid",
            uid = myUid,
            level = currentProfile.level,
            avatarIndex = currentProfile.avatarIndex,
            avatarUrl = currentProfile.avatarUrl,
            equippedFrameId = currentProfile.equippedFrameId,
            frameColors = frameColorsForId(currentProfile.equippedFrameId),
            score = mySelfScore,
            isCurrentUser = true,
            isHiddenFromRanking = isCurrentUserHidden
        )

        if (!foundCurrentUser && !isCurrentUserHidden) {
            combinedEntries.add(selfFallbackEntry)
        }

        val sorted = combinedEntries
            .filter { it.score > 0L || (it.isCurrentUser && combinedEntries.size <= 1 && it.score > 0L) }
            .sortedWith(compareByDescending<RankedEntry> { it.score }.thenByDescending { it.level })
            .mapIndexed { idx, entry ->
                entry.copy(
                    rank = idx + 1,
                    frameColors = frameColorsForRank(idx, option)
                )
            }

        val myEntry = if (isCurrentUserHidden) {
            selfFallbackEntry.copy(rank = 0, isHiddenFromRanking = true)
        } else {
            sorted.firstOrNull { it.isCurrentUser }
                ?: combinedEntries.firstOrNull { it.isCurrentUser }
                ?: selfFallbackEntry
        }
        return LeaderboardResult(option = option, period = period, entries = sorted, myEntry = myEntry)
    }

    private fun computeRoomLeaderboard(
        option: RankingOption,
        period: RankingPeriod,
        activeRooms: List<LiveRoom>,
        currentProfile: UserProfile,
        remoteUsers: List<FirebaseUserRankRecord> = emptyList(),
        roomStatsMap: Map<String, FirebaseRoomStatRecord> = emptyMap()
    ): LeaderboardResult {
        val myCountry = currentProfile.country.trim()
        val myUid = currentProfile.uid.ifBlank { "1001" }
        val hiddenUids = remoteUsers.filter { it.hiddenFromRanking }.mapNotNull { it.uid.ifBlank { null } }.toSet()
        val hiddenUserIds = remoteUsers.filter { it.hiddenFromRanking }.map { it.userId }.toSet()

        fun isRoomHidden(room: LiveRoom): Boolean {
            if (room.hiddenFromRanking) return true
            if (roomStatsMap[room.id]?.hiddenFromRanking == true) return true
            if (room.ownerUid.isNotBlank() && room.ownerUid in hiddenUids) return true
            val rawOwner = room.ownerId.removePrefix("owner_").trim()
            if (rawOwner.isNotBlank() && rawOwner in hiddenUserIds) return true
            return false
        }

        val sorted = activeRooms
            .filter { !it.isBlocked && !isRoomHidden(it) }
            .filter { myCountry.isBlank() || it.country.isBlank() || it.country.equals(myCountry, ignoreCase = true) }
            .map { room ->
                val stat = roomStatsMap[room.id]
                val periodHeat = when (period) {
                    RankingPeriod.TODAY -> maxOf(room.giftScoreToday, stat?.giftScoreToday ?: 0L)
                    RankingPeriod.THIS_WEEK -> maxOf(room.giftScoreWeek, stat?.giftScoreWeek ?: 0L)
                    RankingPeriod.THIS_MONTH -> maxOf(room.giftScoreMonth, room.giftScoreTotal, stat?.giftScoreMonth ?: 0L, stat?.giftScoreTotal ?: 0L)
                }
                val livePeopleBonus = if (room.isLive) {
                    RoomCatalog.parseListenerCount(room.listenerCount).coerceAtLeast(1L) * 50L
                } else {
                    0L
                }
                val score = periodHeat + livePeopleBonus
                RankedEntry(
                    rank = 0,
                    entityId = room.id,
                    title = room.name,
                    subtitle = "Room ID: ${room.uid}",
                    uid = room.uid,
                    level = room.seatCount,
                    avatarIndex = room.hostAvatarIndex,
                    avatarUrl = room.hostAvatarUrl,
                    equippedFrameId = room.hostFrameId,
                    frameColors = option.frameColorsByTier,
                    score = score,
                    livePeopleLabel = if (room.isLive) {
                        "${room.listenerCount} ${runtimeStr("inside", "अंदर")}"
                    } else {
                        runtimeStr("Offline", "ऑफ़लाइन")
                    },
                    roomEmoji = room.emoji,
                    room = room,
                    isCurrentUser = room.ownerId == RoomController.LOCAL_USER_ID
                )
            }
            .sortedWith(
                compareByDescending<RankedEntry> { it.score }
                    .thenByDescending { it.room?.isLive == true }
                    .thenByDescending { RoomCatalog.parseListenerCount(it.room?.listenerCount ?: "0") }
            )
            .mapIndexed { idx, entry ->
                entry.copy(
                    rank = idx + 1,
                    frameColors = frameColorsForRank(idx, option)
                )
            }

        val myOwnedRoom = activeRooms.firstOrNull {
            it.ownerId == RoomController.LOCAL_USER_ID || (myUid.isNotBlank() && it.ownerUid == myUid)
        }
        val isMyRoomHidden = (myOwnedRoom != null && isRoomHidden(myOwnedRoom)) || (myUid in hiddenUids)
        val myEntry = if (isMyRoomHidden) {
            RankedEntry(
                rank = 0,
                entityId = myOwnedRoom?.id ?: "my_personal_room",
                title = myOwnedRoom?.name ?: "${currentProfile.name.ifBlank { runtimeStr("My", "मेरा") }}'s Room",
                subtitle = "Room ID: ${myOwnedRoom?.uid ?: myUid}",
                uid = myOwnedRoom?.uid ?: myUid,
                level = currentProfile.level,
                avatarIndex = currentProfile.avatarIndex,
                avatarUrl = currentProfile.avatarUrl,
                equippedFrameId = currentProfile.equippedFrameId,
                frameColors = frameColorsForId(currentProfile.equippedFrameId),
                score = 0L,
                livePeopleLabel = "Ranking me nahi",
                roomEmoji = myOwnedRoom?.emoji ?: "🎙️",
                room = myOwnedRoom,
                isCurrentUser = true,
                isHiddenFromRanking = true
            )
        } else {
            sorted.firstOrNull { it.isCurrentUser } ?: RankedEntry(
                rank = 0,
                entityId = "my_personal_room",
                title = "${currentProfile.name.ifBlank { runtimeStr("My", "मेरा") }}'s Room",
                subtitle = "Room ID: $myUid",
                uid = myUid,
                level = currentProfile.level,
                avatarIndex = currentProfile.avatarIndex,
                avatarUrl = currentProfile.avatarUrl,
                equippedFrameId = currentProfile.equippedFrameId,
                frameColors = frameColorsForId(currentProfile.equippedFrameId),
                score = 0L,
                livePeopleLabel = runtimeStr("Not live right now", "अभी लाइव नहीं"),
                roomEmoji = "🎙️",
                room = null,
                isCurrentUser = true
            )
        }
        return LeaderboardResult(option = option, period = period, entries = sorted, myEntry = myEntry)
    }

    private fun computeFamilyLeaderboard(
        option: RankingOption,
        period: RankingPeriod,
        currentProfile: UserProfile,
        familyState: FamilyState?,
        remoteFamilies: List<FirebaseFamilyRankRecord>,
        remoteUsers: List<FirebaseUserRankRecord> = emptyList()
    ): LeaderboardResult {
        val myCountry = currentProfile.country.trim()
        val myUid = currentProfile.uid.ifBlank { "1001" }
        val myFamNameKey = familyState?.name?.trim()?.lowercase().orEmpty()
        val hiddenLeaderUids = remoteUsers.filter { it.hiddenFromRanking }.mapNotNull { it.uid.ifBlank { null } }.toSet()
        val entriesMap = linkedMapOf<String, RankedEntry>()
        var isMyFamilyHidden = myUid in hiddenLeaderUids

        remoteFamilies
            .filter { myCountry.isBlank() || it.country.isBlank() || it.country.equals(myCountry, ignoreCase = true) }
            .forEach { rf ->
                val key = rf.name.trim().lowercase()
                val isMine = myFamNameKey.isNotBlank() && key == myFamNameKey
                val hiddenByAdmin = rf.hiddenFromRanking || rf.isBlocked ||
                    (rf.leaderUid.isNotBlank() && rf.leaderUid in hiddenLeaderUids)
                if (hiddenByAdmin) {
                    if (isMine) isMyFamilyHidden = true
                    return@forEach
                }
                val periodPts = when (period) {
                    RankingPeriod.TODAY -> rf.pointsToday
                    RankingPeriod.THIS_WEEK -> rf.pointsWeek
                    RankingPeriod.THIS_MONTH -> maxOf(rf.pointsMonth, rf.pointsTotal)
                }
                val effectivePts = if (isMine && familyState != null) {
                    maxOf(periodPts, familyState.points.toLong())
                } else {
                    periodPts
                }
                entriesMap[key] = RankedEntry(
                    rank = 0,
                    entityId = rf.id,
                    title = rf.name,
                    subtitle = "${rf.memberCount} Members",
                    uid = rf.leaderUid,
                    level = if (isMine) currentProfile.level else 1,
                    avatarIndex = 0,
                    avatarUrl = rf.leaderAvatarUrl,
                    equippedFrameId = rf.leaderFrameId,
                    frameColors = frameColorsForId(rf.leaderFrameId),
                    score = effectivePts,
                    memberCount = rf.memberCount,
                    isCurrentUser = isMine
                )
            }

        if (!isMyFamilyHidden && familyState != null && myFamNameKey.isNotBlank() && !entriesMap.containsKey(myFamNameKey)) {
            entriesMap[myFamNameKey] = RankedEntry(
                rank = 0,
                entityId = "my_family",
                title = familyState.name,
                subtitle = "${familyState.members.size} Members",
                uid = myUid,
                level = currentProfile.level,
                avatarIndex = currentProfile.avatarIndex,
                avatarUrl = currentProfile.avatarUrl,
                equippedFrameId = currentProfile.equippedFrameId,
                frameColors = frameColorsForId(currentProfile.equippedFrameId),
                score = familyState.points.toLong(),
                memberCount = familyState.members.size,
                isCurrentUser = true
            )
        }

        val sorted = entriesMap.values
            .sortedByDescending { it.score }
            .mapIndexed { idx, entry ->
                entry.copy(
                    rank = idx + 1,
                    frameColors = frameColorsForRank(idx, option)
                )
            }

        val myEntry = if (isMyFamilyHidden && familyState != null && myFamNameKey.isNotBlank()) {
            RankedEntry(
                rank = 0,
                entityId = "my_family",
                title = familyState.name,
                subtitle = "${familyState.members.size} Members",
                uid = myUid,
                level = currentProfile.level,
                avatarIndex = currentProfile.avatarIndex,
                avatarUrl = currentProfile.avatarUrl,
                equippedFrameId = currentProfile.equippedFrameId,
                frameColors = frameColorsForId(currentProfile.equippedFrameId),
                score = familyState.points.toLong(),
                memberCount = familyState.members.size,
                isCurrentUser = true,
                isHiddenFromRanking = true
            )
        } else {
            sorted.firstOrNull { it.isCurrentUser } ?: RankedEntry(
                rank = 0,
                entityId = "no_family",
                title = runtimeStr("No Family yet", "अभी कोई फैमिली नहीं"),
                subtitle = runtimeStr("Join from Profile > Family", "प्रोफ़ाइल > फैमिली से जुड़ें"),
                uid = myUid,
                level = currentProfile.level,
                avatarIndex = currentProfile.avatarIndex,
                avatarUrl = currentProfile.avatarUrl,
                equippedFrameId = currentProfile.equippedFrameId,
                frameColors = option.frameColorsByTier,
                score = 0L,
                memberCount = 0,
                isCurrentUser = true
            )
        }
        return LeaderboardResult(option = option, period = period, entries = sorted, myEntry = myEntry)
    }
}
