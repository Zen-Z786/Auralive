package com.auralive.app.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Mood
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import com.auralive.app.data.appStr
import com.auralive.app.data.runtimeStr
import com.auralive.app.ui.components.AuraBackground
import com.auralive.app.ui.components.GradientRingAvatar
import com.auralive.app.ui.theme.AuraOnlineGreen
import com.auralive.app.ui.theme.AuraPrimaryBrush
import com.auralive.app.ui.theme.AuraPurple
import com.auralive.app.ui.theme.AuraTheme

private val QuickEmojis = listOf("😊", "😂", "❤️", "🔥", "🎙️", "🎵", "🙌", "✨")

@Composable
fun ChatScreen(
    thread: ChatThread,
    equippedBubbleColors: List<Color>? = null,
    onBack: () -> Unit,
    onSendMessage: (String) -> Unit
) {
    val colors = AuraTheme.colors
    val context = LocalContext.current
    val listState = rememberLazyListState()
    var messageText by remember { mutableStateOf("") }
    var showEmojiTray by remember { mutableStateOf(false) }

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

    fun showCallToast() {
        Toast.makeText(
            context,
            runtimeStr("Voice & video calls coming soon", "कॉल सुविधा जल्द आ रही है"),
            Toast.LENGTH_SHORT
        ).show()
    }

    AuraBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            // Chat Top Bar
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = colors.navBarBackground,
                shadowElevation = if (colors.isDark) 0.dp else 4.dp,
                border = BorderStroke(0.5.dp, colors.cardBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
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

                    Spacer(modifier = Modifier.width(4.dp))

                    GradientRingAvatar(
                        name = thread.userName,
                        avatarIndex = thread.avatarIndex,
                        size = 44.dp,
                        showOnlineDot = thread.isOnline
                    )

                    Spacer(modifier = Modifier.width(10.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = thread.userName,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (thread.isOnline) {
                                appStr("Online", "ऑनलाइन")
                            } else {
                                appStr("Last seen ${thread.lastTimeLabel}", "अंतिम बार ${thread.lastTimeLabel}")
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (thread.isOnline) AuraOnlineGreen else colors.textSecondary
                        )
                    }

                    IconButton(
                        onClick = { showCallToast() },
                        modifier = Modifier
                            .size(38.dp)
                            .background(colors.statContainerBackground, CircleShape)
                            .border(1.dp, colors.cardBorder, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Call,
                            contentDescription = "Voice Call",
                            tint = colors.accentPink,
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    IconButton(
                        onClick = { showCallToast() },
                        modifier = Modifier
                            .size(38.dp)
                            .background(colors.statContainerBackground, CircleShape)
                            .border(1.dp, colors.cardBorder, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Videocam,
                            contentDescription = "Video Call",
                            tint = colors.accentPurple,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Message Bubbles List
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(thread.messages, key = { it.id }) { msg ->
                    ChatMessageBubble(
                        message = msg,
                        equippedBubbleColors = equippedBubbleColors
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

@Composable
private fun ChatMessageBubble(
    message: ChatMessage,
    equippedBubbleColors: List<Color>? = null
) {
    val colors = AuraTheme.colors
    val bubbleShape = if (message.isFromMe) {
        RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 4.dp)
    } else {
        RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 4.dp, bottomEnd = 18.dp)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (message.isFromMe) Alignment.End else Alignment.Start
    ) {
        if (message.isFromMe) {
            val myBrush = if (!equippedBubbleColors.isNullOrEmpty()) {
                Brush.linearGradient(equippedBubbleColors)
            } else {
                AuraPrimaryBrush
            }
            Box(
                modifier = Modifier
                    .widthIn(max = 280.dp)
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
        } else {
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
                    .widthIn(max = 280.dp)
                    .then(shadowMod)
                    .border(1.dp, colors.cardBorder, bubbleShape),
                shape = bubbleShape,
                color = if (colors.isDark) colors.surfaceElevated else colors.cardBackground
            ) {
                Text(
                    text = message.text,
                    color = colors.textPrimary,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(3.dp))

        Text(
            text = message.timestampLabel,
            style = MaterialTheme.typography.labelMedium,
            color = colors.textMuted,
            fontSize = 11.sp,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
    }
}
