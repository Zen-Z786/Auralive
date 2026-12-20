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
    val username: String = "",
    val bio: String = "",
    val auraId: String = "AURA1001",
    val interests: Set<String> = emptySet(),
    val avatarIndex: Int = 0,
    val level: Int = 1,
    val coins: Int = 100,
    val diamonds: Int = 0,
    val followers: Int = 0,
    val following: Int = 0,
    val friends: Int = 0
)

data class RoomModerationState(
    val adminIds: Set<String> = emptySet(),
    val blockedUsers: List<RoomParticipant> = emptyList()
)

class UserPreferences(private val context: Context) {

    private object Keys {
        val IS_LOGGED_IN = booleanPreferencesKey("is_logged_in")
        val PHONE = stringPreferencesKey("phone")
        val LOGIN_METHOD = stringPreferencesKey("login_method")
        val NAME = stringPreferencesKey("name")
        val USERNAME = stringPreferencesKey("username")
        val BIO = stringPreferencesKey("bio")
        val AURA_ID = stringPreferencesKey("aura_id")
        val INTERESTS = stringSetPreferencesKey("interests")
        val AVATAR_INDEX = intPreferencesKey("avatar_index")
        val LEVEL = intPreferencesKey("level")
        val COINS = intPreferencesKey("coins")
        val DIAMONDS = intPreferencesKey("diamonds")
        val FOLLOWERS = intPreferencesKey("followers")
        val FOLLOWING = intPreferencesKey("following")
        val FRIENDS = intPreferencesKey("friends")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val FOLLOWED_USER_IDS = stringSetPreferencesKey("followed_user_ids")
        val CHAT_THREADS_JSON = stringPreferencesKey("chat_threads_json")
        val ROOM_MODERATION_JSON = stringPreferencesKey("room_moderation_json")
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

    val userProfileFlow: Flow<UserProfile> = context.auraDataStore.data.map { prefs ->
        UserProfile(
            isLoggedIn = prefs[Keys.IS_LOGGED_IN] ?: false,
            phone = prefs[Keys.PHONE] ?: "",
            loginMethod = prefs[Keys.LOGIN_METHOD] ?: "phone",
            name = prefs[Keys.NAME] ?: "",
            username = prefs[Keys.USERNAME] ?: "",
            bio = prefs[Keys.BIO] ?: "",
            auraId = prefs[Keys.AURA_ID] ?: "AURA1001",
            interests = prefs[Keys.INTERESTS] ?: emptySet(),
            avatarIndex = prefs[Keys.AVATAR_INDEX] ?: 0,
            level = prefs[Keys.LEVEL] ?: 1,
            coins = prefs[Keys.COINS] ?: 100,
            diamonds = prefs[Keys.DIAMONDS] ?: 0,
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
        username: String,
        bio: String,
        interests: Set<String>,
        avatarIndex: Int,
        existingAuraId: String? = null
    ) {
        val cleanHandle = username.trim().removePrefix("@").lowercase()
        context.auraDataStore.edit { prefs ->
            prefs[Keys.IS_LOGGED_IN] = true
            prefs[Keys.PHONE] = phone
            prefs[Keys.LOGIN_METHOD] = loginMethod
            prefs[Keys.NAME] = name.trim()
            prefs[Keys.USERNAME] = cleanHandle
            prefs[Keys.BIO] = bio.trim()
            prefs[Keys.AURA_ID] = existingAuraId?.takeIf { it.isNotBlank() } ?: "AURA1001"
            prefs[Keys.INTERESTS] = interests
            prefs[Keys.AVATAR_INDEX] = avatarIndex
            if (prefs[Keys.LEVEL] == null) prefs[Keys.LEVEL] = 1
            if (prefs[Keys.COINS] == null) prefs[Keys.COINS] = 100
            if (prefs[Keys.DIAMONDS] == null) prefs[Keys.DIAMONDS] = 0
            if (prefs[Keys.FOLLOWERS] == null) prefs[Keys.FOLLOWERS] = 0
            if (prefs[Keys.FOLLOWING] == null) prefs[Keys.FOLLOWING] = 0
            if (prefs[Keys.FRIENDS] == null) prefs[Keys.FRIENDS] = 0
        }
    }

    suspend fun clearSession() {
        context.auraDataStore.edit { prefs ->
            prefs.remove(Keys.IS_LOGGED_IN)
            prefs.remove(Keys.PHONE)
            prefs.remove(Keys.LOGIN_METHOD)
            prefs.remove(Keys.NAME)
            prefs.remove(Keys.USERNAME)
            prefs.remove(Keys.BIO)
            prefs.remove(Keys.AURA_ID)
            prefs.remove(Keys.INTERESTS)
            prefs.remove(Keys.AVATAR_INDEX)
            prefs.remove(Keys.LEVEL)
            prefs.remove(Keys.COINS)
            prefs.remove(Keys.DIAMONDS)
            prefs.remove(Keys.FOLLOWERS)
            prefs.remove(Keys.FOLLOWING)
            prefs.remove(Keys.FRIENDS)
            prefs.remove(Keys.FOLLOWED_USER_IDS)
            prefs.remove(Keys.CHAT_THREADS_JSON)
            prefs.remove(Keys.ROOM_MODERATION_JSON)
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
                        put("username", p.username)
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
                                username = bObj.getString("username"),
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
                put("username", thread.username)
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
                            username = obj.getString("username"),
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
