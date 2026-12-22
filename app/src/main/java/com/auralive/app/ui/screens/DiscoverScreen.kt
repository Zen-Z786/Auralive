package com.auralive.app.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.MeetingRoom
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.auralive.app.data.DiscoverCatalog
import com.auralive.app.data.DiscoverUser
import com.auralive.app.data.FamilyState
import com.auralive.app.data.LiveRoom
import com.auralive.app.data.MomentGiftItem
import com.auralive.app.data.MomentPost
import com.auralive.app.data.ProfileStoreData
import com.auralive.app.data.RankedEntry
import com.auralive.app.data.RankingOption
import com.auralive.app.data.RankingPeriod
import com.auralive.app.data.UserProfile
import com.auralive.app.room.RoomController
import com.auralive.app.ui.components.AuraBackground
import com.auralive.app.ui.components.AuraBottomNavBar
import com.auralive.app.ui.components.AuraGradientButton
import com.auralive.app.ui.components.AuraInputField
import com.auralive.app.ui.components.AuraSvgaParser
import com.auralive.app.ui.components.AvatarWithFrame
import com.auralive.app.ui.components.BottomNavTab
import com.auralive.app.ui.components.FollowToggleButton
import com.auralive.app.ui.components.GlassCard
import com.auralive.app.ui.components.SvgaStaticIcon
import com.auralive.app.ui.theme.AuraCyan
import com.auralive.app.ui.theme.AuraGradientColors
import com.auralive.app.ui.theme.AuraPink
import com.auralive.app.ui.theme.AuraPrimaryBrush
import com.auralive.app.ui.theme.AuraPurple
import com.auralive.app.ui.theme.AuraTheme
import com.auralive.app.utils.MomentImageHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiscoverScreen(
    currentProfile: UserProfile,
    moments: List<MomentPost>,
    activeRooms: List<LiveRoom> = emptyList(),
    familyState: FamilyState? = null,
    giftScoreBoosts: Map<String, Long> = emptyMap(),
    myGiftActivityScore: Long = 0L,
    followedUserIds: Set<String>,
    listState: LazyListState,
    unreadMessagesCount: Int,
    onOpenRanking: (RankingOption) -> Unit,
    onToggleFollow: (String) -> Unit,
    onOpenOwnProfile: () -> Unit,
    onOpenUserProfile: (DiscoverUser) -> Unit,
    onToggleLike: (String) -> Unit,
    onAddComment: (momentId: String, text: String) -> Unit,
    onSendGift: suspend (momentId: String, gift: MomentGiftItem) -> Boolean,
    onOpenWallet: () -> Unit,
    onShareMoment: (String) -> Unit,
    onCreateMoment: (caption: String, photoFilePath: String?) -> Unit,
    onDeleteMoment: (String) -> Unit,
    onReportMoment: (String) -> Unit,
    onHomeClick: () -> Unit,
    onMessagesClick: () -> Unit,
    onProfileClick: () -> Unit
) {
    val colors = AuraTheme.colors
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var showCreateSheet by rememberSaveable { mutableStateOf(false) }
    var activeCommentMomentId by rememberSaveable { mutableStateOf<String?>(null) }
    var activeGiftMomentId by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmDeleteMoment by remember { mutableStateOf<MomentPost?>(null) }
    var reportTargetMoment by remember { mutableStateOf<MomentPost?>(null) }
    var isRefreshing by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            DiscoverCatalog.momentGifts.forEach { gift ->
                if (!gift.svgaAssetPath.isNullOrBlank()) {
                    AuraSvgaParser.getOrLoadIconBitmap(context, gift.svgaAssetPath)
                }
            }
        }
    }

    val topEntriesByOption = remember(
        activeRooms,
        currentProfile,
        familyState,
        giftScoreBoosts,
        myGiftActivityScore
    ) {
        DiscoverCatalog.options.associate { option ->
            val board = DiscoverCatalog.computeLeaderboard(
                option = option,
                period = RankingPeriod.TODAY,
                activeRooms = activeRooms,
                currentProfile = currentProfile,
                familyState = familyState,
                giftScoreBoosts = giftScoreBoosts,
                myGiftActivityScore = myGiftActivityScore
            )
            option.id to board.entries.take(3)
        }
    }

    val commentMoment = remember(moments, activeCommentMomentId) {
        moments.firstOrNull { it.id == activeCommentMomentId }
    }
    val giftMoment = remember(moments, activeGiftMomentId) {
        moments.firstOrNull { it.id == activeGiftMomentId }
    }

    fun openAuthorProfile(authorId: String, authorName: String, authorUid: String, avatarIndex: Int) {
        if (authorId == RoomController.LOCAL_USER_ID || authorUid == currentProfile.uid) {
            onOpenOwnProfile()
        } else {
            val found = DiscoverCatalog.findUserById(authorId)
                ?: DiscoverCatalog.allUsersForLookup.firstOrNull { it.uid == authorUid }
                ?: DiscoverUser(
                    id = authorId,
                    name = authorName,
                    bio = "Aura Live Creator",
                    uid = authorUid,
                    category = "Music",
                    followersCount = 120,
                    followingCount = 35,
                    avatarIndex = avatarIndex,
                    isTrending = false,
                    isOnline = true
                )
            onOpenUserProfile(found)
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        bottomBar = {
            AuraBottomNavBar(
                selectedTab = BottomNavTab.DISCOVER,
                unreadMessagesCount = unreadMessagesCount,
                onHomeClick = onHomeClick,
                onDiscoverClick = {},
                onMessagesClick = onMessagesClick,
                onProfileClick = onProfileClick
            )
        }
    ) { innerPadding ->
        AuraBackground {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(bottom = innerPadding.calculateBottomPadding())
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Clean Header Row: Discover Title + Diamond Balance Pill
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Discover",
                                style = MaterialTheme.typography.headlineMedium.merge(
                                    TextStyle(brush = Brush.horizontalGradient(AuraGradientColors))
                                ),
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "Top Rankings & Moments",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                        }

                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable(onClick = onOpenWallet),
                            shape = RoundedCornerShape(50),
                            color = colors.cardBackground,
                            border = BorderStroke(1.dp, colors.accentCyan.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Diamond,
                                    contentDescription = "Diamonds",
                                    tint = AuraCyan,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = currentProfile.diamonds.toString(),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }

                    PullToRefreshBox(
                        isRefreshing = isRefreshing,
                        onRefresh = {
                            coroutineScope.launch {
                                isRefreshing = true
                                delay(420L)
                                isRefreshing = false
                                Toast.makeText(context, "Moments updated ✓", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    ) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 2.dp,
                                bottom = 94.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            // Top Rankings Showcase Row (Charm / Room / Wealth / Host / Family style cards with Top-3 Avatars)
                            item(key = "ranking_showcase_section") {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(bottom = 8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.EmojiEvents,
                                            contentDescription = null,
                                            tint = colors.accentGold,
                                            modifier = Modifier.size(17.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Top Rankings",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = colors.textPrimary,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }

                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        items(DiscoverCatalog.options, key = { it.id }) { option ->
                                            RankingShowcaseCard(
                                                option = option,
                                                topThree = topEntriesByOption[option.id].orEmpty(),
                                                onClick = { onOpenRanking(option) }
                                            )
                                        }
                                    }
                                }
                            }

                            item(key = "moments_section_header") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Rounded.PhotoLibrary,
                                            contentDescription = null,
                                            tint = colors.accentPink,
                                            modifier = Modifier.size(17.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Moments Feed",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = colors.textPrimary,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                    Text(
                                        text = "${moments.size} posts",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textSecondary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            if (moments.isEmpty()) {
                                item(key = "moments_empty") {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 24.dp, vertical = 42.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Box(
                                                modifier = Modifier
                                                    .size(72.dp)
                                                    .background(AuraPrimaryBrush, CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.PhotoLibrary,
                                                    contentDescription = null,
                                                    tint = colors.onGradient,
                                                    modifier = Modifier.size(34.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(16.dp))
                                            Text(
                                                text = "Abhi koi moment nahi hai, pehla moment tum daalo",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = colors.textPrimary,
                                                fontWeight = FontWeight.Bold,
                                                textAlign = TextAlign.Center
                                            )
                                            Spacer(modifier = Modifier.height(16.dp))
                                            AuraGradientButton(
                                                text = "Moment Daalo",
                                                onClick = { showCreateSheet = true },
                                                modifier = Modifier.width(210.dp)
                                            )
                                        }
                                    }
                                }
                            } else {
                                items(moments, key = { it.id }) { post ->
                                    val isMine = post.authorId == RoomController.LOCAL_USER_ID
                                    val livePost = if (isMine) {
                                        post.copy(
                                            authorName = currentProfile.name.ifBlank { post.authorName },
                                            authorAvatarIndex = currentProfile.avatarIndex,
                                            authorLevel = currentProfile.level,
                                            authorFrameId = currentProfile.equippedFrameId
                                        )
                                    } else {
                                        post
                                    }
                                    MomentCard(
                                        post = livePost,
                                        isMine = isMine,
                                        isFollowing = followedUserIds.contains(post.authorId),
                                        onAuthorClick = {
                                            openAuthorProfile(
                                                authorId = livePost.authorId,
                                                authorName = livePost.authorName,
                                                authorUid = livePost.authorUid,
                                                avatarIndex = livePost.authorAvatarIndex
                                            )
                                        },
                                        onFollowClick = { onToggleFollow(post.authorId) },
                                        onLikeClick = { onToggleLike(post.id) },
                                        onCommentClick = { activeCommentMomentId = post.id },
                                        onGiftClick = { activeGiftMomentId = post.id },
                                        onShareClick = {
                                            onShareMoment(post.id)
                                            val shareBody = buildString {
                                                append("${livePost.authorName} (UID: ${livePost.authorUid}) ka Moment Aura Live par:\n")
                                                if (livePost.caption.isNotBlank()) append("\"${livePost.caption}\"")
                                            }
                                            val intent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_TEXT, shareBody)
                                            }
                                            context.startActivity(Intent.createChooser(intent, "Moment Share Karo"))
                                        },
                                        onDeleteClick = { confirmDeleteMoment = post },
                                        onReportClick = { reportTargetMoment = post }
                                    )
                                }
                            }
                        }
                    }
                }

                // Bottom-Right Round Gradient + FAB for Posting Moment
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 18.dp, bottom = 16.dp)
                        .size(58.dp)
                        .shadow(
                            elevation = 10.dp,
                            shape = CircleShape,
                            ambientColor = AuraPink.copy(alpha = 0.45f),
                            spotColor = AuraPurple.copy(alpha = 0.45f)
                        )
                        .clip(CircleShape)
                        .background(AuraPrimaryBrush, CircleShape)
                        .clickable { showCreateSheet = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Moment Daalo",
                        tint = colors.onGradient,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
        }
    }

    // Create Moment Bottom Sheet (Gallery + Camera + Caption + Share)
    if (showCreateSheet) {
        CreateMomentSheet(
            onDismiss = { showCreateSheet = false },
            onShareMoment = { caption, photoPath ->
                onCreateMoment(caption, photoPath)
                showCreateSheet = false
                coroutineScope.launch {
                    listState.animateScrollToItem(0)
                }
            }
        )
    }

    // Comments Bottom Sheet
    if (commentMoment != null) {
        MomentCommentsSheet(
            moment = commentMoment,
            onDismiss = { activeCommentMomentId = null },
            onSendComment = { text ->
                onAddComment(commentMoment.id, text)
            }
        )
    }

    // Gift Tray Bottom Sheet
    if (giftMoment != null) {
        MomentGiftSheet(
            targetAuthorName = giftMoment.authorName,
            currentDiamonds = currentProfile.diamonds,
            onDismiss = { activeGiftMomentId = null },
            onOpenWallet = {
                activeGiftMomentId = null
                onOpenWallet()
            },
            onSendGift = { gift ->
                coroutineScope.launch {
                    val ok = onSendGift(giftMoment.id, gift)
                    if (ok) {
                        Toast.makeText(
                            context,
                            "${giftMoment.authorName} ko ${gift.emoji} ${gift.name} bheja (-${gift.diamondsCost} 💎)",
                            Toast.LENGTH_SHORT
                        ).show()
                        activeGiftMomentId = null
                    } else {
                        Toast.makeText(
                            context,
                            "Diamond kam hain, Wallet se lo",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        )
    }

    // Delete Confirmation Dialog (Own Moment)
    val delMoment = confirmDeleteMoment
    if (delMoment != null) {
        AlertDialog(
            onDismissRequest = { confirmDeleteMoment = null },
            containerColor = colors.surface,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = { Text("Moment Delete Karein?", fontWeight = FontWeight.Bold) },
            text = { Text("Kya aap pakka apna ye moment hatana chahte hain?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteMoment(delMoment.id)
                        confirmDeleteMoment = null
                        Toast.makeText(context, "Moment delete ho gaya", Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Text("Delete", color = colors.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteMoment = null }) {
                    Text("Nahi", color = colors.textSecondary)
                }
            }
        )
    }

    // Report Reason Dialog (Other User's Moment)
    val repMoment = reportTargetMoment
    if (repMoment != null) {
        val reasons = listOf(
            "Spam ya nakli post",
            "Galat ya asheel bhasha",
            "Pareshan / Harassment kar raha hai",
            "Kisi aur ki photo churaayi hai"
        )
        AlertDialog(
            onDismissRequest = { reportTargetMoment = null },
            containerColor = colors.surface,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = { Text("Moment Report Karein", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Karan chunein:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                    reasons.forEach { reason ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onReportMoment(repMoment.id)
                                    reportTargetMoment = null
                                    Toast.makeText(
                                        context,
                                        "Moment report kar diya gaya",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                            shape = RoundedCornerShape(12.dp),
                            color = colors.statContainerBackground,
                            border = BorderStroke(1.dp, colors.cardBorder)
                        ) {
                            Text(
                                text = reason,
                                color = colors.textPrimary,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { reportTargetMoment = null }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun RankingShowcaseCard(
    option: RankingOption,
    topThree: List<RankedEntry>,
    onClick: () -> Unit
) {
    val colors = AuraTheme.colors
    val shape = RoundedCornerShape(18.dp)
    val icon = rankingIconForKey(option.iconKey)
    val rankOne = topThree.getOrNull(0)
    val rankTwo = topThree.getOrNull(1)
    val rankThree = topThree.getOrNull(2)

    Surface(
        modifier = Modifier
            .width(142.dp)
            .height(104.dp)
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = Color.Transparent,
        shadowElevation = if (colors.isDark) 4.dp else 6.dp,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.linearGradient(option.gradientColors))
        ) {
            // Subtle top highlight glow
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.22f), Color.Transparent)
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = option.title,
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = option.title,
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(14.dp)
                    )
                }

                // Top-3 Mini Podium Avatars (2nd left, 1st center elevated with crown, 3rd right)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    // Subtle podium floor pill
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(22.dp)
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Black.copy(alpha = 0.10f), Color.Black.copy(alpha = 0.28f))
                                ),
                                RoundedCornerShape(10.dp)
                            )
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 4.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        // Rank #2
                        AvatarWithFrame(
                            name = rankTwo?.title ?: "2",
                            avatarIndex = rankTwo?.avatarIndex ?: 1,
                            size = 30.dp,
                            photoBorderWidth = 1.5.dp,
                            photoBorderColor = Color(0xFFE2E8F0)
                        )

                        Spacer(modifier = Modifier.width(4.dp))

                        // Rank #1 (larger + crown)
                        Box(
                            modifier = Modifier.offset(y = (-4).dp),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            AvatarWithFrame(
                                name = rankOne?.title ?: "1",
                                avatarIndex = rankOne?.avatarIndex ?: 0,
                                size = 38.dp,
                                photoBorderWidth = 2.dp,
                                photoBorderColor = Color(0xFFFACC15)
                            )
                            Text(
                                text = "👑",
                                fontSize = 10.sp,
                                modifier = Modifier.offset(y = (-7).dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(4.dp))

                        // Rank #3
                        AvatarWithFrame(
                            name = rankThree?.title ?: "3",
                            avatarIndex = rankThree?.avatarIndex ?: 2,
                            size = 30.dp,
                            photoBorderWidth = 1.5.dp,
                            photoBorderColor = Color(0xFFFB923C)
                        )
                    }
                }
            }
        }
    }
}

private fun rankingIconForKey(iconKey: String): ImageVector {
    return when (iconKey) {
        "gift" -> Icons.Rounded.CardGiftcard
        "room" -> Icons.Rounded.MeetingRoom
        "wealth" -> Icons.Rounded.EmojiEvents
        "host" -> Icons.Rounded.Mic
        "family" -> Icons.Rounded.Groups
        else -> Icons.Rounded.Star
    }
}

@Composable
private fun MomentCard(
    post: MomentPost,
    isMine: Boolean,
    isFollowing: Boolean,
    onAuthorClick: () -> Unit,
    onFollowClick: () -> Unit,
    onLikeClick: () -> Unit,
    onCommentClick: () -> Unit,
    onGiftClick: () -> Unit,
    onShareClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onReportClick: () -> Unit
) {
    val colors = AuraTheme.colors
    var menuExpanded by remember { mutableStateOf(false) }
    val frameColors = remember(post.authorFrameId) {
        if (post.authorFrameId != null) DiscoverCatalog.frameColorsForId(post.authorFrameId) else null
    }
    val frameAssetName = remember(post.authorFrameId) {
        ProfileStoreData.frameAssetForId(post.authorFrameId)
    }

    GlassCard(cornerRadius = 22.dp, contentPadding = PaddingValues(14.dp)) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Author Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AvatarWithFrame(
                    name = post.authorName,
                    avatarIndex = post.authorAvatarIndex,
                    svgaSource = frameAssetName,
                    size = 48.dp,
                    frameColors = frameColors,
                    onClick = onAuthorClick
                )

                Spacer(modifier = Modifier.width(10.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onAuthorClick)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = post.authorName,
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Row(
                            modifier = Modifier
                                .background(AuraPrimaryBrush, RoundedCornerShape(50))
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WorkspacePremium,
                                contentDescription = null,
                                tint = colors.onGradient,
                                modifier = Modifier.size(10.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = "Lv.${post.authorLevel}",
                                color = colors.onGradient,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "UID: ${post.authorUid} • ${post.timeLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (!isMine) {
                    FollowToggleButton(
                        isFollowing = isFollowing,
                        onClick = onFollowClick
                    )
                }

                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "Options",
                            tint = colors.textSecondary
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = colors.surface
                    ) {
                        if (isMine) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        "Delete",
                                        color = colors.error,
                                        fontWeight = FontWeight.Bold
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = null,
                                        tint = colors.error
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onDeleteClick()
                                }
                            )
                        } else {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        "Report",
                                        color = colors.error,
                                        fontWeight = FontWeight.Bold
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Flag,
                                        contentDescription = null,
                                        tint = colors.error
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onReportClick()
                                }
                            )
                        }
                    }
                }
            }

            // Big Photo (Real picked/camera file or demo preset visual)
            if (!post.photoFilePath.isNullOrBlank() || post.photoPresetIndex >= 0) {
                Spacer(modifier = Modifier.height(12.dp))
                MomentPhotoView(
                    photoFilePath = post.photoFilePath,
                    presetIndex = post.photoPresetIndex.coerceAtLeast(0),
                    authorName = post.authorName
                )
            }

            if (post.caption.isNotBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = post.caption,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.textPrimary,
                    lineHeight = 22.sp
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = colors.cardBorder, thickness = 0.8.dp)
            Spacer(modifier = Modifier.height(6.dp))

            // Action Bar: Like, Comment, Gift, Share
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MomentActionButton(
                    icon = if (post.isLikedByMe) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    countText = post.likesCount.toString(),
                    tint = if (post.isLikedByMe) colors.error else colors.textSecondary,
                    onClick = onLikeClick
                )
                MomentActionButton(
                    icon = Icons.Rounded.ChatBubbleOutline,
                    countText = post.comments.size.toString(),
                    tint = colors.textSecondary,
                    onClick = onCommentClick
                )
                MomentActionButton(
                    icon = Icons.Rounded.CardGiftcard,
                    countText = post.giftCount.toString(),
                    tint = colors.accentPink,
                    onClick = onGiftClick
                )
                MomentActionButton(
                    icon = Icons.Rounded.Share,
                    countText = post.shareCount.toString(),
                    tint = colors.textSecondary,
                    onClick = onShareClick
                )
            }
        }
    }
}

@Composable
private fun MomentPhotoView(
    photoFilePath: String?,
    presetIndex: Int,
    authorName: String
) {
    val colors = AuraTheme.colors
    val shape = RoundedCornerShape(18.dp)

    if (!photoFilePath.isNullOrBlank()) {
        val loadedBitmap by produceState<Bitmap?>(initialValue = null, key1 = photoFilePath) {
            value = withContext(Dispatchers.IO) {
                MomentImageHelper.loadBitmapFromPath(photoFilePath)
            }
        }

        val bmp = loadedBitmap
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = "Moment photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(230.dp)
                    .clip(shape)
            )
            return
        }
    }

    val presetGradients = listOf(
        listOf(Color(0xFF4C1D95), Color(0xFFEC4899), Color(0xFFF97316)),
        listOf(Color(0xFF1E1B4B), Color(0xFF7C3AED), Color(0xFFEC4899)),
        listOf(Color(0xFF0F766E), Color(0xFF06B6D4), Color(0xFF8B5CF6)),
        listOf(Color(0xFF9D174D), Color(0xFFF43F5E), Color(0xFFF59E0B))
    )
    val presetEmojis = listOf("🎸✨", "🌙🖋️", "🎤💜", "😂🔥")
    val presetLabels = listOf(
        "Acoustic Night Vibes",
        "Shayari & Dil Ki Baat",
        "Live Unplugged Stage",
        "Masti & Roast Time"
    )
    val idx = presetIndex.mod(presetGradients.size)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(210.dp)
            .clip(shape)
            .background(Brush.linearGradient(presetGradients[idx]))
            .padding(18.dp)
    ) {
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = presetEmojis[idx],
                fontSize = 48.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = presetLabels[idx],
                color = colors.onGradient,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "by $authorName",
                color = colors.onGradient.copy(alpha = 0.85f),
                style = MaterialTheme.typography.labelMedium
            )
        }
    }
}

@Composable
private fun MomentActionButton(
    icon: ImageVector,
    countText: String,
    tint: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = countText,
            style = MaterialTheme.typography.labelLarge,
            color = tint,
            fontWeight = FontWeight.Bold
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateMomentSheet(
    onDismiss: () -> Unit,
    onShareMoment: (caption: String, photoFilePath: String?) -> Unit
) {
    val colors = AuraTheme.colors
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var caption by rememberSaveable { mutableStateOf("") }
    var savedPhotoPath by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val previewBitmap by produceState<Bitmap?>(initialValue = null, key1 = savedPhotoPath) {
        value = savedPhotoPath?.let { path ->
            withContext(Dispatchers.IO) { MomentImageHelper.loadBitmapFromPath(path) }
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val path = withContext(Dispatchers.IO) {
                    MomentImageHelper.persistUriToMomentFile(context, uri)
                }
                if (path != null) {
                    savedPhotoPath = path
                } else {
                    Toast.makeText(context, "Photo load nahi ho payi", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { captured ->
        val uri = pendingCameraUri
        if (captured && uri != null) {
            coroutineScope.launch {
                val path = withContext(Dispatchers.IO) {
                    MomentImageHelper.persistUriToMomentFile(context, uri)
                }
                if (path != null) {
                    savedPhotoPath = path
                } else {
                    Toast.makeText(context, "Camera photo save nahi ho payi", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun launchCameraNow() {
        val (_, uri) = MomentImageHelper.createTempCameraImage(context)
        pendingCameraUri = uri
        cameraLauncher.launch(uri)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCameraNow()
        } else {
            Toast.makeText(
                context,
                "Camera se photo lene ke liye Camera permission zaroori hai",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        contentColor = colors.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Text(
                text = "Naya Moment Daalo",
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
                fontWeight = FontWeight.ExtraBold
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Gallery & Camera Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            galleryLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                    shape = RoundedCornerShape(16.dp),
                    color = colors.statContainerBackground,
                    border = BorderStroke(1.dp, colors.cardBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoLibrary,
                            contentDescription = null,
                            tint = colors.accentPink,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Gallery se chuno",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.CAMERA
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                launchCameraNow()
                            } else {
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        },
                    shape = RoundedCornerShape(16.dp),
                    color = colors.statContainerBackground,
                    border = BorderStroke(1.dp, colors.cardBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CameraAlt,
                            contentDescription = null,
                            tint = colors.accentOrange,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Camera se lo",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (previewBitmap != null) {
                Spacer(modifier = Modifier.height(14.dp))
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        bitmap = previewBitmap!!.asImageBitmap(),
                        contentDescription = "Selected photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .clip(RoundedCornerShape(16.dp))
                    )
                    IconButton(
                        onClick = { savedPhotoPath = null },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .size(32.dp)
                            .background(colors.surface.copy(alpha = 0.85f), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Photo hatao",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            AuraInputField(
                value = caption,
                onValueChange = { caption = it },
                label = "Kuch likho",
                placeholder = "Aaj ke baare me kuch share karo...",
                singleLine = false,
                minLines = 3,
                maxLines = 5
            )

            Spacer(modifier = Modifier.height(18.dp))

            AuraGradientButton(
                text = "Share",
                onClick = {
                    if (caption.trim().isEmpty() && savedPhotoPath == null) {
                        Toast.makeText(
                            context,
                            "Pehle photo chuno ya kuch likho",
                            Toast.LENGTH_SHORT
                        ).show()
                    } else {
                        onShareMoment(caption, savedPhotoPath)
                    }
                }
            )

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MomentCommentsSheet(
    moment: MomentPost,
    onDismiss: () -> Unit,
    onSendComment: (String) -> Unit
) {
    val colors = AuraTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var commentText by rememberSaveable { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        contentColor = colors.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 18.dp, vertical = 10.dp)
        ) {
            Text(
                text = "Comments (${moment.comments.size})",
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
                fontWeight = FontWeight.ExtraBold
            )

            Spacer(modifier = Modifier.height(10.dp))

            if (moment.comments.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Abhi koi comment nahi hai — pehla comment karo!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 280.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(moment.comments, key = { it.id }) { comment ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top
                        ) {
                            AvatarWithFrame(
                                name = comment.authorName,
                                avatarIndex = comment.authorAvatarIndex,
                                size = 36.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                color = colors.statContainerBackground,
                                border = BorderStroke(1.dp, colors.cardBorder)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${comment.authorName} • UID ${comment.authorUid}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colors.accentPink,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = comment.timeLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textSecondary
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = comment.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.textPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AuraInputField(
                    value = commentText,
                    onValueChange = { commentText = it },
                    label = "Comment likho",
                    placeholder = "Apna comment daalo...",
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(AuraPrimaryBrush, CircleShape)
                        .clickable {
                            val clean = commentText.trim()
                            if (clean.isNotEmpty()) {
                                onSendComment(clean)
                                commentText = ""
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Send Comment",
                        tint = colors.onGradient,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun MomentGiftSheet(
    targetAuthorName: String,
    currentDiamonds: Int,
    onDismiss: () -> Unit,
    onOpenWallet: () -> Unit,
    onSendGift: (MomentGiftItem) -> Unit
) {
    val colors = AuraTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        contentColor = colors.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "$targetAuthorName ko Gift Bhejo",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Gift bhejne par Diamond katenge",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary
                    )
                }

                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onOpenWallet),
                    shape = RoundedCornerShape(50),
                    color = colors.statContainerBackground,
                    border = BorderStroke(1.dp, colors.accentCyan.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Diamond,
                            contentDescription = null,
                            tint = colors.accentCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = currentDiamonds.toString(),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textPrimary,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 260.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(DiscoverCatalog.momentGifts, key = { it.id }) { gift ->
                    val canAfford = currentDiamonds >= gift.diamondsCost
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSendGift(gift) },
                        shape = RoundedCornerShape(16.dp),
                        color = colors.statContainerBackground,
                        border = BorderStroke(
                            1.dp,
                            if (canAfford) colors.cardBorder else colors.error.copy(alpha = 0.35f)
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            if (!gift.svgaAssetPath.isNullOrBlank()) {
                                SvgaStaticIcon(
                                    svgaSource = gift.svgaAssetPath,
                                    fallbackEmoji = gift.emoji,
                                    fallbackFontSize = 26.sp,
                                    modifier = Modifier.size(44.dp)
                                )
                            } else {
                                Text(text = gift.emoji, fontSize = 28.sp)
                            }
                            Spacer(modifier = Modifier.height(5.dp))
                            Text(
                                text = gift.name,
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textPrimary,
                                fontSize = if (gift.name.length > 10) 10.sp else 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Clip,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Diamond,
                                    contentDescription = null,
                                    tint = if (canAfford) AuraCyan else colors.error,
                                    modifier = Modifier.size(11.dp)
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Text(
                                    text = gift.diamondsCost.toString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (canAfford) colors.accentCyan else colors.error,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
