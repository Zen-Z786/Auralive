package com.auralive.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.auralive.app.data.appStr
import com.auralive.app.ui.theme.AuraOrange
import com.auralive.app.ui.theme.AuraPink
import com.auralive.app.ui.theme.AuraPrimaryBrush
import com.auralive.app.ui.theme.AuraPurple
import com.auralive.app.ui.theme.AuraTheme

enum class BottomNavTab {
    HOME,
    DISCOVER,
    MESSAGES,
    PROFILE
}

@Composable
fun AuraBottomNavBar(
    selectedTab: BottomNavTab,
    unreadMessagesCount: Int = 0,
    onHomeClick: () -> Unit,
    onDiscoverClick: () -> Unit,
    onMessagesClick: () -> Unit,
    onProfileClick: () -> Unit
) {
    val colors = AuraTheme.colors
    val navShape = RoundedCornerShape(24.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .shadow(
                    elevation = if (colors.isDark) 12.dp else 10.dp,
                    shape = navShape,
                    ambientColor = AuraPurple.copy(alpha = 0.25f),
                    spotColor = AuraPink.copy(alpha = 0.25f)
                )
                .border(
                    width = 1.2.dp,
                    brush = Brush.horizontalGradient(
                        listOf(
                            AuraPurple.copy(alpha = 0.55f),
                            AuraPink.copy(alpha = 0.55f),
                            AuraOrange.copy(alpha = 0.55f)
                        )
                    ),
                    shape = navShape
                ),
            shape = navShape,
            color = Color.Transparent
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                AuraPurple.copy(alpha = if (colors.isDark) 0.24f else 0.12f),
                                AuraPink.copy(alpha = if (colors.isDark) 0.22f else 0.11f),
                                AuraOrange.copy(alpha = if (colors.isDark) 0.20f else 0.10f)
                            )
                        )
                    )
                    .background(colors.navBarBackground.copy(alpha = if (colors.isDark) 0.78f else 0.88f)),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BottomNavItem(
                    slotKey = if (selectedTab == BottomNavTab.HOME) "nav_home_active" else "nav_home",
                    aliases = listOf("nav_home", "home_tab"),
                    icon = Icons.Rounded.Home,
                    label = appStr("Home", "होम"),
                    selected = selectedTab == BottomNavTab.HOME,
                    onClick = onHomeClick
                )
                BottomNavItem(
                    slotKey = if (selectedTab == BottomNavTab.DISCOVER) "nav_discover_active" else "nav_discover",
                    aliases = listOf("nav_discover", "discover_tab"),
                    icon = Icons.Rounded.Explore,
                    label = appStr("Discover", "डिस्कवर"),
                    selected = selectedTab == BottomNavTab.DISCOVER,
                    onClick = onDiscoverClick
                )
                BottomNavItem(
                    slotKey = if (selectedTab == BottomNavTab.MESSAGES) "nav_messages_active" else "nav_messages",
                    aliases = listOf("nav_messages", "messages_tab"),
                    icon = Icons.Rounded.ChatBubbleOutline,
                    label = appStr("Messages", "मैसेज"),
                    selected = selectedTab == BottomNavTab.MESSAGES,
                    badgeCount = unreadMessagesCount,
                    onClick = onMessagesClick
                )
                BottomNavItem(
                    slotKey = if (selectedTab == BottomNavTab.PROFILE) "nav_profile_active" else "nav_profile",
                    aliases = listOf("nav_profile", "profile_tab"),
                    icon = Icons.Rounded.Person,
                    label = appStr("Profile", "प्रोफ़ाइल"),
                    selected = selectedTab == BottomNavTab.PROFILE,
                    onClick = onProfileClick
                )
            }
        }
    }
}

@Composable
private fun BottomNavItem(
    slotKey: String,
    aliases: List<String>,
    icon: ImageVector,
    label: String,
    selected: Boolean,
    badgeCount: Int = 0,
    onClick: () -> Unit
) {
    val colors = AuraTheme.colors
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            DynamicAppIcon(
                slotKey = slotKey,
                aliases = aliases,
                fallbackVector = icon,
                contentDescription = label,
                tint = if (selected) colors.accentPink else colors.textMuted,
                modifier = Modifier
                    .padding(horizontal = 4.dp, vertical = 2.dp)
                    .size(22.dp),
                remoteModifier = Modifier.size(30.dp)
            )
            if (badgeCount > 0) {
                Box(
                    modifier = Modifier
                        .offset(x = 2.dp, y = (-4).dp)
                        .background(AuraPrimaryBrush, RoundedCornerShape(50))
                        .border(1.dp, colors.background, RoundedCornerShape(50))
                        .padding(horizontal = 5.dp, vertical = 1.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                        color = colors.onGradient,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) colors.textPrimary else colors.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
