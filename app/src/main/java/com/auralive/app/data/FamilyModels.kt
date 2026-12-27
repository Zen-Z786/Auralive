package com.auralive.app.data

/**
 * Domain models and level helpers for the Aura Live Family system:
 * Create (20,000 Diamonds), Leader Approval Join, Home (Announcement, 3 Stars, Members, Leader/Admin Rooms),
 * Task & Vault (Daily Check-in, Stay 10m, Mic 20m, Send/Receive Gift EXP, Reward Members / Boost EXP),
 * and Family Trends Feed + Composer.
 */
object FamilyConfig {
    const val CREATE_FAMILY_COST_DIAMONDS = 20_000
    const val MAX_FAMILY_MEMBERS = 140
    const val DAILY_TASK_EXP_REWARD = 30_000L
    const val DAILY_TASK_VAULT_REWARD = 12L
    const val VAULT_BOOST_EXP_PER_COIN = 50L
    const val START_FAMILY_NUMERIC_ID = 10001L
    const val STAY_TASK_TARGET_MINUTES = 10
    const val MIC_TASK_TARGET_MINUTES = 20

    const val TASK_SIGN_IN = "sign_in"
    const val TASK_STAY_10M = "stay_10m"
    const val TASK_MIC_20M = "mic_20m"

    fun expThresholdForLevel(level: Int): Long {
        val lvl = level.coerceAtLeast(1).toLong()
        return 50_000L * lvl * (lvl + 1L)
    }

    fun computeLevelInfo(expTotal: Long): FamilyLevelProgress {
        val safeExp = expTotal.coerceAtLeast(0L)
        var lvl = 1
        while (lvl < 99 && safeExp >= expThresholdForLevel(lvl)) {
            lvl++
        }
        val nextTarget = expThresholdForLevel(lvl)
        return FamilyLevelProgress(
            level = lvl,
            expTotal = safeExp,
            nextLevelTargetExp = nextTarget
        )
    }
}

data class FamilyLevelProgress(
    val level: Int,
    val expTotal: Long,
    val nextLevelTargetExp: Long
) {
    val progressFraction: Float
        get() {
            val prev = if (level <= 1) 0L else FamilyConfig.expThresholdForLevel(level - 1)
            val span = (nextLevelTargetExp - prev).coerceAtLeast(1L)
            return ((expTotal - prev).toFloat() / span.toFloat()).coerceIn(0f, 1f)
        }
}

data class FamilyDetail(
    val id: String,
    val numericId: String,
    val name: String,
    val logoUrl: String = "",
    val declaration: String = "",
    val announcement: String = "",
    val country: String = "India",
    val leaderAuthUid: String = "",
    val leaderUid: String = "",
    val leaderName: String = "Leader",
    val leaderAvatarUrl: String = "",
    val leaderFrameId: String? = null,
    val adminAuthUids: Set<String> = emptySet(),
    val memberCount: Int = 1,
    val maxMembers: Int = FamilyConfig.MAX_FAMILY_MEMBERS,
    val expTotal: Long = 0L,
    val level: Int = 1,
    val vaultBalance: Long = 0L,
    val pointsTotal: Long = 0L,
    val pointsToday: Long = 0L,
    val pointsWeek: Long = 0L,
    val pointsMonth: Long = 0L,
    val monthlyRank: Int = 0
) {
    fun isLeaderOrAdmin(authUid: String): Boolean {
        if (authUid.isBlank()) return false
        return authUid == leaderAuthUid || adminAuthUids.contains(authUid)
    }
}

data class FamilyMemberDetail(
    val authUid: String,
    val uid: String,
    val name: String,
    val avatarUrl: String = "",
    val frameId: String? = null,
    val role: String = "member",
    val expContributed: Long = 0L,
    val charmContributed: Long = 0L,
    val wealthContributed: Long = 0L,
    val activeMinutes: Int = 0,
    val joinedAt: Long = 0L,
    val lastActiveAt: Long = 0L
) {
    val isOnlineRecently: Boolean
        get() = (System.currentTimeMillis() - lastActiveAt) < 10L * 60L * 1000L

    val roleLabel: String
        get() = when (role.lowercase()) {
            "leader" -> "Leader"
            "admin" -> "Admin"
            else -> "Member"
        }
}

data class FamilyJoinRequest(
    val authUid: String,
    val uid: String,
    val name: String,
    val avatarUrl: String = "",
    val frameId: String? = null,
    val level: Int = 1,
    val message: String = "",
    val createdAt: Long = 0L
)

data class FamilyTrendPost(
    val id: String,
    val authorAuthUid: String,
    val authorUid: String,
    val authorName: String,
    val authorAvatarUrl: String = "",
    val authorFrameId: String? = null,
    val authorRole: String = "member",
    val text: String = "",
    val imageUrl: String = "",
    val topic: String = "",
    val likedByUids: Set<String> = emptySet(),
    val likesCount: Int = 0,
    val createdAt: Long = 0L
)

data class FamilyVaultEntry(
    val id: String,
    val type: String,
    val amount: Long,
    val description: String,
    val actorName: String = "",
    val targetName: String = "",
    val createdAt: Long = 0L
)

data class FamilyDailyTaskState(
    val dayKey: String = "",
    val stayMinutes: Int = 0,
    val micMinutes: Int = 0,
    val claimedTaskIds: Set<String> = emptySet()
)

data class FamilySummaryItem(
    val id: String,
    val numericId: String,
    val name: String,
    val logoUrl: String = "",
    val level: Int = 1,
    val memberCount: Int = 1,
    val maxMembers: Int = FamilyConfig.MAX_FAMILY_MEMBERS,
    val pointsTotal: Long = 0L,
    val country: String = "India",
    val leaderName: String = "Leader",
    val declaration: String = ""
)

data class FamilyScreenBundle(
    val family: FamilyDetail? = null,
    val members: List<FamilyMemberDetail> = emptyList(),
    val requests: List<FamilyJoinRequest> = emptyList(),
    val trends: List<FamilyTrendPost> = emptyList(),
    val vaultHistory: List<FamilyVaultEntry> = emptyList(),
    val myFamilyId: String = "",
    val pendingJoinFamilyId: String = "",
    val claimedRewardsDiamonds: Int = 0
)
