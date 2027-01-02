package com.auralive.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.auralive.app.room.RoomController
import com.auralive.app.room.RoomParticipant
import com.auralive.app.room.RoomRole
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.auraDataStore: DataStore<Preferences> by preferencesDataStore(name = "aura_live_prefs")

enum class AppThemeMode(val storageValue: String, val label: String) {
    SYSTEM("system", "System"),
    DARK("dark", "Dark"),
    LIGHT("light", "Light");

    companion object {
        fun fromStorage(value: String?): AppThemeMode {
            return entries.firstOrNull { it.storageValue == value } ?: SYSTEM
        }
    }
}

data class UserProfile(
    val isLoggedIn: Boolean = false,
    val phone: String = "",
    val email: String = "",
    val loginMethod: String = "email",
    val name: String = "",
    val username: String = "",
    val bio: String = "",
    val uid: String = "",
    val country: String = "",
    val interests: Set<String> = emptySet(),
    val avatarIndex: Int = 0,
    val avatarUrl: String = "",
    val coverUrl: String = "",
    val level: Int = 0,
    val wealthXp: Long = 0L,
    val coins: Long = 100L,
    val diamonds: Int = 0,
    val isBanned: Boolean = false,
    val vipLevel: Int = 0,
    val ownedVipLevels: Set<Int> = emptySet(),
    val noblePoints: Long = 0L,
    val vipHideBadge: Boolean = false,
    val vipShowEntryAnnouncement: Boolean = true,
    val vipLastDailyBonusDay: String = "",
    val equippedFrameId: String? = null,
    val equippedEntryId: String? = null,
    val equippedEntryUrl: String = "",
    val equippedEntryType: String = "",
    val equippedBubbleId: String? = null,
    val equippedGiftPattiId: String? = null,
    val equippedProfileCardId: String? = null,
    val followers: Int = 0,
    val following: Int = 0,
    val friends: Int = 0,
    val myRoomId: String = ""
)

data class RechargeOutcome(
    val newDiamonds: Int,
    val newWealthXp: Long,
    val newLevel: Int,
    val newNoblePoints: Long,
    val newVipLevel: Int,
    val newlyUnlockedVipLevel: Int,
    val unlockedItemIds: Set<String>
)

data class PendingGiftSettlement(
    val comboId: String,
    val authUid: String,
    val roomId: String,
    val senderUid: String,
    val senderName: String,
    val senderAvatarUrl: String,
    val senderFrameId: String,
    val senderLevel: Int,
    val senderCountry: String,
    val recipientNetworkIds: List<String>,
    val recipientUids: List<String>,
    val recipientNames: List<String>,
    val totalDiamonds: Long,
    val giftCount: Int,
    val giftName: String,
    val updatedAt: Long,
    val giftId: String = ""
)

data class RoomModerationState(
    val adminIds: Set<String> = emptySet(),
    val blockedUsers: List<RoomParticipant> = emptyList(),
    val joinedMemberIds: Set<String> = emptySet(),
    val savedMembers: List<RoomParticipant> = emptyList()
)

data class FamilyMember(
    val uid: String,
    val name: String,
    val roleLabel: String,
    val avatarIndex: Int
)

data class FamilyState(
    val name: String = "",
    val points: Int = 0,
    val completedTaskIds: Set<String> = emptySet(),
    val members: List<FamilyMember> = emptyList()
)

data class AgencyState(
    val joinedAgencyName: String = "",
    val joinedAgencyCode: String = ""
)

data class AppSettingsState(
    val profileVisibleToAll: Boolean = true,
    val showRoomJoinNotice: Boolean = true,
    val whoCanMessage: String = "Everyone",
    val notifyMessages: Boolean = true,
    val notifyLiveAlerts: Boolean = true,
    val notifyFamilyTasks: Boolean = true,
    val voiceQuality: String = "HD Voice (96 kbps)",
    val voiceVolume: Float = 0.85f,
    val noiseCancellation: Boolean = true
)

data class FeedbackEntry(
    val id: String,
    val category: String,
    val message: String,
    val timeLabel: String
)

data class CachedAccountProfile(
    val name: String = "",
    val bio: String = "",
    val uid: String = "",
    val country: String = "",
    val avatarIndex: Int = 0,
    val avatarUrl: String = "",
    val myRoomId: String = "",
    val equippedFrameId: String? = null,
    val equippedGiftPattiId: String? = null
)

class UserPreferences(private val context: Context) {

    private object Keys {
        val IS_LOGGED_IN = booleanPreferencesKey("is_logged_in")
        val PHONE = stringPreferencesKey("phone")
        val EMAIL = stringPreferencesKey("email")
        val LOGIN_METHOD = stringPreferencesKey("login_method")
        val NAME = stringPreferencesKey("name")
        val USERNAME = stringPreferencesKey("username")
        val BIO = stringPreferencesKey("bio")
        val UID = stringPreferencesKey("aura_id")
        val INTERESTS = stringSetPreferencesKey("interests")
        val AVATAR_INDEX = intPreferencesKey("avatar_index")
        val AVATAR_URL = stringPreferencesKey("avatar_url")
        val COVER_URL = stringPreferencesKey("cover_url")
        val LEVEL = intPreferencesKey("level")
        val WEALTH_XP = intPreferencesKey("wealth_xp")
        val WEALTH_XP_LONG = longPreferencesKey("wealth_xp_v2")
        val DIAMONDS = intPreferencesKey("diamonds")
        val VIP_LEVEL = intPreferencesKey("vip_level")
        val OWNED_VIP_LEVELS = stringSetPreferencesKey("owned_vip_levels")
        val NOBLE_POINTS = longPreferencesKey("noble_points")
        val VIP_HIDE_BADGE = booleanPreferencesKey("vip_hide_badge")
        val VIP_SHOW_ENTRY_ANNOUNCEMENT = booleanPreferencesKey("vip_show_entry_announcement")
        val VIP_LAST_DAILY_BONUS_DAY = stringPreferencesKey("vip_last_daily_bonus_day")
        val EQUIPPED_FRAME_ID = stringPreferencesKey("equipped_frame_id")
        val EQUIPPED_ENTRY_ID = stringPreferencesKey("equipped_entry_id")
        val EQUIPPED_ENTRY_URL = stringPreferencesKey("equipped_entry_url")
        val EQUIPPED_ENTRY_TYPE = stringPreferencesKey("equipped_entry_type")
        val EQUIPPED_BUBBLE_ID = stringPreferencesKey("equipped_bubble_id")
        val EQUIPPED_PATTI_ID = stringPreferencesKey("equipped_patti_id")
        val EQUIPPED_PROFILE_CARD_ID = stringPreferencesKey("equipped_profile_card_id")
        val BACKPACK_ITEM_IDS = stringSetPreferencesKey("backpack_item_ids")
        val OWNED_SHOP_META_JSON = stringPreferencesKey("owned_shop_meta_json")
        val WALLET_HISTORY_JSON = stringPreferencesKey("wallet_history_json")
        val FOLLOWERS = intPreferencesKey("followers")
        val FOLLOWING = intPreferencesKey("following")
        val FRIENDS = intPreferencesKey("friends")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val FOLLOWED_USER_IDS = stringSetPreferencesKey("followed_user_ids")
        val CHAT_THREADS_JSON = stringPreferencesKey("chat_threads_json")
        val ROOM_MODERATION_JSON = stringPreferencesKey("room_moderation_json")
        val FAMILY_JSON = stringPreferencesKey("family_json")
        val AGENCY_NAME = stringPreferencesKey("agency_name")
        val AGENCY_CODE = stringPreferencesKey("agency_code")
        val SETTINGS_JSON = stringPreferencesKey("app_settings_json")
        val FEEDBACK_JSON = stringPreferencesKey("feedback_json")
        val RECENT_USER_SEARCH_JSON = stringPreferencesKey("recent_user_search_json")
        val RECENT_ROOM_SEARCH_JSON = stringPreferencesKey("recent_room_search_json")
        val MOMENTS_JSON = stringPreferencesKey("moments_json")
        val GIFT_RANK_BOOST_JSON = stringPreferencesKey("gift_rank_boost_json")
        val MY_GIFT_ACTIVITY_SCORE = stringPreferencesKey("my_gift_activity_score")
        val MY_ROOM_ID = stringPreferencesKey("my_room_id")
        val SAVED_ROOMS_JSON = stringPreferencesKey("saved_rooms_json")
        val JOINED_ROOM_IDS = stringSetPreferencesKey("joined_room_ids")
        val COUNTRY = stringPreferencesKey("user_country")
        val COINS = stringPreferencesKey("user_coins")
        val IS_BANNED = booleanPreferencesKey("user_is_banned")
        val ACCOUNT_PROFILE_CACHE_JSON = stringPreferencesKey("account_profile_cache_json")
        val PENDING_GIFT_SETTLEMENTS_JSON = stringPreferencesKey("pending_gift_settlements_json")
        val BLOCKED_USERS_JSON = stringPreferencesKey("blocked_users_json")
    }

    val blockedUsersFlow: Flow<List<GlobalBlockedUser>> = context.auraDataStore.data.map { prefs ->
        val raw = prefs[Keys.BLOCKED_USERS_JSON] ?: return@map emptyList()
        decodeGlobalBlockedUsers(raw)
    }

    val ownedShopMetaFlow: Flow<Map<String, OwnedShopItemMeta>> = context.auraDataStore.data.map { prefs ->
        val raw = prefs[Keys.OWNED_SHOP_META_JSON] ?: return@map emptyMap()
        val nowMs = System.currentTimeMillis()
        decodeOwnedShopMeta(raw).filterValues { !it.isExpired(nowMs) }
    }

    val themeModeFlow: Flow<AppThemeMode> = context.auraDataStore.data.map { prefs ->
        AppThemeMode.fromStorage(prefs[Keys.THEME_MODE])
    }

    val appLanguageFlow: Flow<AppLanguage> = context.auraDataStore.data.map { prefs ->
        AppLanguage.fromStorage(prefs[Keys.APP_LANGUAGE])
    }

    val followedUserIdsFlow: Flow<Set<String>> = context.auraDataStore.data.map { prefs ->
        prefs[Keys.FOLLOWED_USER_IDS] ?: emptySet()
    }

    val chatThreadsFlow: Flow<List<ChatThread>> = context.auraDataStore.data.map { prefs ->
        val rawJson = prefs[Keys.CHAT_THREADS_JSON] ?: return@map emptyList()
        decodeChatThreads(rawJson)
    }

    val roomModerationFlow: Flow<Map<String, RoomModerationState>> = context.auraDataStore.data.map { prefs ->
        val rawJson = prefs[Keys.ROOM_MODERATION_JSON] ?: return@map emptyMap()
        decodeRoomModeration(rawJson)
    }

    val savedRoomsFlow: Flow<List<LiveRoom>> = context.auraDataStore.data.map { prefs ->
        val rawJson = prefs[Keys.SAVED_ROOMS_JSON] ?: return@map emptyList()
        decodeSavedRooms(rawJson)
    }

    val joinedRoomIdsFlow: Flow<Set<String>> = context.auraDataStore.data.map { prefs ->
        prefs[Keys.JOINED_ROOM_IDS] ?: emptySet()
    }

    val walletHistoryFlow: Flow<List<WalletTransaction>> = context.auraDataStore.data.map { prefs ->
        val rawJson = prefs[Keys.WALLET_HISTORY_JSON] ?: return@map emptyList()
        decodeWalletHistory(rawJson)
    }

    val backpackItemIdsFlow: Flow<Set<String>> = context.auraDataStore.data.map { prefs ->
        prefs[Keys.BACKPACK_ITEM_IDS] ?: emptySet()
    }

    val familyStateFlow: Flow<FamilyState?> = context.auraDataStore.data.map { prefs ->
        val raw = prefs[Keys.FAMILY_JSON] ?: return@map null
        decodeFamily(raw)
    }

    val agencyStateFlow: Flow<AgencyState> = context.auraDataStore.data.map { prefs ->
        AgencyState(
            joinedAgencyName = prefs[Keys.AGENCY_NAME] ?: "",
            joinedAgencyCode = prefs[Keys.AGENCY_CODE] ?: ""
        )
    }

    val appSettingsFlow: Flow<AppSettingsState> = context.auraDataStore.data.map { prefs ->
        val raw = prefs[Keys.SETTINGS_JSON] ?: return@map AppSettingsState()
        decodeAppSettings(raw)
    }

    val feedbackListFlow: Flow<List<FeedbackEntry>> = context.auraDataStore.data.map { prefs ->
        val raw = prefs[Keys.FEEDBACK_JSON] ?: return@map emptyList()
        decodeFeedback(raw)
    }

    val recentUserSearchesFlow: Flow<List<String>> = context.auraDataStore.data.map { prefs ->
        val raw = prefs[Keys.RECENT_USER_SEARCH_JSON] ?: return@map emptyList()
        decodeStringList(raw)
    }

    val recentRoomSearchesFlow: Flow<List<String>> = context.auraDataStore.data.map { prefs ->
        val raw = prefs[Keys.RECENT_ROOM_SEARCH_JSON] ?: return@map emptyList()
        decodeStringList(raw)
    }

    val momentsFlow: Flow<List<MomentPost>> = context.auraDataStore.data.map { prefs ->
        val raw = prefs[Keys.MOMENTS_JSON] ?: return@map emptyList()
        decodeMoments(raw).filterNot { it.isReported }
    }

    val giftRankBoostsFlow: Flow<Map<String, Long>> = context.auraDataStore.data.map { prefs ->
        val raw = prefs[Keys.GIFT_RANK_BOOST_JSON] ?: return@map emptyMap()
        decodeGiftBoostMap(raw)
    }

    val myGiftActivityScoreFlow: Flow<Long> = context.auraDataStore.data.map { prefs ->
        prefs[Keys.MY_GIFT_ACTIVITY_SCORE]?.toLongOrNull() ?: 0L
    }

    val userProfileFlow: Flow<UserProfile> = context.auraDataStore.data.map { prefs ->
        val rawUid = prefs[Keys.UID].orEmpty().removePrefix("AURA")
        val ownedVips = (prefs[Keys.OWNED_VIP_LEVELS] ?: emptySet())
            .mapNotNull { it.toIntOrNull() }
            .toSet()
        val rawFrameId = prefs[Keys.EQUIPPED_FRAME_ID]
        val resolvedEquippedFrame = rawFrameId?.let { ProfileStoreData.svgaFrameById(it)?.id ?: it }
        val resolvedWealthXp = prefs[Keys.WEALTH_XP_LONG] ?: (prefs[Keys.WEALTH_XP]?.toLong() ?: 0L)
        UserProfile(
            isLoggedIn = prefs[Keys.IS_LOGGED_IN] ?: false,
            phone = prefs[Keys.PHONE] ?: "",
            email = prefs[Keys.EMAIL] ?: "",
            loginMethod = prefs[Keys.LOGIN_METHOD] ?: "email",
            name = prefs[Keys.NAME] ?: "",
            username = prefs[Keys.USERNAME] ?: "",
            bio = prefs[Keys.BIO] ?: "",
            uid = rawUid,
            country = prefs[Keys.COUNTRY] ?: "",
            interests = prefs[Keys.INTERESTS] ?: emptySet(),
            avatarIndex = prefs[Keys.AVATAR_INDEX] ?: 0,
            avatarUrl = prefs[Keys.AVATAR_URL] ?: "",
            coverUrl = prefs[Keys.COVER_URL] ?: "",
            level = prefs[Keys.LEVEL] ?: computeLevelForXp(resolvedWealthXp),
            wealthXp = resolvedWealthXp,
            coins = prefs[Keys.COINS]?.toLongOrNull() ?: 100L,
            diamonds = prefs[Keys.DIAMONDS] ?: 0,
            isBanned = prefs[Keys.IS_BANNED] ?: false,
            vipLevel = prefs[Keys.VIP_LEVEL] ?: 0,
            ownedVipLevels = ownedVips,
            noblePoints = prefs[Keys.NOBLE_POINTS] ?: 0L,
            vipHideBadge = prefs[Keys.VIP_HIDE_BADGE] ?: false,
            vipShowEntryAnnouncement = prefs[Keys.VIP_SHOW_ENTRY_ANNOUNCEMENT] ?: true,
            vipLastDailyBonusDay = prefs[Keys.VIP_LAST_DAILY_BONUS_DAY] ?: "",
            equippedFrameId = resolvedEquippedFrame,
            equippedEntryId = prefs[Keys.EQUIPPED_ENTRY_ID],
            equippedEntryUrl = prefs[Keys.EQUIPPED_ENTRY_URL] ?: "",
            equippedEntryType = prefs[Keys.EQUIPPED_ENTRY_TYPE] ?: "",
            equippedBubbleId = prefs[Keys.EQUIPPED_BUBBLE_ID],
            equippedGiftPattiId = prefs[Keys.EQUIPPED_PATTI_ID],
            equippedProfileCardId = prefs[Keys.EQUIPPED_PROFILE_CARD_ID],
            followers = prefs[Keys.FOLLOWERS] ?: 0,
            following = prefs[Keys.FOLLOWING] ?: 0,
            friends = prefs[Keys.FRIENDS] ?: 0,
            myRoomId = prefs[Keys.MY_ROOM_ID] ?: ""
        )
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.auraDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.storageValue
        }
    }

    suspend fun setAppLanguage(language: AppLanguage) {
        AppLanguageHolder.current = language
        context.auraDataStore.edit { prefs ->
            prefs[Keys.APP_LANGUAGE] = language.storageValue
        }
    }

    private fun readWealthXp(prefs: androidx.datastore.preferences.core.Preferences): Long {
        return (prefs[Keys.WEALTH_XP_LONG] ?: (prefs[Keys.WEALTH_XP]?.toLong() ?: 0L)).coerceAtLeast(0L)
    }

    private fun writeWealthXp(
        prefs: androidx.datastore.preferences.core.MutablePreferences,
        xp: Long
    ) {
        val safeXp = xp.coerceAtLeast(0L)
        prefs[Keys.WEALTH_XP_LONG] = safeXp
        prefs.remove(Keys.WEALTH_XP)
        prefs[Keys.LEVEL] = computeLevelForXp(safeXp)
    }

    /** Returns [RechargeOutcome] including automatic Noble VIP tier unlocks. */
    suspend fun rechargeDiamonds(amount: Int, packLabel: String): RechargeOutcome {
        var outcome = RechargeOutcome(0, 0L, 0, 0L, 0, 0, emptySet())
        context.auraDataStore.edit { prefs ->
            val currentCoins = prefs[Keys.COINS]?.toLongOrNull() ?: 0L
            val nextCoins = currentCoins + amount.toLong()
            prefs[Keys.COINS] = nextCoins.toString()
            val currentXp = readWealthXp(prefs)
            val newXp = currentXp + amount.toLong()
            val newLevel = computeLevelForXp(newXp)
            writeWealthXp(prefs, newXp)

            val prevNoble = prefs[Keys.NOBLE_POINTS] ?: 0L
            val nextNoble = prevNoble + amount.toLong() * ProfileStoreData.NOBLE_POINTS_PER_DIAMOND
            prefs[Keys.NOBLE_POINTS] = nextNoble

            val prevVip = prefs[Keys.VIP_LEVEL] ?: 0
            val unlockedTiers = ProfileStoreData.vipTiers.filter { nextNoble >= it.requiredNoblePoints }
            val nextVip = maxOf(prevVip, unlockedTiers.maxOfOrNull { it.level } ?: 0)
            val newlyUnlocked = if (nextVip > prevVip) nextVip else 0

            val owned = (prefs[Keys.OWNED_VIP_LEVELS] ?: emptySet()).toMutableSet()
            val backpack = (prefs[Keys.BACKPACK_ITEM_IDS] ?: emptySet())
                .filterNot { ProfileStoreData.isVipCosmeticForOtherTier(it, nextVip) }
                .toMutableSet()
            val newlyAddedItems = mutableSetOf<String>()
            unlockedTiers.forEach { tier ->
                owned.add(tier.level.toString())
            }
            ProfileStoreData.vipUnlockedBackpackItemIds(nextVip).forEach { id ->
                if (backpack.add(id)) newlyAddedItems.add(id)
            }
            if (unlockedTiers.isNotEmpty()) {
                prefs[Keys.OWNED_VIP_LEVELS] = owned
                prefs[Keys.BACKPACK_ITEM_IDS] = backpack
            }
            if (nextVip != prevVip) {
                prefs[Keys.VIP_LEVEL] = nextVip
                val topTier = ProfileStoreData.vipTiers.firstOrNull { it.level == nextVip }
                if (topTier != null) {
                    prefs[Keys.EQUIPPED_FRAME_ID] = topTier.frameItemId
                }
                if (nextVip > 0 && prefs[Keys.EQUIPPED_PROFILE_CARD_ID] != "") {
                    prefs[Keys.EQUIPPED_PROFILE_CARD_ID] = "vip_profile_card_$nextVip"
                }
            }

            appendWalletTransaction(
                prefs = prefs,
                title = "Recharge ($packLabel)",
                amountDelta = amount
            )
            outcome = RechargeOutcome(
                newDiamonds = nextCoins.toInt().coerceAtLeast(0),
                newWealthXp = newXp,
                newLevel = newLevel,
                newNoblePoints = nextNoble,
                newVipLevel = nextVip,
                newlyUnlockedVipLevel = newlyUnlocked,
                unlockedItemIds = newlyAddedItems
            )
        }
        return outcome
    }

    suspend fun updateVipSettings(hideBadge: Boolean? = null, showEntryAnnouncement: Boolean? = null) {
        context.auraDataStore.edit { prefs ->
            if (hideBadge != null) prefs[Keys.VIP_HIDE_BADGE] = hideBadge
            if (showEntryAnnouncement != null) prefs[Keys.VIP_SHOW_ENTRY_ANNOUNCEMENT] = showEntryAnnouncement
        }
    }

    suspend fun claimDailyVipBonus(dayKey: String, bonusDiamonds: Int): Pair<Boolean, Int> {
        if (bonusDiamonds <= 0 || dayKey.isBlank()) return false to 0
        var claimed = false
        var newBalance = 0
        context.auraDataStore.edit { prefs ->
            if (prefs[Keys.VIP_LAST_DAILY_BONUS_DAY] == dayKey) return@edit
            val cur = prefs[Keys.COINS]?.toLongOrNull() ?: 0L
            val next = cur + bonusDiamonds.toLong()
            newBalance = next.toInt().coerceAtLeast(0)
            prefs[Keys.COINS] = next.toString()
            prefs[Keys.VIP_LAST_DAILY_BONUS_DAY] = dayKey
            appendWalletTransaction(
                prefs = prefs,
                title = "Noble Daily Allowance",
                amountDelta = bonusDiamonds
            )
            claimed = true
        }
        return claimed to newBalance
    }

    suspend fun purchaseVip(vipTier: VipTier): Boolean {
        var success = false
        context.auraDataStore.edit { prefs ->
            val currentCoins = prefs[Keys.COINS]?.toLongOrNull() ?: 0L
            if (currentCoins >= vipTier.priceDiamonds.toLong()) {
                prefs[Keys.COINS] = (currentCoins - vipTier.priceDiamonds.toLong()).toString()
                val owned = (prefs[Keys.OWNED_VIP_LEVELS] ?: emptySet()).toMutableSet()
                owned.add(vipTier.level.toString())
                prefs[Keys.OWNED_VIP_LEVELS] = owned
                prefs[Keys.VIP_LEVEL] = maxOf(prefs[Keys.VIP_LEVEL] ?: 0, vipTier.level)
                val backpack = (prefs[Keys.BACKPACK_ITEM_IDS] ?: emptySet()).toMutableSet()
                backpack.add(vipTier.frameItemId)
                prefs[Keys.BACKPACK_ITEM_IDS] = backpack
                prefs[Keys.EQUIPPED_FRAME_ID] = vipTier.frameItemId
                val newXp = readWealthXp(prefs) + vipTier.priceDiamonds.toLong()
                writeWealthXp(prefs, newXp)
                appendWalletTransaction(
                    prefs = prefs,
                    title = runtimeStr("VIP ${vipTier.level} Purchase", "VIP ${vipTier.level} खरीदारी"),
                    amountDelta = -vipTier.priceDiamonds
                )
                success = true
            }
        }
        return success
    }

    suspend fun spendDiamondsForRoomGift(totalCost: Int, giftTitle: String): Boolean {
        if (totalCost < 0) return false
        var success = false
        context.auraDataStore.edit { prefs ->
            val currentCoins = prefs[Keys.COINS]?.toLongOrNull() ?: 0L
            if (currentCoins >= totalCost.toLong()) {
                prefs[Keys.COINS] = (currentCoins - totalCost.toLong()).toString()
                val newXp = readWealthXp(prefs) + totalCost.toLong()
                writeWealthXp(prefs, newXp)
                val currentScore = prefs[Keys.MY_GIFT_ACTIVITY_SCORE]?.toLongOrNull() ?: 0L
                prefs[Keys.MY_GIFT_ACTIVITY_SCORE] = (currentScore + totalCost).toString()
                appendWalletTransaction(
                    prefs = prefs,
                    title = giftTitle,
                    amountDelta = -totalCost
                )
                success = true
            }
        }
        return success
    }

    /**
     * Records a gift send or combo tap locally inside DataStore (0 Firestore writes)
     * and keeps a crash-safe pending settlement entry so Firebase settles in 1 transaction on end.
     */
    suspend fun recordPendingGiftTap(
        comboId: String,
        authUid: String,
        roomId: String,
        senderUid: String,
        senderName: String,
        senderAvatarUrl: String,
        senderFrameId: String?,
        senderCountry: String,
        recipientNetworkIds: List<String>,
        recipientUids: List<String>,
        recipientNames: List<String>,
        unitCost: Int,
        giftName: String,
        targetLabel: String,
        giftCount: Int,
        giftId: String = ""
    ): Boolean {
        if (unitCost < 0) return false
        var success = false
        context.auraDataStore.edit { prefs ->
            val currentCoins = prefs[Keys.COINS]?.toLongOrNull() ?: 0L
            if (currentCoins >= unitCost.toLong()) {
                prefs[Keys.COINS] = (currentCoins - unitCost.toLong()).toString()
                val newXp = readWealthXp(prefs) + unitCost.toLong()
                val newLevel = computeLevelForXp(newXp)
                writeWealthXp(prefs, newXp)
                val currentScore = prefs[Keys.MY_GIFT_ACTIVITY_SCORE]?.toLongOrNull() ?: 0L
                prefs[Keys.MY_GIFT_ACTIVITY_SCORE] = (currentScore + unitCost).toString()

                val list = decodePendingSettlements(prefs[Keys.PENDING_GIFT_SETTLEMENTS_JSON] ?: "[]")
                    .toMutableList()
                val idx = list.indexOfFirst { it.comboId == comboId }
                val updatedTotalForCombo: Int
                if (idx >= 0) {
                    val existing = list[idx]
                    val nextTotal = existing.totalDiamonds + unitCost.toLong()
                    updatedTotalForCombo = nextTotal.toInt()
                    list[idx] = existing.copy(
                        senderLevel = newLevel,
                        totalDiamonds = nextTotal,
                        giftCount = giftCount,
                        giftId = giftId.ifBlank { existing.giftId },
                        updatedAt = System.currentTimeMillis()
                    )
                } else {
                    updatedTotalForCombo = unitCost
                    list.add(
                        PendingGiftSettlement(
                            comboId = comboId,
                            authUid = authUid,
                            roomId = roomId,
                            senderUid = senderUid,
                            senderName = senderName,
                            senderAvatarUrl = senderAvatarUrl,
                            senderFrameId = senderFrameId.orEmpty(),
                            senderLevel = newLevel,
                            senderCountry = senderCountry,
                            recipientNetworkIds = recipientNetworkIds,
                            recipientUids = recipientUids,
                            recipientNames = recipientNames,
                            totalDiamonds = unitCost.toLong(),
                            giftCount = giftCount,
                            giftName = giftName,
                            updatedAt = System.currentTimeMillis(),
                            giftId = giftId
                        )
                    )
                }
                prefs[Keys.PENDING_GIFT_SETTLEMENTS_JSON] = encodePendingSettlements(list)
                upsertComboWalletTransaction(
                    prefs = prefs,
                    txId = "tx_combo_$comboId",
                    title = if (giftCount > 1) "$giftName x$giftCount ➔ $targetLabel" else "$giftName ➔ $targetLabel",
                    amountDelta = -updatedTotalForCombo
                )
                success = true
            }
        }
        return success
    }

    /** Reverts one failed signaling tap before settlement so sender is never charged for unsent gifts. */
    suspend fun rollbackPendingGiftTap(
        comboId: String,
        unitCost: Int,
        targetLabel: String,
        giftName: String
    ) {
        if (unitCost <= 0) return
        context.auraDataStore.edit { prefs ->
            val list = decodePendingSettlements(prefs[Keys.PENDING_GIFT_SETTLEMENTS_JSON] ?: "[]")
                .toMutableList()
            val idx = list.indexOfFirst { it.comboId == comboId }
            if (idx < 0) return@edit
            val existing = list[idx]
            val refund = unitCost.toLong().coerceAtMost(existing.totalDiamonds).toInt()
            if (refund <= 0) return@edit
            val currentCoins = prefs[Keys.COINS]?.toLongOrNull() ?: 0L
            prefs[Keys.COINS] = (currentCoins + refund.toLong()).toString()
            val nextXp = (readWealthXp(prefs) - refund.toLong()).coerceAtLeast(0L)
            writeWealthXp(prefs, nextXp)
            val currentScore = prefs[Keys.MY_GIFT_ACTIVITY_SCORE]?.toLongOrNull() ?: 0L
            prefs[Keys.MY_GIFT_ACTIVITY_SCORE] = (currentScore - refund).coerceAtLeast(0L).toString()

            val remainingCost = existing.totalDiamonds - refund.toLong()
            val remainingCount = (existing.giftCount - 1).coerceAtLeast(0)
            if (remainingCost <= 0L || remainingCount <= 0) {
                list.removeAt(idx)
                val history = decodeWalletHistory(prefs[Keys.WALLET_HISTORY_JSON] ?: "[]")
                    .filterNot { it.id == "tx_combo_$comboId" }
                prefs[Keys.WALLET_HISTORY_JSON] = encodeWalletHistory(history)
            } else {
                list[idx] = existing.copy(
                    totalDiamonds = remainingCost,
                    giftCount = remainingCount,
                    updatedAt = System.currentTimeMillis()
                )
                upsertComboWalletTransaction(
                    prefs = prefs,
                    txId = "tx_combo_$comboId",
                    title = if (remainingCount > 1) "$giftName x$remainingCount ➔ $targetLabel" else "$giftName ➔ $targetLabel",
                    amountDelta = -remainingCost.toInt()
                )
            }
            prefs[Keys.PENDING_GIFT_SETTLEMENTS_JSON] = encodePendingSettlements(list)
        }
    }

    suspend fun getPendingGiftSettlements(authUid: String? = null): List<PendingGiftSettlement> {
        var result: List<PendingGiftSettlement> = emptyList()
        context.auraDataStore.edit { prefs ->
            val all = decodePendingSettlements(prefs[Keys.PENDING_GIFT_SETTLEMENTS_JSON] ?: "[]")
            result = if (authUid.isNullOrBlank()) all else all.filter { it.authUid == authUid }
        }
        return result
    }

    suspend fun removePendingGiftSettlement(comboId: String) {
        context.auraDataStore.edit { prefs ->
            val remaining = decodePendingSettlements(prefs[Keys.PENDING_GIFT_SETTLEMENTS_JSON] ?: "[]")
                .filterNot { it.comboId == comboId }
            prefs[Keys.PENDING_GIFT_SETTLEMENTS_JSON] = encodePendingSettlements(remaining)
        }
    }

    suspend fun purchaseFrameItem(frame: FrameItem): Boolean {
        var success = false
        context.auraDataStore.edit { prefs ->
            val currentCoins = prefs[Keys.COINS]?.toLongOrNull() ?: 0L
            if (currentCoins >= frame.priceDiamonds.toLong()) {
                prefs[Keys.COINS] = (currentCoins - frame.priceDiamonds.toLong()).toString()
                val owned = (prefs[Keys.BACKPACK_ITEM_IDS] ?: emptySet()).toMutableSet()
                owned.add(frame.id)
                prefs[Keys.BACKPACK_ITEM_IDS] = owned
                val newXp = readWealthXp(prefs) + frame.priceDiamonds.toLong()
                writeWealthXp(prefs, newXp)
                appendWalletTransaction(
                    prefs = prefs,
                    title = "Shop: ${frame.name}",
                    amountDelta = -frame.priceDiamonds
                )
                success = true
            }
        }
        return success
    }

    suspend fun purchaseShopItem(item: ShopItem): Boolean {
        var success = false
        context.auraDataStore.edit { prefs ->
            val currentCoins = prefs[Keys.COINS]?.toLongOrNull() ?: 0L
            if (currentCoins >= item.priceDiamonds.toLong()) {
                prefs[Keys.COINS] = (currentCoins - item.priceDiamonds.toLong()).toString()
                val owned = (prefs[Keys.BACKPACK_ITEM_IDS] ?: emptySet()).toMutableSet()
                owned.add(item.id)
                prefs[Keys.BACKPACK_ITEM_IDS] = owned
                val newXp = readWealthXp(prefs) + item.priceDiamonds.toLong()
                writeWealthXp(prefs, newXp)
                appendWalletTransaction(
                    prefs = prefs,
                    title = "Shop: ${item.name}",
                    amountDelta = -item.priceDiamonds
                )
                success = true
            }
        }
        return success
    }

    /** Restores purchases from Firestore on login (second phone / reinstall). */
    suspend fun mergeBackpackItems(itemIds: Set<String>) {
        if (itemIds.isEmpty()) return
        context.auraDataStore.edit { prefs ->
            val current = prefs[Keys.BACKPACK_ITEM_IDS] ?: emptySet()
            if (itemIds.all { it in current }) return@edit
            prefs[Keys.BACKPACK_ITEM_IDS] = current + itemIds
        }
    }

    suspend fun recordAdminShopPurchase(
        itemMeta: OwnedShopItemMeta,
        newCoins: Long,
        pricePaid: Int
    ) {
        context.auraDataStore.edit { prefs ->
            prefs[Keys.COINS] = newCoins.coerceAtLeast(0L).toString()
            val owned = (prefs[Keys.BACKPACK_ITEM_IDS] ?: emptySet()).toMutableSet()
            owned.add(itemMeta.itemId)
            prefs[Keys.BACKPACK_ITEM_IDS] = owned
            val metaMap = decodeOwnedShopMeta(prefs[Keys.OWNED_SHOP_META_JSON].orEmpty()).toMutableMap()
            metaMap[itemMeta.itemId] = itemMeta
            prefs[Keys.OWNED_SHOP_META_JSON] = encodeOwnedShopMeta(metaMap)
            appendWalletTransaction(
                prefs = prefs,
                title = "Shop Kharid: ${itemMeta.name}",
                amountDelta = -pricePaid.coerceAtLeast(0)
            )
        }
    }

    suspend fun syncOwnedShopMeta(ownedMap: Map<String, OwnedShopItemMeta>) {
        val nowMs = System.currentTimeMillis()
        val active = ownedMap.filterValues { !it.isExpired(nowMs) }
        val expiredIds = ownedMap.filterValues { it.isExpired(nowMs) }.keys
        context.auraDataStore.edit { prefs ->
            prefs[Keys.OWNED_SHOP_META_JSON] = encodeOwnedShopMeta(active)
            if (expiredIds.isNotEmpty()) {
                val cur = prefs[Keys.BACKPACK_ITEM_IDS] ?: emptySet()
                prefs[Keys.BACKPACK_ITEM_IDS] = cur.filterNot { it in expiredIds || it.removePrefix("admin_") in expiredIds }.toSet()
            }
        }
    }

    private fun encodeOwnedShopMeta(map: Map<String, OwnedShopItemMeta>): String {
        val obj = JSONObject()
        map.forEach { (k, m) ->
            obj.put(
                k,
                JSONObject()
                    .put("itemId", m.itemId)
                    .put("category", m.category)
                    .put("name", m.name)
                    .put("purchasedAtMs", m.purchasedAtMs)
                    .put("validityDays", m.validityDays)
                    .put("isPermanent", m.isPermanent)
                    .put("expiresAtMs", m.expiresAtMs)
                    .put("expiresAtFormatted", m.expiresAtFormatted)
            )
        }
        return obj.toString()
    }

    private fun decodeOwnedShopMeta(raw: String): Map<String, OwnedShopItemMeta> {
        if (raw.isBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val out = linkedMapOf<String, OwnedShopItemMeta>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val o = obj.optJSONObject(k) ?: continue
                val id = o.optString("itemId", k).ifBlank { k }
                out[id] = OwnedShopItemMeta(
                    itemId = id,
                    category = o.optString("category", ""),
                    name = o.optString("name", ""),
                    purchasedAtMs = o.optLong("purchasedAtMs", 0L),
                    validityDays = o.optInt("validityDays", 0),
                    isPermanent = o.optBoolean("isPermanent", true),
                    expiresAtMs = o.optLong("expiresAtMs", 0L),
                    expiresAtFormatted = o.optString("expiresAtFormatted", "")
                )
            }
            out
        }.getOrDefault(emptyMap())
    }

    suspend fun addBackpackItem(itemId: String) {
        if (itemId.isBlank()) return
        context.auraDataStore.edit { prefs ->
            val current = prefs[Keys.BACKPACK_ITEM_IDS] ?: emptySet()
            if (itemId in current) return@edit
            prefs[Keys.BACKPACK_ITEM_IDS] = current + itemId
        }
    }

    suspend fun equipBackpackItem(item: ShopItem) {
        context.auraDataStore.edit { prefs ->
            when (item.category) {
                ShopCategory.FRAME -> {
                    val current = prefs[Keys.EQUIPPED_FRAME_ID]
                    if (current == item.id) {
                        prefs.remove(Keys.EQUIPPED_FRAME_ID)
                    } else {
                        prefs[Keys.EQUIPPED_FRAME_ID] = item.id
                    }
                }
                ShopCategory.ENTRY -> {
                    val current = prefs[Keys.EQUIPPED_ENTRY_ID]
                    if (current == item.id) {
                        prefs.remove(Keys.EQUIPPED_ENTRY_ID)
                        prefs.remove(Keys.EQUIPPED_ENTRY_URL)
                        prefs.remove(Keys.EQUIPPED_ENTRY_TYPE)
                    } else {
                        prefs[Keys.EQUIPPED_ENTRY_ID] = item.id
                        val url = item.frameAssetName.orEmpty().trim()
                        val type = com.auralive.app.room.RoomController.normalizeEntryMediaType(url, null)
                        if (url.isNotBlank()) {
                            prefs[Keys.EQUIPPED_ENTRY_URL] = url
                            prefs[Keys.EQUIPPED_ENTRY_TYPE] = type
                        } else if (current != item.id) {
                            prefs.remove(Keys.EQUIPPED_ENTRY_URL)
                            prefs.remove(Keys.EQUIPPED_ENTRY_TYPE)
                        }
                    }
                }
                ShopCategory.CHAT_BUBBLE -> {
                    val current = prefs[Keys.EQUIPPED_BUBBLE_ID]
                    if (current == item.id) {
                        prefs.remove(Keys.EQUIPPED_BUBBLE_ID)
                    } else {
                        prefs[Keys.EQUIPPED_BUBBLE_ID] = item.id
                    }
                }
                ShopCategory.SPECIAL_UID -> {
                    prefs[Keys.UID] = item.previewLabel
                }
                ShopCategory.GIFT_PATTI -> {
                    val current = prefs[Keys.EQUIPPED_PATTI_ID]
                    if (current == item.id) {
                        prefs.remove(Keys.EQUIPPED_PATTI_ID)
                    } else {
                        prefs[Keys.EQUIPPED_PATTI_ID] = item.id
                    }
                }
                ShopCategory.PROFILE_CARD -> {
                    val current = prefs[Keys.EQUIPPED_PROFILE_CARD_ID]
                    prefs[Keys.EQUIPPED_PROFILE_CARD_ID] = if (current == item.id) "" else item.id
                }
                ShopCategory.WALLPAPER, ShopCategory.VIP, ShopCategory.GIFT, ShopCategory.PROP -> Unit
            }
        }
    }

    suspend fun equipEntry(entryId: String?, entryUrl: String, entryType: String) {
        context.auraDataStore.edit { prefs ->
            val cleanId = entryId?.trim().orEmpty()
            if (cleanId.isBlank()) {
                val hadAny = prefs[Keys.EQUIPPED_ENTRY_ID] != null ||
                    prefs[Keys.EQUIPPED_ENTRY_URL] != null ||
                    prefs[Keys.EQUIPPED_ENTRY_TYPE] != null
                if (!hadAny) return@edit
                prefs.remove(Keys.EQUIPPED_ENTRY_ID)
                prefs.remove(Keys.EQUIPPED_ENTRY_URL)
                prefs.remove(Keys.EQUIPPED_ENTRY_TYPE)
            } else {
                val cleanUrl = entryUrl.trim()
                val normalizedType = com.auralive.app.room.RoomController.normalizeEntryMediaType(cleanUrl, entryType)
                val sameId = prefs[Keys.EQUIPPED_ENTRY_ID] == cleanId
                val nextUrl = cleanUrl.ifBlank { if (sameId) prefs[Keys.EQUIPPED_ENTRY_URL].orEmpty() else "" }
                val nextType = if (nextUrl.isNotBlank()) {
                    com.auralive.app.room.RoomController.normalizeEntryMediaType(nextUrl, normalizedType)
                } else {
                    ""
                }
                if (sameId &&
                    prefs[Keys.EQUIPPED_ENTRY_URL].orEmpty() == nextUrl &&
                    prefs[Keys.EQUIPPED_ENTRY_TYPE].orEmpty() == nextType
                ) {
                    return@edit
                }
                prefs[Keys.EQUIPPED_ENTRY_ID] = cleanId
                if (nextUrl.isNotBlank()) prefs[Keys.EQUIPPED_ENTRY_URL] = nextUrl
                else prefs.remove(Keys.EQUIPPED_ENTRY_URL)
                if (nextType.isNotBlank()) prefs[Keys.EQUIPPED_ENTRY_TYPE] = nextType
                else prefs.remove(Keys.EQUIPPED_ENTRY_TYPE)
            }
        }
    }

    suspend fun equipFrameById(frameId: String) {
        context.auraDataStore.edit { prefs ->
            val current = prefs[Keys.EQUIPPED_FRAME_ID]
            val nextFrameId = if (current == frameId) null else frameId
            if (nextFrameId == null) {
                prefs.remove(Keys.EQUIPPED_FRAME_ID)
            } else {
                prefs[Keys.EQUIPPED_FRAME_ID] = nextFrameId
            }
            val emailKey = prefs[Keys.EMAIL].orEmpty().trim().lowercase()
            if (emailKey.isNotBlank()) {
                val map = decodeAccountCache(prefs[Keys.ACCOUNT_PROFILE_CACHE_JSON] ?: "{}").toMutableMap()
                val existing = map[emailKey]
                if (existing != null) {
                    map[emailKey] = existing.copy(equippedFrameId = nextFrameId)
                    prefs[Keys.ACCOUNT_PROFILE_CACHE_JSON] = encodeAccountCache(map)
                }
            }
        }
    }

    suspend fun joinAgency(name: String, code: String) {
        context.auraDataStore.edit { prefs ->
            prefs[Keys.AGENCY_NAME] = name.trim()
            prefs[Keys.AGENCY_CODE] = code.trim()
        }
    }

    suspend fun createOrJoinFamily(familyName: String, userProfile: UserProfile) {
        context.auraDataStore.edit { prefs ->
            val members = listOf(
                FamilyMember(
                    uid = userProfile.uid.ifBlank { "1001" },
                    name = userProfile.name.ifBlank { runtimeStr("You", "आप") },
                    roleLabel = "Leader",
                    avatarIndex = userProfile.avatarIndex
                )
            )
            val state = FamilyState(
                name = familyName.trim(),
                points = 0,
                completedTaskIds = emptySet(),
                members = members
            )
            prefs[Keys.FAMILY_JSON] = encodeFamily(state)
        }
    }

    suspend fun completeFamilyTask(taskId: String, rewardPoints: Int) {
        context.auraDataStore.edit { prefs ->
            val current = decodeFamily(prefs[Keys.FAMILY_JSON] ?: return@edit) ?: return@edit
            if (!current.completedTaskIds.contains(taskId)) {
                val updated = current.copy(
                    points = current.points + rewardPoints,
                    completedTaskIds = current.completedTaskIds + taskId
                )
                prefs[Keys.FAMILY_JSON] = encodeFamily(updated)
            }
        }
    }

    suspend fun leaveFamily() {
        context.auraDataStore.edit { prefs ->
            prefs.remove(Keys.FAMILY_JSON)
        }
    }

    suspend fun syncCachedFamilySummary(family: FamilyDetail?) {
        context.auraDataStore.edit { prefs ->
            if (family == null) {
                prefs.remove(Keys.FAMILY_JSON)
            } else {
                val existing = prefs[Keys.FAMILY_JSON]?.let { decodeFamily(it) }
                val leaderMember = FamilyMember(
                    uid = family.leaderUid.ifBlank { "1001" },
                    name = family.leaderName.ifBlank { "Leader" },
                    roleLabel = "Leader",
                    avatarIndex = 0
                )
                val updated = FamilyState(
                    name = family.name,
                    points = family.pointsTotal.toInt(),
                    completedTaskIds = existing?.completedTaskIds ?: emptySet(),
                    members = existing?.members?.takeIf { it.isNotEmpty() } ?: listOf(leaderMember)
                )
                prefs[Keys.FAMILY_JSON] = encodeFamily(updated)
            }
        }
    }

    suspend fun updateAppSettings(transform: (AppSettingsState) -> AppSettingsState) {
        context.auraDataStore.edit { prefs ->
            val current = prefs[Keys.SETTINGS_JSON]?.let { decodeAppSettings(it) } ?: AppSettingsState()
            val updated = transform(current)
            prefs[Keys.SETTINGS_JSON] = encodeAppSettings(updated)
        }
    }

    suspend fun submitFeedback(category: String, message: String) {
        context.auraDataStore.edit { prefs ->
            val current = decodeFeedback(prefs[Keys.FEEDBACK_JSON] ?: "[]")
            val entry = FeedbackEntry(
                id = "fb_${System.currentTimeMillis()}",
                category = category,
                message = message.trim(),
                timeLabel = runtimeStr("Just now", "अभी")
            )
            prefs[Keys.FEEDBACK_JSON] = encodeFeedback(listOf(entry) + current)
        }
    }

    suspend fun toggleFollowUser(userId: String) {
        context.auraDataStore.edit { prefs ->
            val current = prefs[Keys.FOLLOWED_USER_IDS] ?: emptySet()
            val updated = if (current.contains(userId)) {
                current - userId
            } else {
                current + userId
            }
            prefs[Keys.FOLLOWED_USER_IDS] = updated
            prefs[Keys.FOLLOWING] = updated.size
        }
    }

    suspend fun saveChatThreads(threads: List<ChatThread>) {
        context.auraDataStore.edit { prefs ->
            prefs[Keys.CHAT_THREADS_JSON] = encodeChatThreads(threads)
        }
    }

    suspend fun saveRoomModeration(roomId: String, state: RoomModerationState) {
        context.auraDataStore.edit { prefs ->
            val currentJson = prefs[Keys.ROOM_MODERATION_JSON] ?: "{}"
            val map = decodeRoomModeration(currentJson).toMutableMap()
            if (map[roomId] == state) return@edit
            map[roomId] = state
            val nextJson = encodeRoomModeration(map)
            if (nextJson != currentJson) {
                prefs[Keys.ROOM_MODERATION_JSON] = nextJson
            }
        }
    }

    suspend fun saveRoomModerations(entries: Map<String, RoomModerationState>) {
        if (entries.isEmpty()) return
        context.auraDataStore.edit { prefs ->
            val currentJson = prefs[Keys.ROOM_MODERATION_JSON] ?: "{}"
            val map = decodeRoomModeration(currentJson).toMutableMap()
            var changed = false
            for ((roomId, state) in entries) {
                if (map[roomId] != state) {
                    map[roomId] = state
                    changed = true
                }
            }
            if (!changed) return@edit
            val nextJson = encodeRoomModeration(map)
            if (nextJson != currentJson) {
                prefs[Keys.ROOM_MODERATION_JSON] = nextJson
            }
        }
    }

    suspend fun setUserUid(uid: String, cacheKeyAuthUid: String = "") {
        val cleanUid = uid.trim()
        if (cleanUid.isBlank()) return
        context.auraDataStore.edit { prefs ->
            prefs[Keys.UID] = cleanUid
            val map = decodeAccountCache(prefs[Keys.ACCOUNT_PROFILE_CACHE_JSON] ?: "{}").toMutableMap()
            val emailKey = prefs[Keys.EMAIL].orEmpty().trim().lowercase()
            if (emailKey.isNotBlank()) {
                map[emailKey]?.let { map[emailKey] = it.copy(uid = cleanUid) }
            }
            if (cacheKeyAuthUid.isNotBlank()) {
                val authKey = "auth_$cacheKeyAuthUid"
                map[authKey]?.let { map[authKey] = it.copy(uid = cleanUid) }
            }
            prefs[Keys.ACCOUNT_PROFILE_CACHE_JSON] = encodeAccountCache(map)
        }
    }

    suspend fun setMyRoomId(roomId: String) {
        context.auraDataStore.edit { prefs ->
            if (prefs[Keys.MY_ROOM_ID] == roomId) return@edit
            prefs[Keys.MY_ROOM_ID] = roomId
            val emailKey = prefs[Keys.EMAIL].orEmpty().trim().lowercase()
            if (emailKey.isNotBlank()) {
                val map = decodeAccountCache(prefs[Keys.ACCOUNT_PROFILE_CACHE_JSON] ?: "{}").toMutableMap()
                val existing = map[emailKey]
                if (existing != null && existing.myRoomId != roomId) {
                    map[emailKey] = existing.copy(myRoomId = roomId)
                    prefs[Keys.ACCOUNT_PROFILE_CACHE_JSON] = encodeAccountCache(map)
                }
            }
        }
    }

    suspend fun upsertSavedRoom(room: LiveRoom) {
        context.auraDataStore.edit { prefs ->
            val existing = decodeSavedRooms(prefs[Keys.SAVED_ROOMS_JSON] ?: "[]")
            val updated = listOf(room) + existing.filterNot { it.id == room.id }
            prefs[Keys.SAVED_ROOMS_JSON] = encodeSavedRooms(updated)
        }
    }

    suspend fun replaceSavedRooms(rooms: List<LiveRoom>) {
        val nextJson = encodeSavedRooms(rooms)
        context.auraDataStore.edit { prefs ->
            if (prefs[Keys.SAVED_ROOMS_JSON] != nextJson) {
                prefs[Keys.SAVED_ROOMS_JSON] = nextJson
            }
        }
    }

    suspend fun saveProfile(
        phone: String = "",
        email: String = "",
        loginMethod: String,
        name: String,
        bio: String,
        interests: Set<String>,
        avatarIndex: Int,
        avatarUrl: String? = null,
        existingUid: String? = null,
        cacheKeyAuthUid: String = "",
        country: String? = null,
        coins: Long? = null,
        diamonds: Int? = null,
        level: Int? = null,
        wealthXp: Long? = null,
        isBanned: Boolean? = null,
        myRoomId: String? = null
    ) {
        val cleanUid = existingUid?.removePrefix("AURA")?.takeIf { it.isNotBlank() }.orEmpty()
        val cleanEmail = email.trim()
        val cleanName = name.trim()
        val cleanBio = bio.trim()
        context.auraDataStore.edit { prefs ->
            prefs[Keys.IS_LOGGED_IN] = true
            prefs[Keys.PHONE] = phone
            prefs[Keys.EMAIL] = cleanEmail
            prefs[Keys.LOGIN_METHOD] = loginMethod
            prefs[Keys.NAME] = cleanName
            prefs[Keys.BIO] = cleanBio
            if (cleanUid.isNotBlank()) prefs[Keys.UID] = cleanUid
            prefs[Keys.INTERESTS] = interests
            prefs[Keys.AVATAR_INDEX] = avatarIndex
            if (avatarUrl != null) {
                prefs[Keys.AVATAR_URL] = avatarUrl.trim()
            }
            if (!country.isNullOrBlank()) {
                val existingCountry = prefs[Keys.COUNTRY].orEmpty()
                if (existingCountry.isBlank()) {
                    prefs[Keys.COUNTRY] = country.trim()
                }
            }
            if (coins != null) prefs[Keys.COINS] = coins.toString()
            if (diamonds != null) prefs[Keys.DIAMONDS] = diamonds
            if (wealthXp != null) {
                writeWealthXp(prefs, wealthXp)
            } else if (level != null) {
                prefs[Keys.LEVEL] = level.coerceIn(0, 200)
            }
            if (isBanned != null) prefs[Keys.IS_BANNED] = isBanned
            if (!myRoomId.isNullOrBlank()) prefs[Keys.MY_ROOM_ID] = myRoomId

            if (prefs[Keys.LEVEL] == null) prefs[Keys.LEVEL] = 0
            if (prefs[Keys.WEALTH_XP_LONG] == null && prefs[Keys.WEALTH_XP] == null) prefs[Keys.WEALTH_XP_LONG] = 0L
            if (prefs[Keys.DIAMONDS] == null) prefs[Keys.DIAMONDS] = 0
            if (prefs[Keys.COINS] == null) prefs[Keys.COINS] = "100"
            if (prefs[Keys.FOLLOWERS] == null) prefs[Keys.FOLLOWERS] = 0
            if (prefs[Keys.FOLLOWING] == null) prefs[Keys.FOLLOWING] = 0
            if (prefs[Keys.FRIENDS] == null) prefs[Keys.FRIENDS] = 0

            val resolvedAvatar = avatarUrl?.trim() ?: prefs[Keys.AVATAR_URL].orEmpty()
            val entry = CachedAccountProfile(
                name = cleanName,
                bio = cleanBio,
                uid = cleanUid.ifBlank { prefs[Keys.UID].orEmpty() },
                country = prefs[Keys.COUNTRY].orEmpty(),
                avatarIndex = avatarIndex,
                avatarUrl = resolvedAvatar,
                myRoomId = prefs[Keys.MY_ROOM_ID].orEmpty(),
                equippedFrameId = prefs[Keys.EQUIPPED_FRAME_ID]
            )
            val cache = decodeAccountCache(prefs[Keys.ACCOUNT_PROFILE_CACHE_JSON] ?: "{}").toMutableMap()
            if (cleanEmail.isNotBlank()) cache[cleanEmail.lowercase()] = entry
            if (cacheKeyAuthUid.isNotBlank()) cache["auth_$cacheKeyAuthUid"] = entry
            prefs[Keys.ACCOUNT_PROFILE_CACHE_JSON] = encodeAccountCache(cache)
        }
    }

    suspend fun applyRemoteFirestoreSnapshot(
        uid: String,
        country: String,
        name: String,
        avatarUrl: String,
        coins: Long,
        diamonds: Int,
        level: Int,
        wealthXp: Long,
        isBanned: Boolean,
        myRoomId: String,
        equippedFrameId: String?,
        equippedEntryId: String?,
        equippedBubbleId: String?,
        equippedGiftPattiId: String?,
        username: String = "",
        equippedEntryUrl: String = "",
        equippedEntryType: String = "",
        coverUrl: String = "",
        bio: String = "",
        noblePoints: Long = 0L,
        remoteVipLevel: Int = 0,
        equippedProfileCardId: String? = null
    ) {
        context.auraDataStore.edit { prefs ->
            if (uid.isNotBlank()) prefs[Keys.UID] = uid
            if (country.isNotBlank()) prefs[Keys.COUNTRY] = country
            if (name.isNotBlank()) prefs[Keys.NAME] = name
            if (username.isNotBlank()) prefs[Keys.USERNAME] = username
            if (avatarUrl.isNotBlank()) prefs[Keys.AVATAR_URL] = avatarUrl
            if (coverUrl.isNotBlank()) prefs[Keys.COVER_URL] = coverUrl
            if (bio.isNotBlank()) prefs[Keys.BIO] = bio
            val pendingSpend = decodePendingSettlements(prefs[Keys.PENDING_GIFT_SETTLEMENTS_JSON] ?: "[]")
                .sumOf { it.totalDiamonds }
                .coerceAtLeast(0L)
            prefs[Keys.COINS] = (coins - pendingSpend).coerceAtLeast(0L).toString()
            prefs[Keys.DIAMONDS] = diamonds
            val effectiveXp = (wealthXp + pendingSpend).coerceAtLeast(0L)
            writeWealthXp(prefs, effectiveXp)
            if (level > computeLevelForXp(effectiveXp)) {
                prefs[Keys.LEVEL] = level.coerceIn(0, 200)
            }
            prefs[Keys.IS_BANNED] = isBanned
            val effectiveNoble = maxOf(prefs[Keys.NOBLE_POINTS] ?: 0L, noblePoints)
            if (effectiveNoble > 0L) prefs[Keys.NOBLE_POINTS] = effectiveNoble
            val unlockedByNoble = ProfileStoreData.vipTiers.filter {
                effectiveNoble >= it.requiredNoblePoints || it.level <= remoteVipLevel
            }
            val effectiveVip = maxOf(
                prefs[Keys.VIP_LEVEL] ?: 0,
                remoteVipLevel,
                unlockedByNoble.maxOfOrNull { it.level } ?: 0
            )
            if (effectiveVip > 0) {
                prefs[Keys.VIP_LEVEL] = effectiveVip
                val owned = (prefs[Keys.OWNED_VIP_LEVELS] ?: emptySet()).toMutableSet()
                val backpack = (prefs[Keys.BACKPACK_ITEM_IDS] ?: emptySet())
                    .filterNot { ProfileStoreData.isVipCosmeticForOtherTier(it, effectiveVip) }
                    .toMutableSet()
                unlockedByNoble.forEach { t ->
                    owned.add(t.level.toString())
                }
                backpack.addAll(ProfileStoreData.vipUnlockedBackpackItemIds(effectiveVip))
                prefs[Keys.OWNED_VIP_LEVELS] = owned
                prefs[Keys.BACKPACK_ITEM_IDS] = backpack
                if (equippedProfileCardId == null && prefs[Keys.EQUIPPED_PROFILE_CARD_ID] == null) {
                    prefs[Keys.EQUIPPED_PROFILE_CARD_ID] = "vip_profile_card_$effectiveVip"
                }
            }
            if (myRoomId.isNotBlank()) prefs[Keys.MY_ROOM_ID] = myRoomId
            if (!equippedFrameId.isNullOrBlank()) {
                prefs[Keys.EQUIPPED_FRAME_ID] = equippedFrameId
            } else {
                prefs.remove(Keys.EQUIPPED_FRAME_ID)
            }
            if (!equippedEntryId.isNullOrBlank()) {
                val sameEntry = prefs[Keys.EQUIPPED_ENTRY_ID] == equippedEntryId
                prefs[Keys.EQUIPPED_ENTRY_ID] = equippedEntryId
                val effectiveUrl = equippedEntryUrl.trim()
                if (effectiveUrl.isNotBlank()) {
                    val normalizedType = com.auralive.app.room.RoomController.normalizeEntryMediaType(
                        effectiveUrl,
                        equippedEntryType
                    )
                    prefs[Keys.EQUIPPED_ENTRY_URL] = effectiveUrl
                    prefs[Keys.EQUIPPED_ENTRY_TYPE] = normalizedType
                } else if (!sameEntry) {
                    prefs.remove(Keys.EQUIPPED_ENTRY_URL)
                    prefs.remove(Keys.EQUIPPED_ENTRY_TYPE)
                } else if (equippedEntryType.isNotBlank()) {
                    val existingUrl = prefs[Keys.EQUIPPED_ENTRY_URL].orEmpty()
                    prefs[Keys.EQUIPPED_ENTRY_TYPE] = com.auralive.app.room.RoomController.normalizeEntryMediaType(
                        existingUrl,
                        equippedEntryType
                    )
                }
            } else {
                prefs.remove(Keys.EQUIPPED_ENTRY_ID)
                prefs.remove(Keys.EQUIPPED_ENTRY_URL)
                prefs.remove(Keys.EQUIPPED_ENTRY_TYPE)
            }
            if (!equippedBubbleId.isNullOrBlank()) {
                prefs[Keys.EQUIPPED_BUBBLE_ID] = equippedBubbleId
            } else {
                prefs.remove(Keys.EQUIPPED_BUBBLE_ID)
            }
            if (!equippedGiftPattiId.isNullOrBlank()) {
                prefs[Keys.EQUIPPED_PATTI_ID] = equippedGiftPattiId
            } else {
                prefs.remove(Keys.EQUIPPED_PATTI_ID)
            }
            if (equippedProfileCardId != null) prefs[Keys.EQUIPPED_PROFILE_CARD_ID] = equippedProfileCardId
        }
    }

    suspend fun setCoverUrl(url: String) {
        val clean = url.trim()
        context.auraDataStore.edit { prefs ->
            if (prefs[Keys.COVER_URL] != clean) {
                prefs[Keys.COVER_URL] = clean
            }
        }
    }

    suspend fun getCachedAccountProfile(email: String, authUid: String): CachedAccountProfile? {
        var found: CachedAccountProfile? = null
        context.auraDataStore.edit { prefs ->
            val cache = decodeAccountCache(prefs[Keys.ACCOUNT_PROFILE_CACHE_JSON] ?: "{}")
            val byAuth = if (authUid.isNotBlank()) cache["auth_$authUid"] else null
            val byEmail = if (email.isNotBlank()) cache[email.trim().lowercase()] else null
            found = byAuth ?: byEmail
        }
        return found
    }

    private fun encodeAccountCache(map: Map<String, CachedAccountProfile>): String {
        val root = JSONObject()
        map.forEach { (k, v) ->
            root.put(
                k,
                JSONObject().apply {
                    put("name", v.name)
                    put("bio", v.bio)
                    put("uid", v.uid)
                    put("country", v.country)
                    put("avatarIndex", v.avatarIndex)
                    put("avatarUrl", v.avatarUrl)
                    put("myRoomId", v.myRoomId)
                    put("equippedFrameId", v.equippedFrameId ?: "")
                }
            )
        }
        return root.toString()
    }

    private fun decodeAccountCache(json: String): Map<String, CachedAccountProfile> {
        return try {
            val root = JSONObject(json)
            val map = linkedMapOf<String, CachedAccountProfile>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val o = root.optJSONObject(key) ?: continue
                map[key] = CachedAccountProfile(
                    name = o.optString("name", ""),
                    bio = o.optString("bio", ""),
                    uid = o.optString("uid", ""),
                    country = o.optString("country", ""),
                    avatarIndex = o.optInt("avatarIndex", 0),
                    avatarUrl = o.optString("avatarUrl", ""),
                    myRoomId = o.optString("myRoomId", ""),
                    equippedFrameId = o.optString("equippedFrameId", "").ifBlank { null }
                )
            }
            map
        } catch (_: Exception) {
            emptyMap()
        }
    }

    suspend fun addRecentSearch(isRoomTab: Boolean, queryId: String) {
        val clean = queryId.trim()
        if (clean.isBlank()) return
        val key = if (isRoomTab) Keys.RECENT_ROOM_SEARCH_JSON else Keys.RECENT_USER_SEARCH_JSON
        context.auraDataStore.edit { prefs ->
            val current = decodeStringList(prefs[key] ?: "[]")
            val updated = (listOf(clean) + current.filterNot { it == clean }).take(15)
            prefs[key] = JSONArray().apply { updated.forEach { put(it) } }.toString()
        }
    }

    suspend fun clearRecentSearches(isRoomTab: Boolean) {
        val key = if (isRoomTab) Keys.RECENT_ROOM_SEARCH_JSON else Keys.RECENT_USER_SEARCH_JSON
        context.auraDataStore.edit { prefs ->
            prefs.remove(key)
        }
    }

    suspend fun createMoment(
        author: UserProfile,
        caption: String,
        photoFilePath: String?
    ) {
        context.auraDataStore.edit { prefs ->
            val current = prefs[Keys.MOMENTS_JSON]?.let { decodeMoments(it) }
                ?: emptyList()
            val newMoment = MomentPost(
                id = "moment_${System.currentTimeMillis()}",
                authorId = RoomController.LOCAL_USER_ID,
                authorName = author.name.ifBlank { "Aura User" },
                authorUid = author.uid,
                authorLevel = author.level,
                authorAvatarIndex = author.avatarIndex,
                authorAvatarUrl = author.avatarUrl,
                authorFrameId = author.equippedFrameId,
                caption = caption.trim(),
                photoFilePath = photoFilePath,
                photoPresetIndex = -1,
                timeLabel = runtimeStr("Just now", "अभी"),
                likesCount = 0,
                isLikedByMe = false,
                giftCount = 0,
                shareCount = 0,
                comments = emptyList(),
                isReported = false,
                country = author.country
            )
            prefs[Keys.MOMENTS_JSON] = encodeMoments(listOf(newMoment) + current)
        }
    }

    suspend fun toggleMomentLike(momentId: String) {
        context.auraDataStore.edit { prefs ->
            val current = prefs[Keys.MOMENTS_JSON]?.let { decodeMoments(it) }
                ?: emptyList()
            val updated = current.map { post ->
                if (post.id == momentId) {
                    val nowLiked = !post.isLikedByMe
                    post.copy(
                        isLikedByMe = nowLiked,
                        likesCount = (post.likesCount + if (nowLiked) 1 else -1).coerceAtLeast(0)
                    )
                } else {
                    post
                }
            }
            prefs[Keys.MOMENTS_JSON] = encodeMoments(updated)
        }
    }

    suspend fun addMomentComment(
        momentId: String,
        author: UserProfile,
        commentText: String
    ) {
        val clean = commentText.trim()
        if (clean.isEmpty()) return
        context.auraDataStore.edit { prefs ->
            val current = prefs[Keys.MOMENTS_JSON]?.let { decodeMoments(it) }
                ?: emptyList()
            val newComment = MomentComment(
                id = "mc_${System.currentTimeMillis()}",
                authorId = RoomController.LOCAL_USER_ID,
                authorName = author.name.ifBlank { "Aura User" },
                authorUid = author.uid.ifBlank { "1001" },
                authorAvatarIndex = author.avatarIndex,
                text = clean,
                timeLabel = runtimeStr("Just now", "अभी")
            )
            val updated = current.map { post ->
                if (post.id == momentId) {
                    post.copy(comments = post.comments + newComment)
                } else {
                    post
                }
            }
            prefs[Keys.MOMENTS_JSON] = encodeMoments(updated)
        }
    }

    suspend fun sendMomentGift(
        momentId: String,
        gift: MomentGiftItem
    ): Boolean {
        var success = false
        context.auraDataStore.edit { prefs ->
            val currentBalance = prefs[Keys.COINS]?.toLongOrNull() ?: 0L
            if (currentBalance < gift.diamondsCost.toLong()) {
                success = false
                return@edit
            }
            val current = prefs[Keys.MOMENTS_JSON]?.let { decodeMoments(it) }
                ?: emptyList()
            val targetPost = current.firstOrNull { it.id == momentId } ?: return@edit

            prefs[Keys.COINS] = (currentBalance - gift.diamondsCost.toLong()).toString()
            val newXp = readWealthXp(prefs) + gift.diamondsCost.toLong()
            writeWealthXp(prefs, newXp)
            appendWalletTransaction(
                prefs = prefs,
                title = "Moment Gift: ${gift.name} (${targetPost.authorName})",
                amountDelta = -gift.diamondsCost
            )

            val updatedMoments = current.map { post ->
                if (post.id == momentId) post.copy(giftCount = post.giftCount + 1) else post
            }
            prefs[Keys.MOMENTS_JSON] = encodeMoments(updatedMoments)

            val boosts = (prefs[Keys.GIFT_RANK_BOOST_JSON]?.let { decodeGiftBoostMap(it) }
                ?: emptyMap()).toMutableMap()
            if (targetPost.authorId == RoomController.LOCAL_USER_ID) {
                val curMy = prefs[Keys.MY_GIFT_ACTIVITY_SCORE]?.toLongOrNull() ?: 0L
                prefs[Keys.MY_GIFT_ACTIVITY_SCORE] = (curMy + gift.diamondsCost).toString()
            } else {
                boosts[targetPost.authorId] = (boosts[targetPost.authorId] ?: 0L) + gift.diamondsCost
                prefs[Keys.GIFT_RANK_BOOST_JSON] = encodeGiftBoostMap(boosts)
                val curMy = prefs[Keys.MY_GIFT_ACTIVITY_SCORE]?.toLongOrNull() ?: 0L
                prefs[Keys.MY_GIFT_ACTIVITY_SCORE] = (curMy + gift.diamondsCost).toString()
            }
            success = true
        }
        return success
    }

    suspend fun incrementMomentShare(momentId: String) {
        context.auraDataStore.edit { prefs ->
            val current = prefs[Keys.MOMENTS_JSON]?.let { decodeMoments(it) }
                ?: emptyList()
            val updated = current.map { post ->
                if (post.id == momentId) post.copy(shareCount = post.shareCount + 1) else post
            }
            prefs[Keys.MOMENTS_JSON] = encodeMoments(updated)
        }
    }

    suspend fun deleteMoment(momentId: String) {
        context.auraDataStore.edit { prefs ->
            val current = prefs[Keys.MOMENTS_JSON]?.let { decodeMoments(it) }
                ?: emptyList()
            val updated = current.filterNot { it.id == momentId }
            prefs[Keys.MOMENTS_JSON] = encodeMoments(updated)
        }
    }

    suspend fun reportMoment(momentId: String) {
        context.auraDataStore.edit { prefs ->
            val current = prefs[Keys.MOMENTS_JSON]?.let { decodeMoments(it) }
                ?: emptyList()
            val updated = current.map { post ->
                if (post.id == momentId) post.copy(isReported = true) else post
            }
            prefs[Keys.MOMENTS_JSON] = encodeMoments(updated)
        }
    }

    suspend fun addJoinedRoomId(roomId: String) {
        if (roomId.isBlank()) return
        context.auraDataStore.edit { prefs ->
            val current = prefs[Keys.JOINED_ROOM_IDS] ?: emptySet()
            if (roomId in current) return@edit
            prefs[Keys.JOINED_ROOM_IDS] = current + roomId
        }
    }

    suspend fun mergeAdminGrantedItems(
        grantedIds: Set<String>,
        grantedSpecialUid: String? = null,
        grantedVipLevel: Int? = null
    ) {
        if (grantedIds.isEmpty() && grantedSpecialUid.isNullOrBlank() && (grantedVipLevel == null || grantedVipLevel <= 0)) {
            return
        }
        context.auraDataStore.edit { prefs ->
            if (grantedIds.isNotEmpty()) {
                val current = prefs[Keys.BACKPACK_ITEM_IDS] ?: emptySet()
                if (!grantedIds.all { it in current }) {
                    prefs[Keys.BACKPACK_ITEM_IDS] = current + grantedIds
                }
            }
            val cleanUid = grantedSpecialUid?.trim().orEmpty()
            if (cleanUid.isNotBlank() && prefs[Keys.UID] != cleanUid) {
                prefs[Keys.UID] = cleanUid
            }
            if (grantedVipLevel != null && grantedVipLevel > 0) {
                val vipKey = grantedVipLevel.toString()
                val currentVips = prefs[Keys.OWNED_VIP_LEVELS] ?: emptySet()
                if (vipKey !in currentVips) {
                    prefs[Keys.OWNED_VIP_LEVELS] = currentVips + vipKey
                }
                val nextLevel = maxOf(prefs[Keys.VIP_LEVEL] ?: 0, grantedVipLevel)
                if ((prefs[Keys.VIP_LEVEL] ?: 0) != nextLevel) {
                    prefs[Keys.VIP_LEVEL] = nextLevel
                }
                val vipItems = ProfileStoreData.vipUnlockedBackpackItemIds(nextLevel)
                val cleanedBackpack = (prefs[Keys.BACKPACK_ITEM_IDS] ?: emptySet())
                    .filterNot { ProfileStoreData.isVipCosmeticForOtherTier(it, nextLevel) }
                    .toSet() + vipItems
                if (prefs[Keys.BACKPACK_ITEM_IDS] != cleanedBackpack) {
                    prefs[Keys.BACKPACK_ITEM_IDS] = cleanedBackpack
                }
                if (prefs[Keys.EQUIPPED_PROFILE_CARD_ID] != "") {
                    prefs[Keys.EQUIPPED_PROFILE_CARD_ID] = "vip_profile_card_$nextLevel"
                }
            }
        }
    }

    /** Adds only the active [activeVipLevel] items into Backpack and removes older VIP tier items. */
    suspend fun syncVipBackpackItems(activeVipLevel: Int) {
        val ids = ProfileStoreData.vipUnlockedBackpackItemIds(activeVipLevel)
        context.auraDataStore.edit { prefs ->
            val current = prefs[Keys.BACKPACK_ITEM_IDS] ?: emptySet()
            val cleaned = current.filterNot {
                ProfileStoreData.isVipCosmeticForOtherTier(it, activeVipLevel)
            }.toSet() + ids
            if (cleaned != current) {
                prefs[Keys.BACKPACK_ITEM_IDS] = cleaned
            }
            if (activeVipLevel > 0 && prefs[Keys.EQUIPPED_PROFILE_CARD_ID] == null) {
                prefs[Keys.EQUIPPED_PROFILE_CARD_ID] = "vip_profile_card_$activeVipLevel"
            }
        }
    }

    suspend fun clearSession() {
        context.auraDataStore.edit { prefs ->
            prefs.remove(Keys.IS_LOGGED_IN)
            prefs.remove(Keys.PHONE)
            prefs.remove(Keys.EMAIL)
            prefs.remove(Keys.LOGIN_METHOD)
            prefs.remove(Keys.NAME)
            prefs.remove(Keys.BIO)
            prefs.remove(Keys.UID)
            prefs.remove(Keys.INTERESTS)
            prefs.remove(Keys.AVATAR_INDEX)
            prefs.remove(Keys.AVATAR_URL)
            prefs.remove(Keys.LEVEL)
            prefs.remove(Keys.WEALTH_XP)
            prefs.remove(Keys.WEALTH_XP_LONG)
            prefs.remove(Keys.DIAMONDS)
            prefs.remove(Keys.VIP_LEVEL)
            prefs.remove(Keys.OWNED_VIP_LEVELS)
            prefs.remove(Keys.NOBLE_POINTS)
            prefs.remove(Keys.VIP_HIDE_BADGE)
            prefs.remove(Keys.VIP_SHOW_ENTRY_ANNOUNCEMENT)
            prefs.remove(Keys.VIP_LAST_DAILY_BONUS_DAY)
            prefs.remove(Keys.EQUIPPED_FRAME_ID)
            prefs.remove(Keys.EQUIPPED_ENTRY_ID)
            prefs.remove(Keys.EQUIPPED_ENTRY_URL)
            prefs.remove(Keys.EQUIPPED_ENTRY_TYPE)
            prefs.remove(Keys.EQUIPPED_BUBBLE_ID)
            prefs.remove(Keys.EQUIPPED_PATTI_ID)
            prefs.remove(Keys.EQUIPPED_PROFILE_CARD_ID)
            prefs.remove(Keys.BACKPACK_ITEM_IDS)
            prefs.remove(Keys.WALLET_HISTORY_JSON)
            prefs.remove(Keys.FOLLOWERS)
            prefs.remove(Keys.FOLLOWING)
            prefs.remove(Keys.FRIENDS)
            prefs.remove(Keys.FOLLOWED_USER_IDS)
            prefs.remove(Keys.CHAT_THREADS_JSON)
            prefs.remove(Keys.ROOM_MODERATION_JSON)
            prefs.remove(Keys.FAMILY_JSON)
            prefs.remove(Keys.AGENCY_NAME)
            prefs.remove(Keys.AGENCY_CODE)
            prefs.remove(Keys.SETTINGS_JSON)
            prefs.remove(Keys.FEEDBACK_JSON)
            prefs.remove(Keys.RECENT_USER_SEARCH_JSON)
            prefs.remove(Keys.RECENT_ROOM_SEARCH_JSON)
            prefs.remove(Keys.MOMENTS_JSON)
            prefs.remove(Keys.GIFT_RANK_BOOST_JSON)
            prefs.remove(Keys.MY_GIFT_ACTIVITY_SCORE)
            prefs.remove(Keys.MY_ROOM_ID)
            prefs.remove(Keys.SAVED_ROOMS_JSON)
            prefs.remove(Keys.JOINED_ROOM_IDS)
            prefs.remove(Keys.COUNTRY)
            prefs.remove(Keys.COINS)
            prefs.remove(Keys.IS_BANNED)
            prefs.remove(Keys.BLOCKED_USERS_JSON)
        }
    }

    suspend fun addBlockedUser(entry: GlobalBlockedUser) {
        if (entry.authUid.isBlank() && entry.uid.isBlank()) return
        context.auraDataStore.edit { prefs ->
            val current = decodeGlobalBlockedUsers(prefs[Keys.BLOCKED_USERS_JSON] ?: "[]")
                .filterNot {
                    (entry.authUid.isNotBlank() && it.authUid == entry.authUid) ||
                        (entry.uid.isNotBlank() && it.uid == entry.uid)
                }
            prefs[Keys.BLOCKED_USERS_JSON] = encodeGlobalBlockedUsers(listOf(entry) + current)
        }
    }

    suspend fun removeBlockedUser(authUidOrUid: String) {
        val clean = authUidOrUid.trim()
        if (clean.isBlank()) return
        context.auraDataStore.edit { prefs ->
            val current = decodeGlobalBlockedUsers(prefs[Keys.BLOCKED_USERS_JSON] ?: "[]")
                .filterNot { it.authUid == clean || it.uid == clean }
            prefs[Keys.BLOCKED_USERS_JSON] = encodeGlobalBlockedUsers(current)
        }
    }

    suspend fun replaceBlockedUsers(entries: List<GlobalBlockedUser>) {
        context.auraDataStore.edit { prefs ->
            prefs[Keys.BLOCKED_USERS_JSON] = encodeGlobalBlockedUsers(entries.distinctBy { it.authUid.ifBlank { it.uid } })
        }
    }

    private fun encodeGlobalBlockedUsers(entries: List<GlobalBlockedUser>): String {
        val arr = JSONArray()
        entries.forEach { e ->
            arr.put(
                JSONObject().apply {
                    put("authUid", e.authUid)
                    put("uid", e.uid)
                    put("name", e.name)
                    put("avatarUrl", e.avatarUrl)
                    put("blockedAtMs", e.blockedAtMs)
                }
            )
        }
        return arr.toString()
    }

    private fun decodeGlobalBlockedUsers(json: String): List<GlobalBlockedUser> {
        return try {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val auth = o.optString("authUid", "").trim()
                    val uid = o.optString("uid", "").trim()
                    if (auth.isNotBlank() || uid.isNotBlank()) {
                        add(
                            GlobalBlockedUser(
                                authUid = auth,
                                uid = uid,
                                name = o.optString("name", "User").ifBlank { "User" },
                                avatarUrl = o.optString("avatarUrl", ""),
                                blockedAtMs = o.optLong("blockedAtMs", 0L)
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun decodeStringList(json: String): List<String> {
        return try {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val value = arr.optString(i).trim()
                    if (value.isNotEmpty()) add(value)
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun encodeFamily(state: FamilyState): String {
        val obj = JSONObject().apply {
            put("name", state.name)
            put("points", state.points)
            val tasks = JSONArray()
            state.completedTaskIds.forEach { tasks.put(it) }
            put("completedTaskIds", tasks)
            val members = JSONArray()
            state.members.forEach { m ->
                members.put(
                    JSONObject().apply {
                        put("uid", m.uid)
                        put("name", m.name)
                        put("roleLabel", m.roleLabel)
                        put("avatarIndex", m.avatarIndex)
                    }
                )
            }
            put("members", members)
        }
        return obj.toString()
    }

    private fun decodeFamily(json: String): FamilyState? {
        return try {
            val obj = JSONObject(json)
            val tasksArr = obj.optJSONArray("completedTaskIds") ?: JSONArray()
            val taskIds = buildSet {
                for (i in 0 until tasksArr.length()) add(tasksArr.getString(i))
            }
            val membersArr = obj.optJSONArray("members") ?: JSONArray()
            val members = buildList {
                for (i in 0 until membersArr.length()) {
                    val m = membersArr.getJSONObject(i)
                    add(
                        FamilyMember(
                            uid = m.getString("uid"),
                            name = m.getString("name"),
                            roleLabel = m.optString("roleLabel", "Member"),
                            avatarIndex = m.optInt("avatarIndex", 0)
                        )
                    )
                }
            }
            FamilyState(
                name = obj.getString("name"),
                points = obj.optInt("points", 0),
                completedTaskIds = taskIds,
                members = members
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun encodeAppSettings(s: AppSettingsState): String {
        return JSONObject().apply {
            put("profileVisibleToAll", s.profileVisibleToAll)
            put("showRoomJoinNotice", s.showRoomJoinNotice)
            put("whoCanMessage", s.whoCanMessage)
            put("notifyMessages", s.notifyMessages)
            put("notifyLiveAlerts", s.notifyLiveAlerts)
            put("notifyFamilyTasks", s.notifyFamilyTasks)
            put("voiceQuality", s.voiceQuality)
            put("voiceVolume", s.voiceVolume.toDouble())
            put("noiseCancellation", s.noiseCancellation)
        }.toString()
    }

    private fun decodeAppSettings(json: String): AppSettingsState {
        return try {
            val o = JSONObject(json)
            AppSettingsState(
                profileVisibleToAll = o.optBoolean("profileVisibleToAll", true),
                showRoomJoinNotice = o.optBoolean("showRoomJoinNotice", true),
                whoCanMessage = o.optString("whoCanMessage", "Everyone"),
                notifyMessages = o.optBoolean("notifyMessages", true),
                notifyLiveAlerts = o.optBoolean("notifyLiveAlerts", true),
                notifyFamilyTasks = o.optBoolean("notifyFamilyTasks", true),
                voiceQuality = o.optString("voiceQuality", "HD Voice (96 kbps)"),
                voiceVolume = o.optDouble("voiceVolume", 0.85).toFloat(),
                noiseCancellation = o.optBoolean("noiseCancellation", true)
            )
        } catch (_: Exception) {
            AppSettingsState()
        }
    }

    private fun encodeFeedback(list: List<FeedbackEntry>): String {
        val arr = JSONArray()
        list.forEach { f ->
            arr.put(
                JSONObject().apply {
                    put("id", f.id)
                    put("category", f.category)
                    put("message", f.message)
                    put("timeLabel", f.timeLabel)
                }
            )
        }
        return arr.toString()
    }

    private fun decodeFeedback(json: String): List<FeedbackEntry> {
        return try {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        FeedbackEntry(
                            id = o.getString("id"),
                            category = o.getString("category"),
                            message = o.getString("message"),
                            timeLabel = o.getString("timeLabel")
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun computeLevelForXp(xp: Long): Int {
        return ProfileStoreData.wealthLevelForXp(xp)
    }

    private fun upsertComboWalletTransaction(
        prefs: androidx.datastore.preferences.core.MutablePreferences,
        txId: String,
        title: String,
        amountDelta: Int
    ) {
        val existingList = decodeWalletHistory(prefs[Keys.WALLET_HISTORY_JSON] ?: "[]")
            .filterNot { it.id == txId }
        val next = listOf(
            WalletTransaction(
                id = txId,
                title = title,
                amountDelta = amountDelta,
                timeLabel = runtimeStr("Just now", "अभी")
            )
        ) + existingList
        prefs[Keys.WALLET_HISTORY_JSON] = encodeWalletHistory(next.take(40))
    }

    private fun encodePendingSettlements(list: List<PendingGiftSettlement>): String {
        val arr = JSONArray()
        list.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("comboId", item.comboId)
                    put("authUid", item.authUid)
                    put("roomId", item.roomId)
                    put("senderUid", item.senderUid)
                    put("senderName", item.senderName)
                    put("senderAvatarUrl", item.senderAvatarUrl)
                    put("senderFrameId", item.senderFrameId)
                    put("senderLevel", item.senderLevel)
                    put("senderCountry", item.senderCountry)
                    put("recipientNetworkIds", JSONArray(item.recipientNetworkIds))
                    put("recipientUids", JSONArray(item.recipientUids))
                    put("recipientNames", JSONArray(item.recipientNames))
                    put("totalDiamonds", item.totalDiamonds)
                    put("giftCount", item.giftCount)
                    put("giftName", item.giftName)
                    put("giftId", item.giftId)
                    put("updatedAt", item.updatedAt)
                }
            )
        }
        return arr.toString()
    }

    private fun decodePendingSettlements(json: String): List<PendingGiftSettlement> {
        return try {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val recNetArr = o.optJSONArray("recipientNetworkIds") ?: JSONArray()
                    val recUidArr = o.optJSONArray("recipientUids") ?: JSONArray()
                    val recNameArr = o.optJSONArray("recipientNames") ?: JSONArray()
                    add(
                        PendingGiftSettlement(
                            comboId = o.getString("comboId"),
                            authUid = o.optString("authUid"),
                            roomId = o.optString("roomId"),
                            senderUid = o.optString("senderUid"),
                            senderName = o.optString("senderName"),
                            senderAvatarUrl = o.optString("senderAvatarUrl"),
                            senderFrameId = o.optString("senderFrameId"),
                            senderLevel = o.optInt("senderLevel", 1),
                            senderCountry = o.optString("senderCountry", "India"),
                            recipientNetworkIds = List(recNetArr.length()) { recNetArr.optString(it) },
                            recipientUids = List(recUidArr.length()) { recUidArr.optString(it) },
                            recipientNames = List(recNameArr.length()) { recNameArr.optString(it) },
                            totalDiamonds = o.optLong("totalDiamonds", 0L),
                            giftCount = o.optInt("giftCount", 1),
                            giftName = o.optString("giftName"),
                            updatedAt = o.optLong("updatedAt", 0L),
                            giftId = o.optString("giftId")
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun appendWalletTransaction(
        prefs: androidx.datastore.preferences.core.MutablePreferences,
        title: String,
        amountDelta: Int
    ) {
        val current = decodeWalletHistory(prefs[Keys.WALLET_HISTORY_JSON] ?: "[]")
        val next = listOf(
            WalletTransaction(
                id = "tx_${System.currentTimeMillis()}",
                title = title,
                amountDelta = amountDelta,
                timeLabel = runtimeStr("Just now", "अभी")
            )
        ) + current
        prefs[Keys.WALLET_HISTORY_JSON] = encodeWalletHistory(next.take(40))
    }

    private fun encodeWalletHistory(list: List<WalletTransaction>): String {
        val arr = JSONArray()
        list.forEach { tx ->
            arr.put(
                JSONObject().apply {
                    put("id", tx.id)
                    put("title", tx.title)
                    put("amountDelta", tx.amountDelta)
                    put("timeLabel", tx.timeLabel)
                }
            )
        }
        return arr.toString()
    }

    private fun decodeWalletHistory(json: String): List<WalletTransaction> {
        return try {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        WalletTransaction(
                            id = o.getString("id"),
                            title = o.getString("title"),
                            amountDelta = o.getInt("amountDelta"),
                            timeLabel = o.getString("timeLabel")
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun encodeRoomModeration(map: Map<String, RoomModerationState>): String {
        val root = JSONObject()
        map.forEach { (roomId, state) ->
            val obj = JSONObject()
            val admins = JSONArray()
            state.adminIds.forEach { admins.put(it) }
            obj.put("adminIds", admins)
            val blocked = JSONArray()
            state.blockedUsers.forEach { p ->
                blocked.put(
                    JSONObject().apply {
                        put("userId", p.userId)
                        put("name", p.name)
                        put("uid", p.uid)
                        put("avatarIndex", p.avatarIndex)
                    }
                )
            }
            obj.put("blockedUsers", blocked)
            val joined = JSONArray()
            state.joinedMemberIds.forEach { joined.put(it) }
            obj.put("joinedMemberIds", joined)
            val savedMembersArr = JSONArray()
            state.savedMembers.forEach { m ->
                savedMembersArr.put(
                    JSONObject().apply {
                        put("userId", m.userId)
                        put("name", m.name)
                        put("uid", m.uid)
                        put("avatarIndex", m.avatarIndex)
                        put("avatarUrl", m.avatarUrl)
                        put("role", m.role.name)
                    }
                )
            }
            obj.put("savedMembers", savedMembersArr)
            root.put(roomId, obj)
        }
        return root.toString()
    }

    private fun encodeSavedRooms(rooms: List<LiveRoom>): String {
        val arr = JSONArray()
        rooms.forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("id", r.id)
                    put("name", r.name)
                    put("hostName", r.hostName)
                    put("category", r.category)
                    put("listenerCount", r.listenerCount)
                    put("emoji", r.emoji)
                    put("gradientIndex", r.gradientIndex)
                    put("badge", r.badge ?: "")
                    put("hostAvatarIndex", r.hostAvatarIndex)
                    put("hostAvatarUrl", r.hostAvatarUrl)
                    put("isUserCreated", r.isUserCreated)
                    put("seatCount", r.seatCount)
                    put("hasPassword", r.hasPassword)
                    put("password", r.password)
                    put("uid", r.uid)
                    put("ownerId", r.ownerId)
                    put("ownerUid", r.ownerUid)
                    put("country", r.country)
                    put("isLive", r.isLive)
                    put("photoPath", r.photoPath ?: "")
                    put("announcement", r.announcement)
                    put("language", r.language)
                    put("seatPermission", r.seatPermission)
                    put("micPermission", r.micPermission)
                    put("isPrivateRoom", r.isPrivateRoom)
                    put("hostFrameId", r.hostFrameId ?: "")
                    put("wallpaperUrl", r.wallpaperUrl)
                    put("giftScoreTotal", r.giftScoreTotal)
                    put("giftScoreToday", r.giftScoreToday)
                    put("giftScoreWeek", r.giftScoreWeek)
                    put("giftScoreMonth", r.giftScoreMonth)
                }
            )
        }
        return arr.toString()
    }

    private fun decodeSavedRooms(json: String): List<LiveRoom> {
        return try {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val category = o.optString("category", "Music")
                    val uid = o.optString("uid", "1001")
                    add(
                        LiveRoom(
                            id = o.getString("id"),
                            name = o.optString("name", "Aura Room"),
                            hostName = o.optString("hostName", "Aura Host"),
                            category = category,
                            listenerCount = o.optString("listenerCount", "0"),
                            emoji = o.optString("emoji", RoomCatalog.emojiForCategory(category)),
                            gradientIndex = o.optInt("gradientIndex", 0),
                            badge = o.optString("badge", "").ifBlank { null },
                            hostAvatarIndex = o.optInt("hostAvatarIndex", 0),
                            hostAvatarUrl = o.optString("hostAvatarUrl", ""),
                            isUserCreated = o.optBoolean("isUserCreated", true),
                            seatCount = o.optInt("seatCount", 8).coerceIn(8, 20),
                            hasPassword = o.optBoolean("hasPassword", false),
                            password = o.optString("password", ""),
                            uid = uid,
                            ownerId = o.optString("ownerId", RoomController.LOCAL_USER_ID),
                            ownerUid = o.optString("ownerUid", uid),
                            country = o.optString("country", "India"),
                            isLive = o.optBoolean("isLive", false),
                            photoPath = o.optString("photoPath", "").ifBlank { null },
                            announcement = o.optString("announcement", ""),
                            language = o.optString("language", "English"),
                            seatPermission = o.optString("seatPermission", "Everyone"),
                            micPermission = o.optString("micPermission", "Everyone"),
                            isPrivateRoom = o.optBoolean("isPrivateRoom", false),
                            hostFrameId = o.optString("hostFrameId", "").ifBlank { null },
                            wallpaperUrl = o.optString("wallpaperUrl", ""),
                            giftScoreTotal = o.optLong("giftScoreTotal", 0L),
                            giftScoreToday = o.optLong("giftScoreToday", 0L),
                            giftScoreWeek = o.optLong("giftScoreWeek", 0L),
                            giftScoreMonth = o.optLong("giftScoreMonth", 0L)
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun decodeRoomModeration(json: String): Map<String, RoomModerationState> {
        return try {
            val root = JSONObject(json)
            val result = mutableMapOf<String, RoomModerationState>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val roomId = keys.next()
                val obj = root.getJSONObject(roomId)
                val adminArr = obj.optJSONArray("adminIds") ?: JSONArray()
                val adminIds = buildSet {
                    for (i in 0 until adminArr.length()) {
                        add(adminArr.getString(i))
                    }
                }
                val blockedArr = obj.optJSONArray("blockedUsers") ?: JSONArray()
                val blocked = buildList {
                    for (i in 0 until blockedArr.length()) {
                        val bObj = blockedArr.getJSONObject(i)
                        add(
                            RoomParticipant(
                                userId = bObj.getString("userId"),
                                name = bObj.getString("name"),
                                uid = bObj.optString("uid", "1002"),
                                avatarIndex = bObj.optInt("avatarIndex", 0),
                                avatarUrl = bObj.optString("avatarUrl", ""),
                                role = RoomRole.MEMBER
                            )
                        )
                    }
                }
                val joinedArr = obj.optJSONArray("joinedMemberIds") ?: JSONArray()
                val joinedIds = buildSet {
                    for (i in 0 until joinedArr.length()) {
                        add(joinedArr.getString(i))
                    }
                }
                val savedMembersArr = obj.optJSONArray("savedMembers") ?: JSONArray()
                val savedMembers = buildList {
                    for (i in 0 until savedMembersArr.length()) {
                        val mObj = savedMembersArr.getJSONObject(i)
                        val roleStr = mObj.optString("role", RoomRole.MEMBER.name)
                        add(
                            RoomParticipant(
                                userId = mObj.getString("userId"),
                                name = mObj.optString("name", "Member"),
                                uid = mObj.optString("uid", "1001"),
                                avatarIndex = mObj.optInt("avatarIndex", 0),
                                avatarUrl = mObj.optString("avatarUrl", ""),
                                role = RoomRole.entries.firstOrNull { it.name == roleStr } ?: RoomRole.MEMBER
                            )
                        )
                    }
                }
                result[roomId] = RoomModerationState(
                    adminIds = adminIds,
                    blockedUsers = blocked,
                    joinedMemberIds = joinedIds,
                    savedMembers = savedMembers
                )
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun encodeChatThreads(threads: List<ChatThread>): String {
        val rootArray = JSONArray()
        threads.forEach { thread ->
            val obj = JSONObject().apply {
                put("userId", thread.userId)
                put("userName", thread.userName)
                put("uid", thread.uid)
                put("avatarIndex", thread.avatarIndex)
                put("isOnline", thread.isOnline)
                put("unreadCount", thread.unreadCount)
                put("lastTimeLabel", thread.lastTimeLabel)
                val msgArray = JSONArray()
                thread.messages.forEach { msg ->
                    msgArray.put(
                        JSONObject().apply {
                            put("id", msg.id)
                            put("text", msg.text)
                            put("isFromMe", msg.isFromMe)
                            put("timestampLabel", msg.timestampLabel)
                        }
                    )
                }
                put("messages", msgArray)
            }
            rootArray.put(obj)
        }
        return rootArray.toString()
    }

    private fun decodeChatThreads(json: String): List<ChatThread> {
        return try {
            val rootArray = JSONArray(json)
            buildList {
                for (i in 0 until rootArray.length()) {
                    val obj = rootArray.getJSONObject(i)
                    val msgArray = obj.optJSONArray("messages") ?: JSONArray()
                    val msgs = buildList {
                        for (j in 0 until msgArray.length()) {
                            val mObj = msgArray.getJSONObject(j)
                            add(
                                ChatMessage(
                                    id = mObj.getString("id"),
                                    text = mObj.getString("text"),
                                    isFromMe = mObj.getBoolean("isFromMe"),
                                    timestampLabel = mObj.getString("timestampLabel")
                                )
                            )
                        }
                    }
                    add(
                        ChatThread(
                            userId = obj.getString("userId"),
                            userName = obj.getString("userName"),
                            uid = obj.optString("uid", "1002"),
                            avatarIndex = obj.optInt("avatarIndex", 0),
                            isOnline = obj.optBoolean("isOnline", false),
                            unreadCount = obj.optInt("unreadCount", 0),
                            lastTimeLabel = obj.optString("lastTimeLabel", ""),
                            messages = msgs
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun encodeMoments(posts: List<MomentPost>): String {
        val arr = JSONArray()
        posts.forEach { p ->
            val commentsArr = JSONArray()
            p.comments.forEach { c ->
                commentsArr.put(
                    JSONObject().apply {
                        put("id", c.id)
                        put("authorId", c.authorId)
                        put("authorName", c.authorName)
                        put("authorUid", c.authorUid)
                        put("authorAvatarIndex", c.authorAvatarIndex)
                        put("text", c.text)
                        put("timeLabel", c.timeLabel)
                    }
                )
            }
            arr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("authorId", p.authorId)
                    put("authorName", p.authorName)
                    put("authorUid", p.authorUid)
                    put("authorLevel", p.authorLevel)
                    put("authorAvatarIndex", p.authorAvatarIndex)
                    put("authorAvatarUrl", p.authorAvatarUrl)
                    if (p.authorFrameId != null) put("authorFrameId", p.authorFrameId)
                    put("caption", p.caption)
                    if (p.photoFilePath != null) put("photoFilePath", p.photoFilePath)
                    put("photoPresetIndex", p.photoPresetIndex)
                    put("timeLabel", p.timeLabel)
                    put("likesCount", p.likesCount)
                    put("isLikedByMe", p.isLikedByMe)
                    put("giftCount", p.giftCount)
                    put("shareCount", p.shareCount)
                    put("isReported", p.isReported)
                    put("country", p.country)
                    put("comments", commentsArr)
                }
            )
        }
        return arr.toString()
    }

    private fun decodeMoments(json: String): List<MomentPost> {
        return try {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val cArr = o.optJSONArray("comments") ?: JSONArray()
                    val comments = buildList {
                        for (j in 0 until cArr.length()) {
                            val co = cArr.getJSONObject(j)
                            add(
                                MomentComment(
                                    id = co.getString("id"),
                                    authorId = co.getString("authorId"),
                                    authorName = co.getString("authorName"),
                                    authorUid = co.optString("authorUid", ""),
                                    authorAvatarIndex = co.optInt("authorAvatarIndex", 0),
                                    text = co.getString("text"),
                                    timeLabel = co.optString("timeLabel", runtimeStr("Just now", "अभी"))
                                )
                            )
                        }
                    }
                    add(
                        MomentPost(
                            id = o.getString("id"),
                            authorId = o.getString("authorId"),
                            authorName = o.getString("authorName"),
                            authorUid = o.optString("authorUid", ""),
                            authorLevel = o.optInt("authorLevel", 1),
                            authorAvatarIndex = o.optInt("authorAvatarIndex", 0),
                            authorAvatarUrl = o.optString("authorAvatarUrl", ""),
                            authorFrameId = if (o.has("authorFrameId")) o.optString("authorFrameId").ifBlank { null } else null,
                            caption = o.optString("caption", ""),
                            photoFilePath = if (o.has("photoFilePath")) o.optString("photoFilePath").ifBlank { null } else null,
                            photoPresetIndex = o.optInt("photoPresetIndex", 0),
                            timeLabel = o.optString("timeLabel", runtimeStr("Just now", "अभी")),
                            likesCount = o.optInt("likesCount", 0),
                            isLikedByMe = o.optBoolean("isLikedByMe", false),
                            giftCount = o.optInt("giftCount", 0),
                            shareCount = o.optInt("shareCount", 0),
                            comments = comments,
                            isReported = o.optBoolean("isReported", false),
                            country = o.optString("country", "")
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun encodeGiftBoostMap(map: Map<String, Long>): String {
        return JSONObject().apply {
            map.forEach { (k, v) -> put(k, v) }
        }.toString()
    }

    private fun decodeGiftBoostMap(json: String): Map<String, Long> {
        return try {
            val o = JSONObject(json)
            buildMap {
                val keys = o.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    put(k, o.optLong(k, 0L))
                }
            }
        } catch (_: Exception) {
            emptyMap()
        }
    }
}
