package com.auralive.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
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
    val loginMethod: String = "phone",
    val name: String = "",
    val bio: String = "",
    val uid: String = "1001",
    val interests: Set<String> = emptySet(),
    val avatarIndex: Int = 0,
    val level: Int = 1,
    val wealthXp: Int = 40,
    val diamonds: Int = 100,
    val vipLevel: Int = 0,
    val ownedVipLevels: Set<Int> = emptySet(),
    val equippedFrameId: String? = null,
    val equippedEntryId: String? = null,
    val equippedBubbleId: String? = null,
    val followers: Int = 0,
    val following: Int = 0,
    val friends: Int = 0
)

data class RoomModerationState(
    val adminIds: Set<String> = emptySet(),
    val blockedUsers: List<RoomParticipant> = emptyList()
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
    val whoCanMessage: String = "Sabhi",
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

class UserPreferences(private val context: Context) {

    private object Keys {
        val IS_LOGGED_IN = booleanPreferencesKey("is_logged_in")
        val PHONE = stringPreferencesKey("phone")
        val LOGIN_METHOD = stringPreferencesKey("login_method")
        val NAME = stringPreferencesKey("name")
        val BIO = stringPreferencesKey("bio")
        val UID = stringPreferencesKey("aura_id")
        val INTERESTS = stringSetPreferencesKey("interests")
        val AVATAR_INDEX = intPreferencesKey("avatar_index")
        val LEVEL = intPreferencesKey("level")
        val WEALTH_XP = intPreferencesKey("wealth_xp")
        val DIAMONDS = intPreferencesKey("diamonds")
        val VIP_LEVEL = intPreferencesKey("vip_level")
        val OWNED_VIP_LEVELS = stringSetPreferencesKey("owned_vip_levels")
        val EQUIPPED_FRAME_ID = stringPreferencesKey("equipped_frame_id")
        val EQUIPPED_ENTRY_ID = stringPreferencesKey("equipped_entry_id")
        val EQUIPPED_BUBBLE_ID = stringPreferencesKey("equipped_bubble_id")
        val BACKPACK_ITEM_IDS = stringSetPreferencesKey("backpack_item_ids")
        val WALLET_HISTORY_JSON = stringPreferencesKey("wallet_history_json")
        val FOLLOWERS = intPreferencesKey("followers")
        val FOLLOWING = intPreferencesKey("following")
        val FRIENDS = intPreferencesKey("friends")
        val THEME_MODE = stringPreferencesKey("theme_mode")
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
    }

    val themeModeFlow: Flow<AppThemeMode> = context.auraDataStore.data.map { prefs ->
        AppThemeMode.fromStorage(prefs[Keys.THEME_MODE])
    }

    val followedUserIdsFlow: Flow<Set<String>> = context.auraDataStore.data.map { prefs ->
        prefs[Keys.FOLLOWED_USER_IDS] ?: emptySet()
    }

    val chatThreadsFlow: Flow<List<ChatThread>> = context.auraDataStore.data.map { prefs ->
        val rawJson = prefs[Keys.CHAT_THREADS_JSON]
        if (rawJson == null) {
            DummyData.initialChatThreads
        } else {
            decodeChatThreads(rawJson)
        }
    }

    val roomModerationFlow: Flow<Map<String, RoomModerationState>> = context.auraDataStore.data.map { prefs ->
        val rawJson = prefs[Keys.ROOM_MODERATION_JSON] ?: return@map emptyMap()
        decodeRoomModeration(rawJson)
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

    val userProfileFlow: Flow<UserProfile> = context.auraDataStore.data.map { prefs ->
        val rawUid = prefs[Keys.UID].orEmpty().removePrefix("AURA").ifBlank { "1001" }
        val ownedVips = (prefs[Keys.OWNED_VIP_LEVELS] ?: emptySet())
            .mapNotNull { it.toIntOrNull() }
            .toSet()
        UserProfile(
            isLoggedIn = prefs[Keys.IS_LOGGED_IN] ?: false,
            phone = prefs[Keys.PHONE] ?: "",
            loginMethod = prefs[Keys.LOGIN_METHOD] ?: "phone",
            name = prefs[Keys.NAME] ?: "",
            bio = prefs[Keys.BIO] ?: "",
            uid = rawUid,
            interests = prefs[Keys.INTERESTS] ?: emptySet(),
            avatarIndex = prefs[Keys.AVATAR_INDEX] ?: 0,
            level = prefs[Keys.LEVEL] ?: 1,
            wealthXp = prefs[Keys.WEALTH_XP] ?: 40,
            diamonds = prefs[Keys.DIAMONDS] ?: 100,
            vipLevel = prefs[Keys.VIP_LEVEL] ?: 0,
            ownedVipLevels = ownedVips,
            equippedFrameId = prefs[Keys.EQUIPPED_FRAME_ID],
            equippedEntryId = prefs[Keys.EQUIPPED_ENTRY_ID],
            equippedBubbleId = prefs[Keys.EQUIPPED_BUBBLE_ID],
            followers = prefs[Keys.FOLLOWERS] ?: 0,
            following = prefs[Keys.FOLLOWING] ?: 0,
            friends = prefs[Keys.FRIENDS] ?: 0
        )
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.auraDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.storageValue
        }
    }

    suspend fun rechargeDiamonds(amount: Int, packLabel: String) {
        context.auraDataStore.edit { prefs ->
            val currentDiamonds = prefs[Keys.DIAMONDS] ?: 100
            prefs[Keys.DIAMONDS] = currentDiamonds + amount
            val currentXp = prefs[Keys.WEALTH_XP] ?: 40
            val newXp = currentXp + amount
            prefs[Keys.WEALTH_XP] = newXp
            prefs[Keys.LEVEL] = computeLevelForXp(newXp)
            appendWalletTransaction(
                prefs = prefs,
                title = "Recharge ($packLabel)",
                amountDelta = amount
            )
        }
    }

    suspend fun purchaseVip(vipTier: VipTier): Boolean {
        var success = false
        context.auraDataStore.edit { prefs ->
            val currentDiamonds = prefs[Keys.DIAMONDS] ?: 100
            if (currentDiamonds >= vipTier.priceDiamonds) {
                prefs[Keys.DIAMONDS] = currentDiamonds - vipTier.priceDiamonds
                val owned = (prefs[Keys.OWNED_VIP_LEVELS] ?: emptySet()).toMutableSet()
                owned.add(vipTier.level.toString())
                prefs[Keys.OWNED_VIP_LEVELS] = owned
                prefs[Keys.VIP_LEVEL] = maxOf(prefs[Keys.VIP_LEVEL] ?: 0, vipTier.level)
                val newXp = (prefs[Keys.WEALTH_XP] ?: 40) + vipTier.priceDiamonds
                prefs[Keys.WEALTH_XP] = newXp
                prefs[Keys.LEVEL] = computeLevelForXp(newXp)
                appendWalletTransaction(
                    prefs = prefs,
                    title = "VIP ${vipTier.level} Kharidari",
                    amountDelta = -vipTier.priceDiamonds
                )
                success = true
            }
        }
        return success
    }

    suspend fun purchaseShopItem(item: ShopItem): Boolean {
        var success = false
        context.auraDataStore.edit { prefs ->
            val currentDiamonds = prefs[Keys.DIAMONDS] ?: 100
            if (currentDiamonds >= item.priceDiamonds) {
                prefs[Keys.DIAMONDS] = currentDiamonds - item.priceDiamonds
                val owned = (prefs[Keys.BACKPACK_ITEM_IDS] ?: emptySet()).toMutableSet()
                owned.add(item.id)
                prefs[Keys.BACKPACK_ITEM_IDS] = owned
                val newXp = (prefs[Keys.WEALTH_XP] ?: 40) + item.priceDiamonds
                prefs[Keys.WEALTH_XP] = newXp
                prefs[Keys.LEVEL] = computeLevelForXp(newXp)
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
                    } else {
                        prefs[Keys.EQUIPPED_ENTRY_ID] = item.id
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
                ShopCategory.PROP -> Unit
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
                    name = userProfile.name.ifBlank { "Aap" },
                    roleLabel = "Leader",
                    avatarIndex = userProfile.avatarIndex
                ),
                FamilyMember("1002", "Aarav Sharma", "Member", 0),
                FamilyMember("1003", "Kabir Khan", "Member", 2),
                FamilyMember("1005", "Zoya Sheikh", "Member", 5)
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
                timeLabel = "Abhi"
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
            val map = decodeRoomModeration(prefs[Keys.ROOM_MODERATION_JSON] ?: "{}").toMutableMap()
            map[roomId] = state
            prefs[Keys.ROOM_MODERATION_JSON] = encodeRoomModeration(map)
        }
    }

    suspend fun saveProfile(
        phone: String,
        loginMethod: String,
        name: String,
        bio: String,
        interests: Set<String>,
        avatarIndex: Int,
        existingUid: String? = null
    ) {
        val cleanUid = existingUid?.removePrefix("AURA")?.takeIf { it.isNotBlank() } ?: "1001"
        context.auraDataStore.edit { prefs ->
            prefs[Keys.IS_LOGGED_IN] = true
            prefs[Keys.PHONE] = phone
            prefs[Keys.LOGIN_METHOD] = loginMethod
            prefs[Keys.NAME] = name.trim()
            prefs[Keys.BIO] = bio.trim()
            prefs[Keys.UID] = cleanUid
            prefs[Keys.INTERESTS] = interests
            prefs[Keys.AVATAR_INDEX] = avatarIndex
            if (prefs[Keys.LEVEL] == null) prefs[Keys.LEVEL] = 1
            if (prefs[Keys.WEALTH_XP] == null) prefs[Keys.WEALTH_XP] = 40
            if (prefs[Keys.DIAMONDS] == null) prefs[Keys.DIAMONDS] = 100
            if (prefs[Keys.FOLLOWERS] == null) prefs[Keys.FOLLOWERS] = 0
            if (prefs[Keys.FOLLOWING] == null) prefs[Keys.FOLLOWING] = 0
            if (prefs[Keys.FRIENDS] == null) prefs[Keys.FRIENDS] = 0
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

    suspend fun clearSession() {
        context.auraDataStore.edit { prefs ->
            prefs.remove(Keys.IS_LOGGED_IN)
            prefs.remove(Keys.PHONE)
            prefs.remove(Keys.LOGIN_METHOD)
            prefs.remove(Keys.NAME)
            prefs.remove(Keys.BIO)
            prefs.remove(Keys.UID)
            prefs.remove(Keys.INTERESTS)
            prefs.remove(Keys.AVATAR_INDEX)
            prefs.remove(Keys.LEVEL)
            prefs.remove(Keys.WEALTH_XP)
            prefs.remove(Keys.DIAMONDS)
            prefs.remove(Keys.VIP_LEVEL)
            prefs.remove(Keys.OWNED_VIP_LEVELS)
            prefs.remove(Keys.EQUIPPED_FRAME_ID)
            prefs.remove(Keys.EQUIPPED_ENTRY_ID)
            prefs.remove(Keys.EQUIPPED_BUBBLE_ID)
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
                whoCanMessage = o.optString("whoCanMessage", "Sabhi"),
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

    private fun computeLevelForXp(xp: Int): Int {
        return ProfileStoreData.wealthLevels
            .lastOrNull { xp >= it.requiredXp }
            ?.level ?: 1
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
                timeLabel = "Abhi"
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
            root.put(roomId, obj)
        }
        return root.toString()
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
                                role = RoomRole.MEMBER
                            )
                        )
                    }
                }
                result[roomId] = RoomModerationState(adminIds = adminIds, blockedUsers = blocked)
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
            DummyData.initialChatThreads
        }
    }
}
