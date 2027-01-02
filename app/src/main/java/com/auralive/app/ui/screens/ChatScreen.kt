package com.auralive.app.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Mood
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.auralive.app.data.ChatMessage
import com.auralive.app.data.ChatThread
import com.auralive.app.data.ProfileStoreData
import com.auralive.app.data.UserProfile
import com.auralive.app.data.appStr
import com.auralive.app.data.runtimeStr
import com.auralive.app.ui.components.AuraBackground
import com.auralive.app.ui.components.ChatBubbleBackgroundLayer
import com.auralive.app.ui.components.GradientRingAvatar
import com.auralive.app.ui.theme.AuraOnlineGreen
import com.auralive.app.ui.theme.AuraPrimaryBrush
import com.auralive.app.ui.theme.AuraPurple
import com.auralive.app.ui.theme.AuraTheme

private val QuickEmojis = listOf("😊", "😂", "❤️", "🔥", "🎙️", "🎵", "🙌", "✨")

@Composable
fun ChatScreen(
    thread: ChatThread,
    myProfile: UserProfile,
    partnerFrameId: String? = thread.equippedFrameId,
    partnerBubbleId: String? = thread.equippedBubbleId,
    partnerUidLabel: String = thread.uid,
    partnerVipLevel: Int = 0,
    isPartnerBlocked: Boolean = false,
    onUnblockPartner: () -> Unit = {},
    onReportMessage: (ChatMessage) -> Unit = {},
    onOpenPartnerProfile: () -> Unit = {},
    onBack: () -> Unit,
    onSendMessage: (String) -> Unit
) {
    val colors = AuraTheme.colors
    val context = LocalContext.current
    val listState = rememberLazyListState()
    var messageText by remember { mutableStateOf("") }
    var showEmojiTray by remember { mutableStateOf(false) }

    val partnerFrameAsset = remember(partnerFrameId, ProfileStoreData.catalogRevision) {
        ProfileStoreData.frameAssetForId(partnerFrameId)
    }
    val myFrameAsset = remember(myProfile.equippedFrameId, ProfileStoreData.catalogRevision) {
        ProfileStoreData.frameAssetForId(myProfile.equippedFrameId)
    }

    LaunchedEffect(thread.messages.size) {
        if (thread.messages.isNotEmpty()) {
            listState.animateScrollToItem(thread.messages.lastIndex)
        }
    }

    fun sendCurrentMessage() {
        val trimmed = messageText.trim()
        if (trimmed.isNotEmpty()) {
            onSendMessage(trimmed)
            messageText = ""
            showEmojiTray = false
        }
    }

    AuraBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            // Private Chat Top Header with Partner's DP + Equipped Frame
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = colors.navBarBackground,
                shadowElevation = if (colors.isDark) 0.dp else 4.dp,
                border = BorderStroke(0.6.dp, colors.cardBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = colors.textPrimary
                        )
                    }

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onOpenPartnerProfile)
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GradientRingAvatar(
                            name = thread.userName,
                            avatarIndex = thread.avatarIndex,
                            avatarUrl = thread.avatarUrl,
                            frameAssetName = partnerFrameAsset,
                            size = 48.dp,
                            showOnlineDot = thread.isOnline
                        )

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = thread.userName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (partnerVipLevel > 0) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = Color(0xFF451A03),
                                        border = BorderStroke(0.8.dp, Color(0xFFFACC15))
                                    ) {
                                        Text(
                                            text = "VIP$partnerVipLevel",
                                            color = Color(0xFFFDE047),
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = if (thread.isOnline) {
                                        appStr("Online", "ऑनलाइन")
                                    } else {
                                        thread.lastTimeLabel
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (thread.isOnline) AuraOnlineGreen else colors.textSecondary
                                )
                                if (partnerUidLabel.isNotBlank()) {
                                    Text(
                                        text = "• UID $partnerUidLabel",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textMuted
                                    )
                                }
                            }
                        }

                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Profile",
                            tint = colors.textMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Messages List with Avatars, Frames & Auto 9-Slice Chat Bubbles
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(thread.messages, key = { it.id }) { msg ->
                    ChatMessageBubble(
                        message = msg,
                        myProfile = myProfile,
                        myFrameAsset = myFrameAsset,
                        partnerName = thread.userName,
                        partnerAvatarIndex = thread.avatarIndex,
                        partnerAvatarUrl = thread.avatarUrl,
                        partnerFrameAsset = partnerFrameAsset,
                        partnerBubbleId = partnerBubbleId,
                        onOpenPartnerProfile = onOpenPartnerProfile,
                        onLongPress = {
                            if (!msg.isFromMe) {
                                onReportMessage(msg)
                            }
                        }
                    )
                }
            }

            // Quick Emoji Picker Tray
            AnimatedVisibility(visible = showEmojiTray) {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.surface)
                        .border(0.5.dp, colors.cardBorder)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(QuickEmojis) { emoji ->
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { messageText += emoji },
                            shape = RoundedCornerShape(12.dp),
                            color = colors.statContainerBackground
                        ) {
                            Text(
                                text = emoji,
                                fontSize = 22.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            // Bottom Message Composer
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = colors.navBarBackground,
                shadowElevation = if (colors.isDark) 0.dp else 6.dp,
                border = BorderStroke(0.5.dp, colors.cardBorder)
            ) {
                if (isPartnerBlocked) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Block,
                                contentDescription = null,
                                tint = colors.error,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = appStr(
                                    "You have blocked this user",
                                    "आपने इस यूज़र को ब्लॉक कर रखा है"
                                ),
                                color = colors.textSecondary,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        TextButton(onClick = onUnblockPartner) {
                            Text(
                                text = appStr("Unblock", "अनब्लॉक"),
                                color = colors.accentPink,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { showEmojiTray = !showEmojiTray },
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Mood,
                                contentDescription = "Emoji",
                                tint = if (showEmojiTray) colors.accentPink else colors.textSecondary
                            )
                        }

                        IconButton(
                            onClick = {
                                Toast
                                    .makeText(
                                        context,
                                        runtimeStr("Photo sharing coming soon", "फोटो शेयरिंग जल्द आ रही है"),
                                        Toast.LENGTH_SHORT
                                    )
                                    .show()
                            },
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Image,
                                contentDescription = appStr("Photo", "फोटो"),
                                tint = colors.textSecondary
                            )
                        }

                        OutlinedTextField(
                            value = messageText,
                            onValueChange = { messageText = it },
                            modifier = Modifier.weight(1f),
                            placeholder = {
                                Text(
                                    text = appStr("Type a message...", "मैसेज लिखें..."),
                                    color = colors.textMuted
                                )
                            },
                            maxLines = 4,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = { sendCurrentMessage() }),
                            shape = RoundedCornerShape(22.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = colors.inputBackground,
                                unfocusedContainerColor = colors.inputBackground,
                                focusedBorderColor = colors.accentPink,
                                unfocusedBorderColor = colors.cardBorder,
                                focusedTextColor = colors.textPrimary,
                                unfocusedTextColor = colors.textPrimary,
                                cursorColor = colors.accentOrange
                            )
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(AuraPrimaryBrush)
                                .clickable { sendCurrentMessage() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Send",
                                tint = colors.onGradient,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChatMessageBubble(
    message: ChatMessage,
    myProfile: UserProfile,
    myFrameAsset: String?,
    partnerName: String,
    partnerAvatarIndex: Int,
    partnerAvatarUrl: String,
    partnerFrameAsset: String?,
    partnerBubbleId: String?,
    onOpenPartnerProfile: () -> Unit,
    onLongPress: () -> Unit = {}
) {
    val colors = AuraTheme.colors
    val effectiveBubbleId = if (message.isFromMe) {
        message.bubbleId ?: myProfile.equippedBubbleId
    } else {
        message.bubbleId ?: partnerBubbleId
    }
    val bubbleItem = remember(effectiveBubbleId, ProfileStoreData.catalogRevision) {
        ProfileStoreData.shopItemById(effectiveBubbleId)
    }
    val bubbleColors = bubbleItem?.colorHexList?.map { Color(it) }
    val bubbleAsset = bubbleItem?.frameAssetName?.trim().orEmpty()
    val hasRemoteBubble = bubbleAsset.startsWith("http://", true) || bubbleAsset.startsWith("https://", true)

    val bubbleShape = if (message.isFromMe) {
        RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 4.dp)
    } else {
        RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 4.dp, bottomEnd = 18.dp)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isFromMe) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Bottom
    ) {
        if (!message.isFromMe) {
            GradientRingAvatar(
                name = partnerName,
                avatarIndex = partnerAvatarIndex,
                avatarUrl = partnerAvatarUrl,
                frameAssetName = partnerFrameAsset,
                size = 36.dp,
                onClick = onOpenPartnerProfile
            )
            Spacer(modifier = Modifier.width(8.dp))
        }

        Column(
            horizontalAlignment = if (message.isFromMe) Alignment.End else Alignment.Start,
            modifier = Modifier
                .weight(1f, fill = false)
                .then(
                    if (!message.isFromMe) {
                        Modifier.combinedClickable(
                            onClick = {},
                            onLongClick = onLongPress
                        )
                    } else {
                        Modifier
                    }
                )
        ) {
            when {
                hasRemoteBubble -> {
                    Box(
                        modifier = Modifier.widthIn(min = 76.dp, max = 264.dp)
                    ) {
                        ChatBubbleBackgroundLayer(
                            bubbleAsset = bubbleAsset,
                            mirrorHorizontal = message.isFromMe,
                            modifier = Modifier.matchParentSize()
                        )
                        Text(
                            text = message.text,
                            color = Color.White,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 11.dp)
                        )
                    }
                }

                message.isFromMe -> {
                    val myBrush = if (!bubbleColors.isNullOrEmpty() && bubbleColors.size >= 2) {
                        Brush.linearGradient(bubbleColors)
                    } else {
                        AuraPrimaryBrush
                    }
                    Box(
                        modifier = Modifier
                            .widthIn(max = 264.dp)
                            .clip(bubbleShape)
                            .background(myBrush)
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = message.text,
                            color = colors.onGradient,
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }

                else -> {
                    val borderBrush = if (!bubbleColors.isNullOrEmpty() && bubbleColors.size >= 2) {
                        Brush.horizontalGradient(bubbleColors)
                    } else {
                        null
                    }
                    val shadowMod = if (colors.isDark) {
                        Modifier
                    } else {
                        Modifier.shadow(
                            elevation = 3.dp,
                            shape = bubbleShape,
                            ambientColor = AuraPurple.copy(alpha = 0.10f),
                            spotColor = AuraPurple.copy(alpha = 0.12f)
                        )
                    }
                    Surface(
                        modifier = Modifier
                            .widthIn(max = 264.dp)
                            .then(shadowMod)
                            .then(
                                if (borderBrush != null) {
                                    Modifier.border(1.dp, borderBrush, bubbleShape)
                                } else {
                                    Modifier.border(1.dp, colors.cardBorder, bubbleShape)
                                }
                            ),
                        shape = bubbleShape,
                        color = if (colors.isDark) colors.surfaceElevated else colors.cardBackground
                    ) {
                        Box {
                            if (bubbleColors != null && bubbleColors.size >= 2) {
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .background(
                                            Brush.horizontalGradient(bubbleColors.map { it.copy(alpha = 0.34f) })
                                        )
                                )
                            }
                            Text(
                                text = message.text,
                                color = colors.textPrimary,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }

            if (message.timestampLabel.isNotBlank()) {
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = message.timestampLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textMuted,
                    fontSize = 10.sp,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }

        if (message.isFromMe) {
            Spacer(modifier = Modifier.width(8.dp))
            GradientRingAvatar(
                name = myProfile.name.ifBlank { "You" },
                avatarIndex = myProfile.avatarIndex,
                avatarUrl = myProfile.avatarUrl,
                frameAssetName = myFrameAsset,
                size = 36.dp
            )
        }
    }
}
