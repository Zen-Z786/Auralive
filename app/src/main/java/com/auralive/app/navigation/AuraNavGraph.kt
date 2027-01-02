package com.auralive.app.navigation

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.EventSeat
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.auralive.app.audio.AgoraVoiceEngine
import com.auralive.app.audio.AuraSignalingManager
import com.auralive.app.audio.RoomMusicPlayer
import com.auralive.app.data.AgencyState
import com.auralive.app.data.AdminNoticeRecord
import com.auralive.app.data.BannerItem
import com.auralive.app.data.OfficialMessageRecord
import com.auralive.app.auth.AuthManager
import com.auralive.app.data.AppSettings
import com.auralive.app.data.AppSettingsState
import com.auralive.app.data.AppLanguage
import com.auralive.app.data.AppThemeMode
import com.auralive.app.data.appStr
import com.auralive.app.data.runtimeStr
import com.auralive.app.data.ChatMessage
import com.auralive.app.data.ChatThread
import com.auralive.app.data.CloudflareR2Uploader
import com.auralive.app.data.DiscoverCatalog
import com.auralive.app.data.DiscoverUser
import com.auralive.app.data.FamilyDetail
import com.auralive.app.data.FamilyRepository
import com.auralive.app.data.FeedbackEntry
import com.auralive.app.data.FirebaseFamilyRankRecord
import com.auralive.app.data.FirebaseRoomRepository
import com.auralive.app.data.FirebaseRoomStatRecord
import com.auralive.app.data.FirebaseUserRankRecord
import com.auralive.app.data.GiftMediaType
import com.auralive.app.data.GlobalBlockedUser
import com.auralive.app.data.LiveRoom
import com.auralive.app.data.ProfileStoreData
import com.auralive.app.data.RoomCatalog
import com.auralive.app.data.RoomEmojiCatalog
import com.auralive.app.data.RoomGift
import com.auralive.app.data.RoomGiftCatalog
import com.auralive.app.data.RoomModerationState
import com.auralive.app.data.SellerHistoryRecord
import com.auralive.app.data.SellerProfileRecord
import com.auralive.app.data.ShopCategory
import com.auralive.app.data.UserPreferences
import com.auralive.app.data.UserProfile
import com.auralive.app.data.WalletTransaction
import com.auralive.app.room.FloatingCommand
import com.auralive.app.room.FloatingRoomBridge
import com.auralive.app.room.FloatingRoomSnapshot
import com.auralive.app.room.RoomController
import com.auralive.app.room.RoomParticipant
import com.auralive.app.room.RoomRole
import com.auralive.app.room.RoomSeat
import com.auralive.app.room.RoomSessionState
import com.auralive.app.room.SeatTapResult
import com.auralive.app.service.RoomFloatingService
import com.auralive.app.ui.components.ActiveLaunchGift
import com.auralive.app.ui.components.ActiveStageGift
import com.auralive.app.ui.components.AuraInputField
import com.auralive.app.ui.components.AuraReportDialog
import com.auralive.app.ui.components.CreateRoomSheet
import com.auralive.app.ui.components.FlyGiftBurst
import com.auralive.app.ui.components.GradientRingAvatar
import com.auralive.app.ui.components.InAppFloatingBubble
import com.auralive.app.ui.components.MusicPickerSheet
import com.auralive.app.ui.components.ParticipantActionSheet
import com.auralive.app.ui.components.RoomEntryVideoPrefetcher
import com.auralive.app.ui.components.RoomGiftSheet
import com.auralive.app.ui.components.VipGiftAnnouncementOverlay
import com.auralive.app.ui.components.VipGiftBannerEvent
import com.auralive.app.ui.screens.AccountSecurityScreen
import com.auralive.app.ui.screens.BackpackScreen
import com.auralive.app.ui.screens.BlacklistScreen
import com.auralive.app.ui.screens.ChatScreen
import com.auralive.app.ui.screens.CoinHistoryScreen
import com.auralive.app.ui.screens.DataCenterScreen
import com.auralive.app.ui.screens.DiscoverScreen
import com.auralive.app.ui.screens.FamilyScreen
import com.auralive.app.ui.screens.HelpFeedbackScreen
import com.auralive.app.ui.screens.HomeScreen
import com.auralive.app.ui.screens.LoginScreen
import com.auralive.app.ui.screens.MessagesScreen
import com.auralive.app.ui.screens.MyRoomsScreen
import com.auralive.app.ui.screens.OfficialMessagesScreen
import com.auralive.app.ui.screens.NotificationsSettingsScreen
import com.auralive.app.ui.screens.PrivacySettingsScreen
import com.auralive.app.ui.screens.ProfileScreen
import com.auralive.app.ui.screens.ProfileSetupScreen
import com.auralive.app.ui.screens.RankingScreen
import com.auralive.app.ui.screens.RoomEditScreen
import com.auralive.app.ui.screens.RoomScreen
import com.auralive.app.ui.screens.RoomSettingsScreen
import com.auralive.app.ui.screens.SearchScreen
import com.auralive.app.ui.screens.SellerPanelScreen
import com.auralive.app.ui.screens.SettingsScreen
import com.auralive.app.ui.screens.ShopScreen
import com.auralive.app.ui.screens.SoundQualityScreen
import com.auralive.app.ui.screens.UserProfileScreen
import com.auralive.app.ui.screens.VipScreen
import com.auralive.app.ui.screens.WalletScreen
import com.auralive.app.ui.screens.WealthLevelScreen
import com.auralive.app.ui.theme.AuraTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private data class ActiveGiftComboState(
    val id: Long,
    val comboId: String,
    val roomId: String,
    val authUid: String,
    val gift: RoomGift,
    val recipients: List<RoomParticipant>,
    val senderName: String,
    val targetLabel: String,
    val count: Int,
    val resetToken: Long
)

private data class PendingFlyWave(
    val gift: RoomGift,
    val fromSenderDirect: Boolean,
    val senderSeatNumber: Int? = null,
    val isRemoteSender: Boolean = false,
    val recipientTargets: List<Pair<String, String>> = emptyList()
)

private data class PendingReportTarget(
    val title: String,
    val reportedUid: String,
    val reportedAuthUid: String = "",
    val reportedName: String,
    val reportedPhotoUrl: String = "",
    val roomId: String = "",
    val roomName: String = "",
    val isRoomReport: Boolean = false,
    val isChatReport: Boolean = false,
    val messagePreview: String? = null,
    val canBlockUser: Boolean = true
)

sealed class Screen(val route: String) {
    data object Login : Screen("login")

    data object ProfileSetup : Screen("profile_setup?email={email}&method={method}&edit={edit}&name={name}&avatarUrl={avatarUrl}&bio={bio}&avatarIndex={avatarIndex}") {
        fun createRoute(
            email: String,
            method: String,
            edit: Boolean,
            name: String = "",
            avatarUrl: String = "",
            bio: String = "",
            avatarIndex: Int = 0
        ): String =
            "profile_setup?email=${Uri.encode(email)}&method=${Uri.encode(method)}&edit=$edit&name=${Uri.encode(name)}&avatarUrl=${Uri.encode(avatarUrl)}&bio=${Uri.encode(bio)}&avatarIndex=$avatarIndex"
    }

    data object Home : Screen("home")
    data object MyRooms : Screen("my_rooms")
    data object Search : Screen("search")
    data object Discover : Screen("discover")
    data object Ranking : Screen("ranking/{rankingId}") {
        fun createRoute(rankingId: String): String = "ranking/$rankingId"
    }
    data object Messages : Screen("messages")
    data object OfficialMessages : Screen("official_messages")
    data object Profile : Screen("profile")
    data object Settings : Screen("settings")
    data object AccountSecurity : Screen("account_security")
    data object PrivacySettings : Screen("privacy_settings")
    data object Blacklist : Screen("blacklist")
    data object NotificationsSettings : Screen("notifications_settings")
    data object SoundQuality : Screen("sound_quality")
    data object HelpFeedback : Screen("help_feedback")
    data object WealthLevel : Screen("wealth_level")
    data object Wallet : Screen("wallet")
    data object CoinHistory : Screen("coin_history")
    data object Vip : Screen("vip")
    data object Shop : Screen("shop")
    data object Backpack : Screen("backpack")
    data object DataCenter : Screen("data_center")
    data object SellerPanel : Screen("seller_panel")
    data object Family : Screen("family")
    data object FamilyDetailRoute : Screen("family/{familyId}") {
        fun createRoute(familyId: String): String = "family/$familyId"
    }

    data object Room : Screen("room/{roomId}") {
        fun createRoute(roomId: String): String = "room/$roomId"
    }

    data object RoomSettings : Screen("room_settings")
    data object RoomEdit : Screen("room_edit")

    data object UserProfileRoute : Screen("user_profile/{userId}") {
        fun createRoute(userId: String): String = "user_profile/$userId"
    }

    data object Chat : Screen("chat/{userId}") {
        fun createRoute(userId: String): String = "chat/$userId"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuraNavGraph(
    userPreferences: UserPreferences,
    currentProfile: UserProfile,
    currentThemeMode: AppThemeMode,
    currentLanguage: AppLanguage = AppLanguage.ENGLISH,
    followedUserIds: Set<String>,
    chatThreads: List<ChatThread>,
    roomModerationMap: Map<String, RoomModerationState>,
    walletHistory: List<WalletTransaction>,
    backpackItemIds: Set<String>,
    agencyState: AgencyState,
    appSettings: AppSettingsState,
    feedbackList: List<FeedbackEntry>,
    savedRooms: List<LiveRoom> = emptyList()
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val coroutineScope = rememberCoroutineScope()
    val familyState by userPreferences.familyStateFlow.collectAsState(initial = null)
    val recentUserSearches by userPreferences.recentUserSearchesFlow.collectAsState(initial = emptyList())
    val recentRoomSearches by userPreferences.recentRoomSearchesFlow.collectAsState(initial = emptyList())
    val moments by userPreferences.momentsFlow.collectAsState(initial = emptyList())
    val giftScoreBoosts by userPreferences.giftRankBoostsFlow.collectAsState(initial = emptyMap())
    val myGiftActivityScore by userPreferences.myGiftActivityScoreFlow.collectAsState(initial = 0L)
    val joinedRoomIds by userPreferences.joinedRoomIdsFlow.collectAsState(initial = emptySet())
    val initialDestination = remember {
        if (currentProfile.isLoggedIn) Screen.Home.route else Screen.Login.route
    }
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    var authNavInFlightOrDone by remember { mutableStateOf(false) }
    val repairedEntryKeys = remember { mutableSetOf<String>() }
    var resourcesDestroyed by remember { mutableStateOf(false) }
    var isClosingActiveRoom by remember { mutableStateOf(false) }

    fun performNavigateHome() {
        authNavInFlightOrDone = true
        if (navController.currentDestination?.route == Screen.Login.route) {
            navController.navigate(Screen.Home.route) {
                popUpTo(0) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    fun navigateHomeFromLoginIfReady() {
        if (authNavInFlightOrDone) return
        performNavigateHome()
    }

    val authState by AuthManager.authState.collectAsState()
    LaunchedEffect(Unit) {
        AuthManager.ensureAuthListener(context)
    }
    LaunchedEffect(currentProfile.isLoggedIn, authState.isSignedIn, currentRoute) {
        if (!currentProfile.isLoggedIn && !authState.isSignedIn) {
            authNavInFlightOrDone = false
            return@LaunchedEffect
        }
        if (currentProfile.isLoggedIn &&
            authState.isSignedIn &&
            currentRoute == Screen.Login.route
        ) {
            navigateHomeFromLoginIfReady()
        }
    }

    val voiceEngine = remember { AgoraVoiceEngine(context.applicationContext) }
    var onForcedRoomExit by remember { mutableStateOf<(String) -> Unit>({}) }
    val roomController = remember {
        RoomController(
            scope = coroutineScope,
            voiceEngine = voiceEngine,
            appContext = context.applicationContext,
            onForcedExit = { reason -> onForcedRoomExit(reason) },
            onSeatAlert = { msg ->
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            },
            onPersistModeration = { roomId, state ->
                coroutineScope.launch {
                    userPreferences.saveRoomModeration(roomId, state)
                    FirebaseRoomRepository.saveRoomMembersAndModeration(
                        context = context,
                        roomId = roomId,
                        ownerId = RoomController.LOCAL_USER_ID,
                        members = state.savedMembers,
                        moderation = state
                    )
                }
            }
        )
    }
    val musicPlayer = remember { RoomMusicPlayer(context.applicationContext, coroutineScope) }

    DisposableEffect(Unit) {
        onDispose {
            if (!resourcesDestroyed) {
                resourcesDestroyed = true
                roomController.disposeListeners()
                com.auralive.app.audio.AuraSignalingManager.disconnect()
                musicPlayer.stopAndClear()
                voiceEngine.destroy()
                RoomFloatingService.stop(context)
            }
        }
    }

    val signalingStatus by AuraSignalingManager.statusMessage.collectAsState()
    val isSignalingConnected by AuraSignalingManager.isConnected.collectAsState()
    val processedGiftEventIds = remember { LinkedHashSet<String>() }
    val pendingGiftEventTrigger = remember { androidx.compose.runtime.mutableStateListOf<AuraSignalingManager.SignalEvent>() }
    var lastStateSyncRoomId by remember { mutableStateOf("") }
    var musicStartedByNumericUid by remember { mutableStateOf("") }
    var listenerMusicVolume by remember { mutableStateOf(0.45f) }

    fun buildMusicStatePayload(
        roomId: String,
        title: String,
        artist: String,
        isPlaying: Boolean,
        startedBy: String,
        startedByUid: String,
        startedByNumericUid: String,
        volume: Float
    ): JSONObject = JSONObject().apply {
        put("roomId", roomId)
        put("title", title)
        put("artist", artist)
        put("isPlaying", isPlaying)
        put("startedBy", startedBy)
        put("startedByUid", startedByUid)
        put("startedByNumericUid", startedByNumericUid)
        put("volume", volume.toDouble())
    }

    fun publishMusicStateSignal(
        roomId: String,
        title: String,
        artist: String,
        isPlaying: Boolean,
        startedBy: String,
        startedByUid: String,
        startedByNumericUid: String,
        volume: Float
    ) {
        if (roomId.isBlank()) return
        val payload = buildMusicStatePayload(
            roomId = roomId,
            title = title,
            artist = artist,
            isPlaying = isPlaying,
            startedBy = startedBy,
            startedByUid = startedByUid,
            startedByNumericUid = startedByNumericUid,
            volume = volume
        )
        AuraSignalingManager.publish("music_state", payload, roomId)
    }

    fun publishWallpaperStateSignal(
        roomId: String,
        wallpaperUrl: String,
        ownerUid: String,
        ownerNetworkId: String
    ) {
        if (roomId.isBlank()) return
        val mediaType = if (CloudflareR2Uploader.isVideoWallpaperUrl(wallpaperUrl)) "video" else "image"
        val payload = JSONObject().apply {
            put("roomId", roomId)
            put("wallpaperUrl", wallpaperUrl)
            put("mediaType", mediaType)
            put("ownerUid", ownerUid)
            put("ownerNetworkId", ownerNetworkId)
        }
        AuraSignalingManager.publish("wallpaper_state", payload, roomId)
    }

    val activeRoomSession by roomController.session.collectAsState()
    val isSpeakerOn by roomController.isSpeakerOn.collectAsState()
    val speakerLevels by roomController.speakerLevels.collectAsState()
    val lastVoiceError by voiceEngine.lastVoiceError.collectAsState()

    LaunchedEffect(lastVoiceError) {
        val err = lastVoiceError ?: return@LaunchedEffect
        Toast.makeText(context, err, Toast.LENGTH_LONG).show()
    }

    val songs by musicPlayer.songs.collectAsState()
    val currentSong by musicPlayer.currentSong.collectAsState()
    val isMusicPlaying by musicPlayer.isPlaying.collectAsState()
    val musicVolume by musicPlayer.volume.collectAsState()
    val isLoadingSongs by musicPlayer.isLoadingSongs.collectAsState()
    val audioMixingCompletedToken by voiceEngine.audioMixingCompletedToken.collectAsState()

    LaunchedEffect(isSignalingConnected, activeRoomSession?.room?.id) {
        val rid = activeRoomSession?.room?.id ?: return@LaunchedEffect
        if (isSignalingConnected) {
            if (lastStateSyncRoomId != rid) {
                lastStateSyncRoomId = rid
                roomController.publishMySeatStateIfSeated()
                roomController.publishMyMicStateIfSeated()
                AuraSignalingManager.publish(
                    type = "state_request",
                    payload = JSONObject().apply {
                        put("roomId", rid)
                        put("requesterUid", currentProfile.uid)
                        put("requesterNetworkId", AuthManager.currentAuthUid())
                    },
                    roomId = rid
                )
            }
        } else {
            lastStateSyncRoomId = ""
        }
    }

    val homeGridState = rememberLazyGridState()
    val discoverListState = rememberLazyListState()
    val messagesListState = rememberLazyListState()
    var rooms by remember { mutableStateOf(savedRooms) }
    val ownedShopMeta by userPreferences.ownedShopMetaFlow.collectAsState(initial = emptyMap())
    val globalBlockedUsers by userPreferences.blockedUsersFlow.collectAsState(initial = emptyList())
    val blockedAuthUids = remember(globalBlockedUsers) {
        globalBlockedUsers.mapNotNull { it.authUid.trim().takeIf(String::isNotBlank) }.toSet()
    }
    val blockedNumericUids = remember(globalBlockedUsers) {
        globalBlockedUsers.mapNotNull { it.uid.trim().takeIf(String::isNotBlank) }.toSet()
    }
    var pendingReportTarget by remember { mutableStateOf<PendingReportTarget?>(null) }
    var isSubmittingReport by remember { mutableStateOf(false) }
    var adminBanners by remember { mutableStateOf<List<BannerItem>>(emptyList()) }
    var adminNotices by remember { mutableStateOf<List<AdminNoticeRecord>>(emptyList()) }
    var activePopupNotice by remember { mutableStateOf<AdminNoticeRecord?>(null) }
    val shownPopupNoticeIds = remember { mutableSetOf<String>() }
    var rankedUsers by remember { mutableStateOf<List<FirebaseUserRankRecord>>(emptyList()) }
    var rankedFamilies by remember { mutableStateOf<List<FirebaseFamilyRankRecord>>(emptyList()) }
    var roomStatsMap by remember { mutableStateOf<Map<String, FirebaseRoomStatRecord>>(emptyMap()) }
    var forcedExitNoticeMessage by remember { mutableStateOf<String?>(null) }
    var mySellerProfile by remember { mutableStateOf<SellerProfileRecord?>(null) }
    var myFamilyDetail by remember { mutableStateOf<FamilyDetail?>(null) }
    var showCreateRoomSheet by remember { mutableStateOf(false) }
    var passwordPromptRoom by remember { mutableStateOf<LiveRoom?>(null) }
    var selectedParticipant by remember { mutableStateOf<RoomParticipant?>(null) }
    var selectedEmptySeat by remember { mutableStateOf<RoomSeat?>(null) }
    var inviteTargetSeatNumber by remember { mutableStateOf<Int?>(null) }
    var pendingRoomMentionName by remember { mutableStateOf<String?>(null) }
    var showMusicPickerSheet by remember { mutableStateOf(false) }
    var isMusicBarVisible by remember { mutableStateOf(false) }
    var musicPositionMs by remember { mutableStateOf(0L) }
    var musicDurationMs by remember { mutableStateOf(0L) }

    fun seekActiveMusicTo(targetMs: Long) {
        val song = musicPlayer.currentSong.value ?: return
        val maxDur = musicDurationMs.takeIf { it > 0L } ?: song.durationMs
        val clamped = if (maxDur > 0L) targetMs.coerceIn(0L, maxDur) else targetMs.coerceAtLeast(0L)
        musicPositionMs = clamped
        voiceEngine.seekAudioMixing(clamped.toInt())
    }

    LaunchedEffect(Unit) {
        AuraSignalingManager.events.collect { event ->
            val session = roomController.session.value ?: return@collect
            if (event.payload.optString("roomId", session.room.id) != session.room.id) return@collect
            val myAuthUid = AuthManager.currentAuthUid()
            when (event.type) {
                "entry" -> {
                    val p = event.payload
                    val rawEntryUrl = p.optString("entryUrl").ifBlank { null }
                    val normalizedType = RoomController.normalizeEntryMediaType(
                        rawEntryUrl,
                        p.optString("entryType")
                    ).ifBlank { null }
                    val entryEvent = com.auralive.app.room.RoomEntryEvent(
                        id = p.optString("eventId").ifBlank { event.eventId },
                        roomId = session.room.id,
                        userId = event.publisherId,
                        userName = p.optString("userName").ifBlank { "User" },
                        username = p.optString("username"),
                        numericUid = p.optString("numericUid"),
                        avatarUrl = p.optString("avatarUrl"),
                        avatarIndex = p.optInt("avatarIndex", 0),
                        frameId = p.optString("frameId").ifBlank { null },
                        giftPattiUrl = p.optString("giftPattiUrl").ifBlank { null },
                        entryUrl = rawEntryUrl,
                        entryMediaType = normalizedType,
                        level = p.optInt("level", 0).coerceIn(0, 200),
                        createdAt = System.currentTimeMillis(),
                        vipLevel = p.optInt("vipLevel", 0).coerceIn(0, 7)
                    )
                    val latest = roomController.session.value ?: return@collect
                    if (latest.room.id == session.room.id) {
                        roomController.appendSignalEntry(entryEvent, p.optString("entryChatText"))
                    }
                }
                "emoji" -> roomController.applyRemoteEmoji(event.payload)
                "chat" -> roomController.appendSignalChatMessage(event.payload, event.publisherId, event.eventId)
                "gift" -> {
                    val dedupeId = event.eventId.ifBlank { event.payload.optString("eventId") }
                    if (dedupeId.isNotBlank()) {
                        if (processedGiftEventIds.contains(dedupeId)) return@collect
                        processedGiftEventIds.add(dedupeId)
                        while (processedGiftEventIds.size > 200) {
                            val oldest = processedGiftEventIds.firstOrNull() ?: break
                            processedGiftEventIds.remove(oldest)
                        }
                    }
                    pendingGiftEventTrigger.add(event)
                }
                "seat_state" -> {
                    val alert = roomController.applySignalSeatState(event.payload)
                    if (!alert.isNullOrBlank()) {
                        Toast.makeText(context, alert, Toast.LENGTH_SHORT).show()
                    }
                }
                "mic_state" -> {
                    val alert = roomController.applySignalMicState(event.payload)
                    if (!alert.isNullOrBlank()) {
                        Toast.makeText(context, alert, Toast.LENGTH_LONG).show()
                    }
                }
                "music_state" -> {
                    val p = event.payload
                    val starterNetId = p.optString("startedByUid")
                    val starterNumUid = p.optString("startedByNumericUid")
                    val title = p.optString("title")
                    val artist = p.optString("artist")
                    val isPlaying = p.optBoolean("isPlaying", false)
                    val starterName = p.optString("startedBy")
                    if (starterNetId != myAuthUid) {
                        if (title.isNotBlank() && isPlaying && musicPlayer.currentSong.value != null) {
                            // Another user started a track: stop our own mixing immediately.
                            voiceEngine.stopAudioMixing()
                            musicPlayer.stopAndClear()
                        }
                        musicStartedByNumericUid = if (title.isNotBlank()) starterNumUid else ""
                        roomController.updateRoomMusic(
                            title = title,
                            artist = artist,
                            isPlaying = isPlaying,
                            startedBy = starterName,
                            startedByUid = starterNetId
                        )
                        if (title.isBlank()) {
                            isMusicBarVisible = false
                        }
                        val remoteAudioUid = starterNumUid.toIntOrNull() ?: 0
                        if (remoteAudioUid > 0 && title.isNotBlank()) {
                            voiceEngine.setRemoteUserAudioVolume(
                                remoteAudioUid,
                                (listenerMusicVolume * 100).toInt()
                            )
                        }
                    }
                }
                "wallpaper_state" -> {
                    val p = event.payload
                    val ownerNetId = p.optString("ownerNetworkId")
                    val ownerNumUid = p.optString("ownerUid")
                    val roomOwnerRaw = session.room.ownerId.removePrefix("owner_")
                    val isAuthorizedOwner =
                        (ownerNetId.isNotBlank() && (ownerNetId == session.room.ownerUid || ownerNetId == roomOwnerRaw)) ||
                            (ownerNumUid.isNotBlank() && ownerNumUid == session.room.ownerUid)
                    if (!isAuthorizedOwner) return@collect
                    val newWallpaperUrl = p.optString("wallpaperUrl").trim()
                    if (newWallpaperUrl.isNotBlank() && !CloudflareR2Uploader.isValidWallpaperAsset(newWallpaperUrl)) {
                        return@collect
                    }
                    if (ownerNetId != myAuthUid) {
                        roomController.updateRoomWallpaper(newWallpaperUrl)?.let { updated ->
                            rooms = rooms.map { if (it.id == updated.id) updated else it }
                        }
                    }
                }
                "state_request" -> {
                    val reqNet = event.payload.optString("requesterNetworkId")
                    if (reqNet.isNotBlank() && reqNet == myAuthUid) return@collect
                    roomController.publishMySeatStateIfSeated()
                    roomController.publishMyMicStateIfSeated()
                    val activeSong = musicPlayer.currentSong.value
                    if (activeSong != null && session.seatNumberOf(RoomController.LOCAL_USER_ID) != null) {
                        publishMusicStateSignal(
                            roomId = session.room.id,
                            title = activeSong.title,
                            artist = activeSong.artist,
                            isPlaying = musicPlayer.isPlaying.value,
                            startedBy = currentProfile.name.ifBlank { "Host" },
                            startedByUid = myAuthUid,
                            startedByNumericUid = currentProfile.uid,
                            volume = musicPlayer.volume.value
                        )
                    }
                    if (session.roleOf(RoomController.LOCAL_USER_ID) == RoomRole.OWNER &&
                        session.room.wallpaperUrl.isNotBlank()
                    ) {
                        publishWallpaperStateSignal(
                            roomId = session.room.id,
                            wallpaperUrl = session.room.wallpaperUrl,
                            ownerUid = currentProfile.uid,
                            ownerNetworkId = myAuthUid
                        )
                    }
                }
            }
        }
    }
    var showOverlayPermissionDialog by remember { mutableStateOf(false) }
    var showGiftSheet by remember { mutableStateOf(false) }
    var showGiftLowDiamondDialog by remember { mutableStateOf(false) }
    var activeLaunchGift by remember { mutableStateOf<ActiveLaunchGift?>(null) }
    var pendingStageAfterLaunch by remember { mutableStateOf<ActiveStageGift?>(null) }
    var activeStageGift by remember { mutableStateOf<ActiveStageGift?>(null) }
    var pendingFlyAfterStage by remember { mutableStateOf<PendingFlyWave?>(null) }
    var flyWaveQueue by remember { mutableStateOf<List<PendingFlyWave>>(emptyList()) }
    var currentFlyWave by remember { mutableStateOf<FlyGiftBurst?>(null) }
    var isFlySettling by remember { mutableStateOf(false) }
    var seatBurstTriggers by remember { mutableStateOf<Map<Int, Pair<RoomGift, Long>>>(emptyMap()) }
    var activeGiftCombo by remember { mutableStateOf<ActiveGiftComboState?>(null) }
    var activeVipBanner by remember { mutableStateOf<VipGiftBannerEvent?>(null) }
    var vipBannerQueue by remember { mutableStateOf<List<VipGiftBannerEvent>>(emptyList()) }

    LaunchedEffect(vipBannerQueue, activeVipBanner) {
        if (activeVipBanner == null && vipBannerQueue.isNotEmpty()) {
            activeVipBanner = vipBannerQueue.first()
            vipBannerQueue = vipBannerQueue.drop(1)
        }
    }

    suspend fun settlePendingItem(item: com.auralive.app.data.PendingGiftSettlement) {
        if (item.totalDiamonds <= 0L) {
            userPreferences.removePendingGiftSettlement(item.comboId)
            return
        }
        val settled = FirebaseRoomRepository.settleRoomGiftComboInFirestore(
            context = context,
            roomId = item.roomId,
            senderUid = item.senderUid,
            senderName = item.senderName,
            senderAvatarUrl = item.senderAvatarUrl,
            senderFrameId = item.senderFrameId,
            senderLevel = item.senderLevel,
            senderCountry = item.senderCountry,
            recipientNetworkIds = item.recipientNetworkIds,
            recipientUids = item.recipientUids,
            recipientNames = item.recipientNames,
            totalDiamonds = item.totalDiamonds,
            giftId = item.giftId,
            giftName = item.giftName,
            giftCount = item.giftCount,
            comboId = item.comboId
        )
        if (settled) {
            userPreferences.removePendingGiftSettlement(item.comboId)
            val targetRoomOwnerUid = rooms.firstOrNull { it.id == item.roomId }?.ownerUid
                ?: roomController.session.value?.takeIf { it.room.id == item.roomId }?.room?.ownerUid
            coroutineScope.launch(Dispatchers.IO) {
                FamilyRepository.creditGiftExpForSettlement(
                    context = context,
                    roomOwnerUid = targetRoomOwnerUid,
                    senderFamily = myFamilyDetail,
                    senderAuthUid = item.authUid,
                    recipientNetworkIds = item.recipientNetworkIds,
                    totalDiamonds = item.totalDiamonds
                )
            }
        }
    }

    suspend fun flushAllPendingGiftSettlements(targetAuthUid: String = AuthManager.currentAuthUid()) {
        val pendingList = userPreferences.getPendingGiftSettlements(targetAuthUid)
        for (item in pendingList) {
            settlePendingItem(item)
        }
    }

    fun settleActiveComboNow(comboToSettle: ActiveGiftComboState?) {
        val combo = comboToSettle ?: return
        coroutineScope.launch {
            val item = userPreferences.getPendingGiftSettlements(combo.authUid)
                .firstOrNull { it.comboId == combo.comboId } ?: return@launch
            settlePendingItem(item)
        }
    }

    fun enqueueOrUpdateSignalVipBanner(
        roomId: String,
        comboId: String,
        senderName: String,
        senderAvatarIndex: Int,
        senderAvatarUrl: String,
        senderFrameId: String?,
        senderVipLevel: Int,
        senderWealthLevel: Int,
        giftName: String,
        giftEmoji: String,
        giftIconUrl: String?,
        recipientName: String,
        count: Int,
        giftPattiUrl: String?
    ) {
        if (roomId.isBlank() || senderVipLevel <= 0) return
        val bannerKey = "signal_$comboId"
        val now = System.nanoTime()
        val active = activeVipBanner
        if (active != null && active.sourceBannerId == bannerKey) {
            if (count > active.count) {
                activeVipBanner = active.copy(count = count, revision = now)
            }
            return
        }
        val queuedMatch = vipBannerQueue.any { it.sourceBannerId == bannerKey }
        if (queuedMatch) {
            vipBannerQueue = vipBannerQueue.map { queued ->
                if (queued.sourceBannerId == bannerKey && count > queued.count) {
                    queued.copy(count = count, revision = now)
                } else queued
            }
            return
        }
        vipBannerQueue = vipBannerQueue + VipGiftBannerEvent(
            id = now,
            roomId = roomId,
            sourceBannerId = bannerKey,
            comboGroupId = null,
            revision = now,
            senderName = senderName.ifBlank { runtimeStr("You", "आप") },
            senderAvatarIndex = senderAvatarIndex,
            senderAvatarUrl = senderAvatarUrl,
            senderFrameSvga = ProfileStoreData.frameSvgaForId(senderFrameId),
            vipLevel = senderVipLevel,
            wealthLevel = senderWealthLevel.coerceAtLeast(1),
            giftName = giftName,
            giftEmoji = giftEmoji,
            giftIconUrl = giftIconUrl,
            count = count,
            recipientName = recipientName,
            giftPattiUrl = giftPattiUrl
        )
    }

    fun triggerRoomGiftAnimationAndPatti(
        session: RoomSessionState,
        gift: RoomGift,
        comboId: String,
        comboCount: Int,
        senderUid: String,
        senderNetworkId: String,
        senderName: String,
        senderPhotoUrl: String,
        senderAvatarIndex: Int,
        senderFrameId: String?,
        senderVipLevel: Int,
        senderLevel: Int,
        giftPattiUrl: String?,
        targetLabel: String,
        recipientPairs: List<Pair<String, String>>,
        isRemote: Boolean,
        isComboTap: Boolean
    ) {
        val myAuthUid = AuthManager.currentAuthUid()
        roomController.upsertSignalGiftChatMessage(
            comboId = comboId,
            senderName = senderName,
            gift = gift,
            count = comboCount,
            recipientName = targetLabel
        )
        val iconUrl = if (
            gift.mediaType == GiftMediaType.SVGA ||
            gift.mediaType == GiftMediaType.IMAGE ||
            gift.mediaType == GiftMediaType.MP4
        ) gift.mediaUrl else null
        enqueueOrUpdateSignalVipBanner(
            roomId = session.room.id,
            comboId = comboId,
            senderName = senderName,
            senderAvatarIndex = senderAvatarIndex,
            senderAvatarUrl = senderPhotoUrl,
            senderFrameId = senderFrameId,
            senderVipLevel = senderVipLevel,
            senderWealthLevel = senderLevel,
            giftName = gift.name,
            giftEmoji = gift.emoji,
            giftIconUrl = iconUrl,
            recipientName = targetLabel,
            count = comboCount,
            giftPattiUrl = giftPattiUrl
        )

        val now = System.nanoTime()
        val senderSeatNum = session.seatNumberForUidOrUserId(senderUid, senderNetworkId, myAuthUid)
        val targetSeatsNow = recipientPairs.map { (recUid, recNetId) ->
            session.seatNumberForUidOrUserId(recUid, recNetId, myAuthUid)
        }
        if (isComboTap && gift.mediaType != GiftMediaType.MP4) {
            if (activeLaunchGift == null) {
                pendingStageAfterLaunch = null
                pendingFlyAfterStage = null
                activeStageGift = ActiveStageGift(
                    id = now,
                    gift = gift,
                    senderName = senderName,
                    targetLabel = targetLabel
                )
            }
            currentFlyWave = FlyGiftBurst(
                id = now + 1L,
                gift = gift,
                fromSenderDirect = true,
                senderSeatNumber = senderSeatNum,
                isRemoteSender = isRemote,
                targetSeatNumbers = targetSeatsNow
            )
        } else {
            pendingFlyAfterStage = PendingFlyWave(
                gift = gift,
                fromSenderDirect = false,
                senderSeatNumber = senderSeatNum,
                isRemoteSender = isRemote,
                recipientTargets = recipientPairs
            )
            pendingStageAfterLaunch = ActiveStageGift(
                id = now,
                gift = gift,
                senderName = senderName,
                targetLabel = targetLabel
            )
            activeLaunchGift = ActiveLaunchGift(
                id = now,
                gift = gift,
                senderSeatNumber = senderSeatNum,
                isRemoteSender = isRemote
            )
        }
    }

    fun buildGiftSignalPayload(
        roomId: String,
        eventId: String,
        comboId: String,
        comboCount: Int,
        gift: RoomGift,
        senderProfile: UserProfile,
        senderName: String,
        myAuthUid: String,
        recipients: List<RoomParticipant>,
        targetLabel: String,
        isAll: Boolean,
        isSelf: Boolean
    ): JSONObject {
        val normalizedRecNets = recipients.map {
            if (it.userId == RoomController.LOCAL_USER_ID) myAuthUid else it.userId
        }
        return JSONObject().apply {
            put("roomId", roomId)
            put("eventId", eventId)
            put("comboId", comboId)
            put("comboCount", comboCount)
            put("senderUid", senderProfile.uid)
            put("senderNetworkId", myAuthUid)
            put("senderName", senderName)
            put("senderPhoto", senderProfile.avatarUrl)
            put("senderAvatarIndex", senderProfile.avatarIndex)
            put("senderFrameId", senderProfile.equippedFrameId.orEmpty())
            put("senderVipLevel", if (senderProfile.vipHideBadge) 0 else senderProfile.vipLevel)
            put("senderLevel", senderProfile.level)
            put(
                "giftPattiUrl",
                ProfileStoreData.shopItemById(senderProfile.equippedGiftPattiId)?.frameAssetName.orEmpty()
            )
            put("recipientUids", JSONArray(recipients.map { it.uid }))
            put("recipientNetworkIds", JSONArray(normalizedRecNets))
            put("targetLabel", targetLabel)
            put("isAll", isAll)
            put("isSelf", isSelf)
            put("giftId", gift.id)
            put("giftName", gift.name)
            put("giftEmoji", gift.emoji)
            put("giftMediaUrl", gift.mediaUrl.orEmpty())
            put("giftMediaType", gift.mediaType.name)
            put("giftPrice", gift.priceDiamonds)
        }
    }

    LaunchedEffect(pendingGiftEventTrigger.size) {
        while (pendingGiftEventTrigger.isNotEmpty()) {
            val event = pendingGiftEventTrigger.removeAt(0)
            val session = roomController.session.value ?: continue
            val p = event.payload
            val roomId = p.optString("roomId", session.room.id)
            if (roomId != session.room.id) continue

            val giftId = p.optString("giftId")
            val mediaTypeStr = p.optString("giftMediaType", "SVGA")
            val mediaType = GiftMediaType.entries.firstOrNull {
                it.name.equals(mediaTypeStr, ignoreCase = true)
            } ?: GiftMediaType.SVGA
            val gift = RoomGiftCatalog.giftById(giftId) ?: RoomGift(
                id = giftId.ifBlank { "sig_gift_${p.optString("giftName")}" },
                name = p.optString("giftName").ifBlank { "Gift" },
                priceDiamonds = p.optInt("giftPrice", 0),
                emoji = p.optString("giftEmoji").ifBlank { "🎁" },
                mediaType = mediaType,
                mediaUrl = p.optString("giftMediaUrl").ifBlank { null }
            )
            if (gift.mediaType == GiftMediaType.MP4 && !gift.mediaUrl.isNullOrBlank()) {
                val url = gift.mediaUrl.trim()
                if (url.startsWith("http://", true) || url.startsWith("https://", true)) {
                    com.auralive.app.ui.components.RoomEntryVideoPrefetcher.prefetch(context, url)
                }
            }
            val comboId = p.optString("comboId").ifBlank {
                event.eventId.ifBlank { "${System.nanoTime()}" }
            }
            val comboCount = p.optInt("comboCount", 1).coerceAtLeast(1)
            val senderUid = p.optString("senderUid", event.publisherId)
            val senderNetworkId = p.optString("senderNetworkId")
            val senderName = p.optString("senderName").ifBlank { "User" }
            val senderPhoto = p.optString("senderPhoto")
            val senderAvatarIndex = p.optInt("senderAvatarIndex", 0)
            val senderFrameId = p.optString("senderFrameId").ifBlank { null }
            val senderVipLevel = p.optInt("senderVipLevel", 0)
            val senderLevel = p.optInt("senderLevel", 1)
            val giftPattiUrl = p.optString("giftPattiUrl").ifBlank { null }
            val targetLabel = p.optString("targetLabel").ifBlank { "All" }

            val recUidArr = p.optJSONArray("recipientUids") ?: JSONArray()
            val recNetArr = p.optJSONArray("recipientNetworkIds") ?: JSONArray()
            val maxRec = maxOf(recUidArr.length(), recNetArr.length())
            val recPairs = List(maxRec) { idx ->
                recUidArr.optString(idx) to recNetArr.optString(idx)
            }

            val myAuthUid = AuthManager.currentAuthUid()
            val isRemote = senderNetworkId != myAuthUid
            triggerRoomGiftAnimationAndPatti(
                session = session,
                gift = gift,
                comboId = comboId,
                comboCount = comboCount,
                senderUid = senderUid,
                senderNetworkId = senderNetworkId,
                senderName = senderName,
                senderPhotoUrl = senderPhoto,
                senderAvatarIndex = senderAvatarIndex,
                senderFrameId = senderFrameId,
                senderVipLevel = senderVipLevel,
                senderLevel = senderLevel,
                giftPattiUrl = giftPattiUrl,
                targetLabel = targetLabel,
                recipientPairs = recPairs,
                isRemote = isRemote,
                isComboTap = comboCount > 1 && gift.mediaType != GiftMediaType.MP4
            )
        }
    }

    LaunchedEffect(
        flyWaveQueue,
        currentFlyWave,
        isFlySettling,
        activeLaunchGift,
        activeStageGift,
        activeRoomSession?.room?.id
    ) {
        if (activeLaunchGift == null &&
            activeStageGift == null &&
            currentFlyWave == null &&
            !isFlySettling &&
            flyWaveQueue.isNotEmpty() &&
            activeRoomSession != null
        ) {
            val nextWave = flyWaveQueue.first()
            flyWaveQueue = flyWaveQueue.drop(1)
            val myAuthUid = AuthManager.currentAuthUid()
            val seatNums = nextWave.recipientTargets.map { (recUid, recNetId) ->
                activeRoomSession?.seatNumberForUidOrUserId(recUid, recNetId, myAuthUid)
            }
            currentFlyWave = FlyGiftBurst(
                id = System.nanoTime(),
                gift = nextWave.gift,
                fromSenderDirect = nextWave.fromSenderDirect,
                senderSeatNumber = nextWave.senderSeatNumber,
                isRemoteSender = nextWave.isRemoteSender,
                targetSeatNumbers = seatNums
            )
        }
    }

    val audioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }
    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED
        )
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasAudioPermission = granted
        if (granted) {
            musicPlayer.loadDeviceSongs()
        } else {
            Toast.makeText(
                context,
                runtimeStr(
                    "Audio permission is required to view songs",
                    "गाने दिखाने के लिए ऑडियो अनुमति ज़रूरी है"
                ),
                Toast.LENGTH_LONG
            ).show()
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val feedback = roomController.toggleMyMic()
            if (feedback != null) {
                Toast.makeText(context, feedback, Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(
                context,
                runtimeStr(
                    "Mic permission is required to speak",
                    "बोलने के लिए माइक अनुमति ज़रूरी है"
                ),
                Toast.LENGTH_LONG
            ).show()
        }
    }

    fun toggleMyMicWithPermission() {
        val currentSession = activeRoomSession ?: return
        val mySeat = currentSession.seats.firstOrNull { it.occupant?.userId == RoomController.LOCAL_USER_ID }
        if (mySeat == null) {
            Toast.makeText(
                context,
                runtimeStr("Take an empty seat first", "पहले किसी खाली सीट पर बैठें"),
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        val isTurningOn = !(mySeat.occupant?.isMicOn == true)
        if (isTurningOn &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED
        ) {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        } else {
            val feedback = roomController.toggleMyMic()
            if (feedback != null) {
                Toast.makeText(context, feedback, Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Firebase-backed DM threads (realtime across phones) merged with local threads.
    val myAuthUid = com.auralive.app.auth.AuthManager.currentAuthUid()
    LaunchedEffect(activeRoomSession?.room?.id, myFamilyDetail?.id, myAuthUid) {
        val fam = myFamilyDetail ?: return@LaunchedEffect
        val room = activeRoomSession?.room ?: return@LaunchedEffect
        val isFamilyRoom = room.ownerUid == fam.leaderAuthUid ||
            fam.adminAuthUids.contains(room.ownerUid) ||
            (fam.leaderUid.isNotBlank() && room.ownerId == fam.leaderUid)
        if (!isFamilyRoom || myAuthUid.isBlank()) return@LaunchedEffect

        while (true) {
            delay(60_000L)
            val curSession = roomController.session.value ?: break
            if (curSession.room.id != room.id) break
            val micOn = curSession.seats.firstOrNull {
                it.occupant?.userId == RoomController.LOCAL_USER_ID
            }?.occupant?.isMicOn == true
            FamilyRepository.tickLocalFamilyRoomMinutes(context, myAuthUid, micOn)
        }
    }
    var remoteChatThreads by remember { mutableStateOf<List<ChatThread>>(emptyList()) }
    LaunchedEffect(myAuthUid) {
        if (myAuthUid.isNotBlank()) {
            val remoteBlocked = FirebaseRoomRepository.fetchMyBlockedUsers(context)
            if (remoteBlocked.isNotEmpty()) {
                userPreferences.replaceBlockedUsers(remoteBlocked)
            }
        }
    }
    DisposableEffect(myAuthUid) {
        val registration = FirebaseRoomRepository.observeMyDirectChatThreads(
            context = context,
            myUid = myAuthUid
        ) { threads -> remoteChatThreads = threads }
        onDispose { registration?.remove() }
    }
    val allChatThreads = remember(chatThreads, remoteChatThreads, blockedAuthUids, blockedNumericUids) {
        val localByUser = chatThreads.associateBy { it.userId }
        val mergedRemote = remoteChatThreads.map { r ->
            val l = localByUser[r.userId]
            if (l != null) {
                r.copy(
                    avatarUrl = r.avatarUrl.ifBlank { l.avatarUrl },
                    equippedFrameId = r.equippedFrameId ?: l.equippedFrameId,
                    equippedBubbleId = r.equippedBubbleId ?: l.equippedBubbleId,
                    uid = r.uid.ifBlank { l.uid }
                )
            } else {
                r
            }
        }
        (mergedRemote + chatThreads)
            .distinctBy { it.userId }
            .filterNot { t ->
                t.userId in blockedAuthUids || (t.uid.isNotBlank() && t.uid in blockedNumericUids)
            }
    }

    val latestChatThreads by rememberUpdatedState(allChatThreads)
    val latestModerationMap by rememberUpdatedState(roomModerationMap)
    val currentChatUserId = navBackStackEntry?.arguments?.getString("userId")
    val latestRoute by rememberUpdatedState(currentRoute)
    val latestChatUserId by rememberUpdatedState(currentChatUserId)

    var officialMessages by remember { mutableStateOf<List<OfficialMessageRecord>>(emptyList()) }
    var officialFetchedSessionKey by remember { mutableStateOf("") }
    var isFetchingOfficial by remember { mutableStateOf(false) }
    val officialPrefs = remember(context) {
        context.applicationContext.getSharedPreferences("aura_official_msg_seen", android.content.Context.MODE_PRIVATE)
    }
    var lastSeenOfficialMs by remember(currentProfile.uid) {
        val key = "seen_${currentProfile.uid.ifBlank { "default" }}"
        mutableStateOf(officialPrefs.getLong(key, 0L))
    }
    val officialUnreadCount = remember(officialMessages, lastSeenOfficialMs) {
        officialMessages.count { it.createdAtMs > lastSeenOfficialMs }
    }

    val unreadChatsCount = remember(allChatThreads, officialUnreadCount) {
        allChatThreads.count { it.unreadCount > 0 } + officialUnreadCount
    }

    fun loadOfficialMessagesOnceIfNeeded() {
        val sessionKey = "${myAuthUid}_${currentProfile.uid}"
        if (myAuthUid.isBlank() || isFetchingOfficial || officialFetchedSessionKey == sessionKey) return
        isFetchingOfficial = true
        coroutineScope.launch {
            try {
                val msgs = FirebaseRoomRepository.fetchOfficialMessages(
                    context = context,
                    myUid = currentProfile.uid,
                    myCountry = currentProfile.country,
                    isAgencyMember = agencyState.joinedAgencyCode.isNotBlank() ||
                        agencyState.joinedAgencyName.isNotBlank()
                )
                officialMessages = msgs
                officialFetchedSessionKey = sessionKey
            } finally {
                isFetchingOfficial = false
            }
        }
    }

    // Har nayi purchase Firestore me union hoti hai, taaki dusre phone par Backpack bhara mile.
    LaunchedEffect(backpackItemIds, myAuthUid) {
        if (myAuthUid.isNotBlank() && backpackItemIds.isNotEmpty()) {
            FirebaseRoomRepository.addBackpackItemsToFirestore(context, backpackItemIds)
        }
    }

    LaunchedEffect(Unit) {
        launch { AppSettings.loadOnce(context) }
        com.auralive.app.data.AppIconManager.initFromDisk(context)
        launch { com.auralive.app.data.AppIconManager.syncInBackground(context) }
        CloudflareR2Uploader.initDiskCache(context)
        CloudflareR2Uploader.readCachedR2Catalog(context)?.let { cachedCatalog ->
            ProfileStoreData.mergeRemoteCatalog(cachedCatalog)
            RoomGiftCatalog.mergeRemoteGifts(cachedCatalog.publicItems + cachedCatalog.hiddenItems)
        }
        val cachedEmojis = CloudflareR2Uploader.readCachedEmojiCatalog(context)
        if (cachedEmojis.isNotEmpty()) {
            RoomEmojiCatalog.mergeRemote(cachedEmojis)
        }
        val cachedVip = CloudflareR2Uploader.readCachedVipCatalog(context)
        if (cachedVip.isNotEmpty()) {
            ProfileStoreData.mergeVipAssets(cachedVip)
            userPreferences.syncVipBackpackItems(currentProfile.vipLevel)
        }
        val cachedLevel = CloudflareR2Uploader.readCachedLevelCatalog(context)
        if (cachedLevel.isNotEmpty()) {
            ProfileStoreData.mergeLevelAssets(cachedLevel)
        }
        val cachedFamily = CloudflareR2Uploader.readCachedFamilyCatalog(context)
        if (cachedFamily.isNotEmpty()) {
            ProfileStoreData.mergeFamilyAssets(cachedFamily)
        }
        CloudflareR2Uploader.fetchR2Catalog()?.let { catalog ->
            ProfileStoreData.mergeRemoteCatalog(catalog)
            RoomGiftCatalog.mergeRemoteGifts(catalog.publicItems + catalog.hiddenItems)
        }
        RoomEmojiCatalog.mergeRemote(CloudflareR2Uploader.fetchEmojiCatalog())
        val freshVip = CloudflareR2Uploader.fetchVipCatalog(forceRefresh = true)
        if (freshVip.isNotEmpty()) {
            ProfileStoreData.mergeVipAssets(freshVip)
            userPreferences.syncVipBackpackItems(currentProfile.vipLevel)
        }
        val freshLevel = CloudflareR2Uploader.fetchLevelCatalog(forceRefresh = true)
        if (freshLevel.isNotEmpty()) {
            ProfileStoreData.mergeLevelAssets(freshLevel)
        }
        val freshFamily = CloudflareR2Uploader.fetchFamilyCatalog(forceRefresh = true)
        if (freshFamily.isNotEmpty()) {
            ProfileStoreData.mergeFamilyAssets(freshFamily)
        }
    }

    LaunchedEffect(currentProfile.vipLevel) {
        if (currentProfile.vipLevel > 0) {
            userPreferences.syncVipBackpackItems(currentProfile.vipLevel)
        }
    }

    LaunchedEffect(currentProfile.isLoggedIn) {
        if (!currentProfile.isLoggedIn) {
            rooms = emptyList()
            rankedUsers = emptyList()
            rankedFamilies = emptyList()
            myFamilyDetail = null
            return@LaunchedEffect
        }
        launch { AppSettings.loadOnce(context) }
        voiceEngine.prewarm()
        // Recover and commit any interrupted gift combo before pulling authoritative Firestore snapshot.
        flushAllPendingGiftSettlements()
        val fbUser = FirebaseRoomRepository.ensureOrFetchFirestoreUser(
            context = context,
            fallbackName = currentProfile.name,
            fallbackPhotoUrl = currentProfile.avatarUrl,
            email = currentProfile.email
        )
        if (fbUser != null) {
            if (fbUser.isBanned) {
                Toast.makeText(
                    context,
                    runtimeStr("Your account has been banned", "आपका अकाउंट बैन कर दिया गया है"),
                    Toast.LENGTH_LONG
                ).show()
                AuthManager.signOut(context)
                userPreferences.clearSession()
                navController.navigate(Screen.Login.route) {
                    popUpTo(0) { inclusive = true }
                }
                return@LaunchedEffect
            }
            // Auto-repair legacy profiles where equippedEntryId exists but URL was never saved.
            var resolvedEntryUrl = fbUser.equippedEntryUrl
            var resolvedEntryType = fbUser.equippedEntryType
            val repairKey = "${fbUser.ownerUid}:${fbUser.equippedEntryId.orEmpty()}"
            if (resolvedEntryUrl.isBlank() &&
                !fbUser.equippedEntryId.isNullOrBlank() &&
                !repairedEntryKeys.contains(repairKey)
            ) {
                repairedEntryKeys.add(repairKey)
                ProfileStoreData.ensureRemoteCatalogLoaded()
                resolvedEntryUrl = ProfileStoreData.entryUrlForId(fbUser.equippedEntryId).orEmpty()
                resolvedEntryType = RoomController.normalizeEntryMediaType(
                    resolvedEntryUrl,
                    fbUser.equippedEntryType
                )
                if (resolvedEntryUrl.isNotBlank()) {
                    FirebaseRoomRepository.saveUserProfile(
                        context = context,
                        ownerUid = fbUser.ownerUid,
                        name = fbUser.name,
                        avatarUrl = fbUser.avatarUrl,
                        equippedEntryId = fbUser.equippedEntryId.orEmpty(),
                        equippedEntryUrl = resolvedEntryUrl,
                        equippedEntryType = resolvedEntryType
                    )
                    android.util.Log.d(
                        "AuraEntryEvent",
                        "Repaired missing equipped entry URL: id=${fbUser.equippedEntryId}, url=$resolvedEntryUrl"
                    )
                }
            }
            userPreferences.applyRemoteFirestoreSnapshot(
                uid = fbUser.ownerUid,
                country = fbUser.country,
                name = fbUser.name,
                avatarUrl = fbUser.avatarUrl,
                coins = fbUser.coin,
                diamonds = fbUser.diamond,
                level = fbUser.level,
                wealthXp = fbUser.wealthXp,
                isBanned = fbUser.isBanned,
                myRoomId = fbUser.myRoomId,
                equippedFrameId = fbUser.equippedFrameId,
                equippedEntryId = fbUser.equippedEntryId,
                equippedBubbleId = fbUser.equippedBubbleId,
                equippedGiftPattiId = fbUser.equippedGiftPattiId,
                username = fbUser.username,
                equippedEntryUrl = resolvedEntryUrl,
                equippedEntryType = resolvedEntryType,
                coverUrl = fbUser.coverUrl,
                bio = fbUser.bio,
                noblePoints = fbUser.noblePoints,
                remoteVipLevel = fbUser.grantedVipLevel ?: 0,
                equippedProfileCardId = fbUser.equippedProfileCardId
            )
            // Bought frames/entries/bubbles/pattis/wallpapers dusre phone par bhi wapas milein.
            val activeVipLvl = maxOf(currentProfile.vipLevel, fbUser.grantedVipLevel ?: 0)
            val equippedIds = setOfNotNull(
                fbUser.equippedFrameId,
                fbUser.equippedEntryId,
                fbUser.equippedBubbleId,
                fbUser.equippedGiftPattiId,
                fbUser.equippedProfileCardId?.takeIf { it.isNotBlank() }
            ).filter { it.isNotBlank() }.toSet()
            userPreferences.mergeBackpackItems(
                (fbUser.backpackItemIds + equippedIds)
                    .filterNot { ProfileStoreData.isVipCosmeticForOtherTier(it, activeVipLvl) }
                    .toSet()
            )
            userPreferences.syncOwnedShopMeta(fbUser.ownedShopItems)
            userPreferences.syncVipBackpackItems(activeVipLvl)
            val missingEquipped = equippedIds.filterNot { it in fbUser.backpackItemIds }.toSet()
            if (missingEquipped.isNotEmpty()) {
                FirebaseRoomRepository.addBackpackItemsToFirestore(context, missingEquipped)
            }
            // Preload equipped entry media before the user enters a room so it starts instantly.
            if (resolvedEntryUrl.isNotBlank()) {
                RoomEntryVideoPrefetcher.prefetch(context, resolvedEntryUrl)
            }
            val snap = FirebaseRoomRepository.fetchSnapshot(
                context = context,
                ownerUid = fbUser.ownerUid,
                country = fbUser.country
            )
            if (snap != null) {
                if (snap.myRoomId.isNotBlank() && currentProfile.myRoomId != snap.myRoomId) {
                    userPreferences.setMyRoomId(snap.myRoomId)
                }
                rooms = snap.rooms
                userPreferences.replaceSavedRooms(snap.rooms)
                userPreferences.saveRoomModerations(snap.moderationMap)
            }
            val loadedFam = FamilyRepository.fetchMyFamilyDetail(context)
            myFamilyDetail = loadedFam
            userPreferences.syncCachedFamilySummary(loadedFam)
            // Load Admin Panel shop items, banners, and notices.
            val adminShop = FirebaseRoomRepository.fetchAdminShopItems(context)
            if (adminShop.isNotEmpty()) {
                ProfileStoreData.mergeAdminShopItems(adminShop)
                RoomGiftCatalog.mergeAdminGifts(adminShop)
            }
            val remoteBanners = FirebaseRoomRepository.fetchAdminBanners(context)
            adminBanners = remoteBanners.mapIndexed { idx, b ->
                BannerItem(
                    id = 1000 + idx,
                    title = b.title,
                    subtitle = "",
                    badge = "",
                    gradientColors = listOf(Color(0xFF9333EA), Color(0xFFEC4899)),
                    imageUrl = b.photoUrl,
                    clickAction = b.clickAction,
                    clickValue = b.clickValue,
                    country = b.country
                )
            }
            val remoteNotices = FirebaseRoomRepository.fetchAdminNotices(context)
            val myCountry = fbUser.country.ifBlank { currentProfile.country }.trim()
            val matchingNotices = remoteNotices.filter { n ->
                n.showTo.equals("all", true) ||
                    myCountry.isBlank() ||
                    n.showTo.equals(myCountry, true)
            }
            adminNotices = matchingNotices
            val firstPopup = matchingNotices.firstOrNull {
                it.showWhere.equals("popup", true) && !shownPopupNoticeIds.contains(it.id)
            }
            if (firstPopup != null) {
                shownPopupNoticeIds.add(firstPopup.id)
                activePopupNotice = firstPopup
            }
        }
    }

    DisposableEffect(currentProfile.isLoggedIn, currentProfile.country, currentProfile.uid) {
        if (!currentProfile.isLoggedIn || currentProfile.uid.isBlank()) {
            mySellerProfile = null
            return@DisposableEffect onDispose {}
        }
        val roomsHandle = FirebaseRoomRepository.observeRooms(context, currentProfile.country) { remoteRooms, modMap ->
            rooms = remoteRooms
            remoteRooms.firstOrNull { it.id == activeRoomSession?.room?.id }?.let { latestRoom ->
                if (latestRoom.isBlocked) {
                    onForcedRoomExit("Ye room admin dwara band kar diya gaya hai")
                } else {
                    roomController.syncRoomMetadata(latestRoom)
                }
            }
            coroutineScope.launch {
                userPreferences.replaceSavedRooms(remoteRooms)
                userPreferences.saveRoomModerations(modMap)
            }
        }
        val ownUserReg = FirebaseRoomRepository.observeOwnUserLive(context) { liveUser ->
            if (liveUser.isBanned) {
                onForcedRoomExit(
                    runtimeStr("Your account has been banned", "आपका अकाउंट बैन कर दिया गया है")
                )
                coroutineScope.launch {
                    AuthManager.signOut(context)
                    userPreferences.clearSession()
                    navController.navigate(Screen.Login.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
                return@observeOwnUserLive
            }
            coroutineScope.launch {
                userPreferences.applyRemoteFirestoreSnapshot(
                    uid = liveUser.ownerUid,
                    country = liveUser.country,
                    name = liveUser.name,
                    avatarUrl = liveUser.avatarUrl,
                    coins = liveUser.coin,
                    diamonds = liveUser.diamond,
                    level = liveUser.level,
                    wealthXp = liveUser.wealthXp,
                    isBanned = false,
                    myRoomId = liveUser.myRoomId,
                    equippedFrameId = liveUser.equippedFrameId,
                    equippedEntryId = liveUser.equippedEntryId,
                    equippedBubbleId = liveUser.equippedBubbleId,
                    equippedGiftPattiId = liveUser.equippedGiftPattiId,
                    username = liveUser.username,
                    equippedEntryUrl = liveUser.equippedEntryUrl,
                    equippedEntryType = liveUser.equippedEntryType,
                    coverUrl = liveUser.coverUrl,
                    bio = liveUser.bio,
                    noblePoints = liveUser.noblePoints,
                    remoteVipLevel = liveUser.grantedVipLevel ?: 0
                )
                userPreferences.mergeBackpackItems(liveUser.backpackItemIds)
                userPreferences.syncOwnedShopMeta(liveUser.ownedShopItems)
            }
        }
        val grantsListener = FirebaseRoomRepository.observeUserGrants(context, currentProfile.uid) { grantedIds, specialUid, vipLevel ->
            coroutineScope.launch {
                userPreferences.mergeAdminGrantedItems(
                    grantedIds = grantedIds,
                    grantedSpecialUid = specialUid,
                    grantedVipLevel = vipLevel
                )
            }
        }
        val leaderboardListeners = FirebaseRoomRepository.observeLeaderboardData(
            context = context,
            country = currentProfile.country,
            onRoomStatsLoaded = { stats -> roomStatsMap = stats }
        ) { usersList, familiesList ->
            rankedUsers = usersList
            rankedFamilies = familiesList
        }
        val sellerReg = FirebaseRoomRepository.observeMySellerLive(
            context = context,
            numericUid = currentProfile.uid
        ) { seller ->
            mySellerProfile = seller
        }
        onDispose {
            FirebaseRoomRepository.removeRoomsObserver(roomsHandle)
            runCatching { ownUserReg?.remove() }
            runCatching { sellerReg?.remove() }
            FirebaseRoomRepository.removeUserGrantsObserver(context, currentProfile.uid, grantsListener)
            FirebaseRoomRepository.removeLeaderboardObserver(leaderboardListeners)
        }
    }

    var lastSyncedEconomyKey by remember { mutableStateOf("") }
    LaunchedEffect(
        currentProfile.isLoggedIn,
        currentProfile.uid,
        currentProfile.country,
        currentProfile.level,
        currentProfile.wealthXp,
        currentProfile.followers,
        currentProfile.equippedFrameId
    ) {
        if (!currentProfile.isLoggedIn || currentProfile.uid.isBlank()) {
            lastSyncedEconomyKey = ""
            return@LaunchedEffect
        }
        val economyKey = "${currentProfile.uid}|${currentProfile.country}|${currentProfile.level}|${currentProfile.wealthXp}|${currentProfile.followers}|${currentProfile.equippedFrameId.orEmpty()}"
        if (lastSyncedEconomyKey == economyKey) return@LaunchedEffect
        lastSyncedEconomyKey = economyKey
        FirebaseRoomRepository.syncUserEconomyStats(
            context = context,
            ownerUid = currentProfile.uid,
            name = currentProfile.name,
            avatarUrl = currentProfile.avatarUrl,
            equippedFrameId = currentProfile.equippedFrameId,
            level = currentProfile.level,
            wealthXp = currentProfile.wealthXp,
            followersCount = currentProfile.followers,
            country = currentProfile.country
        )
    }

    fun findMyRoom(): LiveRoom? {
        val byProfileId = currentProfile.myRoomId.takeIf { it.isNotBlank() }
            ?.let { rid ->
                rooms.firstOrNull {
                    it.id == rid && (it.ownerId == RoomController.LOCAL_USER_ID || it.isUserCreated)
                }
            }
        if (byProfileId != null) return byProfileId
        return rooms.firstOrNull {
            it.ownerId == RoomController.LOCAL_USER_ID || it.isUserCreated
        }
    }

    fun persistOwnedRoomModerationOnLeave(session: RoomSessionState?) {
        val closingRoom = session?.room ?: return
        val isOwnedByMe = closingRoom.ownerId == RoomController.LOCAL_USER_ID ||
            closingRoom.isUserCreated ||
            (closingRoom.id == currentProfile.myRoomId && !closingRoom.ownerId.startsWith("owner_"))
        if (!isOwnedByMe) return

        // Owner leaving does NOT turn the room OFF: other seated/audience users keep it LIVE.
        // FirebaseRoomRepository.leaveRoomPresence closes the room only when the last occupant leaves.
        coroutineScope.launch(Dispatchers.IO) {
            val updatedMod = RoomModerationState(
                adminIds = session.adminIds,
                blockedUsers = session.blockedUsers,
                joinedMemberIds = session.joinedMemberIds,
                savedMembers = session.allMembers()
            )
            userPreferences.saveRoomModeration(closingRoom.id, updatedMod)
            FirebaseRoomRepository.saveRoomMembersAndModeration(
                context = context,
                roomId = closingRoom.id,
                ownerId = closingRoom.ownerId,
                members = updatedMod.savedMembers,
                moderation = updatedMod
            )
        }
    }

    fun toggleFollowEverywhere(targetUserId: String, targetName: String) {
        if (targetUserId.isBlank() || targetUserId == RoomController.LOCAL_USER_ID) return
        val willFollow = !followedUserIds.contains(targetUserId)
        coroutineScope.launch {
            userPreferences.toggleFollowUser(targetUserId)
            FirebaseRoomRepository.setFollowingRemote(
                context = context,
                targetUid = targetUserId,
                targetName = targetName,
                follow = willFollow
            )
            if (willFollow && activeRoomSession != null) {
                roomController.postSystemNotice(
                    "${currentProfile.name.ifBlank { "User" }} followed $targetName"
                )
            }
        }
    }

    fun persistRoomChanges(updated: LiveRoom) {
        rooms = rooms.map { if (it.id == updated.id) updated else it }
        coroutineScope.launch {
            userPreferences.upsertSavedRoom(updated)
            val mod = latestModerationMap[updated.id] ?: RoomModerationState()
            val members = activeRoomSession?.takeIf { it.room.id == updated.id }?.allMembers() ?: mod.savedMembers
            FirebaseRoomRepository.saveRoom(
                context = context,
                room = updated,
                ownerUid = currentProfile.uid.ifBlank { updated.ownerUid },
                members = members,
                moderation = mod
            )
        }
    }

    fun syncEquippedFrameEverywhere(nextFrameId: String?) {
        val patchedProfile = currentProfile.copy(equippedFrameId = nextFrameId)
        roomController.updateLocalUserProfile(patchedProfile)
        findMyRoom()?.let { ownedRoom ->
            persistRoomChanges(ownedRoom.copy(hostFrameId = nextFrameId))
        }
        coroutineScope.launch {
            FirebaseRoomRepository.saveUserProfile(
                context = context,
                ownerUid = patchedProfile.uid.ifBlank { "1001" },
                name = patchedProfile.name,
                avatarUrl = patchedProfile.avatarUrl,
                equippedFrameId = nextFrameId.orEmpty()
            )
        }
    }

    var mixingSongId by remember { mutableStateOf<Long?>(null) }
    var mixingPaused by remember { mutableStateOf(false) }
    var mixingRestartSeq by remember { mutableStateOf(0) }

    LaunchedEffect(audioMixingCompletedToken) {
        if (audioMixingCompletedToken == 0L) return@LaunchedEffect
        val session = activeRoomSession ?: return@LaunchedEffect
        val room = session.room
        val myAuthUid = AuthManager.currentAuthUid()
        val seated = session.seatNumberOf(RoomController.LOCAL_USER_ID) != null
        val isMyMusic = currentSong != null || room.musicStartedByUid == myAuthUid
        if (!isMyMusic) return@LaunchedEffect

        if (seated && songs.isNotEmpty() && currentSong != null) {
            // Auto-play next track in playlist order so music keeps playing continuously.
            mixingSongId = null
            mixingPaused = false
            musicPositionMs = 0L
            musicDurationMs = 0L
            mixingRestartSeq += 1
            musicPlayer.playNext()
        } else {
            musicPlayer.stopAndClear()
            voiceEngine.stopAudioMixing()
            mixingSongId = null
            mixingPaused = false
            musicPositionMs = 0L
            musicDurationMs = 0L
            isMusicBarVisible = false
            roomController.updateRoomMusic("", "", false, "", "")
            publishMusicStateSignal(
                roomId = room.id,
                title = "",
                artist = "",
                isPlaying = false,
                startedBy = "",
                startedByUid = "",
                startedByNumericUid = "",
                volume = musicVolume
            )
        }
    }

    LaunchedEffect(
        currentSong?.id,
        currentSong?.title,
        currentSong?.artist,
        isMusicPlaying,
        mixingRestartSeq,
        activeRoomSession?.room?.id,
        activeRoomSession?.room?.musicStartedByUid,
        activeRoomSession?.room?.isMusicActive,
        activeRoomSession?.seatNumberOf(RoomController.LOCAL_USER_ID)
    ) {
        val session = activeRoomSession
        if (session == null) {
            voiceEngine.stopAudioMixing()
            mixingSongId = null
            mixingPaused = false
            musicPositionMs = 0L
            musicDurationMs = 0L
            return@LaunchedEffect
        }
        val room = session.room
        val song = currentSong
        val myAuthUid = AuthManager.currentAuthUid()
        val seated = session.seatNumberOf(RoomController.LOCAL_USER_ID) != null

        // Another user is playing room music: my device must not keep mixing anything.
        val remoteOwnsMusic = room.isMusicActive &&
            room.musicStartedByUid.isNotBlank() &&
            room.musicStartedByUid != myAuthUid
        if (remoteOwnsMusic) {
            voiceEngine.stopAudioMixing()
            mixingSongId = null
            mixingPaused = false
            musicPlayer.stopAndClear()
            return@LaunchedEffect
        }

        if (song == null || !seated) {
            val wasMixingOwned = mixingSongId != null || room.musicStartedByUid == myAuthUid
            if (song != null && !seated) musicPlayer.stopAndClear()
            voiceEngine.stopAudioMixing()
            mixingSongId = null
            mixingPaused = false
            musicPositionMs = 0L
            musicDurationMs = 0L
            isMusicBarVisible = false
            if (wasMixingOwned && room.activeMusicTitle.isNotBlank()) {
                roomController.updateRoomMusic("", "", false, "", "")
                publishMusicStateSignal(
                    roomId = room.id,
                    title = "",
                    artist = "",
                    isPlaying = false,
                    startedBy = "",
                    startedByUid = "",
                    startedByNumericUid = "",
                    volume = musicVolume
                )
            }
            return@LaunchedEffect
        }

        if (mixingSongId != song.id) {
            // Copy the MediaStore song to app cache because Agora needs an absolute file path.
            val localPath = withContext(Dispatchers.IO) { musicPlayer.localFilePathFor(song) }
            if (localPath != null) {
                voiceEngine.startAudioMixing(localPath, loop = false)
                mixingSongId = song.id
                mixingPaused = false
                musicPositionMs = 0L
                musicDurationMs = song.durationMs
            }
        } else if (isMusicPlaying && mixingPaused) {
            voiceEngine.resumeAudioMixing()
            mixingPaused = false
        } else if (!isMusicPlaying && !mixingPaused) {
            voiceEngine.pauseAudioMixing()
            mixingPaused = true
        }
        voiceEngine.setAudioMixingVolume((musicVolume * 100).toInt())

        val starter = currentProfile.name.ifBlank { "Host" }
        musicStartedByNumericUid = currentProfile.uid
        roomController.updateRoomMusic(
            title = song.title,
            artist = song.artist,
            isPlaying = isMusicPlaying,
            startedBy = starter,
            startedByUid = myAuthUid
        )
        publishMusicStateSignal(
            roomId = room.id,
            title = song.title,
            artist = song.artist,
            isPlaying = isMusicPlaying,
            startedBy = starter,
            startedByUid = myAuthUid,
            startedByNumericUid = currentProfile.uid,
            volume = musicVolume
        )
    }

    LaunchedEffect(currentSong?.id, isMusicPlaying, mixingSongId) {
        val song = currentSong
        if (song == null || mixingSongId != song.id) {
            musicPositionMs = 0L
            musicDurationMs = song?.durationMs ?: 0L
            return@LaunchedEffect
        }
        if (musicDurationMs <= 0L) {
            musicDurationMs = song.durationMs
        }
        while (true) {
            val engineDur = voiceEngine.getAudioMixingDurationMs()
            if (engineDur > 0) {
                musicDurationMs = engineDur.toLong()
            } else if (musicDurationMs <= 0L && song.durationMs > 0L) {
                musicDurationMs = song.durationMs
            }
            val enginePos = voiceEngine.getAudioMixingCurrentPositionMs()
            if (enginePos >= 0) {
                musicPositionMs = enginePos.toLong()
                    .coerceIn(0L, musicDurationMs.coerceAtLeast(enginePos.toLong()))
            }
            if (!isMusicPlaying) break
            kotlinx.coroutines.delay(500L)
        }
    }

    fun popToHomeSafely() {
        val popped = navController.popBackStack(Screen.Home.route, inclusive = false) ||
            navController.popBackStack()
        if (!popped && navController.currentDestination?.route != Screen.Home.route) {
            navController.navigate(Screen.Home.route) {
                popUpTo(0) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    fun closeActiveRoomCompletely() {
        if (isClosingActiveRoom) return
        isClosingActiveRoom = true
        try {
            val currentRouteNow = navController.currentDestination?.route
            val isRoomRouteNow = currentRouteNow == Screen.Room.route ||
                currentRouteNow == Screen.RoomSettings.route ||
                currentRouteNow == Screen.RoomEdit.route ||
                currentRouteNow?.startsWith("room/") == true
            val wasInRoom = isRoomRouteNow ||
                latestRoute == Screen.Room.route ||
                latestRoute == Screen.RoomSettings.route ||
                latestRoute == Screen.RoomEdit.route ||
                latestRoute?.startsWith("room/") == true
            val sessionSnapshot = roomController.session.value
            val closingRoomId = activeRoomSession?.room?.id ?: sessionSnapshot?.room?.id
            val myAuthUid = AuthManager.currentAuthUid()
            val shouldStopMusicSignal = closingRoomId != null &&
                (currentSong != null || activeRoomSession?.room?.musicStartedByUid == myAuthUid)

            // Immediately clear overlays/floating UI and pop room route so UI never freezes or flashes black.
            selectedParticipant = null
            selectedEmptySeat = null
            inviteTargetSeatNumber = null
            pendingRoomMentionName = null
            showGiftSheet = false
            activeLaunchGift = null
            pendingStageAfterLaunch = null
            activeStageGift = null
            pendingFlyAfterStage = null
            flyWaveQueue = emptyList()
            currentFlyWave = null
            isFlySettling = false
            seatBurstTriggers = emptyMap()
            val comboToSettle = activeGiftCombo
            activeGiftCombo = null
            activeVipBanner = null
            vipBannerQueue = emptyList()
            lastStateSyncRoomId = ""
            musicStartedByNumericUid = ""
            processedGiftEventIds.clear()
            isMusicBarVisible = false
            musicPositionMs = 0L
            musicDurationMs = 0L
            FloatingRoomBridge.updateSnapshot(null)
            RoomFloatingService.stop(context)

            if (wasInRoom) {
                popToHomeSafely()
            }

            voiceEngine.setMicEnabled(false)
            voiceEngine.stopAudioMixing()
            musicPlayer.stopAndClear()
            roomController.leaveRoom()
            if (shouldStopMusicSignal && closingRoomId != null) {
                val clearMusicPayload = buildMusicStatePayload(
                    roomId = closingRoomId,
                    title = "",
                    artist = "",
                    isPlaying = false,
                    startedBy = "",
                    startedByUid = "",
                    startedByNumericUid = "",
                    volume = musicVolume
                )
                AuraSignalingManager.publishAndDisconnect("music_state", clearMusicPayload, closingRoomId)
            } else {
                AuraSignalingManager.disconnect()
            }
            persistOwnedRoomModerationOnLeave(sessionSnapshot)
            settleActiveComboNow(comboToSettle)
        } finally {
            isClosingActiveRoom = false
        }
    }

    onForcedRoomExit = { reason ->
        closeActiveRoomCompletely()
        forcedExitNoticeMessage = reason
        Toast.makeText(context, reason, Toast.LENGTH_LONG).show()
    }

    fun reopenMinimizedRoom() {
        val session = activeRoomSession ?: return
        roomController.setMinimized(false)
        RoomFloatingService.stop(context)
        navController.navigate(Screen.Room.createRoute(session.room.id)) {
            launchSingleTop = true
        }
    }

    fun minimizeRoomNow(startSystemService: Boolean) {
        val session = activeRoomSession ?: return
        roomController.setMinimized(true)
        FloatingRoomBridge.updateSnapshot(
            FloatingRoomSnapshot(
                roomId = session.room.id,
                roomName = session.room.name,
                hostName = session.room.hostName,
                avatarIndex = session.room.hostAvatarIndex,
                hostAvatarUrl = session.room.hostAvatarUrl,
                roomPhotoPath = session.room.photoPath,
                roomGradientIndex = session.room.gradientIndex,
                roomEmoji = session.room.emoji
            )
        )
        if (startSystemService) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            RoomFloatingService.start(context)
        }
        navController.popBackStack(Screen.Home.route, inclusive = false)
    }

    fun handleMinimizeAction() {
        if (Settings.canDrawOverlays(context)) {
            minimizeRoomNow(startSystemService = true)
        } else {
            showOverlayPermissionDialog = true
        }
    }

    // Listen to commands from Floating Overlay or Foreground Notification
    LaunchedEffect(Unit) {
        FloatingRoomBridge.commands.collect { cmd ->
            when (cmd) {
                FloatingCommand.OpenRoom -> reopenMinimizedRoom()
                FloatingCommand.CloseRoom -> closeActiveRoomCompletely()
            }
        }
    }

    val pendingOpenFromIntent by FloatingRoomBridge.pendingOpenFromIntent.collectAsState()
    LaunchedEffect(pendingOpenFromIntent, activeRoomSession?.room?.id) {
        if (pendingOpenFromIntent && activeRoomSession != null) {
            FloatingRoomBridge.consumePendingOpen()
            reopenMinimizedRoom()
        }
    }

    fun navigateTopTab(route: String) {
        navController.navigate(route) {
            popUpTo(Screen.Home.route) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val installedAppVersion = remember {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
        }.getOrDefault("")
    }
    val remoteAppConfig = AppSettings.config
    val isMaintenanceBlocked = remoteAppConfig.maintenanceMode
    val isForceUpdateBlocked = !isMaintenanceBlocked &&
        AppSettings.isAppOutdated(installedAppVersion, remoteAppConfig.minAppVersion)

    LaunchedEffect(isMaintenanceBlocked, isForceUpdateBlocked) {
        if ((isMaintenanceBlocked || isForceUpdateBlocked) && activeRoomSession != null) {
            closeActiveRoomCompletely()
        }
    }

    fun enterRoomInternal(room: LiveRoom) {
        if (AppSettings.config.maintenanceMode ||
            AppSettings.isAppOutdated(installedAppVersion, AppSettings.config.minAppVersion)
        ) {
            return
        }
        val latestRoom = rooms.firstOrNull { it.id == room.id } ?: room
        if (room.isBlocked || latestRoom.isBlocked) {
            Toast.makeText(
                context,
                "Ye room band kar diya gaya hai",
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        val mod = latestModerationMap[room.id] ?: RoomModerationState()
        if (mod.blockedUsers.any { it.userId == RoomController.LOCAL_USER_ID }) {
            Toast.makeText(
                context,
                runtimeStr("You are blocked from this room", "आप इस रूम में ब्लॉक हैं"),
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        RoomFloatingService.stop(context)
        isMusicBarVisible = false
        musicStartedByNumericUid = ""
        musicPositionMs = 0L
        musicDurationMs = 0L
        // Connect to Agora Signaling on the room's channel using our numeric UID.
        val myNumericUid = currentProfile.uid.ifBlank { com.auralive.app.auth.AuthManager.currentAuthUid() }
        com.auralive.app.audio.AuraSignalingManager.connect(
            context = context.applicationContext,
            scope = coroutineScope,
            userId = myNumericUid,
            roomId = room.id
        )
        roomController.enterRoom(
            room = room,
            currentUser = currentProfile,
            savedAdmins = mod.adminIds,
            savedBlocked = mod.blockedUsers,
            savedJoinedMembers = mod.joinedMemberIds,
            savedMembers = mod.savedMembers
        )
        adminNotices
            .filter { it.showWhere.equals("room_chat", true) }
            .forEach { n ->
                val text = if (n.title.isNotBlank()) "📢 ${n.title}: ${n.message}" else "📢 ${n.message}"
                roomController.appendLocalSystemNotice(text)
            }
        FloatingRoomBridge.updateSnapshot(
            FloatingRoomSnapshot(
                roomId = room.id,
                roomName = room.name,
                hostName = room.hostName,
                avatarIndex = room.hostAvatarIndex,
                hostAvatarUrl = room.hostAvatarUrl,
                roomPhotoPath = room.photoPath,
                roomGradientIndex = room.gradientIndex,
                roomEmoji = room.emoji
            )
        )
        navController.navigate(Screen.Room.createRoute(room.id))
    }

    fun joinRoomWithChecks(room: LiveRoom) {
        val latestRoom = rooms.firstOrNull { it.id == room.id } ?: room
        if (room.isBlocked || latestRoom.isBlocked) {
            Toast.makeText(
                context,
                "Ye room band kar diya gaya hai",
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        val myCountry = currentProfile.country.trim()
        if (myCountry.isNotBlank() && room.country.isNotBlank() &&
            !room.country.equals(myCountry, ignoreCase = true)
        ) {
            Toast.makeText(
                context,
                runtimeStr(
                    "You can only join rooms in your country ($myCountry)",
                    "आप केवल अपने देश ($myCountry) के रूम में ही जुड़ सकते हैं"
                ),
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        if (room.isFull) {
            Toast.makeText(context, runtimeStr("Room is full", "रूम भरा हुआ है"), Toast.LENGTH_SHORT).show()
            return
        }
        val mod = latestModerationMap[room.id] ?: RoomModerationState()
        if (mod.blockedUsers.any { it.userId == RoomController.LOCAL_USER_ID }) {
            Toast.makeText(
                context,
                runtimeStr("You are blocked from this room", "आप इस रूम में ब्लॉक हैं"),
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        if (room.hasPassword && room.ownerId != RoomController.LOCAL_USER_ID) {
            passwordPromptRoom = room
        } else {
            enterRoomInternal(room)
        }
    }

    fun openOrCreateMyRoom() {
        coroutineScope.launch {
            val localMine = findMyRoom()
            val remoteMine = FirebaseRoomRepository.fetchMyOwnedRoom(context)
            val existing = remoteMine ?: localMine
            if (existing != null) {
                if (existing.isBlocked) {
                    rooms = rooms.map { if (it.id == existing.id) existing else it }
                    userPreferences.upsertSavedRoom(existing)
                    Toast.makeText(context, "Ye room band kar diya gaya hai", Toast.LENGTH_SHORT).show()
                    return@launch
                }
                val myUid = currentProfile.uid.ifBlank { existing.ownerUid }
                val canonicalRoomId = existing.id.ifBlank {
                    FirebaseRoomRepository.computeRoomIdForUidString(myUid)
                }
                val reopened = existing.copy(
                    id = canonicalRoomId,
                    isLive = true,
                    listenerCount = "1",
                    hostName = currentProfile.name.ifBlank { existing.hostName },
                    hostAvatarIndex = currentProfile.avatarIndex,
                    hostAvatarUrl = currentProfile.avatarUrl.ifBlank { existing.hostAvatarUrl },
                    hostFrameId = currentProfile.equippedFrameId,
                    ownerId = RoomController.LOCAL_USER_ID,
                    ownerUid = myUid,
                    uid = canonicalRoomId,
                    country = existing.country.ifBlank { currentProfile.country.ifBlank { "India" } },
                    isUserCreated = true
                )
                rooms = listOf(reopened) + rooms.filterNot { it.id == reopened.id }
                if (currentProfile.myRoomId != reopened.id) {
                    userPreferences.setMyRoomId(reopened.id)
                }
                userPreferences.upsertSavedRoom(reopened)
                val mod = latestModerationMap[reopened.id] ?: RoomModerationState()
                FirebaseRoomRepository.saveRoom(
                    context = context,
                    room = reopened,
                    ownerUid = myUid,
                    members = mod.savedMembers,
                    moderation = mod
                )
                enterRoomInternal(reopened)
            } else {
                showCreateRoomSheet = true
            }
        }
    }

    fun openChatByInfo(
        userId: String,
        name: String,
        uid: String,
        avatarIndex: Int,
        isOnline: Boolean,
        avatarUrl: String = "",
        equippedFrameId: String? = null
    ) {
        coroutineScope.launch {
            val existing = latestChatThreads.firstOrNull { it.userId == userId }
            val updated = if (existing == null) {
                val created = ChatThread(
                    userId = userId,
                    userName = name,
                    uid = uid,
                    avatarIndex = avatarIndex,
                    isOnline = isOnline,
                    unreadCount = 0,
                    lastTimeLabel = runtimeStr("Just now", "अभी"),
                    messages = emptyList(),
                    avatarUrl = avatarUrl,
                    equippedFrameId = equippedFrameId
                )
                listOf(created) + latestChatThreads
            } else if (existing.unreadCount > 0 || (avatarUrl.isNotBlank() && existing.avatarUrl.isBlank())) {
                latestChatThreads.map {
                    if (it.userId == userId) {
                        it.copy(
                            unreadCount = 0,
                            avatarUrl = it.avatarUrl.ifBlank { avatarUrl },
                            equippedFrameId = it.equippedFrameId ?: equippedFrameId
                        )
                    } else it
                }
            } else {
                latestChatThreads
            }
            if (updated !== latestChatThreads) {
                userPreferences.saveChatThreads(updated)
            }
            navController.navigate(Screen.Chat.createRoute(userId))
        }
    }

    fun openChatWithUser(user: DiscoverUser) {
        openChatByInfo(
            userId = user.id,
            name = user.name,
            uid = user.uid,
            avatarIndex = user.avatarIndex,
            isOnline = user.isOnline,
            avatarUrl = user.avatarUrl,
            equippedFrameId = user.equippedFrameId
        )
    }

    fun openExistingThread(thread: ChatThread) {
        coroutineScope.launch {
            if (thread.unreadCount > 0) {
                val updated = latestChatThreads.map {
                    if (it.userId == thread.userId) it.copy(unreadCount = 0) else it
                }
                userPreferences.saveChatThreads(updated)
            }
            navController.navigate(Screen.Chat.createRoute(thread.userId))
        }
    }

    fun sendMessageToUser(userId: String, text: String) {
        coroutineScope.launch {
            val myMsg = ChatMessage(
                id = "msg_${System.currentTimeMillis()}",
                text = text,
                isFromMe = true,
                timestampLabel = runtimeStr("Just now", "अभी")
            )
            val targetBefore = latestChatThreads.firstOrNull { it.userId == userId } ?: return@launch
            val updatedTarget = targetBefore.copy(
                unreadCount = 0,
                lastTimeLabel = runtimeStr("Just now", "अभी"),
                messages = targetBefore.messages + myMsg
            )
            val afterSend = listOf(updatedTarget) + latestChatThreads.filterNot { it.userId == userId }
            userPreferences.saveChatThreads(afterSend)
        }
    }

    fun unblockUserGlobally(entry: GlobalBlockedUser) {
        coroutineScope.launch {
            FirebaseRoomRepository.setUserBlockedRemote(
                context = context,
                targetUid = entry.authUid.ifBlank { entry.uid },
                blocked = false,
                targetNumericUid = entry.uid,
                targetName = entry.name,
                targetAvatarUrl = entry.avatarUrl
            )
            userPreferences.removeBlockedUser(entry.authUid.ifBlank { entry.uid })
        }
    }

    fun submitUnifiedReport(
        reportedUid: String,
        reportedAuthUid: String = "",
        reportedName: String,
        reportedPhotoUrl: String = "",
        roomId: String = "",
        roomName: String = "",
        reason: String,
        detail: String,
        adminType: String,
        alsoBlockUser: Boolean,
        onFinished: () -> Unit = {}
    ) {
        if (isSubmittingReport) return
        isSubmittingReport = true
        coroutineScope.launch {
            try {
                val outcome = FirebaseRoomRepository.submitAdminReport(
                    context = context,
                    reportedUid = reportedUid,
                    reportedAuthUid = reportedAuthUid,
                    reportedName = reportedName,
                    reportedPhotoUrl = reportedPhotoUrl,
                    reporterUid = currentProfile.uid.ifBlank { AuthManager.currentAuthUid() },
                    type = adminType,
                    reason = reason,
                    detail = detail,
                    roomId = roomId,
                    roomName = roomName,
                    alsoBlockUser = alsoBlockUser
                )
                outcome.blockedUser?.let { blockedEntry ->
                    userPreferences.addBlockedUser(blockedEntry)
                }
                Toast.makeText(context, outcome.message, Toast.LENGTH_LONG).show()
                onFinished()
            } finally {
                isSubmittingReport = false
            }
        }
    }

    val quotaStatus by com.auralive.app.data.QuotaGuard.statusMessage.collectAsState()
    val activeSignalWarning = signalingStatus?.takeIf { activeRoomSession != null }
    LaunchedEffect(quotaStatus) {
        if (quotaStatus != null) {
            delay(5000L)
            com.auralive.app.data.QuotaGuard.dismissBanner()
        }
    }
    Box(modifier = Modifier.fillMaxSize()) {
        if (quotaStatus != null || activeSignalWarning != null) {
            androidx.compose.material3.Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .zIndex(90f)
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .clickable { com.auralive.app.data.QuotaGuard.dismissBanner() },
                shape = RoundedCornerShape(12.dp),
                color = Color(0xDD7F1D1D)
            ) {
                Text(
                    text = quotaStatus ?: activeSignalWarning.orEmpty(),
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
        }
        NavHost(
            navController = navController,
            startDestination = initialDestination
        ) {
            composable(Screen.Login.route) {
                LoginScreen(
                    onAuthSuccess = { email, displayName, method, isNewUser ->
                        if (authNavInFlightOrDone) return@LoginScreen null
                        authNavInFlightOrDone = true
                        try {
                            val authUid = AuthManager.currentAuthUid()
                            val authPhotoUrl = AuthManager.currentAuthPhotoUrl()
                            val fbResult = FirebaseRoomRepository.ensureOrFetchFirestoreUserResult(
                                context = context,
                                fallbackName = displayName,
                                fallbackPhotoUrl = authPhotoUrl,
                                email = email
                            )
                            val fbUser = fbResult.getOrNull()
                            when {
                                fbUser == null -> {
                                    val fbErr = fbResult.exceptionOrNull()
                                    val errDetail = generateSequence(fbErr) { it.cause }
                                        .mapNotNull { it.message }
                                        .joinToString(" ")
                                    val fsCode = (fbErr as? com.google.firebase.firestore.FirebaseFirestoreException)?.code
                                        ?: (fbErr?.cause as? com.google.firebase.firestore.FirebaseFirestoreException)?.code
                                    val isQuotaOrNetwork = fsCode == com.google.firebase.firestore.FirebaseFirestoreException.Code.RESOURCE_EXHAUSTED ||
                                        fsCode == com.google.firebase.firestore.FirebaseFirestoreException.Code.UNAVAILABLE ||
                                        fsCode == com.google.firebase.firestore.FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ||
                                        errDetail.contains("RESOURCE_EXHAUSTED", true) ||
                                        errDetail.contains("quota", true) ||
                                        errDetail.contains("UNAVAILABLE", true) ||
                                        errDetail.contains("DEADLINE_EXCEEDED", true) ||
                                        errDetail.contains("timed out", true) ||
                                        errDetail.contains("network", true) ||
                                        errDetail.contains("offline", true) ||
                                        errDetail.contains("Unable to resolve host", true)
                                    val cached = userPreferences.getCachedAccountProfile(email, authUid)
                                    if (isQuotaOrNetwork && (cached != null || method == "google" || !isNewUser)) {
                                        val offlineName = cached?.name?.ifBlank { null }
                                            ?: displayName.ifBlank { null }
                                            ?: email.substringBefore("@").ifBlank { "Aura User" }
                                        val offlineUid = cached?.uid?.ifBlank { null }
                                        val offlineCountry = cached?.country?.ifBlank { null }
                                            ?: FirebaseRoomRepository.detectDeviceCountry(context)
                                        val offlineAvatar = cached?.avatarUrl?.ifBlank { null } ?: authPhotoUrl
                                        val offlineRoomId = cached?.myRoomId?.ifBlank { null }
                                            ?: offlineUid?.let { FirebaseRoomRepository.computeRoomIdForUidString(it) }
                                        userPreferences.saveProfile(
                                            email = email,
                                            loginMethod = method,
                                            name = offlineName,
                                            bio = cached?.bio.orEmpty(),
                                            interests = emptySet(),
                                            avatarIndex = cached?.avatarIndex ?: 0,
                                            avatarUrl = offlineAvatar,
                                            existingUid = offlineUid,
                                            cacheKeyAuthUid = authUid,
                                            country = offlineCountry,
                                            myRoomId = offlineRoomId
                                        )
                                        val cachedFrame = cached?.equippedFrameId
                                        if (!cachedFrame.isNullOrBlank()) {
                                            userPreferences.equipFrameById(cachedFrame)
                                        }
                                        com.auralive.app.data.QuotaGuard.showNotice(
                                            runtimeStr(
                                                "Signed in with cached/offline profile (server quota or network issue). Sync will resume automatically.",
                                                "ऑफ़लाइन/कैश्ड प्रोफ़ाइल से लॉगिन हुआ (सर्वर कोटा या नेटवर्क समस्या)। सिंक अपने आप होगा।"
                                            )
                                        )
                                        withContext(Dispatchers.Main.immediate) {
                                            performNavigateHome()
                                        }
                                        null
                                    } else {
                                        authNavInFlightOrDone = false
                                        fbErr?.localizedMessage?.takeIf { it.isNotBlank() }
                                            ?: runtimeStr(
                                                "Could not connect to Firestore. Enable Firestore & check rules.",
                                                "फ़ायरस्टोर से कनेक्ट नहीं हुआ। Firestore चालू करें और rules जांचें।"
                                            )
                                    }
                                }
                                fbUser.isBanned -> {
                                    authNavInFlightOrDone = false
                                    AuthManager.signOut(context)
                                    userPreferences.clearSession()
                                    runtimeStr("Your account has been banned", "आपका अकाउंट बैन कर दिया गया है")
                                }
                                else -> {
                                    val resolvedName = fbUser.name.ifBlank { null }
                                        ?: displayName.ifBlank { null }
                                        ?: email.substringBefore("@").ifBlank { "Aura User" }
                                    val resolvedUid = fbUser.ownerUid
                                    val resolvedCountry = fbUser.country.ifBlank {
                                        FirebaseRoomRepository.detectDeviceCountry(context)
                                    }
                                    val resolvedAvatarUrl = fbUser.avatarUrl.ifBlank { null } ?: authPhotoUrl
                                    val resolvedMyRoomId = fbUser.myRoomId.ifBlank {
                                        FirebaseRoomRepository.computeRoomIdForUidString(resolvedUid)
                                    }
                                    val resolvedFrameId = fbUser.equippedFrameId

                                    if (!isNewUser && resolvedName.isNotBlank()) {
                                        userPreferences.saveProfile(
                                            email = email,
                                            loginMethod = method,
                                            name = resolvedName,
                                            bio = "",
                                            interests = emptySet(),
                                            avatarIndex = 0,
                                            avatarUrl = resolvedAvatarUrl,
                                            existingUid = resolvedUid,
                                            cacheKeyAuthUid = authUid,
                                            country = resolvedCountry,
                                            coins = fbUser.coin,
                                            diamonds = fbUser.diamond,
                                            level = fbUser.level,
                                            wealthXp = fbUser.wealthXp,
                                            isBanned = fbUser.isBanned,
                                            myRoomId = resolvedMyRoomId
                                        )
                                        if (!resolvedFrameId.isNullOrBlank()) {
                                            userPreferences.equipFrameById(resolvedFrameId)
                                        }
                                        coroutineScope.launch {
                                            if (resolvedName != fbUser.name || resolvedAvatarUrl != fbUser.avatarUrl) {
                                                runCatching {
                                                    FirebaseRoomRepository.saveUserProfile(
                                                        context = context,
                                                        ownerUid = resolvedUid,
                                                        name = resolvedName,
                                                        avatarUrl = resolvedAvatarUrl,
                                                        equippedFrameId = resolvedFrameId
                                                    )
                                                }
                                            }
                                            runCatching {
                                                AuthManager.updateFirebaseDisplayName(context, resolvedName, resolvedAvatarUrl)
                                            }
                                        }
                                        withContext(Dispatchers.Main.immediate) {
                                            performNavigateHome()
                                        }
                                    } else {
                                        withContext(Dispatchers.Main.immediate) {
                                            if (navController.currentDestination?.route == Screen.Login.route) {
                                                navController.navigate(
                                                    Screen.ProfileSetup.createRoute(
                                                        email = email,
                                                        method = method,
                                                        edit = false,
                                                        name = resolvedName,
                                                        avatarUrl = resolvedAvatarUrl,
                                                        bio = "",
                                                        avatarIndex = 0
                                                    )
                                                ) {
                                                    launchSingleTop = true
                                                }
                                            }
                                        }
                                    }
                                    null
                                }
                            }
                        } catch (ce: kotlinx.coroutines.CancellationException) {
                            authNavInFlightOrDone = false
                            throw ce
                        } catch (t: Throwable) {
                            authNavInFlightOrDone = false
                            t.localizedMessage?.takeIf { it.isNotBlank() } ?: "Sign-in failed"
                        }
                    }
                )
            }

            composable(
                route = Screen.ProfileSetup.route,
                arguments = listOf(
                    navArgument("email") {
                        type = NavType.StringType
                        defaultValue = ""
                    },
                    navArgument("method") {
                        type = NavType.StringType
                        defaultValue = "email"
                    },
                    navArgument("edit") {
                        type = NavType.BoolType
                        defaultValue = false
                    },
                    navArgument("name") {
                        type = NavType.StringType
                        defaultValue = ""
                    },
                    navArgument("avatarUrl") {
                        type = NavType.StringType
                        defaultValue = ""
                    },
                    navArgument("bio") {
                        type = NavType.StringType
                        defaultValue = ""
                    },
                    navArgument("avatarIndex") {
                        type = NavType.IntType
                        defaultValue = 0
                    }
                )
            ) { backStackEntry ->
                val email = Uri.decode(backStackEntry.arguments?.getString("email").orEmpty())
                val method = Uri.decode(backStackEntry.arguments?.getString("method") ?: "email")
                val prefilledName = Uri.decode(backStackEntry.arguments?.getString("name").orEmpty())
                val prefilledAvatarUrl = Uri.decode(backStackEntry.arguments?.getString("avatarUrl").orEmpty())
                val prefilledBio = Uri.decode(backStackEntry.arguments?.getString("bio").orEmpty())
                val prefilledAvatarIndex = backStackEntry.arguments?.getInt("avatarIndex") ?: 0
                val isEdit = backStackEntry.arguments?.getBoolean("edit") ?: false

                val initialSetupProfile = if (isEdit) {
                    currentProfile
                } else {
                    UserProfile(
                        email = email,
                        loginMethod = method,
                        name = prefilledName,
                        bio = prefilledBio,
                        avatarIndex = prefilledAvatarIndex,
                        avatarUrl = prefilledAvatarUrl
                    )
                }

                ProfileSetupScreen(
                    initialProfile = initialSetupProfile,
                    isEditMode = isEdit,
                    onBack = {
                        authNavInFlightOrDone = false
                        navController.popBackStack()
                    },
                    onSaveProfile = { name, bio, interests, avatarIndex, avatarUrl ->
                        coroutineScope.launch {
                            val authUid = AuthManager.currentAuthUid()
                            val fbUser = if (isEdit) null else FirebaseRoomRepository.ensureOrFetchFirestoreUser(
                                context = context,
                                fallbackName = name,
                                fallbackPhotoUrl = avatarUrl.orEmpty(),
                                email = email
                            )
                            val resolvedUid = if (isEdit) {
                                currentProfile.uid
                            } else {
                                if (fbUser == null || fbUser.ownerUid.isBlank()) {
                                    Toast.makeText(
                                        context,
                                        runtimeStr(
                                            "Could not allocate UID from Firestore. Check connection & rules.",
                                            "फ़ायरस्टोर से UID नहीं मिली। इंटरनेट और Firestore rules जांचें।"
                                        ),
                                        Toast.LENGTH_LONG
                                    ).show()
                                    return@launch
                                }
                                fbUser.ownerUid
                            }
                            val resolvedCountry = if (isEdit) {
                                currentProfile.country.ifBlank { FirebaseRoomRepository.detectDeviceCountry(context) }
                            } else {
                                fbUser?.country?.ifBlank { null } ?: FirebaseRoomRepository.detectDeviceCountry(context)
                            }
                            val restoredRoomId = if (isEdit) {
                                currentProfile.myRoomId
                            } else {
                                fbUser?.myRoomId?.ifBlank { null }
                                    ?: FirebaseRoomRepository.computeRoomIdForUidString(resolvedUid)
                            }
                            userPreferences.saveProfile(
                                email = if (isEdit) currentProfile.email else email,
                                loginMethod = if (isEdit) currentProfile.loginMethod else method,
                                name = name,
                                bio = bio,
                                interests = interests,
                                avatarIndex = avatarIndex,
                                avatarUrl = avatarUrl,
                                existingUid = resolvedUid,
                                cacheKeyAuthUid = authUid,
                                country = resolvedCountry,
                                coins = if (isEdit) null else (fbUser?.coin ?: 0L),
                                diamonds = if (isEdit) null else (fbUser?.diamond ?: 100),
                                level = if (isEdit) null else (fbUser?.level ?: 0),
                                wealthXp = if (isEdit) null else (fbUser?.wealthXp ?: 0L),
                                isBanned = if (isEdit) null else (fbUser?.isBanned ?: false),
                                myRoomId = restoredRoomId
                            )
                            val restoredFrameId = if (isEdit) {
                                currentProfile.equippedFrameId
                            } else {
                                fbUser?.equippedFrameId
                            }
                            if (!isEdit && !restoredFrameId.isNullOrBlank()) {
                                userPreferences.equipFrameById(restoredFrameId)
                            }
                            FirebaseRoomRepository.saveUserProfile(
                                context = context,
                                ownerUid = resolvedUid,
                                name = name,
                                avatarUrl = avatarUrl.orEmpty(),
                                equippedFrameId = restoredFrameId
                            )
                            roomController.updateLocalUserProfile(
                                currentProfile.copy(
                                    name = name,
                                    bio = bio,
                                    uid = resolvedUid,
                                    avatarIndex = avatarIndex,
                                    avatarUrl = avatarUrl,
                                    equippedFrameId = restoredFrameId
                                )
                            )
                            findMyRoom()?.let { ownedRoom ->
                                val updatedOwned = ownedRoom.copy(
                                    hostName = name,
                                    hostAvatarIndex = avatarIndex,
                                    hostAvatarUrl = avatarUrl,
                                    hostFrameId = restoredFrameId
                                )
                                persistRoomChanges(updatedOwned)
                            }
                            AuthManager.updateFirebaseDisplayName(context, name, avatarUrl)
                            if (isEdit) {
                                navController.popBackStack()
                            } else {
                                navController.navigate(Screen.Home.route) {
                                    popUpTo(0) { inclusive = true }
                                }
                            }
                        }
                    }
                )
            }

            composable(Screen.Home.route) {
                val myCountry = currentProfile.country.trim()
                val countryBanners = remember(adminBanners, myCountry) {
                    adminBanners.filter { b ->
                        val c = b.country.trim()
                        when {
                            c.isBlank() || c.equals("all", ignoreCase = true) -> true
                            c.equals("india", ignoreCase = true) ->
                                myCountry.isBlank() || myCountry.equals("India", ignoreCase = true) || myCountry.equals("IN", ignoreCase = true)
                            c.equals("pakistan", ignoreCase = true) ->
                                myCountry.equals("Pakistan", ignoreCase = true) || myCountry.equals("PK", ignoreCase = true)
                            else -> c.equals(myCountry, ignoreCase = true)
                        }
                    }
                }
                val homeNotices = remember(adminNotices, myCountry) {
                    adminNotices.filter {
                        it.showWhere.equals("home", true) &&
                            (it.showTo.equals("all", true) ||
                                (it.showTo.equals("india", true) && (myCountry.isBlank() || myCountry.equals("India", true) || myCountry.equals("IN", true))) ||
                                (it.showTo.equals("pakistan", true) && (myCountry.equals("Pakistan", true) || myCountry.equals("PK", true))) ||
                                it.showTo.equals(myCountry, true))
                    }
                }
                HomeScreen(
                    profile = currentProfile,
                    myRoom = findMyRoom(),
                    rooms = rooms,
                    gridState = homeGridState,
                    unreadMessagesCount = unreadChatsCount,
                    banners = countryBanners,
                    homeNotices = homeNotices,
                    blockedOwnerAuthUids = blockedAuthUids,
                    blockedOwnerNumericUids = blockedNumericUids,
                    onBannerClick = { b ->
                        val valStr = b.clickValue.trim()
                        val rawAction = b.clickAction.trim().lowercase()
                        val effectiveAction = when {
                            rawAction != "none" && rawAction.isNotBlank() -> rawAction
                            valStr.equals("shop", ignoreCase = true) -> "shop"
                            valStr.equals("wallet", ignoreCase = true) -> "wallet"
                            valStr.equals("vip", ignoreCase = true) -> "vip"
                            valStr.equals("family", ignoreCase = true) -> "family"
                            valStr.startsWith("room:", ignoreCase = true) -> "room"
                            valStr.startsWith("user:", ignoreCase = true) -> "user"
                            valStr.startsWith("http://", ignoreCase = true) || valStr.startsWith("https://", ignoreCase = true) -> "url"
                            else -> "none"
                        }
                        val normalizedVal = valStr
                            .removePrefix("room:")
                            .removePrefix("user:")
                            .trim()
                        when (effectiveAction) {
                            "room" -> if (normalizedVal.isNotBlank()) {
                                val local = rooms.firstOrNull { it.uid == normalizedVal || it.id == normalizedVal }
                                if (local != null) {
                                    joinRoomWithChecks(local)
                                } else {
                                    coroutineScope.launch {
                                        val (found, _) = FirebaseRoomRepository.searchRoomInFirestore(
                                            context = context,
                                            query = normalizedVal,
                                            myCountry = currentProfile.country
                                        )
                                        if (found != null) {
                                            joinRoomWithChecks(found)
                                        } else {
                                            Toast.makeText(
                                                context,
                                                runtimeStr("Room $normalizedVal is not live", "रूम $normalizedVal अभी लाइव नहीं है"),
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                }
                            }
                            "user" -> if (normalizedVal.isNotBlank()) {
                                navController.navigate(Screen.UserProfileRoute.createRoute("uid_$normalizedVal"))
                            }
                            "url" -> if (normalizedVal.startsWith("http", ignoreCase = true)) {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(normalizedVal)))
                                }
                            }
                            "shop" -> navController.navigate(Screen.Shop.route)
                            "vip" -> navController.navigate(Screen.Vip.route)
                            "wallet" -> navController.navigate(Screen.Wallet.route)
                            "family" -> navController.navigate(Screen.Family.route)
                        }
                    },
                    onRefreshRooms = {
                        coroutineScope.launch {
                            val snap = FirebaseRoomRepository.fetchSnapshot(context, currentProfile.uid)
                            if (snap != null && snap.rooms.isNotEmpty()) {
                                val merged = (snap.rooms + rooms.filter { local -> snap.rooms.none { it.id == local.id } })
                                    .distinctBy { it.id }
                                rooms = merged
                                userPreferences.replaceSavedRooms(merged)
                            } else {
                                rooms = rooms.shuffled()
                            }
                        }
                    },
                    onRoomClick = { room -> joinRoomWithChecks(room) },
                    onOpenSearch = {
                        navController.navigate(Screen.Search.route)
                    },
                    onOpenCreateOrMyRoom = {
                        if (findMyRoom() != null) {
                            navController.navigate(Screen.MyRooms.route)
                        } else {
                            openOrCreateMyRoom()
                        }
                    },
                    onOpenDiscover = {
                        navigateTopTab(Screen.Discover.route)
                    },
                    onOpenMessages = {
                        navigateTopTab(Screen.Messages.route)
                    },
                    onOpenProfile = {
                        navigateTopTab(Screen.Profile.route)
                    }
                )
            }

            composable(Screen.MyRooms.route) {
                val myRoom = findMyRoom()
                val myUid = currentProfile.uid.ifBlank { "1001" }
                val joinedRooms = remember(rooms, joinedRoomIds, roomModerationMap, myRoom?.id, myUid) {
                    rooms
                        .filter { room ->
                            !room.isBlocked && room.id != myRoom?.id && (
                                joinedRoomIds.contains(room.id) ||
                                    roomModerationMap[room.id]?.savedMembers?.any { it.uid == myUid } == true
                                )
                        }
                        .sortedWith(
                            compareByDescending<LiveRoom> { it.isLive }
                                .thenByDescending { RoomCatalog.parseListenerCount(it.listenerCount) }
                        )
                }
                MyRoomsScreen(
                    myRoom = myRoom,
                    joinedRooms = joinedRooms,
                    onBack = { navController.popBackStack() },
                    onCreateRoom = { showCreateRoomSheet = true },
                    onOpenRoom = { room ->
                        if (room.id == myRoom?.id) {
                            openOrCreateMyRoom()
                        } else {
                            joinRoomWithChecks(room)
                        }
                    }
                )
            }

            composable(Screen.Search.route) {
                SearchScreen(
                    currentProfile = currentProfile,
                    discoverUsers = rankedUsers.filter { it.uid != currentProfile.uid }.map { u ->
                        DiscoverUser(
                            id = u.userId,
                            name = u.name,
                            bio = "UID: ${u.uid} • Lv.${u.level}",
                            uid = u.uid,
                            category = "All",
                            followersCount = u.followersCount,
                            followingCount = 0,
                            avatarIndex = 0,
                            isTrending = u.giftTotal > 0L,
                            isOnline = true,
                            avatarUrl = u.avatarUrl,
                            equippedFrameId = u.equippedFrameId
                        )
                    },
                    rooms = rooms,
                    recentUserSearches = recentUserSearches,
                    recentRoomSearches = recentRoomSearches,
                    onBack = { navController.popBackStack() },
                    onAddRecentSearch = { isRoomTab, queryId ->
                        coroutineScope.launch {
                            userPreferences.addRecentSearch(isRoomTab, queryId)
                        }
                    },
                    onClearRecentSearches = { isRoomTab ->
                        coroutineScope.launch {
                            userPreferences.clearRecentSearches(isRoomTab)
                        }
                    },
                    onOpenOwnProfile = {
                        navController.navigate(Screen.Profile.route)
                    },
                    onOpenUserProfile = { user ->
                        navController.navigate(Screen.UserProfileRoute.createRoute(user.id))
                    },
                    onJoinRoom = { room ->
                        joinRoomWithChecks(room)
                    }
                )
            }

            composable(Screen.Discover.route) {
                DiscoverScreen(
                    currentProfile = currentProfile,
                    moments = moments,
                    activeRooms = rooms,
                    familyState = familyState,
                    giftScoreBoosts = giftScoreBoosts,
                    myGiftActivityScore = myGiftActivityScore,
                    remoteUsers = rankedUsers,
                    remoteFamilies = rankedFamilies,
                    roomStatsMap = roomStatsMap,
                    myAuthUid = myAuthUid,
                    followedUserIds = followedUserIds,
                    listState = discoverListState,
                    unreadMessagesCount = unreadChatsCount,
                    onOpenRanking = { option ->
                        navController.navigate(Screen.Ranking.createRoute(option.id))
                    },
                    onToggleFollow = { userId ->
                        toggleFollowEverywhere(
                            targetUserId = userId,
                            targetName = DiscoverCatalog.findUserById(userId)?.name ?: "User"
                        )
                    },
                    onOpenOwnProfile = {
                        navController.navigate(Screen.Profile.route)
                    },
                    onOpenUserProfile = { user ->
                        navController.navigate(Screen.UserProfileRoute.createRoute(user.id))
                    },
                    onToggleLike = { momentId ->
                        coroutineScope.launch {
                            userPreferences.toggleMomentLike(momentId)
                        }
                    },
                    onAddComment = { momentId, text ->
                        coroutineScope.launch {
                            userPreferences.addMomentComment(
                                momentId = momentId,
                                author = currentProfile,
                                commentText = text
                            )
                        }
                    },
                    onSendGift = { momentId, gift ->
                        val paid = userPreferences.sendMomentGift(momentId = momentId, gift = gift)
                        if (paid) {
                            val targetMoment = moments.firstOrNull { it.id == momentId }
                            val authorName = targetMoment?.authorName ?: "Creator"
                            val recipientIds = targetMoment?.authorId?.takeIf { it.isNotBlank() }
                                ?.let { listOf(it) } ?: emptyList()
                            FirebaseRoomRepository.recordGiftRankingStats(
                                context = context,
                                roomId = null,
                                senderUid = currentProfile.uid,
                                senderName = currentProfile.name.ifBlank { "Aura User" },
                                senderAvatarUrl = currentProfile.avatarUrl,
                                senderFrameId = currentProfile.equippedFrameId,
                                senderLevel = currentProfile.level,
                                senderWealthXp = (currentProfile.wealthXp + gift.diamondsCost).toLong(),
                                senderCountry = currentProfile.country.ifBlank { "India" },
                                recipientNetworkIds = recipientIds,
                                totalDiamonds = gift.diamondsCost.toLong(),
                                perRecipientDiamonds = gift.diamondsCost.toLong()
                            )
                            FirebaseRoomRepository.spendDiamondsInFirestore(
                                context = context,
                                amount = gift.diamondsCost,
                                newLevel = ProfileStoreData.wealthLevelForXp(currentProfile.wealthXp + gift.diamondsCost.toLong()),
                                newWealthXp = currentProfile.wealthXp + gift.diamondsCost.toLong()
                            )
                        }
                        paid
                    },
                    onOpenWallet = {
                        navController.navigate(Screen.Wallet.route)
                    },
                    onShareMoment = { momentId ->
                        coroutineScope.launch {
                            userPreferences.incrementMomentShare(momentId)
                        }
                    },
                    onCreateMoment = { caption, photoPath ->
                        coroutineScope.launch {
                            userPreferences.createMoment(
                                author = currentProfile,
                                caption = caption,
                                photoFilePath = photoPath
                            )
                        }
                    },
                    onDeleteMoment = { momentId ->
                        coroutineScope.launch {
                            userPreferences.deleteMoment(momentId)
                        }
                    },
                    onReportMoment = { momentId ->
                        coroutineScope.launch {
                            userPreferences.reportMoment(momentId)
                        }
                    },
                    onHomeClick = {
                        navigateTopTab(Screen.Home.route)
                    },
                    onMessagesClick = {
                        navigateTopTab(Screen.Messages.route)
                    },
                    onProfileClick = {
                        navigateTopTab(Screen.Profile.route)
                    }
                )
            }

            composable(
                route = Screen.Ranking.route,
                arguments = listOf(
                    navArgument("rankingId") { type = NavType.StringType }
                )
            ) { backStackEntry ->
                val rankingId = backStackEntry.arguments?.getString("rankingId").orEmpty()
                RankingScreen(
                    rankingId = rankingId,
                    activeRooms = rooms,
                    currentProfile = currentProfile,
                    familyState = familyState,
                    giftScoreBoosts = giftScoreBoosts,
                    myGiftActivityScore = myGiftActivityScore,
                    remoteUsers = rankedUsers,
                    remoteFamilies = rankedFamilies,
                    roomStatsMap = roomStatsMap,
                    myAuthUid = myAuthUid,
                    onBack = { navController.popBackStack() },
                    onUserClick = { user ->
                        navController.navigate(Screen.UserProfileRoute.createRoute(user.id))
                    },
                    onOwnProfileClick = {
                        navController.navigate(Screen.Profile.route)
                    },
                    onRoomClick = { room ->
                        joinRoomWithChecks(room)
                    },
                    onFamilyClick = {
                        navController.navigate(Screen.Family.route)
                    }
                )
            }

            composable(Screen.Messages.route) {
                LaunchedEffect(myAuthUid, currentProfile.uid) {
                    loadOfficialMessagesOnceIfNeeded()
                }
                MessagesScreen(
                    threads = allChatThreads,
                    listState = messagesListState,
                    unreadMessagesCount = unreadChatsCount,
                    officialMessages = officialMessages,
                    officialUnreadCount = officialUnreadCount,
                    onOpenOfficialMessages = {
                        navController.navigate(Screen.OfficialMessages.route) {
                            launchSingleTop = true
                        }
                    },
                    onChatClick = { thread -> openExistingThread(thread) },
                    onDeleteChat = { userId ->
                        coroutineScope.launch {
                            userPreferences.saveChatThreads(
                                latestChatThreads.filterNot { it.userId == userId }
                            )
                        }
                    },
                    onHomeClick = {
                        navigateTopTab(Screen.Home.route)
                    },
                    onDiscoverClick = {
                        navigateTopTab(Screen.Discover.route)
                    },
                    onProfileClick = {
                        navigateTopTab(Screen.Profile.route)
                    }
                )
            }

            composable(Screen.OfficialMessages.route) {
                OfficialMessagesScreen(
                    messages = officialMessages,
                    onBack = { navController.popBackStack() },
                    onMarkAllRead = {
                        val newestMs = officialMessages.maxOfOrNull { it.createdAtMs } ?: 0L
                        if (newestMs > lastSeenOfficialMs) {
                            lastSeenOfficialMs = newestMs
                            val key = "seen_${currentProfile.uid.ifBlank { "default" }}"
                            officialPrefs.edit().putLong(key, newestMs).apply()
                        }
                    },
                    onActionLink = { rawLink ->
                        val link = rawLink.trim()
                        if (link.isBlank()) return@OfficialMessagesScreen
                        when (link.lowercase()) {
                            "shop" -> navController.navigate(Screen.Shop.route)
                            "wallet" -> navController.navigate(Screen.Wallet.route)
                            "vip" -> navController.navigate(Screen.Vip.route)
                            "backpack" -> navController.navigate(Screen.Backpack.route)
                            "family" -> navController.navigate(Screen.Family.route)
                            "settings" -> navController.navigate(Screen.Settings.route)
                            "data_center" -> navController.navigate(Screen.DataCenter.route)
                            else -> {
                                val normalized = if (
                                    link.startsWith("http://", true) ||
                                    link.startsWith("https://", true) ||
                                    link.startsWith("market:", true)
                                ) {
                                    link
                                } else {
                                    "https://$link"
                                }
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(normalized)))
                                }.onFailure {
                                    Toast.makeText(context, "Could not open link", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    }
                )
            }

            composable(Screen.Profile.route) {
                ProfileScreen(
                    profile = currentProfile,
                    themeMode = currentThemeMode,
                    unreadMessagesCount = unreadChatsCount,
                    onThemeModeChange = { newMode ->
                        coroutineScope.launch {
                            userPreferences.setThemeMode(newMode)
                        }
                    },
                    onHomeClick = {
                        navigateTopTab(Screen.Home.route)
                    },
                    onDiscoverClick = {
                        navigateTopTab(Screen.Discover.route)
                    },
                    onMessagesClick = {
                        navigateTopTab(Screen.Messages.route)
                    },
                    onEditProfile = {
                        navController.navigate(
                            Screen.ProfileSetup.createRoute(
                                email = currentProfile.email,
                                method = currentProfile.loginMethod,
                                edit = true
                            )
                        )
                    },
                    onOpenWealthLevel = {
                        navController.navigate(Screen.WealthLevel.route)
                    },
                    onOpenWallet = {
                        navController.navigate(Screen.Wallet.route)
                    },
                    onOpenVip = {
                        navController.navigate(Screen.Vip.route)
                    },
                    onOpenShop = {
                        navController.navigate(Screen.Shop.route)
                    },
                    onOpenBackpack = {
                        navController.navigate(Screen.Backpack.route)
                    },
                    onOpenDataCenter = {
                        navController.navigate(Screen.DataCenter.route)
                    },
                    onOpenFamily = {
                        navController.navigate(Screen.Family.route)
                    },
                    onOpenSettings = {
                        navController.navigate(Screen.Settings.route)
                    },
                    onOpenMyProfileWall = {
                        val targetId = AuthManager.currentAuthUid()
                            .ifBlank { currentProfile.uid.ifBlank { "me" } }
                        navController.navigate(Screen.UserProfileRoute.createRoute(targetId))
                    },
                    isSeller = mySellerProfile != null,
                    sellerCoinBalance = mySellerProfile?.coinBalance ?: 0L,
                    onOpenSellerPanel = {
                        if (mySellerProfile != null) {
                            navController.navigate(Screen.SellerPanel.route)
                        }
                    },
                    onOpenCoinHistory = {
                        navController.navigate(Screen.CoinHistory.route)
                    }
                )
            }

            composable(Screen.SellerPanel.route) {
                val activeSeller = mySellerProfile
                LaunchedEffect(activeSeller) {
                    if (activeSeller == null) {
                        navController.popBackStack()
                    }
                }
                var liveSellerHistory by remember(activeSeller?.uid) {
                    mutableStateOf<List<SellerHistoryRecord>>(emptyList())
                }
                DisposableEffect(activeSeller?.uid) {
                    val uidStr = activeSeller?.uid.orEmpty()
                    val reg = if (uidStr.isNotBlank()) {
                        FirebaseRoomRepository.observeMySellerHistory(context, uidStr) { hist ->
                            liveSellerHistory = hist
                        }
                    } else null
                    onDispose { runCatching { reg?.remove() } }
                }
                SellerPanelScreen(
                    profile = currentProfile,
                    sellerProfile = activeSeller,
                    sellerHistory = liveSellerHistory,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Screen.WealthLevel.route) {
                WealthLevelScreen(
                    profile = currentProfile,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Screen.Wallet.route) {
                WalletScreen(
                    profile = currentProfile,
                    transactions = walletHistory,
                    onBack = { navController.popBackStack() },
                    onOpenCoinHistory = {
                        navController.navigate(Screen.CoinHistory.route)
                    },
                    onRechargePack = { pack ->
                        coroutineScope.launch {
                            val outcome = userPreferences.rechargeDiamonds(pack.diamonds, pack.priceLabel)
                            val saved = FirebaseRoomRepository.rechargeDiamondsInFirestore(
                                context = context,
                                amount = pack.diamonds,
                                newLevel = outcome.newLevel,
                                newWealthXp = outcome.newWealthXp,
                                newNoblePoints = outcome.newNoblePoints,
                                newVipLevel = outcome.newVipLevel
                            )
                            if (outcome.unlockedItemIds.isNotEmpty()) {
                                FirebaseRoomRepository.addBackpackItemsToFirestore(
                                    context = context,
                                    itemIds = outcome.unlockedItemIds
                                )
                            }
                            if (outcome.newlyUnlockedVipLevel > 0) {
                                val unlockedTier = ProfileStoreData.vipTiers.firstOrNull {
                                    it.level == outcome.newlyUnlockedVipLevel
                                }
                                if (unlockedTier != null) {
                                    syncEquippedFrameEverywhere(unlockedTier.frameItemId)
                                }
                                Toast.makeText(
                                    context,
                                    runtimeStr(
                                        "VIP${outcome.newlyUnlockedVipLevel} Activated! Noble rewards unlocked.",
                                        "VIP${outcome.newlyUnlockedVipLevel} सक्रिय हो गया! नॉबल रिवॉर्ड अनलॉक हो गए।"
                                    ),
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                            if (!saved) {
                                Toast.makeText(
                                    context,
                                    runtimeStr(
                                        "Coins added on this phone, but cloud save failed.",
                                        "कॉइन इस फोन पर जुड़े, लेकिन क्लाउड सेव नहीं हुआ।"
                                    ),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    }
                )
            }

            composable(Screen.CoinHistory.route) {
                CoinHistoryScreen(
                    profile = currentProfile,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Screen.Vip.route) {
                VipScreen(
                    profile = currentProfile,
                    onBack = { navController.popBackStack() },
                    onOpenWallet = {
                        navController.navigate(Screen.Wallet.route)
                    },
                    onEquipFrame = { frameId ->
                        val nextFrameId = if (currentProfile.equippedFrameId == frameId) null else frameId
                        coroutineScope.launch {
                            userPreferences.equipFrameById(frameId)
                        }
                        syncEquippedFrameEverywhere(nextFrameId)
                    },
                    onEquipBubble = { bubbleId ->
                        val item = ProfileStoreData.shopItems.firstOrNull { it.id == bubbleId }
                        if (item != null) {
                            coroutineScope.launch {
                                userPreferences.equipBackpackItem(item)
                                val nextBubble = if (currentProfile.equippedBubbleId == bubbleId) null else bubbleId
                                val patched = currentProfile.copy(equippedBubbleId = nextBubble)
                                roomController.updateLocalUserProfile(patched)
                                FirebaseRoomRepository.saveUserProfile(
                                    context = context,
                                    ownerUid = patched.uid.ifBlank { "1001" },
                                    name = patched.name,
                                    avatarUrl = patched.avatarUrl,
                                    equippedBubbleId = nextBubble.orEmpty()
                                )
                            }
                        }
                    },
                    onUpdateVipSettings = { hideBadge, showEntry ->
                        coroutineScope.launch {
                            userPreferences.updateVipSettings(hideBadge, showEntry)
                        }
                    },
                    onClaimDailyBonus = { bonusDiamonds ->
                        coroutineScope.launch {
                            val today = FirebaseRoomRepository.currentDayKey()
                            val (claimed, _) = userPreferences.claimDailyVipBonus(today, bonusDiamonds)
                            if (claimed) {
                                FirebaseRoomRepository.claimDailyVipBonusInFirestore(context, bonusDiamonds)
                                Toast.makeText(
                                    context,
                                    runtimeStr(
                                        "Claimed +$bonusDiamonds Daily Noble Coins!",
                                        "रोज़ के +$bonusDiamonds नॉबल कॉइन मिल गए!"
                                    ),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    }
                )
            }

            composable(Screen.Shop.route) {
                ShopScreen(
                    profile = currentProfile,
                    ownedItemIds = backpackItemIds,
                    ownedShopMeta = ownedShopMeta,
                    onBack = { navController.popBackStack() },
                    onPurchaseAdminItem = { item ->
                        FirebaseRoomRepository.purchaseAdminShopItem(
                            context = context,
                            item = item,
                            ownerUid = currentProfile.uid,
                            ownerName = currentProfile.name
                        ).onSuccess { outcome ->
                            userPreferences.recordAdminShopPurchase(
                                itemMeta = outcome.itemMeta,
                                newCoins = outcome.newCoins,
                                pricePaid = item.price
                            )
                        }
                    },
                    onEquipAdminItem = { item ->
                        coroutineScope.launch {
                            val cat = item.category.trim().lowercase()
                            val updatedProfile = when (cat) {
                                "frame" -> {
                                    userPreferences.equipFrameById(item.id)
                                    val nextId = if (currentProfile.equippedFrameId == item.id) null else item.id
                                    syncEquippedFrameEverywhere(nextId)
                                    currentProfile.copy(equippedFrameId = nextId)
                                }
                                "entry", "entry_animation" -> {
                                    val isUnequip = currentProfile.equippedEntryId == item.id
                                    val resolvedUrl = if (isUnequip) "" else item.fileUrl.trim()
                                    val type = if (isUnequip || resolvedUrl.isBlank()) {
                                        ""
                                    } else {
                                        RoomController.normalizeEntryMediaType(resolvedUrl, item.animationFormat)
                                    }
                                    val nextEntryId = if (isUnequip) null else item.id
                                    userPreferences.equipEntry(
                                        entryId = nextEntryId,
                                        entryUrl = resolvedUrl,
                                        entryType = type
                                    )
                                    if (resolvedUrl.isNotBlank()) {
                                        RoomEntryVideoPrefetcher.prefetch(context, resolvedUrl)
                                    }
                                    currentProfile.copy(
                                        equippedEntryId = nextEntryId,
                                        equippedEntryUrl = resolvedUrl,
                                        equippedEntryType = type
                                    )
                                }
                                else -> currentProfile
                            }
                            roomController.updateLocalUserProfile(updatedProfile)
                            FirebaseRoomRepository.saveUserProfile(
                                context = context,
                                ownerUid = updatedProfile.uid,
                                name = updatedProfile.name,
                                avatarUrl = updatedProfile.avatarUrl,
                                equippedFrameId = updatedProfile.equippedFrameId.orEmpty(),
                                equippedEntryId = updatedProfile.equippedEntryId.orEmpty(),
                                equippedBubbleId = updatedProfile.equippedBubbleId.orEmpty(),
                                equippedGiftPattiId = updatedProfile.equippedGiftPattiId.orEmpty(),
                                equippedEntryUrl = updatedProfile.equippedEntryUrl,
                                equippedEntryType = updatedProfile.equippedEntryType,
                                equippedProfileCardId = updatedProfile.equippedProfileCardId
                            )
                        }
                    },
                    onOpenWallet = {
                        navController.navigate(Screen.Wallet.route)
                    },
                    onOpenBackpack = {
                        navController.navigate(Screen.Backpack.route)
                    }
                )
            }

            composable(Screen.Backpack.route) {
                BackpackScreen(
                    profile = currentProfile,
                    ownedItemIds = backpackItemIds,
                    onBack = { navController.popBackStack() },
                    onEquipItem = { item ->
                        coroutineScope.launch {
                            val updatedProfile = when (item.category) {
                                ShopCategory.FRAME -> {
                                    userPreferences.equipBackpackItem(item)
                                    currentProfile.copy(
                                        equippedFrameId = if (currentProfile.equippedFrameId == item.id) null else item.id
                                    )
                                }
                                ShopCategory.ENTRY -> {
                                    val isUnequip = currentProfile.equippedEntryId == item.id
                                    // Always ensure the LIVE Cloudflare R2 catalog is loaded,
                                    // never rely on a stale in-memory ShopItem (frameAssetName can be null).
                                    ProfileStoreData.ensureRemoteCatalogLoaded()
                                    val resolvedUrl = if (isUnequip) {
                                        ""
                                    } else {
                                        ProfileStoreData.entryUrlForId(item.id)
                                            ?: item.frameAssetName.orEmpty().trim()
                                    }
                                    val type = if (isUnequip || resolvedUrl.isBlank()) {
                                        ""
                                    } else {
                                        RoomController.normalizeEntryMediaType(resolvedUrl, null)
                                    }
                                    val nextEntryId = if (isUnequip) null else item.id
                                    userPreferences.equipEntry(
                                        entryId = nextEntryId,
                                        entryUrl = resolvedUrl,
                                        entryType = type
                                    )
                                    android.util.Log.d(
                                        "AuraEntryEvent",
                                        "Equip entry: id=${item.id}, url=$resolvedUrl, type=$type, unequip=$isUnequip"
                                    )
                                    if (resolvedUrl.isNotBlank()) {
                                        RoomEntryVideoPrefetcher.prefetch(context, resolvedUrl)
                                    }
                                    currentProfile.copy(
                                        equippedEntryId = nextEntryId,
                                        equippedEntryUrl = resolvedUrl,
                                        equippedEntryType = type
                                    )
                                }
                                ShopCategory.CHAT_BUBBLE -> {
                                    userPreferences.equipBackpackItem(item)
                                    currentProfile.copy(
                                        equippedBubbleId = if (currentProfile.equippedBubbleId == item.id) null else item.id
                                    )
                                }
                                ShopCategory.SPECIAL_UID -> {
                                    userPreferences.equipBackpackItem(item)
                                    currentProfile.copy(uid = item.previewLabel)
                                }
                                ShopCategory.GIFT_PATTI -> {
                                    userPreferences.equipBackpackItem(item)
                                    currentProfile.copy(
                                        equippedGiftPattiId = if (currentProfile.equippedGiftPattiId == item.id) null else item.id
                                    )
                                }
                                ShopCategory.PROFILE_CARD -> {
                                    userPreferences.equipBackpackItem(item)
                                    currentProfile.copy(
                                        equippedProfileCardId = if (currentProfile.equippedProfileCardId == item.id) "" else item.id
                                    )
                                }
                                ShopCategory.WALLPAPER, ShopCategory.VIP, ShopCategory.GIFT, ShopCategory.PROP -> {
                                    userPreferences.equipBackpackItem(item)
                                    currentProfile
                                }
                            }
                            roomController.updateLocalUserProfile(updatedProfile)
                            FirebaseRoomRepository.saveUserProfile(
                                context = context,
                                ownerUid = updatedProfile.uid,
                                name = updatedProfile.name,
                                avatarUrl = updatedProfile.avatarUrl,
                                equippedFrameId = updatedProfile.equippedFrameId.orEmpty(),
                                equippedEntryId = updatedProfile.equippedEntryId.orEmpty(),
                                equippedBubbleId = updatedProfile.equippedBubbleId.orEmpty(),
                                equippedGiftPattiId = updatedProfile.equippedGiftPattiId.orEmpty(),
                                equippedEntryUrl = updatedProfile.equippedEntryUrl,
                                equippedEntryType = updatedProfile.equippedEntryType,
                                equippedProfileCardId = updatedProfile.equippedProfileCardId
                            )
                        }
                        if (item.category == ShopCategory.FRAME) {
                            val nextFrameId = if (currentProfile.equippedFrameId == item.id) null else item.id
                            syncEquippedFrameEverywhere(nextFrameId)
                        }
                    },
                    onEquipFrame = { frameId ->
                        val nextFrameId = if (currentProfile.equippedFrameId == frameId) null else frameId
                        coroutineScope.launch {
                            userPreferences.equipFrameById(frameId)
                        }
                        syncEquippedFrameEverywhere(nextFrameId)
                    },
                    onOpenShop = {
                        navController.navigate(Screen.Shop.route) {
                            launchSingleTop = true
                        }
                    }
                )
            }

            composable(Screen.Settings.route) {
                SettingsScreen(
                    profile = currentProfile,
                    themeMode = currentThemeMode,
                    appLanguage = currentLanguage,
                    onBack = { navController.popBackStack() },
                    onThemeModeChange = { newMode ->
                        coroutineScope.launch {
                            userPreferences.setThemeMode(newMode)
                        }
                    },
                    onLanguageChange = { newLang ->
                        coroutineScope.launch {
                            userPreferences.setAppLanguage(newLang)
                        }
                    },
                    onEditProfile = {
                        navController.navigate(
                            Screen.ProfileSetup.createRoute(
                                email = currentProfile.email,
                                method = currentProfile.loginMethod,
                                edit = true
                            )
                        )
                    },
                    onOpenAccountSecurity = {
                        navController.navigate(Screen.AccountSecurity.route)
                    },
                    onOpenPrivacy = {
                        navController.navigate(Screen.PrivacySettings.route)
                    },
                    onOpenBlacklist = {
                        navController.navigate(Screen.Blacklist.route)
                    },
                    onOpenNotifications = {
                        navController.navigate(Screen.NotificationsSettings.route)
                    },
                    onOpenSoundQuality = {
                        navController.navigate(Screen.SoundQuality.route)
                    },
                    onOpenHelpFeedback = {
                        navController.navigate(Screen.HelpFeedback.route)
                    },
                    onLogout = {
                        closeActiveRoomCompletely()
                        coroutineScope.launch {
                            AuthManager.signOut(context)
                            userPreferences.clearSession()
                            navController.navigate(Screen.Login.route) {
                                popUpTo(0) { inclusive = true }
                            }
                        }
                    }
                )
            }

            composable(Screen.DataCenter.route) {
                DataCenterScreen(
                    profile = currentProfile,
                    agencyState = agencyState,
                    onBack = { navController.popBackStack() },
                    onJoinAgency = { name, code ->
                        coroutineScope.launch {
                            userPreferences.joinAgency(name = name, code = code)
                        }
                    },
                    onDiamondsUpdated = { newDiamonds ->
                        coroutineScope.launch {
                            userPreferences.saveProfile(
                                loginMethod = currentProfile.loginMethod,
                                name = currentProfile.name,
                                bio = currentProfile.bio,
                                interests = currentProfile.interests,
                                avatarIndex = currentProfile.avatarIndex,
                                diamonds = newDiamonds
                            )
                        }
                    }
                )
            }

            composable(Screen.Family.route) {
                FamilyRouteHost(
                    currentProfile = currentProfile,
                    activeRooms = rooms,
                    initialFamilyId = null,
                    navController = navController,
                    onJoinRoom = ::joinRoomWithChecks,
                    userPreferences = userPreferences,
                    coroutineScope = coroutineScope,
                    myFamilyDetail = myFamilyDetail,
                    onMyFamilyChanged = { myFamilyDetail = it }
                )
            }

            composable(
                route = Screen.FamilyDetailRoute.route,
                arguments = listOf(
                    navArgument("familyId") { type = NavType.StringType }
                )
            ) { backStackEntry ->
                val famId = backStackEntry.arguments?.getString("familyId").orEmpty()
                FamilyRouteHost(
                    currentProfile = currentProfile,
                    activeRooms = rooms,
                    initialFamilyId = famId.ifBlank { null },
                    navController = navController,
                    onJoinRoom = ::joinRoomWithChecks,
                    userPreferences = userPreferences,
                    coroutineScope = coroutineScope,
                    myFamilyDetail = myFamilyDetail,
                    onMyFamilyChanged = { myFamilyDetail = it }
                )
            }

            composable(Screen.AccountSecurity.route) {
                AccountSecurityScreen(
                    profile = currentProfile,
                    onBack = { navController.popBackStack() },
                    onLogout = {
                        closeActiveRoomCompletely()
                        coroutineScope.launch {
                            AuthManager.signOut(context)
                            userPreferences.clearSession()
                            navController.navigate(Screen.Login.route) {
                                popUpTo(0) { inclusive = true }
                            }
                        }
                    }
                )
            }

            composable(Screen.PrivacySettings.route) {
                PrivacySettingsScreen(
                    settings = appSettings,
                    onBack = { navController.popBackStack() },
                    onUpdateSettings = { transform ->
                        coroutineScope.launch {
                            userPreferences.updateAppSettings(transform)
                        }
                    }
                )
            }

            composable(Screen.Blacklist.route) {
                val blockedEntries = remember(roomModerationMap) {
                    roomModerationMap.entries.flatMap { (roomId, state) ->
                        state.blockedUsers.map { roomId to it }
                    }
                }
                BlacklistScreen(
                    globalBlockedUsers = globalBlockedUsers,
                    blockedEntries = blockedEntries,
                    onBack = { navController.popBackStack() },
                    onUnblockGlobal = { entry -> unblockUserGlobally(entry) },
                    onUnblock = { roomId, userId ->
                        if (activeRoomSession?.room?.id == roomId) {
                            val msg = roomController.unblockUser(userId)
                            if (msg != null) {
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            }
                        } else {
                            val currentMod = latestModerationMap[roomId] ?: RoomModerationState()
                            val updatedMod = currentMod.copy(
                                blockedUsers = currentMod.blockedUsers.filterNot { it.userId == userId }
                            )
                            coroutineScope.launch {
                                userPreferences.saveRoomModeration(roomId, updatedMod)
                            }
                            Toast.makeText(
                                context,
                                runtimeStr("User unblocked", "यूज़र अनब्लॉक हो गया"),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                )
            }

            composable(Screen.NotificationsSettings.route) {
                NotificationsSettingsScreen(
                    settings = appSettings,
                    onBack = { navController.popBackStack() },
                    onUpdateSettings = { transform ->
                        coroutineScope.launch {
                            userPreferences.updateAppSettings(transform)
                        }
                    }
                )
            }

            composable(Screen.SoundQuality.route) {
                SoundQualityScreen(
                    settings = appSettings,
                    onBack = { navController.popBackStack() },
                    onUpdateSettings = { transform ->
                        coroutineScope.launch {
                            userPreferences.updateAppSettings(transform)
                        }
                    }
                )
            }

            composable(Screen.HelpFeedback.route) {
                HelpFeedbackScreen(
                    feedbackList = feedbackList,
                    onBack = { navController.popBackStack() },
                    onSubmitFeedback = { category, message ->
                        coroutineScope.launch {
                            userPreferences.submitFeedback(category, message)
                        }
                    }
                )
            }

            composable(
                route = Screen.Room.route,
                arguments = listOf(
                    navArgument("roomId") { type = NavType.StringType }
                )
            ) { backStackEntry ->
                val roomId = backStackEntry.arguments?.getString("roomId").orEmpty()
                val session = activeRoomSession?.takeIf { it.room.id == roomId }
                if (session == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(AuraTheme.colors.background)
                    )
                    LaunchedEffect(roomId) {
                        popToHomeSafely()
                    }
                    return@composable
                }

                val myRole = session.roleOf(RoomController.LOCAL_USER_ID)

                RoomScreen(
                    session = session,
                    isSpeakerOn = isSpeakerOn,
                    speakerLevels = speakerLevels,
                    myEquippedFrameId = currentProfile.equippedFrameId,
                    currentSong = currentSong,
                    isMusicPlaying = isMusicPlaying,
                    isMusicBarVisible = isMusicBarVisible,
                    musicVolume = if (currentSong != null) musicVolume else listenerMusicVolume,
                    musicPositionMs = musicPositionMs,
                    musicDurationMs = musicDurationMs.takeIf { it > 0L } ?: (currentSong?.durationMs ?: 0L),
                    onSeatClick = { seat ->
                        when (val result = roomController.tapSeat(seat.seatNumber)) {
                            SeatTapResult.None -> Unit
                            is SeatTapResult.Message -> {
                                Toast.makeText(context, result.text, Toast.LENGTH_SHORT).show()
                            }
                            is SeatTapResult.OpenParticipant -> {
                                selectedParticipant = result.participant
                            }
                            is SeatTapResult.OpenEmptySeatSheet -> {
                                selectedEmptySeat = result.seat
                            }
                        }
                    },
                    onAudienceClick = { participant ->
                        selectedParticipant = participant
                    },
                    onOpenMemberProfile = { member ->
                        if (member.userId == RoomController.LOCAL_USER_ID) {
                            navController.navigate(Screen.Profile.route)
                        } else {
                            navController.navigate(Screen.UserProfileRoute.createRoute(member.userId))
                        }
                    },
                    onJoinRoomMember = {
                        val joinedNow = roomController.joinRoomAsMember()
                        coroutineScope.launch {
                            userPreferences.addJoinedRoomId(session.room.id)
                        }
                        Toast.makeText(
                            context,
                            if (joinedNow) {
                                runtimeStr("You joined this room as a member!", "आप इस रूम के सदस्य बन गए!")
                            } else {
                                runtimeStr("You are already a member of this room ✓", "आप पहले से इस रूम के सदस्य हैं ✓")
                            },
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    onToggleMic = {
                        toggleMyMicWithPermission()
                    },
                    onToggleSpeaker = {
                        val nowOn = roomController.toggleSpeaker()
                        Toast.makeText(
                            context,
                            if (nowOn) "Speaker On" else "Speaker Off",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    onSendChat = { msg ->
                        roomController.sendRoomChat(
                            text = msg,
                            senderName = currentProfile.name.ifBlank { runtimeStr("You", "आप") }
                        )
                    },
                    onOpenGift = {
                        showGiftSheet = true
                    },
                    onPlayEmoji = { emoji ->
                        val feedback = roomController.playEmoji(emoji)
                        if (feedback != null) {
                            Toast.makeText(context, feedback, Toast.LENGTH_SHORT).show()
                        }
                    },
                    onOpenMusic = {
                        // Only seated users can play music into the room (audience cannot).
                        if (activeRoomSession?.seatNumberOf(RoomController.LOCAL_USER_ID) == null) {
                            Toast.makeText(
                                context,
                                runtimeStr(
                                    "Only seated users can play music",
                                    "सिर्फ सीट पर बैठे यूज़र ही गाना चला सकते हैं"
                                ),
                                Toast.LENGTH_SHORT
                            ).show()
                            return@RoomScreen
                        }
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            audioPermission
                        ) == PackageManager.PERMISSION_GRANTED
                        hasAudioPermission = granted
                        if (granted && songs.isEmpty()) {
                            musicPlayer.loadDeviceSongs()
                        } else if (!granted) {
                            audioPermissionLauncher.launch(audioPermission)
                        }
                        if (currentSong != null) {
                            isMusicBarVisible = true
                        }
                        showMusicPickerSheet = true
                    },
                    onPreviousMusic = {
                        isMusicBarVisible = true
                        musicPlayer.playPrevious()
                    },
                    onToggleMusicPlayPause = { musicPlayer.togglePlayPause() },
                    onNextMusic = {
                        isMusicBarVisible = true
                        musicPlayer.playNext()
                    },
                    onSeekMusic = ::seekActiveMusicTo,
                    onHideMusicBar = { isMusicBarVisible = false },
                    onRestoreMusicBar = { isMusicBarVisible = true },
                    onMusicVolumeChange = { vol ->
                        if (currentSong != null) {
                            musicPlayer.setVolume(vol)
                            voiceEngine.setAudioMixingVolume((vol * 100).toInt())
                        } else {
                            listenerMusicVolume = vol
                            val remoteAudioUid = musicStartedByNumericUid.toIntOrNull() ?: 0
                            voiceEngine.setRemoteUserAudioVolume(remoteAudioUid, (vol * 100).toInt())
                        }
                    },
                    onOpenRoomEdit = {
                        if (myRole == RoomRole.OWNER || myRole == RoomRole.ADMIN) {
                            navController.navigate(Screen.RoomEdit.route)
                        } else {
                            Toast.makeText(
                                context,
                                runtimeStr(
                                    "Only Owner or Admin can edit this room",
                                    "केवल ओनर या एडमिन रूम एडिट कर सकते हैं"
                                ),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    onOpenSettings = {
                        if (myRole == RoomRole.OWNER || myRole == RoomRole.ADMIN) {
                            navController.navigate(Screen.RoomSettings.route)
                        } else {
                            Toast.makeText(
                                context,
                                runtimeStr(
                                    "Only Owner or Admin can open room settings",
                                    "केवल ओनर या एडमिन रूम सेटिंग्स खोल सकते हैं"
                                ),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    onMinimizeRoom = { handleMinimizeAction() },
                    onLeaveRoom = { closeActiveRoomCompletely() },
                    onClearRoomChat = {
                        roomController.clearRoomChat()
                        Toast.makeText(
                            context,
                            runtimeStr("Room chat cleared", "रूम चैट साफ हो गई"),
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    onConsumeEntryBanner = { bannerId ->
                        roomController.consumeEntryBanner(bannerId)
                    },
                    onConsumeEntryEvent = { eventId ->
                        roomController.consumeEntryEvent(eventId)
                    },
                    ownedWallpaperIds = backpackItemIds,
                    myDiamonds = currentProfile.coins.coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
                    onBuyWallpaper = { wp ->
                        val price = wp.priceDiamonds.coerceAtLeast(0)
                        if (currentProfile.coins < price.toLong()) {
                            Toast.makeText(
                                context,
                                runtimeStr("Not enough Coins", "कॉइन कम हैं"),
                                Toast.LENGTH_SHORT
                            ).show()
                        } else {
                            coroutineScope.launch {
                                val paid = userPreferences.spendDiamondsForRoomGift(
                                    totalCost = price,
                                    giftTitle = "Wallpaper: ${wp.name}"
                                )
                                if (!paid) {
                                    Toast.makeText(
                                        context,
                                        runtimeStr("Not enough Coins", "कॉइन कम हैं"),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                } else {
                                    userPreferences.addBackpackItem(wp.itemId)
                                    FirebaseRoomRepository.spendDiamondsInFirestore(
                                        context = context,
                                        amount = price,
                                        newLevel = ProfileStoreData.wealthLevelForXp(currentProfile.wealthXp + price.toLong()),
                                        newWealthXp = currentProfile.wealthXp + price.toLong()
                                    )
                                    Toast.makeText(
                                        context,
                                        runtimeStr(
                                            "Wallpaper bought! Tap it again to Equip.",
                                            "वॉलपेपर खरीदा गया! लगाने के लिए दोबारा दबाएं।"
                                        ),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        }
                    },
                    onSelectWallpaper = { wallpaperUrl ->
                        if (myRole == RoomRole.OWNER) {
                            if (wallpaperUrl.isNotBlank() && !CloudflareR2Uploader.isValidWallpaperAsset(wallpaperUrl)) {
                                Toast.makeText(
                                    context,
                                    runtimeStr("Invalid wallpaper file", "अमान्य वॉलपेपर फ़ाइल"),
                                    Toast.LENGTH_SHORT
                                ).show()
                                return@RoomScreen
                            }
                            val updated = roomController.updateRoomWallpaper(wallpaperUrl)
                            if (updated != null) {
                                rooms = rooms.map { if (it.id == updated.id) updated else it }
                                publishWallpaperStateSignal(
                                    roomId = updated.id,
                                    wallpaperUrl = wallpaperUrl,
                                    ownerUid = currentProfile.uid,
                                    ownerNetworkId = AuthManager.currentAuthUid()
                                )
                                coroutineScope.launch {
                                    userPreferences.upsertSavedRoom(updated)
                                    FirebaseRoomRepository.setRoomWallpaper(
                                        context = context,
                                        roomId = updated.id,
                                        wallpaperUrl = wallpaperUrl
                                    )
                                }
                                Toast.makeText(
                                    context,
                                    runtimeStr(
                                        if (wallpaperUrl.isBlank()) "Default wallpaper applied" else "Room wallpaper updated",
                                        if (wallpaperUrl.isBlank()) "डिफ़ॉल्ट वॉलपेपर लग गया" else "रूम वॉलपेपर बदल गया"
                                    ),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        } else {
                            Toast.makeText(
                                context,
                                runtimeStr(
                                    "Only Room Owner can change room wallpaper",
                                    "केवल रूम ओनर वॉलपेपर बदल सकते हैं"
                                ),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    pendingMentionName = pendingRoomMentionName,
                    onMentionConsumed = { pendingRoomMentionName = null },
                    onTogglePrivateRoom = { isPrivate ->
                        val r = session.room
                        val updated = roomController.updateRoomDetails(
                            newName = r.name,
                            newPhotoPath = r.photoPath,
                            newGradientIndex = r.gradientIndex,
                            newAnnouncement = r.announcement,
                            newCategory = r.category,
                            newLanguage = r.language,
                            newSeatCount = r.seatCount,
                            hasPassword = r.hasPassword,
                            password = r.password,
                            seatPermission = r.seatPermission,
                            micPermission = r.micPermission,
                            isPrivateRoom = isPrivate
                        )
                        if (updated != null) {
                            persistRoomChanges(updated)
                            Toast.makeText(
                                context,
                                if (isPrivate) {
                                    runtimeStr("Room set to Private", "रूम प्राइवेट कर दिया गया")
                                } else {
                                    runtimeStr("Room set to Public", "रूम पब्लिक कर दिया गया")
                                },
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    onUnblockUser = { userId ->
                        val feedback = roomController.unblockUser(userId)
                        if (feedback != null) {
                            Toast.makeText(context, feedback, Toast.LENGTH_SHORT).show()
                        }
                    },
                    activeLaunchGift = activeLaunchGift,
                    onLaunchGiftArrived = {
                        activeLaunchGift = null
                        val stage = pendingStageAfterLaunch
                        pendingStageAfterLaunch = null
                        if (stage != null) {
                            activeStageGift = stage
                        }
                    },
                    activeStageGift = activeStageGift,
                    onStageGiftCompleted = { succeeded ->
                        activeStageGift = null
                        val wave = pendingFlyAfterStage
                        pendingFlyAfterStage = null
                        if (succeeded && wave != null) {
                            flyWaveQueue = flyWaveQueue + wave
                        }
                    },
                    activeFlyGift = currentFlyWave,
                    onFlyGiftArrived = { landedSeats ->
                        val landedGift = currentFlyWave?.gift
                        currentFlyWave = null
                        val validSeats = landedSeats.filterNotNull()
                        if (validSeats.isNotEmpty() && landedGift != null) {
                            isFlySettling = true
                            val ts = System.nanoTime()
                            seatBurstTriggers = seatBurstTriggers + validSeats.associateWith { landedGift to ts }
                            coroutineScope.launch {
                                delay(290L)
                                seatBurstTriggers = seatBurstTriggers - validSeats.toSet()
                                isFlySettling = false
                            }
                        }
                    },
                    seatBurstTriggers = seatBurstTriggers,
                    comboCount = activeGiftCombo?.count ?: 0,
                    comboResetToken = activeGiftCombo?.resetToken ?: 0L,
                    onComboTap = {
                        val combo = activeGiftCombo ?: return@RoomScreen
                        val liveSession = activeRoomSession ?: return@RoomScreen
                        val unitCost = combo.gift.priceDiamonds * combo.recipients.size
                        val myAuthUid = AuthManager.currentAuthUid()
                        if (!AuraSignalingManager.isConnected.value) {
                            val myNumUid = currentProfile.uid.ifBlank { myAuthUid }
                            AuraSignalingManager.connect(
                                context = context.applicationContext,
                                scope = coroutineScope,
                                userId = myNumUid,
                                roomId = combo.roomId
                            )
                            Toast.makeText(
                                context,
                                "Live khabar nahi jud rahi",
                                Toast.LENGTH_SHORT
                            ).show()
                            return@RoomScreen
                        }
                        coroutineScope.launch {
                            val nextCount = combo.count + 1
                            val recNetIds = combo.recipients.map {
                                if (it.userId == RoomController.LOCAL_USER_ID) myAuthUid else it.userId
                            }
                            val paid = userPreferences.recordPendingGiftTap(
                                comboId = combo.comboId,
                                authUid = myAuthUid,
                                roomId = combo.roomId,
                                senderUid = currentProfile.uid,
                                senderName = combo.senderName,
                                senderAvatarUrl = currentProfile.avatarUrl,
                                senderFrameId = currentProfile.equippedFrameId,
                                senderCountry = currentProfile.country.ifBlank { "India" },
                                recipientNetworkIds = recNetIds,
                                recipientUids = combo.recipients.map { it.uid },
                                recipientNames = combo.recipients.map { it.name },
                                unitCost = unitCost,
                                giftName = combo.gift.name,
                                targetLabel = combo.targetLabel,
                                giftCount = nextCount,
                                giftId = combo.gift.id
                            )
                            if (!paid) {
                                activeGiftCombo = null
                                settleActiveComboNow(combo)
                                Toast.makeText(
                                    context,
                                    runtimeStr("Not enough Coins", "कॉइन कम हैं"),
                                    Toast.LENGTH_SHORT
                                ).show()
                                showGiftLowDiamondDialog = true
                            } else {
                                val eventId = "gift_${currentProfile.uid}_${System.currentTimeMillis()}_${System.nanoTime()}"
                                processedGiftEventIds.add(eventId)
                                val signalPayload = buildGiftSignalPayload(
                                    roomId = combo.roomId,
                                    eventId = eventId,
                                    comboId = combo.comboId,
                                    comboCount = nextCount,
                                    gift = combo.gift,
                                    senderProfile = currentProfile,
                                    senderName = combo.senderName,
                                    myAuthUid = myAuthUid,
                                    recipients = combo.recipients,
                                    targetLabel = combo.targetLabel,
                                    isAll = combo.targetLabel == "All",
                                    isSelf = combo.recipients.size == 1 &&
                                        combo.recipients.first().userId == RoomController.LOCAL_USER_ID
                                )
                                val published = AuraSignalingManager.publish(
                                    type = "gift",
                                    payload = signalPayload,
                                    roomId = combo.roomId,
                                    eventIdOverride = eventId,
                                    onResult = { ok ->
                                        if (!ok) {
                                            coroutineScope.launch {
                                                userPreferences.rollbackPendingGiftTap(
                                                    comboId = combo.comboId,
                                                    unitCost = unitCost,
                                                    targetLabel = combo.targetLabel,
                                                    giftName = combo.gift.name
                                                )
                                                Toast.makeText(
                                                    context,
                                                    "Live khabar nahi jud rahi",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        }
                                    }
                                )
                                if (!published) {
                                    userPreferences.rollbackPendingGiftTap(
                                        comboId = combo.comboId,
                                        unitCost = unitCost,
                                        targetLabel = combo.targetLabel,
                                        giftName = combo.gift.name
                                    )
                                    Toast.makeText(
                                        context,
                                        "Live khabar nahi jud rahi",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    return@launch
                                }

                                activeGiftCombo = combo.copy(
                                    count = nextCount,
                                    resetToken = System.nanoTime()
                                )
                                val giftPattiUrl = ProfileStoreData
                                    .shopItemById(currentProfile.equippedGiftPattiId)
                                    ?.frameAssetName
                                triggerRoomGiftAnimationAndPatti(
                                    session = liveSession,
                                    gift = combo.gift,
                                    comboId = combo.comboId,
                                    comboCount = nextCount,
                                    senderUid = currentProfile.uid,
                                    senderNetworkId = myAuthUid,
                                    senderName = combo.senderName,
                                    senderPhotoUrl = currentProfile.avatarUrl,
                                    senderAvatarIndex = currentProfile.avatarIndex,
                                    senderFrameId = currentProfile.equippedFrameId,
                                    senderVipLevel = currentProfile.vipLevel,
                                    senderLevel = currentProfile.level,
                                    giftPattiUrl = giftPattiUrl,
                                    targetLabel = combo.targetLabel,
                                    recipientPairs = combo.recipients.map { it.uid to it.userId },
                                    isRemote = false,
                                    isComboTap = true
                                )
                            }
                        }
                    },
                    onComboExpired = {
                        val combo = activeGiftCombo ?: return@RoomScreen
                        activeGiftCombo = null
                        settleActiveComboNow(combo)
                    },
                    onReportRoom = { rReason, rDetail, rType, alsoBlock ->
                        val targetRoom = session.room
                        val ownerAuth = targetRoom.ownerId.removePrefix("owner_").trim()
                        submitUnifiedReport(
                            reportedUid = targetRoom.ownerUid.ifBlank { ownerAuth.ifBlank { targetRoom.uid } },
                            reportedAuthUid = ownerAuth,
                            reportedName = targetRoom.hostName.ifBlank { targetRoom.name },
                            reportedPhotoUrl = targetRoom.photoPath.orEmpty(),
                            roomId = targetRoom.uid.ifBlank { targetRoom.id },
                            roomName = targetRoom.name,
                            reason = rReason,
                            detail = rDetail,
                            adminType = rType,
                            alsoBlockUser = alsoBlock
                        )
                    },
                    onReportChatMessage = { msg ->
                        if (!msg.isSystem && !msg.isFromMe) {
                            val allPeople = session.seats.mapNotNull { it.occupant } + session.audience + session.savedMembers
                            val matchedSender = allPeople.firstOrNull {
                                (msg.senderUid.isNotBlank() && it.uid == msg.senderUid) ||
                                    (msg.senderUserId.isNotBlank() && it.userId == msg.senderUserId) ||
                                    it.name == msg.senderName
                            }
                            val targetUid = msg.senderUid.ifBlank { matchedSender?.uid.orEmpty() }
                                .ifBlank { msg.senderUserId }
                            val targetAuth = msg.senderUserId.ifBlank { matchedSender?.userId.orEmpty() }
                            if (targetUid.isNotBlank()) {
                                pendingReportTarget = PendingReportTarget(
                                    title = runtimeStr("Report ${msg.senderName}", "${msg.senderName} की रिपोर्ट करें"),
                                    reportedUid = targetUid,
                                    reportedAuthUid = targetAuth,
                                    reportedName = msg.senderName,
                                    reportedPhotoUrl = matchedSender?.avatarUrl.orEmpty(),
                                    roomId = session.room.uid.ifBlank { session.room.id },
                                    roomName = session.room.name,
                                    isRoomReport = false,
                                    isChatReport = true,
                                    messagePreview = msg.text,
                                    canBlockUser = true
                                )
                            }
                        }
                    }
                )
            }

            composable(Screen.RoomEdit.route) {
                val session = activeRoomSession ?: return@composable
                RoomEditScreen(
                    room = session.room,
                    onBack = { navController.popBackStack() },
                    onSave = { name, photoPath, gradientIndex, announcement, category, language, seatCount, hasPassword, password, seatPerm, micPerm, isPrivateRoom ->
                        val updated = roomController.updateRoomDetails(
                            newName = name,
                            newPhotoPath = photoPath,
                            newGradientIndex = gradientIndex,
                            newAnnouncement = announcement,
                            newCategory = category,
                            newLanguage = language,
                            newSeatCount = seatCount,
                            hasPassword = hasPassword,
                            password = password,
                            seatPermission = seatPerm,
                            micPermission = micPerm,
                            isPrivateRoom = isPrivateRoom
                        )
                        if (updated != null) {
                            persistRoomChanges(updated)
                            FloatingRoomBridge.updateSnapshot(
                                FloatingRoomSnapshot(
                                    roomId = updated.id,
                                    roomName = updated.name,
                                    hostName = updated.hostName,
                                    avatarIndex = updated.hostAvatarIndex,
                                    hostAvatarUrl = updated.hostAvatarUrl,
                                    roomPhotoPath = updated.photoPath,
                                    roomGradientIndex = updated.gradientIndex,
                                    roomEmoji = updated.emoji
                                )
                            )
                            Toast.makeText(
                                context,
                                runtimeStr("Room updated", "रूम अपडेट हो गया"),
                                Toast.LENGTH_SHORT
                            ).show()
                            navController.popBackStack()
                        }
                    }
                )
            }

            composable(Screen.RoomSettings.route) {
                val session = activeRoomSession ?: return@composable
                val myRole = session.roleOf(RoomController.LOCAL_USER_ID)
                RoomSettingsScreen(
                    session = session,
                    myRole = myRole,
                    onBack = { navController.popBackStack() },
                    onSaveInfo = { name, category, hasPassword, password ->
                        val updated = roomController.updateRoomSettings(name, category, hasPassword, password)
                        if (updated != null) {
                            persistRoomChanges(updated)
                            Toast.makeText(
                                context,
                                runtimeStr("Room settings saved", "रूम सेटिंग्स सेव हो गईं"),
                                Toast.LENGTH_SHORT
                            ).show()
                            navController.popBackStack()
                        }
                    },
                    onToggleSeatLock = { seatNum ->
                        val feedback = roomController.toggleSeatLock(seatNum)
                        if (feedback != null) {
                            Toast.makeText(context, feedback, Toast.LENGTH_SHORT).show()
                        }
                    },
                    onLockAllEmptySeats = { lock ->
                        roomController.lockAllEmptySeats(lock)
                        Toast.makeText(
                            context,
                            if (lock) {
                                runtimeStr("Empty seats locked", "खाली सीटें लॉक हो गईं")
                            } else {
                                runtimeStr("All seats unlocked", "सभी सीटें अनलॉक हो गईं")
                            },
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    onMuteAll = {
                        roomController.muteAllParticipants()
                        Toast.makeText(
                            context,
                            runtimeStr("All mics muted", "सभी के माइक बंद कर दिए गए"),
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    onUnblockUser = { userId ->
                        val feedback = roomController.unblockUser(userId)
                        if (feedback != null) {
                            Toast.makeText(context, feedback, Toast.LENGTH_SHORT).show()
                        }
                    },
                    onRemoveAdmin = { userId ->
                        val feedback = roomController.toggleAdmin(userId)
                        if (feedback != null) {
                            Toast.makeText(context, feedback, Toast.LENGTH_SHORT).show()
                        }
                    },
                    onCloseRoomForever = {
                        closeActiveRoomCompletely()
                        Toast.makeText(
                            context,
                            runtimeStr("Room closed", "रूम बंद कर दिया गया"),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                )
            }

            composable(
                route = Screen.UserProfileRoute.route,
                arguments = listOf(
                    navArgument("userId") { type = NavType.StringType }
                )
            ) { backStackEntry ->
                val rawUserId = backStackEntry.arguments?.getString("userId").orEmpty()
                val myAuthUid = AuthManager.currentAuthUid()
                val isMe = rawUserId == "me" ||
                    rawUserId == RoomController.LOCAL_USER_ID ||
                    (myAuthUid.isNotBlank() && rawUserId == myAuthUid) ||
                    (currentProfile.uid.isNotBlank() && rawUserId == currentProfile.uid)

                val user = if (isMe) {
                    DiscoverUser(
                        id = myAuthUid.ifBlank { currentProfile.uid.ifBlank { "me" } },
                        name = currentProfile.name.ifBlank { "Aura User" },
                        bio = currentProfile.bio,
                        uid = currentProfile.uid,
                        category = "All",
                        followersCount = currentProfile.followers,
                        followingCount = currentProfile.following,
                        avatarIndex = currentProfile.avatarIndex,
                        isTrending = currentProfile.wealthXp > 0,
                        isOnline = true,
                        avatarUrl = currentProfile.avatarUrl,
                        equippedFrameId = currentProfile.equippedFrameId
                    )
                } else {
                    DiscoverCatalog.findUserById(rawUserId)
                        ?: rankedUsers.firstOrNull { it.userId == rawUserId || it.uid == rawUserId }?.let { rec ->
                            DiscoverUser(
                                id = rec.userId,
                                name = rec.name,
                                bio = "Aura Live User • Lv.${rec.level}",
                                uid = rec.uid,
                                category = "All",
                                followersCount = rec.followersCount,
                                followingCount = 0,
                                avatarIndex = 0,
                                isTrending = rec.giftTotal > 0L,
                                isOnline = true,
                                avatarUrl = rec.avatarUrl,
                                equippedFrameId = rec.equippedFrameId
                            )
                        }
                        ?: activeRoomSession?.findParticipant(rawUserId)?.let { p ->
                            DiscoverUser(
                                id = p.userId,
                                name = p.name,
                                bio = "UID: ${p.uid}",
                                uid = p.uid,
                                category = "All",
                                followersCount = 0,
                                followingCount = 0,
                                avatarIndex = p.avatarIndex,
                                isTrending = false,
                                isOnline = true,
                                avatarUrl = p.avatarUrl,
                                equippedFrameId = p.frameId
                            )
                        }
                        ?: DiscoverUser(
                            id = rawUserId,
                            name = "Aura User",
                            bio = "",
                            uid = rawUserId,
                            category = "All",
                            followersCount = 0,
                            followingCount = 0,
                            avatarIndex = 0,
                            isTrending = false,
                            isOnline = false
                        )
                }

                var wallData by remember(rawUserId) {
                    mutableStateOf<com.auralive.app.data.UserProfileWallData?>(null)
                }
                var isUploadingCover by remember { mutableStateOf(false) }

                LaunchedEffect(rawUserId) {
                    wallData = FirebaseRoomRepository.fetchUserProfileWallData(context, rawUserId)
                }

                val coverPickerLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.GetContent()
                ) { uri ->
                    if (uri == null || isUploadingCover) return@rememberLauncherForActivityResult
                    isUploadingCover = true
                    coroutineScope.launch {
                        try {
                            val result = com.auralive.app.data.CloudflareR2Uploader.uploadImageUri(
                                context = context,
                                uri = uri,
                                uid = currentProfile.uid,
                                userName = currentProfile.name.ifBlank { "user" },
                                folder = "wall"
                            )
                            val newCover = result?.urlOrPath.orEmpty()
                            if (newCover.isNotBlank()) {
                                userPreferences.setCoverUrl(newCover)
                                FirebaseRoomRepository.saveUserCoverUrl(context, newCover)
                                wallData = (wallData ?: com.auralive.app.data.UserProfileWallData(
                                    userId = user.id,
                                    uid = currentProfile.uid,
                                    name = currentProfile.name
                                )).copy(coverUrl = newCover)
                                Toast.makeText(
                                    context,
                                    runtimeStr("Wall photo updated!", "वॉल फोटो अपडेट हो गई!"),
                                    Toast.LENGTH_SHORT
                                ).show()
                            } else {
                                Toast.makeText(
                                    context,
                                    runtimeStr("Failed to upload wall photo", "वॉल फोटो अपलोड नहीं हुई"),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        } finally {
                            isUploadingCover = false
                        }
                    }
                }

                val mergedWallData = remember(wallData, isMe, currentProfile, familyState, myFamilyDetail) {
                    val base = wallData
                    if (isMe) {
                        val famId = base?.familyId?.ifBlank { null } ?: myFamilyDetail?.id.orEmpty()
                        val famName = base?.familyName?.ifBlank { null }
                            ?: myFamilyDetail?.name?.ifBlank { null }
                            ?: familyState?.name.orEmpty()
                        val famLogo = base?.familyLogoUrl?.ifBlank { null } ?: myFamilyDetail?.logoUrl.orEmpty()
                        val famLevel = maxOf(base?.familyLevel ?: 1, myFamilyDetail?.level ?: 1)
                        val famMembers = if ((base?.familyMembersCount ?: 0) > 0) {
                            base?.familyMembersCount ?: 0
                        } else {
                            myFamilyDetail?.memberCount ?: (familyState?.members?.size ?: 0)
                        }
                        com.auralive.app.data.UserProfileWallData(
                            userId = base?.userId ?: user.id,
                            uid = currentProfile.uid.ifBlank { base?.uid ?: user.uid },
                            name = currentProfile.name.ifBlank { base?.name ?: user.name },
                            bio = currentProfile.bio.ifBlank { base?.bio.orEmpty() },
                            avatarUrl = currentProfile.avatarUrl.ifBlank { base?.avatarUrl.orEmpty() },
                            coverUrl = currentProfile.coverUrl.ifBlank { base?.coverUrl.orEmpty() },
                            country = currentProfile.country.ifBlank { base?.country.orEmpty() },
                            equippedFrameId = currentProfile.equippedFrameId ?: base?.equippedFrameId,
                            vipLevel = maxOf(currentProfile.vipLevel, base?.vipLevel ?: 0),
                            equippedProfileCardId = currentProfile.equippedProfileCardId ?: base?.equippedProfileCardId,
                            level = maxOf(currentProfile.level, base?.level ?: 0),
                            wealthXp = maxOf(currentProfile.wealthXp, base?.wealthXp ?: 0L),
                            charmTotal = base?.charmTotal ?: 0L,
                            followCount = base?.followCount ?: currentProfile.following,
                            fansCount = base?.fansCount ?: currentProfile.followers,
                            familyId = famId,
                            familyName = famName,
                            familyLogoUrl = famLogo,
                            familyLevel = famLevel,
                            familyMembersCount = famMembers,
                            cpPartnerUid = base?.cpPartnerUid.orEmpty(),
                            cpPartnerName = base?.cpPartnerName.orEmpty(),
                            cpPartnerAvatarUrl = base?.cpPartnerAvatarUrl.orEmpty(),
                            cpPoints = base?.cpPoints ?: 0L,
                            receivedGifts = base?.receivedGifts ?: emptyMap(),
                            topGifters = base?.topGifters ?: emptyList()
                        )
                    } else {
                        base
                    }
                }

                val targetUidForMoments = mergedWallData?.uid?.ifBlank { null } ?: user.uid
                val userMoments = remember(moments, user.id, targetUidForMoments) {
                    moments.filter { post ->
                        post.authorId == user.id ||
                            (targetUidForMoments.isNotBlank() && post.authorUid == targetUidForMoments) ||
                            (isMe && post.authorId == RoomController.LOCAL_USER_ID)
                    }
                }

                val userHasRoom = remember(rooms, currentProfile.myRoomId, isMe, targetUidForMoments) {
                    if (isMe) {
                        currentProfile.myRoomId.isNotBlank() || findMyRoom() != null
                    } else {
                        rooms.any { it.ownerId == user.id || (targetUidForMoments.isNotBlank() && it.ownerUid == targetUidForMoments) }
                    }
                }

                UserProfileScreen(
                    user = user,
                    wallData = mergedWallData,
                    isMe = isMe,
                    isFollowing = followedUserIds.contains(user.id),
                    isUploadingCover = isUploadingCover,
                    userMoments = userMoments,
                    hasRoom = userHasRoom,
                    onBack = { navController.popBackStack() },
                    onToggleFollow = {
                        toggleFollowEverywhere(targetUserId = user.id, targetName = user.name)
                    },
                    onMessageClick = {
                        openChatWithUser(user)
                    },
                    onChangeCoverPhoto = {
                        coverPickerLauncher.launch("image/*")
                    },
                    onOpenFamily = { targetFamId ->
                        if (targetFamId.isNullOrBlank()) {
                            navController.navigate(Screen.Family.route)
                        } else {
                            navController.navigate(Screen.FamilyDetailRoute.createRoute(targetFamId))
                        }
                    },
                    onOpenGifterProfile = { gifterId ->
                        navController.navigate(Screen.UserProfileRoute.createRoute(gifterId))
                    },
                    onReportUserClick = {
                        if (!isMe) {
                            val repAuthUid = (mergedWallData?.userId?.takeIf { it.isNotBlank() } ?: user.id)
                                .removePrefix("uid_")
                                .removePrefix("owner_")
                            val repUid = (mergedWallData?.uid?.takeIf { it.isNotBlank() } ?: user.uid)
                                .ifBlank { repAuthUid }
                            pendingReportTarget = PendingReportTarget(
                                title = runtimeStr("Report ${user.name}", "${user.name} की रिपोर्ट करें"),
                                reportedUid = repUid,
                                reportedAuthUid = if (repAuthUid == repUid) "" else repAuthUid,
                                reportedName = mergedWallData?.name?.ifBlank { null } ?: user.name,
                                reportedPhotoUrl = mergedWallData?.avatarUrl?.ifBlank { null } ?: user.avatarUrl,
                                canBlockUser = true
                            )
                        }
                    }
                )
            }

            composable(
                route = Screen.Chat.route,
                arguments = listOf(
                    navArgument("userId") { type = NavType.StringType }
                )
            ) { backStackEntry ->
                val userId = backStackEntry.arguments?.getString("userId").orEmpty()
                val thread = allChatThreads.firstOrNull { it.userId == userId }
                    ?: DiscoverCatalog.findUserById(userId)?.let { user ->
                        ChatThread(
                            userId = user.id,
                            userName = user.name,
                            uid = user.uid,
                            avatarIndex = user.avatarIndex,
                            isOnline = user.isOnline,
                            unreadCount = 0,
                            lastTimeLabel = runtimeStr("Just now", "अभी"),
                            messages = emptyList(),
                            avatarUrl = user.avatarUrl,
                            equippedFrameId = user.equippedFrameId
                        )
                    }
                if (thread == null) {
                    LaunchedEffect(Unit) { navController.popBackStack() }
                    return@composable
                }

                var remoteMessages by remember(thread.userId) {
                    mutableStateOf<List<ChatMessage>>(emptyList())
                }
                DisposableEffect(thread.userId, myAuthUid) {
                    val registration = FirebaseRoomRepository.observeDirectMessages(
                        context = context,
                        myUid = myAuthUid,
                        otherUid = thread.userId,
                        clearUnread = thread.unreadCount > 0
                    ) { messages -> remoteMessages = messages }
                    onDispose { registration?.remove() }
                }

                var optimisticMessages by remember(thread.userId) {
                    mutableStateOf<List<ChatMessage>>(emptyList())
                }
                LaunchedEffect(remoteMessages) {
                    val remoteIds = remoteMessages.map { it.id }.toSet()
                    if (optimisticMessages.any { it.id in remoteIds }) {
                        optimisticMessages = optimisticMessages.filterNot { it.id in remoteIds }
                    }
                }

                val localMessages = if (myAuthUid.isBlank()) {
                    chatThreads.firstOrNull { it.userId == thread.userId }?.messages.orEmpty()
                } else {
                    emptyList()
                }
                val mergedMessages = remember(remoteMessages, optimisticMessages, localMessages) {
                    (remoteMessages + optimisticMessages + localMessages).distinctBy { it.id }
                }

                var partnerMeta by remember(thread.userId) {
                    mutableStateOf<FirebaseRoomRepository.PartnerChatMeta?>(null)
                }
                LaunchedEffect(thread.userId) {
                    partnerMeta = FirebaseRoomRepository.fetchPartnerChatMeta(context, thread.userId)
                }

                val displayThread = thread.copy(
                    userName = partnerMeta?.name?.ifBlank { null } ?: thread.userName,
                    uid = partnerMeta?.uid?.ifBlank { null } ?: thread.uid,
                    avatarUrl = partnerMeta?.avatarUrl?.ifBlank { null } ?: thread.avatarUrl,
                    equippedFrameId = partnerMeta?.equippedFrameId ?: thread.equippedFrameId,
                    equippedBubbleId = partnerMeta?.equippedBubbleId ?: thread.equippedBubbleId,
                    messages = mergedMessages
                )

                val isPartnerBlocked = remember(displayThread, blockedAuthUids, blockedNumericUids) {
                    displayThread.userId in blockedAuthUids ||
                        (displayThread.uid.isNotBlank() && displayThread.uid in blockedNumericUids)
                }

                ChatScreen(
                    thread = displayThread,
                    myProfile = currentProfile,
                    partnerFrameId = displayThread.equippedFrameId,
                    partnerBubbleId = displayThread.equippedBubbleId,
                    partnerUidLabel = displayThread.uid,
                    partnerVipLevel = partnerMeta?.vipLevel ?: 0,
                    isPartnerBlocked = isPartnerBlocked,
                    onUnblockPartner = {
                        val matching = globalBlockedUsers.firstOrNull {
                            it.authUid == displayThread.userId ||
                                (displayThread.uid.isNotBlank() && it.uid == displayThread.uid)
                        } ?: GlobalBlockedUser(
                            authUid = displayThread.userId,
                            uid = displayThread.uid,
                            name = displayThread.userName,
                            avatarUrl = displayThread.avatarUrl
                        )
                        unblockUserGlobally(matching)
                    },
                    onReportMessage = { msg ->
                        if (!msg.isFromMe) {
                            pendingReportTarget = PendingReportTarget(
                                title = runtimeStr("Report ${displayThread.userName}", "${displayThread.userName} की रिपोर्ट करें"),
                                reportedUid = displayThread.uid.ifBlank { displayThread.userId },
                                reportedAuthUid = displayThread.userId,
                                reportedName = displayThread.userName,
                                reportedPhotoUrl = displayThread.avatarUrl,
                                isRoomReport = false,
                                isChatReport = true,
                                messagePreview = msg.text,
                                canBlockUser = true
                            )
                        }
                    },
                    onOpenPartnerProfile = {
                        navController.navigate(Screen.UserProfileRoute.createRoute(displayThread.userId))
                    },
                    onBack = { navController.popBackStack() },
                    onSendMessage = { text ->
                        if (isPartnerBlocked) return@ChatScreen
                        if (myAuthUid.isBlank()) {
                            sendMessageToUser(userId = thread.userId, text = text)
                            return@ChatScreen
                        }
                        val clientMsgId = "${System.currentTimeMillis()}_${myAuthUid.take(6)}_${optimisticMessages.size}"
                        optimisticMessages = optimisticMessages + ChatMessage(
                            id = clientMsgId,
                            text = text.trim(),
                            isFromMe = true,
                            timestampLabel = runtimeStr("Just now", "अभी"),
                            bubbleId = currentProfile.equippedBubbleId
                        )
                        coroutineScope.launch {
                            val sent = FirebaseRoomRepository.sendDirectMessage(
                                context = context,
                                myUid = myAuthUid,
                                myName = currentProfile.name.ifBlank { "User" },
                                myPhoto = currentProfile.avatarUrl,
                                myFrameId = currentProfile.equippedFrameId,
                                myBubbleId = currentProfile.equippedBubbleId,
                                otherUid = thread.userId,
                                otherName = displayThread.userName,
                                otherPhoto = displayThread.avatarUrl,
                                otherFrameId = displayThread.equippedFrameId,
                                msgId = clientMsgId,
                                text = text
                            )
                            if (!sent) {
                                optimisticMessages = optimisticMessages.filterNot { it.id == clientMsgId }
                                Toast.makeText(
                                    context,
                                    runtimeStr(
                                        "Message not sent (user may have blocked you)",
                                        "मैसेज नहीं गया (यूज़र ने ब्लॉक किया हो सकता है)"
                                    ),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    }
                )
            }
        }

        // In-App Draggable Floating Bubble when minimized without System Overlay permission
        val minimizedSession = activeRoomSession
        if (minimizedSession != null &&
            minimizedSession.isMinimized &&
            currentRoute != Screen.Room.route &&
            currentRoute != Screen.RoomSettings.route &&
            currentRoute != Screen.RoomEdit.route &&
            !Settings.canDrawOverlays(context)
        ) {
            InAppFloatingBubble(
                hostName = minimizedSession.room.hostName,
                hostAvatarIndex = minimizedSession.room.hostAvatarIndex,
                hostAvatarUrl = minimizedSession.room.hostAvatarUrl,
                roomPhotoPath = minimizedSession.room.photoPath,
                roomGradientIndex = minimizedSession.room.gradientIndex,
                roomEmoji = minimizedSession.room.emoji,
                onOpenRoom = { reopenMinimizedRoom() },
                onCloseRoom = { closeActiveRoomCompletely() }
            )
        }

        // Global VIP Gift Announcement Sliding Banner (Right -> Pause -> Left across all screens)
        val vipBanner = activeVipBanner
        if (vipBanner != null && vipBanner.roomId == activeRoomSession?.room?.id) {
            VipGiftAnnouncementOverlay(
                banner = vipBanner,
                onFinished = { finishedId ->
                    if (activeVipBanner?.id == finishedId) {
                        activeVipBanner = null
                    }
                },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .zIndex(60f)
            )
        }
    }

    val activeSession = activeRoomSession
    val participantSheetTarget = selectedParticipant
    if (activeSession != null && participantSheetTarget != null) {
        val baseTarget = activeSession.findParticipant(participantSheetTarget.userId)
            ?: participantSheetTarget
        val freshTarget = if (baseTarget.userId == RoomController.LOCAL_USER_ID) {
            baseTarget.copy(
                vipLevel = if (currentProfile.vipHideBadge) 0 else currentProfile.vipLevel,
                cardSkinId = currentProfile.equippedProfileCardId
            )
        } else {
            baseTarget
        }
        val isSeated = activeSession.seats.any { it.occupant?.userId == freshTarget.userId }
        val emptySeats = activeSession.seats.filter { it.occupant == null }

        ParticipantActionSheet(
            participant = freshTarget,
            myRole = activeSession.roleOf(RoomController.LOCAL_USER_ID),
            isSeated = isSeated,
            availableEmptySeats = emptySeats,
            onDismiss = { selectedParticipant = null },
            onViewProfile = {
                if (freshTarget.userId == RoomController.LOCAL_USER_ID) {
                    navigateTopTab(Screen.Profile.route)
                } else {
                    navController.navigate(Screen.UserProfileRoute.createRoute(freshTarget.userId))
                }
            },
            onSendMessage = {
                openChatByInfo(
                    userId = freshTarget.userId,
                    name = freshTarget.name,
                    uid = freshTarget.uid,
                    avatarIndex = freshTarget.avatarIndex,
                    isOnline = true
                )
            },
            onRemoveFromSeat = {
                val msg = if (freshTarget.userId == RoomController.LOCAL_USER_ID) {
                    // Leaving the seat stops the music I was playing for the room.
                    val wasPlaying = musicPlayer.currentSong.value != null ||
                        activeRoomSession?.room?.musicStartedByUid == AuthManager.currentAuthUid()
                    musicPlayer.stopAndClear()
                    voiceEngine.stopAudioMixing()
                    isMusicBarVisible = false
                    musicPositionMs = 0L
                    musicDurationMs = 0L
                    if (wasPlaying) {
                        roomController.updateRoomMusic("", "", false, "", "")
                        activeRoomSession?.room?.id?.let { rid ->
                            publishMusicStateSignal(
                                roomId = rid,
                                title = "",
                                artist = "",
                                isPlaying = false,
                                startedBy = "",
                                startedByUid = "",
                                startedByNumericUid = "",
                                volume = musicVolume
                            )
                        }
                    }
                    roomController.stepDownFromSeat()
                } else {
                    roomController.removeFromSeat(freshTarget.userId)
                }
                if (msg != null) Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            },
            onAssignToSeat = { seatNum ->
                val msg = roomController.assignUserToSeat(freshTarget.userId, seatNum)
                if (msg != null) Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            },
            onToggleMute = {
                if (freshTarget.userId == RoomController.LOCAL_USER_ID) {
                    toggleMyMicWithPermission()
                } else {
                    val msg = roomController.toggleMuteParticipant(freshTarget.userId)
                    if (msg != null) Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            },
            onToggleAdmin = {
                val msg = roomController.toggleAdmin(freshTarget.userId)
                if (msg != null) Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            },
            onKickOut = {
                val msg = roomController.kickUser(freshTarget.userId)
                if (msg != null) Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            },
            onBlockUser = {
                val msg = roomController.blockUser(freshTarget.userId)
                coroutineScope.launch {
                    val added = FirebaseRoomRepository.setUserBlockedRemote(
                        context = context,
                        targetUid = freshTarget.userId,
                        blocked = true,
                        targetNumericUid = freshTarget.uid,
                        targetName = freshTarget.name,
                        targetAvatarUrl = freshTarget.avatarUrl
                    )
                    if (added != null) {
                        userPreferences.addBlockedUser(added)
                    }
                }
                if (msg != null) Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            },
            onMentionUser = {
                pendingRoomMentionName = freshTarget.username.ifBlank {
                    FirebaseRoomRepository.deriveUsername("", "", freshTarget.uid)
                }
            },
            onReportUser = { rReason, rDetail, rType, alsoBlock ->
                submitUnifiedReport(
                    reportedUid = freshTarget.uid.ifBlank { freshTarget.userId },
                    reportedAuthUid = freshTarget.userId,
                    reportedName = freshTarget.name,
                    reportedPhotoUrl = freshTarget.avatarUrl,
                    roomId = activeSession.room.uid.ifBlank { activeSession.room.id },
                    roomName = activeSession.room.name,
                    reason = rReason,
                    detail = rDetail,
                    adminType = rType,
                    alsoBlockUser = alsoBlock
                )
            }
        )
    }

    val forcedExitNotice = forcedExitNoticeMessage
    if (forcedExitNotice != null) {
        val colors = AuraTheme.colors
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { forcedExitNoticeMessage = null },
            containerColor = colors.surface,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = {
                Text(
                    text = appStr("Room Closed", "रूम बंद"),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(text = forcedExitNotice)
            },
            confirmButton = {
                androidx.compose.material3.TextButton(
                    onClick = { forcedExitNoticeMessage = null }
                ) {
                    Text("OK", color = colors.accentPink, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    val activeReportTarget = pendingReportTarget
    if (activeReportTarget != null) {
        AuraReportDialog(
            targetTitle = activeReportTarget.title,
            isRoomReport = activeReportTarget.isRoomReport,
            isChatReport = activeReportTarget.isChatReport,
            messagePreview = activeReportTarget.messagePreview,
            canBlockUser = activeReportTarget.canBlockUser,
            isSubmitting = isSubmittingReport,
            onDismiss = {
                if (!isSubmittingReport) pendingReportTarget = null
            },
            onSubmit = { reason, detail, adminType, alsoBlock ->
                submitUnifiedReport(
                    reportedUid = activeReportTarget.reportedUid,
                    reportedAuthUid = activeReportTarget.reportedAuthUid,
                    reportedName = activeReportTarget.reportedName,
                    reportedPhotoUrl = activeReportTarget.reportedPhotoUrl,
                    roomId = activeReportTarget.roomId,
                    roomName = activeReportTarget.roomName,
                    reason = reason,
                    detail = detail,
                    adminType = adminType,
                    alsoBlockUser = alsoBlock,
                    onFinished = { pendingReportTarget = null }
                )
            }
        )
    }

    val emptySeatTarget = selectedEmptySeat
    val activeSessionForEmptySeat = activeRoomSession
    if (emptySeatTarget != null && activeSessionForEmptySeat != null) {
        val freshSeat = activeSessionForEmptySeat.seats.firstOrNull { it.seatNumber == emptySeatTarget.seatNumber }
            ?: emptySeatTarget
        val colors = AuraTheme.colors
        ModalBottomSheet(
            onDismissRequest = { selectedEmptySeat = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = colors.surface,
            contentColor = colors.textPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Seat No.${freshSeat.seatNumber}",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = if (freshSeat.isLocked) {
                        appStr("This seat is currently locked", "यह सीट अभी लॉक है")
                    } else {
                        appStr("Empty seat — choose an option", "खाली सीट — विकल्प चुनें")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )

                // Option 1: Lock Mic / Unlock Mic
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            val msg = roomController.toggleSeatLock(freshSeat.seatNumber)
                            selectedEmptySeat = null
                            if (msg != null) Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        },
                    shape = RoundedCornerShape(14.dp),
                    color = colors.statContainerBackground,
                    border = BorderStroke(1.dp, colors.cardBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (freshSeat.isLocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = colors.accentOrange,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = if (freshSeat.isLocked) "Unlock Mic" else "Lock Mic",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Option 2: Invite user to this seat
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            val seatNum = freshSeat.seatNumber
                            selectedEmptySeat = null
                            inviteTargetSeatNumber = seatNum
                        },
                    shape = RoundedCornerShape(14.dp),
                    color = colors.statContainerBackground,
                    border = BorderStroke(1.dp, colors.cardBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PersonAdd,
                            contentDescription = null,
                            tint = colors.accentPink,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Invite",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Option 3: Sit / Move to this seat
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            val msg = roomController.moveOrSitOnSeat(freshSeat.seatNumber)
                            selectedEmptySeat = null
                            if (msg != null) Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        },
                    shape = RoundedCornerShape(14.dp),
                    color = colors.statContainerBackground,
                    border = BorderStroke(1.dp, colors.accentCyan.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EventSeat,
                            contentDescription = null,
                            tint = colors.accentCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = appStr("Sit on Seat", "सीट पर बैठें"),
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }

    val inviteSeatNum = inviteTargetSeatNumber
    val activeSessionForInvite = activeRoomSession
    if (inviteSeatNum != null && activeSessionForInvite != null) {
        val colors = AuraTheme.colors
        val invitableUsers = activeSessionForInvite.audience
        ModalBottomSheet(
            onDismissRequest = { inviteTargetSeatNumber = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = colors.surface,
            contentColor = colors.textPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Text(
                    text = appStr(
                        "Invite User to Seat No.$inviteSeatNum",
                        "सीट नं.$inviteSeatNum पर आमंत्रित करें"
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(modifier = Modifier.height(10.dp))
                if (invitableUsers.isEmpty()) {
                    Text(
                        text = appStr(
                            "No users in the audience right now",
                            "अभी दर्शक सूची में कोई यूज़र नहीं है"
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(vertical = 20.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 300.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(invitableUsers, key = { it.userId }) { user ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        val msg = roomController.inviteUserToSeat(user.userId, inviteSeatNum)
                                        inviteTargetSeatNumber = null
                                        if (msg != null) Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    },
                                shape = RoundedCornerShape(14.dp),
                                color = colors.statContainerBackground,
                                border = BorderStroke(1.dp, colors.cardBorder)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    GradientRingAvatar(
                                        name = user.name,
                                        avatarIndex = user.avatarIndex,
                                        size = 40.dp,
                                        avatarUrl = user.avatarUrl
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = user.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = colors.textPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "UID: ${user.uid}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textSecondary
                                        )
                                    }
                                    Text(
                                        text = "Invite",
                                        color = colors.accentPink,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }

    if (showMusicPickerSheet) {
        val activeRoom = activeRoomSession?.room
        MusicPickerSheet(
            songs = songs,
            currentSong = currentSong,
            isPlaying = isMusicPlaying,
            isLoading = isLoadingSongs,
            hasAudioPermission = hasAudioPermission,
            roomMusicTitle = activeRoom?.activeMusicTitle.orEmpty(),
            roomMusicArtist = activeRoom?.activeMusicArtist.orEmpty(),
            isRoomMusicPlaying = activeRoom?.isMusicActive ?: false,
            roomMusicStarter = activeRoom?.musicStartedBy.orEmpty(),
            musicPositionMs = musicPositionMs,
            musicDurationMs = musicDurationMs.takeIf { it > 0L } ?: (currentSong?.durationMs ?: 0L),
            onSeekMusic = ::seekActiveMusicTo,
            onPreviousSong = {
                isMusicBarVisible = true
                musicPlayer.playPrevious()
            },
            onTogglePlayPause = { musicPlayer.togglePlayPause() },
            onNextSong = {
                isMusicBarVisible = true
                musicPlayer.playNext()
            },
            onStopSong = {
                musicPlayer.stopAndClear()
                voiceEngine.stopAudioMixing()
                isMusicBarVisible = false
                musicPositionMs = 0L
                musicDurationMs = 0L
                roomController.updateRoomMusic(
                    title = "",
                    artist = "",
                    isPlaying = false,
                    startedBy = "",
                    startedByUid = ""
                )
                val rid = activeRoom?.id
                if (rid != null) {
                    publishMusicStateSignal(
                        roomId = rid,
                        title = "",
                        artist = "",
                        isPlaying = false,
                        startedBy = "",
                        startedByUid = "",
                        startedByNumericUid = "",
                        volume = musicVolume
                    )
                }
            },
            onRequestPermission = { audioPermissionLauncher.launch(audioPermission) },
            onOpenAppSettings = {
                val intent = Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", context.packageName, null)
                )
                context.startActivity(intent)
            },
            onSelectSong = { song ->
                if (activeRoomSession?.seatNumberOf(RoomController.LOCAL_USER_ID) == null) {
                    Toast.makeText(
                        context,
                        runtimeStr("Only seated users can play music", "सिर्फ सीट पर बैठे यूज़र ही गाना चला सकते हैं"),
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    isMusicBarVisible = true
                    val myAuthUid = AuthManager.currentAuthUid()
                    val starter = currentProfile.name.ifBlank { "Host" }
                    musicStartedByNumericUid = currentProfile.uid
                    roomController.updateRoomMusic(
                        title = song.title,
                        artist = song.artist,
                        isPlaying = true,
                        startedBy = starter,
                        startedByUid = myAuthUid
                    )
                    // Claim ownership immediately before LaunchedEffect so another user's track stops cleanly.
                    musicPlayer.playSong(song)
                }
            },
            onDismiss = { showMusicPickerSheet = false }
        )
    }

    if (showOverlayPermissionDialog) {
        val colors = AuraTheme.colors
        AlertDialog(
            onDismissRequest = { showOverlayPermissionDialog = false },
            containerColor = colors.surface,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = {
                Text(
                    appStr("Floating Window Permission", "फ़्लोटिंग विंडो अनुमति"),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    appStr(
                        "To keep the room running as a small floating bubble over other apps, please grant the 'Display over other apps' permission.\n\nWhen Settings opens, find 'Aura Live' and turn the toggle ON, then come back!",
                        "अन्य ऐप्स के ऊपर रूम को छोटी गोल विंडो में चलाने के लिए 'Display over other apps' अनुमति चाहिए।\n\nसेटिंग खुलने पर सूची में 'Aura Live' ढूंढें और स्विच ON करें, फिर वापस आएं!"
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showOverlayPermissionDialog = false
                        val overlayIntent = Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:${context.packageName}")
                        )
                        context.startActivity(overlayIntent)
                    }
                ) {
                    Text(
                        appStr("Open Settings", "सेटिंग्स खोलें"),
                        color = colors.accentPink,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showOverlayPermissionDialog = false
                        minimizeRoomNow(startSystemService = true)
                    }
                ) {
                    Text(
                        appStr("Minimize Inside App", "ऐप के अंदर मिनिमाइज़ करें"),
                        color = colors.textSecondary
                    )
                }
            }
        )
    }

    if (showCreateRoomSheet) {
        CreateRoomSheet(
            onDismiss = { showCreateRoomSheet = false },
            onStartRoom = { roomName, category, gradientIndex, hasPassword, password, seatCount ->
                val existing = findMyRoom()
                if (existing != null) {
                    showCreateRoomSheet = false
                    openOrCreateMyRoom()
                    return@CreateRoomSheet
                }
                val myUid = currentProfile.uid.trim()
                if (myUid.isBlank()) {
                    Toast.makeText(
                        context,
                        runtimeStr("Loading your UID from Firebase, please wait...", "Firebase से UID लोड हो रही है, कृपया प्रतीक्षा करें..."),
                        Toast.LENGTH_SHORT
                    ).show()
                    return@CreateRoomSheet
                }
                val newRoomId = currentProfile.myRoomId.ifBlank {
                    FirebaseRoomRepository.computeRoomIdForUidString(myUid)
                }
                val ownerCountry = currentProfile.country.ifBlank {
                    FirebaseRoomRepository.detectDeviceCountry(context)
                }
                val ownerMember = RoomParticipant(
                    userId = RoomController.LOCAL_USER_ID,
                    name = currentProfile.name.ifBlank { "Aura Host" },
                    uid = myUid,
                    avatarIndex = currentProfile.avatarIndex,
                    avatarUrl = currentProfile.avatarUrl,
                    frameId = currentProfile.equippedFrameId,
                    role = RoomRole.OWNER,
                    isMicOn = false
                )
                val initialMod = RoomModerationState(
                    joinedMemberIds = setOf(RoomController.LOCAL_USER_ID),
                    savedMembers = listOf(ownerMember)
                )
                val createdRoom = LiveRoom(
                    id = newRoomId,
                    name = roomName,
                    hostName = currentProfile.name.ifBlank { "Aura Host" },
                    category = category,
                    listenerCount = "1",
                    emoji = RoomCatalog.emojiForCategory(category),
                    gradientIndex = gradientIndex,
                    badge = "New",
                    hostAvatarIndex = currentProfile.avatarIndex,
                    hostAvatarUrl = currentProfile.avatarUrl,
                    isUserCreated = true,
                    seatCount = seatCount,
                    hasPassword = hasPassword,
                    password = password,
                    uid = newRoomId,
                    ownerId = RoomController.LOCAL_USER_ID,
                    ownerUid = myUid,
                    country = ownerCountry,
                    isLive = true,
                    hostFrameId = currentProfile.equippedFrameId,
                    memberCount = 1,
                    createdAt = System.currentTimeMillis()
                )
                showCreateRoomSheet = false
                coroutineScope.launch {
                    val localBlocked = findMyRoom()?.isBlocked == true
                    val remoteExisting = FirebaseRoomRepository.fetchMyOwnedRoom(context)
                    if (localBlocked || remoteExisting?.isBlocked == true) {
                        if (remoteExisting != null) {
                            rooms = rooms.map { if (it.id == remoteExisting.id) remoteExisting else it }
                            userPreferences.upsertSavedRoom(remoteExisting)
                        }
                        Toast.makeText(context, "Ye room band kar diya gaya hai", Toast.LENGTH_SHORT).show()
                        return@launch
                    }
                    rooms = listOf(createdRoom) + rooms.filterNot { it.id == createdRoom.id }
                    userPreferences.setMyRoomId(newRoomId)
                    userPreferences.upsertSavedRoom(createdRoom)
                    userPreferences.saveRoomModeration(newRoomId, initialMod)
                    FirebaseRoomRepository.saveRoom(
                        context = context,
                        room = createdRoom,
                        ownerUid = myUid,
                        members = listOf(ownerMember),
                        moderation = initialMod
                    )
                    enterRoomInternal(createdRoom)
                }
            }
        )
    }

    val giftSession = activeRoomSession
    if (showGiftSheet && giftSession != null) {
        RoomGiftSheet(
            session = giftSession,
            profile = currentProfile,
            ownedItemIds = backpackItemIds,
            onDismiss = { showGiftSheet = false },
            onOpenWallet = {
                navController.navigate(Screen.Wallet.route) {
                    launchSingleTop = true
                }
            },
            onSendGift = { gift, recipients, isAll, isSelf ->
                showGiftSheet = false
                val liveSession = activeRoomSession ?: return@RoomGiftSheet
                val roomId = liveSession.room.id
                val myAuthUid = AuthManager.currentAuthUid()
                if (!AuraSignalingManager.isConnected.value) {
                    val myNumUid = currentProfile.uid.ifBlank { myAuthUid }
                    AuraSignalingManager.connect(
                        context = context.applicationContext,
                        scope = coroutineScope,
                        userId = myNumUid,
                        roomId = roomId
                    )
                    Toast.makeText(
                        context,
                        "Live khabar nahi jud rahi",
                        Toast.LENGTH_SHORT
                    ).show()
                    return@RoomGiftSheet
                }

                // Settle any lingering previous combo before launching a new one.
                val prevCombo = activeGiftCombo
                if (prevCombo != null) {
                    activeGiftCombo = null
                    settleActiveComboNow(prevCombo)
                }

                val totalCost = gift.priceDiamonds * recipients.size
                val senderName = currentProfile.name.ifBlank { runtimeStr("You", "आप") }
                val targetLabel = when {
                    isSelf -> senderName
                    isAll -> "All"
                    recipients.size == 1 -> recipients.first().name.split(" ").firstOrNull() ?: recipients.first().name
                    else -> recipients.joinToString(", ") { it.name.split(" ").firstOrNull() ?: it.name }
                }

                coroutineScope.launch {
                    val now = System.nanoTime()
                    val comboId = "${currentProfile.uid.ifBlank { myAuthUid }}_$now"
                    val recNetIds = recipients.map {
                        if (it.userId == RoomController.LOCAL_USER_ID) myAuthUid else it.userId
                    }
                    val paid = userPreferences.recordPendingGiftTap(
                        comboId = comboId,
                        authUid = myAuthUid,
                        roomId = roomId,
                        senderUid = currentProfile.uid,
                        senderName = senderName,
                        senderAvatarUrl = currentProfile.avatarUrl,
                        senderFrameId = currentProfile.equippedFrameId,
                        senderCountry = currentProfile.country.ifBlank { "India" },
                        recipientNetworkIds = recNetIds,
                        recipientUids = recipients.map { it.uid },
                        recipientNames = recipients.map { it.name },
                        unitCost = totalCost,
                        giftName = gift.name,
                        targetLabel = targetLabel,
                        giftCount = 1,
                        giftId = gift.id
                    )
                    if (!paid) {
                        Toast.makeText(
                            context,
                            runtimeStr("Not enough Coins", "कॉइन कम हैं"),
                            Toast.LENGTH_SHORT
                        ).show()
                        showGiftLowDiamondDialog = true
                        return@launch
                    }

                    val eventId = "gift_${currentProfile.uid}_${System.currentTimeMillis()}_$now"
                    processedGiftEventIds.add(eventId)
                    val signalPayload = buildGiftSignalPayload(
                        roomId = roomId,
                        eventId = eventId,
                        comboId = comboId,
                        comboCount = 1,
                        gift = gift,
                        senderProfile = currentProfile,
                        senderName = senderName,
                        myAuthUid = myAuthUid,
                        recipients = recipients,
                        targetLabel = targetLabel,
                        isAll = isAll,
                        isSelf = isSelf
                    )
                    val published = AuraSignalingManager.publish(
                        type = "gift",
                        payload = signalPayload,
                        roomId = roomId,
                        eventIdOverride = eventId,
                        onResult = { ok ->
                            if (!ok) {
                                coroutineScope.launch {
                                    userPreferences.rollbackPendingGiftTap(
                                        comboId = comboId,
                                        unitCost = totalCost,
                                        targetLabel = targetLabel,
                                        giftName = gift.name
                                    )
                                    if (activeGiftCombo?.comboId == comboId) {
                                        activeGiftCombo = null
                                    }
                                    Toast.makeText(
                                        context,
                                        "Live khabar nahi jud rahi",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        }
                    )
                    if (!published) {
                        userPreferences.rollbackPendingGiftTap(
                            comboId = comboId,
                            unitCost = totalCost,
                            targetLabel = targetLabel,
                            giftName = gift.name
                        )
                        Toast.makeText(
                            context,
                            "Live khabar nahi jud rahi",
                            Toast.LENGTH_SHORT
                        ).show()
                        return@launch
                    }

                    val comboState = ActiveGiftComboState(
                        id = now,
                        comboId = comboId,
                        roomId = roomId,
                        authUid = myAuthUid,
                        gift = gift,
                        recipients = recipients,
                        senderName = senderName,
                        targetLabel = targetLabel,
                        count = 1,
                        resetToken = now
                    )
                    // Heavy MP4 gifts have NO combo; settle immediately in 1 Firestore tx.
                    if (gift.mediaType != GiftMediaType.MP4) {
                        activeGiftCombo = comboState
                    } else {
                        activeGiftCombo = null
                        settleActiveComboNow(comboState)
                    }

                    val giftPattiUrl = ProfileStoreData
                        .shopItemById(currentProfile.equippedGiftPattiId)
                        ?.frameAssetName
                    triggerRoomGiftAnimationAndPatti(
                        session = liveSession,
                        gift = gift,
                        comboId = comboId,
                        comboCount = 1,
                        senderUid = currentProfile.uid,
                        senderNetworkId = myAuthUid,
                        senderName = senderName,
                        senderPhotoUrl = currentProfile.avatarUrl,
                        senderAvatarIndex = currentProfile.avatarIndex,
                        senderFrameId = currentProfile.equippedFrameId,
                        senderVipLevel = currentProfile.vipLevel,
                        senderLevel = currentProfile.level,
                        giftPattiUrl = giftPattiUrl,
                        targetLabel = targetLabel,
                        recipientPairs = recipients.map { it.uid to it.userId },
                        isRemote = false,
                        isComboTap = false
                    )
                }
            }
        )
    }

    if (showGiftLowDiamondDialog) {
        val colors = AuraTheme.colors
        AlertDialog(
            onDismissRequest = { showGiftLowDiamondDialog = false },
            containerColor = colors.surface,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = {
                Text(appStr("Not Enough Coins", "कॉइन कम हैं"), fontWeight = FontWeight.Bold)
            },
            text = {
                Text(
                    appStr(
                        "You don't have enough Coins in your Wallet for this gift. Recharge Coins in your Wallet now!",
                        "इस गिफ्ट के लिए आपके वॉलेट में पर्याप्त कॉइन नहीं हैं। अभी वॉलेट से कॉइन रिचार्ज करें!"
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showGiftLowDiamondDialog = false
                        navController.navigate(Screen.Wallet.route) {
                            launchSingleTop = true
                        }
                    }
                ) {
                    Text(
                        appStr("Open Wallet", "वॉलेट खोलें"),
                        color = colors.accentPink,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showGiftLowDiamondDialog = false }) {
                    Text(appStr("Cancel", "रद्द करें"), color = colors.textSecondary)
                }
            }
        )
    }

    val promptRoom = passwordPromptRoom
    if (promptRoom != null) {
        val colors = AuraTheme.colors
        var enteredPass by remember(promptRoom.id) { mutableStateOf("") }
        var passError by remember(promptRoom.id) { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { passwordPromptRoom = null },
            containerColor = colors.surface,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = {
                Text(appStr("Private Room", "प्राइवेट रूम"), fontWeight = FontWeight.Bold)
            },
            text = {
                AuraInputField(
                    value = enteredPass,
                    onValueChange = {
                        enteredPass = it
                        passError = null
                    },
                    label = appStr("Password", "पासवर्ड"),
                    placeholder = appStr("Enter room password", "रूम पासवर्ड डालें"),
                    isError = passError != null,
                    errorText = passError
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (enteredPass.trim() == promptRoom.password) {
                            passwordPromptRoom = null
                            enterRoomInternal(promptRoom)
                        } else {
                            passError = runtimeStr("Incorrect password", "गलत पासवर्ड")
                        }
                    }
                ) {
                    Text(
                        appStr("Join", "जॉइन करें"),
                        color = colors.accentPink,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { passwordPromptRoom = null }) {
                    Text(appStr("Cancel", "रद्द करें"), color = colors.textSecondary)
                }
            }
        )
    }

    val popupNotice = activePopupNotice
    if (popupNotice != null) {
        val colors = AuraTheme.colors
        AlertDialog(
            onDismissRequest = { activePopupNotice = null },
            containerColor = colors.surface,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = {
                Text(
                    text = popupNotice.title.ifBlank { appStr("Announcement", "सूचना") },
                    fontWeight = FontWeight.ExtraBold
                )
            },
            text = {
                Text(text = popupNotice.message)
            },
            confirmButton = {
                TextButton(onClick = { activePopupNotice = null }) {
                    Text(appStr("OK", "ठीक है"), color = colors.accentPink, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (isMaintenanceBlocked || isForceUpdateBlocked) {
        BackHandler(enabled = true) {}
        var isRetryingMaintenance by remember { mutableStateOf(false) }
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(2000f),
            color = Color(0xFF0A0910)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 28.dp, vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = if (isMaintenanceBlocked) Icons.Rounded.Build else Icons.Rounded.Warning,
                    contentDescription = null,
                    tint = Color(0xFFFACC15),
                    modifier = Modifier.size(64.dp)
                )
                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    text = if (isMaintenanceBlocked) "Server Maintenance" else "Update Required",
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = if (isMaintenanceBlocked) {
                        remoteAppConfig.maintenanceMessage.ifBlank {
                            "App is currently under maintenance. Please try again shortly."
                        }
                    } else {
                        remoteAppConfig.forceUpdateMessage.ifBlank {
                            "A new version (${remoteAppConfig.minAppVersion}) is required to continue."
                        }
                    },
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 15.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(28.dp))
                if (isMaintenanceBlocked) {
                    Button(
                        onClick = {
                            if (isRetryingMaintenance) return@Button
                            isRetryingMaintenance = true
                            coroutineScope.launch {
                                try {
                                    AppSettings.loadOnce(context, forceRefresh = true)
                                } finally {
                                    isRetryingMaintenance = false
                                }
                            }
                        },
                        enabled = !isRetryingMaintenance,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFFACC15),
                            contentColor = Color(0xFF140F03)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        if (isRetryingMaintenance) {
                            CircularProgressIndicator(
                                color = Color(0xFF140F03),
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Text(
                                text = "Dobara Try Karo",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp
                            )
                        }
                    }
                } else {
                    Button(
                        onClick = {
                            val link = remoteAppConfig.playStoreLink.trim()
                            val targetUri = if (link.startsWith("http", true) || link.startsWith("market:", true)) {
                                Uri.parse(link)
                            } else {
                                Uri.parse("market://details?id=${context.packageName}")
                            }
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, targetUri))
                            }.onFailure {
                                Toast.makeText(
                                    context,
                                    "Could not open update link.",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFFACC15),
                            contentColor = Color(0xFF140F03)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Text(
                            text = "Update Karo",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FamilyRouteHost(
    currentProfile: UserProfile,
    activeRooms: List<LiveRoom>,
    initialFamilyId: String?,
    navController: androidx.navigation.NavHostController,
    onJoinRoom: (LiveRoom) -> Unit,
    userPreferences: UserPreferences,
    coroutineScope: kotlinx.coroutines.CoroutineScope,
    myFamilyDetail: FamilyDetail?,
    onMyFamilyChanged: (FamilyDetail?) -> Unit
) {
    FamilyScreen(
        currentProfile = currentProfile,
        activeRooms = activeRooms,
        initialFamilyId = initialFamilyId,
        onBack = { navController.popBackStack() },
        onOpenRoom = onJoinRoom,
        onOpenUserProfile = { uid ->
            navController.navigate(Screen.UserProfileRoute.createRoute(uid))
        },
        onOpenRanking = {
            navController.navigate(Screen.Ranking.createRoute("family"))
        },
        onOpenWallet = {
            navController.navigate(Screen.Wallet.route)
        },
        onUpdateDiamonds = { newDiamonds ->
            coroutineScope.launch {
                userPreferences.saveProfile(
                    loginMethod = currentProfile.loginMethod,
                    name = currentProfile.name,
                    bio = currentProfile.bio,
                    interests = currentProfile.interests,
                    avatarIndex = currentProfile.avatarIndex,
                    diamonds = newDiamonds
                )
            }
        },
        onSyncLocalFamily = { detail ->
            if (initialFamilyId == null || detail?.id == myFamilyDetail?.id) {
                onMyFamilyChanged(detail)
                coroutineScope.launch {
                    userPreferences.syncCachedFamilySummary(detail)
                }
            }
        }
    )
}
