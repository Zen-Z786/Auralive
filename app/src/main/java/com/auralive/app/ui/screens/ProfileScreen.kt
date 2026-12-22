package com.auralive.app.ui.screens

import android.widget.Toast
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backpack
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MeetingRoom
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.auralive.app.data.AppThemeMode
import com.auralive.app.data.LiveRoom
import com.auralive.app.data.ProfileStoreData
import com.auralive.app.data.UserProfile
import com.auralive.app.data.appStr
import com.auralive.app.ui.components.AuraBackground
import com.auralive.app.ui.components.AuraBottomNavBar
import com.auralive.app.ui.components.AuraLogo
import com.auralive.app.ui.components.AvatarWithFrame
import com.auralive.app.ui.components.BottomNavTab
import com.auralive.app.ui.components.GlassCard
import com.auralive.app.ui.theme.AuraCyan
import com.auralive.app.ui.theme.AuraGradientColors
import com.auralive.app.ui.theme.AuraHorizontalBrush
import com.auralive.app.ui.theme.AuraOrange
import com.auralive.app.ui.theme.AuraPink
import com.auralive.app.ui.theme.AuraPurple
import com.auralive.app.ui.theme.AuraTheme

@Composable
fun ProfileScreen(
    profile: UserProfile,
    myRoom: LiveRoom?,
    themeMode: AppThemeMode,
    unreadMessagesCount: Int,
    onThemeModeChange: (AppThemeMode) -> Unit,
    onHomeClick: () -> Unit,
    onDiscoverClick: () -> Unit,
    onMessagesClick: () -> Unit,
    onEditProfile: () -> Unit,
    onOpenMyRoom: () -> Unit,
    onOpenWealthLevel: () -> Unit,
    onOpenWallet: () -> Unit,
    onOpenVip: () -> Unit,
    onOpenShop: () -> Unit,
    onOpenBackpack: () -> Unit,
    onOpenDataCenter: () -> Unit,
    onOpenFamily: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val colors = AuraTheme.colors
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    val equippedFrameItem = remember(profile.equippedFrameId) {
        ProfileStoreData.svgaFrameById(profile.equippedFrameId)
    }
    val equippedFrameColors = remember(equippedFrameItem) {
        equippedFrameItem?.colorHexList?.map { Color(it) }
    }
    val equippedFrameSvga = equippedFrameItem?.svgaUrl

    Scaffold(
        containerColor = Color.Transparent,
        bottomBar = {
            AuraBottomNavBar(
                selectedTab = BottomNavTab.PROFILE,
                unreadMessagesCount = unreadMessagesCount,
                onHomeClick = onHomeClick,
                onDiscoverClick = onDiscoverClick,
                onMessagesClick = onMessagesClick,
                onProfileClick = {}
            )
        }
    ) { innerPadding ->
        AuraBackground {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(bottom = innerPadding.calculateBottomPadding())
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top Header Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AuraLogo(size = 34.dp, includeWordmark = false, animate = false)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Aura Live",
                            style = MaterialTheme.typography.titleLarge.merge(
                                TextStyle(brush = Brush.horizontalGradient(AuraGradientColors))
                            )
                        )
                    }

                    ThemeModeButton(
                        currentMode = themeMode,
                        onSelectMode = onThemeModeChange
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Profile Header Card (Edit Profile at top-right corner, clickable Lv badge -> Wealth Level)
                GlassCard(contentPadding = PaddingValues(16.dp)) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(end = 36.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AvatarWithFrame(
                                name = profile.name.ifBlank { "Aura User" },
                                avatarIndex = profile.avatarIndex,
                                svgaSource = equippedFrameSvga,
                                size = 104.dp,
                                frameColors = equippedFrameColors,
                                avatarUrl = profile.avatarUrl
                            )

                            Spacer(modifier = Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = profile.name.ifBlank { "Aura User" },
                                    style = MaterialTheme.typography.titleLarge,
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Spacer(modifier = Modifier.height(6.dp))

                                val currentTier = ProfileStoreData.wealthLevels.lastOrNull { it.level <= profile.level }
                                    ?: ProfileStoreData.wealthLevels.first()
                                val nextTier = ProfileStoreData.wealthLevels.firstOrNull { it.level > profile.level }
                                val progressFraction = if (nextTier != null) {
                                    val span = (nextTier.requiredXp - currentTier.requiredXp).coerceAtLeast(1)
                                    ((profile.wealthXp - currentTier.requiredXp).toFloat() / span).coerceIn(0.08f, 1f)
                                } else {
                                    1f
                                }
                                val progressText = if (nextTier != null) {
                                    "${profile.wealthXp}/${nextTier.requiredXp}"
                                } else {
                                    "MAX"
                                }

                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable {
                                            clipboardManager.setText(AnnotatedString(profile.uid))
                                            Toast
                                                .makeText(
                                                    context,
                                                    "UID copied: ${profile.uid}",
                                                    Toast.LENGTH_SHORT
                                                )
                                                .show()
                                        },
                                    shape = RoundedCornerShape(50),
                                    color = colors.statContainerBackground,
                                    border = BorderStroke(1.dp, colors.accentPurple.copy(alpha = 0.45f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "UID: ${profile.uid}",
                                            color = colors.textPrimary,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Icon(
                                            imageVector = Icons.Rounded.ContentCopy,
                                            contentDescription = "Copy UID",
                                            tint = colors.accentPink,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                // Clickable 34dp Wealth Level Pill Badge (Star + Lv.X + Progress on 1 line)
                                Row(
                                    modifier = Modifier
                                        .height(34.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(
                                            brush = Brush.horizontalGradient(listOf(AuraPurple, AuraPink)),
                                            shape = RoundedCornerShape(50)
                                        )
                                        .clickable(onClick = onOpenWealthLevel)
                                        .padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Star,
                                        contentDescription = "Wealth Level",
                                        tint = colors.onGradient,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Lv.${profile.level}",
                                        color = colors.onGradient,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Box(
                                        modifier = Modifier
                                            .width(34.dp)
                                            .height(5.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(colors.onGradient.copy(alpha = 0.28f))
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(progressFraction)
                                                .height(5.dp)
                                                .clip(RoundedCornerShape(50))
                                                .background(colors.onGradient)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = progressText,
                                        color = colors.onGradient.copy(alpha = 0.94f),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }

                                if (profile.bio.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = profile.bio,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.textSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = onEditProfile,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(34.dp)
                                .background(colors.statContainerBackground, CircleShape)
                                .border(1.dp, colors.cardBorder, CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Edit Profile",
                                tint = colors.accentPink,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = colors.divider)
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        SocialStatItem(label = "Followers", count = profile.followers)
                        SocialStatItem(label = "Following", count = profile.following)
                        SocialStatItem(label = "Friends", count = profile.friends)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Compact Wallet + VIP in ONE equal 50/50 row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CompactWalletCard(
                        modifier = Modifier.weight(1f),
                        diamonds = profile.diamonds,
                        onClick = onOpenWallet
                    )
                    CompactVipCard(
                        modifier = Modifier.weight(1f),
                        vipLevel = profile.vipLevel,
                        onClick = onOpenVip
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                MyRoomCard(
                    myRoom = myRoom,
                    onClick = onOpenMyRoom
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Shortcut Grid Card: Shop, Backpack, Data Center, Family + Settings
                GlassCard(
                    cornerRadius = 20.dp,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        ProfileShortcutItem(
                            icon = Icons.Rounded.ShoppingBag,
                            label = appStr("Shop", "शॉप"),
                            accentColor = Color(0xFF22C55E),
                            onClick = onOpenShop
                        )
                        ProfileShortcutItem(
                            icon = Icons.Rounded.Backpack,
                            label = appStr("Backpack", "बैकपैक"),
                            accentColor = AuraPurple,
                            onClick = onOpenBackpack
                        )
                        ProfileShortcutItem(
                            icon = Icons.Rounded.Insights,
                            label = appStr("Data Center", "डेटा सेंटर"),
                            accentColor = AuraCyan,
                            onClick = onOpenDataCenter
                        )
                        ProfileShortcutItem(
                            icon = Icons.Rounded.Groups,
                            label = appStr("Family", "फैमिली"),
                            accentColor = AuraOrange,
                            onClick = onOpenFamily
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        ProfileShortcutItem(
                            icon = Icons.Rounded.Settings,
                            label = appStr("Settings", "सेटिंग्स"),
                            accentColor = AuraPink,
                            onClick = onOpenSettings
                        )
                        Spacer(modifier = Modifier.width(74.dp))
                        Spacer(modifier = Modifier.width(74.dp))
                        Spacer(modifier = Modifier.width(74.dp))
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun CompactWalletCard(
    modifier: Modifier = Modifier,
    diamonds: Int,
    onClick: () -> Unit
) {
    val colors = AuraTheme.colors
    val shape = RoundedCornerShape(18.dp)

    Surface(
        modifier = modifier
            .shadow(
                elevation = if (colors.isDark) 6.dp else 5.dp,
                shape = shape,
                ambientColor = AuraPurple.copy(alpha = 0.18f),
                spotColor = AuraPurple.copy(alpha = 0.20f)
            )
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = Color.Transparent
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xFF1D1538), Color(0xFF391B66), Color(0xFF5A1E6B))
                    )
                )
                .padding(horizontal = 14.dp, vertical = 14.dp)
        ) {
            Text(
                text = appStr("Wallet", "वॉलेट"),
                color = colors.onGradient.copy(alpha = 0.90f),
                style = MaterialTheme.typography.labelLarge
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Diamond,
                    contentDescription = "Diamonds",
                    tint = AuraCyan,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = diamonds.toString(),
                    color = colors.onGradient,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun CompactVipCard(
    modifier: Modifier = Modifier,
    vipLevel: Int,
    onClick: () -> Unit
) {
    val colors = AuraTheme.colors
    val shape = RoundedCornerShape(18.dp)

    Surface(
        modifier = modifier
            .shadow(
                elevation = if (colors.isDark) 6.dp else 5.dp,
                shape = shape,
                ambientColor = AuraPurple.copy(alpha = 0.16f),
                spotColor = AuraPurple.copy(alpha = 0.18f)
            )
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = Color.Transparent
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(listOf(Color(0xFF47331D), Color(0xFF8C6226)))
                )
                .padding(horizontal = 14.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "VIP",
                    color = colors.onGradient.copy(alpha = 0.90f),
                    style = MaterialTheme.typography.labelLarge
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (vipLevel > 0) "VIP $vipLevel" else appStr("Not obtained", "प्राप्त नहीं"),
                    color = colors.onGradient,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(colors.onGradient.copy(alpha = 0.18f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.WorkspacePremium,
                    contentDescription = "VIP",
                    tint = colors.onGradient,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

@Composable
private fun MyRoomCard(
    myRoom: LiveRoom?,
    onClick: () -> Unit
) {
    val colors = AuraTheme.colors
    GlassCard(
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(
                            brush = AuraHorizontalBrush,
                            shape = RoundedCornerShape(14.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MeetingRoom,
                        contentDescription = "My Room",
                        tint = colors.onGradient,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = appStr("My Room", "मेरा रूम"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                        if (myRoom?.isLive == true) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .background(Color(0xFF22C55E), CircleShape)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (myRoom != null) {
                            "${myRoom.name} • UID: ${myRoom.uid}"
                        } else {
                            appStr(
                                "Create your permanent voice room",
                                "अपना स्थायी वॉइस रूम बनाएं"
                            )
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(AuraHorizontalBrush)
                    .clickable(onClick = onClick)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (myRoom != null) {
                        appStr("Enter My Room", "मेरे रूम में जाएं")
                    } else {
                        appStr("Create Room", "रूम बनाएं")
                    },
                    color = colors.onGradient,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun ProfileShortcutItem(
    icon: ImageVector,
    label: String,
    accentColor: Color,
    onClick: () -> Unit
) {
    val colors = AuraTheme.colors
    Column(
        modifier = Modifier
            .width(74.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .background(
                    color = accentColor.copy(alpha = if (colors.isDark) 0.18f else 0.12f),
                    shape = RoundedCornerShape(14.dp)
                )
                .border(
                    width = 1.dp,
                    color = accentColor.copy(alpha = 0.38f),
                    shape = RoundedCornerShape(14.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accentColor,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun ThemeModeButton(
    currentMode: AppThemeMode,
    onSelectMode: (AppThemeMode) -> Unit
) {
    val colors = AuraTheme.colors
    var expanded by remember { mutableStateOf(false) }

    fun iconFor(mode: AppThemeMode): ImageVector = when (mode) {
        AppThemeMode.DARK -> Icons.Rounded.DarkMode
        AppThemeMode.LIGHT -> Icons.Rounded.LightMode
        AppThemeMode.SYSTEM -> Icons.Rounded.BrightnessAuto
    }

    Box {
        Surface(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .clickable { expanded = true },
            shape = RoundedCornerShape(50),
            color = colors.cardBackground,
            shadowElevation = if (colors.isDark) 0.dp else 4.dp,
            border = BorderStroke(1.dp, colors.cardBorder)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = iconFor(currentMode),
                    contentDescription = "Theme Mode",
                    tint = colors.accentPink,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = currentMode.label,
                    color = colors.textPrimary,
                    style = MaterialTheme.typography.labelMedium
                )
                Spacer(modifier = Modifier.width(2.dp))
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = colors.textSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = colors.surface
        ) {
            AppThemeMode.entries.forEach { mode ->
                val isSelected = mode == currentMode
                DropdownMenuItem(
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = mode.label,
                                color = if (isSelected) colors.accentPink else colors.textPrimary,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.weight(1f)
                            )
                            if (isSelected) {
                                Spacer(modifier = Modifier.width(12.dp))
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = colors.accentPink,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = iconFor(mode),
                            contentDescription = null,
                            tint = if (isSelected) colors.accentPink else colors.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    onClick = {
                        expanded = false
                        onSelectMode(mode)
                    }
                )
            }
        }
    }
}

@Composable
private fun SocialStatItem(label: String, count: Int) {
    val colors = AuraTheme.colors
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.titleLarge,
            color = colors.textPrimary,
            fontWeight = FontWeight.ExtraBold
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary
        )
    }
}
