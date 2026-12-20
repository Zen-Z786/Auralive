package com.auralive.app.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.auralive.app.data.DiscoverUser
import com.auralive.app.data.DummyData
import com.auralive.app.data.LiveRoom
import com.auralive.app.ui.components.AuraBackground
import com.auralive.app.ui.components.AuraBottomNavBar
import com.auralive.app.ui.components.BottomNavTab
import com.auralive.app.ui.components.FollowToggleButton
import com.auralive.app.ui.components.GlassCard
import com.auralive.app.ui.components.GradientRingAvatar
import com.auralive.app.ui.components.LiveRoomCard
import com.auralive.app.ui.theme.AuraGradientColors
import com.auralive.app.ui.theme.AuraHorizontalBrush
import com.auralive.app.ui.theme.AuraTheme

@Composable
fun DiscoverScreen(
    users: List<DiscoverUser>,
    rooms: List<LiveRoom>,
    followedUserIds: Set<String>,
    gridState: LazyGridState,
    unreadMessagesCount: Int,
    onToggleFollow: (String) -> Unit,
    onUserClick: (DiscoverUser) -> Unit,
    onRoomClick: (LiveRoom) -> Unit,
    onHomeClick: () -> Unit,
    onOpenCreateRoom: () -> Unit,
    onMessagesClick: () -> Unit,
    onProfileClick: () -> Unit
) {
    val colors = AuraTheme.colors
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf("All") }

    val query = searchQuery.trim().lowercase()

    val filteredUsers = remember(users, selectedCategory, query) {
        users.filter { user ->
            val catMatch = selectedCategory == "All" ||
                user.category.equals(selectedCategory, ignoreCase = true)
            val queryMatch = query.isEmpty() ||
                user.name.lowercase().contains(query) ||
                user.username.lowercase().contains(query) ||
                user.bio.lowercase().contains(query)
            catMatch && queryMatch
        }
    }

    val trendingHosts = remember(filteredUsers) {
        filteredUsers.filter { it.isTrending }
    }

    val newUsers = remember(filteredUsers) {
        val nonTrending = filteredUsers.filter { !it.isTrending }
        nonTrending.ifEmpty { filteredUsers }
    }

    val popularRooms = remember(rooms, selectedCategory, query) {
        rooms.filter { room ->
            val catMatch = selectedCategory == "All" ||
                room.category.equals(selectedCategory, ignoreCase = true)
            val queryMatch = query.isEmpty() ||
                room.name.lowercase().contains(query) ||
                room.hostName.lowercase().contains(query) ||
                room.hostUsername.lowercase().contains(query)
            catMatch && queryMatch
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
                onMicClick = onOpenCreateRoom,
                onMessagesClick = onMessagesClick,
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
                    Text(
                        text = "Discover",
                        style = MaterialTheme.typography.headlineMedium.merge(
                            TextStyle(brush = Brush.horizontalGradient(AuraGradientColors))
                        )
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = {
                            Text(
                                text = "User ya room dhundo",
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

                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    state = gridState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 4.dp,
                        bottom = 24.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Category Chips
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(vertical = 2.dp)
                        ) {
                            items(DummyData.discoverCategories) { category ->
                                val isSelected = category == selectedCategory
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable { selectedCategory = category },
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

                    // Trending Hosts Section
                    if (trendingHosts.isNotEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Text(
                                text = "Trending Hosts",
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.textPrimary,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }

                        item(span = { GridItemSpan(maxLineSpan) }) {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                contentPadding = PaddingValues(vertical = 4.dp)
                            ) {
                                items(trendingHosts, key = { it.id }) { host ->
                                    val isFollowing = followedUserIds.contains(host.id)
                                    val displayFollowers = host.followersCount + if (isFollowing) 1 else 0
                                    Column(
                                        modifier = Modifier
                                            .width(92.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable { onUserClick(host) }
                                            .padding(vertical = 4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        GradientRingAvatar(
                                            name = host.name,
                                            avatarIndex = host.avatarIndex,
                                            size = 74.dp,
                                            showOnlineDot = host.isOnline,
                                            onClick = { onUserClick(host) }
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = host.name,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center
                                        )
                                        Text(
                                            text = "${DummyData.formatCompactCount(displayFollowers)} followers",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colors.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Naye Users Section
                    if (newUsers.isNotEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Text(
                                text = "Naye Users",
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.textPrimary,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }

                        items(
                            items = newUsers,
                            key = { "new_${it.id}" },
                            span = { GridItemSpan(maxLineSpan) }
                        ) { user ->
                            val isFollowing = followedUserIds.contains(user.id)
                            GlassCard(
                                cornerRadius = 18.dp,
                                contentPadding = PaddingValues(12.dp),
                                modifier = Modifier.clickable { onUserClick(user) }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    GradientRingAvatar(
                                        name = user.name,
                                        avatarIndex = user.avatarIndex,
                                        size = 54.dp,
                                        showOnlineDot = user.isOnline,
                                        onClick = { onUserClick(user) }
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = user.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = colors.textPrimary,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "@${user.username}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colors.accentPink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = user.bio,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    FollowToggleButton(
                                        isFollowing = isFollowing,
                                        onClick = { onToggleFollow(user.id) }
                                    )
                                }
                            }
                        }
                    }

                    // Popular Rooms Section
                    if (popularRooms.isNotEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Text(
                                text = "Popular Rooms",
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.textPrimary,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }

                        items(
                            items = popularRooms,
                            key = { "pop_${it.id}" }
                        ) { room ->
                            LiveRoomCard(
                                room = room,
                                onClick = { onRoomClick(room) }
                            )
                        }
                    }

                    if (filteredUsers.isEmpty() && popularRooms.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 40.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Koi user ya room nahi mila, doosra naam try karo",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = colors.textSecondary,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
