package com.auralive.app.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.auralive.app.data.BannerItem
import com.auralive.app.data.DummyData
import com.auralive.app.data.LiveRoom
import com.auralive.app.data.UserProfile
import com.auralive.app.ui.components.AuraBackground
import com.auralive.app.ui.components.AuraBottomNavBar
import com.auralive.app.ui.components.AuraLogo
import com.auralive.app.ui.components.BottomNavTab
import com.auralive.app.ui.theme.AuraGradientColors
import com.auralive.app.ui.theme.AuraHorizontalBrush
import com.auralive.app.ui.theme.AuraOrange
import com.auralive.app.ui.theme.AuraPink
import com.auralive.app.ui.theme.AuraPurple
import com.auralive.app.ui.theme.AuraTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    profile: UserProfile,
    rooms: List<LiveRoom>,
    gridState: LazyGridState,
    onRefreshRooms: () -> Unit,
    onRoomClick: (LiveRoom) -> Unit,
    onOpenCreateRoom: () -> Unit,
    onOpenProfile: () -> Unit
) {
    val colors = AuraTheme.colors
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var selectedCategory by rememberSaveable { mutableStateOf("All") }
    var isSearchVisible by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var isRefreshing by remember { mutableStateOf(false) }

    val filteredRooms = remember(rooms, selectedCategory, searchQuery) {
        val query = searchQuery.trim().lowercase()
        rooms.filter { room ->
            val categoryMatch = selectedCategory == "All" ||
                room.category.equals(selectedCategory, ignoreCase = true)
            val searchMatch = query.isEmpty() ||
                room.name.lowercase().contains(query) ||
                room.hostName.lowercase().contains(query) ||
                room.hostUsername.lowercase().contains(query)
            categoryMatch && searchMatch
        }
    }

    fun showComingSoon() {
        Toast.makeText(context, "Coming Soon", Toast.LENGTH_SHORT).show()
    }

    Scaffold(
        containerColor = Color.Transparent,
        bottomBar = {
            AuraBottomNavBar(
                selectedTab = BottomNavTab.HOME,
                onHomeClick = {},
                onDiscoverClick = { showComingSoon() },
                onMicClick = onOpenCreateRoom,
                onMessagesClick = { showComingSoon() },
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
                // 1. TOP BAR
                HomeTopBar(
                    coins = profile.coins,
                    isSearchActive = isSearchVisible,
                    onSearchToggle = {
                        isSearchVisible = !isSearchVisible
                        if (!isSearchVisible) searchQuery = ""
                    },
                    onNotificationClick = {
                        Toast.makeText(
                            context,
                            "Nayi notifications jald aayengi",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    onCoinsClick = {
                        Toast.makeText(
                            context,
                            "Aapke paas ${profile.coins} Coins hain",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                )

                // 6. COLLAPSIBLE SEARCH BAR
                AnimatedVisibility(
                    visible = isSearchVisible,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        placeholder = {
                            Text(
                                text = "Room ya host ka naam search karo...",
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

                // Pull-to-refresh + Scrollable Content (Banner, Categories, 2-Column Live Grid)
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
                        // 2. AUTO-SCROLLING 3-BANNER CAROUSEL
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            HomeBannerCarousel(banners = DummyData.banners)
                        }

                        // 3. HORIZONTAL CATEGORY CHIPS
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            CategoryChipsRow(
                                categories = DummyData.categories,
                                selectedCategory = selectedCategory,
                                onSelectCategory = { selectedCategory = it }
                            )
                        }

                        // 4. HEADING: "Abhi Live Hai" + PULSING RED DOT
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            LiveRoomsHeading(roomCount = filteredRooms.size)
                        }

                        if (filteredRooms.isEmpty()) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 36.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Koi live room nahi mila, doosri category ya search try karo",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = colors.textSecondary
                                    )
                                }
                            }
                        } else {
                            items(
                                items = filteredRooms,
                                key = { it.id }
                            ) { room ->
                                LiveRoomCard(
                                    room = room,
                                    onClick = { onRoomClick(room) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeTopBar(
    coins: Int,
    isSearchActive: Boolean,
    onSearchToggle: () -> Unit,
    onNotificationClick: () -> Unit,
    onCoinsClick: () -> Unit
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
            AuraLogo(size = 36.dp, includeWordmark = false, animate = false)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Aura Live",
                style = MaterialTheme.typography.titleLarge.merge(
                    TextStyle(brush = Brush.horizontalGradient(AuraGradientColors))
                )
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Search Icon Button
            Surface(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onSearchToggle),
                shape = CircleShape,
                color = if (isSearchActive) {
                    colors.accentPink.copy(alpha = 0.22f)
                } else {
                    colors.cardBackground
                },
                shadowElevation = if (colors.isDark) 0.dp else 3.dp,
                border = BorderStroke(
                    1.dp,
                    if (isSearchActive) colors.accentPink else colors.cardBorder
                )
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search Rooms",
                        tint = if (isSearchActive) colors.accentPink else colors.textPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Notification Bell Icon with Red Dot
            Surface(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onNotificationClick),
                shape = CircleShape,
                color = colors.cardBackground,
                shadowElevation = if (colors.isDark) 0.dp else 3.dp,
                border = BorderStroke(1.dp, colors.cardBorder)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsNone,
                        contentDescription = "Notifications",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = (-7).dp, y = 7.dp)
                            .size(8.dp)
                            .background(colors.error, CircleShape)
                            .border(1.dp, colors.surface, CircleShape)
                    )
                }
            }

            // Coins Pill Button
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onCoinsClick),
                shape = RoundedCornerShape(50),
                color = colors.cardBackground,
                shadowElevation = if (colors.isDark) 0.dp else 3.dp,
                border = BorderStroke(1.dp, colors.accentGold.copy(alpha = 0.55f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MonetizationOn,
                        contentDescription = "Coins",
                        tint = colors.accentGold,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = coins.toString(),
                        color = colors.textPrimary,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeBannerCarousel(banners: List<BannerItem>) {
    val colors = AuraTheme.colors
    val pagerState = rememberPagerState(pageCount = { banners.size })

    // Auto-scroll every 4 seconds
    LaunchedEffect(pagerState, banners.size) {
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
                    .padding(horizontal = 18.dp, vertical = 16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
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
                        Text(
                            text = banner.title,
                            color = colors.onGradient,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = banner.subtitle,
                            color = colors.onGradient.copy(alpha = 0.88f),
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Right side Mic + Sound Wave Graphic
                    BannerMicWaveGraphic(tintColor = colors.onGradient)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 3 Banner Indicator Dots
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
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(tintColor.copy(alpha = 0.24f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Mic,
                contentDescription = null,
                tint = tintColor,
                modifier = Modifier.size(24.dp)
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
                text = "Abhi Live Hai",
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

@Composable
private fun LiveRoomCard(
    room: LiveRoom,
    onClick: () -> Unit
) {
    val colors = AuraTheme.colors
    val shape = RoundedCornerShape(20.dp)
    val coverColors = DummyData.roomCardGradients[room.gradientIndex.mod(DummyData.roomCardGradients.size)]

    val borderBrush = if (colors.isDark) {
        Brush.linearGradient(
            listOf(
                AuraPurple.copy(alpha = 0.48f),
                AuraPink.copy(alpha = 0.40f),
                AuraOrange.copy(alpha = 0.36f)
            )
        )
    } else {
        SolidColor(colors.cardBorder)
    }

    val shadowMod = if (colors.cardShadowElevation > 0.dp) {
        Modifier.shadow(
            elevation = 6.dp,
            shape = shape,
            ambientColor = AuraPurple.copy(alpha = 0.14f),
            spotColor = AuraPurple.copy(alpha = 0.16f)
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
            .clickable(onClick = onClick),
        shape = shape,
        color = colors.cardBackground
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Gradient Cover Area
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(106.dp)
                    .background(Brush.linearGradient(coverColors))
                    .padding(10.dp)
            ) {
                // Big Emoji/Icon Center
                Text(
                    text = room.emoji,
                    fontSize = 38.sp,
                    modifier = Modifier.align(Alignment.Center)
                )

                // Top-Left Red LIVE Badge
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .background(colors.error, RoundedCornerShape(50))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .background(colors.onGradient, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "LIVE",
                        color = colors.onGradient,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                // Optional Top-Right "Hot" or "New" Badge
                if (!room.badge.isNullOrBlank()) {
                    val badgeBg = if (room.badge.equals("Hot", ignoreCase = true)) {
                        AuraOrange
                    } else {
                        AuraPurple
                    }
                    Text(
                        text = room.badge,
                        color = colors.onGradient,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .background(badgeBg, RoundedCornerShape(50))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                // Bottom-Right Listener Count Pill
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .background(
                            color = Color(0x7A0B0614),
                            shape = RoundedCornerShape(50)
                        )
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Headphones,
                        contentDescription = null,
                        tint = colors.onGradient,
                        modifier = Modifier.size(11.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = room.listenerCount,
                        color = colors.onGradient,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Room Info Area
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Text(
                    text = room.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = room.hostName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "@${room.hostUsername}",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.accentPink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
