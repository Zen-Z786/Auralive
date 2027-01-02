package com.auralive.app.data

import android.content.Context
import android.content.pm.ApplicationInfo
import android.telephony.TelephonyManager
import android.util.Log
import com.auralive.app.auth.AuthManager
import com.auralive.app.room.RoomChatMessage
import com.auralive.app.room.RoomController
import com.auralive.app.room.RoomEntryEvent
import com.auralive.app.room.RoomGiftBannerEvent
import com.auralive.app.room.RoomParticipant
import com.auralive.app.room.RoomRole
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

data class FirebaseRoomsSnapshot(
    val myRoomId: String = "",
    val rooms: List<LiveRoom> = emptyList(),
    val moderationMap: Map<String, RoomModerationState> = emptyMap()
)

data class FirebaseUserProfile(
    val googleUid: String = "",
    val ownerUid: String = "",
    val name: String = "",
    val username: String = "",
    val bio: String = "",
    val avatarUrl: String = "",
    val coverUrl: String = "",
    val country: String = "",
    val coin: Long = 0L,
    val diamond: Int = 100,
    val level: Int = 1,
    val wealthXp: Long = 0L,
    val noblePoints: Long = 0L,
    val isBanned: Boolean = false,
    val myRoomId: String = "",
    val equippedFrameId: String? = null,
    val equippedEntryId: String? = null,
    val equippedEntryUrl: String = "",
    val equippedEntryType: String = "",
    val equippedBubbleId: String? = null,
    val equippedGiftPattiId: String? = null,
    val grantedItemIds: Set<String> = emptySet(),
    val grantedSpecialUid: String? = null,
    val grantedVipLevel: Int? = null,
    val backpackItemIds: Set<String> = emptySet(),
    val ownedShopItems: Map<String, OwnedShopItemMeta> = emptyMap(),
    val equippedProfileCardId: String? = null
)

data class OwnedShopItemMeta(
    val itemId: String,
    val category: String = "",
    val name: String = "",
    val purchasedAtMs: Long = 0L,
    val validityDays: Int = 0,
    val isPermanent: Boolean = true,
    val expiresAtMs: Long = 0L,
    val expiresAtFormatted: String = ""
) {
    fun isExpired(nowMs: Long = System.currentTimeMillis()): Boolean =
        !isPermanent && expiresAtMs > 0L && nowMs > expiresAtMs
}

data class ShopPurchaseOutcome(
    val newCoins: Long,
    val itemMeta: OwnedShopItemMeta
)

data class RoomPresenceParticipant(
    val participant: RoomParticipant,
    val entryEffectId: String? = null,
    val vipLevel: Int = 0,
    val wealthLevel: Int = 0,
    val joinedAt: Long = 0L,
    val lastSeenAt: Long = 0L
)

data class LiveRoomRealtimeSnapshot(
    val roomId: String,
    val isLive: Boolean,
    val seatCount: Int,
    val presence: List<RoomPresenceParticipant>,
    val seatOccupants: Map<Int, RoomParticipant>,
    val seatLocks: Map<Int, Boolean>,
    val messages: List<RoomChatMessage>,
    val adminIds: Set<String>,
    val blockedUsers: List<RoomParticipant>,
    val kickedTimestamps: Map<String, Long>,
    val chatClearedAt: Long,
    val giftBanners: List<RoomGiftBannerEvent> = emptyList(),
    val entryEvents: List<RoomEntryEvent> = emptyList(),
    val isBlocked: Boolean = false
)

data class TopGifterEntry(
    val userId: String,
    val uid: String,
    val name: String,
    val avatarUrl: String = "",
    val frameId: String? = null,
    val totalDiamonds: Long = 0L
)

data class UserProfileWallData(
    val userId: String,
    val uid: String,
    val name: String,
    val bio: String = "",
    val avatarUrl: String = "",
    val coverUrl: String = "",
    val country: String = "",
    val equippedFrameId: String? = null,
    val vipLevel: Int = 0,
    val equippedProfileCardId: String? = null,
    val level: Int = 1,
    val wealthXp: Long = 0L,
    val charmTotal: Long = 0L,
    val followCount: Int = 0,
    val fansCount: Int = 0,
    val familyId: String = "",
    val familyName: String = "",
    val familyLogoUrl: String = "",
    val familyLevel: Int = 1,
    val familyMembersCount: Int = 0,
    val cpPartnerUid: String = "",
    val cpPartnerName: String = "",
    val cpPartnerAvatarUrl: String = "",
    val cpPoints: Long = 0L,
    val receivedGifts: Map<String, Int> = emptyMap(),
    val topGifters: List<TopGifterEntry> = emptyList()
)

enum class ReportSubmitStatus {
    SUCCESS,
    DAILY_LIMIT_REACHED,
    FAILED
}

data class ReportSubmitOutcome(
    val status: ReportSubmitStatus,
    val message: String,
    val blockedUser: GlobalBlockedUser? = null
)

data class GlobalBlockedUser(
    val authUid: String,
    val uid: String = "",
    val name: String = "User",
    val avatarUrl: String = "",
    val blockedAtMs: Long = 0L
)

data class FirebaseUserRankRecord(
    val userId: String,
    val uid: String,
    val name: String,
    val avatarUrl: String = "",
    val country: String = "",
    val equippedFrameId: String? = null,
    val level: Int = 1,
    val wealthXp: Long = 0L,
    val wealthToday: Long = 0L,
    val wealthWeek: Long = 0L,
    val wealthMonth: Long = 0L,
    val giftToday: Long = 0L,
    val giftWeek: Long = 0L,
    val giftMonth: Long = 0L,
    val giftTotal: Long = 0L,
    val hostToday: Long = 0L,
    val hostWeek: Long = 0L,
    val hostMonth: Long = 0L,
    val hostTotal: Long = 0L,
    val followersCount: Int = 0,
    val hiddenFromRanking: Boolean = false
)

data class AdminBannerRecord(
    val id: String,
    val title: String,
    val photoUrl: String,
    val clickAction: String = "none",
    val clickValue: String = "",
    val orderNumber: Int = 0,
    val isActive: Boolean = true,
    val durationType: String = "unlimited",
    val startDate: String = "",
    val startTime: String = "",
    val endDate: String = "",
    val endTime: String = "",
    val durationDays: Int = 0,
    val startAtMs: Long = 0L,
    val endAtMs: Long = 0L,
    val country: String = ""
)

data class AdminNoticeRecord(
    val id: String,
    val title: String,
    val message: String,
    val showTo: String = "all",
    val showWhere: String = "home",
    val startDate: String = "",
    val endDate: String = "",
    val isActive: Boolean = true
)

data class AdminShopItemRecord(
    val id: String,
    val category: String,
    val name: String,
    val price: Int,
    val priceType: String = "diamonds",
    val validityDays: Int = 0,
    val fileUrl: String,
    val previewUrl: String = "",
    val visibleInShop: Boolean = true,
    val isActive: Boolean = true,
    val giftType: String = "normal",
    val animationFormat: String = "svga",
    val fullScreen: Boolean = false,
    val frameLevel: String = "normal"
)

data class SalaryRequestRecord(
    val id: String,
    val uid: String,
    val name: String,
    val country: String = "",
    val paymentMethod: String = "",
    val usdtNetwork: String = "",
    val accountNumber: String = "",
    val accountName: String = "",
    val gmail: String,
    val mobile: String,
    val diamonds: Int,
    val rupeesAmount: Double,
    val rate: Double = 0.0,
    val status: String,
    val requestedAt: String,
    val createdAtMs: Long = 0L,
    val note: String = ""
)

data class SalarySubmitOutcome(
    val rupees: Double,
    val newDiamonds: Int
)

data class SellerProfileRecord(
    val uid: String,
    val authUid: String = "",
    val name: String = "",
    val avatarUrl: String = "",
    val sellerType: String = "coin_seller",
    val coinBalance: Long = 0L,
    val totalSold: Long = 0L,
    val totalReceivedFromAdmin: Long = 0L,
    val isBlocked: Boolean = false
)

data class SellerHistoryRecord(
    val id: String,
    val type: String,
    val targetUid: String,
    val amount: Long,
    val sign: String,
    val createdAt: String,
    val note: String = "",
    val createdAtMs: Long = 0L
)

data class CoinHistoryRecord(
    val id: String,
    val uid: String,
    val type: String,
    val amount: Long,
    val currency: String,
    val otherUid: String = "",
    val giftName: String = "",
    val itemName: String = "",
    val balanceAfter: Long = -1L,
    val createdAtMs: Long = 0L,
    val dateTime: String = "",
    val note: String = ""
)

data class CoinHistoryPageResult(
    val items: List<CoinHistoryRecord>,
    val nextCursor: DocumentSnapshot? = null,
    val hasMore: Boolean = false
)

data class OfficialMessageRecord(
    val id: String,
    val title: String,
    val message: String,
    val photoUrl: String = "",
    val buttonText: String = "",
    val buttonLink: String = "",
    val sendTo: String = "all",
    val targetUid: String = "",
    val createdAt: String = "",
    val createdAtMs: Long = 0L,
    val isActive: Boolean = true
)

data class FirebaseFamilyRankRecord(
    val id: String,
    val name: String,
    val country: String = "",
    val leaderUid: String = "",
    val leaderName: String = "Leader",
    val leaderAvatarUrl: String = "",
    val leaderFrameId: String? = null,
    val memberCount: Int = 1,
    val pointsTotal: Long = 0L,
    val pointsToday: Long = 0L,
    val pointsWeek: Long = 0L,
    val pointsMonth: Long = 0L,
    val hiddenFromRanking: Boolean = false,
    val isBlocked: Boolean = false
)

data class FirebaseRoomStatRecord(
    val roomId: String,
    val country: String = "",
    val giftScoreTotal: Long = 0L,
    val giftScoreToday: Long = 0L,
    val giftScoreWeek: Long = 0L,
    val giftScoreMonth: Long = 0L,
    val hiddenFromRanking: Boolean = false
)

sealed interface SeatTransactionOutcome {
    data object Success : SeatTransactionOutcome
    data object SeatFull : SeatTransactionOutcome
    data object SeatLocked : SeatTransactionOutcome
    data class Failed(val message: String) : SeatTransactionOutcome
}

class LiveRoomObserverHandle(
    val roomId: String,
    val registrations: List<ListenerRegistration>,
    val rtdbPresenceListener: ValueEventListener?,
    val emitHandler: Handler?,
    val emitRunnable: Runnable,
    val observerScope: CoroutineScope? = null
)

class LeaderboardObserverHandle(
    val registrations: List<ListenerRegistration>
)

object FirebaseRoomRepository {

    private const val COL_COUNTERS = "counters"
    private const val DOC_USER_COUNTER = "userCounter"
    private const val COL_USERS = "users"
    private const val COL_ROOMS = "rooms"
    private const val COL_ROOM_STATS = "roomStats"
    private const val COL_RANK_STATS = "rankStats"
    private const val COL_FAMILIES = "families"
    private const val COL_FOLLOWS = "follows"
    private const val COL_CHATS = "chats"
    private const val COL_USER_BLOCKS = "userBlocks"
    private const val SUB_DM_MESSAGES = "messages"
    private const val COL_BANNERS = "banners"
    private const val COL_NOTICES = "notices"
    private const val COL_APP_SETTINGS = "appSettings"
    private const val DOC_APP_SETTINGS_CONFIG = "config"
    private const val COL_OFFICIAL_MESSAGES = "officialMessages"
    private const val COL_SHOP_ITEMS = "shopItems"
    private const val COL_SELLERS = "sellers"
    private const val COL_COIN_HISTORY = "coinHistory"
    private const val COL_SALARY_REQUESTS = "salaryRequests"
    private const val COL_REPORTS = "reports"
    private const val SUB_HISTORY = "history"
    private const val ADMIN_WORKER_SELL_URL = "https://aura-admin.dangerking0d.workers.dev/api/seller/sell"
    private const val ADMIN_WORKER_GIFT_SETTLE_URL = "https://aura-admin.dangerking0d.workers.dev/api/gift/settle"

    private val adminHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    private const val SUB_SEATS = "seats"
    private const val SUB_AUDIENCE = "audience"
    private const val SUB_CHAT = "chat"
    private const val SUB_MEMBERS = "members"
    private const val SUB_BLOCKED = "blocked"
    private const val SUB_KICKS = "kicks"
    private const val SUB_GIFT_BANNERS = "giftBanners"
    private const val SUB_ENTRY_EVENTS = "entryEvents"

    private const val RTDB_PRESENCE = "roomLivePresence"
    private const val RTDB_GRANTS = "usersByUid"
    private const val START_USER_UID = 1001L
    private const val BASE_ROOM_ID = 100000L
    // Must exceed 2x the 5-minute heartbeat so active seated users never vanish at 2 minutes.
    private const val PRESENCE_STALE_MS = 660_000L

    @Volatile
    private var isDebuggableBuild: Boolean = false

    @Volatile
    private var appContextRef: Context? = null

    @Volatile
    private var cachedShopAuthUid: String = ""

    @Volatile
    private var cachedAdminShopItemsList: List<AdminShopItemRecord>? = null

    @Volatile
    private var lastCleanedExpiredKey: String = ""

    private const val PREFS_DEDUPE = "aura_firestore_dedupe_cache"
    private val auraWriteTotal = java.util.concurrent.atomic.AtomicInteger(0)
    private val auraWriteByAction = java.util.concurrent.ConcurrentHashMap<String, java.util.concurrent.atomic.AtomicInteger>()

    private fun dedupePrefs(context: Context? = appContextRef) =
        (context?.applicationContext ?: context ?: appContextRef)
            ?.getSharedPreferences(PREFS_DEDUPE, Context.MODE_PRIVATE)

    private fun stableMapHash(map: Map<String, Any?>): Int {
        var h = 17
        map.entries.sortedBy { it.key }.forEach { (k, v) ->
            h = 31 * h + k.hashCode()
            h = 31 * h + v.toString().hashCode()
        }
        return h
    }

    internal fun getFirestore(context: Context): FirebaseFirestore? {
        appContextRef = context.applicationContext ?: context
        if (!AuthManager.isFirebaseConfigured(context)) return null
        isDebuggableBuild = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        return try {
            FirebaseFirestore.getInstance()
        } catch (_: Exception) {
            null
        }
    }

    private fun getDatabase(context: Context): FirebaseDatabase? {
        if (!AuthManager.isFirebaseConfigured(context)) return null
        return try {
            FirebaseDatabase.getInstance()
        } catch (_: Exception) {
            null
        }
    }

    fun currentAuthUid(): String {
        return try {
            FirebaseAuth.getInstance().currentUser?.uid.orEmpty()
        } catch (_: Exception) {
            ""
        }
    }

    private fun currentAuthEmail(): String {
        return try {
            FirebaseAuth.getInstance().currentUser?.email.orEmpty().trim().lowercase()
        } catch (_: Exception) {
            ""
        }
    }

    internal fun sanitizeKey(raw: String): String {
        return raw.replace(Regex("[.#$\\[\\]/]"), "_")
    }

    internal fun readStringSet(
        snap: com.google.firebase.firestore.DocumentSnapshot,
        field: String
    ): Set<String> {
        return (snap.get(field) as? List<*>)
            ?.mapNotNull { it?.toString()?.takeIf { s -> s.isNotBlank() } }
            ?.toSet()
            .orEmpty()
    }

    /** Stable @handle derived from the email local part or display name (no spaces / no real name). */
    fun deriveUsername(email: String = "", name: String = "", numericUid: String = ""): String {
        val fromEmail = email.trim().substringBefore("@")
            .replace(Regex("[^A-Za-z0-9_.]"), "")
        val fromName = name.trim().replace(Regex("\\s+"), "")
            .replace(Regex("[^A-Za-z0-9_.]"), "")
        val raw = fromEmail.ifBlank { fromName }
        return raw.ifBlank { "User${numericUid.ifBlank { "1001" }}" }.take(24)
    }

    fun computeRoomIdForUid(uid: Long): String {
        val safeUid = uid.coerceAtLeast(START_USER_UID)
        return (BASE_ROOM_ID + (safeUid - START_USER_UID)).toString()
    }

    fun computeRoomIdForUidString(uidStr: String): String {
        val num = uidStr.trim().toLongOrNull() ?: return ""
        return computeRoomIdForUid(num)
    }

    fun detectDeviceCountry(context: Context): String {
        val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
        val iso = listOf(
            tm?.networkCountryIso.orEmpty(),
            tm?.simCountryIso.orEmpty(),
            Locale.getDefault().country
        ).firstOrNull { it.trim().length == 2 }.orEmpty().uppercase(Locale.US)
        if (iso.length == 2) {
            val name = Locale("", iso).getDisplayCountry(Locale.ENGLISH).trim()
            if (name.isNotBlank()) return name
        }
        return "India"
    }

    private fun indiaTimeZone(): TimeZone = TimeZone.getTimeZone("Asia/Kolkata")

    internal fun currentDayKey(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        sdf.timeZone = indiaTimeZone()
        return sdf.format(Date())
    }

    internal fun currentWeekKey(): String {
        val sdf = SimpleDateFormat("yyyy-'W'ww", Locale.US)
        sdf.timeZone = indiaTimeZone()
        return sdf.format(Date())
    }

    internal fun currentMonthKey(): String {
        val sdf = SimpleDateFormat("yyyy-MM", Locale.US)
        sdf.timeZone = indiaTimeZone()
        return sdf.format(Date())
    }

    private fun fromNetworkParticipantId(rawId: String, authUid: String): String {
        return if (authUid.isNotBlank() && rawId == authUid) RoomController.LOCAL_USER_ID else rawId
    }

    /**
     * Fetches existing Firestore user for [currentAuthUid], or atomically creates a new user
     * with sequential UID (1001, 1002, 1003...) via Firestore `counters/userCounter` transaction.
     * Existing UID, country, coin, diamond, and myRoomId are never overwritten on re-login.
     */
    internal fun logWrite(caller: String, docPath: String, writeCount: Int = 1) {
        if (!isDebuggableBuild) return
        val actionTotal = auraWriteByAction
            .getOrPut(caller) { java.util.concurrent.atomic.AtomicInteger(0) }
            .addAndGet(writeCount)
        val sessionTotal = auraWriteTotal.addAndGet(writeCount)
        val stack = Throwable().stackTrace
            .asSequence()
            .filter { frame ->
                frame.className.startsWith("com.auralive.app") &&
                    frame.methodName != "logWrite"
            }
            .take(5)
            .joinToString(" <- ") { "${it.fileName}:${it.lineNumber}#${it.methodName}" }
        android.util.Log.d(
            "AURA_WRITE",
            "action=$caller +$writeCount actionTotal=$actionTotal sessionTotal=$sessionTotal docPath=$docPath"
        )
        android.util.Log.d("FirestoreWrite", "Caller: $caller docPath: $docPath stack=[$stack]")
    }

    private fun logListener(action: String, caller: String, path: String) {
        android.util.Log.d("FirestoreListener", "$action Caller: $caller path: $path")
    }

    private var cachedUserForAuthUid: String = ""
    private var cachedUserProfile: FirebaseUserProfile? = null
    private val syncedBackpackByUid = java.util.concurrent.ConcurrentHashMap<String, Set<String>>()
    private val lastUserProfilePayloadByUid = java.util.concurrent.ConcurrentHashMap<String, Map<String, Any>>()
    private val lastRankProfilePayloadHashByUid = java.util.concurrent.ConcurrentHashMap<String, Int>()
    private val lastEconomyPayloadHashByUid = java.util.concurrent.ConcurrentHashMap<String, Int>()
    private val lastRoomPayloadHashByRoom = java.util.concurrent.ConcurrentHashMap<String, Int>()
    private val lastModerationHashByRoom = java.util.concurrent.ConcurrentHashMap<String, Int>()
    private val lastBlockedIdsByRoom = java.util.concurrent.ConcurrentHashMap<String, Set<String>>()
    private val lastMemberSnapshotByRoom = java.util.concurrent.ConcurrentHashMap<String, Map<String, String>>()
    private val lastRoomLiveStateByRoom = java.util.concurrent.ConcurrentHashMap<String, Pair<Boolean, Int>>()
    private val lastSeatWriteByKey = java.util.concurrent.ConcurrentHashMap<String, Int>()

    private fun getSyncedBackpackCached(context: Context, authUid: String): Set<String> {
        syncedBackpackByUid[authUid]?.let { return it }
        val stored = dedupePrefs(context)?.getStringSet("backpack_$authUid", null)?.toSet().orEmpty()
        if (stored.isNotEmpty()) syncedBackpackByUid[authUid] = stored
        return stored
    }

    private fun saveSyncedBackpackCached(context: Context, authUid: String, items: Set<String>) {
        syncedBackpackByUid[authUid] = items
        dedupePrefs(context)?.edit()?.putStringSet("backpack_$authUid", items)?.apply()
    }

    private fun getIntHashCached(
        cache: java.util.concurrent.ConcurrentHashMap<String, Int>,
        prefKey: String,
        mapKey: String,
        context: Context
    ): Int? {
        cache[mapKey]?.let { return it }
        val prefs = dedupePrefs(context) ?: return null
        if (!prefs.contains(prefKey)) return null
        val value = prefs.getInt(prefKey, 0)
        cache[mapKey] = value
        return value
    }

    private fun putIntHashCached(
        cache: java.util.concurrent.ConcurrentHashMap<String, Int>,
        prefKey: String,
        mapKey: String,
        hash: Int,
        context: Context
    ) {
        cache[mapKey] = hash
        dedupePrefs(context)?.edit()?.putInt(prefKey, hash)?.apply()
    }

    private fun getMemberSnapshotCached(context: Context, roomId: String): Map<String, String> {
        lastMemberSnapshotByRoom[roomId]?.let { return it }
        val raw = dedupePrefs(context)?.getString("members_$roomId", null) ?: return emptyMap()
        return runCatching {
            val obj = org.json.JSONObject(raw)
            buildMap<String, String> {
                obj.keys().forEach { k -> put(k, obj.optString(k)) }
            }.also { lastMemberSnapshotByRoom[roomId] = it }
        }.getOrDefault(emptyMap())
    }

    private fun saveMemberSnapshotCached(context: Context, roomId: String, map: Map<String, String>) {
        lastMemberSnapshotByRoom[roomId] = map
        val obj = org.json.JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        dedupePrefs(context)?.edit()?.putString("members_$roomId", obj.toString())?.apply()
    }

    fun clearCachedUserProfile() {
        cachedUserForAuthUid = ""
        cachedUserProfile = null
        syncedBackpackByUid.clear()
        lastUserProfilePayloadByUid.clear()
        lastRankProfilePayloadHashByUid.clear()
        lastEconomyPayloadHashByUid.clear()
        lastEconomySync.clear()
        lastRoomPayloadHashByRoom.clear()
        lastModerationHashByRoom.clear()
        lastBlockedIdsByRoom.clear()
        lastMemberSnapshotByRoom.clear()
        lastRoomLiveStateByRoom.clear()
        lastSeatWriteByKey.clear()
        auraWriteTotal.set(0)
        auraWriteByAction.clear()
        dedupePrefs()?.edit()?.clear()?.apply()
    }

    suspend fun ensureOrFetchFirestoreUser(
        context: Context,
        fallbackName: String = "",
        fallbackPhotoUrl: String = "",
        email: String = ""
    ): FirebaseUserProfile? = ensureOrFetchFirestoreUserResult(
        context = context,
        fallbackName = fallbackName,
        fallbackPhotoUrl = fallbackPhotoUrl,
        email = email
    ).getOrNull()

    suspend fun ensureOrFetchFirestoreUserResult(
        context: Context,
        fallbackName: String = "",
        fallbackPhotoUrl: String = "",
        email: String = ""
    ): Result<FirebaseUserProfile> {
        val fs = getFirestore(context)
            ?: return Result.failure(
                IllegalStateException(
                    runtimeStr("Firebase is not configured", "फ़ायरबेस कॉन्फ़िगर नहीं है")
                )
            )
        val authUid = currentAuthUid()
        if (authUid.isBlank()) {
            return Result.failure(
                IllegalStateException(
                    runtimeStr("Authentication session missing. Please sign in again.", "लॉगिन सेशन नहीं मिला, दोबारा साइन इन करें।")
                )
            )
        }
        // Read profile ONCE per logged-in session; don't re-read on every login/route event.
        if (cachedUserForAuthUid == authUid) {
            cachedUserProfile?.let { return Result.success(it) }
        }

        return try {
            val profile = withTimeout(15_000L) {
                val userRef = fs.collection(COL_USERS).document(authUid)
                val existingSnap = userRef.get().await()
                if (existingSnap.exists()) {
                    val numericUid = (existingSnap.getLong("uid") ?: START_USER_UID).coerceAtLeast(START_USER_UID)
                    val uidStr = numericUid.toString()
                    val storedRoomId = existingSnap.getString("myRoomId").orEmpty()
                        .ifBlank { computeRoomIdForUid(numericUid) }
                    val storedCountry = existingSnap.getString("country").orEmpty()
                        .ifBlank { detectDeviceCountry(context) }
                    val resolvedUsername = existingSnap.getString("username").orEmpty()
                        .ifBlank { deriveUsername(existingSnap.getString("email").orEmpty(), existingSnap.getString("name").orEmpty(), uidStr) }
                    if (existingSnap.getString("username").isNullOrBlank()) {
                        logWrite("ensureOrFetchFirestoreUserResult", "$COL_USERS/$authUid")
                        runCatching { userRef.update(mapOf("username" to resolvedUsername)).await() }
                    }
                    return@withTimeout FirebaseUserProfile(
                        googleUid = authUid,
                        ownerUid = uidStr,
                        name = existingSnap.getString("name").orEmpty(),
                        username = resolvedUsername,
                        bio = existingSnap.getString("bio").orEmpty(),
                        avatarUrl = existingSnap.getString("photo").orEmpty(),
                        coverUrl = existingSnap.getString("coverUrl").orEmpty(),
                        country = storedCountry,
                        coin = existingSnap.getLong("coin") ?: 0L,
                        diamond = (existingSnap.getLong("diamond") ?: 100L).toInt(),
                        level = (existingSnap.getLong("level") ?: 1L).toInt().coerceAtLeast(1),
                        wealthXp = existingSnap.getLong("wealthXp") ?: 0L,
                        noblePoints = existingSnap.getLong("noblePoints") ?: 0L,
                        isBanned = existingSnap.getBoolean("isBanned") ?: false,
                        myRoomId = storedRoomId,
                        equippedFrameId = existingSnap.getString("equippedFrameId")?.ifBlank { null },
                        equippedEntryId = existingSnap.getString("equippedEntryId")?.ifBlank { null },
                        equippedEntryUrl = existingSnap.getString("equippedEntryUrl").orEmpty(),
                        equippedEntryType = existingSnap.getString("equippedEntryType").orEmpty(),
                        equippedBubbleId = existingSnap.getString("equippedBubbleId")?.ifBlank { null },
                        equippedGiftPattiId = existingSnap.getString("equippedGiftPattiId")?.ifBlank { null },
                        grantedSpecialUid = existingSnap.getString("grantedSpecialUid")?.ifBlank { null },
                        grantedVipLevel = existingSnap.getLong("vipLevel")?.toInt(),
                        backpackItemIds = readStringSet(existingSnap, "backpackItemIds"),
                        equippedProfileCardId = existingSnap.getString("equippedProfileCardId")
                    )
                }

                val counterRef = fs.collection(COL_COUNTERS).document(DOC_USER_COUNTER)
                val deviceCountry = detectDeviceCountry(context)
                val resolvedEmail = email.trim().lowercase().ifBlank { currentAuthEmail() }
                val resolvedName = fallbackName.trim()
                    .ifBlank { resolvedEmail.substringBefore("@").ifBlank { "Aura User" } }
                val resolvedPhoto = fallbackPhotoUrl.trim()
                val resolvedUsername = deriveUsername(email, resolvedName, START_USER_UID.toString())

                logWrite("ensureOrFetchFirestoreUserResult.createUser", "$COL_USERS/$authUid")
                fs.runTransaction { tx ->
                    val userInsideTx = tx.get(userRef)
                    if (userInsideTx.exists()) {
                        val uid = userInsideTx.getLong("uid") ?: START_USER_UID
                        return@runTransaction FirebaseUserProfile(
                            googleUid = authUid,
                            ownerUid = uid.toString(),
                            name = userInsideTx.getString("name").orEmpty(),
                            username = userInsideTx.getString("username").orEmpty()
                                .ifBlank { deriveUsername(userInsideTx.getString("email").orEmpty(), userInsideTx.getString("name").orEmpty(), (userInsideTx.getLong("uid") ?: START_USER_UID).toString()) },
                            avatarUrl = userInsideTx.getString("photo").orEmpty(),
                            country = userInsideTx.getString("country").orEmpty().ifBlank { deviceCountry },
                            coin = userInsideTx.getLong("coin") ?: 0L,
                            diamond = (userInsideTx.getLong("diamond") ?: 100L).toInt(),
                            level = (userInsideTx.getLong("level") ?: 1L).toInt().coerceAtLeast(1),
                            wealthXp = userInsideTx.getLong("wealthXp") ?: 0L,
                            noblePoints = userInsideTx.getLong("noblePoints") ?: 0L,
                            isBanned = userInsideTx.getBoolean("isBanned") ?: false,
                            myRoomId = userInsideTx.getString("myRoomId").orEmpty()
                                .ifBlank { computeRoomIdForUid(uid) },
                            equippedFrameId = userInsideTx.getString("equippedFrameId")?.ifBlank { null },
                            equippedEntryId = userInsideTx.getString("equippedEntryId")?.ifBlank { null },
                            equippedEntryUrl = userInsideTx.getString("equippedEntryUrl").orEmpty(),
                            equippedEntryType = userInsideTx.getString("equippedEntryType").orEmpty(),
                            equippedBubbleId = userInsideTx.getString("equippedBubbleId")?.ifBlank { null },
                            equippedGiftPattiId = userInsideTx.getString("equippedGiftPattiId")?.ifBlank { null },
                            backpackItemIds = readStringSet(userInsideTx, "backpackItemIds")
                        )
                    }

                    val counterSnap = tx.get(counterRef)
                    val nextUid = (counterSnap.getLong("nextUid") ?: START_USER_UID).coerceAtLeast(START_USER_UID)
                    val derivedRoomId = computeRoomIdForUid(nextUid)
                    val now = System.currentTimeMillis()

                    tx.set(counterRef, mapOf("nextUid" to (nextUid + 1L)))
                    tx.set(
                        userRef,
                        mapOf(
                            "googleUid" to authUid,
                            "uid" to nextUid,
                            "uidString" to nextUid.toString(),
                            "email" to resolvedEmail,
                            "name" to resolvedName,
                            "username" to resolvedUsername,
                            "photo" to resolvedPhoto,
                            "country" to deviceCountry,
                            "coin" to 100L,
                            "diamond" to 0L,
                            "level" to 1,
                            "wealthXp" to 0L,
                            "noblePoints" to 0L,
                            "isBanned" to false,
                            "banStatus" to "active",
                            "myRoomId" to derivedRoomId,
                            "equippedFrameId" to "",
                            "equippedEntryId" to "",
                            "equippedBubbleId" to "",
                            "equippedGiftPattiId" to "",
                            "vipLevel" to 0,
                            "followersCount" to 0L,
                            "backpackItemIds" to emptyList<String>(),
                            "createdAt" to now
                        )
                    )

                    FirebaseUserProfile(
                        googleUid = authUid,
                        ownerUid = nextUid.toString(),
                        name = resolvedName,
                        username = resolvedUsername,
                        avatarUrl = resolvedPhoto,
                        country = deviceCountry,
                        coin = 100L,
                        diamond = 0,
                        level = 1,
                        wealthXp = 0L,
                        isBanned = false,
                        myRoomId = derivedRoomId
                    )
                }.await()
            }
            QuotaGuard.recordSuccess()
            cachedUserForAuthUid = authUid
            cachedUserProfile = profile
            saveSyncedBackpackCached(context, authUid, getSyncedBackpackCached(context, authUid) + profile.backpackItemIds)
            Result.success(profile)
        } catch (_: TimeoutCancellationException) {
            Result.failure(
                IllegalStateException(
                    runtimeStr(
                        "Server response timed out while loading profile. Please try again.",
                        "प्रोफ़ाइल लोड करने में सर्वर से जवाब नहीं मिला। कृपया दोबारा प्रयास करें।"
                    )
                )
            )
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            QuotaGuard.recordFailure(e)
            val detail = e.localizedMessage?.takeIf { it.isNotBlank() }
                ?: runtimeStr("Could not connect to Firestore", "फ़ायरस्टोर से कनेक्ट नहीं हो पाया")
            Result.failure(IllegalStateException(detail, e))
        }
    }

    suspend fun fetchUserProfile(context: Context): FirebaseUserProfile? {
        val fs = getFirestore(context) ?: return null
        val authUid = currentAuthUid()
        if (authUid.isBlank()) return null
        return try {
            val snap = fs.collection(COL_USERS).document(authUid).get().await()
            parseUserProfileSnapshot(authUid, snap)
        } catch (_: Exception) {
            null
        }
    }

    private fun parseOwnedShopItemsMap(snap: com.google.firebase.firestore.DocumentSnapshot): Map<String, OwnedShopItemMeta> {
        val rawMap = snap.get("ownedShopItems") as? Map<*, *> ?: return emptyMap()
        val out = linkedMapOf<String, OwnedShopItemMeta>()
        rawMap.forEach { (k, v) ->
            val key = k?.toString()?.trim().orEmpty()
            val entry = v as? Map<*, *> ?: return@forEach
            if (key.isBlank()) return@forEach
            val itemId = (entry["itemId"] as? String)?.trim().orEmpty().ifBlank { key }
            val expiresAt = (entry["expiresAt"] as? Number)?.toLong() ?: 0L
            val validity = (entry["validityDays"] as? Number)?.toInt() ?: 0
            val isPerm = (entry["isPermanent"] as? Boolean) ?: (validity <= 0 && expiresAt <= 0L)
            out[itemId] = OwnedShopItemMeta(
                itemId = itemId,
                category = (entry["category"] as? String).orEmpty().trim().lowercase(),
                name = (entry["name"] as? String).orEmpty().trim(),
                purchasedAtMs = (entry["purchasedAt"] as? Number)?.toLong() ?: 0L,
                validityDays = validity,
                isPermanent = isPerm,
                expiresAtMs = expiresAt,
                expiresAtFormatted = (entry["expiresAtFormatted"] as? String).orEmpty()
            )
        }
        return out
    }

    private fun parseUserProfileSnapshot(
        authUid: String,
        snap: com.google.firebase.firestore.DocumentSnapshot
    ): FirebaseUserProfile? {
        if (!snap.exists()) return null
        val nowMs = System.currentTimeMillis()
        val numUid = (snap.getLong("uid") ?: START_USER_UID).coerceAtLeast(START_USER_UID)
        val rawOwnedMap = parseOwnedShopItemsMap(snap)
        val expiredIds = rawOwnedMap.values
            .filter { it.isExpired(nowMs) }
            .map { it.itemId }
            .toSet()
        val activeOwnedMap = rawOwnedMap.filterKeys { it !in expiredIds }
        val activeOwnedIds = (readStringSet(snap, "backpackItemIds") + activeOwnedMap.keys)
            .filterNot { id ->
                id in expiredIds || id.removePrefix("admin_") in expiredIds
            }
            .toSet()

        fun clearIfExpired(equippedId: String?): String? {
            val clean = equippedId?.ifBlank { null } ?: return null
            return if (clean in expiredIds || clean.removePrefix("admin_") in expiredIds) null else clean
        }

        val eqFrame = clearIfExpired(snap.getString("equippedFrameId"))
        val eqEntry = clearIfExpired(snap.getString("equippedEntryId"))
        val eqBubble = clearIfExpired(snap.getString("equippedBubbleId"))
        val eqPatti = clearIfExpired(snap.getString("equippedGiftPattiId"))
        val eqProfileCard = clearIfExpired(snap.getString("equippedProfileCardId"))

        if (expiredIds.isNotEmpty()) {
            val cleanKey = "$authUid:${expiredIds.sorted().joinToString(",")}"
            if (lastCleanedExpiredKey != cleanKey) {
                lastCleanedExpiredKey = cleanKey
                cleanupExpiredShopItemsAsync(
                    authUid = authUid,
                    expiredIds = expiredIds,
                    activeBackpackIds = activeOwnedIds,
                    activeOwnedMap = activeOwnedMap,
                    clearFrame = snap.getString("equippedFrameId")?.ifBlank { null } != eqFrame,
                    clearEntry = snap.getString("equippedEntryId")?.ifBlank { null } != eqEntry,
                    clearBubble = snap.getString("equippedBubbleId")?.ifBlank { null } != eqBubble,
                    clearPatti = snap.getString("equippedGiftPattiId")?.ifBlank { null } != eqPatti,
                    clearCard = snap.getString("equippedProfileCardId")?.ifBlank { null } != eqProfileCard
                )
            }
        }

        return FirebaseUserProfile(
            googleUid = authUid,
            ownerUid = numUid.toString(),
            name = snap.getString("name").orEmpty(),
            username = snap.getString("username").orEmpty()
                .ifBlank { deriveUsername(snap.getString("email").orEmpty(), snap.getString("name").orEmpty(), numUid.toString()) },
            bio = snap.getString("bio").orEmpty(),
            avatarUrl = snap.getString("photo").orEmpty(),
            coverUrl = snap.getString("coverUrl").orEmpty(),
            country = snap.getString("country").orEmpty(),
            coin = snap.getLong("coin") ?: 0L,
            diamond = (snap.getLong("diamond") ?: 0L).toInt(),
            level = (snap.getLong("level") ?: 1L).toInt().coerceAtLeast(1),
            wealthXp = snap.getLong("wealthXp") ?: 0L,
            isBanned = snap.getBoolean("isBanned") ?: false,
            myRoomId = snap.getString("myRoomId").orEmpty().ifBlank { computeRoomIdForUid(numUid) },
            equippedFrameId = eqFrame,
            equippedEntryId = eqEntry,
            equippedEntryUrl = if (eqEntry == null) "" else snap.getString("equippedEntryUrl").orEmpty(),
            equippedEntryType = if (eqEntry == null) "" else snap.getString("equippedEntryType").orEmpty(),
            equippedBubbleId = eqBubble,
            equippedGiftPattiId = eqPatti,
            grantedSpecialUid = snap.getString("grantedSpecialUid")?.ifBlank { null },
            grantedVipLevel = snap.getLong("vipLevel")?.toInt(),
            backpackItemIds = activeOwnedIds,
            ownedShopItems = activeOwnedMap,
            equippedProfileCardId = eqProfileCard
        )
    }

    private fun cleanupExpiredShopItemsAsync(
        authUid: String,
        expiredIds: Set<String>,
        activeBackpackIds: Set<String>,
        activeOwnedMap: Map<String, OwnedShopItemMeta>,
        clearFrame: Boolean,
        clearEntry: Boolean,
        clearBubble: Boolean,
        clearPatti: Boolean,
        clearCard: Boolean
    ) {
        val ctx = appContextRef ?: return
        val fs = getFirestore(ctx) ?: return
        val ownedPayload = activeOwnedMap.mapValues { (_, m) ->
            mutableMapOf<String, Any>(
                "itemId" to m.itemId,
                "category" to m.category,
                "name" to m.name,
                "purchasedAt" to m.purchasedAtMs,
                "validityDays" to m.validityDays,
                "isPermanent" to m.isPermanent
            ).apply {
                if (!m.isPermanent && m.expiresAtMs > 0L) {
                    put("expiresAt", m.expiresAtMs)
                    put("expiresAtFormatted", m.expiresAtFormatted)
                }
            }
        }
        val updates = mutableMapOf<String, Any>(
            "backpackItemIds" to activeBackpackIds.sorted(),
            "ownedShopItems" to ownedPayload
        )
        if (clearFrame) updates["equippedFrameId"] = ""
        if (clearEntry) {
            updates["equippedEntryId"] = ""
            updates["equippedEntryUrl"] = ""
            updates["equippedEntryType"] = ""
        }
        if (clearBubble) updates["equippedBubbleId"] = ""
        if (clearPatti) updates["equippedGiftPattiId"] = ""
        if (clearCard) updates["equippedProfileCardId"] = ""
        logWrite("cleanupExpiredShopItems", "$COL_USERS/$authUid")
        fs.collection(COL_USERS).document(authUid).update(updates)
    }

    /** Lightweight real-time listener on own user doc so Admin ban/coins/diamonds/VIP/frame sync immediately. */
    fun observeOwnUserLive(
        context: Context,
        onChanged: (FirebaseUserProfile) -> Unit
    ): ListenerRegistration? {
        val fs = getFirestore(context) ?: return null
        val authUid = currentAuthUid()
        if (authUid.isBlank()) return null
        logListener("ATTACH", "observeOwnUserLive", "$COL_USERS/$authUid")
        return fs.collection(COL_USERS).document(authUid).addSnapshotListener { snap, _ ->
            if (snap != null) {
                parseUserProfileSnapshot(authUid, snap)?.let(onChanged)
            }
        }
    }

    /** Persists owned backpack items so a reinstall / second phone restores purchases. */
    suspend fun addBackpackItemsToFirestore(context: Context, itemIds: Set<String>) {
        val fs = getFirestore(context) ?: return
        val authUid = currentAuthUid()
        if (authUid.isBlank() || itemIds.isEmpty()) return
        val alreadySynced = getSyncedBackpackCached(context, authUid)
        val missing = itemIds.filterNot { it in alreadySynced }.toSet()
        if (missing.isEmpty()) return
        logWrite("addBackpackItemsToFirestore", "$COL_USERS/$authUid (${missing.size} new)")
        runCatching {
            fs.collection(COL_USERS).document(authUid).update(
                "backpackItemIds",
                com.google.firebase.firestore.FieldValue.arrayUnion(*missing.toTypedArray())
            ).await()
            saveSyncedBackpackCached(context, authUid, alreadySynced + missing)
            if (cachedUserForAuthUid == authUid) {
                cachedUserProfile = cachedUserProfile?.let { it.copy(backpackItemIds = it.backpackItemIds + missing) }
            }
        }
    }

    suspend fun saveUserProfile(
        context: Context,
        ownerUid: String,
        name: String,
        avatarUrl: String,
        equippedFrameId: String? = null,
        equippedEntryId: String? = null,
        equippedBubbleId: String? = null,
        equippedGiftPattiId: String? = null,
        equippedEntryUrl: String? = null,
        equippedEntryType: String? = null,
        equippedProfileCardId: String? = null
    ) {
        val fs = getFirestore(context) ?: return
        val authUid = currentAuthUid()
        if (authUid.isBlank()) return
        try {
            val cleanName = name.trim().ifBlank { "Aura User" }
            val cleanPhoto = avatarUrl.trim()
            val cached = cachedUserProfile?.takeIf { cachedUserForAuthUid == authUid }
            val updates = mutableMapOf<String, Any>()
            if (cached == null || cached.name != cleanName) updates["name"] = cleanName
            if (cached == null || cached.avatarUrl != cleanPhoto) updates["photo"] = cleanPhoto
            if (equippedFrameId != null && (cached == null || cached.equippedFrameId.orEmpty() != equippedFrameId)) {
                updates["equippedFrameId"] = equippedFrameId
            }
            if (equippedEntryId != null && (cached == null || cached.equippedEntryId.orEmpty() != equippedEntryId)) {
                updates["equippedEntryId"] = equippedEntryId
            }
            if (equippedEntryUrl != null && (cached == null || cached.equippedEntryUrl != equippedEntryUrl)) {
                updates["equippedEntryUrl"] = equippedEntryUrl
            }
            if (equippedEntryType != null && (cached == null || cached.equippedEntryType != equippedEntryType)) {
                updates["equippedEntryType"] = equippedEntryType
            }
            if (equippedBubbleId != null && (cached == null || cached.equippedBubbleId.orEmpty() != equippedBubbleId)) {
                updates["equippedBubbleId"] = equippedBubbleId
            }
            if (equippedGiftPattiId != null && (cached == null || cached.equippedGiftPattiId.orEmpty() != equippedGiftPattiId)) {
                updates["equippedGiftPattiId"] = equippedGiftPattiId
            }
            if (equippedProfileCardId != null && (cached == null || cached.equippedProfileCardId != equippedProfileCardId)) {
                updates["equippedProfileCardId"] = equippedProfileCardId
            }

            if (updates.isNotEmpty() && lastUserProfilePayloadByUid[authUid] != updates) {
                logWrite("saveUserProfile", "$COL_USERS/$authUid")
                fs.collection(COL_USERS).document(authUid).update(updates).await()
                lastUserProfilePayloadByUid[authUid] = updates.toMap()
            }

            if (cachedUserForAuthUid == authUid) {
                cachedUserProfile = cachedUserProfile?.let { existing ->
                    existing.copy(
                        name = cleanName,
                        avatarUrl = cleanPhoto,
                        equippedFrameId = equippedFrameId?.ifBlank { null } ?: existing.equippedFrameId,
                        equippedEntryId = if (equippedEntryId != null) equippedEntryId.ifBlank { null } else existing.equippedEntryId,
                        equippedEntryUrl = equippedEntryUrl ?: existing.equippedEntryUrl,
                        equippedEntryType = equippedEntryType ?: existing.equippedEntryType,
                        equippedBubbleId = equippedBubbleId?.ifBlank { null } ?: existing.equippedBubbleId,
                        equippedGiftPattiId = equippedGiftPattiId?.ifBlank { null } ?: existing.equippedGiftPattiId,
                        equippedProfileCardId = equippedProfileCardId ?: existing.equippedProfileCardId
                    )
                }
            }

            val rankPayload = mapOf<String, Any>(
                "userId" to authUid,
                "uid" to ownerUid.trim(),
                "name" to cleanName,
                "photo" to cleanPhoto,
                "equippedFrameId" to (equippedFrameId ?: cached?.equippedFrameId.orEmpty())
            )
            val rankPayloadHash = stableMapHash(rankPayload)
            if (getIntHashCached(lastRankProfilePayloadHashByUid, "rank_profile_$authUid", authUid, context) != rankPayloadHash) {
                logWrite("saveUserProfile", "$COL_RANK_STATS/$authUid")
                fs.collection(COL_RANK_STATS).document(authUid).set(rankPayload, SetOptions.merge()).await()
                putIntHashCached(lastRankProfilePayloadHashByUid, "rank_profile_$authUid", authUid, rankPayloadHash, context)
            }
        } catch (_: Exception) {
        }
    }

    /** Saves purchased backpack item IDs + equipped fields to Firestore so they restore on any device. */
    suspend fun saveUserBackpackAndEquipped(
        context: Context,
        ownerUid: String,
        backpackItemIds: Set<String>,
        equippedFrameId: String?,
        equippedEntryId: String?,
        equippedBubbleId: String?,
        equippedGiftPattiId: String?
    ) {
        val fs = getFirestore(context) ?: return
        val authUid = currentAuthUid()
        if (authUid.isBlank()) return
        try {
            val updates = mutableMapOf<String, Any>(
                "backpackItemIds" to backpackItemIds.sorted()
            )
            if (equippedFrameId != null) updates["equippedFrameId"] = equippedFrameId
            if (equippedEntryId != null) updates["equippedEntryId"] = equippedEntryId
            if (equippedBubbleId != null) updates["equippedBubbleId"] = equippedBubbleId
            if (equippedGiftPattiId != null) updates["equippedGiftPattiId"] = equippedGiftPattiId
            logWrite("saveUserBackpackAndEquipped", "$COL_USERS/$authUid")
            fs.collection(COL_USERS).document(authUid).update(updates).await()
        } catch (_: Exception) {
        }
    }

    /**
     * Settles an entire gift / combo session in ONE atomic Firestore transaction:
     * 1) Deducts total spent diamonds and advances sender wealthXp/level on users/{authUid}.
     * 2) Increments sender gift + wealth period counters on rankStats/{authUid}.
     * 3) Increments room gift score on roomStats/{roomId}.
     * 4) Increments each recipient's host ranking counters on rankStats/{recipientUid}.
     *
     * 50 combo taps = 0 intermediate Firestore writes + 1 settled transaction at combo finish.
     */
    suspend fun settleRoomGiftComboInFirestore(
        context: Context,
        roomId: String?,
        senderUid: String,
        senderName: String,
        senderAvatarUrl: String,
        senderFrameId: String?,
        senderLevel: Int,
        senderCountry: String,
        recipientNetworkIds: List<String>,
        recipientUids: List<String>,
        recipientNames: List<String>,
        totalDiamonds: Long,
        giftId: String = "",
        giftName: String = "",
        giftCount: Int = 1,
        comboId: String = ""
    ): Boolean {
        if (totalDiamonds <= 0L) return true
        val fs = getFirestore(context) ?: return false
        val authUid = currentAuthUid()
        if (authUid.isBlank()) return false

        val dayKey = currentDayKey()
        val weekKey = currentWeekKey()
        val monthKey = currentMonthKey()

        data class RecipientInfo(val netId: String, val uid: String, val name: String)
        val normalizedRecipients = recipientNetworkIds.mapIndexedNotNull { idx, raw ->
            val netId = if (raw == RoomController.LOCAL_USER_ID) authUid else sanitizeKey(raw)
            if (netId.isBlank()) null else RecipientInfo(
                netId = netId,
                uid = recipientUids.getOrNull(idx).orEmpty(),
                name = recipientNames.getOrNull(idx).orEmpty()
            )
        }.distinctBy { it.netId }

        val perRecipientDiamonds = if (normalizedRecipients.isNotEmpty()) {
            (totalDiamonds / normalizedRecipients.size.toLong()).coerceAtLeast(1L)
        } else {
            totalDiamonds
        }
        val senderAlsoRecipient = normalizedRecipients.any { it.netId == authUid }
        // Limit rankStats fan-out on multi-recipient "All" gifts to at most 3 unique recipients
        // so one combo settlement never bursts 10+ Firestore writes.
        val otherRecipients = normalizedRecipients.filter { it.netId != authUid }.take(3)

        val userRef = fs.collection(COL_USERS).document(authUid)
        val senderRankRef = fs.collection(COL_RANK_STATS).document(authUid)
        val roomStatsRef = roomId?.takeIf { it.isNotBlank() }?.let { fs.collection(COL_ROOM_STATS).document(it) }
        val otherRefs = otherRecipients.associateWith { fs.collection(COL_RANK_STATS).document(it.netId) }
        val otherUserRefs = otherRecipients.associateWith { fs.collection(COL_USERS).document(it.netId) }

        fun applyPeriodDelta(
            data: MutableMap<String, Any>,
            totalField: String,
            todayField: String,
            weekField: String,
            monthField: String,
            dayKeyField: String,
            weekKeyField: String,
            monthKeyField: String,
            delta: Long
        ) {
            if (delta <= 0L) return
            fun readL(k: String): Long = (data[k] as? Number)?.toLong() ?: 0L
            data[totalField] = readL(totalField) + delta
            data[todayField] = (if (data[dayKeyField] == dayKey) readL(todayField) else 0L) + delta
            data[weekField] = (if (data[weekKeyField] == weekKey) readL(weekField) else 0L) + delta
            data[monthField] = (if (data[monthKeyField] == monthKey) readL(monthField) else 0L) + delta
            data[dayKeyField] = dayKey
            data[weekKeyField] = weekKey
            data[monthKeyField] = monthKey
        }

        val resolvedGiftKey = giftId.trim().ifBlank {
            RoomGiftCatalog.allGifts.firstOrNull { it.name.equals(giftName.trim(), ignoreCase = true) }?.id.orEmpty()
        }
        val cleanGiftCount = giftCount.coerceAtLeast(1)

        fun applyReceivedWallStats(
            data: MutableMap<String, Any>,
            diamondsDelta: Long
        ) {
            if (resolvedGiftKey.isNotBlank()) {
                @Suppress("UNCHECKED_CAST")
                val prevGifts = (data["receivedGifts"] as? Map<String, Any>)
                    ?.mapNotNull { (k, v) -> (v as? Number)?.toLong()?.let { k to it } }
                    ?.toMap()
                    ?.toMutableMap()
                    ?: mutableMapOf()
                prevGifts[resolvedGiftKey] = (prevGifts[resolvedGiftKey] ?: 0L) + cleanGiftCount.toLong()
                data["receivedGifts"] = prevGifts.entries
                    .sortedByDescending { it.value }
                    .take(60)
                    .associate { it.key to it.value }
            }
            if (diamondsDelta > 0L && authUid.isNotBlank()) {
                @Suppress("UNCHECKED_CAST")
                val prevList = (data["topGifters"] as? List<Map<String, Any>>).orEmpty()
                val mergedByUser = LinkedHashMap<String, MutableMap<String, Any>>()
                prevList.forEach { entry ->
                    val uidKey = entry["userId"]?.toString().orEmpty()
                    if (uidKey.isNotBlank()) {
                        mergedByUser[uidKey] = entry.toMutableMap()
                    }
                }
                val existing = mergedByUser[authUid] ?: mutableMapOf()
                val prevTotal = (existing["diamonds"] as? Number)?.toLong() ?: 0L
                existing["userId"] = authUid
                existing["uid"] = senderUid
                existing["name"] = senderName.trim().ifBlank { "Aura User" }
                existing["photo"] = senderAvatarUrl.trim()
                existing["equippedFrameId"] = senderFrameId.orEmpty()
                existing["diamonds"] = prevTotal + diamondsDelta
                mergedByUser[authUid] = existing
                data["topGifters"] = mergedByUser.values
                    .sortedByDescending { (it["diamonds"] as? Number)?.toLong() ?: 0L }
                    .take(15)
            }
        }

        val effectiveComboId = comboId.ifBlank { "combo_${authUid}_${System.currentTimeMillis()}_$giftCount" }
        val settleRes = if (totalDiamonds > 0L) {
            settleGiftCoinsAndDiamondsViaWorker(
                comboId = effectiveComboId,
                totalCoins = totalDiamonds,
                giftName = giftName,
                recipientAuthUids = normalizedRecipients.map { it.netId }
            )
        } else {
            Result.success(0L)
        }
        val actualDeduct = settleRes.getOrElse { return false }

        val cleanComboKey = sanitizeKey(effectiveComboId).ifBlank { "c_${System.currentTimeMillis()}" }
        val sentHistRef = fs.collection(COL_COIN_HISTORY).document("gs_$cleanComboKey")
        val recHistTargetList = buildList {
            addAll(otherRecipients)
            if (senderAlsoRecipient) {
                normalizedRecipients.firstOrNull { it.netId == authUid }?.let { add(it) }
            }
        }
        val recHistRefs = recHistTargetList.associateWith {
            fs.collection(COL_COIN_HISTORY).document("gr_${cleanComboKey}_${sanitizeKey(it.netId)}")
        }
        val nowMsTx = System.currentTimeMillis()
        val displayGiftLabel = buildString {
            append(giftName.trim().ifBlank { "Gift" })
            if (cleanGiftCount > 1) append(" x$cleanGiftCount")
        }
        val otherUidsLabel = normalizedRecipients
            .mapNotNull { rec -> rec.uid.ifBlank { rec.netId }.takeIf { it.isNotBlank() } }
            .distinct()
            .joinToString(",")

        return try {
            val expectedWrites = if (actualDeduct > 0L) (2 + (if (roomStatsRef != null) 1 else 0) + otherRefs.size + recHistRefs.size) else 0
            if (actualDeduct > 0L) {
                logWrite("settleRoomGiftComboInFirestore", "$COL_RANK_STATS + $COL_COIN_HISTORY", expectedWrites)
                val settled = fs.runTransaction { tx ->
                    // 1) Read ALL docs before writing
                    val userSnap = tx.get(userRef)
                    val senderRankSnap = tx.get(senderRankRef)
                    val roomStatsSnap = roomStatsRef?.let { tx.get(it) }
                    val otherSnaps = otherRefs.mapValues { (_, ref) -> tx.get(ref) }
                    val otherUserSnaps = otherUserRefs.mapValues { (_, ref) -> tx.get(ref) }
                    val sentHistSnap = tx.get(sentHistRef)
                    val recHistSnaps = recHistRefs.mapValues { (_, ref) -> tx.get(ref) }

                    val oldWealthXp = userSnap.getLong("wealthXp") ?: 0L
                    val updatedWealthXp = oldWealthXp + actualDeduct
                    val computedLevel = ProfileStoreData.wealthLevelForXp(updatedWealthXp)
                        .coerceAtLeast(senderLevel.coerceAtLeast(0))
                    val senderCoinsAfter = userSnap.getLong("coin") ?: 0L
                    val senderDiamondsAfter = userSnap.getLong("diamond") ?: 0L
                    val resolvedSenderUid = senderUid.trim().ifBlank {
                        userSnap.getLong("uid")?.toString() ?: authUid
                    }
                    val cleanSenderName = senderName.trim().ifBlank { "Aura User" }

                    // Prepare sender rank doc
                    val senderData = (senderRankSnap.data ?: emptyMap()).toMutableMap()
                    senderData["userId"] = authUid
                    senderData["uid"] = resolvedSenderUid
                    senderData["name"] = cleanSenderName
                    senderData["photo"] = senderAvatarUrl.trim()
                    senderData["equippedFrameId"] = senderFrameId.orEmpty()
                    senderData["level"] = computedLevel
                    senderData["wealthXp"] = updatedWealthXp
                    senderData["country"] = senderCountry.ifBlank { "India" }
                    applyPeriodDelta(
                        senderData, "giftTotal", "giftToday", "giftWeek", "giftMonth",
                        "giftDayKey", "giftWeekKey", "giftMonthKey", actualDeduct
                    )
                    applyPeriodDelta(
                        senderData, "wealthTotal", "wealthToday", "wealthWeek", "wealthMonth",
                        "wealthDayKey", "wealthWeekKey", "wealthMonthKey", actualDeduct
                    )
                    if (senderAlsoRecipient) {
                        val hostDelta = if (normalizedRecipients.size > 1) {
                            perRecipientDiamonds.coerceAtMost(actualDeduct)
                        } else actualDeduct
                        applyPeriodDelta(
                            senderData, "hostTotal", "hostToday", "hostWeek", "hostMonth",
                            "hostDayKey", "hostWeekKey", "hostMonthKey", hostDelta
                        )
                        applyReceivedWallStats(senderData, hostDelta)
                    }

                    val roomData = roomStatsSnap?.let { snap ->
                        (snap.data ?: emptyMap()).toMutableMap().apply {
                            put("roomId", roomId.orEmpty())
                            put("country", senderCountry.ifBlank { "India" })
                            applyPeriodDelta(
                                this, "giftScoreTotal", "giftScoreToday", "giftScoreWeek", "giftScoreMonth",
                                "giftDayKey", "giftWeekKey", "giftMonthKey", actualDeduct
                            )
                        }
                    }

                    val otherWrites = otherSnaps.map { (rec, snap) ->
                        val data = (snap.data ?: emptyMap()).toMutableMap()
                        data.putIfAbsent("userId", rec.netId)
                        if (rec.uid.isNotBlank()) data.putIfAbsent("uid", rec.uid)
                        if (rec.name.isNotBlank()) data.putIfAbsent("name", rec.name)
                        data.putIfAbsent("country", senderCountry.ifBlank { "India" })
                        val share = (actualDeduct / normalizedRecipients.size.toLong().coerceAtLeast(1L)).coerceAtLeast(1L)
                        applyPeriodDelta(
                            data, "hostTotal", "hostToday", "hostWeek", "hostMonth",
                            "hostDayKey", "hostWeekKey", "hostMonthKey", share
                        )
                        applyReceivedWallStats(data, share)
                        otherRefs.getValue(rec) to data
                    }

                    // 2) Execute rank/room stats + coinHistory writes atomically in ONE transaction
                    tx.set(senderRankRef, senderData)
                    if (roomStatsRef != null && roomData != null) {
                        tx.set(roomStatsRef, roomData)
                    }
                    otherWrites.forEach { (ref, data) ->
                        tx.set(ref, data)
                    }

                    if (!sentHistSnap.exists()) {
                        tx.set(
                            sentHistRef,
                            buildCoinHistoryPayload(
                                uid = resolvedSenderUid,
                                authUid = authUid,
                                senderAuthUid = authUid,
                                userName = cleanSenderName,
                                type = "gift_sent",
                                amount = -actualDeduct,
                                currency = "coin",
                                otherUid = otherUidsLabel,
                                giftName = displayGiftLabel,
                                balanceAfter = senderCoinsAfter,
                                createdAtMs = nowMsTx,
                                actor = "Room ${roomId.orEmpty()}",
                                note = "Gift Bheja: $displayGiftLabel"
                            )
                        )
                    }

                    val recCount = normalizedRecipients.size.toLong().coerceAtLeast(1L)
                    val recShare = (actualDeduct / recCount).coerceAtLeast(1L)
                    recHistRefs.forEach { (rec, recHistRef) ->
                        val existingSnap = recHistSnaps[rec]
                        if (existingSnap == null || !existingSnap.exists()) {
                            val recUserSnap = if (rec.netId == authUid) userSnap else otherUserSnaps[rec]
                            val recDiamondsAfter = recUserSnap?.getLong("diamond") ?: senderDiamondsAfter
                            val recUidStr = rec.uid.ifBlank {
                                recUserSnap?.getLong("uid")?.toString() ?: rec.netId
                            }
                            tx.set(
                                recHistRef,
                                buildCoinHistoryPayload(
                                    uid = recUidStr,
                                    authUid = rec.netId,
                                    senderAuthUid = authUid,
                                    userName = rec.name.trim().ifBlank { "Aura Host" },
                                    type = "gift_received",
                                    amount = recShare,
                                    currency = "diamond",
                                    otherUid = resolvedSenderUid,
                                    giftName = displayGiftLabel,
                                    balanceAfter = recDiamondsAfter,
                                    createdAtMs = nowMsTx,
                                    actor = "Gift from UID $resolvedSenderUid",
                                    note = "Gift Mila: $displayGiftLabel"
                                )
                            )
                        }
                    }

                    Triple(computedLevel, updatedWealthXp, actualDeduct)
                }.await()
                val (syncedLevel, syncedWealth, _) = settled
                lastEconomySync[authUid] = System.currentTimeMillis()
                dedupePrefs(context)?.edit()
                    ?.putLong("economy_ts_$authUid", lastEconomySync[authUid] ?: 0L)
                    ?.putInt("economy_synced_lvl_$authUid", syncedLevel)
                    ?.putLong("economy_synced_xp_$authUid", syncedWealth)
                    ?.apply()
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    private suspend fun settleGiftCoinsAndDiamondsViaWorker(
        comboId: String,
        totalCoins: Long,
        giftName: String,
        recipientAuthUids: List<String>
    ): Result<Long> = kotlinx.coroutines.withContext(Dispatchers.IO) {
        val currentUser = FirebaseAuth.getInstance().currentUser
            ?: return@withContext Result.failure(IllegalStateException("Not signed in"))
        try {
            val token = currentUser.getIdToken(false).await().token.orEmpty()
            if (token.isBlank()) return@withContext Result.failure(IllegalStateException("Missing auth token"))
            val recArr = org.json.JSONArray()
            recipientAuthUids.distinct().forEach { id ->
                if (id.isNotBlank()) recArr.put(id)
            }
            val bodyJson = JSONObject().apply {
                put("comboId", comboId)
                put("totalCoins", totalCoins)
                put("giftName", giftName)
                put("recipientAuthUids", recArr)
            }
            val req = Request.Builder()
                .url(ADMIN_WORKER_GIFT_SETTLE_URL)
                .addHeader("Authorization", "Bearer $token")
                .post(bodyJson.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()
            adminHttpClient.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                val parsed = runCatching { JSONObject(raw) }.getOrNull()
                if (!resp.isSuccessful || parsed?.optBoolean("ok") != true) {
                    val err = parsed?.optString("error")?.ifBlank { null }
                        ?: "Gift settle failed (${resp.code})"
                    return@withContext Result.failure(IllegalStateException(err))
                }
                Result.success(parsed.optLong("deducted", 0L))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun spendDiamondsInFirestore(
        context: Context,
        amount: Int,
        newLevel: Int,
        newWealthXp: Long
    ): Boolean {
        if (amount <= 0) return true
        val fs = getFirestore(context) ?: return true
        val authUid = currentAuthUid()
        if (authUid.isBlank()) return false
        return try {
            val userRef = fs.collection(COL_USERS).document(authUid)
            logWrite("spendDiamondsInFirestore", "$COL_USERS/$authUid")
            fs.runTransaction { tx ->
                val snap = tx.get(userRef)
                val currentCoins = snap.getLong("coin") ?: 0L
                if (currentCoins < amount.toLong()) {
                    throw IllegalStateException("LOW_COINS")
                }
                tx.update(
                    userRef,
                    mapOf(
                        "coin" to (currentCoins - amount.toLong()),
                        "level" to newLevel.coerceIn(0, 200),
                        "wealthXp" to newWealthXp
                    )
                )
                true
            }.await()
        } catch (_: Exception) {
            false
        }
    }

    /** Creates or removes a real follow relation in Firestore. */
    suspend fun setFollowingRemote(
        context: Context,
        targetUid: String,
        targetName: String,
        follow: Boolean
    ): Boolean {
        val fs = getFirestore(context) ?: return false
        val myUid = currentAuthUid()
        if (myUid.isBlank() || targetUid.isBlank() || targetUid == myUid) return false
        val docId = "${sanitizeKey(myUid)}_${sanitizeKey(targetUid)}"
        val ref = fs.collection(COL_FOLLOWS).document(docId)
        return try {
            if (follow) {
                logWrite("setFollowingRemote.follow", "$COL_FOLLOWS/$docId")
                ref.set(
                    mapOf(
                        "followerUid" to myUid,
                        "followingUid" to targetUid,
                        "followingName" to targetName,
                        "createdAt" to System.currentTimeMillis()
                    )
                ).await()
            } else {
                logWrite("setFollowingRemote.unfollow", "$COL_FOLLOWS/$docId")
                ref.delete().await()
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    suspend fun isFollowingRemote(context: Context, targetUid: String): Boolean {
        val fs = getFirestore(context) ?: return false
        val myUid = currentAuthUid()
        if (myUid.isBlank() || targetUid.isBlank()) return false
        return try {
            fs.collection(COL_FOLLOWS)
                .document("${sanitizeKey(myUid)}_${sanitizeKey(targetUid)}")
                .get().await().exists()
        } catch (_: Exception) {
            false
        }
    }

    /** Returns (followers, following) counted from the real follows collection. */
    suspend fun fetchFollowCounts(context: Context, targetUid: String): Pair<Int, Int>? {
        val fs = getFirestore(context) ?: return null
        if (targetUid.isBlank()) return null
        return try {
            val followers = fs.collection(COL_FOLLOWS)
                .whereEqualTo("followingUid", targetUid)
                .get().await().size()
            val following = fs.collection(COL_FOLLOWS)
                .whereEqualTo("followerUid", targetUid)
                .get().await().size()
            followers to following
        } catch (_: Exception) {
            null
        }
    }

    suspend fun saveUserCoverUrl(
        context: Context,
        coverUrl: String,
        bio: String? = null
    ) {
        val fs = getFirestore(context) ?: return
        val authUid = currentAuthUid()
        if (authUid.isBlank()) return
        val cleanCover = coverUrl.trim()
        val userUpdates = mutableMapOf<String, Any>("coverUrl" to cleanCover)
        if (bio != null) userUpdates["bio"] = bio.trim()
        runCatching {
            logWrite("saveUserCoverUrl", "$COL_USERS/$authUid")
            fs.collection(COL_USERS).document(authUid).update(userUpdates).await()
            if (cachedUserForAuthUid == authUid) {
                cachedUserProfile = cachedUserProfile?.let { existing ->
                    existing.copy(
                        coverUrl = cleanCover,
                        bio = bio?.trim() ?: existing.bio
                    )
                }
            }
        }
    }

    /** One-shot load of a user's full Profile Wall (Follow, Fans, Wealth, Charm, Gift Wall, Top Gifters, Family, CP). */
    suspend fun fetchUserProfileWallData(
        context: Context,
        targetUserIdOrUid: String
    ): UserProfileWallData? {
        val fs = getFirestore(context) ?: return null
        val authUid = currentAuthUid()
        val cleanTarget = targetUserIdOrUid.trim()
        if (cleanTarget.isBlank()) return null

        return try {
            var resolvedDocId = if (cleanTarget == "me" || cleanTarget == RoomController.LOCAL_USER_ID) {
                authUid
            } else {
                cleanTarget
            }
            var userSnap = if (resolvedDocId.isNotBlank()) {
                fs.collection(COL_USERS).document(resolvedDocId).get().await()
            } else null

            if (userSnap == null || !userSnap.exists()) {
                val numericUid = cleanTarget.toLongOrNull()
                if (numericUid != null) {
                    val byUidSnap = fs.collection(COL_USERS)
                        .whereEqualTo("uid", numericUid)
                        .limit(1)
                        .get()
                        .await()
                        .documents
                        .firstOrNull()
                    if (byUidSnap != null) {
                        userSnap = byUidSnap
                        resolvedDocId = byUidSnap.id
                    }
                }
            }

            if (resolvedDocId.isBlank()) return null
            val rankSnap = runCatching {
                fs.collection(COL_RANK_STATS).document(resolvedDocId).get().await()
            }.getOrNull()

            val followCounts = fetchFollowCounts(context, resolvedDocId)
            val uidStr = userSnap?.getLong("uid")?.toString()
                ?: rankSnap?.getString("uid").orEmpty().ifBlank { cleanTarget }
            val name = userSnap?.getString("name").orEmpty()
                .ifBlank { rankSnap?.getString("name").orEmpty() }
                .ifBlank { "Aura User" }
            val bio = userSnap?.getString("bio").orEmpty()
            val avatarUrl = userSnap?.getString("photo").orEmpty()
                .ifBlank { rankSnap?.getString("photo").orEmpty() }
            val coverUrl = userSnap?.getString("coverUrl").orEmpty()
            val country = userSnap?.getString("country").orEmpty()
                .ifBlank { rankSnap?.getString("country").orEmpty() }
            val equippedFrameId = userSnap?.getString("equippedFrameId")?.ifBlank { null }
                ?: rankSnap?.getString("equippedFrameId")?.ifBlank { null }
            val vipLevel = (userSnap?.getLong("vipLevel") ?: 0L).toInt().coerceAtLeast(0)
            val equippedProfileCardId = userSnap?.getString("equippedProfileCardId")
            val wealthXp = maxOf(
                userSnap?.getLong("wealthXp") ?: 0L,
                rankSnap?.getLong("wealthXp") ?: 0L
            )
            val level = maxOf(
                (userSnap?.getLong("level") ?: 1L).toInt().coerceAtLeast(1),
                (rankSnap?.getLong("level") ?: 1L).toInt().coerceAtLeast(1)
            )
            val charmTotal = rankSnap?.getLong("hostTotal") ?: 0L

            @Suppress("UNCHECKED_CAST")
            val rawGifts = rankSnap?.get("receivedGifts") as? Map<String, Any>
            val receivedGifts = rawGifts?.mapNotNull { (k, v) ->
                val count = (v as? Number)?.toInt() ?: 0
                if (k.isNotBlank() && count > 0) k to count else null
            }?.toMap().orEmpty()

            @Suppress("UNCHECKED_CAST")
            val rawTopGifters = rankSnap?.get("topGifters") as? List<Map<String, Any>>
            val topGifters = rawTopGifters.orEmpty().mapNotNull { entry ->
                val gUserId = entry["userId"]?.toString().orEmpty()
                val gName = entry["name"]?.toString().orEmpty()
                val gDiamonds = (entry["diamonds"] as? Number)?.toLong() ?: 0L
                if (gUserId.isBlank() || gDiamonds <= 0L) null else TopGifterEntry(
                    userId = gUserId,
                    uid = entry["uid"]?.toString().orEmpty(),
                    name = gName.ifBlank { "User" },
                    avatarUrl = entry["photo"]?.toString().orEmpty(),
                    frameId = entry["equippedFrameId"]?.toString()?.ifBlank { null },
                    totalDiamonds = gDiamonds
                )
            }.sortedByDescending { it.totalDiamonds }

            val familyId = userSnap?.getString("familyId").orEmpty()
            var familyName = userSnap?.getString("familyName").orEmpty()
            var familyLogoUrl = ""
            var familyMembers = 0
            var familyLevel = 1
            if (familyId.isNotBlank()) {
                val famDoc = runCatching { fs.collection(COL_FAMILIES).document(familyId).get().await() }.getOrNull()
                if (famDoc != null && famDoc.exists()) {
                    familyName = famDoc.getString("name").orEmpty().ifBlank { familyName }
                    familyLogoUrl = famDoc.getString("logoUrl").orEmpty()
                    familyMembers = (famDoc.getLong("memberCount") ?: 1L).toInt().coerceAtLeast(1)
                    val famExp = famDoc.getLong("expTotal") ?: 0L
                    familyLevel = (famDoc.getLong("level")?.toInt()
                        ?: FamilyConfig.computeLevelInfo(famExp).level).coerceAtLeast(1)
                }
            }

            UserProfileWallData(
                userId = resolvedDocId,
                uid = uidStr,
                name = name,
                bio = bio,
                avatarUrl = avatarUrl,
                coverUrl = coverUrl,
                country = country,
                equippedFrameId = equippedFrameId,
                vipLevel = vipLevel,
                equippedProfileCardId = equippedProfileCardId,
                level = level,
                wealthXp = wealthXp,
                charmTotal = charmTotal,
                followCount = followCounts?.second ?: 0,
                fansCount = followCounts?.first ?: 0,
                familyId = familyId,
                familyName = familyName,
                familyLogoUrl = familyLogoUrl,
                familyLevel = familyLevel,
                familyMembersCount = familyMembers,
                cpPartnerUid = userSnap?.getString("cpPartnerUid").orEmpty(),
                cpPartnerName = userSnap?.getString("cpPartnerName").orEmpty(),
                cpPartnerAvatarUrl = userSnap?.getString("cpPartnerAvatarUrl").orEmpty(),
                cpPoints = userSnap?.getLong("cpPoints") ?: 0L,
                receivedGifts = receivedGifts,
                topGifters = topGifters
            )
        } catch (_: Exception) {
            null
        }
    }

    // ---- Direct messages (Firebase, realtime across phones) ----

    fun buildDirectChatId(uidA: String, uidB: String): String =
        listOf(uidA, uidB).filter { it.isNotBlank() }.sorted().joinToString("_")

    private fun timeLabel(ms: Long): String {
        if (ms <= 0L) return ""
        return SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(ms))
    }

    fun observeMyDirectChatThreads(
        context: Context,
        myUid: String,
        onChanged: (List<ChatThread>) -> Unit
    ): ListenerRegistration? {
        val fs = getFirestore(context) ?: return null
        if (myUid.isBlank()) return null
        return try {
            logListener("ATTACH", "observeMyDirectChatThreads", "$COL_CHATS (participants=$myUid)")
            fs.collection(COL_CHATS)
                .whereArrayContains("participants", myUid)
                .addSnapshotListener { snap, _ ->
                    if (snap == null) return@addSnapshotListener
                    @Suppress("UNCHECKED_CAST")
                    val threads = snap.documents.mapNotNull { doc ->
                        val participants = (doc.get("participants") as? List<String>).orEmpty()
                        val other = participants.firstOrNull { it != myUid } ?: return@mapNotNull null
                        val names = (doc.get("participantNames") as? Map<String, Any>)?.mapValues { it.value.toString() }.orEmpty()
                        val photos = (doc.get("participantPhotos") as? Map<String, Any>)?.mapValues { it.value.toString() }.orEmpty()
                        val frames = (doc.get("participantFrames") as? Map<String, Any>)?.mapValues { it.value.toString() }.orEmpty()
                        val bubbles = (doc.get("participantBubbles") as? Map<String, Any>)?.mapValues { it.value.toString() }.orEmpty()
                        val cachedMeta = partnerMetaCache[other]
                        val unread = (doc.get("unread") as? Map<String, Any>)?.get(myUid)?.toString()?.toIntOrNull() ?: 0
                        val lastTs = doc.getLong("lastTimestamp") ?: 0L
                        ChatThread(
                            userId = other,
                            userName = cachedMeta?.name?.ifBlank { null } ?: names[other].orEmpty().ifBlank { "User" },
                            uid = cachedMeta?.uid.orEmpty(),
                            avatarIndex = 0,
                            isOnline = true,
                            unreadCount = unread,
                            lastTimeLabel = timeLabel(lastTs),
                            messages = emptyList(),
                            avatarUrl = cachedMeta?.avatarUrl?.ifBlank { null } ?: photos[other].orEmpty(),
                            equippedFrameId = cachedMeta?.equippedFrameId ?: frames[other]?.ifBlank { null },
                            equippedBubbleId = cachedMeta?.equippedBubbleId ?: bubbles[other]?.ifBlank { null },
                            lastTimestamp = lastTs,
                            lastMessageText = doc.getString("lastMessage").orEmpty()
                        )
                    }.sortedByDescending { it.lastTimestamp }
                    onChanged(threads)

                    val needHydrate = threads.filter {
                        partnerMetaCache[it.userId] == null && (it.avatarUrl.isBlank() || it.equippedFrameId == null)
                    }
                    if (needHydrate.isNotEmpty()) {
                        CoroutineScope(Dispatchers.IO).launch {
                            var updatedAny = false
                            for (t in needHydrate) {
                                val meta = fetchPartnerChatMeta(context, t.userId)
                                if (meta != null) updatedAny = true
                            }
                            if (updatedAny) {
                                val hydrated = threads.map { t ->
                                    val meta = partnerMetaCache[t.userId]
                                    if (meta != null) {
                                        t.copy(
                                            userName = meta.name.ifBlank { t.userName },
                                            uid = meta.uid.ifBlank { t.uid },
                                            avatarUrl = meta.avatarUrl.ifBlank { t.avatarUrl },
                                            equippedFrameId = meta.equippedFrameId ?: t.equippedFrameId,
                                            equippedBubbleId = meta.equippedBubbleId ?: t.equippedBubbleId
                                        )
                                    } else {
                                        t
                                    }
                                }
                                onChanged(hydrated)
                            }
                        }
                    }
                }
        } catch (_: Exception) {
            null
        }
    }

    fun observeDirectMessages(
        context: Context,
        myUid: String,
        otherUid: String,
        clearUnread: Boolean = false,
        onChanged: (List<ChatMessage>) -> Unit
    ): ListenerRegistration? {
        val fs = getFirestore(context) ?: return null
        if (myUid.isBlank() || otherUid.isBlank()) return null
        val chatId = buildDirectChatId(myUid, otherUid)
        val chatRef = fs.collection(COL_CHATS).document(chatId)
        if (clearUnread) {
            logWrite("observeDirectMessages", "$COL_CHATS/$chatId")
            runCatching {
                chatRef.update("unread.$myUid", 0)
            }
        }
        return try {
            logListener("ATTACH", "observeDirectMessages", "$COL_CHATS/$chatId/$SUB_DM_MESSAGES")
            chatRef.collection(SUB_DM_MESSAGES)
                .orderBy("timestamp")
                .addSnapshotListener { snap, _ ->
                    if (snap == null) return@addSnapshotListener
                    onChanged(
                        snap.documents.takeLast(200).map { d ->
                            val sender = d.getString("senderUid").orEmpty()
                            ChatMessage(
                                id = d.id,
                                text = d.getString("text").orEmpty(),
                                isFromMe = sender == myUid,
                                timestampLabel = timeLabel(d.getLong("timestamp") ?: 0L),
                                bubbleId = d.getString("bubbleId")?.ifBlank { null }
                            )
                        }
                    )
                }
        } catch (_: Exception) {
            null
        }
    }

    data class PartnerChatMeta(
        val userId: String,
        val uid: String,
        val name: String,
        val avatarUrl: String,
        val equippedFrameId: String?,
        val equippedBubbleId: String?,
        val level: Int,
        val vipLevel: Int
    )

    private val partnerMetaCache = java.util.concurrent.ConcurrentHashMap<String, PartnerChatMeta>()

    suspend fun fetchPartnerChatMeta(
        context: Context,
        targetUserIdOrUid: String
    ): PartnerChatMeta? {
        val fs = getFirestore(context) ?: return null
        val clean = targetUserIdOrUid.trim()
        if (clean.isBlank()) return null
        return try {
            var doc = fs.collection(COL_USERS).document(clean).get().await()
            if (!doc.exists()) {
                val num = clean.toLongOrNull()
                if (num != null) {
                    doc = fs.collection(COL_USERS).whereEqualTo("uid", num).limit(1).get().await()
                        .documents.firstOrNull() ?: return null
                } else {
                    return null
                }
            }
            val meta = PartnerChatMeta(
                userId = doc.id,
                uid = (doc.getLong("uid")?.toString()) ?: doc.getString("uidString").orEmpty(),
                name = doc.getString("name").orEmpty().ifBlank { "Aura User" },
                avatarUrl = doc.getString("photo").orEmpty(),
                equippedFrameId = doc.getString("equippedFrameId")?.ifBlank { null },
                equippedBubbleId = doc.getString("equippedBubbleId")?.ifBlank { null },
                level = (doc.getLong("level") ?: 1L).toInt().coerceAtLeast(1),
                vipLevel = (doc.getLong("vipLevel") ?: 0L).toInt().coerceAtLeast(0)
            )
            partnerMetaCache[doc.id] = meta
            if (clean != doc.id) partnerMetaCache[clean] = meta
            meta
        } catch (_: Exception) {
            null
        }
    }

    suspend fun sendDirectMessage(
        context: Context,
        myUid: String,
        myName: String,
        myPhoto: String,
        myFrameId: String? = null,
        myBubbleId: String? = null,
        otherUid: String,
        otherName: String,
        otherPhoto: String = "",
        otherFrameId: String? = null,
        msgId: String? = null,
        text: String
    ): Boolean {
        val fs = getFirestore(context) ?: return false
        val clean = text.trim()
        if (myUid.isBlank() || otherUid.isBlank() || clean.isEmpty()) return false
        if (isEitherUserBlocked(context, myUid, otherUid)) return false
        val chatId = buildDirectChatId(myUid, otherUid)
        val chatRef = fs.collection(COL_CHATS).document(chatId)
        val now = System.currentTimeMillis()
        val resolvedMsgId = msgId?.trim()?.takeIf { it.isNotBlank() } ?: "${now}_${myUid.take(8)}"
        val msgRef = chatRef.collection(SUB_DM_MESSAGES).document(resolvedMsgId)
        val photosMap = mutableMapOf(myUid to myPhoto)
        if (otherPhoto.isNotBlank()) photosMap[otherUid] = otherPhoto
        val framesMap = mutableMapOf(myUid to myFrameId.orEmpty())
        if (!otherFrameId.isNullOrBlank()) framesMap[otherUid] = otherFrameId
        return try {
            logWrite("sendDirectMessage", "$COL_CHATS/$chatId + ${msgRef.id}")
            val batch = fs.batch()
            batch.set(
                chatRef,
                mapOf(
                    "participants" to listOf(myUid, otherUid).sorted(),
                    "participantNames" to mapOf(myUid to myName, otherUid to otherName),
                    "participantPhotos" to photosMap,
                    "participantFrames" to framesMap,
                    "participantBubbles" to mapOf(myUid to myBubbleId.orEmpty()),
                    "lastMessage" to clean,
                    "lastSenderUid" to myUid,
                    "lastTimestamp" to now,
                    "unread" to mapOf(otherUid to com.google.firebase.firestore.FieldValue.increment(1))
                ),
                SetOptions.merge()
            )
            batch.set(
                msgRef,
                mapOf(
                    "senderUid" to myUid,
                    "senderName" to myName,
                    "bubbleId" to myBubbleId.orEmpty(),
                    "text" to clean,
                    "timestamp" to now
                )
            )
            batch.commit().await()
            true
        } catch (_: Exception) {
            false
        }
    }

    // ---- Global user blocks (used by direct messages, report-and-block, and room ordering) ----

    /** Resolves an authUid or numeric UID (or "uid_1001" / "owner_...") into (authUid, numericUid, name, photo). */
    suspend fun resolveUserIdentity(
        context: Context,
        rawIdOrUid: String
    ): GlobalBlockedUser? {
        val fs = getFirestore(context) ?: return null
        val clean = rawIdOrUid.trim()
            .removePrefix("uid_")
            .removePrefix("owner_")
            .trim()
        if (clean.isBlank()) return null
        return try {
            val directDoc = fs.collection(COL_USERS).document(clean).get().await()
            val userSnap = if (directDoc.exists()) {
                directDoc
            } else {
                val numeric = clean.toLongOrNull()
                if (numeric != null) {
                    fs.collection(COL_USERS).whereEqualTo("uid", numeric).limit(1).get().await().documents.firstOrNull()
                        ?: fs.collection(COL_USERS).whereEqualTo("uid", clean).limit(1).get().await().documents.firstOrNull()
                } else {
                    null
                }
            }
            if (userSnap != null && userSnap.exists()) {
                GlobalBlockedUser(
                    authUid = userSnap.id,
                    uid = userSnap.getLong("uid")?.toString() ?: userSnap.getString("uid").orEmpty(),
                    name = userSnap.getString("name").orEmpty().ifBlank { "User" },
                    avatarUrl = userSnap.getString("photo").orEmpty()
                )
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun setUserBlockedRemote(
        context: Context,
        targetUid: String,
        blocked: Boolean,
        targetNumericUid: String = "",
        targetName: String = "",
        targetAvatarUrl: String = ""
    ): GlobalBlockedUser? {
        val fs = getFirestore(context) ?: return null
        val myUid = currentAuthUid()
        val cleanInput = targetUid.trim()
            .removePrefix("uid_")
            .removePrefix("owner_")
            .trim()
        if (myUid.isBlank() || cleanInput.isBlank() || cleanInput == myUid) return null

        val resolved = resolveUserIdentity(context, cleanInput)
        val resolvedAuthUid = resolved?.authUid?.takeIf { it.isNotBlank() } ?: cleanInput
        if (resolvedAuthUid == myUid) return null
        val resolvedNumUid = targetNumericUid.trim().ifBlank { resolved?.uid.orEmpty() }
            .ifBlank { if (cleanInput.all { it.isDigit() }) cleanInput else "" }
        val resolvedName = targetName.trim().ifBlank { resolved?.name.orEmpty() }.ifBlank { "User" }
        val resolvedPhoto = targetAvatarUrl.trim().ifBlank { resolved?.avatarUrl.orEmpty() }
        val nowMs = System.currentTimeMillis()
        val ref = fs.collection(COL_USER_BLOCKS).document("${sanitizeKey(myUid)}_${sanitizeKey(resolvedAuthUid)}")
        return try {
            if (blocked) {
                logWrite("setUserBlockedRemote.block", ref.path)
                ref.set(
                    mapOf(
                        "blockerUid" to myUid,
                        "blockedUid" to resolvedAuthUid,
                        "blockedNumericUid" to resolvedNumUid,
                        "blockedName" to resolvedName,
                        "blockedPhoto" to resolvedPhoto,
                        "createdAt" to nowMs
                    )
                ).await()
                GlobalBlockedUser(
                    authUid = resolvedAuthUid,
                    uid = resolvedNumUid,
                    name = resolvedName,
                    avatarUrl = resolvedPhoto,
                    blockedAtMs = nowMs
                )
            } else {
                logWrite("setUserBlockedRemote.unblock", ref.path)
                ref.delete().await()
                GlobalBlockedUser(
                    authUid = resolvedAuthUid,
                    uid = resolvedNumUid,
                    name = resolvedName,
                    avatarUrl = resolvedPhoto,
                    blockedAtMs = nowMs
                )
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun fetchMyBlockedUsers(context: Context): List<GlobalBlockedUser> {
        val fs = getFirestore(context) ?: return emptyList()
        val myUid = currentAuthUid()
        if (myUid.isBlank()) return emptyList()
        return try {
            val snap = fs.collection(COL_USER_BLOCKS)
                .whereEqualTo("blockerUid", myUid)
                .get()
                .await()
            snap.documents.mapNotNull { doc ->
                val targetAuth = doc.getString("blockedUid").orEmpty().trim()
                if (targetAuth.isBlank()) return@mapNotNull null
                var numUid = doc.getString("blockedNumericUid").orEmpty().trim()
                var name = doc.getString("blockedName").orEmpty().trim()
                var photo = doc.getString("blockedPhoto").orEmpty().trim()
                if (name.isBlank() || numUid.isBlank()) {
                    val resolved = resolveUserIdentity(context, targetAuth)
                    if (resolved != null) {
                        if (numUid.isBlank()) numUid = resolved.uid
                        if (name.isBlank()) name = resolved.name
                        if (photo.isBlank()) photo = resolved.avatarUrl
                    }
                }
                GlobalBlockedUser(
                    authUid = targetAuth,
                    uid = numUid,
                    name = name.ifBlank { "User" },
                    avatarUrl = photo,
                    blockedAtMs = doc.getLong("createdAt") ?: 0L
                )
            }.sortedByDescending { it.blockedAtMs }
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun isEitherUserBlocked(context: Context, uidA: String, uidB: String): Boolean {
        val fs = getFirestore(context) ?: return false
        return try {
            val a = fs.collection(COL_USER_BLOCKS).document("${sanitizeKey(uidA)}_${sanitizeKey(uidB)}").get().await().exists()
            val b = fs.collection(COL_USER_BLOCKS).document("${sanitizeKey(uidB)}_${sanitizeKey(uidA)}").get().await().exists()
            a || b
        } catch (_: Exception) {
            false
        }
    }

    /** Transactional diamond top-up saving Noble Points & unlocked VIP level cleanly. */
    suspend fun rechargeDiamondsInFirestore(
        context: Context,
        amount: Int,
        newLevel: Int,
        newWealthXp: Long,
        newNoblePoints: Long = 0L,
        newVipLevel: Int = 0
    ): Boolean {
        if (amount <= 0) return true
        val fs = getFirestore(context) ?: return false
        val authUid = currentAuthUid()
        if (authUid.isBlank()) return false
        return try {
            val userRef = fs.collection(COL_USERS).document(authUid)
            logWrite("rechargeDiamondsInFirestore", "$COL_USERS/$authUid")
            fs.runTransaction { tx ->
                val snap = tx.get(userRef)
                val currentCoins = snap.getLong("coin") ?: 0L
                val prevNoble = snap.getLong("noblePoints") ?: 0L
                val prevVip = (snap.getLong("vipLevel") ?: 0L).toInt()
                val updates = mutableMapOf<String, Any>(
                    "coin" to (currentCoins + amount.toLong()),
                    "level" to newLevel.coerceIn(0, 200),
                    "wealthXp" to newWealthXp,
                    "noblePoints" to maxOf(prevNoble + amount.toLong() * ProfileStoreData.NOBLE_POINTS_PER_DIAMOND, newNoblePoints),
                    "vipLevel" to maxOf(prevVip, newVipLevel)
                )
                tx.update(userRef, updates)
                true
            }.await()
        } catch (_: Exception) {
            false
        }
    }

    suspend fun claimDailyVipBonusInFirestore(
        context: Context,
        bonusDiamonds: Int
    ): Boolean {
        if (bonusDiamonds <= 0) return true
        val fs = getFirestore(context) ?: return false
        val authUid = currentAuthUid()
        if (authUid.isBlank()) return false
        return try {
            val userRef = fs.collection(COL_USERS).document(authUid)
            logWrite("claimDailyVipBonusInFirestore", "$COL_USERS/$authUid")
            fs.runTransaction { tx ->
                val snap = tx.get(userRef)
                val currentCoins = snap.getLong("coin") ?: 0L
                tx.update(userRef, "coin", currentCoins + bonusDiamonds.toLong())
                true
            }.await()
        } catch (_: Exception) {
            false
        }
    }

    suspend fun syncUserEconomyStats(
        context: Context,
        ownerUid: String,
        name: String,
        avatarUrl: String,
        equippedFrameId: String?,
        level: Int,
        wealthXp: Long,
        followersCount: Int,
        country: String = ""
    ) {
        val fs = getFirestore(context) ?: return
        val authUid = currentAuthUid()
        if (authUid.isBlank()) return
        val now = System.currentTimeMillis()
        // Persist throttle across cold starts + skip if gift settlement already synced this level/wealthXp.
        val prefs = dedupePrefs(context)
        val persistedTs = lastEconomySync[authUid] ?: (prefs?.getLong("economy_ts_$authUid", 0L) ?: 0L).also {
            if (it > 0L) lastEconomySync[authUid] = it
        }
        if (now - persistedTs < 300_000L) return
        if (prefs != null &&
            prefs.getInt("economy_synced_lvl_$authUid", -1) == level.coerceAtLeast(1) &&
            prefs.getLong("economy_synced_xp_$authUid", -1L) == wealthXp.coerceAtLeast(0L)
        ) {
            return
        }
        try {
            val rankMap = mutableMapOf<String, Any>(
                "userId" to authUid,
                "uid" to ownerUid,
                "name" to name.trim().ifBlank { "Aura User" },
                "photo" to avatarUrl.trim(),
                "equippedFrameId" to equippedFrameId.orEmpty(),
                "level" to level.coerceAtLeast(1),
                "wealthXp" to wealthXp.coerceAtLeast(0L),
                "followersCount" to followersCount.toLong()
            )
            if (country.isNotBlank()) rankMap["country"] = country
            val rankHash = stableMapHash(rankMap)
            if (getIntHashCached(lastEconomyPayloadHashByUid, "economy_hash_$authUid", authUid, context) == rankHash) return
            logWrite("syncUserEconomyStats", "$COL_RANK_STATS/$authUid")
            // Single write to rankStats; user profile is only written on explicit profile changes.
            fs.collection(COL_RANK_STATS).document(authUid).set(rankMap, SetOptions.merge()).await()
            lastEconomySync[authUid] = now
            putIntHashCached(lastEconomyPayloadHashByUid, "economy_hash_$authUid", authUid, rankHash, context)
            prefs?.edit()?.putLong("economy_ts_$authUid", now)?.apply()
        } catch (_: Exception) {
            lastEconomySync.remove(authUid)
        }
    }

    private val lastEconomySync = java.util.concurrent.ConcurrentHashMap<String, Long>()

    fun observeUserGrants(
        context: Context,
        ownerUid: String,
        onGrantsChanged: (grantedIds: Set<String>, specialUid: String?, vipLevel: Int?) -> Unit
    ): ValueEventListener? {
        val db = getDatabase(context) ?: return null
        if (ownerUid.isBlank()) return null
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (!snapshot.exists()) return
                val idsNode = snapshot.child("grantedItemIds")
                val grantedIds = buildSet {
                    for (child in idsNode.children) {
                        val asStr = child.getValue(String::class.java)?.trim().orEmpty()
                        if (asStr.isNotBlank()) add(asStr)
                        else if (child.getValue(Boolean::class.java) == true && !child.key.isNullOrBlank()) {
                            add(child.key!!.trim())
                        }
                    }
                }
                val specialUid = snapshot.child("grantedSpecialUid").getValue(String::class.java)?.trim()?.ifBlank { null }
                val vipLevel = snapshot.child("vipLevel").getValue(Int::class.java)
                if (grantedIds.isNotEmpty() || specialUid != null || vipLevel != null) {
                    onGrantsChanged(grantedIds, specialUid, vipLevel)
                }
            }

            override fun onCancelled(error: DatabaseError) {}
        }
        return try {
            db.reference.child(RTDB_GRANTS).child(ownerUid.trim()).addListenerForSingleValueEvent(listener)
            listener
        } catch (_: Exception) {
            null
        }
    }

    fun removeUserGrantsObserver(context: Context, ownerUid: String, listener: ValueEventListener?) {
        if (listener == null || ownerUid.isBlank()) return
        val db = getDatabase(context) ?: return
        try {
            db.reference.child(RTDB_GRANTS).child(ownerUid.trim()).removeEventListener(listener)
        } catch (_: Exception) {
        }
    }

    suspend fun saveRoom(
        context: Context,
        room: LiveRoom,
        ownerUid: String,
        members: List<RoomParticipant>,
        moderation: RoomModerationState
    ) {
        val fs = getFirestore(context) ?: return
        val authUid = currentAuthUid()
        if (authUid.isBlank()) return
        val ownerNumUid = ownerUid.trim().toLongOrNull() ?: START_USER_UID
        val canonicalRoomId = room.id.ifBlank { computeRoomIdForUid(ownerNumUid) }

        val roomRef = fs.collection(COL_ROOMS).document(canonicalRoomId)
        val payload = mapOf<String, Any?>(
            "roomId" to canonicalRoomId,
            "name" to room.name.trim(),
            "photo" to room.photoPath.orEmpty(),
            "ownerUid" to authUid,
            "ownerNumericUid" to ownerNumUid,
            "country" to room.country.ifBlank { detectDeviceCountry(context) },
            "isLive" to room.isLive,
            "memberCount" to members.size.coerceAtLeast(1),
            "liveAudienceCount" to if (room.isLive) room.listenerCount.toIntOrNull()?.coerceAtLeast(1) ?: 1 else 0,
            "createdAt" to (if (room.createdAt > 0L) room.createdAt else System.currentTimeMillis()),
            "hostName" to room.hostName,
            "hostAvatarIndex" to room.hostAvatarIndex,
            "hostAvatarUrl" to room.hostAvatarUrl,
            "hostFrameId" to room.hostFrameId.orEmpty(),
            "category" to room.category,
            "language" to room.language,
            "emoji" to room.emoji,
            "gradientIndex" to room.gradientIndex,
            "badge" to room.badge.orEmpty(),
            "seatCount" to room.seatCount.coerceIn(8, 20),
            "hasPassword" to room.hasPassword,
            "password" to room.password,
            "announcement" to room.announcement,
            "seatPermission" to room.seatPermission,
            "micPermission" to room.micPermission,
            "isPrivateRoom" to room.isPrivateRoom,
            "activeMusicTitle" to "",
            "activeMusicArtist" to "",
            "isMusicActive" to false,
            "musicStartedBy" to "",
            "musicStartedByUid" to "",
            "wallpaperUrl" to room.wallpaperUrl,
            "adminIds" to moderation.adminIds.map { if (it == RoomController.LOCAL_USER_ID) authUid else it }.distinct()
        )
        try {
            val payloadHash = stableMapHash(payload)
            if (getIntHashCached(lastRoomPayloadHashByRoom, "room_hash_$canonicalRoomId", canonicalRoomId, context) != payloadHash) {
                logWrite("saveRoom", "$COL_ROOMS/$canonicalRoomId")
                roomRef.set(payload, SetOptions.merge()).await()
                putIntHashCached(lastRoomPayloadHashByRoom, "room_hash_$canonicalRoomId", canonicalRoomId, payloadHash, context)
            }
            val prevMembers = getMemberSnapshotCached(context, canonicalRoomId)
            val nextMembers = prevMembers.toMutableMap()
            var membersChanged = false
            members.forEach { member ->
                val netId = if (member.userId == RoomController.LOCAL_USER_ID) authUid else member.userId
                val key = sanitizeKey(netId)
                val sig = "${member.name}|${member.username}|${member.uid}|${member.avatarIndex}|${member.avatarUrl}|${member.frameId.orEmpty()}|${member.role.name}"
                if (prevMembers[key] != sig) {
                    logWrite("saveRoom.member", "$COL_ROOMS/$canonicalRoomId/$SUB_MEMBERS/$key")
                    roomRef.collection(SUB_MEMBERS).document(key).set(
                        mapOf(
                            "userId" to netId,
                            "name" to member.name,
                            "username" to member.username,
                            "uid" to member.uid,
                            "avatarIndex" to member.avatarIndex,
                            "avatarUrl" to member.avatarUrl,
                            "frameId" to member.frameId.orEmpty(),
                            "role" to member.role.name
                        ),
                        SetOptions.merge()
                    ).await()
                    nextMembers[key] = sig
                    membersChanged = true
                }
            }
            if (membersChanged || (prevMembers.isEmpty() && nextMembers.isNotEmpty())) {
                saveMemberSnapshotCached(context, canonicalRoomId, nextMembers)
            }
        } catch (_: Exception) {
        }
    }

    suspend fun fetchMyOwnedRoom(context: Context): LiveRoom? {
        val fs = getFirestore(context) ?: return null
        val authUid = currentAuthUid()
        if (authUid.isBlank()) return null
        return try {
            val snap = fs.collection(COL_ROOMS)
                .whereEqualTo("ownerUid", authUid)
                .get()
                .await()
            val doc = snap.documents.firstOrNull() ?: return null
            parseRoomDocument(doc, emptyMap(), authUid)
        } catch (_: Exception) {
            null
        }
    }

    suspend fun setRoomLiveState(
        context: Context,
        roomId: String,
        isLive: Boolean,
        listenerCount: String
    ) {
        val fs = getFirestore(context) ?: return
        val count = if (isLive) (listenerCount.toIntOrNull() ?: 1) else 0
        val targetState = isLive to count
        if (lastRoomLiveStateByRoom[roomId] == targetState) return
        try {
            logWrite("setRoomLiveState", "$COL_ROOMS/$roomId")
            fs.collection(COL_ROOMS).document(roomId).update(
                mapOf(
                    "isLive" to isLive,
                    "liveAudienceCount" to count
                )
            ).await()
            lastRoomLiveStateByRoom[roomId] = targetState
            lastRoomPayloadHashByRoom.remove(roomId)
        } catch (_: Exception) {
        }
    }

    suspend fun updateRoomAudienceCount(context: Context, roomId: String, liveAudienceCount: Int) {
        val fs = getFirestore(context) ?: return
        val clamped = liveAudienceCount.coerceAtLeast(0)
        val prev = lastRoomLiveStateByRoom[roomId]
        if (prev != null && prev.second == clamped) return
        logWrite("updateRoomAudienceCount", "$COL_ROOMS/$roomId")
        runCatching {
            fs.collection(COL_ROOMS).document(roomId).update(
                mapOf("liveAudienceCount" to clamped)
            ).await()
            lastRoomLiveStateByRoom[roomId] = (prev?.first ?: true) to clamped
        }
    }

    suspend fun clearLiveSessionData(context: Context, roomId: String) {
        val fs = getFirestore(context) ?: return
        val authUid = currentAuthUid()
        val roomRef = fs.collection(COL_ROOMS).document(roomId)
        val roomSnap = runCatching { roomRef.get().await() }.getOrNull()
        val ownerUid = roomSnap?.getString("ownerUid").orEmpty()
        val isOwner = authUid.isNotBlank() && ownerUid == authUid

        if (isOwner) {
            // Room owner cleanup: mark OFF and batch-delete transient session docs without per-doc awaits.
            logWrite("clearLiveSessionData.owner", "$COL_ROOMS/$roomId")
            runCatching {
                roomRef.update(
                    mapOf(
                        "isLive" to false,
                        "liveAudienceCount" to 0,
                        "activeMusicTitle" to "",
                        "activeMusicArtist" to "",
                        "isMusicActive" to false,
                        "musicStartedBy" to "",
                        "musicStartedByUid" to ""
                    )
                ).await()
                lastRoomLiveStateByRoom[roomId] = false to 0
                lastRoomPayloadHashByRoom.remove(roomId)
            }
            listOf(SUB_SEATS, SUB_AUDIENCE, SUB_KICKS).forEach { sub ->
                val docs = runCatching { roomRef.collection(sub).get().await().documents }
                    .getOrDefault(emptyList())
                if (docs.isNotEmpty()) {
                    docs.chunked(450).forEach { chunk ->
                        logWrite("clearLiveSessionData.batch", "$COL_ROOMS/$roomId/$sub (${chunk.size})")
                        val batch = fs.batch()
                        chunk.forEach { d -> batch.delete(d.reference) }
                        runCatching { batch.commit().await() }
                    }
                }
            }
            runCatching {
                val db = getDatabase(context) ?: return@runCatching
                db.reference.child(RTDB_PRESENCE).child(roomId).removeValue().await()
            }
        } else if (authUid.isNotBlank()) {
            // Non-owner: only delete our own audience/seat presence docs; never scan subcollections.
            logWrite("clearLiveSessionData.guest", "$COL_ROOMS/$roomId/$SUB_AUDIENCE/$authUid")
            runCatching { roomRef.collection(SUB_AUDIENCE).document(authUid).delete().await() }
            val mySeats = runCatching {
                roomRef.collection(SUB_SEATS).whereEqualTo("occupantUid", authUid).get().await().documents
            }.getOrDefault(emptyList())
            mySeats.forEach { seatDoc ->
                logWrite("clearLiveSessionData.guestSeat", seatDoc.reference.path)
                runCatching {
                    seatDoc.reference.update(
                        mapOf(
                            "occupantUid" to null,
                            "isMicOn" to false,
                            "isMutedByMod" to false,
                            "activeEmojiUrl" to null,
                            "activeEmojiType" to null,
                            "activeEmojiAt" to 0L
                        )
                    ).await()
                }
            }
            runCatching {
                val db = getDatabase(context) ?: return@runCatching
                db.reference.child(RTDB_PRESENCE).child(roomId).child(sanitizeKey(authUid)).removeValue().await()
            }
        }
    }

    suspend fun saveRoomMembersAndModeration(
        context: Context,
        roomId: String,
        ownerId: String,
        members: List<RoomParticipant>,
        moderation: RoomModerationState
    ) {
        val fs = getFirestore(context) ?: return
        val authUid = currentAuthUid()
        if (authUid.isBlank()) return
        val roomRef = fs.collection(COL_ROOMS).document(roomId)
        try {
            val translatedAdmins = moderation.adminIds.map {
                if (it == RoomController.LOCAL_USER_ID) authUid else it
            }.distinct()
            val modHash = (translatedAdmins.sorted() to members.size.coerceAtLeast(1)).hashCode()
            if (lastModerationHashByRoom[roomId] != modHash) {
                logWrite("saveRoomMembersAndModeration", "$COL_ROOMS/$roomId")
                // Only owner can update room doc adminIds/memberCount per rules
                runCatching {
                    roomRef.update(
                        mapOf(
                            "adminIds" to translatedAdmins,
                            "memberCount" to members.size.coerceAtLeast(1)
                        )
                    ).await()
                    lastModerationHashByRoom[roomId] = modHash
                }
            }

            val prevMembers = getMemberSnapshotCached(context, roomId)
            val nextMembers = prevMembers.toMutableMap()
            var membersChanged = false
            members.forEach { member ->
                val netId = if (member.userId == RoomController.LOCAL_USER_ID) authUid else member.userId
                val key = sanitizeKey(netId)
                val sig = "${member.name}|${member.username}|${member.uid}|${member.avatarIndex}|${member.avatarUrl}|${member.frameId.orEmpty()}|${member.role.name}"
                if (key == authUid || moderation.adminIds.contains(RoomController.LOCAL_USER_ID)) {
                    if (prevMembers[key] != sig) {
                        logWrite("saveRoomMembersAndModeration.member", "$COL_ROOMS/$roomId/$SUB_MEMBERS/$key")
                        runCatching {
                            roomRef.collection(SUB_MEMBERS).document(key).set(
                                mapOf(
                                    "userId" to netId,
                                    "name" to member.name,
                                    "username" to member.username,
                                    "uid" to member.uid,
                                    "avatarIndex" to member.avatarIndex,
                                    "avatarUrl" to member.avatarUrl,
                                    "frameId" to member.frameId.orEmpty(),
                                    "role" to member.role.name
                                ),
                                SetOptions.merge()
                            ).await()
                            nextMembers[key] = sig
                            membersChanged = true
                        }
                    }
                }
            }
            if (membersChanged) {
                saveMemberSnapshotCached(context, roomId, nextMembers)
            }

            val desiredBlockedIds = moderation.blockedUsers.map {
                if (it.userId == RoomController.LOCAL_USER_ID) authUid else it.userId
            }.toSet()
            if (lastBlockedIdsByRoom[roomId] != desiredBlockedIds) {
                val existingBlocked = roomRef.collection(SUB_BLOCKED).get().await()
                existingBlocked.documents.forEach { doc ->
                    if (!desiredBlockedIds.contains(doc.id)) {
                        logWrite("saveRoomMembersAndModeration.unblock", "$COL_ROOMS/$roomId/$SUB_BLOCKED/${doc.id}")
                        runCatching { doc.reference.delete().await() }
                    }
                }
                moderation.blockedUsers.forEach { p ->
                    val netId = if (p.userId == RoomController.LOCAL_USER_ID) authUid else p.userId
                    val key = sanitizeKey(netId)
                    logWrite("saveRoomMembersAndModeration.block", "$COL_ROOMS/$roomId/$SUB_BLOCKED/$key")
                    runCatching {
                        roomRef.collection(SUB_BLOCKED).document(key).set(
                            mapOf(
                                "userId" to netId,
                                "name" to p.name,
                                "uid" to p.uid,
                                "avatarIndex" to p.avatarIndex,
                                "avatarUrl" to p.avatarUrl
                            )
                        ).await()
                    }
                }
                lastBlockedIdsByRoom[roomId] = desiredBlockedIds
            }
        } catch (_: Exception) {
        }
    }

    suspend fun setRoomMusicState(
        context: Context,
        roomId: String,
        title: String,
        artist: String,
        isPlaying: Boolean,
        startedBy: String,
        startedByUid: String = ""
    ) {
        val fs = getFirestore(context) ?: return
        try {
            fs.collection(COL_ROOMS).document(roomId).update(
                mapOf(
                    "activeMusicTitle" to title,
                    "activeMusicArtist" to artist,
                    "isMusicActive" to isPlaying,
                    "musicStartedBy" to startedBy,
                    "musicStartedByUid" to startedByUid
                )
            ).await()
        } catch (_: Exception) {
        }
    }

    suspend fun setRoomWallpaper(
        context: Context,
        roomId: String,
        wallpaperUrl: String
    ) {
        val fs = getFirestore(context) ?: return
        try {
            fs.collection(COL_ROOMS).document(roomId).update(
                mapOf("wallpaperUrl" to wallpaperUrl)
            ).await()
        } catch (_: Exception) {
        }
    }

    suspend fun fetchSnapshot(
        context: Context,
        ownerUid: String,
        country: String = ""
    ): FirebaseRoomsSnapshot? {
        val fs = getFirestore(context) ?: return null
        val authUid = currentAuthUid()
        if (authUid.isBlank()) return null

        return try {
            val statsSnap = fs.collection(COL_ROOM_STATS).get().await()
            val statsMap = statsSnap.documents.associateBy { it.id }

            val userSnap = fs.collection(COL_USERS).document(authUid).get().await()
            var myRoomId = userSnap.getString("myRoomId").orEmpty()
            val effectiveCountry = country.ifBlank { userSnap.getString("country").orEmpty() }

            val roomsDocs = if (effectiveCountry.isNotBlank()) {
                fs.collection(COL_ROOMS).whereEqualTo("country", effectiveCountry).get().await().documents
            } else {
                fs.collection(COL_ROOMS).get().await().documents
            }

            val parsedRooms = roomsDocs.mapNotNull { doc ->
                parseRoomDocument(doc, statsMap, authUid)
            }
            if (myRoomId.isBlank()) {
                myRoomId = parsedRooms.firstOrNull { it.ownerId == RoomController.LOCAL_USER_ID }?.id.orEmpty()
            }

            val modMap = mutableMapOf<String, RoomModerationState>()
            for (r in parsedRooms) {
                val rDoc = roomsDocs.firstOrNull { it.id == r.id }
                @Suppress("UNCHECKED_CAST")
                val rawAdmins = (rDoc?.get("adminIds") as? List<String>).orEmpty()
                val adminIds = rawAdmins.map { fromNetworkParticipantId(it, authUid) }.toSet()
                modMap[r.id] = RoomModerationState(adminIds = adminIds)
            }

            QuotaGuard.recordSuccess()
            FirebaseRoomsSnapshot(
                myRoomId = myRoomId,
                rooms = parsedRooms,
                moderationMap = modMap
            )
        } catch (_: Exception) {
            null
        }
    }

    fun observeRooms(
        context: Context,
        country: String,
        onChanged: (List<LiveRoom>, Map<String, RoomModerationState>) -> Unit
    ): LeaderboardObserverHandle? {
        val fs = getFirestore(context) ?: return null
        val authUid = currentAuthUid()
        if (authUid.isBlank()) return null

        var latestRoomDocs = emptyList<com.google.firebase.firestore.DocumentSnapshot>()
        var latestStats = emptyMap<String, com.google.firebase.firestore.DocumentSnapshot>()

        fun emit() {
            val rooms = latestRoomDocs.mapNotNull { doc ->
                parseRoomDocument(doc, latestStats, authUid)
            }
            val modMap = latestRoomDocs.associate { doc ->
                @Suppress("UNCHECKED_CAST")
                val admins = (doc.get("adminIds") as? List<String>).orEmpty()
                    .map { fromNetworkParticipantId(it, authUid) }
                    .toSet()
                doc.id to RoomModerationState(adminIds = admins)
            }
            onChanged(rooms, modMap)
        }

        return try {
            // Single listener only, capped at 60 rooms. No separate roomStats listener:
            // it doubled reads on every gift/score update.
            val baseQuery = if (country.isNotBlank()) {
                fs.collection(COL_ROOMS).whereEqualTo("country", country)
            } else {
                fs.collection(COL_ROOMS)
            }
            logListener("ATTACH", "observeRooms", "$COL_ROOMS (country=${country.ifBlank { "ALL" }})")
            val regRooms = baseQuery.limit(60).addSnapshotListener { snap, _ ->
                if (snap != null) {
                    QuotaGuard.recordSuccess()
                    latestRoomDocs = snap.documents
                    emit()
                }
            }
            LeaderboardObserverHandle(listOf(regRooms))
        } catch (_: Exception) {
            null
        }
    }

    fun removeRoomsObserver(handle: LeaderboardObserverHandle?) {
        if (handle != null && handle.registrations.isNotEmpty()) {
            logListener("REMOVE", "removeRoomsObserver", "$COL_ROOMS (${handle.registrations.size} regs)")
        }
        handle?.registrations?.forEach { runCatching { it.remove() } }
    }

    private fun parseRoomDocument(
        doc: com.google.firebase.firestore.DocumentSnapshot,
        statsMap: Map<String, com.google.firebase.firestore.DocumentSnapshot>,
        currentAuthUid: String
    ): LiveRoom? {
        val id = doc.getString("roomId") ?: doc.id
        val name = doc.getString("name").orEmpty()
        if (name.isBlank()) return null

        val ownerGoogleUid = doc.getString("ownerUid").orEmpty()
        val ownerNumUid = (doc.getLong("ownerNumericUid") ?: START_USER_UID).toString()
        val isMine = currentAuthUid.isNotBlank() && ownerGoogleUid == currentAuthUid
        val resolvedOwnerId = if (isMine) RoomController.LOCAL_USER_ID else "owner_$ownerGoogleUid"
        val category = doc.getString("category").orEmpty().ifBlank { "Music" }
        val isLive = doc.getBoolean("isLive") ?: false
        val audienceCount = (doc.getLong("liveAudienceCount") ?: 0L).toInt()
        val memberCount = (doc.getLong("memberCount") ?: 0L).toInt()

        val statDoc = statsMap[id]
        val dayOk = statDoc?.getString("giftDayKey") == currentDayKey()
        val weekOk = statDoc?.getString("giftWeekKey") == currentWeekKey()
        val monthOk = statDoc?.getString("giftMonthKey") == currentMonthKey()

        return LiveRoom(
            id = id,
            name = name,
            hostName = doc.getString("hostName").orEmpty().ifBlank { "Aura Host" },
            category = category,
            listenerCount = if (isLive) audienceCount.coerceAtLeast(1).toString() else "0",
            emoji = doc.getString("emoji").orEmpty().ifBlank { RoomCatalog.emojiForCategory(category) },
            gradientIndex = (doc.getLong("gradientIndex") ?: 0L).toInt(),
            badge = doc.getString("badge")?.ifBlank { null },
            hostAvatarIndex = (doc.getLong("hostAvatarIndex") ?: 0L).toInt(),
            hostAvatarUrl = doc.getString("hostAvatarUrl").orEmpty(),
            isUserCreated = isMine,
            seatCount = (doc.getLong("seatCount") ?: 8L).toInt().coerceIn(8, 20),
            hasPassword = doc.getBoolean("hasPassword") ?: false,
            password = doc.getString("password").orEmpty(),
            isFull = false,
            uid = id,
            ownerId = resolvedOwnerId,
            ownerUid = ownerNumUid,
            country = doc.getString("country").orEmpty(),
            isLive = isLive,
            photoPath = doc.getString("photo")?.ifBlank { null },
            announcement = doc.getString("announcement").orEmpty(),
            language = doc.getString("language").orEmpty().ifBlank { "English" },
            seatPermission = doc.getString("seatPermission").orEmpty().ifBlank { "Everyone" },
            micPermission = doc.getString("micPermission").orEmpty().ifBlank { "Everyone" },
            isPrivateRoom = doc.getBoolean("isPrivateRoom") ?: false,
            hostFrameId = doc.getString("hostFrameId")?.ifBlank { null },
            activeMusicTitle = doc.getString("activeMusicTitle").orEmpty(),
            activeMusicArtist = doc.getString("activeMusicArtist").orEmpty(),
            isMusicActive = doc.getBoolean("isMusicActive") ?: false,
            musicStartedBy = doc.getString("musicStartedBy").orEmpty(),
            musicStartedByUid = doc.getString("musicStartedByUid").orEmpty(),
            wallpaperUrl = doc.getString("wallpaperUrl").orEmpty(),
            memberCount = memberCount,
            createdAt = doc.getLong("createdAt") ?: 0L,
            giftScoreTotal = statDoc?.getLong("giftScoreTotal") ?: 0L,
            giftScoreToday = if (dayOk) (statDoc?.getLong("giftScoreToday") ?: 0L) else 0L,
            giftScoreWeek = if (weekOk) (statDoc?.getLong("giftScoreWeek") ?: 0L) else 0L,
            giftScoreMonth = if (monthOk) (statDoc?.getLong("giftScoreMonth") ?: 0L) else 0L,
            isBlocked = doc.getBoolean("isBlocked") ?: false,
            hiddenFromRanking = (doc.getBoolean("hiddenFromRanking") ?: false) ||
                (statDoc?.getBoolean("hiddenFromRanking") ?: false)
        )
    }

    suspend fun searchUsersInFirestore(
        context: Context,
        query: String,
        myCountry: String
    ): List<DiscoverUser> {
        val fs = getFirestore(context) ?: return emptyList()
        val clean = query.trim()
        if (clean.isBlank()) return emptyList()
        return try {
            val baseQuery = if (myCountry.isNotBlank()) {
                fs.collection(COL_USERS).whereEqualTo("country", myCountry).get().await()
            } else {
                fs.collection(COL_USERS).get().await()
            }
            val numericQuery = clean.toLongOrNull()
            baseQuery.documents.mapNotNull { doc ->
                val uid = doc.getLong("uid") ?: return@mapNotNull null
                val name = doc.getString("name").orEmpty()
                val matches = (numericQuery != null && uid == numericQuery) ||
                    name.contains(clean, ignoreCase = true)
                if (!matches) return@mapNotNull null
                DiscoverUser(
                    id = doc.getString("googleUid") ?: doc.id,
                    name = name.ifBlank { "Aura User" },
                    bio = "UID: $uid • Lv.${(doc.getLong("level") ?: 1L).toInt()}",
                    uid = uid.toString(),
                    category = doc.getString("country").orEmpty(),
                    followersCount = (doc.getLong("followersCount") ?: 0L).toInt(),
                    followingCount = 0,
                    avatarIndex = 0,
                    isTrending = false,
                    isOnline = true,
                    avatarUrl = doc.getString("photo").orEmpty(),
                    equippedFrameId = doc.getString("equippedFrameId")?.ifBlank { null }
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun searchRoomInFirestore(
        context: Context,
        query: String,
        myCountry: String
    ): Pair<LiveRoom?, String?> {
        val fs = getFirestore(context) ?: return null to null
        val authUid = currentAuthUid()
        val clean = query.trim()
        if (clean.isBlank()) return null to null
        return try {
            // 1. Direct lookup by exact Room ID (100000, 100001...)
            val exactDoc = fs.collection(COL_ROOMS).document(clean).get().await()
            if (exactDoc.exists()) {
                val room = parseRoomDocument(exactDoc, emptyMap(), authUid)
                return when {
                    room == null -> null to null
                    myCountry.isNotBlank() && !room.country.equals(myCountry, ignoreCase = true) ->
                        null to "country_mismatch"
                    else -> room to null
                }
            }
            // 2. Fallback name match in user's country
            val q = if (myCountry.isNotBlank()) {
                fs.collection(COL_ROOMS).whereEqualTo("country", myCountry).get().await()
            } else {
                fs.collection(COL_ROOMS).get().await()
            }
            val match = q.documents.mapNotNull { parseRoomDocument(it, emptyMap(), authUid) }
                .firstOrNull {
                    it.uid == clean || it.name.contains(clean, ignoreCase = true)
                }
            match to null
        } catch (_: Exception) {
            null to null
        }
    }

    suspend fun joinRoomPresence(
        context: Context,
        roomId: String,
        participant: RoomParticipant,
        networkId: String,
        entryEffectId: String?,
        vipLevel: Int
    ) {
        val fs = getFirestore(context) ?: return
        val roomRef = fs.collection(COL_ROOMS).document(roomId)
        try {
            logWrite("joinRoomPresence", "$COL_ROOMS/$roomId/$SUB_AUDIENCE/$networkId")
            roomRef.collection(SUB_AUDIENCE).document(networkId).set(
                mapOf(
                    "googleUid" to networkId,
                    "userId" to networkId,
                    "name" to participant.name,
                    "username" to participant.username,
                    "uid" to participant.uid,
                    "avatarIndex" to participant.avatarIndex,
                    "avatarUrl" to participant.avatarUrl,
                    "frameId" to participant.frameId.orEmpty(),
                    "bubbleId" to participant.bubbleId.orEmpty(),
                    "entryEffectId" to entryEffectId.orEmpty(),
                    "vipLevel" to vipLevel,
                    "wealthLevel" to participant.wealthLevel,
                    "cardSkinId" to participant.cardSkinId.orEmpty(),
                    "role" to participant.role.name,
                    "joinedAt" to System.currentTimeMillis(),
                    "lastSeenAt" to System.currentTimeMillis()
                )
            ).await()
        } catch (_: Exception) {
        }

        // Owner auto-seat on Seat 1 is written once by RoomController (or here without
        // an extra read when owner has no seat yet); no re-read of the whole room.
        if (participant.role == RoomRole.OWNER) {
            runCatching {
                writeSeatOccupant(
                    context = context,
                    roomId = roomId,
                    seatNumber = 1,
                    occupant = participant.copy(isMicOn = false, isMutedByMod = false),
                    networkUserId = networkId
                )
            }
        }

        // NOTE: No room/stats re-read + re-write here. That was a major quota loop.
        try {
            val db = getDatabase(context) ?: return
            val ref = db.reference.child(RTDB_PRESENCE).child(roomId).child(sanitizeKey(networkId))
            ref.setValue(
                mapOf(
                    "googleUid" to networkId,
                    "joinedAt" to System.currentTimeMillis()
                )
            ).await()
            ref.onDisconnect().removeValue()
        } catch (_: Exception) {
        }
    }

    suspend fun leaveRoomPresence(
        context: Context,
        roomId: String,
        networkId: String,
        seatedNumber: Int?
    ) {
        val fs = getFirestore(context)
        val roomRef = fs?.collection(COL_ROOMS)?.document(roomId)
        if (roomRef != null) {
            // Only delete our own known docs — no full audience/seat collection scans.
            logWrite("leaveRoomPresence.audience", "$COL_ROOMS/$roomId/$SUB_AUDIENCE/$networkId")
            runCatching { roomRef.collection(SUB_AUDIENCE).document(networkId).delete().await() }
            if (seatedNumber != null && seatedNumber > 0) {
                logWrite("leaveRoomPresence.seat", "$COL_ROOMS/$roomId/$SUB_SEATS/$seatedNumber")
                runCatching {
                    roomRef.collection(SUB_SEATS).document(seatedNumber.toString()).update(
                        mapOf(
                            "occupantUid" to null,
                            "isMicOn" to false,
                            "isMutedByMod" to false,
                            "activeEmojiUrl" to null,
                            "activeEmojiType" to null,
                            "activeEmojiAt" to 0L
                        )
                    ).await()
                }
            }
            // Room is marked OFF only by the room owner when they intentionally close it.
        }
        try {
            val db = getDatabase(context) ?: return
            val ref = db.reference.child(RTDB_PRESENCE).child(roomId).child(sanitizeKey(networkId))
            ref.removeValue().await()
        } catch (_: Exception) {
        }
    }

    /**
     * Atomic Firestore transaction to sit or move to [seatNumber].
     * Prevents two users from claiming the same seat simultaneously ("Seat bhar gayi").
     */
    suspend fun sitOnSeatTransaction(
        context: Context,
        roomId: String,
        seatNumber: Int,
        occupant: RoomParticipant,
        networkUserId: String,
        isOwnerOrAdmin: Boolean,
        previousSeatNumber: Int?
    ): SeatTransactionOutcome {
        val fs = getFirestore(context) ?: return SeatTransactionOutcome.Success
        val roomRef = fs.collection(COL_ROOMS).document(roomId)
        val targetSeatRef = roomRef.collection(SUB_SEATS).document(seatNumber.toString())
        val prevSeatRef = previousSeatNumber?.takeIf { it > 0 && it != seatNumber }
            ?.let { roomRef.collection(SUB_SEATS).document(it.toString()) }

        return try {
            logWrite("sitOnSeatTransaction", "$COL_ROOMS/$roomId/$SUB_SEATS/$seatNumber")
            fs.runTransaction { tx ->
                val targetSnap = tx.get(targetSeatRef)
                val existingOccupant = targetSnap.getString("occupantUid")
                if (!existingOccupant.isNullOrBlank() && existingOccupant != networkUserId) {
                    throw IllegalStateException("SEAT_FULL")
                }
                val isLocked = targetSnap.getBoolean("isLocked") ?: false
                if (isLocked && !isOwnerOrAdmin) {
                    throw IllegalStateException("SEAT_LOCKED")
                }

                if (prevSeatRef != null) {
                    val prevSnap = tx.get(prevSeatRef)
                    if (prevSnap.exists() && prevSnap.getString("occupantUid") == networkUserId) {
                        tx.update(
                            prevSeatRef,
                            mapOf(
                                "occupantUid" to null,
                                "isMicOn" to false,
                                "isMutedByMod" to false,
                                "activeEmojiUrl" to null,
                                "activeEmojiType" to null,
                                "activeEmojiAt" to 0L
                            )
                        )
                    }
                }

                tx.set(
                    targetSeatRef,
                    mapOf(
                        "seatNumber" to seatNumber,
                        "occupantUid" to networkUserId,
                        "occupantNumericUid" to occupant.uid,
                        "occupantName" to occupant.name,
                        "occupantUsername" to occupant.username,
                        "occupantPhoto" to occupant.avatarUrl,
                        "occupantAvatarIndex" to occupant.avatarIndex,
                        "occupantFrameId" to occupant.frameId.orEmpty(),
                        "occupantBubbleId" to occupant.bubbleId.orEmpty(),
                        "occupantRole" to occupant.role.name,
                        "isMicOn" to occupant.isMicOn,
                        "isMutedByMod" to occupant.isMutedByMod,
                        "activeEmojiUrl" to occupant.activeEmojiUrl,
                        "activeEmojiType" to occupant.activeEmojiType,
                        "activeEmojiAt" to occupant.activeEmojiAt,
                        "isLocked" to false,
                        "lastSeenAt" to System.currentTimeMillis(),
                        "updatedAt" to System.currentTimeMillis()
                    ),
                    SetOptions.merge()
                )
            }.await()
            QuotaGuard.recordSuccess()
            SeatTransactionOutcome.Success
        } catch (e: Exception) {
            when {
                e.message == "SEAT_FULL" -> SeatTransactionOutcome.SeatFull
                e.message == "SEAT_LOCKED" -> SeatTransactionOutcome.SeatLocked
                e is FirebaseFirestoreException && e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                    SeatTransactionOutcome.Failed("Permission denied")
                e is FirebaseFirestoreException ->
                    SeatTransactionOutcome.Failed("${e.code.name}: ${e.message ?: "Could not take seat"}")
                else -> SeatTransactionOutcome.Failed(e.message ?: "Could not take seat")
            }
        }
    }

    suspend fun writeSeatOccupant(
        context: Context,
        roomId: String,
        seatNumber: Int,
        occupant: RoomParticipant,
        networkUserId: String
    ) {
        val fs = getFirestore(context) ?: return
        val seatKey = "$roomId#$seatNumber"
        val payloadHash = listOf(
            networkUserId, occupant.uid, occupant.name, occupant.username,
            occupant.avatarUrl, occupant.avatarIndex, occupant.frameId.orEmpty(),
            occupant.bubbleId.orEmpty(), occupant.role.name, occupant.isMicOn,
            occupant.isMutedByMod, occupant.vipLevel, occupant.wealthLevel, occupant.cardSkinId.orEmpty()
        ).hashCode()
        if (lastSeatWriteByKey[seatKey] == payloadHash) return
        val seatRef = fs.collection(COL_ROOMS).document(roomId)
            .collection(SUB_SEATS).document(seatNumber.toString())
        try {
            logWrite("writeSeatOccupant", "$COL_ROOMS/$roomId/$SUB_SEATS/$seatNumber")
            seatRef.set(
                mapOf(
                    "seatNumber" to seatNumber,
                    "occupantUid" to networkUserId,
                    "occupantNumericUid" to occupant.uid,
                    "occupantName" to occupant.name,
                    "occupantUsername" to occupant.username,
                    "occupantPhoto" to occupant.avatarUrl,
                    "occupantAvatarIndex" to occupant.avatarIndex,
                    "occupantFrameId" to occupant.frameId.orEmpty(),
                    "occupantBubbleId" to occupant.bubbleId.orEmpty(),
                    "occupantRole" to occupant.role.name,
                    "occupantVipLevel" to occupant.vipLevel,
                    "occupantWealthLevel" to occupant.wealthLevel,
                    "occupantCardSkinId" to occupant.cardSkinId.orEmpty(),
                    "isMicOn" to occupant.isMicOn,
                    "isMutedByMod" to occupant.isMutedByMod,
                    "activeEmojiUrl" to occupant.activeEmojiUrl,
                    "activeEmojiType" to occupant.activeEmojiType,
                    "activeEmojiAt" to occupant.activeEmojiAt,
                    "lastSeenAt" to System.currentTimeMillis(),
                    "updatedAt" to System.currentTimeMillis()
                ),
                SetOptions.merge()
            ).await()
            lastSeatWriteByKey[seatKey] = payloadHash
        } catch (_: Exception) {
        }
    }

    suspend fun clearSeatOccupant(
        context: Context,
        roomId: String,
        seatNumber: Int
    ) {
        val fs = getFirestore(context) ?: return
        lastSeatWriteByKey.remove("$roomId#$seatNumber")
        logWrite("clearSeatOccupant", "$COL_ROOMS/$roomId/$SUB_SEATS/$seatNumber")
        try {
            fs.collection(COL_ROOMS).document(roomId)
                .collection(SUB_SEATS).document(seatNumber.toString())
                .set(
                    mapOf(
                        "seatNumber" to seatNumber,
                        "occupantUid" to null,
                        "isMicOn" to false,
                        "isMutedByMod" to false,
                        "activeEmojiUrl" to null,
                        "activeEmojiType" to null,
                        "activeEmojiAt" to 0L
                    ),
                    SetOptions.merge()
                ).await()
        } catch (_: Exception) {
        }
    }

    /** Heartbeat: keeps this user's audience/seat docs fresh while the app is alive. */
    suspend fun touchRoomPresence(
        context: Context,
        roomId: String,
        networkId: String,
        seatedNumber: Int?
    ) {
        val fs = getFirestore(context) ?: return
        val now = System.currentTimeMillis()
        val roomRef = fs.collection(COL_ROOMS).document(roomId)
        logWrite("touchRoomPresence", "$COL_ROOMS/$roomId/$SUB_AUDIENCE/$networkId")
        runCatching {
            roomRef.collection(SUB_AUDIENCE).document(networkId)
                .update(mapOf("lastSeenAt" to now)).await()
        }
        if (seatedNumber != null && seatedNumber > 0) {
            runCatching {
                roomRef.collection(SUB_SEATS).document(seatedNumber.toString())
                    .update(mapOf("lastSeenAt" to now)).await()
            }
        }
    }

    /** Broadcasts one room-entry event so every participant can play the new user's entry once. */
    suspend fun pushEntryEvent(context: Context, event: RoomEntryEvent) {
        val fs = getFirestore(context) ?: return
        val authUid = currentAuthUid()
        if (authUid.isBlank() || event.roomId.isBlank()) return
        try {
            logWrite("pushEntryEvent", "$COL_ROOMS/${event.roomId}/$SUB_ENTRY_EVENTS/${sanitizeKey(event.id)}")
            fs.collection(COL_ROOMS).document(event.roomId)
                .collection(SUB_ENTRY_EVENTS).document(sanitizeKey(event.id))
                .set(
                    mapOf(
                        "id" to event.id,
                        "senderGoogleUid" to authUid,
                        "userId" to event.userId,
                        "userName" to event.userName,
                        "username" to event.username,
                        "numericUid" to event.numericUid,
                        "avatarUrl" to event.avatarUrl,
                        "avatarIndex" to event.avatarIndex,
                        "frameId" to event.frameId.orEmpty(),
                        "giftPattiUrl" to event.giftPattiUrl.orEmpty(),
                        "entryUrl" to event.entryUrl.orEmpty(),
                        "entryMediaType" to event.entryMediaType.orEmpty(),
                        "level" to event.level,
                        "createdAt" to (event.createdAt.takeIf { it > 0L } ?: System.currentTimeMillis())
                    )
                ).await()
            android.util.Log.d(
                "AuraEntryEvent",
                "Pushed entry event: room=${event.roomId}, uid=${event.numericUid}, " +
                    "name=${event.userName}, entryUrl=${event.entryUrl}, type=${event.entryMediaType}, time=${event.createdAt}"
            )
        } catch (e: Exception) {
            android.util.Log.e("AuraEntryEvent", "Failed to push entry event", e)
        }
    }

    /** Plays an animated emoji on the occupant's profile; every phone in the room sees it once. */
    suspend fun writeSeatEmoji(
        context: Context,
        roomId: String,
        seatNumber: Int,
        emojiUrl: String,
        emojiType: String,
        playedAt: Long
    ) {
        val fs = getFirestore(context) ?: return
        logWrite("writeSeatEmoji", "$COL_ROOMS/$roomId/$SUB_SEATS/$seatNumber")
        runCatching {
            fs.collection(COL_ROOMS).document(roomId)
                .collection(SUB_SEATS).document(seatNumber.toString())
                .update(
                    mapOf(
                        "activeEmojiUrl" to emojiUrl,
                        "activeEmojiType" to emojiType,
                        "activeEmojiAt" to playedAt
                    )
                ).await()
        }
    }

    suspend fun updateSeatLock(
        context: Context,
        roomId: String,
        seatNumber: Int,
        locked: Boolean
    ) {
        val fs = getFirestore(context) ?: return
        try {
            logWrite("updateSeatLock", "$COL_ROOMS/$roomId/$SUB_SEATS/$seatNumber")
            fs.collection(COL_ROOMS).document(roomId)
                .collection(SUB_SEATS).document(seatNumber.toString())
                .set(
                    mapOf(
                        "seatNumber" to seatNumber,
                        "isLocked" to locked
                    ),
                    SetOptions.merge()
                ).await()
        } catch (_: Exception) {
        }
    }

    suspend fun updateAllSeatLocks(
        context: Context,
        roomId: String,
        seatNumbers: List<Int>,
        locked: Boolean
    ) {
        val fs = getFirestore(context) ?: return
        val seatsCol = fs.collection(COL_ROOMS).document(roomId).collection(SUB_SEATS)
        try {
            logWrite("updateAllSeatLocks", "$COL_ROOMS/$roomId/$SUB_SEATS (${seatNumbers.size})")
            val batch = fs.batch()
            seatNumbers.forEach { num ->
                batch.set(
                    seatsCol.document(num.toString()),
                    mapOf("seatNumber" to num, "isLocked" to locked),
                    SetOptions.merge()
                )
            }
            batch.commit().await()
        } catch (_: Exception) {
        }
    }

    suspend fun muteAllSeatsRemote(
        context: Context,
        roomId: String,
        seatNumbersToMute: List<Int>
    ) {
        val fs = getFirestore(context) ?: return
        val seatsCol = fs.collection(COL_ROOMS).document(roomId).collection(SUB_SEATS)
        try {
            logWrite("muteAllSeatsRemote", "$COL_ROOMS/$roomId/$SUB_SEATS (${seatNumbersToMute.size})")
            val batch = fs.batch()
            seatNumbersToMute.forEach { num ->
                batch.update(
                    seatsCol.document(num.toString()),
                    mapOf(
                        "isMicOn" to false,
                        "isMutedByMod" to true,
                        "updatedAt" to System.currentTimeMillis()
                    )
                )
            }
            batch.commit().await()
        } catch (_: Exception) {
        }
    }

    suspend fun pushRoomChatMessage(
        context: Context,
        roomId: String,
        senderNetworkId: String,
        senderNumericUid: String,
        senderPhotoUrl: String,
        message: RoomChatMessage
    ) {
        val fs = getFirestore(context) ?: return
        val key = sanitizeKey(message.id)
        try {
            logWrite("pushRoomChatMessage", "$COL_ROOMS/$roomId/$SUB_CHAT/$key")
            fs.collection(COL_ROOMS).document(roomId)
                .collection(SUB_CHAT).document(key)
                .set(
                    mapOf(
                        "id" to message.id,
                        "senderGoogleUid" to senderNetworkId,
                        "senderUid" to senderNumericUid,
                        "senderName" to message.senderName,
                        "senderPhoto" to senderPhotoUrl,
                        "text" to message.text,
                        "isSystem" to message.isSystem,
                        "giftIconUrl" to message.giftIconUrl.orEmpty(),
                        "giftFallbackEmoji" to message.giftFallbackEmoji.orEmpty(),
                        "giftPrefixText" to message.giftPrefixText.orEmpty(),
                        "giftSuffixText" to message.giftSuffixText.orEmpty(),
                        "bubbleId" to message.bubbleId.orEmpty(),
                        "timestamp" to System.currentTimeMillis()
                    )
                ).await()
        } catch (_: Exception) {
        }
    }

    /** Persists one gift announcement so every participant (seated + audience) plays the patti exactly once. */
    suspend fun pushGiftBanner(
        context: Context,
        banner: RoomGiftBannerEvent
    ) {
        val fs = getFirestore(context) ?: return
        val authUid = currentAuthUid()
        if (authUid.isBlank()) return
        try {
            logWrite("pushGiftBanner", "$COL_ROOMS/${banner.roomId}/$SUB_GIFT_BANNERS/${sanitizeKey(banner.id)}")
            fs.collection(COL_ROOMS).document(banner.roomId)
                .collection(SUB_GIFT_BANNERS).document(sanitizeKey(banner.id))
                .set(
                    mapOf(
                        "id" to banner.id,
                        "senderGoogleUid" to authUid,
                        "senderName" to banner.senderName,
                        "senderUsername" to banner.senderUsername,
                        "senderPhoto" to banner.senderPhotoUrl,
                        "senderAvatarIndex" to banner.senderAvatarIndex,
                        "senderFrameId" to banner.senderFrameId.orEmpty(),
                        "senderVipLevel" to banner.senderVipLevel,
                        "senderWealthLevel" to banner.senderWealthLevel,
                        "giftName" to banner.giftName,
                        "giftEmoji" to banner.giftEmoji,
                        "giftIconUrl" to banner.giftIconUrl.orEmpty(),
                        "recipientName" to banner.recipientName,
                        "count" to banner.count,
                        "giftPattiUrl" to banner.giftPattiUrl.orEmpty(),
                        "createdAt" to System.currentTimeMillis(),
                        "updatedAt" to System.currentTimeMillis()
                    ),
                    SetOptions.merge()
                ).await()
        } catch (_: Exception) {
        }
    }

    suspend fun clearRoomChatRemote(context: Context, roomId: String) {
        val fs = getFirestore(context) ?: return
        val roomRef = fs.collection(COL_ROOMS).document(roomId)
        try {
            val chatDocs = roomRef.collection(SUB_CHAT).get().await()
            logWrite("clearRoomChatRemote", "$COL_ROOMS/$roomId/$SUB_CHAT (${chatDocs.size()})")
            val batch = fs.batch()
            chatDocs.documents.forEach { batch.delete(it.reference) }
            batch.commit().await()
            logWrite("clearRoomChatRemote.ts", "$COL_ROOMS/$roomId")
            runCatching { roomRef.update(mapOf("chatClearedAt" to System.currentTimeMillis())).await() }
        } catch (_: Exception) {
        }
    }

    suspend fun kickUserRemote(
        context: Context,
        roomId: String,
        targetNetworkId: String,
        seatNumber: Int?
    ) {
        val fs = getFirestore(context) ?: return
        val roomRef = fs.collection(COL_ROOMS).document(roomId)
        try {
            logWrite("kickUserRemote", "$COL_ROOMS/$roomId/$SUB_KICKS/${sanitizeKey(targetNetworkId)}")
            roomRef.collection(SUB_KICKS).document(sanitizeKey(targetNetworkId))
                .set(mapOf("kickedAt" to System.currentTimeMillis())).await()
            runCatching { roomRef.collection(SUB_AUDIENCE).document(targetNetworkId).delete().await() }
            if (seatNumber != null && seatNumber > 0) {
                runCatching {
                    roomRef.collection(SUB_SEATS).document(seatNumber.toString())
                        .update(
                            mapOf(
                                "occupantUid" to null,
                                "isMicOn" to false,
                                "isMutedByMod" to false,
                                "activeEmojiUrl" to null,
                                "activeEmojiType" to null,
                                "activeEmojiAt" to 0L
                            )
                        )
                        .await()
                }
            }
        } catch (_: Exception) {
        }
    }

    fun observeLiveRoomSession(
        context: Context,
        roomId: String,
        localNetworkId: String,
        onChanged: (LiveRoomRealtimeSnapshot) -> Unit
    ): LiveRoomObserverHandle? {
        val fs = getFirestore(context) ?: return null
        val roomRef = fs.collection(COL_ROOMS).document(roomId)
        val authUid = currentAuthUid()

        var isLive = true
        var isBlocked = false
        var seatCount = 8
        var chatClearedAt = 0L
        var adminIds = emptySet<String>()
        var presenceList = emptyList<RoomPresenceParticipant>()
        var seatOccupants = emptyMap<Int, RoomParticipant>()
        var seatLocks = emptyMap<Int, Boolean>()
        var messages = emptyList<RoomChatMessage>()
        var blockedUsers = emptyList<RoomParticipant>()
        var kickedTimestamps = emptyMap<String, Long>()
        var giftBanners = emptyList<RoomGiftBannerEvent>()
        var entryEvents = emptyList<RoomEntryEvent>()

        fun emit() {
            // Audience & seat documents in Firestore are the single source of truth.
            // A 2-minute heartbeat grace keeps brief network blips / backgrounding from
            // ejecting anyone, while truly dead clients eventually disappear.
            val now = System.currentTimeMillis()
            fun isFresh(lastSeen: Long): Boolean = lastSeen <= 0L || now - lastSeen < PRESENCE_STALE_MS
            val freshPresence = presenceList.filter {
                it.participant.userId == localNetworkId || isFresh(it.lastSeenAt)
            }
            val freshSeats = seatOccupants.filterValues {
                it.userId == localNetworkId || isFresh(it.lastSeenAt)
            }
            onChanged(
                LiveRoomRealtimeSnapshot(
                    roomId = roomId,
                    isLive = isLive,
                    seatCount = seatCount,
                    presence = freshPresence,
                    seatOccupants = freshSeats,
                    seatLocks = seatLocks,
                    messages = messages,
                    adminIds = adminIds,
                    blockedUsers = blockedUsers,
                    kickedTimestamps = kickedTimestamps,
                    chatClearedAt = chatClearedAt,
                    giftBanners = giftBanners,
                    entryEvents = entryEvents,
                    isBlocked = isBlocked
                )
            )
        }

        // No periodic timer re-emit: it re-ran the whole room snapshot every 30s
        // even when nothing changed. Listeners themselves drive emit().
        var emitActive = true
        val emitHandler = Handler(Looper.getMainLooper())
        val emitRunnable = Runnable { }

        val regs = mutableListOf<ListenerRegistration>()
        val observerScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            logListener("ATTACH", "observeLiveRoomSession", "$COL_ROOMS/$roomId (+seats)")
            regs += roomRef.addSnapshotListener { snap, _ ->
                if (snap != null && snap.exists()) {
                    isLive = snap.getBoolean("isLive") ?: true
                    isBlocked = snap.getBoolean("isBlocked") ?: false
                    seatCount = (snap.getLong("seatCount") ?: 8L).toInt().coerceIn(8, 20)
                    chatClearedAt = snap.getLong("chatClearedAt") ?: 0L
                    @Suppress("UNCHECKED_CAST")
                    adminIds = (snap.get("adminIds") as? List<String>).orEmpty().toSet()
                    emit()
                }
            }

            observerScope.launch {
                runCatching {
                    val snap = roomRef.collection(SUB_AUDIENCE).limit(50).get().await()
                    if (!isActive) return@runCatching
                    presenceList = snap.documents.mapNotNull { d ->
                        val rawUid = d.getString("googleUid") ?: d.getString("userId") ?: d.id
                        val roleStr = d.getString("role").orEmpty()
                        val role = RoomRole.entries.firstOrNull { it.name == roleStr } ?: RoomRole.MEMBER
                        val displayName = d.getString("name").orEmpty().ifBlank { "User" }
                        val p = RoomParticipant(
                            userId = rawUid,
                            name = displayName,
                            username = d.getString("username").orEmpty()
                                .ifBlank { deriveUsername("", displayName, d.getString("uid").orEmpty()) },
                            uid = d.getString("uid").orEmpty(),
                            avatarIndex = (d.getLong("avatarIndex") ?: 0L).toInt(),
                            avatarUrl = d.getString("avatarUrl").orEmpty(),
                            frameId = d.getString("frameId")?.ifBlank { null },
                            bubbleId = d.getString("bubbleId")?.ifBlank { null },
                            role = role,
                            isMicOn = false,
                            vipLevel = (d.getLong("vipLevel") ?: 0L).toInt(),
                            cardSkinId = d.getString("cardSkinId"),
                            wealthLevel = (d.getLong("wealthLevel") ?: 0L).toInt().coerceIn(0, 200)
                        )
                        RoomPresenceParticipant(
                            participant = p,
                            entryEffectId = d.getString("entryEffectId")?.ifBlank { null },
                            vipLevel = (d.getLong("vipLevel") ?: 0L).toInt(),
                            wealthLevel = (d.getLong("wealthLevel") ?: 0L).toInt().coerceIn(0, 200),
                            joinedAt = d.getLong("joinedAt") ?: 0L,
                            lastSeenAt = d.getLong("lastSeenAt") ?: 0L
                        )
                    }
                    if (isActive) emit()
                }
            }

            regs += roomRef.collection(SUB_SEATS).addSnapshotListener { snap, _ ->
                if (snap != null) {
                    val occMap = mutableMapOf<Int, RoomParticipant>()
                    val lockMap = mutableMapOf<Int, Boolean>()
                    for (d in snap.documents) {
                        val seatNum = (d.getLong("seatNumber")?.toInt()) ?: d.id.toIntOrNull() ?: continue
                        if (d.getBoolean("isLocked") == true) {
                            lockMap[seatNum] = true
                        }
                        val occUid = d.getString("occupantUid")
                        if (!occUid.isNullOrBlank()) {
                            val roleStr = d.getString("occupantRole").orEmpty()
                            val role = RoomRole.entries.firstOrNull { it.name == roleStr } ?: RoomRole.MEMBER
                            val occName = d.getString("occupantName").orEmpty().ifBlank { "User" }
                            val occNumericUid = d.getString("occupantNumericUid").orEmpty()
                            occMap[seatNum] = RoomParticipant(
                                userId = occUid,
                                name = occName,
                                username = d.getString("occupantUsername").orEmpty()
                                    .ifBlank { deriveUsername("", occName, occNumericUid) },
                                uid = occNumericUid,
                                avatarIndex = (d.getLong("occupantAvatarIndex") ?: 0L).toInt(),
                                avatarUrl = d.getString("occupantPhoto").orEmpty(),
                                frameId = d.getString("occupantFrameId")?.ifBlank { null },
                                bubbleId = d.getString("occupantBubbleId")?.ifBlank { null },
                                role = role,
                                isMicOn = d.getBoolean("isMicOn") ?: false,
                                isMutedByMod = d.getBoolean("isMutedByMod") ?: false,
                                activeEmojiUrl = d.getString("activeEmojiUrl")?.ifBlank { null },
                                activeEmojiType = d.getString("activeEmojiType")?.ifBlank { null },
                                activeEmojiAt = d.getLong("activeEmojiAt") ?: 0L,
                                lastSeenAt = d.getLong("lastSeenAt") ?: 0L,
                                vipLevel = (d.getLong("occupantVipLevel") ?: 0L).toInt(),
                                cardSkinId = d.getString("occupantCardSkinId"),
                                wealthLevel = (d.getLong("occupantWealthLevel") ?: 0L).toInt().coerceIn(0, 200)
                            )
                        }
                    }
                    seatOccupants = occMap
                    seatLocks = lockMap
                    emit()
                }
            }

            // Room chat is strictly live/ephemeral via Agora Signaling; do not attach a Firestore chat listener.

            // Blocked/kicks: one-shot read at join (not live listeners). Kick still
            // forces the victim out locally via their own chat/system notice.
            observerScope.launch {
                runCatching {
                    val blockedDocs = roomRef.collection(SUB_BLOCKED).get().await().documents
                    if (!isActive) return@runCatching
                    blockedUsers = blockedDocs.map { b ->
                        RoomParticipant(
                            userId = b.getString("userId") ?: b.id,
                            name = b.getString("name").orEmpty().ifBlank { "User" },
                            uid = b.getString("uid").orEmpty(),
                            avatarIndex = (b.getLong("avatarIndex") ?: 0L).toInt(),
                            avatarUrl = b.getString("avatarUrl").orEmpty(),
                            role = RoomRole.MEMBER
                        )
                    }
                    val kickDocs = roomRef.collection(SUB_KICKS).get().await().documents
                    if (!isActive) return@runCatching
                    kickedTimestamps = kickDocs.associate { d ->
                        d.id to (d.getLong("kickedAt") ?: 0L)
                    }
                    if (isActive) emit()
                }
            }

            // Gift banners and entry events are delivered through Agora Signaling, not Firestore.

            return LiveRoomObserverHandle(roomId, regs, null, emitHandler, emitRunnable, observerScope)
        } catch (_: Exception) {
            observerScope.cancel()
            emitHandler.removeCallbacks(emitRunnable)
            regs.forEach { runCatching { it.remove() } }
            return null
        }
    }

    fun removeLiveRoomObserver(context: Context, handle: LiveRoomObserverHandle?) {
        if (handle == null) return
        logListener("REMOVE", "removeLiveRoomObserver", "$COL_ROOMS/${handle.roomId} (${handle.registrations.size} regs)")
        handle.observerScope?.cancel()
        handle.emitHandler?.removeCallbacks(handle.emitRunnable)
        handle.registrations.forEach { runCatching { it.remove() } }
        val rtdbListener = handle.rtdbPresenceListener ?: return
        val db = getDatabase(context) ?: return
        runCatching {
            db.reference.child(RTDB_PRESENCE).child(handle.roomId).removeEventListener(rtdbListener)
        }
    }

    private suspend fun incrementPeriodDoc(
        fs: FirebaseFirestore,
        docRef: com.google.firebase.firestore.DocumentReference,
        baseFields: Map<String, Any>,
        totalField: String,
        todayField: String,
        weekField: String,
        monthField: String,
        dayKeyField: String,
        weekKeyField: String,
        monthKeyField: String,
        delta: Long
    ) {
        if (delta <= 0L) return
        val dayKey = currentDayKey()
        val weekKey = currentWeekKey()
        val monthKey = currentMonthKey()
        runCatching {
            logWrite("incrementPeriodDoc", docRef.path)
            fs.runTransaction { tx ->
                val snap = tx.get(docRef)
                val data = (snap.data ?: emptyMap()).toMutableMap()
                data.putAll(baseFields)
                fun readL(k: String): Long = (data[k] as? Number)?.toLong() ?: 0L

                val oldTotal = readL(totalField)
                val oldToday = if (data[dayKeyField] == dayKey) readL(todayField) else 0L
                val oldWeek = if (data[weekKeyField] == weekKey) readL(weekField) else 0L
                val oldMonth = if (data[monthKeyField] == monthKey) readL(monthField) else 0L

                data[totalField] = oldTotal + delta
                data[todayField] = oldToday + delta
                data[weekField] = oldWeek + delta
                data[monthField] = oldMonth + delta
                data[dayKeyField] = dayKey
                data[weekKeyField] = weekKey
                data[monthKeyField] = monthKey
                tx.set(docRef, data)
            }.await()
        }
    }

    suspend fun recordGiftRankingStats(
        context: Context,
        roomId: String?,
        senderUid: String,
        senderName: String,
        senderAvatarUrl: String,
        senderFrameId: String?,
        senderLevel: Int,
        senderWealthXp: Long,
        senderCountry: String,
        recipientNetworkIds: List<String>,
        totalDiamonds: Long,
        perRecipientDiamonds: Long
    ) {
        if (totalDiamonds <= 0L) return
        val fs = getFirestore(context) ?: return
        val authUid = currentAuthUid()
        if (authUid.isBlank()) return

        val senderRef = fs.collection(COL_RANK_STATS).document(authUid)
        val senderMeta = mapOf<String, Any>(
            "userId" to authUid,
            "uid" to senderUid,
            "name" to senderName.trim().ifBlank { "Aura User" },
            "photo" to senderAvatarUrl.trim(),
            "equippedFrameId" to senderFrameId.orEmpty(),
            "level" to senderLevel.coerceAtLeast(1),
            "wealthXp" to senderWealthXp,
            "country" to senderCountry
        )
        incrementPeriodDoc(
            fs = fs,
            docRef = senderRef,
            baseFields = senderMeta,
            totalField = "giftTotal",
            todayField = "giftToday",
            weekField = "giftWeek",
            monthField = "giftMonth",
            dayKeyField = "giftDayKey",
            weekKeyField = "giftWeekKey",
            monthKeyField = "giftMonthKey",
            delta = totalDiamonds
        )
        incrementPeriodDoc(
            fs = fs,
            docRef = senderRef,
            baseFields = senderMeta,
            totalField = "wealthTotal",
            todayField = "wealthToday",
            weekField = "wealthWeek",
            monthField = "wealthMonth",
            dayKeyField = "wealthDayKey",
            weekKeyField = "wealthWeekKey",
            monthKeyField = "wealthMonthKey",
            delta = totalDiamonds
        )

        if (!roomId.isNullOrBlank()) {
            incrementPeriodDoc(
                fs = fs,
                docRef = fs.collection(COL_ROOM_STATS).document(roomId),
                baseFields = mapOf("roomId" to roomId, "country" to senderCountry),
                totalField = "giftScoreTotal",
                todayField = "giftScoreToday",
                weekField = "giftScoreWeek",
                monthField = "giftScoreMonth",
                dayKeyField = "giftDayKey",
                weekKeyField = "giftWeekKey",
                monthKeyField = "giftMonthKey",
                delta = totalDiamonds
            )
        }

        if (perRecipientDiamonds > 0L) {
            recipientNetworkIds.distinct().forEach { rawId ->
                val targetId = if (rawId == RoomController.LOCAL_USER_ID) authUid else sanitizeKey(rawId)
                if (targetId.isNotBlank()) {
                    incrementPeriodDoc(
                        fs = fs,
                        docRef = fs.collection(COL_RANK_STATS).document(targetId),
                        baseFields = mapOf("userId" to targetId, "country" to senderCountry),
                        totalField = "hostTotal",
                        todayField = "hostToday",
                        weekField = "hostWeek",
                        monthField = "hostMonth",
                        dayKeyField = "hostDayKey",
                        weekKeyField = "hostWeekKey",
                        monthKeyField = "hostMonthKey",
                        delta = perRecipientDiamonds
                    )
                }
            }
        }
    }

    suspend fun syncFamilyStats(
        context: Context,
        familyName: String,
        leaderProfile: UserProfile,
        memberCount: Int,
        pointsTotal: Long,
        pointsDelta: Long = 0L
    ) {
        val fs = getFirestore(context) ?: return
        val cleanName = familyName.trim()
        if (cleanName.isBlank()) return
        val key = sanitizeKey(cleanName.lowercase())
        val famRef = fs.collection(COL_FAMILIES).document(key)
        val meta = mapOf<String, Any>(
            "id" to key,
            "name" to cleanName,
            "country" to leaderProfile.country.ifBlank { "India" },
            "leaderUid" to leaderProfile.uid,
            "leaderName" to leaderProfile.name.ifBlank { "Leader" },
            "leaderAvatarUrl" to leaderProfile.avatarUrl,
            "leaderFrameId" to leaderProfile.equippedFrameId.orEmpty(),
            "memberCount" to memberCount.coerceAtLeast(1)
        )
        if (pointsDelta > 0L) {
            incrementPeriodDoc(
                fs = fs,
                docRef = famRef,
                baseFields = meta,
                totalField = "pointsTotal",
                todayField = "pointsToday",
                weekField = "pointsWeek",
                monthField = "pointsMonth",
                dayKeyField = "pointsDayKey",
                weekKeyField = "pointsWeekKey",
                monthKeyField = "pointsMonthKey",
                delta = pointsDelta
            )
        } else {
            logWrite("syncFamilyStats", "$COL_FAMILIES/$key")
            runCatching { famRef.set(meta + ("pointsTotal" to pointsTotal), SetOptions.merge()).await() }
        }
    }

    fun observeLeaderboardData(
        context: Context,
        country: String,
        onRoomStatsLoaded: (Map<String, FirebaseRoomStatRecord>) -> Unit = {},
        onChanged: (users: List<FirebaseUserRankRecord>, families: List<FirebaseFamilyRankRecord>) -> Unit
    ): LeaderboardObserverHandle? {
        val fs = getFirestore(context) ?: return null

        val usersQuery = if (country.isNotBlank()) {
            fs.collection(COL_RANK_STATS).whereEqualTo("country", country).limit(100)
        } else {
            fs.collection(COL_RANK_STATS).limit(100)
        }
        val famQuery = if (country.isNotBlank()) {
            fs.collection(COL_FAMILIES).whereEqualTo("country", country).limit(50)
        } else {
            fs.collection(COL_FAMILIES).limit(50)
        }
        val roomStatsQuery = if (country.isNotBlank()) {
            fs.collection(COL_ROOM_STATS).whereEqualTo("country", country).limit(60)
        } else {
            fs.collection(COL_ROOM_STATS).limit(60)
        }

        // One-shot load (no live listeners): ranking / discover / profile open par hi read hota hai.
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dayKey = currentDayKey()
                val weekKey = currentWeekKey()
                val monthKey = currentMonthKey()
                val usersSnap = usersQuery.get().await()
                val famsSnap = famQuery.get().await()
                val roomStatsSnap = runCatching { roomStatsQuery.get().await() }.getOrNull()
                val users = usersSnap.documents.mapNotNull { d ->
                    val uid = (d.getString("uid") ?: d.getLong("uid")?.toString()).orEmpty()
                    val name = d.getString("name").orEmpty()
                    if (uid.isBlank() && name.isBlank()) return@mapNotNull null
                    FirebaseUserRankRecord(
                        userId = d.getString("userId") ?: d.id,
                        uid = uid,
                        name = name.ifBlank { "Aura User" },
                        avatarUrl = d.getString("photo").orEmpty(),
                        country = d.getString("country").orEmpty(),
                        equippedFrameId = d.getString("equippedFrameId")?.ifBlank { null },
                        level = (d.getLong("level") ?: 1L).toInt().coerceAtLeast(1),
                        wealthXp = d.getLong("wealthXp") ?: 0L,
                        wealthToday = if (d.getString("wealthDayKey") == dayKey) (d.getLong("wealthToday") ?: 0L) else 0L,
                        wealthWeek = if (d.getString("wealthWeekKey") == weekKey) (d.getLong("wealthWeek") ?: 0L) else 0L,
                        wealthMonth = if (d.getString("wealthMonthKey") == monthKey) (d.getLong("wealthMonth") ?: 0L) else 0L,
                        giftToday = if (d.getString("giftDayKey") == dayKey) (d.getLong("giftToday") ?: 0L) else 0L,
                        giftWeek = if (d.getString("giftWeekKey") == weekKey) (d.getLong("giftWeek") ?: 0L) else 0L,
                        giftMonth = if (d.getString("giftMonthKey") == monthKey) (d.getLong("giftMonth") ?: 0L) else 0L,
                        giftTotal = d.getLong("giftTotal") ?: 0L,
                        hostToday = if (d.getString("hostDayKey") == dayKey) (d.getLong("hostToday") ?: 0L) else 0L,
                        hostWeek = if (d.getString("hostWeekKey") == weekKey) (d.getLong("hostWeek") ?: 0L) else 0L,
                        hostMonth = if (d.getString("hostMonthKey") == monthKey) (d.getLong("hostMonth") ?: 0L) else 0L,
                        hostTotal = d.getLong("hostTotal") ?: 0L,
                        followersCount = (d.getLong("followersCount") ?: 0L).toInt(),
                        hiddenFromRanking = d.getBoolean("hiddenFromRanking") ?: false
                    )
                }
                val families = famsSnap.documents.mapNotNull { d ->
                    val name = d.getString("name").orEmpty()
                    if (name.isBlank()) return@mapNotNull null
                    FirebaseFamilyRankRecord(
                        id = d.getString("id") ?: d.id,
                        name = name,
                        country = d.getString("country").orEmpty(),
                        leaderUid = d.getString("leaderUid").orEmpty(),
                        leaderName = d.getString("leaderName").orEmpty().ifBlank { "Leader" },
                        leaderAvatarUrl = d.getString("leaderAvatarUrl").orEmpty(),
                        leaderFrameId = d.getString("leaderFrameId")?.ifBlank { null },
                        memberCount = (d.getLong("memberCount") ?: 1L).toInt().coerceAtLeast(1),
                        pointsTotal = d.getLong("pointsTotal") ?: 0L,
                        pointsToday = if (d.getString("pointsDayKey") == dayKey) (d.getLong("pointsToday") ?: 0L) else 0L,
                        pointsWeek = if (d.getString("pointsWeekKey") == weekKey) (d.getLong("pointsWeek") ?: 0L) else 0L,
                        pointsMonth = if (d.getString("pointsMonthKey") == monthKey) (d.getLong("pointsMonth") ?: 0L) else 0L,
                        hiddenFromRanking = d.getBoolean("hiddenFromRanking") ?: false,
                        isBlocked = d.getBoolean("isBlocked") ?: false
                    )
                }
                val roomStats = roomStatsSnap?.documents?.mapNotNull { d ->
                    val rid = d.getString("roomId").orEmpty().ifBlank { d.id }
                    if (rid.isBlank()) return@mapNotNull null
                    rid to FirebaseRoomStatRecord(
                        roomId = rid,
                        country = d.getString("country").orEmpty(),
                        giftScoreTotal = d.getLong("giftScoreTotal") ?: 0L,
                        giftScoreToday = if (d.getString("giftDayKey") == dayKey) (d.getLong("giftScoreToday") ?: 0L) else 0L,
                        giftScoreWeek = if (d.getString("giftWeekKey") == weekKey) (d.getLong("giftScoreWeek") ?: 0L) else 0L,
                        giftScoreMonth = if (d.getString("giftMonthKey") == monthKey) (d.getLong("giftScoreMonth") ?: 0L) else 0L,
                        hiddenFromRanking = d.getBoolean("hiddenFromRanking") ?: false
                    )
                }?.toMap().orEmpty()
                if (roomStats.isNotEmpty()) {
                    onRoomStatsLoaded(roomStats)
                }
                onChanged(users, families)
            } catch (_: Exception) {
            }
        }
        return LeaderboardObserverHandle(emptyList())
    }

    fun removeLeaderboardObserver(handle: LeaderboardObserverHandle?) {
        handle?.registrations?.forEach { runCatching { it.remove() } }
    }

    private fun parseAdminDateTimeMs(dateStr: String, timeStr: String, defaultTime: String): Long {
        val cleanDate = dateStr.trim()
        if (cleanDate.isBlank()) return 0L
        val cleanTime = timeStr.trim().ifBlank { defaultTime }
        return try {
            java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.US)
                .parse("$cleanDate $cleanTime")?.time ?: 0L
        } catch (_: Exception) {
            0L
        }
    }

    suspend fun fetchAdminBanners(context: Context): List<AdminBannerRecord> {
        val fs = getFirestore(context) ?: return emptyList()
        if (currentAuthUid().isBlank()) return emptyList()
        return try {
            val nowMs = System.currentTimeMillis()
            val snap = fs.collection(COL_BANNERS).get().await()
            snap.documents.mapNotNull { d ->
                val isActive = d.getBoolean("isActive") ?: true
                val photoUrl = d.getString("photoUrl").orEmpty().trim()
                    .ifBlank { d.getString("imageUrl").orEmpty().trim() }
                if (!isActive || photoUrl.isBlank()) return@mapNotNull null

                val durationType = d.getString("durationType").orEmpty().trim().lowercase()
                    .ifBlank { "unlimited" }
                val startDate = d.getString("startDate").orEmpty().trim()
                val startTime = d.getString("startTime").orEmpty().trim()
                val endDate = d.getString("endDate").orEmpty().trim()
                val endTime = d.getString("endTime").orEmpty().trim()
                val durationDays = (d.getLong("durationDays") ?: 0L).toInt()
                val rawStartAtMs = d.getLong("startAtMs") ?: 0L
                val rawEndAtMs = d.getLong("endAtMs") ?: 0L

                if (durationType == "limited") {
                    val effectiveStartMs = if (rawStartAtMs > 0L) {
                        rawStartAtMs
                    } else {
                        parseAdminDateTimeMs(startDate, startTime, "00:00")
                    }
                    val effectiveEndMs = when {
                        rawEndAtMs > 0L -> rawEndAtMs
                        endDate.isNotBlank() -> {
                            val baseEnd = parseAdminDateTimeMs(endDate, endTime, "23:59")
                            if (baseEnd > 0L && endTime.isBlank()) baseEnd + 59_999L else baseEnd
                        }
                        effectiveStartMs > 0L && durationDays > 0 ->
                            effectiveStartMs + durationDays.toLong() * 86_400_000L
                        else -> 0L
                    }
                    if (effectiveStartMs > 0L && nowMs < effectiveStartMs) return@mapNotNull null
                    if (effectiveEndMs > 0L && nowMs > effectiveEndMs) return@mapNotNull null
                }

                AdminBannerRecord(
                    id = d.id,
                    title = d.getString("title").orEmpty(),
                    photoUrl = photoUrl,
                    clickAction = d.getString("clickAction").orEmpty().ifBlank { "none" },
                    clickValue = d.getString("clickValue").orEmpty().trim()
                        .ifBlank { d.getString("link").orEmpty().trim() },
                    orderNumber = (d.getLong("orderNumber") ?: d.getLong("sortOrder") ?: 999L).toInt(),
                    isActive = true,
                    durationType = durationType,
                    startDate = startDate,
                    startTime = startTime,
                    endDate = endDate,
                    endTime = endTime,
                    durationDays = durationDays,
                    startAtMs = rawStartAtMs,
                    endAtMs = rawEndAtMs,
                    country = d.getString("country").orEmpty().trim()
                )
            }.sortedBy { it.orderNumber }
        } catch (e: Exception) {
            Log.w("AuraBannerNotice", "fetchAdminBanners failed: ${e.message}")
            emptyList()
        }
    }

    suspend fun fetchAdminNotices(context: Context): List<AdminNoticeRecord> {
        val fs = getFirestore(context) ?: return emptyList()
        if (currentAuthUid().isBlank()) return emptyList()
        return try {
            val today = currentDayKey()
            val snap = fs.collection(COL_NOTICES).get().await()
            snap.documents.mapNotNull { d ->
                val isActive = d.getBoolean("isActive") ?: true
                val message = d.getString("message").orEmpty().trim()
                if (!isActive || message.isBlank()) return@mapNotNull null
                val start = d.getString("startDate").orEmpty().trim()
                val end = d.getString("endDate").orEmpty().trim()
                if (start.isNotBlank() && today < start) return@mapNotNull null
                if (end.isNotBlank() && today > end) return@mapNotNull null
                val ts = (d.get("createdAtMs") as? Number)?.toLong() ?: 0L
                ts to AdminNoticeRecord(
                    id = d.id,
                    title = d.getString("title").orEmpty().trim(),
                    message = message,
                    showTo = d.getString("showTo").orEmpty().ifBlank { "all" },
                    showWhere = d.getString("showWhere").orEmpty().ifBlank { "home" },
                    startDate = start,
                    endDate = end,
                    isActive = true
                )
            }.sortedByDescending { it.first }.map { it.second }
        } catch (e: Exception) {
            Log.w("AuraBannerNotice", "fetchAdminNotices failed: ${e.message}")
            emptyList()
        }
    }

    suspend fun fetchAdminShopItems(
        context: Context,
        forceRefresh: Boolean = false
    ): List<AdminShopItemRecord> {
        val fs = getFirestore(context) ?: return emptyList()
        val authUid = currentAuthUid()
        if (authUid.isBlank()) return emptyList()
        if (!forceRefresh && cachedShopAuthUid == authUid && cachedAdminShopItemsList != null) {
            return cachedAdminShopItemsList.orEmpty()
        }
        return try {
            val snap = fs.collection(COL_SHOP_ITEMS).get().await()
            val list = snap.documents.mapNotNull { d ->
                val name = d.getString("name").orEmpty().trim()
                val previewUrl = d.getString("previewUrl").orEmpty().trim()
                    .ifBlank { d.getString("imageUrl").orEmpty().trim() }
                val fileUrl = d.getString("fileUrl").orEmpty().trim().ifBlank { previewUrl }
                if (name.isBlank() || fileUrl.isBlank()) return@mapNotNull null
                val visibleInShop = d.getBoolean("visibleInShop")
                    ?: d.getBoolean("isVisible")
                    ?: true
                AdminShopItemRecord(
                    id = d.id,
                    category = d.getString("category").orEmpty().trim().lowercase(),
                    name = name,
                    price = (d.getLong("price") ?: 0L).toInt().coerceAtLeast(0),
                    priceType = d.getString("priceType").orEmpty().ifBlank { "coins" }.lowercase(),
                    validityDays = (d.getLong("validityDays") ?: 0L).toInt().coerceAtLeast(0),
                    fileUrl = fileUrl,
                    previewUrl = previewUrl,
                    visibleInShop = visibleInShop,
                    isActive = d.getBoolean("isActive") ?: true,
                    giftType = d.getString("giftType").orEmpty().ifBlank { "normal" }.lowercase(),
                    animationFormat = d.getString("animationFormat").orEmpty().ifBlank { "svga" }.lowercase(),
                    fullScreen = d.getBoolean("fullScreen") ?: false,
                    frameLevel = d.getString("frameLevel").orEmpty().ifBlank { "normal" }.lowercase()
                )
            }
            cachedShopAuthUid = authUid
            cachedAdminShopItemsList = list
            list
        } catch (e: Exception) {
            Log.w("AuraShop", "fetchAdminShopItems failed: ${e.message}")
            emptyList()
        }
    }

    /**
     * Atomically buys a Shop item in ONE Firestore transaction:
     * 1) Deducts Coins from users/{authUid}.
     * 2) Adds item's Firestore doc ID to backpackItemIds + ownedShopItems (with expiresAt only when validityDays > 0).
     * 3) Creates a "Shop Kharid" entry in coinHistory.
     */
    suspend fun purchaseAdminShopItem(
        context: Context,
        item: AdminShopItemRecord,
        ownerUid: String,
        ownerName: String
    ): Result<ShopPurchaseOutcome> {
        val fs = getFirestore(context) ?: return Result.failure(IllegalStateException("Firestore unavailable"))
        val authUid = currentAuthUid()
        if (authUid.isBlank()) return Result.failure(IllegalStateException("Not signed in"))
        val price = item.price.coerceAtLeast(0)
        if (price <= 0) return Result.failure(IllegalArgumentException("Invalid item price"))

        val userRef = fs.collection(COL_USERS).document(authUid)
        val historyRef = fs.collection(COL_COIN_HISTORY).document()
        val nowMs = System.currentTimeMillis()
        val dateFmt = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH)
        val dateTimeFmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ENGLISH)
        val isPerm = item.validityDays <= 0
        val expiresAtMs = if (isPerm) 0L else nowMs + item.validityDays.toLong() * 86_400_000L
        val expiresAtFormatted = if (isPerm) "" else dateFmt.format(Date(expiresAtMs))

        val itemMeta = OwnedShopItemMeta(
            itemId = item.id,
            category = item.category,
            name = item.name,
            purchasedAtMs = nowMs,
            validityDays = item.validityDays,
            isPermanent = isPerm,
            expiresAtMs = expiresAtMs,
            expiresAtFormatted = expiresAtFormatted
        )

        return try {
            val newCoinBalance = fs.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                if (!userSnap.exists()) {
                    throw IllegalStateException("User account nahi mila")
                }
                if (userSnap.getBoolean("isBanned") == true) {
                    throw IllegalStateException("Account banned hai")
                }
                val currentCoins = userSnap.getLong("coin") ?: 0L
                if (currentCoins < price.toLong()) {
                    throw IllegalStateException("Coin kam hain")
                }

                val existingOwned = parseOwnedShopItemsMap(userSnap).toMutableMap()
                val already = existingOwned[item.id] ?: existingOwned["admin_${item.id}"]
                if (already != null && !already.isExpired(nowMs)) {
                    throw IllegalStateException("Ye item pehle se kharida hua hai")
                }

                val activeOwned = existingOwned.filterValues { !it.isExpired(nowMs) }.toMutableMap()
                val entryMap = mutableMapOf<String, Any>(
                    "itemId" to item.id,
                    "category" to item.category,
                    "name" to item.name,
                    "purchasedAt" to nowMs,
                    "validityDays" to item.validityDays,
                    "isPermanent" to isPerm
                )
                if (!isPerm) {
                    entryMap["expiresAt"] = expiresAtMs
                    entryMap["expiresAtFormatted"] = expiresAtFormatted
                }

                val nextOwnedPayload = mutableMapOf<String, Any>()
                activeOwned.forEach { (k, m) ->
                    val map = mutableMapOf<String, Any>(
                        "itemId" to m.itemId,
                        "category" to m.category,
                        "name" to m.name,
                        "purchasedAt" to m.purchasedAtMs,
                        "validityDays" to m.validityDays,
                        "isPermanent" to m.isPermanent
                    )
                    if (!m.isPermanent && m.expiresAtMs > 0L) {
                        map["expiresAt"] = m.expiresAtMs
                        map["expiresAtFormatted"] = m.expiresAtFormatted
                    }
                    nextOwnedPayload[k] = map
                }
                nextOwnedPayload[item.id] = entryMap

                val currentBackpack = readStringSet(userSnap, "backpackItemIds")
                    .filter { id -> existingOwned[id]?.isExpired(nowMs) != true }
                    .toMutableSet()
                currentBackpack.add(item.id)

                val resolvedUid = ownerUid.trim().ifBlank {
                    userSnap.getLong("uid")?.toString().orEmpty()
                }
                val resolvedName = ownerName.trim().ifBlank {
                    userSnap.getString("name").orEmpty().ifBlank { "Aura User" }
                }

                val nextCoins = (currentCoins - price.toLong()).coerceAtLeast(0L)
                tx.update(
                    userRef,
                    mapOf(
                        "coin" to nextCoins,
                        "backpackItemIds" to currentBackpack.sorted(),
                        "ownedShopItems" to nextOwnedPayload
                    )
                )

                val historyPayload = buildCoinHistoryPayload(
                    uid = resolvedUid,
                    authUid = authUid,
                    senderAuthUid = authUid,
                    userName = resolvedName,
                    type = "shop_buy",
                    amount = -price.toLong(),
                    currency = "coin",
                    itemName = item.name,
                    balanceAfter = nextCoins,
                    createdAtMs = nowMs,
                    actor = "Shop Kharid",
                    note = "Shop Kharid: ${item.name}"
                )
                tx.set(historyRef, historyPayload)
                nextCoins
            }.await()

            saveSyncedBackpackCached(context, authUid, getSyncedBackpackCached(context, authUid) + item.id)
            logWrite("purchaseAdminShopItem", "$COL_USERS+$COL_COIN_HISTORY")
            Result.success(ShopPurchaseOutcome(newCoins = newCoinBalance, itemMeta = itemMeta))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchAppSettingsConfig(context: Context): RemoteAppConfig? {
        val fs = getFirestore(context) ?: return null
        return try {
            val doc = fs.collection(COL_APP_SETTINGS)
                .document(DOC_APP_SETTINGS_CONFIG)
                .get()
                .await()
            if (!doc.exists()) return null

            fun numDouble(field: String, fallback: Double): Double {
                val raw = doc.get(field) ?: return fallback
                return when (raw) {
                    is Number -> raw.toDouble()
                    is String -> raw.toDoubleOrNull() ?: fallback
                    else -> fallback
                }
            }

            fun numInt(field: String, fallback: Int): Int {
                val raw = doc.get(field) ?: return fallback
                return when (raw) {
                    is Number -> raw.toInt()
                    is String -> raw.toIntOrNull() ?: fallback
                    else -> fallback
                }
            }

            fun flagBool(field: String, fallback: Boolean = false): Boolean {
                val raw = doc.get(field) ?: return fallback
                return when (raw) {
                    is Boolean -> raw
                    is String -> raw.trim().equals("true", true) || raw.trim().equals("yes", true)
                    else -> fallback
                }
            }

            val rate = numDouble("diamondToRupeeRate", AppSettings.DEFAULT_DIAMOND_TO_RUPEE_RATE)
                .takeIf { it > 0.0 } ?: AppSettings.DEFAULT_DIAMOND_TO_RUPEE_RATE
            val hostPct = numDouble("giftHostPercent", 0.0).coerceIn(0.0, 100.0)
            val agencyPct = numDouble("giftAgencyPercent", 0.0).coerceIn(0.0, 100.0)
            val coin99 = numInt("coinPrice99", 0).coerceAtLeast(0)
            val minWithdraw = numInt("minWithdrawDiamonds", AppSettings.DEFAULT_MIN_WITHDRAW_DIAMONDS)
                .coerceAtLeast(1)

            RemoteAppConfig(
                diamondToRupeeRate = rate,
                giftHostPercent = hostPct,
                giftAgencyPercent = agencyPct,
                coinPrice99 = coin99,
                minWithdrawDiamonds = minWithdraw,
                maintenanceMode = flagBool("maintenanceMode", false),
                maintenanceMessage = doc.getString("maintenanceMessage").orEmpty().trim(),
                minAppVersion = doc.getString("minAppVersion").orEmpty().trim(),
                forceUpdateMessage = doc.getString("forceUpdateMessage").orEmpty().trim(),
                playStoreLink = doc.getString("playStoreLink").orEmpty().trim()
            )
        } catch (_: Exception) {
            null
        }
    }

    suspend fun submitSalaryRequest(
        context: Context,
        uid: String,
        name: String,
        avatarUrl: String,
        country: String,
        paymentMethod: String,
        usdtNetwork: String = "",
        accountNumber: String,
        accountName: String,
        gmail: String,
        mobile: String,
        diamonds: Int,
        agencyName: String,
        agencyUid: String
    ): Result<SalarySubmitOutcome> {
        val fs = getFirestore(context) ?: return Result.failure(IllegalStateException("Firestore unavailable"))
        val authUid = currentAuthUid()
        if (authUid.isBlank()) return Result.failure(IllegalStateException("Not signed in"))

        val rate = AppSettings.config.diamondToRupeeRate.takeIf { it > 0.0 }
            ?: AppSettings.DEFAULT_DIAMOND_TO_RUPEE_RATE
        val minWithdraw = AppSettings.config.minWithdrawDiamonds.coerceAtLeast(1)
        if (diamonds < minWithdraw) {
            return Result.failure(IllegalArgumentException("Kam se kam $minWithdraw diamond chahiye"))
        }

        val cleanMethod = paymentMethod.trim()
        if (cleanMethod.isBlank()) {
            return Result.failure(IllegalArgumentException("Payment method chunein"))
        }
        val isUsdt = cleanMethod.equals("USDT", ignoreCase = true)
        val cleanUsdtNetwork = if (isUsdt) usdtNetwork.trim().uppercase(Locale.ENGLISH) else ""
        if (isUsdt && cleanUsdtNetwork !in setOf("TRC20", "BEP20")) {
            return Result.failure(IllegalArgumentException("USDT Network chunein (TRC20 / BEP20)"))
        }
        val cleanAccountNumber = accountNumber.trim()
        if (cleanAccountNumber.isBlank()) {
            return Result.failure(
                IllegalArgumentException(
                    if (isUsdt) "USDT Wallet Address khali nahi ho sakta" else "UPI ID ya account number khali nahi ho sakta"
                )
            )
        }
        val cleanAccountName = if (isUsdt) "" else accountName.trim()
        if (!isUsdt && cleanAccountName.isBlank()) {
            return Result.failure(IllegalArgumentException("Account par naam likhein"))
        }
        val cleanCountry = country.trim().ifBlank { "India" }
        val cleanGmail = gmail.trim()
        val cleanMobile = mobile.trim()
        val cleanName = name.trim().ifBlank { "Aura User" }
        val rupees = AppSettings.calculateSalaryRupees(diamonds)
        val nowMs = System.currentTimeMillis()
        val requestedAt = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ENGLISH).format(Date(nowMs))

        return try {
            val existingByAuth = fs.collection(COL_SALARY_REQUESTS)
                .whereEqualTo("authUid", authUid)
                .get()
                .await()
            val hasPendingAuth = existingByAuth.documents.any {
                it.getString("status").orEmpty().equals("pending", ignoreCase = true)
            }
            val hasPendingUid = if (!hasPendingAuth && uid.isNotBlank()) {
                runCatching {
                    fs.collection(COL_SALARY_REQUESTS)
                        .whereEqualTo("uid", uid)
                        .get()
                        .await()
                        .documents
                        .any { it.getString("status").orEmpty().equals("pending", ignoreCase = true) }
                }.getOrDefault(false)
            } else {
                false
            }
            if (hasPendingAuth || hasPendingUid) {
                return Result.failure(IllegalStateException("Pehli request abhi pending hai"))
            }

            val userRef = fs.collection(COL_USERS).document(authUid)
            val reqRef = fs.collection(COL_SALARY_REQUESTS).document()
            val salaryHistRef = fs.collection(COL_COIN_HISTORY).document()
            val payload = mapOf(
                "uid" to uid,
                "userName" to cleanName,
                "country" to cleanCountry,
                "diamonds" to diamonds,
                "rupees" to rupees,
                "rate" to rate,
                "paymentMethod" to cleanMethod,
                "usdtNetwork" to cleanUsdtNetwork,
                "accountNumber" to cleanAccountNumber,
                "accountName" to cleanAccountName,
                "mobile" to cleanMobile,
                "gmail" to cleanGmail,
                "status" to "pending",
                "createdAt" to nowMs,
                // Compatibility fields for rules & admin panel
                "authUid" to authUid,
                "name" to cleanName,
                "avatarUrl" to avatarUrl.trim(),
                "rupeesAmount" to rupees,
                "agencyName" to agencyName.trim(),
                "agencyUid" to agencyUid.trim(),
                "createdAtMs" to nowMs,
                "requestedAt" to requestedAt,
                "note" to ""
            )

            val remainingDiamonds = fs.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                if (!userSnap.exists()) {
                    throw IllegalStateException("User account nahi mila")
                }
                if (userSnap.getBoolean("isBanned") == true) {
                    throw IllegalStateException("Account banned hai")
                }
                val currentDiamonds = userSnap.getLong("diamond") ?: 0L
                if (currentDiamonds < diamonds.toLong()) {
                    throw IllegalStateException("Aapke paas itne diamond nahi hain")
                }
                val newBalance = (currentDiamonds - diamonds.toLong()).coerceAtLeast(0L)
                tx.update(userRef, "diamond", newBalance)
                tx.set(reqRef, payload)
                tx.set(
                    salaryHistRef,
                    buildCoinHistoryPayload(
                        uid = uid,
                        authUid = authUid,
                        senderAuthUid = authUid,
                        userName = cleanName,
                        type = "salary_withdraw",
                        amount = -diamonds.toLong(),
                        currency = "diamond",
                        balanceAfter = newBalance,
                        createdAtMs = nowMs,
                        actor = "Salary Withdraw",
                        note = "Salary request: $diamonds Diamond (₹${rupees.toInt()})"
                    )
                )
                newBalance.toInt()
            }.await()

            logWrite("submitSalaryRequest", "$COL_USERS+$COL_SALARY_REQUESTS")
            Result.success(SalarySubmitOutcome(rupees = rupees, newDiamonds = remainingDiamonds))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchMySalaryRequests(context: Context, uid: String): List<SalaryRequestRecord> {
        val fs = getFirestore(context) ?: return emptyList()
        val authUid = currentAuthUid()
        if (authUid.isBlank()) return emptyList()
        return try {
            val byAuth = fs.collection(COL_SALARY_REQUESTS)
                .whereEqualTo("authUid", authUid)
                .get()
                .await()
            val byUid = if (uid.isNotBlank()) {
                runCatching {
                    fs.collection(COL_SALARY_REQUESTS).whereEqualTo("uid", uid).get().await().documents
                }.getOrDefault(emptyList())
            } else {
                emptyList()
            }
            val fmt = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ENGLISH)
            (byAuth.documents + byUid)
                .distinctBy { it.id }
                .map { d ->
                    val ts = (d.get("createdAtMs") as? Number)?.toLong()
                        ?: (d.get("createdAt") as? Number)?.toLong()
                        ?: 0L
                    val reqAt = d.getString("requestedAt").orEmpty().ifBlank {
                        if (ts > 0L) fmt.format(Date(ts)) else "--"
                    }
                    val rupeesVal = (d.get("rupees") as? Number)?.toDouble()
                        ?: (d.get("rupeesAmount") as? Number)?.toDouble()
                        ?: 0.0
                    SalaryRequestRecord(
                        id = d.id,
                        uid = d.getString("uid").orEmpty(),
                        name = d.getString("userName").orEmpty().ifBlank { d.getString("name").orEmpty() },
                        country = d.getString("country").orEmpty(),
                        paymentMethod = d.getString("paymentMethod").orEmpty(),
                        usdtNetwork = d.getString("usdtNetwork").orEmpty(),
                        accountNumber = d.getString("accountNumber").orEmpty(),
                        accountName = d.getString("accountName").orEmpty(),
                        gmail = d.getString("gmail").orEmpty(),
                        mobile = d.getString("mobile").orEmpty(),
                        diamonds = (d.getLong("diamonds") ?: 0L).toInt(),
                        rupeesAmount = rupeesVal,
                        rate = (d.get("rate") as? Number)?.toDouble() ?: 0.0,
                        status = d.getString("status").orEmpty().ifBlank { "pending" }.lowercase(),
                        requestedAt = reqAt,
                        createdAtMs = ts,
                        note = d.getString("note").orEmpty()
                    )
                }
                .sortedByDescending { it.createdAtMs }
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun submitAdminReport(
        context: Context,
        reportedUid: String,
        reportedAuthUid: String = "",
        reportedName: String,
        reportedPhotoUrl: String,
        reporterUid: String,
        type: String,
        reason: String,
        detail: String = "",
        proofUrl: String = "",
        roomId: String = "",
        roomName: String = "",
        alsoBlockUser: Boolean = false
    ): ReportSubmitOutcome {
        val fs = getFirestore(context) ?: return ReportSubmitOutcome(
            status = ReportSubmitStatus.FAILED,
            message = "Report nahi gayi, dobara try karo"
        )
        val authUid = currentAuthUid()
        if (authUid.isBlank()) {
            return ReportSubmitOutcome(
                status = ReportSubmitStatus.FAILED,
                message = "Report nahi gayi, dobara try karo"
            )
        }

        val cleanReason = reason.trim()
        val cleanDetail = detail.trim()
        val cleanRoomId = roomId.trim()
        val cleanReporterUid = reporterUid.trim().ifBlank { authUid }

        return try {
            val lookupCandidate = reportedAuthUid.trim()
                .ifBlank { reportedUid.trim() }
                .removePrefix("uid_")
                .removePrefix("owner_")
                .trim()
            val resolvedIdentity = if (lookupCandidate.isNotBlank()) {
                resolveUserIdentity(context, lookupCandidate)
            } else {
                null
            }
            val finalReportedAuthUid = resolvedIdentity?.authUid?.takeIf { it.isNotBlank() }
                ?: reportedAuthUid.trim()
                    .removePrefix("owner_")
                    .takeIf { it.isNotBlank() && !it.startsWith("uid_") }
                    .orEmpty()
            val finalReportedUid = resolvedIdentity?.uid?.takeIf { it.isNotBlank() }
                ?: reportedUid.trim().removePrefix("uid_").removePrefix("owner_").ifBlank { finalReportedAuthUid }
            val finalReportedName = reportedName.trim()
                .ifBlank { resolvedIdentity?.name.orEmpty() }
                .ifBlank { "User" }
            val finalReportedPhoto = reportedPhotoUrl.trim()
                .ifBlank { resolvedIdentity?.avatarUrl.orEmpty() }

            if (finalReportedUid.isBlank() ||
                (finalReportedAuthUid.isNotBlank() && finalReportedAuthUid == authUid) ||
                (finalReportedUid == cleanReporterUid)
            ) {
                return ReportSubmitOutcome(
                    status = ReportSubmitStatus.FAILED,
                    message = "Report nahi gayi, dobara try karo"
                )
            }

            // Enforce per-day 3-report limit from this reporter against the same reportedUid.
            val nowMs = System.currentTimeMillis()
            val cal = Calendar.getInstance().apply {
                timeInMillis = nowMs
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val startOfTodayMs = cal.timeInMillis
            val todayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMs))

            val myPastReports = fs.collection(COL_REPORTS)
                .whereEqualTo("reporterAuthUid", authUid)
                .get()
                .await()

            val todayCountForTarget = myPastReports.documents.count { doc ->
                val sameTarget = doc.getString("reportedUid") == finalReportedUid ||
                    (finalReportedAuthUid.isNotBlank() && doc.getString("reportedAuthUid") == finalReportedAuthUid)
                if (!sameTarget) {
                    false
                } else {
                    val docDay = doc.getString("dayKey").orEmpty()
                    val docMs = doc.getLong("createdAtMs") ?: 0L
                    (docDay.isNotBlank() && docDay == todayKey) || docMs >= startOfTodayMs
                }
            }

            val blockedEntry = if (alsoBlockUser) {
                setUserBlockedRemote(
                    context = context,
                    targetUid = finalReportedAuthUid.ifBlank { finalReportedUid },
                    blocked = true,
                    targetNumericUid = finalReportedUid,
                    targetName = finalReportedName,
                    targetAvatarUrl = finalReportedPhoto
                )
            } else {
                null
            }

            if (todayCountForTarget >= 3) {
                return ReportSubmitOutcome(
                    status = ReportSubmitStatus.DAILY_LIMIT_REACHED,
                    message = "Aap is user ki report pehle hi bhej chuke hain",
                    blockedUser = blockedEntry
                )
            }

            val createdAt = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ENGLISH).format(Date(nowMs))
            val payload = hashMapOf<String, Any>(
                "reporterUid" to cleanReporterUid,
                "reportedUid" to finalReportedUid,
                "roomId" to cleanRoomId,
                "reason" to cleanReason,
                "detail" to cleanDetail,
                "status" to "pending",
                "createdAt" to createdAt,
                // Internal metadata for Firestore rules & admin filters (never shown to reported user)
                "createdAtMs" to nowMs,
                "dayKey" to todayKey,
                "reporterAuthUid" to authUid,
                "reportedAuthUid" to finalReportedAuthUid,
                "reportedName" to finalReportedName,
                "reportedPhotoUrl" to finalReportedPhoto,
                "type" to type,
                "proofUrl" to proofUrl.trim(),
                "roomUid" to cleanRoomId,
                "roomName" to roomName.trim()
            )
            logWrite("submitAdminReport", COL_REPORTS)
            fs.collection(COL_REPORTS).add(payload).await()
            ReportSubmitOutcome(
                status = ReportSubmitStatus.SUCCESS,
                message = "Report bhej di gayi hai, hum dekhenge",
                blockedUser = blockedEntry
            )
        } catch (_: Exception) {
            ReportSubmitOutcome(
                status = ReportSubmitStatus.FAILED,
                message = "Report nahi gayi, dobara try karo"
            )
        }
    }

    suspend fun fetchMySellerProfile(
        context: Context,
        numericUid: String
    ): Pair<SellerProfileRecord?, List<SellerHistoryRecord>> {
        val fs = getFirestore(context) ?: return null to emptyList()
        val authUid = currentAuthUid()
        if (authUid.isBlank() || numericUid.isBlank()) return null to emptyList()
        return try {
            val sellerDoc = fs.collection(COL_SELLERS).document(numericUid).get().await()
            if (!sellerDoc.exists()) return null to emptyList()
            val seller = SellerProfileRecord(
                uid = sellerDoc.getString("uid").orEmpty().ifBlank { sellerDoc.id },
                authUid = sellerDoc.getString("authUid").orEmpty(),
                name = sellerDoc.getString("name").orEmpty(),
                sellerType = sellerDoc.getString("sellerType").orEmpty().ifBlank { "coin_seller" },
                coinBalance = sellerDoc.getLong("coinBalance") ?: 0L,
                totalSold = sellerDoc.getLong("totalSold") ?: 0L,
                totalReceivedFromAdmin = sellerDoc.getLong("totalReceivedFromAdmin") ?: 0L,
                isBlocked = sellerDoc.getBoolean("isBlocked") ?: false
            )
            val histSnap = runCatching {
                fs.collection(COL_SELLERS).document(seller.uid).collection(SUB_HISTORY).get().await()
            }.getOrNull()
            val history = histSnap?.documents.orEmpty().map { h ->
                SellerHistoryRecord(
                    id = h.id,
                    type = h.getString("type").orEmpty(),
                    targetUid = h.getString("targetUid").orEmpty(),
                    amount = h.getLong("amount") ?: 0L,
                    sign = h.getString("sign").orEmpty(),
                    createdAt = h.getString("dateTime").orEmpty()
                        .ifBlank { h.getString("createdAt").orEmpty() },
                    note = h.getString("note").orEmpty(),
                    createdAtMs = h.getLong("createdAtMs") ?: 0L
                )
            }.sortedByDescending { if (it.createdAtMs > 0L) it.createdAtMs else 0L }
            seller to history
        } catch (_: Exception) {
            null to emptyList()
        }
    }

    /**
     * Fetches active Coin Sellers and Agencies from Firestore `sellers` collection.
     * Strictly reads the stored `uid` field (never invents 0 or dummy values when UID is missing).
     */
    suspend fun fetchPublicSellersAndAgencies(
        context: Context
    ): List<SellerProfileRecord> {
        val fs = getFirestore(context) ?: return emptyList()
        if (currentAuthUid().isBlank()) return emptyList()
        return try {
            val snap = fs.collection(COL_SELLERS).limit(100).get().await()
            snap.documents.mapNotNull { doc ->
                val blocked = doc.getBoolean("isBlocked") == true
                if (blocked) return@mapNotNull null

                val rawUidVal = doc.get("uid")
                val parsedUid = when (rawUidVal) {
                    is Number -> rawUidVal.toLong().takeIf { it > 0L }?.toString().orEmpty()
                    is String -> rawUidVal.trim().takeIf { it.isNotBlank() && it != "0" }.orEmpty()
                    else -> ""
                }
                val rawType = doc.getString("sellerType").orEmpty().trim().lowercase()
                val resolvedType = if (rawType == "agency") "agency" else "coin_seller"
                val name = doc.getString("name").orEmpty().trim()
                    .ifBlank { if (resolvedType == "agency") "Agency" else "Coin Seller" }

                SellerProfileRecord(
                    uid = parsedUid,
                    authUid = doc.getString("authUid").orEmpty().trim(),
                    name = name,
                    avatarUrl = doc.getString("avatarUrl").orEmpty().trim(),
                    sellerType = resolvedType,
                    coinBalance = doc.getLong("coinBalance") ?: 0L,
                    totalSold = doc.getLong("totalSold") ?: 0L,
                    totalReceivedFromAdmin = doc.getLong("totalReceivedFromAdmin") ?: 0L,
                    isBlocked = false
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun observeMySellerLive(
        context: Context,
        numericUid: String,
        onChanged: (SellerProfileRecord?) -> Unit
    ): ListenerRegistration? {
        val fs = getFirestore(context) ?: return null
        val authUid = currentAuthUid()
        val cleanUid = numericUid.trim()
        if (authUid.isBlank() || cleanUid.isBlank()) return null
        return try {
            logListener("ATTACH", "observeMySellerLive", "$COL_SELLERS/$cleanUid")
            fs.collection(COL_SELLERS).document(cleanUid).addSnapshotListener { snap, _ ->
                if (snap == null || !snap.exists()) {
                    onChanged(null)
                    return@addSnapshotListener
                }
                onChanged(
                    SellerProfileRecord(
                        uid = snap.getString("uid").orEmpty().ifBlank { snap.id },
                        authUid = snap.getString("authUid").orEmpty(),
                        name = snap.getString("name").orEmpty(),
                        sellerType = snap.getString("sellerType").orEmpty().ifBlank { "coin_seller" },
                        coinBalance = snap.getLong("coinBalance") ?: 0L,
                        totalSold = snap.getLong("totalSold") ?: 0L,
                        totalReceivedFromAdmin = snap.getLong("totalReceivedFromAdmin") ?: 0L,
                        isBlocked = snap.getBoolean("isBlocked") ?: false
                    )
                )
            }
        } catch (_: Exception) {
            null
        }
    }

    fun observeMySellerHistory(
        context: Context,
        numericUid: String,
        onChanged: (List<SellerHistoryRecord>) -> Unit
    ): ListenerRegistration? {
        val fs = getFirestore(context) ?: return null
        val authUid = currentAuthUid()
        val cleanUid = numericUid.trim()
        if (authUid.isBlank() || cleanUid.isBlank()) return null
        return try {
            logListener("ATTACH", "observeMySellerHistory", "$COL_SELLERS/$cleanUid/$SUB_HISTORY")
            fs.collection(COL_SELLERS).document(cleanUid).collection(SUB_HISTORY)
                .addSnapshotListener { snap, _ ->
                    if (snap == null) return@addSnapshotListener
                    val history = snap.documents.map { h ->
                        SellerHistoryRecord(
                            id = h.id,
                            type = h.getString("type").orEmpty(),
                            targetUid = h.getString("targetUid").orEmpty(),
                            amount = h.getLong("amount") ?: 0L,
                            sign = h.getString("sign").orEmpty(),
                            createdAt = h.getString("dateTime").orEmpty()
                                .ifBlank { h.getString("createdAt").orEmpty() },
                            note = h.getString("note").orEmpty(),
                            createdAtMs = h.getLong("createdAtMs") ?: 0L
                        )
                    }.sortedByDescending { it.createdAtMs }
                    onChanged(history)
                }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Atomic Coin Sale in ONE Firestore transaction:
     * 1) Deducts sellers/{sellerUid}.coinBalance and increments totalSold.
     * 2) Adds users/{buyerAuthUid}.coin.
     * 3) Creates sellers/{sellerUid}/history sale entry.
     * 4) Creates coinHistory entries for both Seller ("Coin Becha") and Buyer ("Seller Se Coin Mila").
     */
    suspend fun sellCoinsAtomic(
        context: Context,
        sellerNumericUid: String,
        sellerName: String,
        buyerUid: String,
        buyerAuthUid: String,
        buyerName: String,
        amount: Long,
        note: String = ""
    ): Result<Pair<Long, Long>> {
        val fs = getFirestore(context) ?: return Result.failure(IllegalStateException("Firestore unavailable"))
        val myAuthUid = currentAuthUid()
        val cleanSellerUid = sellerNumericUid.trim()
        val cleanBuyerUid = buyerUid.trim()
        val cleanBuyerAuth = buyerAuthUid.trim()
        if (myAuthUid.isBlank() || cleanSellerUid.isBlank()) {
            return Result.failure(IllegalStateException("Not signed in"))
        }
        if (cleanBuyerUid.isBlank() || cleanBuyerAuth.isBlank()) {
            return Result.failure(IllegalArgumentException("Ye UID nahi mili"))
        }
        if (cleanBuyerAuth == myAuthUid || cleanBuyerUid == cleanSellerUid) {
            return Result.failure(IllegalArgumentException("Khud ko coin nahi bhej sakte"))
        }
        if (amount <= 0L) {
            return Result.failure(IllegalArgumentException("Sahi coin amount dalen"))
        }

        val sellerRef = fs.collection(COL_SELLERS).document(cleanSellerUid)
        val buyerRef = fs.collection(COL_USERS).document(cleanBuyerAuth)
        val sellerHistRef = sellerRef.collection(SUB_HISTORY).document()
        val sellerCoinHistRef = fs.collection(COL_COIN_HISTORY).document()
        val buyerCoinHistRef = fs.collection(COL_COIN_HISTORY).document()
        val nowMs = System.currentTimeMillis()
        val dateTimeStr = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ENGLISH).format(Date(nowMs))
        val cleanNote = note.trim()

        return try {
            val resultPair = fs.runTransaction { tx ->
                val sellerSnap = tx.get(sellerRef)
                if (!sellerSnap.exists()) {
                    throw IllegalStateException("Seller access hata diya gaya hai")
                }
                if (sellerSnap.getBoolean("isBlocked") == true) {
                    throw IllegalStateException("Aapka seller account block hai")
                }
                val curBal = sellerSnap.getLong("coinBalance") ?: 0L
                val curTotalSold = sellerSnap.getLong("totalSold") ?: 0L
                if (curBal < amount) {
                    throw IllegalStateException("Coin kam hain, admin se aur lo")
                }

                val buyerSnap = tx.get(buyerRef)
                if (!buyerSnap.exists()) {
                    throw IllegalStateException("Ye UID nahi mili")
                }
                val buyerCurCoins = buyerSnap.getLong("coin") ?: 0L
                val nextSellerBal = curBal - amount
                val nextBuyerCoins = buyerCurCoins + amount

                tx.update(
                    sellerRef,
                    mapOf(
                        "coinBalance" to nextSellerBal,
                        "totalSold" to (curTotalSold + amount)
                    )
                )
                tx.update(buyerRef, "coin", nextBuyerCoins)

                tx.set(
                    sellerHistRef,
                    mapOf(
                        "type" to "coin_sale",
                        "targetUid" to cleanBuyerUid,
                        "amount" to amount,
                        "sign" to "-",
                        "note" to cleanNote,
                        "createdAtMs" to nowMs,
                        "dateTime" to dateTimeStr,
                        "createdAt" to dateTimeStr
                    )
                )

                val resolvedSellerName = sellerName.trim()
                    .ifBlank { sellerSnap.getString("name").orEmpty() }
                    .ifBlank { "Seller" }
                val resolvedBuyerName = buyerName.trim()
                    .ifBlank { buyerSnap.getString("name").orEmpty() }
                    .ifBlank { "User" }

                tx.set(
                    sellerCoinHistRef,
                    buildCoinHistoryPayload(
                        uid = cleanSellerUid,
                        authUid = myAuthUid,
                        senderAuthUid = myAuthUid,
                        userName = resolvedSellerName,
                        type = "seller_sold",
                        amount = -amount,
                        currency = "coin",
                        otherUid = cleanBuyerUid,
                        balanceAfter = nextSellerBal,
                        createdAtMs = nowMs,
                        actor = "To UID $cleanBuyerUid",
                        note = (cleanNote.ifBlank { "UID $cleanBuyerUid ko Coin Becha" })
                    )
                )

                tx.set(
                    buyerCoinHistRef,
                    buildCoinHistoryPayload(
                        uid = cleanBuyerUid,
                        authUid = cleanBuyerAuth,
                        senderAuthUid = myAuthUid,
                        userName = resolvedBuyerName,
                        type = "seller_received",
                        amount = amount,
                        currency = "coin",
                        otherUid = cleanSellerUid,
                        balanceAfter = nextBuyerCoins,
                        createdAtMs = nowMs,
                        actor = "Seller UID $cleanSellerUid",
                        note = (cleanNote.ifBlank { "Seller UID $cleanSellerUid se Coin Mila" })
                    )
                )

                nextSellerBal to nextBuyerCoins
            }.await()
            logWrite("sellCoinsAtomic", "$COL_SELLERS/$cleanSellerUid -> $cleanBuyerUid ($amount)")
            Result.success(resultPair)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchOfficialMessages(
        context: Context,
        myUid: String,
        myCountry: String,
        isAgencyMember: Boolean = false
    ): List<OfficialMessageRecord> {
        val fs = getFirestore(context) ?: return emptyList()
        val authUid = currentAuthUid()
        if (authUid.isBlank()) {
            Log.w("AuraOfficialMsg", "Skipping officialMessages read: user not signed in")
            return emptyList()
        }
        val cleanMyUid = myUid.trim()
        val cleanCountry = myCountry.trim()

        var isSeller = false
        var isAgency = isAgencyMember
        if (cleanMyUid.isNotBlank()) {
            val sellerDoc = runCatching {
                fs.collection(COL_SELLERS).document(cleanMyUid).get().await()
            }.getOrNull()
            if (sellerDoc != null && sellerDoc.exists() && sellerDoc.getBoolean("isBlocked") != true) {
                val sType = sellerDoc.getString("sellerType").orEmpty().trim().lowercase()
                if (sType == "agency") isAgency = true else isSeller = true
            }
        }

        return try {
            val snap = fs.collection(COL_OFFICIAL_MESSAGES).get().await()
            snap.documents.mapNotNull { d ->
                val active = d.getBoolean("isActive") ?: true
                if (!active) return@mapNotNull null

                val sendTo = d.getString("sendTo").orEmpty().trim().lowercase()
                val targetUid = d.getString("targetUid").orEmpty().trim()
                val matchesTarget = when (sendTo) {
                    "all" -> true
                    "single" -> cleanMyUid.isNotBlank() && targetUid.isNotBlank() && targetUid == cleanMyUid
                    "india", "pakistan" -> cleanCountry.equals(sendTo, ignoreCase = true)
                    "sellers" -> isSeller
                    "agency" -> isAgency
                    else -> false
                }
                if (!matchesTarget) return@mapNotNull null

                val title = d.getString("title").orEmpty().trim()
                val message = d.getString("message").orEmpty().trim()
                if (title.isBlank() && message.isBlank()) return@mapNotNull null

                OfficialMessageRecord(
                    id = d.id,
                    title = title,
                    message = message,
                    photoUrl = d.getString("photoUrl").orEmpty().trim(),
                    buttonText = d.getString("buttonText").orEmpty().trim(),
                    buttonLink = d.getString("buttonLink").orEmpty().trim(),
                    sendTo = sendTo,
                    targetUid = targetUid,
                    createdAt = d.getString("createdAt").orEmpty().trim(),
                    createdAtMs = d.getLong("createdAtMs") ?: 0L,
                    isActive = true
                )
            }.sortedBy { it.createdAtMs }
        } catch (e: Exception) {
            Log.w("AuraOfficialMsg", "Failed to read officialMessages: ${e.javaClass.simpleName}: ${e.message}")
            emptyList()
        }
    }

    @Volatile
    private var coinHistoryOrderedIndexAvailable: Boolean = true

    private fun buildCoinHistoryPayload(
        uid: String,
        authUid: String,
        senderAuthUid: String,
        userName: String,
        type: String,
        amount: Long,
        currency: String,
        otherUid: String = "",
        giftName: String = "",
        itemName: String = "",
        balanceAfter: Long,
        createdAtMs: Long,
        actor: String = "",
        note: String = ""
    ): Map<String, Any> {
        val dateTimeStr = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ENGLISH).format(Date(createdAtMs))
        val sign = if (amount < 0L) "-" else "+"
        return hashMapOf<String, Any>(
            "uid" to uid,
            "type" to type,
            "amount" to amount,
            "currency" to currency,
            "otherUid" to otherUid,
            "giftName" to giftName,
            "itemName" to itemName,
            "balanceAfter" to balanceAfter,
            "createdAt" to createdAtMs,
            // Internal / admin compatibility fields
            "authUid" to authUid,
            "senderAuthUid" to senderAuthUid,
            "userName" to userName.ifBlank { "Aura User" },
            "sign" to sign,
            "actor" to actor,
            "note" to note,
            "createdAtMs" to createdAtMs,
            "dateTime" to dateTimeStr
        )
    }

    suspend fun fetchCoinHistoryPage(
        context: Context,
        numericUid: String,
        cursor: DocumentSnapshot? = null,
        pageSize: Long = 50L
    ): CoinHistoryPageResult {
        val fs = getFirestore(context) ?: return CoinHistoryPageResult(emptyList())
        val authUid = currentAuthUid()
        if (authUid.isBlank()) return CoinHistoryPageResult(emptyList())
        val cleanUid = numericUid.trim()
        val filterField = if (cleanUid.isNotBlank()) "uid" else "authUid"
        val filterVal = if (cleanUid.isNotBlank()) cleanUid else authUid

        val snap = try {
            if (coinHistoryOrderedIndexAvailable) {
                try {
                    var q = fs.collection(COL_COIN_HISTORY)
                        .whereEqualTo(filterField, filterVal)
                        .orderBy("createdAtMs", Query.Direction.DESCENDING)
                        .limit(pageSize)
                    if (cursor != null) q = q.startAfter(cursor)
                    q.get().await()
                } catch (e: FirebaseFirestoreException) {
                    if (e.code == FirebaseFirestoreException.Code.FAILED_PRECONDITION) {
                        coinHistoryOrderedIndexAvailable = false
                        var fallbackQ = fs.collection(COL_COIN_HISTORY)
                            .whereEqualTo(filterField, filterVal)
                            .limit(pageSize)
                        if (cursor != null) fallbackQ = fallbackQ.startAfter(cursor)
                        fallbackQ.get().await()
                    } else {
                        throw e
                    }
                }
            } else {
                var fallbackQ = fs.collection(COL_COIN_HISTORY)
                    .whereEqualTo(filterField, filterVal)
                    .limit(pageSize)
                if (cursor != null) fallbackQ = fallbackQ.startAfter(cursor)
                fallbackQ.get().await()
            }
        } catch (_: Exception) {
            return CoinHistoryPageResult(emptyList())
        }

        val items = snap.documents.mapNotNull { d ->
            val rawType = d.getString("type").orEmpty().trim()
            if (rawType.isBlank()) return@mapNotNull null
            val rawAmt = d.getLong("amount") ?: 0L
            val rawSign = d.getString("sign").orEmpty().trim()
            val signedAmt = when {
                rawAmt < 0L -> rawAmt
                rawSign == "-" && rawAmt > 0L -> -rawAmt
                rawType in setOf("gift_sent", "shop_buy", "shop_purchase", "seller_sold", "coin_sold", "salary_withdraw", "salary", "coins_cut", "diamonds_cut", "admin_cut") && rawAmt > 0L -> -rawAmt
                else -> rawAmt
            }
            val rawCurr = d.getString("currency").orEmpty().trim().lowercase()
            val normalizedCurr = when {
                rawCurr.contains("diamond") || rawType in setOf("gift_received", "salary_withdraw", "salary", "diamonds_added", "diamonds_cut") -> "diamond"
                else -> "coin"
            }
            val createdMs = d.getLong("createdAtMs") ?: d.getLong("createdAt") ?: 0L
            val dateStr = d.getString("dateTime").orEmpty().ifBlank {
                if (createdMs > 0L) SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ENGLISH).format(Date(createdMs)) else "--"
            }
            var otherUid = d.getString("otherUid").orEmpty().trim()
            if (otherUid.isBlank()) {
                val actor = d.getString("actor").orEmpty()
                val m = Regex("(?:UID|To UID|Seller UID|Gift from UID)\\s+(\\d+)").find(actor)
                if (m != null) otherUid = m.groupValues[1]
            }
            CoinHistoryRecord(
                id = d.id,
                uid = d.getString("uid").orEmpty(),
                type = rawType,
                amount = signedAmt,
                currency = normalizedCurr,
                otherUid = otherUid,
                giftName = d.getString("giftName").orEmpty().ifBlank {
                    if (rawType.startsWith("gift")) d.getString("note").orEmpty().removePrefix("Gift Bheja: ").removePrefix("Gift Mila: ") else ""
                },
                itemName = d.getString("itemName").orEmpty().ifBlank {
                    if (rawType.startsWith("shop")) d.getString("note").orEmpty().removePrefix("Shop Kharid: ") else ""
                },
                balanceAfter = d.getLong("balanceAfter") ?: -1L,
                createdAtMs = createdMs,
                dateTime = dateStr,
                note = d.getString("note").orEmpty()
            )
        }
        val lastDoc = snap.documents.lastOrNull()
        val hasMore = snap.size().toLong() >= pageSize
        return CoinHistoryPageResult(
            items = items,
            nextCursor = lastDoc,
            hasMore = hasMore
        )
    }

    suspend fun sellCoinsViaAdminWorker(
        buyerUid: String,
        amount: Long,
        note: String = ""
    ): Result<Pair<Long, Long>> = kotlinx.coroutines.withContext(Dispatchers.IO) {
        val currentUser = FirebaseAuth.getInstance().currentUser
            ?: return@withContext Result.failure(IllegalStateException("Not signed in"))
        try {
            val token = currentUser.getIdToken(false).await().token.orEmpty()
            if (token.isBlank()) return@withContext Result.failure(IllegalStateException("Failed to read auth token"))
            val bodyJson = JSONObject().apply {
                put("buyerUid", buyerUid.trim())
                put("amount", amount)
                put("note", note.trim())
            }
            val request = Request.Builder()
                .url(ADMIN_WORKER_SELL_URL)
                .addHeader("Authorization", "Bearer $token")
                .post(bodyJson.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()
            adminHttpClient.newCall(request).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                val parsed = runCatching { JSONObject(raw) }.getOrNull()
                if (!resp.isSuccessful || parsed?.optBoolean("ok") != true) {
                    val err = parsed?.optString("error")?.ifBlank { null }
                        ?: "Coin sale failed (${resp.code})"
                    return@withContext Result.failure(IllegalStateException(err))
                }
                val newBal = parsed.optLong("newSellerBalance", 0L)
                val buyerBal = parsed.optLong("newBuyerCoins", 0L)
                Result.success(newBal to buyerBal)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
