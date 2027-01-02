package com.auralive.app.ui.screens

import android.widget.Toast
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.MeetingRoom
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.auralive.app.data.AdminNoticeRecord
import com.auralive.app.data.AppIconManager
import com.auralive.app.data.BannerItem
import com.auralive.app.data.LiveRoom
import com.auralive.app.data.ProfileStoreData
import com.auralive.app.data.RoomCatalog
import com.auralive.app.data.UserProfile
import com.auralive.app.data.appStr
import com.auralive.app.data.runtimeStr
import com.auralive.app.room.RoomController
import com.auralive.app.ui.components.AuraBackground
import com.auralive.app.data.appStr
import com.auralive.app.data.runtimeStr
import com.auralive.app.ui.components.AuraBottomNavBar
import com.auralive.app.ui.components.AuraLogo
import com.auralive.app.ui.components.BottomNavTab
import com.auralive.app.ui.components.DynamicAppIcon
import com.auralive.app.ui.components.LiveRoomCard
import com.auralive.app.ui.theme.AuraGradientColors
import com.auralive.app.ui.theme.AuraHorizontalBrush
import com.auralive.app.ui.theme.AuraPink
import com.auralive.app.ui.theme.AuraPrimaryBrush
import com.auralive.app.ui.theme.AuraPurple
import com.auralive.app.ui.theme.AuraTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    profile: UserProfile,
    rooms: List<LiveRoom>,
    myRoom: LiveRoom?,
    gridState: LazyGridState,
    unreadMessagesCount: Int,
    banners: List<BannerItem> = emptyList(),
    homeNotices: List<AdminNoticeRecord> = emptyList(),
    blockedOwnerAuthUids: Set<String> = emptySet(),
    blockedOwnerNumericUids: Set<String> = emptySet(),
    onBannerClick: (BannerItem) -> Unit = {},
    onRefreshRooms: () -> Unit,
    onRoomClick: (LiveRoom) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenCreateOrMyRoom: () -> Unit,
    onOpenDiscover: () -> Unit,
    onOpenMessages: () -> Unit,
    onOpenProfile: () -> Unit
) {
    val colors = AuraTheme.colors
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var selectedCategory by rememberSaveable { mutableStateOf("All") }
    var isRefreshing by remember { mutableStateOf(false) }
    var openedNotice by remember { mutableStateOf<AdminNoticeRecord?>(null) }

    val filteredRooms = remember(rooms, selectedCategory, profile.country, blockedOwnerAuthUids, blockedOwnerNumericUids) {
        val myCountry = profile.country.trim()
        rooms
            .filter { room ->
                val sameCountry = myCountry.isBlank() || room.country.isBlank() ||
                    room.country.equals(myCountry, ignoreCase = true)
                !room.isBlocked && sameCountry && !room.isPrivateRoom && (
                    selectedCategory == "All" ||
                        room.category.equals(selectedCategory, ignoreCase = true)
                    )
            }
            .sortedWith(
                compareBy<LiveRoom> { room ->
                    val rawOwner = room.ownerId.removePrefix("owner_").trim()
                    (rawOwner.isNotBlank() && rawOwner in blockedOwnerAuthUids) ||
                        (room.ownerUid.isNotBlank() && room.ownerUid.trim() in blockedOwnerNumericUids)
                }
                    .thenByDescending { it.isLive }
                    .thenByDescending { room ->
                        val activeUsers = RoomCatalog.parseListenerCount(room.listenerCount).coerceAtLeast(1L)
                        (activeUsers * 100L) + room.giftScoreToday + (room.giftScoreTotal / 10L)
                    }
                    .thenByDescending { it.giftScoreTotal }
                    .thenByDescending { it.isUserCreated }
            )
    }

    Scaffold(
        containerColor = Color.Transparent,
        bottomBar = {
            AuraBottomNavBar(
                selectedTab = BottomNavTab.HOME,
                unreadMessagesCount = unreadMessagesCount,
                onHomeClick = {},
                onDiscoverClick = onOpenDiscover,
                onMessagesClick = onOpenMessages,
                onProfileClick = onOpenProfile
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
                HomeTopBar(
                    hasMyRoom = myRoom != null,
                    onSearchClick = onOpenSearch,
                    onNotificationClick = {
                        val latestNotice = homeNotices.firstOrNull()
                        if (latestNotice != null) {
                            openedNotice = latestNotice
                        } else {
                            Toast.makeText(
                                context,
                                runtimeStr("No notifications yet", "अभी कोई नोटिफिकेशन नहीं है"),
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    },
                    onRoomButtonClick = onOpenCreateOrMyRoom
                )

                PullToRefreshBox(
                    isRefreshing = isRefreshing,
                    onRefresh = {
                        coroutineScope.launch {
                            isRefreshing = true
                            delay(420)
                            onRefreshRooms()
                            isRefreshing = false
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                ) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        state = gridState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 8.dp,
                            bottom = 24.dp
                        ),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            HomeBannerCarousel(
                                banners = banners.ifEmpty { RoomCatalog.homeBanners },
                                onBannerClick = onBannerClick
                            )
                        }

                        if (homeNotices.isNotEmpty()) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                HomeNoticeStrip(
                                    notices = homeNotices,
                                    onNoticeClick = { openedNotice = it }
                                )
                            }
                        }

                        item(span = { GridItemSpan(maxLineSpan) }) {
                            CategoryChipsRow(
                                categories = RoomCatalog.categories,
                                selectedCategory = selectedCategory,
                                onSelectCategory = { selectedCategory = it }
                            )
                        }

                        item(span = { GridItemSpan(maxLineSpan) }) {
                            LiveRoomsHeading(roomCount = filteredRooms.count { it.isLive })
                        }

                        if (filteredRooms.isEmpty()) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                Spacer(modifier = Modifier.height(120.dp))
                            }
                        } else {
                            items(
                                items = filteredRooms,
                                key = { it.id }
                            ) { room ->
                                val isMyRoom = room.ownerId == RoomController.LOCAL_USER_ID ||
                                    room.ownerUid == profile.uid
                                val hostFrameId = if (isMyRoom) {
                                    profile.equippedFrameId
                                } else {
                                    room.hostFrameId
                                }
                                val hostAvatarUrl = if (isMyRoom) {
                                    profile.avatarUrl.ifBlank { room.hostAvatarUrl }
                                } else {
                                    room.hostAvatarUrl
                                }
                                val hostFrame = ProfileStoreData.svgaFrameById(hostFrameId)
                                LiveRoomCard(
                                    room = room,
                                    hostFrameSvgaUrl = hostFrame?.svgaUrl,
                                    hostFrameColors = hostFrame?.colorHexList?.map { Color(it) },
                                    hostAvatarUrl = hostAvatarUrl,
                                    onClick = { onRoomClick(room) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    openedNotice?.let { notice ->
        AlertDialog(
            onDismissRequest = { openedNotice = null },
            containerColor = colors.cardBackground,
            title = {
                Text(
                    text = notice.title.ifBlank { "Announcement" },
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    if (notice.startDate.isNotBlank()) {
                        Text(
                            text = notice.startDate,
                            color = colors.accentPink,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                    Text(
                        text = notice.message,
                        color = colors.textSecondary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { openedNotice = null }) {
                    Text(
                        text = appStr("Close", "बंद करें"),
                        color = colors.accentPink,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        )
    }
}

@Composable
private fun HomeTopBar(
    hasMyRoom: Boolean,
    onSearchClick: () -> Unit,
    onNotificationClick: () -> Unit,
    onRoomButtonClick: () -> Unit
) {
    val colors = AuraTheme.colors

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AuraLogo(size = 34.dp, includeWordmark = false, animate = false)
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Aura Live",
                style = MaterialTheme.typography.titleMedium.merge(
                    TextStyle(brush = Brush.horizontalGradient(AuraGradientColors))
                ),
                fontWeight = FontWeight.ExtraBold
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Room / My Room Button in Top Bar
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onRoomButtonClick),
                shape = RoundedCornerShape(50),
                color = Color.Transparent
            ) {
                Row(
                    modifier = Modifier
                        .background(AuraPrimaryBrush, RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DynamicAppIcon(
                        slotKey = if (hasMyRoom) "home_my_room" else "home_create_room",
                        aliases = listOf("home_my_room", "my_room"),
                        fallbackVector = if (hasMyRoom) Icons.Rounded.MeetingRoom else Icons.Rounded.Add,
                        contentDescription = if (hasMyRoom) {
                            appStr("My Room", "मेरा रूम")
                        } else {
                            appStr("Create Room", "रूम बनाएं")
                        },
                        tint = colors.onGradient,
                        modifier = Modifier.size(16.dp),
                        remoteModifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = if (hasMyRoom) {
                            appStr("My Room", "मेरा रूम")
                        } else {
                            appStr("Rooms", "रूम्स")
                        },
                        color = colors.onGradient,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            val homeIconRev = AppIconManager.iconRevision
            val hasSearchIcon = remember(homeIconRev) {
                AppIconManager.resolve("home_search", listOf("search")) != null
            }
            val hasNotifIcon = remember(homeIconRev) {
                AppIconManager.resolve("home_notifications", listOf("notifications", "bell")) != null
            }

            // Search Icon Button
            Surface(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onSearchClick),
                shape = CircleShape,
                color = if (hasSearchIcon) Color.Transparent else colors.cardBackground,
                shadowElevation = if (hasSearchIcon || colors.isDark) 0.dp else 3.dp,
                border = if (hasSearchIcon) null else BorderStroke(1.dp, colors.cardBorder)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    DynamicAppIcon(
                        slotKey = "home_search",
                        aliases = listOf("search"),
                        fallbackVector = Icons.Rounded.Search,
                        contentDescription = "Search",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(18.dp),
                        remoteModifier = Modifier.size(30.dp)
                    )
                }
            }

            // Notification Bell Icon (no fake red dot)
            Surface(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onNotificationClick),
                shape = CircleShape,
                color = if (hasNotifIcon) Color.Transparent else colors.cardBackground,
                shadowElevation = if (hasNotifIcon || colors.isDark) 0.dp else 3.dp,
                border = if (hasNotifIcon) null else BorderStroke(1.dp, colors.cardBorder)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    DynamicAppIcon(
                        slotKey = "home_notifications",
                        aliases = listOf("notifications", "bell"),
                        fallbackVector = Icons.Rounded.NotificationsNone,
                        contentDescription = "Notifications",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(18.dp),
                        remoteModifier = Modifier.size(30.dp)
                    )
                }
            }

        }
    }
}

@Composable
private fun HomeNoticeStrip(
    notices: List<AdminNoticeRecord>,
    onNoticeClick: (AdminNoticeRecord) -> Unit
) {
    if (notices.isEmpty()) return
    val colors = AuraTheme.colors
    var currentIndex by remember(notices) { mutableIntStateOf(0) }
    LaunchedEffect(notices) {
        if (notices.size <= 1) return@LaunchedEffect
        while (true) {
            delay(6500)
            currentIndex = (currentIndex + 1) % notices.size
        }
    }
    val safeIndex = currentIndex.coerceIn(0, notices.lastIndex)
    val notice = notices[safeIndex]
    val displayText = if (notice.title.isNotBlank()) {
        "${notice.title}: ${notice.message}"
    } else {
        notice.message
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onNoticeClick(notice) },
        shape = RoundedCornerShape(14.dp),
        color = colors.accentPurple.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, colors.accentPink.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.NotificationsNone,
                contentDescription = null,
                tint = colors.accentPink,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = displayText,
                color = colors.textPrimary,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                modifier = Modifier
                    .weight(1f)
                    .basicMarquee(iterations = Int.MAX_VALUE)
            )
            if (notices.size > 1) {
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${safeIndex + 1}/${notices.size}",
                    color = colors.accentPink,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun HomeBannerCarousel(
    banners: List<BannerItem>,
    onBannerClick: (BannerItem) -> Unit = {}
) {
    val colors = AuraTheme.colors
    val pagerState = rememberPagerState(pageCount = { banners.size })

    LaunchedEffect(pagerState, banners.size) {
        if (banners.size <= 1) return@LaunchedEffect
        while (true) {
            delay(4000)
            val nextPage = (pagerState.currentPage + 1) % banners.size
            pagerState.animateScrollToPage(nextPage)
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxWidth(),
            pageSpacing = 12.dp
        ) { page ->
            val banner = banners[page]
            val actionLower = banner.clickAction.trim().lowercase()
            val hasValidLink = actionLower == "shop" ||
                actionLower == "vip" ||
                actionLower == "wallet" ||
                actionLower == "family" ||
                banner.clickValue.trim().isNotBlank()
            // 0 = loading, 1 = loaded, 2 = error
            var imageLoadState by remember(banner.imageUrl) { mutableIntStateOf(0) }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(142.dp)
                    .shadow(
                        elevation = if (colors.isDark) 10.dp else 8.dp,
                        shape = RoundedCornerShape(24.dp),
                        ambientColor = AuraPink.copy(alpha = 0.28f),
                        spotColor = AuraPurple.copy(alpha = 0.28f)
                    )
                    .clip(RoundedCornerShape(24.dp))
                    .background(Brush.linearGradient(banner.gradientColors))
                    .clickable(enabled = hasValidLink) {
                        onBannerClick(banner)
                    }
            ) {
                if (banner.imageUrl.isNotBlank() && imageLoadState != 2) {
                    AsyncImage(
                        model = banner.imageUrl,
                        contentDescription = banner.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                        onLoading = { imageLoadState = 0 },
                        onSuccess = { imageLoadState = 1 },
                        onError = { imageLoadState = 2 }
                    )
                    if (imageLoadState == 0) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0x28FFFFFF)),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 2.dp,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }
                    if (banner.title.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, Color(0xB3000000))
                                    )
                                )
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = banner.title,
                                color = Color.White,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 18.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp),
                            verticalArrangement = Arrangement.Center
                        ) {
                            if (banner.badge.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = colors.onGradient.copy(alpha = 0.22f)
                                ) {
                                    Text(
                                        text = banner.badge,
                                        color = colors.onGradient,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                            Text(
                                text = appStr(banner.title, banner.hiTitle),
                                color = colors.onGradient,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (banner.subtitle.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = appStr(banner.subtitle, banner.hiSubtitle),
                                    color = colors.onGradient.copy(alpha = 0.88f),
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        BannerMicWaveGraphic(tintColor = colors.onGradient)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(banners.size) { index ->
                val isSelected = pagerState.currentPage == index
                Box(
                    modifier = Modifier
                        .height(6.dp)
                        .width(if (isSelected) 22.dp else 6.dp)
                        .clip(CircleShape)
                        .background(
                            brush = if (isSelected) {
                                AuraHorizontalBrush
                            } else {
                                SolidColor(colors.textMuted.copy(alpha = 0.45f))
                            }
                        )
                )
            }
        }
    }
}

@Composable
private fun BannerMicWaveGraphic(tintColor: Color) {
    Box(
        modifier = Modifier
            .size(86.dp)
            .background(tintColor.copy(alpha = 0.16f), CircleShape)
            .border(1.5.dp, tintColor.copy(alpha = 0.35f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val bars = listOf(0.20f to 0.28f, 0.32f to 0.46f, 0.68f to 0.46f, 0.80f to 0.28f)
            bars.forEach { (xRatio, heightRatio) ->
                val x = w * xRatio
                val half = (h * heightRatio) / 2f
                drawLine(
                    color = tintColor.copy(alpha = 0.65f),
                    start = Offset(x, h / 2f - half),
                    end = Offset(x, h / 2f + half),
                    strokeWidth = w * 0.055f,
                    cap = StrokeCap.Round
                )
            }
        }
        val micRev = AppIconManager.iconRevision
        val hasCustomMic = remember(micRev) {
            AppIconManager.resolve("home_room_mic") != null
        }
        Box(
            modifier = Modifier
                .size(40.dp)
                .then(
                    if (hasCustomMic) Modifier
                    else Modifier.background(tintColor.copy(alpha = 0.24f), CircleShape)
                ),
            contentAlignment = Alignment.Center
        ) {
            DynamicAppIcon(
                slotKey = "home_room_mic",
                fallbackVector = Icons.Rounded.Mic,
                contentDescription = null,
                tint = tintColor,
                modifier = Modifier.size(24.dp),
                remoteModifier = Modifier.size(34.dp)
            )
        }
    }
}

@Composable
private fun CategoryChipsRow(
    categories: List<String>,
    selectedCategory: String,
    onSelectCategory: (String) -> Unit
) {
    val colors = AuraTheme.colors

    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(categories) { category ->
            val isSelected = category == selectedCategory
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable { onSelectCategory(category) },
                shape = RoundedCornerShape(50),
                color = if (isSelected) Color.Transparent else colors.statContainerBackground,
                border = if (isSelected) null else BorderStroke(1.dp, colors.cardBorder)
            ) {
                Box(
                    modifier = if (isSelected) {
                        Modifier.background(AuraHorizontalBrush, RoundedCornerShape(50))
                    } else {
                        Modifier
                    }
                ) {
                    Text(
                        text = category,
                        color = if (isSelected) colors.onGradient else colors.textSecondary,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun LiveRoomsHeading(roomCount: Int) {
    val colors = AuraTheme.colors
    val pulseTransition = rememberInfiniteTransition(label = "live_dot_pulse")
    val dotScale by pulseTransition.animateFloat(
        initialValue = 0.8f,
        targetValue = 1.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dot_scale"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = appStr("Live Now", "अभी लाइव है"),
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .scale(dotScale)
                    .background(colors.error, CircleShape)
            )
        }

        Text(
            text = "$roomCount Live",
            style = MaterialTheme.typography.labelMedium,
            color = colors.textSecondary
        )
    }
}
