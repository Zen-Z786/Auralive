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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Backpack
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storefront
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
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.auralive.app.data.AppIconManager
import com.auralive.app.data.AppThemeMode
import com.auralive.app.data.ProfileStoreData
import com.auralive.app.data.UserProfile
import com.auralive.app.data.appStr
import com.auralive.app.ui.components.AuraBackground
import com.auralive.app.ui.components.DynamicAppIcon
import com.auralive.app.ui.components.WealthLevelIconBadge
import com.auralive.app.ui.components.AuraBottomNavBar
import com.auralive.app.ui.components.AuraLogo
import com.auralive.app.ui.components.AvatarWithFrame
import com.auralive.app.ui.components.BottomNavTab
import com.auralive.app.ui.components.GlassCard
import com.auralive.app.ui.components.WealthLevelIconBadge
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
    themeMode: AppThemeMode,
    unreadMessagesCount: Int,
    onThemeModeChange: (AppThemeMode) -> Unit,
    onHomeClick: () -> Unit,
    onDiscoverClick: () -> Unit,
    onMessagesClick: () -> Unit,
    onEditProfile: () -> Unit,
    onOpenWealthLevel: () -> Unit,
    onOpenWallet: () -> Unit,
    onOpenVip: () -> Unit,
    onOpenShop: () -> Unit,
    onOpenBackpack: () -> Unit,
    onOpenDataCenter: () -> Unit,
    onOpenFamily: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenMyProfileWall: () -> Unit = {},
    isSeller: Boolean = false,
    sellerCoinBalance: Long = 0L,
    onOpenSellerPanel: () -> Unit = {},
    onOpenCoinHistory: () -> Unit = {}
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
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable(onClick = onOpenMyProfileWall)
                            ) {
                                AvatarWithFrame(
                                    name = profile.name.ifBlank { "Aura User" },
                                    avatarIndex = profile.avatarIndex,
                                    svgaSource = equippedFrameSvga,
                                    size = 104.dp,
                                    frameColors = equippedFrameColors,
                                    avatarUrl = profile.avatarUrl
                                )
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = profile.name.ifBlank { "Aura User" },
                                        style = MaterialTheme.typography.titleLarge,
                                        color = colors.textPrimary,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Spacer(modifier = Modifier.height(6.dp))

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

                                // Clean clickable Wealth Level badge only (no pink/purple pill background)
                                WealthLevelIconBadge(
                                    level = profile.level,
                                    compact = false,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable(onClick = onOpenWealthLevel)
                                )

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

                        val editIconRev = AppIconManager.iconRevision
                        val hasCustomEditIcon = remember(editIconRev) {
                            AppIconManager.resolve("profile_edit", listOf("edit_profile")) != null
                        }
                        IconButton(
                            onClick = onEditProfile,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(34.dp)
                                .then(
                                    if (hasCustomEditIcon) Modifier
                                    else Modifier
                                        .background(colors.statContainerBackground, CircleShape)
                                        .border(1.dp, colors.cardBorder, CircleShape)
                                )
                        ) {
                            DynamicAppIcon(
                                slotKey = "profile_edit",
                                aliases = listOf("edit_profile"),
                                fallbackVector = Icons.Rounded.Edit,
                                contentDescription = "Edit Profile",
                                tint = colors.accentPink,
                                modifier = Modifier.size(17.dp),
                                remoteModifier = Modifier.size(28.dp)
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
                        coins = profile.coins,
                        onClick = onOpenWallet
                    )
                    CompactVipCard(
                        modifier = Modifier.weight(1f),
                        vipLevel = profile.vipLevel,
                        onClick = onOpenVip
                    )
                }

                if (isSeller) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(onClick = onOpenSellerPanel),
                        shape = RoundedCornerShape(18.dp),
                        color = Color.Transparent,
                        border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.65f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color(0xFF332007), Color(0xFF5C3A0B), Color(0xFF2B1B06))
                                    )
                                )
                                .padding(horizontal = 16.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .background(Color(0xFFFACC15).copy(alpha = 0.18f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Storefront,
                                    contentDescription = "Seller Panel",
                                    tint = Color(0xFFFACC15),
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Seller Panel",
                                    color = Color.White,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "Coin bechein aur bikri dekhein",
                                    color = Color.White.copy(alpha = 0.72f),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0xFFFACC15).copy(alpha = 0.22f),
                                border = BorderStroke(0.8.dp, Color(0xFFFACC15).copy(alpha = 0.6f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MonetizationOn,
                                        contentDescription = null,
                                        tint = Color(0xFFFACC15),
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "$sellerCoinBalance",
                                        color = Color(0xFFFDE047),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = Color(0xFFFDE047)
                            )
                        }
                    }
                }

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
                            slotKey = "profile_shop",
                            aliases = listOf("shop"),
                            icon = Icons.Rounded.ShoppingBag,
                            label = appStr("Shop", "शॉप"),
                            accentColor = Color(0xFF22C55E),
                            onClick = onOpenShop
                        )
                        ProfileShortcutItem(
                            slotKey = "profile_backpack",
                            aliases = listOf("backpack", "bag"),
                            icon = Icons.Rounded.Backpack,
                            label = appStr("Backpack", "बैकपैक"),
                            accentColor = AuraPurple,
                            onClick = onOpenBackpack
                        )
                        ProfileShortcutItem(
                            slotKey = "profile_data_center",
                            aliases = listOf("data_center", "analytics"),
                            icon = Icons.Rounded.Insights,
                            label = appStr("Data Center", "डेटा सेंटर"),
                            accentColor = AuraCyan,
                            onClick = onOpenDataCenter
                        )
                        ProfileShortcutItem(
                            slotKey = "profile_family",
                            aliases = listOf("family"),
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
                            slotKey = "profile_settings",
                            aliases = listOf("settings"),
                            icon = Icons.Rounded.Settings,
                            label = appStr("Settings", "सेटिंग्स"),
                            accentColor = AuraPink,
                            onClick = onOpenSettings
                        )
                        ProfileShortcutItem(
                            slotKey = "profile_coin_history",
                            aliases = listOf("coin_history", "history"),
                            icon = Icons.Rounded.ReceiptLong,
                            label = appStr("Coin History", "कॉइन हिस्ट्री"),
                            accentColor = Color(0xFFF59E0B),
                            onClick = onOpenCoinHistory
                        )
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
    coins: Long,
    onClick: () -> Unit
) {
    val colors = AuraTheme.colors
    val shape = RoundedCornerShape(18.dp)
    val iconRev = AppIconManager.iconRevision
    val hasBannerIcon = remember(iconRev) {
        AppIconManager.resolve("profile_wallet", listOf("wallet")) != null
    }
    val cardTextShadow = if (hasBannerIcon) {
        Shadow(color = Color.Black.copy(alpha = 0.85f), offset = Offset(0f, 1.5f), blurRadius = 5f)
    } else null

    Surface(
        modifier = modifier
            .height(78.dp)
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
        Box(modifier = Modifier.fillMaxSize()) {
            if (hasBannerIcon) {
                DynamicAppIcon(
                    slotKey = "profile_wallet",
                    aliases = listOf("wallet"),
                    fallbackVector = Icons.Rounded.MonetizationOn,
                    contentDescription = "Wallet",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xA6000000), Color(0x33000000), Color.Transparent)
                            )
                        )
                )
            } else {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF1D1538), Color(0xFF391B66), Color(0xFF5A1E6B))
                            )
                        )
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 13.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = appStr("Wallet", "वॉलेट"),
                    color = colors.onGradient.copy(alpha = 0.94f),
                    style = MaterialTheme.typography.labelLarge.merge(TextStyle(shadow = cardTextShadow))
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.MonetizationOn,
                        contentDescription = "Coins",
                        tint = Color(0xFFF59E0B),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = coins.toString(),
                        color = colors.onGradient,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(shadow = cardTextShadow)
                    )
                }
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
    val iconRev = AppIconManager.iconRevision
    val hasBannerIcon = remember(iconRev) {
        AppIconManager.resolve("profile_vip", listOf("vip")) != null
    }
    val cardTextShadow = if (hasBannerIcon) {
        Shadow(color = Color.Black.copy(alpha = 0.85f), offset = Offset(0f, 1.5f), blurRadius = 5f)
    } else null

    Surface(
        modifier = modifier
            .height(78.dp)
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
        Box(modifier = Modifier.fillMaxSize()) {
            if (hasBannerIcon) {
                DynamicAppIcon(
                    slotKey = "profile_vip",
                    aliases = listOf("vip"),
                    fallbackVector = Icons.Rounded.WorkspacePremium,
                    contentDescription = "VIP",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xA6000000), Color(0x33000000), Color.Transparent)
                            )
                        )
                )
            } else {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.horizontalGradient(listOf(Color(0xFF47331D), Color(0xFF8C6226)))
                        )
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 13.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "VIP",
                        color = colors.onGradient.copy(alpha = 0.94f),
                        style = MaterialTheme.typography.labelLarge.merge(TextStyle(shadow = cardTextShadow))
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (vipLevel > 0) "VIP $vipLevel" else appStr("Not obtained", "प्राप्त नहीं"),
                        color = colors.onGradient,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(shadow = cardTextShadow)
                    )
                }
                if (!hasBannerIcon) {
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
    }
}

@Composable
private fun ProfileShortcutItem(
    slotKey: String,
    aliases: List<String>,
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
        val shortcutRev = AppIconManager.iconRevision
        val hasCustomShortcut = remember(slotKey, aliases, shortcutRev) {
            AppIconManager.resolve(slotKey, aliases) != null
        }
        Box(
            modifier = Modifier
                .size(46.dp)
                .then(
                    if (hasCustomShortcut) Modifier
                    else Modifier
                        .background(
                            color = accentColor.copy(alpha = if (colors.isDark) 0.18f else 0.12f),
                            shape = RoundedCornerShape(14.dp)
                        )
                        .border(
                            width = 1.dp,
                            color = accentColor.copy(alpha = 0.38f),
                            shape = RoundedCornerShape(14.dp)
                        )
                ),
            contentAlignment = Alignment.Center
        ) {
            DynamicAppIcon(
                slotKey = slotKey,
                aliases = aliases,
                fallbackVector = icon,
                contentDescription = label,
                tint = accentColor,
                modifier = Modifier.size(24.dp),
                remoteModifier = Modifier.size(42.dp)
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
