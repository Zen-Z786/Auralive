package com.auralive.app.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.auralive.app.audio.LocalSong
import com.auralive.app.data.DummyData
import com.auralive.app.data.ProfileStoreData
import com.auralive.app.room.RoomChatMessage
import com.auralive.app.room.RoomController
import com.auralive.app.room.RoomParticipant
import com.auralive.app.room.RoomRole
import com.auralive.app.room.RoomSeat
import com.auralive.app.room.RoomSessionState
import com.auralive.app.ui.components.AuraBackground
import com.auralive.app.ui.components.GlassCard
import com.auralive.app.ui.components.GradientRingAvatar
import com.auralive.app.ui.theme.AuraHorizontalBrush
import com.auralive.app.ui.theme.AuraPink
import com.auralive.app.ui.theme.AuraPrimaryBrush
import com.auralive.app.ui.theme.AuraPurple
import com.auralive.app.ui.theme.AuraTheme

@Composable
fun RoomScreen(
    session: RoomSessionState,
    isSpeakerOn: Boolean,
    activeSpeakers: Set<String>,
    myEquippedFrameId: String? = null,
    currentSong: LocalSong?,
    isMusicPlaying: Boolean,
    musicVolume: Float,
    onSeatClick: (RoomSeat) -> Unit,
    onAudienceClick: (RoomParticipant) -> Unit,
    onToggleMic: () -> Unit,
    onToggleSpeaker: () -> Unit,
    onSendChat: (String) -> Unit,
    onOpenGift: () -> Unit,
    onOpenMusic: () -> Unit,
    onToggleMusicPlayPause: () -> Unit,
    onNextMusic: () -> Unit,
    onStopMusic: () -> Unit,
    onMusicVolumeChange: (Float) -> Unit,
    onOpenSettings: () -> Unit,
    onMinimizeRoom: () -> Unit,
    onLeaveRoom: () -> Unit
) {
    val colors = AuraTheme.colors
    val context = LocalContext.current
    val chatListState = rememberLazyListState()
    var showChatInput by remember { mutableStateOf(false) }
    var chatInput by remember { mutableStateOf("") }

    BackHandler {
        onMinimizeRoom()
    }

    val room = session.room
    val myParticipant = session.findParticipant(RoomController.LOCAL_USER_ID)
    val isMyMicOn = myParticipant?.isMicOn == true && !myParticipant.isMutedByMod
    val headerGradient = DummyData.roomCardGradients[room.gradientIndex.mod(DummyData.roomCardGradients.size)]

    LaunchedEffect(session.messages.size) {
        if (session.messages.isNotEmpty()) {
            chatListState.animateScrollToItem(session.messages.lastIndex)
        }
    }

    fun shareRoom() {
        val shareText = "Aura Live par mere saath join karo! Room: ${room.name} (UID: ${room.uid})"
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        context.startActivity(Intent.createChooser(intent, "Room Share Karo"))
    }

    AuraBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            // Top Gradient Header Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.horizontalGradient(headerGradient))
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = room.emoji,
                                fontSize = 18.sp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = room.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.onGradient,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "UID: ${room.uid}",
                                color = colors.onGradient.copy(alpha = 0.92f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .background(Color(0x36000000), RoundedCornerShape(50))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                            Row(
                                modifier = Modifier
                                    .background(Color(0x36000000), RoundedCornerShape(50))
                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Headphones,
                                    contentDescription = null,
                                    tint = colors.onGradient,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "${session.totalPeopleCount} andar",
                                    color = colors.onGradient,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (room.hasPassword) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = "Locked",
                                    tint = colors.onGradient,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IconButton(
                            onClick = onMinimizeRoom,
                            modifier = Modifier
                                .size(36.dp)
                                .background(Color(0x38000000), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PictureInPictureAlt,
                                contentDescription = "Minimize Room",
                                tint = colors.onGradient,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = { shareRoom() },
                            modifier = Modifier
                                .size(36.dp)
                                .background(Color(0x38000000), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = "Share Room",
                                tint = colors.onGradient,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = onLeaveRoom,
                            modifier = Modifier
                                .size(36.dp)
                                .background(Color(0x38000000), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Band Karein",
                                tint = colors.onGradient,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Middle Scrollable Stage: Seats + Audience + Room Chat
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 8 or 12 Circular Mic Seats
                GlassCard(
                    cornerRadius = 22.dp,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 14.dp)
                ) {
                    val rows = session.seats.chunked(4)
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        rows.forEach { rowSeats ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                rowSeats.forEach { seat ->
                                    val isSpeaking = seat.occupant != null &&
                                        seat.occupant.isMicOn &&
                                        !seat.occupant.isMutedByMod &&
                                        activeSpeakers.contains(seat.occupant.userId)
                                    val frameItem = if (seat.occupant?.userId == RoomController.LOCAL_USER_ID && myEquippedFrameId != null) {
                                        ProfileStoreData.frameItemById(myEquippedFrameId)
                                    } else {
                                        null
                                    }
                                    val frameColors = frameItem?.colorHexList?.map { Color(it) }
                                    RoomMicSeatItem(
                                        seat = seat,
                                        isSpeaking = isSpeaking,
                                        frameColors = frameColors,
                                        frameDrawableRes = frameItem?.frameDrawableRes,
                                        onClick = { onSeatClick(seat) }
                                    )
                                }
                            }
                        }
                    }
                }

                // Audience Strip
                GlassCard(
                    cornerRadius = 18.dp,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = "Audience (${session.audience.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    if (session.audience.isEmpty()) {
                        Text(
                            text = "Sabhi log mic seats par baithe hain",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                    } else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(session.audience, key = { it.userId }) { listener ->
                                AudienceAvatarChip(
                                    participant = listener,
                                    onClick = { onAudienceClick(listener) }
                                )
                            }
                        }
                    }
                }

                // In-Room Chat Feed
                GlassCard(
                    cornerRadius = 18.dp,
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Text(
                        text = "Room Chat",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyColumn(
                        state = chatListState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(148.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(session.messages, key = { it.id }) { msg ->
                            RoomChatRow(message = msg)
                        }
                    }
                }
            }

            // Expandable Inline Room Chat Input
            AnimatedVisibility(visible = showChatInput) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = colors.navBarBackground,
                    border = BorderStroke(0.5.dp, colors.cardBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = chatInput,
                            onValueChange = { chatInput = it },
                            modifier = Modifier.weight(1f),
                            placeholder = {
                                Text("Room me message likho...", color = colors.textMuted)
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(
                                onSend = {
                                    if (chatInput.isNotBlank()) {
                                        onSendChat(chatInput)
                                        chatInput = ""
                                    }
                                }
                            ),
                            shape = RoundedCornerShape(20.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = colors.inputBackground,
                                unfocusedContainerColor = colors.inputBackground,
                                focusedBorderColor = colors.accentPink,
                                unfocusedBorderColor = colors.cardBorder,
                                focusedTextColor = colors.textPrimary,
                                unfocusedTextColor = colors.textPrimary
                            )
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(AuraPrimaryBrush)
                                .clickable {
                                    if (chatInput.isNotBlank()) {
                                        onSendChat(chatInput)
                                        chatInput = ""
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Send",
                                tint = colors.onGradient,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }

            // Mini Music Player Bar (shown when a song is selected)
            if (currentSong != null) {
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
                                    text = currentSong.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = currentSong.artist,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = onToggleMusicPlayPause,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = if (isMusicPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = "Play Pause",
                                    tint = colors.accentPink
                                )
                            }
                            IconButton(
                                onClick = onNextMusic,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SkipNext,
                                    contentDescription = "Agla Gaana",
                                    tint = colors.textPrimary
                                )
                            }
                            IconButton(
                                onClick = onStopMusic,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Music Band Karo",
                                    tint = colors.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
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

            // Bottom Room Action Bar (Mic, Speaker, Chat, Gift, Music, Setting, Leave)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = colors.navBarBackground,
                shadowElevation = if (colors.isDark) 0.dp else 8.dp,
                border = BorderStroke(0.5.dp, colors.cardBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RoomControlIconButton(
                        icon = if (isMyMicOn) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                        label = if (isMyMicOn) "Mic On" else "Mic Off",
                        isActive = isMyMicOn,
                        onClick = onToggleMic
                    )
                    RoomControlIconButton(
                        icon = if (isSpeakerOn) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                        label = "Speaker",
                        isActive = isSpeakerOn,
                        onClick = onToggleSpeaker
                    )
                    RoomControlIconButton(
                        icon = Icons.Rounded.ChatBubbleOutline,
                        label = "Chat",
                        isActive = showChatInput,
                        onClick = { showChatInput = !showChatInput }
                    )
                    RoomControlIconButton(
                        icon = Icons.Rounded.CardGiftcard,
                        label = "Gift",
                        isActive = false,
                        onClick = onOpenGift
                    )
                    RoomControlIconButton(
                        icon = Icons.Rounded.MusicNote,
                        label = "Music",
                        isActive = false,
                        onClick = onOpenMusic
                    )
                    RoomControlIconButton(
                        icon = Icons.Rounded.Settings,
                        label = "Setting",
                        isActive = false,
                        onClick = onOpenSettings
                    )
                    RoomControlIconButton(
                        icon = Icons.AutoMirrored.Rounded.ExitToApp,
                        label = "Chhodo",
                        isDestructive = true,
                        onClick = onLeaveRoom
                    )
                }
            }
        }
    }
}

@Composable
private fun RoomMicSeatItem(
    seat: RoomSeat,
    isSpeaking: Boolean,
    frameColors: List<Color>? = null,
    frameDrawableRes: Int? = null,
    onClick: () -> Unit
) {
    val colors = AuraTheme.colors
    val occupant = seat.occupant

    val waveTransition = rememberInfiniteTransition(label = "seat_wave_${seat.seatNumber}")
    val pulseScale by waveTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.24f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    Column(
        modifier = Modifier
            .width(74.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(64.dp),
            contentAlignment = Alignment.Center
        ) {
            if (occupant != null) {
                if (isSpeaking) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .scale(pulseScale)
                            .border(
                                width = 2.dp,
                                brush = AuraPrimaryBrush,
                                shape = CircleShape
                            )
                            .background(AuraPink.copy(alpha = 0.14f), CircleShape)
                    )
                }

                GradientRingAvatar(
                    name = occupant.name,
                    avatarIndex = occupant.avatarIndex,
                    size = 64.dp,
                    frameColors = frameColors,
                    frameDrawableRes = frameDrawableRes
                )

                val micOn = occupant.isMicOn && !occupant.isMutedByMod
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .zIndex(2f)
                        .size(20.dp)
                        .background(
                            brush = if (micOn) AuraPrimaryBrush else Brush.linearGradient(listOf(colors.surfaceElevated, colors.surfaceElevated)),
                            shape = CircleShape
                        )
                        .border(1.5.dp, colors.background, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (micOn) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                        contentDescription = null,
                        tint = if (micOn) colors.onGradient else colors.error,
                        modifier = Modifier.size(11.dp)
                    )
                }

                if (occupant.role != RoomRole.MEMBER) {
                    Text(
                        text = if (occupant.role == RoomRole.OWNER) "HOST" else "ADM",
                        color = colors.onGradient,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .background(
                                brush = if (occupant.role == RoomRole.OWNER) AuraHorizontalBrush else Brush.linearGradient(listOf(AuraPurple, AuraPurple)),
                                shape = RoundedCornerShape(50)
                            )
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(colors.statContainerBackground)
                        .border(
                            width = 1.4.dp,
                            brush = if (seat.isLocked) {
                                Brush.linearGradient(listOf(colors.textMuted, colors.textMuted))
                            } else {
                                AuraPrimaryBrush
                            },
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (seat.isLocked) Icons.Rounded.Lock else Icons.Rounded.Add,
                        contentDescription = if (seat.isLocked) "Locked Seat" else "Empty Seat",
                        tint = if (seat.isLocked) colors.textMuted else colors.accentPink,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = occupant?.name?.split(" ")?.firstOrNull() ?: "Seat ${seat.seatNumber}",
            style = MaterialTheme.typography.labelMedium,
            color = if (occupant != null) colors.textPrimary else colors.textSecondary,
            fontWeight = if (occupant != null) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun AudienceAvatarChip(
    participant: RoomParticipant,
    onClick: () -> Unit
) {
    val colors = AuraTheme.colors
    Column(
        modifier = Modifier
            .width(56.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        GradientRingAvatar(
            name = participant.name,
            avatarIndex = participant.avatarIndex,
            size = 40.dp
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = participant.name.split(" ").firstOrNull() ?: participant.name,
            style = MaterialTheme.typography.labelMedium,
            fontSize = 10.sp,
            color = colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun RoomChatRow(message: RoomChatMessage) {
    val colors = AuraTheme.colors
    if (message.isSystem) {
        Text(
            text = message.text,
            style = MaterialTheme.typography.labelMedium,
            color = colors.accentCyan,
            modifier = Modifier
                .background(colors.statContainerBackground, RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 4.dp)
        )
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            Text(
                text = "${message.senderName}: ",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = if (message.isFromMe) colors.accentPink else colors.accentOrange
            )
            Text(
                text = message.text,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textPrimary
            )
        }
    }
}

@Composable
private fun RoomControlIconButton(
    icon: ImageVector,
    label: String,
    isActive: Boolean = false,
    isDestructive: Boolean = false,
    onClick: () -> Unit
) {
    val colors = AuraTheme.colors
    val tint = when {
        isDestructive -> colors.error
        isActive -> colors.onGradient
        else -> colors.textPrimary
    }

    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(
                    brush = if (isActive) {
                        AuraPrimaryBrush
                    } else {
                        Brush.linearGradient(
                            listOf(colors.statContainerBackground, colors.statContainerBackground)
                        )
                    }
                )
                .border(
                    width = 1.dp,
                    color = if (isDestructive) colors.error.copy(alpha = 0.45f) else colors.cardBorder,
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (isDestructive) colors.error else colors.textSecondary,
            maxLines = 1
        )
    }
}
