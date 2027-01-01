package com.auralive.app.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.auralive.app.data.ChatThread
import com.auralive.app.data.OfficialMessageRecord
import com.auralive.app.data.ProfileStoreData
import com.auralive.app.data.appStr
import com.auralive.app.ui.components.AuraBackground
import com.auralive.app.ui.components.AuraBottomNavBar
import com.auralive.app.ui.components.AuraGradientButton
import com.auralive.app.ui.components.BottomNavTab
import com.auralive.app.ui.components.GradientRingAvatar
import com.auralive.app.ui.theme.AuraGradientColors
import com.auralive.app.ui.theme.AuraPink
import com.auralive.app.ui.theme.AuraPrimaryBrush
import com.auralive.app.ui.theme.AuraPurple
import com.auralive.app.ui.theme.AuraTheme

@Composable
fun MessagesScreen(
    threads: List<ChatThread>,
    listState: LazyListState,
    unreadMessagesCount: Int,
    officialMessages: List<OfficialMessageRecord> = emptyList(),
    officialUnreadCount: Int = 0,
    onOpenOfficialMessages: () -> Unit = {},
    onChatClick: (ChatThread) -> Unit,
    onDeleteChat: (String) -> Unit,
    onHomeClick: () -> Unit,
    onDiscoverClick: () -> Unit,
    onProfileClick: () -> Unit
) {
    val colors = AuraTheme.colors
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var threadPendingDelete by remember { mutableStateOf<ChatThread?>(null) }

    val query = searchQuery.trim().lowercase()
    val showOfficialRow = remember(query, officialMessages) {
        if (query.isEmpty()) {
            true
        } else {
            "aura live official".contains(query) ||
                officialMessages.any {
                    it.title.lowercase().contains(query) || it.message.lowercase().contains(query)
                }
        }
    }
    val filteredThreads = remember(threads, query) {
        if (query.isEmpty()) {
            threads
        } else {
            threads.filter { thread ->
                thread.userName.lowercase().contains(query) ||
                    thread.uid.lowercase().contains(query) ||
                    thread.messages.lastOrNull()?.text?.lowercase()?.contains(query) == true
            }
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        bottomBar = {
            AuraBottomNavBar(
                selectedTab = BottomNavTab.MESSAGES,
                unreadMessagesCount = unreadMessagesCount,
                onHomeClick = onHomeClick,
                onDiscoverClick = onDiscoverClick,
                onMessagesClick = {},
                onProfileClick = onProfileClick
            )
        }
    ) { innerPadding ->
        AuraBackground {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(bottom = innerPadding.calculateBottomPadding())
            ) {
                // Header + Search Bar
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = appStr("Messages", "संदेश"),
                            style = MaterialTheme.typography.headlineMedium.merge(
                                TextStyle(brush = Brush.horizontalGradient(AuraGradientColors))
                            )
                        )
                        if (threads.isNotEmpty()) {
                            Text(
                                text = appStr("Long press to delete", "हटाने के लिए दबाए रखें"),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textMuted
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = {
                            Text(
                                text = appStr("Search chats or friends", "चैट या दोस्त खोजें"),
                                color = colors.textMuted
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = colors.accentPink
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Clear Search",
                                        tint = colors.textSecondary
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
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
                }

                if (!showOfficialRow && filteredThreads.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = appStr("No chats found", "कोई चैट नहीं मिली"),
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.textSecondary
                        )
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 4.dp,
                            bottom = 24.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (showOfficialRow) {
                            item(key = "aura_live_official") {
                                OfficialInboxThreadCard(
                                    latestMessage = officialMessages.lastOrNull(),
                                    unreadCount = officialUnreadCount,
                                    onClick = onOpenOfficialMessages
                                )
                            }
                        }
                        items(filteredThreads, key = { it.userId }) { thread ->
                            ChatThreadCard(
                                thread = thread,
                                onClick = { onChatClick(thread) },
                                onLongClick = { threadPendingDelete = thread }
                            )
                        }
                    }
                }
            }
        }
    }

    val pending = threadPendingDelete
    if (pending != null) {
        AlertDialog(
            onDismissRequest = { threadPendingDelete = null },
            containerColor = colors.surface,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            icon = {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    tint = colors.error
                )
            },
            title = {
                Text(
                    text = appStr("Delete Chat", "चैट हटाएं"),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    appStr(
                        "Are you sure you want to delete your chat with ${pending.userName}?",
                        "क्या आप ${pending.userName} के साथ चैट हटाना चाहते हैं?"
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteChat(pending.userId)
                        threadPendingDelete = null
                    }
                ) {
                    Text(
                        text = appStr("Delete", "हटाएं"),
                        color = colors.error,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { threadPendingDelete = null }) {
                    Text(
                        text = appStr("Cancel", "रद्द करें"),
                        color = colors.textSecondary
                    )
                }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChatThreadCard(
    thread: ChatThread,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val colors = AuraTheme.colors
    val shape = RoundedCornerShape(18.dp)
    val lastMessage = thread.lastMessageText.ifBlank {
        thread.messages.lastOrNull()?.text ?: "Say hi to ${thread.userName}!"
    }

    val borderBrush = if (colors.isDark) {
        Brush.linearGradient(
            listOf(
                AuraPurple.copy(alpha = 0.42f),
                AuraPink.copy(alpha = 0.35f)
            )
        )
    } else {
        SolidColor(colors.cardBorder)
    }

    val shadowMod = if (colors.cardShadowElevation > 0.dp) {
        Modifier.shadow(
            elevation = 5.dp,
            shape = shape,
            ambientColor = AuraPurple.copy(alpha = 0.12f),
            spotColor = AuraPurple.copy(alpha = 0.14f)
        )
    } else {
        Modifier
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .then(shadowMod)
            .clip(shape)
            .border(1.dp, borderBrush, shape)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            ),
        shape = shape,
        color = colors.cardBackground
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GradientRingAvatar(
                name = thread.userName,
                avatarIndex = thread.avatarIndex,
                avatarUrl = thread.avatarUrl,
                frameAssetName = ProfileStoreData.frameAssetForId(thread.equippedFrameId),
                size = 54.dp,
                showOnlineDot = thread.isOnline
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = thread.userName,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = lastMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (thread.unreadCount > 0) colors.textPrimary else colors.textSecondary,
                    fontWeight = if (thread.unreadCount > 0) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = thread.lastTimeLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (thread.unreadCount > 0) colors.accentPink else colors.textMuted
                )
                if (thread.unreadCount > 0) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .background(AuraPrimaryBrush, RoundedCornerShape(50))
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = thread.unreadCount.toString(),
                            color = colors.onGradient,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OfficialInboxThreadCard(
    latestMessage: OfficialMessageRecord?,
    unreadCount: Int,
    onClick: () -> Unit
) {
    val colors = AuraTheme.colors
    val shape = RoundedCornerShape(18.dp)
    val goldAccent = Color(0xFFFACC15)
    val previewText = latestMessage?.title?.ifBlank { latestMessage.message }
        ?: "Official messages & updates"

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .border(
                1.dp,
                Brush.linearGradient(listOf(goldAccent.copy(alpha = 0.7f), AuraPurple.copy(alpha = 0.4f))),
                shape
            )
            .clickable(onClick = onClick),
        shape = shape,
        color = colors.cardBackground
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFFFDE047), Color(0xFFD97706))
                        )
                    )
                    .border(1.5.dp, Color(0xFFFEF08A), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "A",
                    color = Color(0xFF281203),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 24.sp
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = "Aura Live Official",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Icon(
                        imageVector = Icons.Rounded.Verified,
                        contentDescription = "Official",
                        tint = goldAccent,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = previewText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (unreadCount > 0) colors.textPrimary else colors.textSecondary,
                    fontWeight = if (unreadCount > 0) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = latestMessage?.createdAt.orEmpty(),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (unreadCount > 0) Color(0xFFEF4444) else colors.textMuted,
                    maxLines = 1
                )
                if (unreadCount > 0) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .background(Color(0xFFEF4444), RoundedCornerShape(50))
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = unreadCount.toString(),
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}
