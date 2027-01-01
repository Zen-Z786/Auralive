package com.auralive.app.ui.screens

import android.content.Context
import android.content.Intent
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.view.Surface
import android.view.TextureView
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.ui.res.painterResource
import com.auralive.app.R
import com.auralive.app.data.AppLanguage
import com.auralive.app.data.LocalAppLanguage
import com.auralive.app.data.appStr
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.text.ClickableText
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Weekend
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import coil.decode.SvgDecoder
import coil.request.ImageRequest
import coil.size.Scale
import com.auralive.app.audio.LocalSong
import com.auralive.app.data.CloudflareR2Uploader
import com.auralive.app.data.GiftMediaType
import com.auralive.app.data.ProfileStoreData
import com.auralive.app.data.RoomEmoji
import com.auralive.app.data.RoomEmojiCatalog
import com.auralive.app.data.RoomGift
import com.auralive.app.data.RoomGiftCatalog
import com.auralive.app.data.RoomWallpaper
import com.auralive.app.data.appStr
import com.auralive.app.data.runtimeStr
import com.auralive.app.room.RoomChatMessage
import com.auralive.app.room.RoomController
import com.auralive.app.room.RoomParticipant
import com.auralive.app.room.RoomRole
import com.auralive.app.room.RoomSeat
import com.auralive.app.room.RoomSessionState
import com.auralive.app.ui.components.ActiveLaunchGift
import com.auralive.app.ui.components.ActiveStageGift
import com.auralive.app.ui.components.AuraSvgaParser
import com.auralive.app.ui.components.AvatarWithFrame
import com.auralive.app.ui.components.ChatBubbleBackgroundLayer
import com.auralive.app.ui.components.EmojiProfileOverlay
import com.auralive.app.ui.components.DynamicAppIcon
import com.auralive.app.ui.components.FlyGiftBurst
import com.auralive.app.ui.components.RoomEntryFullscreenOverlay
import com.auralive.app.ui.components.GiftFlyOverlay
import com.auralive.app.ui.components.GiftLaunchToStageOverlay
import com.auralive.app.ui.components.GiftStageCenterPlayer
import com.auralive.app.ui.components.GiftUrlIcon
import com.auralive.app.ui.components.GradientRingAvatar
import com.auralive.app.ui.components.RoomComboFloatingButton
import com.auralive.app.ui.components.RoomEmojiSheet
import com.auralive.app.ui.components.RoomEntryBanner
import com.auralive.app.ui.components.SeatGiftArrivalBurst
import com.auralive.app.ui.components.SvgaFrameView
import com.auralive.app.ui.components.SvgaStaticIcon
import com.auralive.app.ui.components.WealthLevelIconBadge
import com.auralive.app.ui.theme.AuraCyan
import com.auralive.app.ui.theme.AuraHorizontalBrush
import com.auralive.app.ui.theme.AuraOrange
import com.auralive.app.ui.theme.AuraPink
import com.auralive.app.ui.theme.AuraPrimaryBrush
import com.auralive.app.ui.theme.AuraPurple
import com.auralive.app.ui.theme.AuraTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.sin

private val NightSkyTop = Color(0xFF070C15)
private val NightSkyMid = Color(0xFF0B1423)
private val NightSkyBottom = Color(0xFF080E18)
private val GlassPillDark = Color(0x9A101826)
private val GlassBorderSubtle = Color(0x28FFFFFF)
private val SeatGreenRing = Color(0xFF4ADE80)
private val SeatGreenGlow = Color(0xFF22C55E)
private val SeatGoldSofa = Color(0xFFFACC15)
private val SeatDarkFill = Color(0xAA0C1718)
private val MicOffRed = Color(0xFFEF4444)

private data class RoomMenuAction(
    val id: String,
    val label: String,
    val icon: ImageVector? = null,
    @DrawableRes val iconRes: Int? = null,
    val onClick: () -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoomScreen(
    session: RoomSessionState,
    isSpeakerOn: Boolean,
    speakerLevels: Map<String, Float>,
    myEquippedFrameId: String? = null,
    currentSong: LocalSong?,
    isMusicPlaying: Boolean,
    isMusicBarVisible: Boolean = false,
    musicVolume: Float,
    musicPositionMs: Long = 0L,
    musicDurationMs: Long = 0L,
    onSeatClick: (RoomSeat) -> Unit,
    onAudienceClick: (RoomParticipant) -> Unit,
    onOpenMemberProfile: (RoomParticipant) -> Unit,
    onJoinRoomMember: () -> Unit,
    onToggleMic: () -> Unit,
    onToggleSpeaker: () -> Unit,
    onSendChat: (String) -> Unit,
    onOpenGift: () -> Unit,
    onPlayEmoji: (RoomEmoji) -> Unit = {},
    onOpenMusic: () -> Unit,
    onPreviousMusic: () -> Unit = {},
    onToggleMusicPlayPause: () -> Unit,
    onNextMusic: () -> Unit,
    onSeekMusic: (Long) -> Unit = {},
    onHideMusicBar: () -> Unit,
    onRestoreMusicBar: () -> Unit = {},
    onMusicVolumeChange: (Float) -> Unit,
    onOpenRoomEdit: () -> Unit,
    onOpenSettings: () -> Unit,
    onMinimizeRoom: () -> Unit,
    onLeaveRoom: () -> Unit,
    onClearRoomChat: () -> Unit = {},
    onSelectWallpaper: (String) -> Unit = {},
    ownedWallpaperIds: Set<String> = emptySet(),
    myDiamonds: Int = 0,
    onBuyWallpaper: (RoomWallpaper) -> Unit = {},
    onConsumeEntryBanner: (Long) -> Unit = {},
    onConsumeEntryEvent: (String) -> Unit = {},
    pendingMentionName: String? = null,
    onMentionConsumed: () -> Unit = {},
    onTogglePrivateRoom: (Boolean) -> Unit = {},
    onUnblockUser: (String) -> Unit = {},
    activeLaunchGift: ActiveLaunchGift? = null,
    onLaunchGiftArrived: () -> Unit = {},
    activeStageGift: ActiveStageGift? = null,
    onStageGiftCompleted: (Boolean) -> Unit = {},
    activeFlyGift: FlyGiftBurst? = null,
    onFlyGiftArrived: (List<Int?>) -> Unit = {},
    seatBurstTriggers: Map<Int, Pair<RoomGift, Long>> = emptyMap(),
    comboCount: Int = 0,
    comboResetToken: Long = 0L,
    onComboTap: () -> Unit = {},
    onComboExpired: () -> Unit = {},
    onReportRoom: (type: String, reason: String) -> Unit = { _, _ -> }
) {
    val colors = AuraTheme.colors
    val context = LocalContext.current
    val currentView = androidx.compose.ui.platform.LocalView.current
    DisposableEffect(currentView) {
        val prevKeepScreenOn = currentView.keepScreenOn
        currentView.keepScreenOn = true
        onDispose {
            currentView.keepScreenOn = prevKeepScreenOn
        }
    }
    val clipboardManager = LocalClipboardManager.current
    val density = LocalDensity.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val chatFocusRequester = remember { FocusRequester() }
    val chatListState = rememberLazyListState()
    var showChatInput by remember { mutableStateOf(false) }
    var playedEntryEventIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var chatInput by remember { mutableStateOf(TextFieldValue("")) }
    var showBottomMenuSheet by remember { mutableStateOf(false) }
    var showEmojiSheet by remember { mutableStateOf(false) }
    var showWallpaperSheet by remember { mutableStateOf(false) }
    var showAudienceSheet by remember { mutableStateOf(false) }
    var showHeaderInfoSheet by remember { mutableStateOf(false) }
    var showMinimizeConfirm by remember { mutableStateOf(false) }
    var showExitConfirm by remember { mutableStateOf(false) }
    var showReportRoomDialog by remember { mutableStateOf(false) }
    var reportRoomType by remember { mutableStateOf("room_report") }
    var reportRoomReason by remember { mutableStateOf("") }
    var rootOriginInRoot by remember { mutableStateOf(Offset.Zero) }
    var rootSizePx by remember { mutableStateOf(Size.Zero) }
    var giftButtonCenterInRoot by remember { mutableStateOf<Offset?>(null) }
    val seatCentersInRoot = remember { mutableStateMapOf<Int, Offset>() }

    BackHandler {
        if (showChatInput) {
            showChatInput = false
            keyboardController?.hide()
        } else {
            showMinimizeConfirm = true
        }
    }

    val room = session.room
    val myParticipant = session.findParticipant(RoomController.LOCAL_USER_ID)
    val isMyMicOn = myParticipant?.isMicOn == true && !myParticipant.isMutedByMod
    val myRole = session.roleOf(RoomController.LOCAL_USER_ID)
    val isSeated = session.seats.any { it.occupant?.userId == RoomController.LOCAL_USER_ID }
    val emojiCatalogRevision = RoomEmojiCatalog.catalogRevision
    val isJoinedMember = session.joinedMemberIds.contains(RoomController.LOCAL_USER_ID)

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            RoomGiftCatalog.gifts
                .filter { it.mediaType == GiftMediaType.SVGA }
                .forEach { gift ->
                    AuraSvgaParser.getOrLoadIconBitmap(context, gift.mediaUrl)
                }
        }
    }

    LaunchedEffect(session.messages.size) {
        if (session.messages.isNotEmpty()) {
            chatListState.animateScrollToItem(session.messages.lastIndex)
        }
    }

    LaunchedEffect(showEmojiSheet) {
        if (showEmojiSheet) {
            withContext(Dispatchers.IO) {
                RoomEmojiCatalog.mergeRemote(CloudflareR2Uploader.fetchEmojiCatalog(forceRefresh = true))
            }
        }
    }

    LaunchedEffect(pendingMentionName) {
        val targetUsername = pendingMentionName?.trim().orEmpty()
            .replace(Regex("[^A-Za-z0-9_.]"), "")
        if (targetUsername.isNotBlank()) {
            val mentionText = "@$targetUsername "
            chatInput = TextFieldValue(
                text = mentionText,
                selection = TextRange(mentionText.length)
            )
            showChatInput = true
            onMentionConsumed()
        }
    }

    val currentLang = LocalAppLanguage.current
    fun shareRoom() {
        val shareText = if (currentLang == AppLanguage.HINDI) {
            "ऑरा लाइव पर मेरे साथ जुड़ें! रूम: ${room.name} (UID: ${room.uid})"
        } else {
            "Join me on Aura Live! Room: ${room.name} (UID: ${room.uid})"
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        context.startActivity(
            Intent.createChooser(
                intent,
                if (currentLang == AppLanguage.HINDI) "रूम शेयर करें" else "Share Room"
            )
        )
    }

    // Modular menu actions (4-column grid; Wallpaper restricted strictly to Room Owner)
    val menuActions = remember(room.id, currentLang, myRole) {
        buildList {
            add(
                RoomMenuAction(
                    id = "music",
                    label = if (currentLang == AppLanguage.HINDI) "संगीत" else "Music",
                    icon = Icons.Rounded.MusicNote,
                    onClick = {
                        showBottomMenuSheet = false
                        onOpenMusic()
                    }
                )
            )
            add(
                RoomMenuAction(
                    id = "setting",
                    label = if (currentLang == AppLanguage.HINDI) "सेटिंग" else "Settings",
                    icon = Icons.Rounded.Settings,
                    onClick = {
                        showBottomMenuSheet = false
                        onOpenSettings()
                    }
                )
            )
            add(
                RoomMenuAction(
                    id = "share",
                    label = if (currentLang == AppLanguage.HINDI) "शेयर" else "Share",
                    icon = Icons.Rounded.Share,
                    onClick = {
                        showBottomMenuSheet = false
                        shareRoom()
                    }
                )
            )
            add(
                RoomMenuAction(
                    id = "clear_chat",
                    label = if (currentLang == AppLanguage.HINDI) "चैट साफ" else "Clear Chat",
                    iconRes = R.drawable.ic_clear_chat,
                    onClick = {
                        showBottomMenuSheet = false
                        onClearRoomChat()
                    }
                )
            )
            if (myRole == RoomRole.OWNER) {
                add(
                    RoomMenuAction(
                        id = "wallpaper",
                        label = if (currentLang == AppLanguage.HINDI) "वॉलपेपर" else "Wallpaper",
                        iconRes = R.drawable.ic_wallpaper,
                        onClick = {
                            showBottomMenuSheet = false
                            showWallpaperSheet = true
                        }
                    )
                )
            }
            add(
                RoomMenuAction(
                    id = "report_room",
                    label = if (currentLang == AppLanguage.HINDI) "रिपोर्ट" else "Report",
                    icon = Icons.Rounded.Flag,
                    onClick = {
                        showBottomMenuSheet = false
                        showReportRoomDialog = true
                    }
                )
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NightSkyTop)
            .onGloballyPositioned { coords ->
                rootOriginInRoot = coords.positionInRoot()
                rootSizePx = Size(coords.size.width.toFloat(), coords.size.height.toFloat())
            }
    ) {
        // Starry night sky or custom room wallpaper
        val backdropModifier = Modifier
            .fillMaxSize()
            .then(
                if (showChatInput) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        showChatInput = false
                        keyboardController?.hide()
                    }
                } else {
                    Modifier
                }
            )
        val activeWallpaperUrl = session.room.wallpaperUrl.trim()
        if (activeWallpaperUrl.isNotEmpty()) {
            Box(modifier = backdropModifier) {
                if (CloudflareR2Uploader.isVideoWallpaperUrl(activeWallpaperUrl)) {
                    RoomVideoWallpaperBackdrop(
                        videoUrl = activeWallpaperUrl,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    AsyncImage(
                        model = activeWallpaperUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.25f))
                )
            }
        } else {
            RoomNightCastleBackdrop(modifier = backdropModifier)
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
        ) {
            // Compact Floating Pill Header (no full-width header slab or divider line)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left: Compact Dark Translucent Pill (Room Photo + Marquee Name + UID + Join pill)
                    Surface(
                        modifier = Modifier.weight(1f, fill = false),
                        shape = RoundedCornerShape(50),
                        color = GlassPillDark,
                        border = BorderStroke(0.7.dp, GlassBorderSubtle)
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 5.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .clip(RoundedCornerShape(50))
                                    .clickable { showHeaderInfoSheet = true }
                                    .padding(end = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RoomCirclePhoto(
                                    photoPath = room.photoPath,
                                    gradientIndex = room.gradientIndex,
                                    emoji = room.emoji,
                                    size = 34.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f, fill = false)) {
                                    Text(
                                        text = room.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.basicMarquee(
                                            iterations = Int.MAX_VALUE,
                                            initialDelayMillis = 1000,
                                            velocity = 34.dp
                                        )
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "Room ID:${room.uid}",
                                            color = Color.White.copy(alpha = 0.72f),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                        if (room.hasPassword) {
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Icon(
                                                imageVector = Icons.Rounded.Lock,
                                                contentDescription = "Locked",
                                                tint = SeatGoldSofa,
                                                modifier = Modifier.size(10.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // + Join / Joined badge inside right end of header pill
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { onJoinRoomMember() },
                                shape = RoundedCornerShape(50),
                                color = if (isJoinedMember) {
                                    Color(0x33FFFFFF)
                                } else {
                                    Color(0xCCEC4899)
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (isJoinedMember) Icons.Rounded.Check else Icons.Rounded.Add,
                                        contentDescription = if (isJoinedMember) "Joined" else "Join",
                                        tint = Color.White,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text(
                                        text = if (isJoinedMember) "Joined" else "Join",
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    // Right: Floating Circular Translucent Action Buttons (Minimize + Exit X)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val topBtnRev = com.auralive.app.data.AppIconManager.iconRevision
                        val minCached = remember(topBtnRev) {
                            com.auralive.app.data.AppIconManager.resolve("room_minimize", listOf("minimize"))
                        }
                        val closeCached = remember(topBtnRev) {
                            com.auralive.app.data.AppIconManager.resolve("room_close", listOf("exit_room", "close"))
                        }
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .then(
                                    if (minCached != null) Modifier
                                    else Modifier
                                        .background(GlassPillDark)
                                        .border(0.7.dp, GlassBorderSubtle, CircleShape)
                                )
                                .clickable { showMinimizeConfirm = true },
                            contentAlignment = Alignment.Center
                        ) {
                            if (minCached != null) {
                                DynamicAppIcon(
                                    slotKey = "room_minimize",
                                    aliases = listOf("minimize"),
                                    fallbackVector = Icons.Rounded.Close,
                                    contentDescription = "Minimize Room",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp),
                                    remoteModifier = Modifier.size(30.dp)
                                )
                            } else {
                                MinimizeArrowsIcon(
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .then(
                                    if (closeCached != null) Modifier
                                    else Modifier
                                        .background(GlassPillDark)
                                        .border(0.7.dp, GlassBorderSubtle, CircleShape)
                                )
                                .clickable { showExitConfirm = true },
                            contentAlignment = Alignment.Center
                        ) {
                            DynamicAppIcon(
                                slotKey = "room_close",
                                aliases = listOf("exit_room", "close"),
                                fallbackVector = Icons.Rounded.Close,
                                contentDescription = "Exit Room",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                                remoteModifier = Modifier.size(30.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(7.dp))

                // Sub-row under Header Pill: Clickable Music Status/Marquee Button on left, Room User Count Pill on right
                val roomMusicTitle = currentSong?.title ?: room.activeMusicTitle
                val roomMusicArtist = currentSong?.artist ?: room.activeMusicArtist
                val hasActiveMusic = roomMusicTitle.isNotBlank()
                val cleanArtist = roomMusicArtist.takeIf { it.isNotBlank() && it != "<unknown>" }.orEmpty()
                val musicStarter = room.musicStartedBy.trim()
                val slidingMusicLabel = if (hasActiveMusic) {
                    val base = if (cleanArtist.isNotBlank()) "$roomMusicTitle - $cleanArtist" else roomMusicTitle
                    if (musicStarter.isNotBlank()) "$base • $musicStarter" else base
                } else {
                    ""
                }
                val isPlayingNow = if (currentSong != null) isMusicPlaying else room.isMusicActive

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier
                            .width(126.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable {
                                if (hasActiveMusic && (!isSeated || currentSong == null)) {
                                    onRestoreMusicBar()
                                } else {
                                    onOpenMusic()
                                }
                            },
                        shape = RoundedCornerShape(50),
                        color = GlassPillDark,
                        border = BorderStroke(
                            0.7.dp,
                            if (hasActiveMusic && isPlayingNow) colors.accentPink.copy(alpha = 0.7f) else GlassBorderSubtle
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            DynamicAppIcon(
                                slotKey = "room_music",
                                aliases = listOf("music"),
                                fallbackVector = Icons.Rounded.MusicNote,
                                contentDescription = "Music Window",
                                tint = if (hasActiveMusic && isPlayingNow) {
                                    SeatGoldSofa
                                } else if (hasActiveMusic) {
                                    colors.accentPink
                                } else {
                                    Color.White.copy(alpha = 0.86f)
                                },
                                modifier = Modifier.size(13.dp),
                                remoteModifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = when {
                                    hasActiveMusic && isPlayingNow -> slidingMusicLabel
                                    hasActiveMusic -> "$slidingMusicLabel (Paused)"
                                    else -> appStr("Music", "संगीत")
                                },
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier
                                    .weight(1f)
                                    .basicMarquee(iterations = Int.MAX_VALUE)
                            )
                        }
                    }

                    // Compact Room Users Count Pill (seats + audience)
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { showAudienceSheet = true },
                        shape = RoundedCornerShape(50),
                        color = GlassPillDark,
                        border = BorderStroke(0.6.dp, GlassBorderSubtle)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            DynamicAppIcon(
                                slotKey = "room_users",
                                aliases = listOf("audience", "listeners"),
                                fallbackVector = Icons.Rounded.Groups,
                                contentDescription = "Room Users",
                                tint = Color.White,
                                modifier = Modifier.size(14.dp),
                                remoteModifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = session.totalPeopleCount.toString(),
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Middle Stage: Transparent Seats (no card box) + Transparent Chat filling space down to Footer Icons
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                // 8, 12, 16, or 20 Mic Seats directly on room background (no card box / gera)
                val columns = if (session.seats.size >= 20) 5 else 4
                val compactSeats = columns == 5
                val rows = session.seats.chunked(columns)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(if (compactSeats) 10.dp else 14.dp)
                ) {
                    rows.forEach { rowSeats ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            rowSeats.forEach { seat ->
                                val occupant = seat.occupant
                                val voiceLevel = if (occupant != null && occupant.isMicOn && !occupant.isMutedByMod) {
                                    speakerLevels[occupant.userId] ?: 0f
                                } else {
                                    0f
                                }
                                val isSpeaking = voiceLevel > 0f
                                val resolvedFrameId = if (occupant?.userId == RoomController.LOCAL_USER_ID) {
                                    myEquippedFrameId
                                } else {
                                    occupant?.frameId
                                }
                                val frameItem = ProfileStoreData.frameItemById(resolvedFrameId)
                                val frameColors = frameItem?.colorHexList?.map { Color(it) }
                                val burstEntry = seatBurstTriggers[seat.seatNumber]
                                RoomMicSeatItem(
                                    seat = seat,
                                    isSpeaking = isSpeaking,
                                    voiceLevel = voiceLevel,
                                    compactMode = compactSeats,
                                    frameColors = frameColors,
                                    frameAssetName = frameItem?.frameAssetName,
                                    burstGift = burstEntry?.first,
                                    burstTriggerId = burstEntry?.second,
                                    onAvatarPositioned = { centerInRoot ->
                                        seatCentersInRoot[seat.seatNumber] = centerInRoot
                                    },
                                    onClick = { onSeatClick(seat) }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Subtle Chat label with green underline matching reference screenshot
                Column(modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)) {
                    Text(
                        text = "Chat",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .width(18.dp)
                            .height(2.5.dp)
                            .background(SeatGreenRing, RoundedCornerShape(50))
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Transparent Room Chat below seats and above footer icons (with sliding Entry Show banner)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    LazyColumn(
                        state = chatListState,
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        contentPadding = PaddingValues(vertical = 4.dp)
                    ) {
                        val mentionLookup = (session.seats.mapNotNull { it.occupant } +
                            session.audience + session.savedMembers).distinctBy { it.userId }
                        items(session.messages, key = { it.id }) { msg ->
                            RoomChatRow(
                                message = msg,
                                participants = mentionLookup,
                                onOpenMentionedUser = onOpenMemberProfile
                            )
                        }
                    }
                }
            }

            // Keyboard-docked Inline Room Chat Input (auto-focuses above keyboard on bar tap)
            AnimatedVisibility(visible = showChatInput) {
                LaunchedEffect(Unit) {
                    delay(60L)
                    chatFocusRequester.requestFocus()
                    keyboardController?.show()
                }
                fun submitChatAndClose() {
                    if (chatInput.text.isNotBlank()) {
                        onSendChat(chatInput.text)
                        chatInput = TextFieldValue("")
                    }
                    showChatInput = false
                    keyboardController?.hide()
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = NightSkyMid.copy(alpha = 0.96f),
                    border = BorderStroke(0.6.dp, GlassBorderSubtle)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = chatInput,
                            onValueChange = { chatInput = it },
                            modifier = Modifier
                                .weight(1f)
                                .focusRequester(chatFocusRequester),
                            placeholder = {
                                Text(
                                    text = appStr("Type a room message...", "रूम में मैसेज लिखें..."),
                                    color = Color.White.copy(alpha = 0.55f),
                                    fontSize = 13.sp
                                )
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(
                                onSend = { submitChatAndClose() }
                            ),
                            shape = RoundedCornerShape(22.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = NightSkyTop,
                                unfocusedContainerColor = NightSkyTop,
                                focusedBorderColor = SeatGreenRing,
                                unfocusedBorderColor = GlassBorderSubtle,
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                cursorColor = SeatGreenRing
                            )
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(SeatGreenGlow, Color(0xFF06B6D4))
                                    )
                                )
                                .clickable { submitChatAndClose() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Send",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Mini Music Player Bar (visible to everyone in the room; X hides only locally)
            val barTitle = currentSong?.title ?: room.activeMusicTitle
            val barArtist = currentSong?.artist ?: room.activeMusicArtist
            val isLocalMusicPlayer = currentSong != null
            val barIsPlaying = if (isLocalMusicPlayer) isMusicPlaying else room.isMusicActive
            val barStarterName = room.musicStartedBy.trim()
            val barCleanArtist = barArtist.takeIf { it.isNotBlank() && it != "<unknown>" }.orEmpty()
            val barSubtitle = when {
                barStarterName.isNotBlank() && barCleanArtist.isNotBlank() -> "$barStarterName • $barCleanArtist"
                barStarterName.isNotBlank() -> appStr("Played by $barStarterName", "$barStarterName चला रहे हैं")
                else -> barCleanArtist
            }
            if (barTitle.isNotBlank() && isMusicBarVisible) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = colors.surface,
                    border = BorderStroke(0.5.dp, colors.cardBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .background(AuraPrimaryBrush, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MusicNote,
                                    contentDescription = null,
                                    tint = colors.onGradient,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (barIsPlaying) barTitle else "$barTitle (Paused)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE)
                                )
                                if (barSubtitle.isNotBlank()) {
                                    Text(
                                        text = barSubtitle,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (isLocalMusicPlayer) {
                                IconButton(
                                    onClick = onPreviousMusic,
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SkipPrevious,
                                        contentDescription = appStr("Previous Track", "पिछला गाना"),
                                        tint = colors.textPrimary
                                    )
                                }
                                IconButton(
                                    onClick = onToggleMusicPlayPause,
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isMusicPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = appStr("Play or Pause", "चलाएं या रोकें"),
                                        tint = colors.accentPink
                                    )
                                }
                                IconButton(
                                    onClick = onNextMusic,
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SkipNext,
                                        contentDescription = appStr("Next Track", "अगला गाना"),
                                        tint = colors.textPrimary
                                    )
                                }
                            }
                            IconButton(
                                onClick = onHideMusicBar,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = appStr("Hide Music Bar", "म्यूज़िक बार छुपाएं"),
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        if (isLocalMusicPlayer && currentSong != null) {
                            com.auralive.app.ui.components.MusicSeekSlider(
                                positionMs = musicPositionMs,
                                durationMs = musicDurationMs.takeIf { it > 0L } ?: currentSong.durationMs,
                                onSeek = onSeekMusic
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VolumeUp,
                                contentDescription = "Music Volume",
                                tint = colors.accentPurple,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Slider(
                                value = musicVolume,
                                onValueChange = onMusicVolumeChange,
                                valueRange = 0f..1f,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(26.dp),
                                colors = SliderDefaults.colors(
                                    thumbColor = colors.accentPink,
                                    activeTrackColor = colors.accentPink,
                                    inactiveTrackColor = colors.cardBorder
                                )
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${(musicVolume * 100).toInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textSecondary
                            )
                        }
                    }
                }
            }

            // Footer: Compact Message Bar on Left + Smaller Circular Action Icons on Right
            if (!showChatInput) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Extra-compact Message Pill Bar (tap opens keyboard & typing bar directly above keyboard)
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(27.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable { showChatInput = true },
                        shape = RoundedCornerShape(50),
                        color = GlassPillDark,
                        border = BorderStroke(0.6.dp, GlassBorderSubtle)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            DynamicAppIcon(
                                slotKey = "room_chat",
                                aliases = listOf("say_hi"),
                                fallbackVector = Icons.Rounded.ChatBubbleOutline,
                                contentDescription = "Chat",
                                tint = Color.White.copy(alpha = 0.72f),
                                modifier = Modifier.size(11.dp),
                                remoteModifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (chatInput.text.isBlank()) "Say hi..." else chatInput.text,
                                color = Color.White.copy(alpha = if (chatInput.text.isBlank()) 0.68f else 0.94f),
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    // Smaller circular icons on right
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RoomControlIconButton(
                            slotKey = if (isMyMicOn) "room_mic_on" else "room_mic_off",
                            aliases = listOf("mic"),
                            icon = if (isMyMicOn) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                            label = "Mic",
                            isActive = isMyMicOn,
                            isDestructive = !isMyMicOn,
                            onClick = onToggleMic
                        )
                        RoomControlIconButton(
                            slotKey = if (isSpeakerOn) "room_speaker_on" else "room_speaker_off",
                            aliases = listOf("speaker"),
                            icon = if (isSpeakerOn) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                            label = "Speaker",
                            isActive = isSpeakerOn,
                            onClick = onToggleSpeaker
                        )
                        val emojiSeatedOnlyMsg = appStr(
                            "Only seated users can play emoji",
                            "सिर्फ सीट पर बैठे यूज़र ही इमोजी चला सकते हैं"
                        )
                        RoomControlIconButton(
                            slotKey = "room_emoji",
                            aliases = listOf("emoji"),
                            icon = Icons.Rounded.EmojiEmotions,
                            label = "Emoji",
                            isActive = showEmojiSheet,
                            onClick = {
                                if (isSeated) {
                                    showEmojiSheet = true
                                } else {
                                    Toast.makeText(
                                        context,
                                        emojiSeatedOnlyMsg,
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        )
                        Box(
                            modifier = Modifier.onGloballyPositioned { coords ->
                                val pos = coords.positionInRoot()
                                giftButtonCenterInRoot = Offset(
                                    x = pos.x + coords.size.width / 2f,
                                    y = pos.y + coords.size.height / 2f
                                )
                            }
                        ) {
                            RoomControlIconButton(
                                slotKey = "room_gift",
                                aliases = listOf("gift"),
                                icon = Icons.Rounded.CardGiftcard,
                                label = "Gift",
                                isActive = false,
                                isHighlightedCenter = true,
                                onClick = onOpenGift
                            )
                        }
                        // 4-square (2x2) Menu button
                        RoomGridMenuButton(
                            label = "Menu",
                            isActive = showBottomMenuSheet,
                            onClick = { showBottomMenuSheet = true }
                        )
                    }
                }
            }
        }

        // Compute dynamic gift trajectory coordinates (sender origin, exact 220.dp center screen SVGA stage, targets)
        val svgaStageSizeDp = 220.dp
        val svgaStageSizePx = with(density) { svgaStageSizeDp.toPx() }
        val svgaLeftX = ((rootSizePx.width - svgaStageSizePx) / 2f).coerceAtLeast(0f)
        val svgaTopY = ((rootSizePx.height - svgaStageSizePx) / 2f).coerceAtLeast(0f)
        val svgaTopLeftOffset = Offset(svgaLeftX, svgaTopY)
        val svgaStageCenterOffset = Offset(rootSizePx.width / 2f, rootSizePx.height / 2f)
        val mp4StageCenterOffset = Offset(rootSizePx.width * 0.5f, rootSizePx.height * 0.48f)

        val mySeatNum = session.seatNumberOf(RoomController.LOCAL_USER_ID)
        fun originForSender(seatNum: Int?, isRemote: Boolean): Offset {
            val resolvedSeatGlobal = seatNum?.let { seatCentersInRoot[it] }
            return when {
                resolvedSeatGlobal != null -> resolvedSeatGlobal - rootOriginInRoot
                !isRemote && giftButtonCenterInRoot != null -> giftButtonCenterInRoot!! - rootOriginInRoot
                !isRemote -> Offset(rootSizePx.width * 0.70f, rootSizePx.height - with(density) { 44.dp.toPx() })
                else -> Offset(rootSizePx.width * 0.85f, rootSizePx.height * 0.16f)
            }
        }

        // Phase 1A: Small Gift launches from Sender Seat (or Gift Button if audience) to Stage
        if (activeLaunchGift != null && rootSizePx.width > 0f && rootSizePx.height > 0f) {
            val dest = if (activeLaunchGift.gift.mediaType == GiftMediaType.MP4) {
                mp4StageCenterOffset
            } else {
                svgaStageCenterOffset
            }
            val launchStart = originForSender(
                seatNum = activeLaunchGift.senderSeatNumber ?: if (!activeLaunchGift.isRemoteSender) mySeatNum else null,
                isRemote = activeLaunchGift.isRemoteSender
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(15f)
            ) {
                key(activeLaunchGift.id) {
                    GiftLaunchToStageOverlay(
                        launchGift = activeLaunchGift,
                        startOffset = launchStart,
                        endOffset = dest,
                        onArrived = onLaunchGiftArrived
                    )
                }
            }
        }

        // Phase 1B: Gift Stage Playback (SVGA = exact 220.dp dead-center on screen; MP4 = full screen)
        if (activeStageGift != null) {
            GiftStageCenterPlayer(
                stageGift = activeStageGift,
                svgaBoxSize = svgaStageSizeDp,
                svgaTopLeftOffset = svgaTopLeftOffset,
                onCompleted = onStageGiftCompleted,
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(15f)
            )
        }

        // Phase 2 / Combo: Shrinking Gift copy/copies flying simultaneously to target seat profile(s)
        if (activeFlyGift != null && rootSizePx.width > 0f && rootSizePx.height > 0f) {
            val flySenderStart = originForSender(
                seatNum = activeFlyGift.senderSeatNumber ?: if (!activeFlyGift.isRemoteSender) mySeatNum else null,
                isRemote = activeFlyGift.isRemoteSender
            )
            val startOffset = when {
                activeFlyGift.fromSenderDirect -> flySenderStart
                activeFlyGift.gift.mediaType == GiftMediaType.MP4 -> mp4StageCenterOffset
                else -> svgaStageCenterOffset
            }
            val endOffsets = activeFlyGift.targetSeatNumbers.map { seatNum ->
                val targetGlobal = seatNum?.let { seatCentersInRoot[it] }
                if (targetGlobal != null) {
                    targetGlobal - rootOriginInRoot
                } else {
                    Offset(rootSizePx.width * 0.85f, rootSizePx.height * 0.16f)
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(16f)
            ) {
                key(activeFlyGift.id) {
                    GiftFlyOverlay(
                        flyGift = activeFlyGift,
                        startOffset = startOffset,
                        endOffsets = endOffsets,
                        onArrived = onFlyGiftArrived
                    )
                }
            }
        }

        // Combo Button on Right Side (slightly above bottom bar) with 5s Neon Water-Drain Ring
        if (comboCount > 0) {
            RoomComboFloatingButton(
                comboCount = comboCount,
                resetToken = comboResetToken,
                onComboTap = onComboTap,
                onExpired = onComboExpired,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 16.dp, bottom = 148.dp)
                    .zIndex(18f)
            )
        }

        // Entry effect queue: ek ke baad ek, ek hi baar per user entry.
        val activeEntryEvent = session.entryEvents.firstOrNull { it.id !in playedEntryEventIds }
        if (activeEntryEvent != null) {
            key(activeEntryEvent.id) {
                RoomEntryFullscreenOverlay(
                    event = activeEntryEvent,
                    onFinished = {
                        playedEntryEventIds = playedEntryEventIds + activeEntryEvent.id
                        onConsumeEntryEvent(activeEntryEvent.id)
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(30f)
                )
            }
        }

        // Single sliding "enters in this room" patti overlaid ON TOP of entry video/SVGA for 3 seconds.
        val activeEntryBanner = session.entryBannerQueue.firstOrNull()
        if (activeEntryBanner != null) {
            RoomEntryBanner(
                event = activeEntryBanner,
                onFinished = onConsumeEntryBanner,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 12.dp)
                    .padding(top = 96.dp)
                    .zIndex(35f)
            )
        }
    }

    if (showEmojiSheet) {
        RoomEmojiSheet(
            emojis = remember(emojiCatalogRevision) { RoomEmojiCatalog.emojis },
            onDismiss = { showEmojiSheet = false },
            onSelect = { emoji ->
                showEmojiSheet = false
                onPlayEmoji(emoji)
            }
        )
    }

    // Bottom Menu Sheet (less than half screen height, 4-per-row grid)
    if (showBottomMenuSheet) {
        ModalBottomSheet(
            onDismissRequest = { showBottomMenuSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = colors.surface,
            contentColor = colors.textPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 260.dp)
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 10.dp)
            ) {
                Text(
                    text = appStr("Room Options", "रूम विकल्प"),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(modifier = Modifier.height(14.dp))
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(menuActions, key = { it.id }) { action ->
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(onClick = action.onClick)
                                .padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            val menuIconRev = com.auralive.app.data.AppIconManager.iconRevision
                            val menuDynamicIcon = remember(action.id, menuIconRev) {
                                com.auralive.app.data.AppIconManager.resolve(
                                    "room_${action.id}",
                                    listOf(action.id)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .then(
                                        if (menuDynamicIcon != null) Modifier
                                        else Modifier
                                            .background(colors.statContainerBackground, CircleShape)
                                            .border(1.dp, colors.cardBorder, CircleShape)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (menuDynamicIcon != null) {
                                    DynamicAppIcon(
                                        slotKey = "room_${action.id}",
                                        aliases = listOf(action.id),
                                        fallbackVector = action.icon ?: Icons.Rounded.Settings,
                                        contentDescription = action.label,
                                        tint = colors.accentPink,
                                        modifier = Modifier.size(22.dp),
                                        remoteModifier = Modifier.size(38.dp)
                                    )
                                } else if (action.iconRes != null) {
                                    Icon(
                                        painter = painterResource(id = action.iconRes),
                                        contentDescription = action.label,
                                        tint = colors.accentPink,
                                        modifier = Modifier.size(22.dp)
                                    )
                                } else if (action.icon != null) {
                                    Icon(
                                        imageVector = action.icon,
                                        contentDescription = action.label,
                                        tint = colors.accentPink,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = action.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textPrimary,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showWallpaperSheet) {
        RoomWallpaperSheet(
            currentWallpaperUrl = session.room.wallpaperUrl,
            ownedWallpaperIds = ownedWallpaperIds,
            myDiamonds = myDiamonds,
            onBuyWallpaper = onBuyWallpaper,
            onSelectWallpaper = { url ->
                showWallpaperSheet = false
                onSelectWallpaper(url)
            },
            onDismiss = { showWallpaperSheet = false }
        )
    }

    if (showReportRoomDialog) {
        val types = listOf(
            "room_report" to appStr("Room Report", "रूम रिपोर्ट"),
            "chat_abuse" to appStr("Chat Abuse", "चैट दुर्व्यवहार"),
            "fake_fraud" to appStr("Fake / Fraud", "नकली / धोखाधड़ी"),
            "other" to appStr("Other", "अन्य")
        )
        AlertDialog(
            onDismissRequest = { showReportRoomDialog = false },
            containerColor = colors.surface,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = {
                Text(appStr("Report Room", "रूम की रिपोर्ट करें"), fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    types.forEach { (key, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (reportRoomType == key) colors.accentPink.copy(alpha = 0.16f)
                                    else colors.statContainerBackground
                                )
                                .clickable { reportRoomType = key }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = reportRoomType == key,
                                onClick = { reportRoomType = key }
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(label, color = colors.textPrimary, fontWeight = FontWeight.Medium)
                        }
                    }
                    OutlinedTextField(
                        value = reportRoomReason,
                        onValueChange = { reportRoomReason = it },
                        label = { Text(appStr("Reason / Details", "कारण लिखें")) },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val cleanReason = reportRoomReason.trim().ifBlank { "Reported by room participant" }
                        showReportRoomDialog = false
                        reportRoomReason = ""
                        onReportRoom(reportRoomType, cleanReason)
                    }
                ) {
                    Text(appStr("Submit", "भेजें"), color = colors.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showReportRoomDialog = false }) {
                    Text(appStr("Cancel", "रद्द करें"), color = colors.textSecondary)
                }
            }
        )
    }

    // Room Users List Sheet (when tapping top-right user count pill)
    if (showAudienceSheet) {
        val allUsersInRoom = remember(session) {
            (session.seats.mapNotNull { it.occupant } + session.audience).distinctBy { it.userId }
        }
        ModalBottomSheet(
            onDismissRequest = { showAudienceSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = colors.surface,
            contentColor = colors.textPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 10.dp)
            ) {
                Text(
                    text = "Room Users (${session.totalPeopleCount})",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(modifier = Modifier.height(12.dp))
                if (allUsersInRoom.isEmpty()) {
                    Text(
                        text = appStr("No users in the room yet", "अभी रूम में कोई यूज़र नहीं है"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(vertical = 20.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 300.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(allUsersInRoom, key = { it.userId }) { listener ->
                            val seatNo = session.seatNumberOf(listener.userId)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(colors.statContainerBackground)
                                    .clickable {
                                        showAudienceSheet = false
                                        onAudienceClick(listener)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                GradientRingAvatar(
                                    name = listener.name,
                                    avatarIndex = listener.avatarIndex,
                                    size = 42.dp,
                                    avatarUrl = listener.avatarUrl
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = listener.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colors.textPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (seatNo != null) {
                                            "UID: ${listener.uid} • Seat $seatNo"
                                        } else {
                                            "UID: ${listener.uid} • Audience"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textSecondary
                                    )
                                }
                                Text(
                                    text = session.roleOf(listener.userId).label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.accentPink,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }

    // Header Room Information + Members + Records + Room Edit Sheet
    if (showHeaderInfoSheet) {
        val members = remember(session) { session.allMembers() }
        var showMembersList by remember { mutableStateOf(false) }
        var showKickRecords by remember { mutableStateOf(false) }
        val roomLevel = (room.seatCount / 4).coerceAtLeast(1)

        ModalBottomSheet(
            onDismissRequest = { showHeaderInfoSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = colors.surface,
            contentColor = colors.textPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 420.dp, max = 610.dp)
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Room Information",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.ExtraBold
                    )
                    IconButton(onClick = { showHeaderInfoSheet = false }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = appStr("Close", "बंद करें"),
                            tint = colors.textSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Main Room Information Card (Cover, UID, Name, Topic, Seats, Level, Country)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = colors.statContainerBackground,
                    border = BorderStroke(1.dp, colors.cardBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        // Room cover
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Room cover",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textPrimary,
                                fontWeight = FontWeight.Medium
                            )
                            RoomCirclePhoto(
                                photoPath = room.photoPath,
                                gradientIndex = room.gradientIndex,
                                emoji = room.emoji,
                                size = 44.dp
                            )
                        }
                        HorizontalDivider(color = colors.cardBorder, thickness = 0.6.dp)

                        // UID with copy button
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    clipboardManager.setText(AnnotatedString(room.uid))
                                    Toast.makeText(
                                        context,
                                        runtimeStr(
                                            "Room UID copied: ${room.uid}",
                                            "रूम UID कॉपी हो गई: ${room.uid}"
                                        ),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                                .padding(vertical = 11.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "UID",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textPrimary,
                                fontWeight = FontWeight.Medium
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = room.uid,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textSecondary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "Copy UID",
                                    tint = colors.accentPink,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        HorizontalDivider(color = colors.cardBorder, thickness = 0.6.dp)

                        RoomInfoKeyValueRow(label = "Room name", value = room.name)
                        HorizontalDivider(color = colors.cardBorder, thickness = 0.6.dp)
                        RoomInfoKeyValueRow(label = "Room topic", value = "${room.emoji} ${room.category}")
                        HorizontalDivider(color = colors.cardBorder, thickness = 0.6.dp)
                        RoomInfoKeyValueRow(label = "Room seats", value = "${room.seatCount} Seats")
                        HorizontalDivider(color = colors.cardBorder, thickness = 0.6.dp)
                        RoomInfoKeyValueRow(label = "Room level", value = "Lv.$roomLevel")
                        HorizontalDivider(color = colors.cardBorder, thickness = 0.6.dp)
                        RoomInfoKeyValueRow(label = "Room country / language", value = room.language)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Announcement, Password & Private Room Card
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = colors.statContainerBackground,
                    border = BorderStroke(1.dp, colors.cardBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp)
                        ) {
                            Text(
                                text = "Room announcement",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textPrimary,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = room.announcement.ifBlank {
                                    appStr("No announcement yet", "अभी कोई घोषणा नहीं है")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                        HorizontalDivider(color = colors.cardBorder, thickness = 0.6.dp)
                        RoomInfoKeyValueRow(
                            label = if (room.hasPassword) "Password Room" else "Non-Password Room",
                            value = if (room.hasPassword) "Locked" else "Open Entry"
                        )
                        HorizontalDivider(color = colors.cardBorder, thickness = 0.6.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                Text(
                                    text = "Private room",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = appStr(
                                        "Hidden from system recommendations",
                                        "सिस्टम सुझावों में नहीं दिखेगा"
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textSecondary
                                )
                            }
                            Switch(
                                checked = room.isPrivateRoom,
                                onCheckedChange = { newVal ->
                                    if (myRole == RoomRole.OWNER || myRole == RoomRole.ADMIN) {
                                        onTogglePrivateRoom(newVal)
                                    } else {
                                        Toast.makeText(
                                            context,
                                            runtimeStr(
                                                "Only Owner or Admin can change this",
                                                "केवल ओनर या एडमिन बदल सकते हैं"
                                            ),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = colors.onGradient,
                                    checkedTrackColor = colors.accentPink
                                )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Member List Bar
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { showMembersList = !showMembersList },
                    shape = RoundedCornerShape(16.dp),
                    color = colors.statContainerBackground,
                    border = BorderStroke(1.dp, colors.cardBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Groups,
                                contentDescription = null,
                                tint = colors.accentPink,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Member List",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.textPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "${members.size} people",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textSecondary
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = if (showMembersList) {
                                    Icons.Rounded.KeyboardArrowDown
                                } else {
                                    Icons.AutoMirrored.Rounded.KeyboardArrowRight
                                },
                                contentDescription = null,
                                tint = colors.textSecondary
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = showMembersList) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        members.forEach { member ->
                            val role = session.roleOf(member.userId)
                            val seatNum = session.seatNumberOf(member.userId)
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        showHeaderInfoSheet = false
                                        onOpenMemberProfile(member)
                                    },
                                shape = RoundedCornerShape(14.dp),
                                color = colors.cardBackground,
                                border = BorderStroke(1.dp, colors.cardBorder)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    GradientRingAvatar(
                                        name = member.name,
                                        avatarIndex = member.avatarIndex,
                                        size = 42.dp,
                                        avatarUrl = member.avatarUrl
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = member.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = colors.textPrimary,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = when (role) {
                                                    RoomRole.OWNER -> colors.accentOrange.copy(alpha = 0.20f)
                                                    RoomRole.ADMIN -> colors.accentPink.copy(alpha = 0.18f)
                                                    RoomRole.MEMBER -> colors.statContainerBackground
                                                }
                                            ) {
                                                Text(
                                                    text = role.label,
                                                    color = when (role) {
                                                        RoomRole.OWNER -> colors.accentOrange
                                                        RoomRole.ADMIN -> colors.accentPink
                                                        RoomRole.MEMBER -> colors.textSecondary
                                                    },
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = "UID: ${member.uid}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textSecondary
                                        )
                                    }
                                    if (seatNum != null) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = colors.accentCyan.copy(alpha = 0.15f)
                                        ) {
                                            Text(
                                                text = "Seat $seatNum",
                                                color = colors.accentCyan,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Kick-out / Block Records Bar
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { showKickRecords = !showKickRecords },
                    shape = RoundedCornerShape(16.dp),
                    color = colors.statContainerBackground,
                    border = BorderStroke(1.dp, colors.cardBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Block,
                                contentDescription = null,
                                tint = colors.error,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Kick-out / Block Records",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.textPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "${session.blockedUsers.size}",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textSecondary
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = if (showKickRecords) {
                                    Icons.Rounded.KeyboardArrowDown
                                } else {
                                    Icons.AutoMirrored.Rounded.KeyboardArrowRight
                                },
                                contentDescription = null,
                                tint = colors.textSecondary
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = showKickRecords) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (session.blockedUsers.isEmpty()) {
                            Text(
                                text = appStr(
                                    "No kick-out or block records",
                                    "कोई किक-आउट या ब्लॉक रिकॉर्ड नहीं है"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        } else {
                            session.blockedUsers.forEach { blocked ->
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    color = colors.cardBackground,
                                    border = BorderStroke(1.dp, colors.cardBorder)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        GradientRingAvatar(
                                            name = blocked.name,
                                            avatarIndex = blocked.avatarIndex,
                                            size = 38.dp,
                                            avatarUrl = blocked.avatarUrl
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = blocked.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = colors.textPrimary,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "UID: ${blocked.uid}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.textSecondary
                                            )
                                        }
                                        if (myRole == RoomRole.OWNER || myRole == RoomRole.ADMIN) {
                                            Surface(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(50))
                                                    .clickable { onUnblockUser(blocked.userId) },
                                                shape = RoundedCornerShape(50),
                                                color = colors.accentPink.copy(alpha = 0.16f)
                                            ) {
                                                Text(
                                                    text = "Unblock",
                                                    color = colors.accentPink,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Options below: ONLY visible to Owner & Admin
                if (myRole == RoomRole.OWNER || myRole == RoomRole.ADMIN) {
                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = colors.cardBorder, thickness = 0.8.dp)
                    Spacer(modifier = Modifier.height(14.dp))

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                showHeaderInfoSheet = false
                                onOpenRoomEdit()
                            },
                        shape = RoundedCornerShape(16.dp),
                        color = colors.statContainerBackground,
                        border = BorderStroke(1.dp, colors.accentPink.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = null,
                                    tint = colors.accentPink,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Room Edit",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = colors.textSecondary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                showHeaderInfoSheet = false
                                onOpenSettings()
                            },
                        shape = RoundedCornerShape(16.dp),
                        color = colors.statContainerBackground,
                        border = BorderStroke(1.dp, colors.cardBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Settings,
                                    contentDescription = null,
                                    tint = colors.accentPurple,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Seat Lock & Moderation",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = colors.textSecondary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))
            }
        }
    }

    if (showMinimizeConfirm) {
        AlertDialog(
            onDismissRequest = { showMinimizeConfirm = false },
            containerColor = colors.surface,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = {
                Text(
                    text = appStr("Minimize Room?", "रूम मिनिमाइज़ करें?"),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    appStr(
                        "Do you want to minimize the room into a floating window?",
                        "क्या आप रूम को मिनिमाइज़ करके फ्लोटिंग विंडो में चलाना चाहते हैं?"
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showMinimizeConfirm = false
                        onMinimizeRoom()
                    }
                ) {
                    Text(
                        appStr("Yes, Minimize", "हां, मिनिमाइज़ करें"),
                        color = colors.accentPink,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showMinimizeConfirm = false }) {
                    Text(appStr("Cancel", "रद्द करें"), color = colors.textSecondary)
                }
            }
        )
    }

    if (showExitConfirm) {
        AlertDialog(
            onDismissRequest = { showExitConfirm = false },
            containerColor = colors.surface,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = {
                Text(
                    text = appStr("Exit Room?", "रूम से बाहर निकलें?"),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    appStr(
                        "Are you sure you want to leave this room?",
                        "क्या आप सच में रूम से बाहर निकलना चाहते हैं?"
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showExitConfirm = false
                        onLeaveRoom()
                    }
                ) {
                    Text(
                        appStr("Yes, Exit", "हां, बाहर निकलें"),
                        color = colors.error,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitConfirm = false }) {
                    Text(appStr("Cancel", "रद्द करें"), color = colors.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun RoomInfoKeyValueRow(label: String, value: String) {
    val colors = AuraTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 11.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textPrimary,
            fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f, fill = false)
        )
    }
}

@Composable
private fun RoomMicSeatItem(
    seat: RoomSeat,
    isSpeaking: Boolean,
    voiceLevel: Float,
    compactMode: Boolean = false,
    frameColors: List<Color>? = null,
    frameAssetName: String? = null,
    burstGift: RoomGift? = null,
    burstTriggerId: Long? = null,
    onAvatarPositioned: (Offset) -> Unit = {},
    onClick: () -> Unit
) {
    val colors = AuraTheme.colors
    val occupant = seat.occupant
    val itemWidth = if (compactMode) 55.dp else 68.dp
    // Seat photo = 65% of original, frame overlay = 85% of original.
    val avatarBoxSize = if (compactMode) 39.dp else 52.dp
    val frameBoxSize = if (compactMode) 61.dp else 82.dp
    val emptyCircleSize = avatarBoxSize * 0.98f
    val micBadgeSize = if (compactMode) 20.dp else 24.dp
    val micIconSize = if (compactMode) 13.dp else 16.dp

    // Hold mic badge for ~0.5s after speaking stops, but clear immediately if mic is muted/off
    val micActuallyOn = occupant != null && occupant.isMicOn && !occupant.isMutedByMod
    var showMicBadge by remember(seat.seatNumber, occupant?.userId) {
        mutableStateOf(isSpeaking && micActuallyOn)
    }
    LaunchedEffect(isSpeaking, micActuallyOn, occupant?.userId) {
        if (!micActuallyOn) {
            showMicBadge = false
        } else if (isSpeaking) {
            showMicBadge = true
        } else if (showMicBadge) {
            delay(500)
            showMicBadge = false
        }
    }

    Column(
        modifier = Modifier
            .width(itemWidth)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(vertical = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(frameBoxSize)
                .onGloballyPositioned { coords ->
                    val pos = coords.positionInRoot()
                    onAvatarPositioned(
                        Offset(
                            x = pos.x + coords.size.width / 2f,
                            y = pos.y + coords.size.height / 2f
                        )
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            if (occupant != null) {
                // Frame container is bigger than the photo box so the SVGA frame
                // overflows outside the circular profile photo (royal look).
                AvatarWithFrame(
                    name = occupant.name,
                    avatarIndex = occupant.avatarIndex,
                    svgaSource = frameAssetName,
                    size = frameBoxSize,
                    frameColors = frameColors,
                    photoBorderWidth = 1.5.dp,
                    photoBorderColor = Color.White.copy(alpha = 0.85f),
                    avatarUrl = occupant.avatarUrl,
                    photoScale = avatarBoxSize.value / frameBoxSize.value
                )

                if (occupant.role == RoomRole.ADMIN) {
                    Text(
                        text = "ADM",
                        color = Color.White,
                        fontSize = if (compactMode) 7.sp else 8.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .offset(y = (-2).dp)
                            .zIndex(3f)
                            .background(
                                color = GlassPillDark,
                                shape = RoundedCornerShape(50)
                            )
                            .border(0.8.dp, SeatGreenRing, RoundedCornerShape(50))
                            .padding(horizontal = if (compactMode) 4.dp else 5.dp, vertical = 1.dp)
                    )
                }

                // Layer 3 (top-most): Fixed-size speaking mic badge below center of profile photo
                if (showMicBadge) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .offset(y = 2.dp)
                            .zIndex(3f)
                            .size(micBadgeSize)
                            .background(NightSkyMid, CircleShape)
                            .border(1.2.dp, SeatGreenRing, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        MicLiquidWaveIcon(
                            voiceLevel = if (isSpeaking) voiceLevel else 0.15f,
                            outlineColor = Color.White,
                            modifier = Modifier.size(micIconSize)
                        )
                    }
                }

                if (burstGift != null && burstTriggerId != null) {
                    SeatGiftArrivalBurst(
                        gift = burstGift,
                        triggerId = burstTriggerId,
                        modifier = Modifier
                            .size(avatarBoxSize)
                            .zIndex(4f)
                    )
                }

                // Animated profile emoji (SVGA or MP4) played from the emoji picker
                EmojiProfileOverlay(
                    emojiUrl = occupant.activeEmojiUrl,
                    emojiType = occupant.activeEmojiType,
                    triggerAt = occupant.activeEmojiAt,
                    modifier = Modifier
                        .size(avatarBoxSize)
                        .zIndex(2.5f)
                )
            } else {
                val seatIconSlot = if (seat.isLocked) "room_seat_locked" else "room_seat_empty"
                val seatIconAliases = if (seat.isLocked) listOf("seat_locked") else listOf("seat_empty", "seat")
                val seatIconRev = com.auralive.app.data.AppIconManager.iconRevision
                val hasCustomSeatIcon = remember(seatIconSlot, seatIconRev) {
                    com.auralive.app.data.AppIconManager.resolve(seatIconSlot, seatIconAliases) != null
                }
                Box(
                    modifier = Modifier
                        .size(emptyCircleSize)
                        .clip(CircleShape)
                        .then(
                            if (hasCustomSeatIcon) Modifier
                            else Modifier
                                .background(SeatDarkFill)
                                .border(1.6.dp, SeatGreenRing, CircleShape)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (!hasCustomSeatIcon) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(
                                            SeatGreenGlow.copy(alpha = if (seat.isLocked) 0.06f else 0.22f),
                                            Color.Transparent
                                        )
                                    )
                                )
                        )
                    }
                    DynamicAppIcon(
                        slotKey = seatIconSlot,
                        aliases = seatIconAliases,
                        fallbackVector = if (seat.isLocked) Icons.Rounded.Lock else Icons.Rounded.Weekend,
                        contentDescription = if (seat.isLocked) "Locked Seat" else "Empty Seat",
                        tint = if (seat.isLocked) Color.White.copy(alpha = 0.50f) else SeatGoldSofa,
                        modifier = Modifier.size(if (compactMode) 19.dp else 24.dp),
                        remoteModifier = Modifier.size(emptyCircleSize)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(if (compactMode) 4.dp else 6.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = occupant?.name?.split(" ")?.firstOrNull() ?: "No.${seat.seatNumber}",
                fontSize = if (compactMode) 10.sp else 12.sp,
                color = if (occupant != null) Color.White else Color.White.copy(alpha = 0.84f),
                fontWeight = if (occupant != null) FontWeight.Bold else FontWeight.Medium,
                style = TextStyle(
                    shadow = Shadow(
                        color = Color.Black.copy(alpha = 0.85f),
                        offset = Offset(0f, 1.5f),
                        blurRadius = 4f
                    )
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Fixed-size mic icon with animated sine-wave liquid clipped strictly inside the mic capsule.
 * Wave height responds smoothly to [voiceLevel] (0f..1f).
 */
@Composable
private fun MicLiquidWaveIcon(
    voiceLevel: Float,
    outlineColor: Color,
    modifier: Modifier = Modifier
) {
    val smoothLevel by animateFloatAsState(
        targetValue = voiceLevel.coerceIn(0.15f, 1f),
        animationSpec = tween(durationMillis = 180),
        label = "mic_fill_level"
    )
    val waveTransition = rememberInfiniteTransition(label = "mic_liquid_wave")
    val phase by waveTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Mic head capsule geometry
        val capW = w * 0.44f
        val capH = h * 0.56f
        val capLeft = (w - capW) * 0.5f
        val capTop = h * 0.08f
        val capBottom = capTop + capH
        val capRadius = capW * 0.5f

        val capsulePath = Path().apply {
            addRoundRect(
                RoundRect(
                    left = capLeft,
                    top = capTop,
                    right = capLeft + capW,
                    bottom = capBottom,
                    cornerRadius = CornerRadius(capRadius, capRadius)
                )
            )
        }

        // Fill wavy gradient liquid strictly clipped inside mic capsule
        clipPath(capsulePath) {
            val fillBottom = capBottom
            val waterTop = capBottom - (capH * (0.20f + smoothLevel * 0.78f))
            val amplitude = (h * 0.055f) * (0.55f + smoothLevel * 0.45f)

            val wavePath = Path().apply {
                moveTo(capLeft, fillBottom)
                lineTo(capLeft, waterTop)
                val steps = 16
                for (i in 0..steps) {
                    val t = i.toFloat() / steps
                    val x = capLeft + capW * t
                    val y = waterTop + sin(phase + t * 2f * PI).toFloat() * amplitude
                    lineTo(x, y)
                }
                lineTo(capLeft + capW, fillBottom)
                close()
            }

            drawPath(
                path = wavePath,
                brush = Brush.verticalGradient(
                    colors = listOf(AuraCyan, AuraPink, AuraPurple)
                )
            )
        }

        // Crisp mic capsule outline
        drawPath(
            path = capsulePath,
            color = outlineColor,
            style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round)
        )

        // U-shaped cradle + stand stem
        val cradleLeft = w * 0.18f
        val cradleRight = w * 0.82f
        val cradleTop = h * 0.28f
        val cradleBottom = h * 0.76f
        drawArc(
            color = outlineColor,
            startAngle = 0f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(cradleLeft, cradleTop),
            size = Size(cradleRight - cradleLeft, cradleBottom - cradleTop),
            style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round)
        )
        drawLine(
            color = outlineColor,
            start = Offset(w * 0.5f, cradleBottom),
            end = Offset(w * 0.5f, h * 0.92f),
            strokeWidth = 1.4.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = outlineColor,
            start = Offset(w * 0.34f, h * 0.92f),
            end = Offset(w * 0.66f, h * 0.92f),
            strokeWidth = 1.4.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun MinimizeArrowsIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)

        // Arrow 1: Top-Left -> inward toward center
        val tlTip = Offset(w * 0.42f, h * 0.42f)
        drawLine(tint, Offset(w * 0.14f, h * 0.14f), tlTip, strokeWidth = stroke.width, cap = StrokeCap.Round)
        drawLine(tint, tlTip, Offset(w * 0.42f, h * 0.22f), strokeWidth = stroke.width, cap = StrokeCap.Round)
        drawLine(tint, tlTip, Offset(w * 0.22f, h * 0.42f), strokeWidth = stroke.width, cap = StrokeCap.Round)

        // Arrow 2: Bottom-Right -> inward toward center
        val brTip = Offset(w * 0.58f, h * 0.58f)
        drawLine(tint, Offset(w * 0.86f, h * 0.86f), brTip, strokeWidth = stroke.width, cap = StrokeCap.Round)
        drawLine(tint, brTip, Offset(w * 0.58f, h * 0.78f), strokeWidth = stroke.width, cap = StrokeCap.Round)
        drawLine(tint, brTip, Offset(w * 0.78f, h * 0.58f), strokeWidth = stroke.width, cap = StrokeCap.Round)
    }
}

@Composable
private fun RoomNightCastleBackdrop(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Deep blue-black starry night sky gradient
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(NightSkyTop, NightSkyMid, NightSkyBottom)
            )
        )

        // Subtle stars in sky
        val starCoords = listOf(
            0.08f to 0.08f, 0.22f to 0.06f, 0.37f to 0.12f, 0.54f to 0.07f,
            0.71f to 0.11f, 0.88f to 0.09f, 0.15f to 0.18f, 0.44f to 0.21f,
            0.66f to 0.19f, 0.92f to 0.23f, 0.05f to 0.31f, 0.29f to 0.29f,
            0.52f to 0.34f, 0.78f to 0.31f, 0.18f to 0.42f, 0.85f to 0.44f,
            0.34f to 0.48f, 0.63f to 0.46f
        )
        starCoords.forEachIndexed { idx, (fx, fy) ->
            val r = if (idx % 3 == 0) 1.7.dp.toPx() else 1.0.dp.toPx()
            val alpha = if (idx % 2 == 0) 0.55f else 0.28f
            drawCircle(
                color = Color(0xFFDBEAFE).copy(alpha = alpha),
                radius = r,
                center = Offset(w * fx, h * fy)
            )
        }

        // Subtle night castle silhouette centered in lower half (low contrast for text/SVGA clarity)
        val castleColor = Color(0xFF131F33).copy(alpha = 0.78f)
        val castleDeep = Color(0xFF0E1727).copy(alpha = 0.88f)
        val baseTop = h * 0.67f
        val centerX = w * 0.50f

        // Center tall spire + tower
        val spirePath = Path().apply {
            moveTo(centerX, h * 0.40f)
            lineTo(centerX - w * 0.055f, h * 0.51f)
            lineTo(centerX + w * 0.055f, h * 0.51f)
            close()
        }
        drawPath(spirePath, castleColor)
        drawRect(
            color = castleColor,
            topLeft = Offset(centerX - w * 0.048f, h * 0.51f),
            size = Size(w * 0.096f, h * 0.31f)
        )

        // Left and right flanking towers
        drawRect(
            color = castleDeep,
            topLeft = Offset(centerX - w * 0.22f, h * 0.59f),
            size = Size(w * 0.11f, h * 0.24f)
        )
        drawRect(
            color = castleDeep,
            topLeft = Offset(centerX + w * 0.11f, h * 0.59f),
            size = Size(w * 0.11f, h * 0.24f)
        )

        // Main keep wall
        drawRect(
            color = castleColor,
            topLeft = Offset(centerX - w * 0.26f, baseTop),
            size = Size(w * 0.52f, h * 0.16f)
        )

        // Soft warm dimly glowing castle windows
        val winColor = Color(0xFFFACC15).copy(alpha = 0.18f)
        listOf(
            Offset(centerX - 6.dp.toPx(), h * 0.56f),
            Offset(centerX + 3.dp.toPx(), h * 0.56f),
            Offset(centerX - 4.dp.toPx(), h * 0.62f),
            Offset(centerX - w * 0.17f, h * 0.64f),
            Offset(centerX + w * 0.15f, h * 0.64f),
            Offset(centerX - w * 0.11f, h * 0.72f),
            Offset(centerX + w * 0.09f, h * 0.72f)
        ).forEach { pos ->
            drawRect(
                color = winColor,
                topLeft = pos,
                size = Size(4.dp.toPx(), 8.dp.toPx())
            )
        }

        // Subtle dark lake reflection bridge at bottom
        val bridgePath = Path().apply {
            moveTo(centerX - w * 0.06f, h * 0.83f)
            lineTo(centerX + w * 0.06f, h * 0.83f)
            lineTo(centerX + w * 0.15f, h)
            lineTo(centerX - w * 0.15f, h)
            close()
        }
        drawPath(
            path = bridgePath,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF19273D).copy(alpha = 0.45f), Color.Transparent),
                startY = h * 0.83f,
                endY = h
            )
        )
    }
}

@Composable
private fun RoomGridMenuButton(
    label: String,
    isActive: Boolean,
    onClick: () -> Unit
) {
    val tint = if (isActive) SeatGreenRing else Color.White

    val menuBtnRev = com.auralive.app.data.AppIconManager.iconRevision
    val menuBtnCached = remember(menuBtnRev) {
        com.auralive.app.data.AppIconManager.resolve("room_menu", listOf("room_more", "menu_grid"))
    }
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .then(
                if (menuBtnCached != null) Modifier
                else Modifier
                    .background(GlassPillDark)
                    .border(0.7.dp, if (isActive) SeatGreenRing else GlassBorderSubtle, CircleShape)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (menuBtnCached != null) {
            DynamicAppIcon(
                slotKey = "room_menu",
                aliases = listOf("room_more", "menu_grid"),
                fallbackVector = Icons.Rounded.Settings,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(18.dp),
                remoteModifier = Modifier.size(32.dp)
            )
        } else {
            // 4 small squares: 2 on top, 2 on bottom
            Canvas(modifier = Modifier.size(16.dp)) {
                val boxSize = size.width * 0.40f
                val gap = size.width * 0.20f
                val radius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                drawRoundRect(tint, Offset(0f, 0f), Size(boxSize, boxSize), radius)
                drawRoundRect(tint, Offset(boxSize + gap, 0f), Size(boxSize, boxSize), radius)
                drawRoundRect(tint, Offset(0f, boxSize + gap), Size(boxSize, boxSize), radius)
                drawRoundRect(tint, Offset(boxSize + gap, boxSize + gap), Size(boxSize, boxSize), radius)
            }
        }
    }
}

@Composable
private fun RoomChatRow(
    message: RoomChatMessage,
    participants: List<RoomParticipant>,
    onOpenMentionedUser: (RoomParticipant) -> Unit
) {
    val bubbleItem = remember(message.bubbleId, ProfileStoreData.catalogRevision) {
        ProfileStoreData.shopItemById(message.bubbleId)
    }
    if (message.isSystem) {
        val hasGiftPattiParts = !message.giftPrefixText.isNullOrBlank() ||
            !message.giftSuffixText.isNullOrBlank() ||
            !message.giftIconUrl.isNullOrBlank() ||
            !message.giftFallbackEmoji.isNullOrBlank()
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = GlassPillDark,
            border = BorderStroke(
                0.6.dp,
                if (hasGiftPattiParts) SeatGoldSofa.copy(alpha = 0.55f) else GlassBorderSubtle
            )
        ) {
            if (hasGiftPattiParts) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!message.giftPrefixText.isNullOrBlank()) {
                        Text(
                            text = message.giftPrefixText,
                            style = MaterialTheme.typography.labelMedium,
                            color = SeatGoldSofa,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    val iconUrl = message.giftIconUrl?.trim().orEmpty()
                    val fallbackEmoji = message.giftFallbackEmoji?.ifBlank { null } ?: "🎁"
                    GiftUrlIcon(
                        giftUrl = iconUrl,
                        fallbackEmoji = fallbackEmoji,
                        fallbackFontSize = 13.sp,
                        modifier = Modifier.size(18.dp)
                    )
                    if (!message.giftSuffixText.isNullOrBlank()) {
                        Text(
                            text = message.giftSuffixText,
                            style = MaterialTheme.typography.labelMedium,
                            color = SeatGoldSofa,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            } else {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.labelMedium,
                    color = SeatGoldSofa,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    } else {
        val bubbleColors = bubbleItem?.colorHexList?.map { Color(it) }
        val bubbleAsset = bubbleItem?.frameAssetName?.trim().orEmpty()
        val hasRemoteBubble = bubbleAsset.startsWith("http://", true) || bubbleAsset.startsWith("https://", true)
        val isStartsWithMention = message.text.startsWith("@")
        val mentionRegex = Regex("@([A-Za-z0-9_.]+)")
        val annotatedMessage = buildAnnotatedString {
            if (!isStartsWithMention) {
                withStyle(
                    SpanStyle(
                        color = if (message.isFromMe) SeatGreenRing else Color(0xFF38BDF8),
                        fontWeight = FontWeight.Bold
                    )
                ) {
                    append("${message.senderName}: ")
                }
            }
            var cursor = 0
            for (match in mentionRegex.findAll(message.text)) {
                if (match.range.first > cursor) {
                    append(message.text.substring(cursor, match.range.first))
                }
                val handle = match.groupValues[1]
                pushStringAnnotation(tag = "MENTION", annotation = handle)
                withStyle(
                    SpanStyle(
                        color = Color(0xFF38BDF8),
                        fontWeight = FontWeight.ExtraBold
                    )
                ) {
                    append(match.value)
                }
                pop()
                cursor = match.range.last + 1
            }
            if (cursor < message.text.length) {
                append(message.text.substring(cursor))
            }
        }
        val chatTextBlock: @Composable (Modifier) -> Unit = { boxMod ->
            Box(
                modifier = boxMod,
                contentAlignment = Alignment.CenterStart
            ) {
                ClickableText(
                    text = annotatedMessage,
                    style = TextStyle(
                        color = Color.White,
                        fontSize = MaterialTheme.typography.bodyMedium.fontSize,
                        fontWeight = MaterialTheme.typography.bodyMedium.fontWeight,
                        lineHeight = MaterialTheme.typography.bodyMedium.lineHeight
                    ),
                    onClick = { offset ->
                        annotatedMessage.getStringAnnotations("MENTION", offset, offset)
                            .firstOrNull()?.let { annotation ->
                                participants.firstOrNull {
                                    it.username.equals(annotation.item, ignoreCase = true)
                                }?.let(onOpenMentionedUser)
                            }
                    }
                )
            }
        }

        val senderWealthLevel = remember(message.wealthLevel, message.senderName, participants) {
            if (message.wealthLevel > 0) {
                message.wealthLevel
            } else {
                participants.firstOrNull { it.name == message.senderName }?.wealthLevel ?: 0
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            WealthLevelIconBadge(
                level = senderWealthLevel,
                compact = true
            )
            if (hasRemoteBubble) {
                Box(
                    modifier = Modifier.widthIn(min = 104.dp, max = 296.dp)
                ) {
                    ChatBubbleBackgroundLayer(
                        bubbleAsset = bubbleAsset,
                        mirrorHorizontal = false,
                        modifier = Modifier.matchParentSize()
                    )
                    chatTextBlock(Modifier.padding(horizontal = 18.dp, vertical = 10.dp))
                }
            } else {
                val borderBrush = if (!bubbleColors.isNullOrEmpty()) {
                    Brush.horizontalGradient(bubbleColors)
                } else {
                    Brush.linearGradient(listOf(GlassBorderSubtle, GlassBorderSubtle))
                }
                Surface(
                    modifier = Modifier.widthIn(max = 296.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = if (bubbleColors != null) Color.Transparent else GlassPillDark,
                    border = BorderStroke(0.8.dp, borderBrush)
                ) {
                    Box {
                        if (bubbleColors != null && bubbleColors.size >= 2) {
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .background(
                                        Brush.horizontalGradient(
                                            bubbleColors.map { it.copy(alpha = 0.45f) }
                                        )
                                    )
                            )
                        }
                        chatTextBlock(Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun RoomControlIconButton(
    slotKey: String,
    aliases: List<String> = emptyList(),
    icon: ImageVector,
    label: String,
    isActive: Boolean = false,
    isDestructive: Boolean = false,
    isHighlightedCenter: Boolean = false,
    onClick: () -> Unit
) {
    val tint = when {
        isDestructive -> MicOffRed
        isHighlightedCenter -> Color.White
        isActive -> SeatGreenRing
        else -> Color.White
    }

    val btnRev = com.auralive.app.data.AppIconManager.iconRevision
    val hasCustomBtn = remember(slotKey, aliases, btnRev) {
        com.auralive.app.data.AppIconManager.resolve(slotKey, aliases) != null
    }

    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .then(
                when {
                    hasCustomBtn -> Modifier
                    isHighlightedCenter -> Modifier
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF10B981), Color(0xFF06B6D4))
                            ),
                            CircleShape
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.45f), CircleShape)
                    else -> Modifier
                        .background(GlassPillDark, CircleShape)
                        .border(
                            0.7.dp,
                            if (isDestructive) MicOffRed.copy(alpha = 0.7f)
                            else if (isActive) SeatGreenRing
                            else GlassBorderSubtle,
                            CircleShape
                        )
                }
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        DynamicAppIcon(
            slotKey = slotKey,
            aliases = aliases,
            fallbackVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(18.dp),
            remoteModifier = Modifier.size(32.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RoomWallpaperSheet(
    currentWallpaperUrl: String,
    ownedWallpaperIds: Set<String>,
    myDiamonds: Int,
    onBuyWallpaper: (RoomWallpaper) -> Unit,
    onSelectWallpaper: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = AuraTheme.colors
    val context = LocalContext.current
    var wallpapers by remember { mutableStateOf<List<RoomWallpaper>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var reloadTick by remember { mutableIntStateOf(0) }
    var previewWallpaper by remember { mutableStateOf<RoomWallpaper?>(null) }
    var buyingWallpaperId by remember { mutableStateOf<String?>(null) }
    val ownedIds = ownedWallpaperIds
    val lowDiamondMsg = appStr("Not enough Coins", "कॉइन कम हैं")

    LaunchedEffect(reloadTick) {
        isLoading = true
        val r2List = CloudflareR2Uploader.fetchRoomWallpapers(forceRefresh = reloadTick > 0)
            .filter { CloudflareR2Uploader.isValidWallpaperAsset(it.key.ifBlank { it.url }) }
        wallpapers = (r2List + ProfileStoreData.adminWallpapers).distinctBy { it.url.trim() }
        isLoading = false
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surface,
        contentColor = colors.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = appStr("Room Wallpaper", "रूम वॉलपेपर"),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = appStr(
                            "Choose image or video background from Cloudflare R2",
                            "Cloudflare R2 से फोटो या वीडियो वॉलपेपर चुनें"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
                IconButton(onClick = { reloadTick++ }) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = appStr("Refresh", "रिफ्रेश"),
                        tint = colors.accentPink
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = colors.accentPink)
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "default_wallpaper") {
                    val isSelected = currentWallpaperUrl.isBlank()
                    WallpaperOptionCard(
                        title = appStr("Default", "डिफ़ॉल्ट"),
                        isSelected = isSelected,
                        onClick = { onSelectWallpaper("") }
                    ) {
                        RoomNightCastleBackdrop(modifier = Modifier.fillMaxSize())
                    }
                }

                items(wallpapers, key = { it.key }) { wp ->
                    val isSelected = currentWallpaperUrl.trim() == wp.url.trim()
                    val displayName = wp.name.substringBeforeLast('.').ifBlank { wp.name }
                    val isOwned = !wp.isPaid || ownedIds.contains(wp.itemId) || isSelected
                    WallpaperOptionCard(
                        title = displayName,
                        isSelected = isSelected,
                        isVideo = wp.isVideo,
                        badgeLabel = when {
                            !wp.isPaid -> null
                            isOwned -> appStr("OWNED", "आपका")
                            else -> appStr("PAID", "पेड")
                        },
                        priceDiamonds = if (wp.isPaid && !isOwned) wp.priceDiamonds else 0,
                        onClick = {
                            if (isOwned) {
                                onSelectWallpaper(wp.url)
                            } else {
                                previewWallpaper = wp
                            }
                        }
                    ) {
                        if (wp.isVideo) {
                            VideoWallpaperThumbPreview(
                                videoUrl = wp.url,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            AsyncImage(
                                model = wp.url,
                                contentDescription = displayName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }

            if (!isLoading && wallpapers.isEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = appStr(
                        "No custom wallpapers uploaded yet. Upload images or videos (.mp4/.webm) to Cloudflare R2 (auralive-media / wallpapers folder).",
                        "अभी कोई कस्टम वॉलपेपर अपलोड नहीं है। Cloudflare R2 के auralive-media / wallpapers फ़ोल्डर में फोटो या वीडियो (.mp4/.webm) अपलोड करें।"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }

            Spacer(modifier = Modifier.height(18.dp))
        }
    }

    val preview = previewWallpaper
    if (preview != null) {
        val previewOwned = ownedIds.contains(preview.itemId) ||
            currentWallpaperUrl.trim() == preview.url.trim()
        AlertDialog(
            onDismissRequest = {
                previewWallpaper = null
                buyingWallpaperId = null
            },
            containerColor = colors.surface,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = {
                Text(
                    text = preview.name,
                    fontWeight = FontWeight.ExtraBold
                )
            },
            text = {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .clip(RoundedCornerShape(14.dp))
                    ) {
                        if (preview.isVideo) {
                            VideoWallpaperThumbPreview(
                                videoUrl = preview.url,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            AsyncImage(
                                model = preview.url,
                                contentDescription = preview.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.MonetizationOn,
                            contentDescription = null,
                            tint = Color(0xFFF59E0B),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (previewOwned) {
                                appStr("Owned", "आपका है")
                            } else {
                                "${preview.priceDiamonds} Coins"
                            },
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                    }
                    if (!previewOwned && myDiamonds < preview.priceDiamonds) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = lowDiamondMsg,
                            color = colors.error,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (previewOwned) {
                            onSelectWallpaper(preview.url)
                            previewWallpaper = null
                        } else if (myDiamonds >= preview.priceDiamonds) {
                            // Guard: ek hi wallpaper ke diamond rapid double-tap se do baar na katein.
                            if (buyingWallpaperId != preview.itemId) {
                                buyingWallpaperId = preview.itemId
                                onBuyWallpaper(preview)
                            }
                        } else {
                            Toast.makeText(
                                context,
                                lowDiamondMsg,
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                ) {
                    Text(
                        text = if (previewOwned) {
                            appStr("Equip", "लगाएं")
                        } else {
                            appStr("Buy", "खरीदें") + " 🪙${preview.priceDiamonds}"
                        },
                        color = colors.accentPink,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        previewWallpaper = null
                        buyingWallpaperId = null
                    }
                ) {
                    Text(appStr("Cancel", "रद्द करें"), color = colors.textSecondary)
                }
            }
        )
    }
}

private val videoWallpaperThumbCache = ConcurrentHashMap<String, ImageBitmap>()
private val videoReleaseScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

@Composable
fun RoomVideoWallpaperBackdrop(
    videoUrl: String,
    modifier: Modifier = Modifier,
    withAudio: Boolean = false,
    onFinished: (() -> Unit)? = null,
    onError: ((String) -> Unit)? = null
) {
    val cleanUrl = videoUrl.trim()
    var isVideoReady by remember(cleanUrl) { mutableStateOf(false) }

    Box(modifier = modifier) {
        if (!isVideoReady && !withAudio) {
            RoomNightCastleBackdrop(modifier = Modifier.fillMaxSize())
        }

        key(cleanUrl) {
            val context = androidx.compose.ui.platform.LocalContext.current
            var playerRef by remember { mutableStateOf<MediaPlayer?>(null) }
            var activeSurface by remember { mutableStateOf<Surface?>(null) }
            var audioFocusRequestRef by remember { mutableStateOf<AudioFocusRequest?>(null) }
            var legacyFocusListenerRef by remember { mutableStateOf<AudioManager.OnAudioFocusChangeListener?>(null) }
            var isDisposed by remember { mutableStateOf(false) }

            fun resolveEntryAudioAttributes(ctx: Context): AudioAttributes {
                val am = ctx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                val inVoiceRoute = am != null &&
                    (am.mode == AudioManager.MODE_IN_COMMUNICATION || am.mode == AudioManager.MODE_IN_CALL) &&
                    am.isSpeakerphoneOn
                return AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .setUsage(
                        if (inVoiceRoute) {
                            AudioAttributes.USAGE_VOICE_COMMUNICATION
                        } else {
                            AudioAttributes.USAGE_MEDIA
                        }
                    )
                    .build()
            }

            fun requestAudioFocusIfNeeded(ctx: Context, attrs: AudioAttributes) {
                if (!withAudio) return
                val am = ctx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
                val listener = AudioManager.OnAudioFocusChangeListener { change ->
                    // Ignore transient/duck focus loss from Agora route changes so entry audio does not cut out.
                    if (change == AudioManager.AUDIOFOCUS_GAIN || change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK) {
                        runCatching { playerRef?.setVolume(1f, 1f) }
                    }
                }
                legacyFocusListenerRef = listener
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                        .setAudioAttributes(attrs)
                        .setAcceptsDelayedFocusGain(false)
                        .setWillPauseWhenDucked(false)
                        .setOnAudioFocusChangeListener(listener)
                        .build()
                    audioFocusRequestRef = req
                    runCatching { am.requestAudioFocus(req) }
                } else {
                    @Suppress("DEPRECATION")
                    runCatching {
                        am.requestAudioFocus(
                            listener,
                            AudioManager.STREAM_MUSIC,
                            AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
                        )
                    }
                }
            }

            fun abandonAudioFocusIfHeld() {
                if (!withAudio) return
                val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
                val req = audioFocusRequestRef
                val listener = legacyFocusListenerRef
                audioFocusRequestRef = null
                legacyFocusListenerRef = null
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && req != null) {
                    runCatching { am.abandonAudioFocusRequest(req) }
                } else if (listener != null) {
                    @Suppress("DEPRECATION")
                    runCatching { am.abandonAudioFocus(listener) }
                }
            }

            fun releasePlayerAndSurfaceAsync() {
                val mp = playerRef
                val surface = activeSurface
                playerRef = null
                activeSurface = null
                isVideoReady = false
                abandonAudioFocusIfHeld()
                if (mp == null && surface == null) return
                videoReleaseScope.launch {
                    try {
                        mp?.stop()
                    } catch (_: Throwable) {
                    }
                    try {
                        mp?.release()
                    } catch (_: Throwable) {
                    }
                    try {
                        surface?.release()
                    } catch (_: Throwable) {
                    }
                }
            }

            DisposableEffect(cleanUrl) {
                isDisposed = false
                onDispose {
                    isDisposed = true
                    releasePlayerAndSurfaceAsync()
                }
            }

            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    TextureView(ctx).apply {
                        var videoWidth = 0
                        var videoHeight = 0

                        fun applyCenterCrop(viewW: Int, viewH: Int) {
                            if (viewW <= 0 || viewH <= 0 || videoWidth <= 0 || videoHeight <= 0) return
                            val scaleX = viewW.toFloat() / videoWidth.toFloat()
                            val scaleY = viewH.toFloat() / videoHeight.toFloat()
                            val maxScale = maxOf(scaleX, scaleY)
                            val scaledW = videoWidth * maxScale
                            val scaledH = videoHeight * maxScale
                            val matrix = Matrix().apply {
                                setScale(scaledW / viewW.toFloat(), scaledH / viewH.toFloat(), viewW / 2f, viewH / 2f)
                            }
                            setTransform(matrix)
                        }

                        surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                            override fun onSurfaceTextureAvailable(st: SurfaceTexture, w: Int, h: Int) {
                                if (isDisposed) return
                                try {
                                    releasePlayerAndSurfaceAsync()
                                    val mp = MediaPlayer()
                                    playerRef = mp
                                    val surface = Surface(st)
                                    activeSurface = surface
                                    mp.setSurface(surface)
                                    mp.isLooping = !withAudio
                                    if (withAudio) {
                                        val audioAttrs = resolveEntryAudioAttributes(ctx)
                                        mp.setAudioAttributes(audioAttrs)
                                        requestAudioFocusIfNeeded(ctx, audioAttrs)
                                    }
                                    if (cleanUrl.startsWith("/")) {
                                        mp.setDataSource(cleanUrl)
                                    } else {
                                        mp.setDataSource(ctx, Uri.parse(cleanUrl))
                                    }
                                    mp.setOnVideoSizeChangedListener { _, vw, vh ->
                                        if (isDisposed) return@setOnVideoSizeChangedListener
                                        videoWidth = vw
                                        videoHeight = vh
                                        applyCenterCrop(width, height)
                                    }
                                    mp.setOnPreparedListener { readyMp ->
                                        if (isDisposed || playerRef !== readyMp) {
                                            videoReleaseScope.launch {
                                                try { readyMp.stop() } catch (_: Throwable) {}
                                                try { readyMp.release() } catch (_: Throwable) {}
                                            }
                                            return@setOnPreparedListener
                                        }
                                        if (!withAudio) {
                                            readyMp.setVolume(0f, 0f)
                                            runCatching {
                                                readyMp.trackInfo.forEachIndexed { idx, info ->
                                                    if (info.trackType == MediaPlayer.TrackInfo.MEDIA_TRACK_TYPE_AUDIO) {
                                                        readyMp.deselectTrack(idx)
                                                    }
                                                }
                                            }
                                        } else {
                                            readyMp.setVolume(1f, 1f)
                                        }
                                        videoWidth = readyMp.videoWidth
                                        videoHeight = readyMp.videoHeight
                                        applyCenterCrop(width, height)
                                        isVideoReady = true
                                        readyMp.start()
                                    }
                                    mp.setOnCompletionListener {
                                        isVideoReady = false
                                        abandonAudioFocusIfHeld()
                                        if (!isDisposed) onFinished?.invoke()
                                    }
                                    mp.setOnErrorListener { _, what, extra ->
                                        isVideoReady = false
                                        abandonAudioFocusIfHeld()
                                        if (!isDisposed) onError?.invoke("MediaPlayer error what=$what extra=$extra")
                                        true
                                    }
                                    mp.prepareAsync()
                                } catch (e: Throwable) {
                                    isVideoReady = false
                                    if (!isDisposed) onError?.invoke(e.message ?: "Video setup failed")
                                }
                            }

                            override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, w: Int, h: Int) {
                                applyCenterCrop(w, h)
                            }

                            override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                                isDisposed = true
                                releasePlayerAndSurfaceAsync()
                                return true
                            }

                            override fun onSurfaceTextureUpdated(st: SurfaceTexture) = Unit
                        }
                    }
                }
            )
        }
    }
}

@Composable
private fun VideoWallpaperThumbPreview(
    videoUrl: String,
    modifier: Modifier = Modifier
) {
    val cleanUrl = videoUrl.trim()
    var thumbBitmap by remember(cleanUrl) {
        mutableStateOf(videoWallpaperThumbCache[cleanUrl])
    }

    LaunchedEffect(cleanUrl) {
        if (thumbBitmap == null && cleanUrl.isNotEmpty()) {
            val loaded = withContext(Dispatchers.IO) {
                var retriever: MediaMetadataRetriever? = null
                try {
                    retriever = MediaMetadataRetriever()
                    retriever.setDataSource(cleanUrl, emptyMap())
                    retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                        ?.asImageBitmap()
                } catch (_: Throwable) {
                    null
                } finally {
                    try {
                        retriever?.release()
                    } catch (_: Throwable) {
                    }
                }
            }
            if (loaded != null) {
                videoWallpaperThumbCache[cleanUrl] = loaded
                thumbBitmap = loaded
            }
        }
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        val readyThumb = thumbBitmap
        if (readyThumb != null) {
            Image(
                bitmap = readyThumb,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF1E1B4B), Color(0xFF581C87), Color(0xFF0F172A))
                        )
                    )
            )
        }

        Box(
            modifier = Modifier
                .size(38.dp)
                .background(Color.Black.copy(alpha = 0.55f), CircleShape)
                .border(1.dp, Color.White.copy(alpha = 0.65f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = "Video Wallpaper",
                tint = Color.White,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun WallpaperOptionCard(
    title: String,
    isSelected: Boolean,
    isVideo: Boolean = false,
    badgeLabel: String? = null,
    priceDiamonds: Int = 0,
    onClick: () -> Unit,
    previewContent: @Composable () -> Unit
) {
    val colors = AuraTheme.colors
    val borderBrush = if (isSelected) {
        AuraHorizontalBrush
    } else {
        Brush.linearGradient(listOf(colors.cardBorder, colors.cardBorder))
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.78f)
            .clip(RoundedCornerShape(16.dp))
            .border(
                width = if (isSelected) 2.5.dp else 1.dp,
                brush = borderBrush,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
    ) {
        previewContent()

        if (isVideo || badgeLabel != null || priceDiamonds > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
                    .background(Color.Black.copy(alpha = 0.68f), RoundedCornerShape(50))
                    .border(0.8.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(50))
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = badgeLabel ?: "VIDEO",
                        color = if (badgeLabel == null) Color.White else SeatGoldSofa,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    if (priceDiamonds > 0) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Rounded.MonetizationOn,
                            contentDescription = null,
                            tint = Color(0xFFF59E0B),
                            modifier = Modifier.size(10.dp)
                        )
                        Text(
                            text = priceDiamonds.toString(),
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f))
                    )
                )
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (isSelected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .size(24.dp)
                    .background(AuraPrimaryBrush, CircleShape)
                    .border(1.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Selected",
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}
