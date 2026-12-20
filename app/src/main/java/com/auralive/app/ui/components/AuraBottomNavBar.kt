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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Mic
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
    onMicClick: () -> Unit,
    onMessagesClick: () -> Unit,
    onProfileClick: () -> Unit
) {
    val colors = AuraTheme.colors
    val navShape = RoundedCornerShape(24.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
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
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BottomNavItem(
                    icon = Icons.Rounded.Home,
                    label = "Home",
                    selected = selectedTab == BottomNavTab.HOME,
                    onClick = onHomeClick
                )
                BottomNavItem(
                    icon = Icons.Rounded.Explore,
                    label = "Discover",
                    selected = selectedTab == BottomNavTab.DISCOVER,
                    onClick = onDiscoverClick
                )
                Spacer(modifier = Modifier.width(64.dp))
                BottomNavItem(
                    icon = Icons.Rounded.ChatBubbleOutline,
                    label = "Messages",
                    selected = selectedTab == BottomNavTab.MESSAGES,
                    badgeCount = unreadMessagesCount,
                    onClick = onMessagesClick
                )
                BottomNavItem(
                    icon = Icons.Rounded.Person,
                    label = "Profile",
                    selected = selectedTab == BottomNavTab.PROFILE,
                    onClick = onProfileClick
                )
            }
        }

        // Center Big Mic/Live Button (Gradient in both Dark and Light themes)
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-16).dp)
                .clickable(onClick = onMicClick),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .shadow(14.dp, CircleShape, ambientColor = AuraPink, spotColor = AuraOrange)
                    .clip(CircleShape)
                    .background(AuraPrimaryBrush)
                    .border(2.5.dp, colors.background, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Mic,
                    contentDescription = "Create Live Room",
                    tint = colors.onGradient,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Live",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = colors.accentPink
            )
        }
    }
}

@Composable
private fun BottomNavItem(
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
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) colors.accentPink else colors.textMuted,
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .size(22.dp)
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
