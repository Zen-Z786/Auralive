package com.auralive.app.ui.screens

import android.widget.Toast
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Castle
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.PersonOff
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SentimentSatisfiedAlt
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.auralive.app.data.ProfileStoreData
import com.auralive.app.data.R2VipAsset
import com.auralive.app.data.UserProfile
import com.auralive.app.data.VipFeaturePrivilege
import com.auralive.app.data.VipStylePrivilege
import com.auralive.app.data.VipTier
import com.auralive.app.ui.components.AlphaMaskMp4Player
import com.auralive.app.ui.components.AlphaVideoScaleMode
import com.auralive.app.ui.components.AvatarWithFrame
import com.auralive.app.ui.components.EntryVideoThumbImage
import com.auralive.app.ui.components.SvgaFrameView
import com.auralive.app.ui.components.SvgaStaticIcon
import java.text.NumberFormat
import java.util.Locale

private val NobleGoldLight = Color(0xFFFDF0B3)
private val NobleGold = Color(0xFFE5B95C)
private val NobleGoldDeep = Color(0xFFB5802B)
private val NobleTextMuted = Color(0xFFB8A99A)

private data class VipVisualTheme(
    val heroTop: Color,
    val heroMid: Color,
    val bodyTop: Color,
    val bodyBottom: Color,
    val crestAccent: Color,
    val trimBorder: Color,
    val bottomBarBg: Color,
    val priceText: String,
    val isSpecialEvent: Boolean = false
)

private fun visualThemeFor(level: Int): VipVisualTheme = when (level) {
    1 -> VipVisualTheme(
        heroTop = Color(0xFF3E1C0A),
        heroMid = Color(0xFF6B3212),
        bodyTop = Color(0xFF230C06),
        bodyBottom = Color(0xFF150603),
        crestAccent = Color(0xFFF59E0B),
        trimBorder = Color(0xFFE5A46A),
        bottomBarBg = Color(0xFF42170C),
        priceText = "100000/30 Day"
    )
    2 -> VipVisualTheme(
        heroTop = Color(0xFF1B244B),
        heroMid = Color(0xFF2E3E7A),
        bodyTop = Color(0xFF121836),
        bodyBottom = Color(0xFF0B0F24),
        crestAccent = Color(0xFF60A5FA),
        trimBorder = Color(0xFF93C5FD),
        bottomBarBg = Color(0xFF182252),
        priceText = "400000/30 Day"
    )
    3 -> VipVisualTheme(
        heroTop = Color(0xFF28330C),
        heroMid = Color(0xFF4C5E14),
        bodyTop = Color(0xFF1C2307),
        bodyBottom = Color(0xFF111604),
        crestAccent = Color(0xFFA3E635),
        trimBorder = Color(0xFFEAB308),
        bottomBarBg = Color(0xFF2E390B),
        priceText = "800000/30 Day"
    )
    4 -> VipVisualTheme(
        heroTop = Color(0xFF072E26),
        heroMid = Color(0xFF0D5244),
        bodyTop = Color(0xFF06211B),
        bodyBottom = Color(0xFF031410),
        crestAccent = Color(0xFF2DD4BF),
        trimBorder = Color(0xFFFBBF24),
        bottomBarBg = Color(0xFF09362C),
        priceText = "2800000/30 Day"
    )
    5 -> VipVisualTheme(
        heroTop = Color(0xFF300B42),
        heroMid = Color(0xFF561472),
        bodyTop = Color(0xFF21072D),
        bodyBottom = Color(0xFF14041C),
        crestAccent = Color(0xFFC084FC),
        trimBorder = Color(0xFFFACC15),
        bottomBarBg = Color(0xFF340C47),
        priceText = "6000000/30 Day"
    )
    6 -> VipVisualTheme(
        heroTop = Color(0xFF0A204E),
        heroMid = Color(0xFF143E8E),
        bodyTop = Color(0xFF081636),
        bodyBottom = Color(0xFF050E24),
        crestAccent = Color(0xFF38BDF8),
        trimBorder = Color(0xFFFACC15),
        bottomBarBg = Color(0xFF0B2356),
        priceText = "10000000/30 Day"
    )
    else -> VipVisualTheme(
        heroTop = Color(0xFF470B0E),
        heroMid = Color(0xFF7D1519),
        bodyTop = Color(0xFF2D0608),
        bodyBottom = Color(0xFF1B0305),
        crestAccent = Color(0xFFF87171),
        trimBorder = Color(0xFFFACC15),
        bottomBarBg = Color(0xFF4D0E12),
        priceText = "Special event",
        isSpecialEvent = true
    )
}

private fun fmtNum(v: Long): String = NumberFormat.getNumberInstance(Locale.US).format(v)

@Composable
fun VipScreen(
    profile: UserProfile,
    onBack: () -> Unit,
    onOpenWallet: () -> Unit,
    onEquipFrame: (String) -> Unit,
    onEquipBubble: (String) -> Unit,
    onUpdateVipSettings: (hideBadge: Boolean?, showEntryAnnouncement: Boolean?) -> Unit,
    onClaimDailyBonus: (bonusDiamonds: Int) -> Unit
) {
    val context = LocalContext.current
    var selectedLevel by remember { mutableIntStateOf(profile.vipLevel.coerceIn(1, 7)) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showHelpDialog by remember { mutableStateOf(false) }
    var previewStyle by remember { mutableStateOf<VipStylePrivilege?>(null) }
    var selectedFeature by remember { mutableStateOf<VipFeaturePrivilege?>(null) }
    val catalogRev = ProfileStoreData.catalogRevision

    LaunchedEffect(Unit) {
        ProfileStoreData.ensureRemoteCatalogLoaded(forceRefresh = true)
    }

    val selectedTier = ProfileStoreData.vipTiers.first { it.level == selectedLevel }
    val theme = remember(selectedLevel) { visualThemeFor(selectedLevel) }
    val isCurrentActiveVip = profile.vipLevel > 0 && profile.vipLevel == selectedTier.level
    val isOwned = profile.ownedVipLevels.contains(selectedTier.level) ||
        profile.vipLevel >= selectedTier.level ||
        profile.noblePoints >= selectedTier.requiredNoblePoints

    val vipFrameItem = remember(selectedTier.frameItemId, catalogRev) {
        ProfileStoreData.frameItemById(selectedTier.frameItemId)
    }
    val vipFrameColors = remember(vipFrameItem) {
        vipFrameItem?.colorHexList?.map { Color(it) }
    }
    val goldPillBrush = remember {
        Brush.horizontalGradient(listOf(NobleGoldLight, NobleGold, NobleGoldDeep))
    }

    val unlockedStylesCount = remember(selectedLevel) {
        ProfileStoreData.vipStylePrivileges.count { selectedLevel >= it.minVipLevel }
    }
    val totalStylesCount = ProfileStoreData.vipStylePrivileges.size
    val unlockedFeaturesCount = remember(selectedLevel) {
        ProfileStoreData.vipFeaturePrivileges.count { selectedLevel >= it.minVipLevel }
    }
    val totalFeaturesCount = ProfileStoreData.vipFeaturePrivileges.size
    val remainingToActivate = (selectedTier.requiredNoblePoints - profile.noblePoints).coerceAtLeast(0L)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(theme.bodyTop, theme.bodyBottom)))
    ) {
        // Subtle royal lattice filigree pattern behind body
        LatticePatternBackground(
            tint = theme.crestAccent.copy(alpha = 0.055f),
            modifier = Modifier.fillMaxSize()
        )

        Column(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                // 1. Palace Hero + Curved Arc Selector + Ornate Wing Divider
                item {
                    VipPalaceHeroSection(
                        selectedLevel = selectedLevel,
                        tier = selectedTier,
                        theme = theme,
                        isOwned = isOwned,
                        profile = profile,
                        catalogRev = catalogRev,
                        frameAssetName = vipFrameItem?.frameAssetName,
                        frameColors = vipFrameColors,
                        onBack = onBack,
                        onOpenSettings = { showSettingsDialog = true },
                        onOpenHelp = { showHelpDialog = true },
                        onSelectLevel = { selectedLevel = it }
                    )
                }

                // 2. Identification 6/6 Section Title
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    VipCrownSectionHeader(
                        title = "Identification$unlockedStylesCount/$totalStylesCount",
                        accentColor = theme.trimBorder
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }

                // 3. Identification 3x2 Grid (6 floating items)
                val idRows = ProfileStoreData.vipStylePrivileges.chunked(3)
                items(idRows.size) { rowIdx ->
                    val rowItems = idRows[rowIdx]
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowItems.forEach { priv ->
                            VipIdentificationTile(
                                privilege = priv,
                                selectedTier = selectedTier,
                                theme = theme,
                                profile = profile,
                                frameAssetName = vipFrameItem?.frameAssetName,
                                frameColors = vipFrameColors,
                                modifier = Modifier.weight(1f),
                                onClick = { previewStyle = priv }
                            )
                        }
                        repeat(3 - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }

                // 4. Exclusive Privileges X/15 Section Title
                item {
                    Spacer(modifier = Modifier.height(14.dp))
                    VipCrownSectionHeader(
                        title = "Exclusive Privileges$unlockedFeaturesCount/$totalFeaturesCount",
                        accentColor = theme.trimBorder
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }

                // 5. Exclusive Privileges 3x5 Grid (15 circular medallions)
                val featRows = ProfileStoreData.vipFeaturePrivileges.chunked(3)
                items(featRows.size) { rowIdx ->
                    val rowItems = featRows[rowIdx]
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowItems.forEach { feat ->
                            val unlocked = selectedLevel >= feat.minVipLevel
                            VipPrivilegeCircleTile(
                                feature = feat,
                                unlocked = unlocked,
                                accentColor = theme.trimBorder,
                                badgeFill = theme.heroTop,
                                modifier = Modifier.weight(1f),
                                onClick = { selectedFeature = feat }
                            )
                        }
                        repeat(3 - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            // Bottom Sticky Price / Action Bar (themed per tier + existing Equip & Recharge actions)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = theme.bottomBarBg,
                border = BorderStroke(0.8.dp, theme.trimBorder.copy(alpha = 0.35f))
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    LatticePatternBackground(
                        tint = theme.trimBorder.copy(alpha = 0.08f),
                        modifier = Modifier.matchParentSize()
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!theme.isSpecialEvent) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.radialGradient(
                                            listOf(Color(0xFFFEF08A), Color(0xFFF59E0B), Color(0xFFB45309))
                                        )
                                    )
                                    .border(1.dp, Color(0xFFFEF9C3), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = null,
                                    tint = Color(0xFF78350F),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = theme.priceText,
                                color = Color(0xFFFDE047),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isOwned) {
                                    "VIP${selectedTier.level} Active ✓ • NP ${fmtNum(profile.noblePoints)}"
                                } else {
                                    "Need ${fmtNum(remainingToActivate)} more Noble Pts"
                                },
                                color = Color.White.copy(alpha = 0.72f),
                                fontSize = 11.sp
                            )
                        }

                        if (isCurrentActiveVip) {
                            val frameEquipped = profile.equippedFrameId == selectedTier.frameItemId
                            Surface(
                                modifier = Modifier
                                    .padding(end = 8.dp)
                                    .clip(RoundedCornerShape(50))
                                    .clickable {
                                        onEquipFrame(selectedTier.frameItemId)
                                        Toast.makeText(
                                            context,
                                            if (frameEquipped) "Frame removed" else "VIP${selectedTier.level} frame equipped!",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    },
                                shape = RoundedCornerShape(50),
                                color = Color.Black.copy(alpha = 0.35f),
                                border = BorderStroke(1.dp, NobleGold)
                            ) {
                                Text(
                                    text = if (frameEquipped) "Equipped ✓" else "Equip",
                                    color = NobleGoldLight,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(goldPillBrush)
                                .clickable {
                                    if (theme.isSpecialEvent && !isOwned) {
                                        showHelpDialog = true
                                    } else {
                                        onOpenWallet()
                                    }
                                }
                                .padding(horizontal = 18.dp, vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (theme.isSpecialEvent && !isOwned) "Details" else "Recharge",
                                color = Color(0xFF3A2406),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }
    }

    // Identification Preview & Equip Dialog (supports live MP4 alpha-mask, SVGA, PNG)
    previewStyle?.let { priv ->
        val styleUnlocked = isOwned && selectedLevel >= priv.minVipLevel
        val canEquipThisTier = isCurrentActiveVip && selectedLevel >= priv.minVipLevel
        val isFrameCard = priv.id == "style_tiara"
        val isBubbleCard = priv.id == "style_chat_skin"
        AlertDialog(
            onDismissRequest = { previewStyle = null },
            containerColor = theme.bodyTop,
            titleContentColor = NobleGoldLight,
            textContentColor = Color.White,
            title = { Text(priv.title, fontWeight = FontWeight.ExtraBold) },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    VipIdentificationPreviewContent(
                        priv = priv,
                        selectedTier = selectedTier,
                        theme = theme,
                        profile = profile,
                        frameAssetName = vipFrameItem?.frameAssetName,
                        frameColors = vipFrameColors,
                        playLiveVideo = true
                    )
                    Text(
                        text = priv.subtitle,
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = if (styleUnlocked) {
                            "Unlocked with VIP${selectedTier.level}!"
                        } else {
                            "Recharge ${fmtNum(remainingToActivate)} more Noble Points to unlock VIP${selectedTier.level}"
                        },
                        color = NobleGold,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }
            },
            confirmButton = {
                when {
                    canEquipThisTier && isFrameCard -> {
                        Button(
                            onClick = {
                                onEquipFrame(selectedTier.frameItemId)
                                previewStyle = null
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NobleGold,
                                contentColor = Color(0xFF3A2406)
                            )
                        ) {
                            Text(
                                if (profile.equippedFrameId == selectedTier.frameItemId) "Remove Frame" else "Equip Frame",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    canEquipThisTier && isBubbleCard -> {
                        val effectiveBubbleId = remember(selectedTier.level, catalogRev) {
                            ProfileStoreData.shopItemById("vip_bubble_${selectedTier.level}")?.id
                                ?: selectedTier.bubbleItemId
                        }
                        Button(
                            onClick = {
                                onEquipBubble(effectiveBubbleId)
                                previewStyle = null
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NobleGold,
                                contentColor = Color(0xFF3A2406)
                            )
                        ) {
                            Text(
                                if (profile.equippedBubbleId == effectiveBubbleId) "Remove Bubble" else "Equip Bubble",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    !isOwned -> {
                        Button(
                            onClick = {
                                previewStyle = null
                                onOpenWallet()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NobleGold,
                                contentColor = Color(0xFF3A2406)
                            )
                        ) {
                            Text("Recharge", fontWeight = FontWeight.Bold)
                        }
                    }
                    else -> {
                        TextButton(onClick = { previewStyle = null }) {
                            Text("Close", color = NobleGold)
                        }
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { previewStyle = null }) {
                    Text("Close", color = NobleTextMuted)
                }
            }
        )
    }

    // Exclusive Privilege Info / Quick Action Dialog
    selectedFeature?.let { feat ->
        val featUnlocked = isOwned && selectedLevel >= feat.minVipLevel
        val isBirthdayOrDaily = feat.id == "feat_birthday_gift"
        val isInvisibility = feat.id == "feat_invisibility"
        AlertDialog(
            onDismissRequest = { selectedFeature = null },
            containerColor = theme.bodyTop,
            titleContentColor = NobleGoldLight,
            textContentColor = Color.White,
            title = { Text(feat.title, fontWeight = FontWeight.ExtraBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = feat.description,
                        color = Color.White.copy(alpha = 0.88f),
                        fontSize = 13.sp
                    )
                    Text(
                        text = if (selectedLevel >= feat.minVipLevel) {
                            if (isOwned) "Active on your account (VIP${selectedLevel})"
                            else "Included in VIP${selectedLevel} (requires VIP${feat.minVipLevel}+)"
                        } else {
                            "Unlocks at VIP${feat.minVipLevel} & above"
                        },
                        color = NobleGold,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            confirmButton = {
                when {
                    featUnlocked && isBirthdayOrDaily -> {
                        Button(
                            onClick = {
                                onClaimDailyBonus(selectedTier.dailyBonusDiamonds)
                                selectedFeature = null
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NobleGold,
                                contentColor = Color(0xFF3A2406)
                            )
                        ) {
                            Text("Claim +${selectedTier.dailyBonusDiamonds} 💎", fontWeight = FontWeight.Bold)
                        }
                    }
                    featUnlocked && isInvisibility -> {
                        Button(
                            onClick = {
                                selectedFeature = null
                                showSettingsDialog = true
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NobleGold,
                                contentColor = Color(0xFF3A2406)
                            )
                        ) {
                            Text("Privacy Settings", fontWeight = FontWeight.Bold)
                        }
                    }
                    !isOwned -> {
                        Button(
                            onClick = {
                                selectedFeature = null
                                onOpenWallet()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NobleGold,
                                contentColor = Color(0xFF3A2406)
                            )
                        ) {
                            Text("Recharge", fontWeight = FontWeight.Bold)
                        }
                    }
                    else -> {
                        TextButton(onClick = { selectedFeature = null }) {
                            Text("Done", color = NobleGold)
                        }
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedFeature = null }) {
                    Text("Close", color = NobleTextMuted)
                }
            }
        )
    }

    // Noble Privilege Settings Dialog
    if (showSettingsDialog) {
        AlertDialog(
            onDismissRequest = { showSettingsDialog = false },
            containerColor = theme.bodyTop,
            titleContentColor = NobleGoldLight,
            textContentColor = Color.White,
            title = { Text("VIP Privilege Settings", fontWeight = FontWeight.ExtraBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Hide VIP Badge (Invisibility)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("Visit rooms without showing VIP badge", color = NobleTextMuted, fontSize = 11.sp)
                        }
                        Switch(
                            checked = profile.vipHideBadge,
                            onCheckedChange = { onUpdateVipSettings(it, null) },
                            colors = SwitchDefaults.colors(checkedThumbColor = theme.bodyBottom, checkedTrackColor = NobleGold)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Royal Entrance Announcement", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("Show entrance banner when joining rooms", color = NobleTextMuted, fontSize = 11.sp)
                        }
                        Switch(
                            checked = profile.vipShowEntryAnnouncement,
                            onCheckedChange = { onUpdateVipSettings(null, it) },
                            colors = SwitchDefaults.colors(checkedThumbColor = theme.bodyBottom, checkedTrackColor = NobleGold)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSettingsDialog = false }) {
                    Text("Done", color = NobleGold, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    // Help (?) Rules Dialog
    if (showHelpDialog) {
        AlertDialog(
            onDismissRequest = { showHelpDialog = false },
            containerColor = theme.bodyTop,
            titleContentColor = NobleGoldLight,
            textContentColor = Color.White,
            title = { Text("How VIP Works", fontWeight = FontWeight.ExtraBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "• Every 1 Coin recharged grants ${ProfileStoreData.NOBLE_POINTS_PER_DIAMOND} Noble Point.",
                        color = NobleGoldLight,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "• Crossing each tier's Noble Points unlocks VIP perks automatically (VIP7 also unlocks via Special Event):",
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                    ProfileStoreData.vipTiers.forEach { t ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("VIP${t.level} (${t.rankTitle})", color = NobleGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text("${fmtNum(t.requiredNoblePoints)} NP", color = Color.White, fontSize = 12.sp)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showHelpDialog = false }) {
                    Text("Got it", color = NobleGold, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun LatticePatternBackground(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val step = 34.dp.toPx()
        var y = 0f
        while (y < size.height + step) {
            var x = 0f
            while (x < size.width + step) {
                drawCircle(
                    color = tint,
                    radius = step * 0.48f,
                    center = Offset(x, y),
                    style = Stroke(width = 1.dp.toPx())
                )
                x += step
            }
            y += step * 0.86f
        }
    }
}

@Composable
private fun VipPalaceHeroSection(
    selectedLevel: Int,
    tier: VipTier,
    theme: VipVisualTheme,
    isOwned: Boolean,
    profile: UserProfile,
    catalogRev: Int,
    frameAssetName: String?,
    frameColors: List<Color>?,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenHelp: () -> Unit,
    onSelectLevel: (Int) -> Unit
) {
    val nameplateAsset = remember(selectedLevel, catalogRev) {
        ProfileStoreData.vipAssetFor(selectedLevel, "nameplate")
    }
    val frameAsset = remember(selectedLevel, catalogRev) {
        ProfileStoreData.vipAssetFor(selectedLevel, "frame")
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(theme.heroTop, theme.heroMid, theme.bodyTop)
                )
            )
    ) {
        // Radial crown glow in hero center
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(275.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            theme.crestAccent.copy(alpha = 0.42f),
                            theme.heroMid.copy(alpha = 0.16f),
                            Color.Transparent
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar: < | Privileges VIP | settings ?
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }
                Text(
                    text = "Privileges VIP",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onOpenSettings) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "VIP Settings",
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(21.dp)
                    )
                }
                IconButton(onClick = onOpenHelp) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                        contentDescription = "VIP Rules",
                        tint = Color.White,
                        modifier = Modifier.size(23.dp)
                    )
                }
            }

            // Hero Emblem Crest Stage
            Box(
                modifier = Modifier
                    .size(138.dp),
                contentAlignment = Alignment.Center
            ) {
                if (frameAsset != null || !frameAssetName.isNullOrBlank()) {
                    AvatarWithFrame(
                        name = profile.name.ifBlank { "VIP$selectedLevel" },
                        avatarIndex = profile.avatarIndex,
                        svgaSource = frameAsset?.url ?: frameAssetName,
                        size = 112.dp,
                        frameColors = frameColors,
                        avatarUrl = profile.avatarUrl
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(116.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    listOf(theme.crestAccent.copy(alpha = 0.55f), Color.Transparent)
                                )
                            )
                            .border(2.dp, theme.trimBorder, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Rounded.WorkspacePremium,
                                contentDescription = null,
                                tint = theme.trimBorder,
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                text = tier.rankTitle,
                                color = NobleGoldLight,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Metallic VIP1..VIP7 ribbon plate across lower crest
                if (nameplateAsset != null && nameplateAsset.mediaType == "image") {
                    AsyncImage(
                        model = nameplateAsset.url,
                        contentDescription = "VIP$selectedLevel",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .height(34.dp)
                            .width(122.dp)
                    )
                } else {
                    Surface(
                        modifier = Modifier.align(Alignment.BottomCenter),
                        shape = RoundedCornerShape(50),
                        color = theme.heroTop,
                        border = BorderStroke(1.5.dp, theme.trimBorder)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "VIP$selectedLevel",
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontStyle = FontStyle.Italic
                            )
                            if (isOwned) {
                                Spacer(modifier = Modifier.width(5.dp))
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = NobleGoldLight,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Curved Arc Tier Selector Bar (VIP1 .. VIP7)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val path = Path().apply {
                        moveTo(0f, size.height * 0.42f)
                        quadraticTo(
                            size.width / 2f,
                            size.height * 0.08f,
                            size.width,
                            size.height * 0.42f
                        )
                    }
                    drawPath(
                        path = path,
                        brush = Brush.horizontalGradient(
                            listOf(
                                Color.Transparent,
                                theme.trimBorder.copy(alpha = 0.85f),
                                Color.Transparent
                            )
                        ),
                        style = Stroke(width = 1.6.dp.toPx())
                    )
                }

                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(ProfileStoreData.vipTiers, key = { it.level }) { t ->
                        val active = t.level == selectedLevel
                        val tierOwned = profile.ownedVipLevels.contains(t.level) ||
                            profile.vipLevel >= t.level ||
                            profile.noblePoints >= t.requiredNoblePoints
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectLevel(t.level) }
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = if (active) "▼" else "•",
                                color = if (active) Color(0xFFFDE047) else theme.trimBorder.copy(alpha = 0.65f),
                                fontSize = if (active) 11.sp else 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "VIP${t.level}",
                                    color = if (active) Color(0xFFFDE047) else Color.White.copy(alpha = 0.55f),
                                    fontSize = if (active) 16.sp else 13.sp,
                                    fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    fontStyle = FontStyle.Italic
                                )
                                if (tierOwned) {
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = if (active) Color(0xFFFDE047) else theme.trimBorder.copy(alpha = 0.7f),
                                        modifier = Modifier.size(11.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Ornamental Metallic Crest Wing Divider between Hero and Body
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val midY = size.height * 0.55f
                    drawLine(
                        brush = Brush.horizontalGradient(
                            listOf(
                                theme.trimBorder.copy(alpha = 0.25f),
                                theme.trimBorder,
                                theme.trimBorder.copy(alpha = 0.25f)
                            )
                        ),
                        start = Offset(0f, midY),
                        end = Offset(size.width, midY),
                        strokeWidth = 2.dp.toPx()
                    )
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(listOf(theme.heroMid, theme.bodyTop))
                        )
                        .border(1.5.dp, theme.trimBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = theme.trimBorder,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun VipCrownSectionHeader(
    title: String,
    accentColor: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(Brush.horizontalGradient(listOf(Color.Transparent, accentColor.copy(alpha = 0.45f))))
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = "👑", fontSize = 14.sp)
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            color = NobleGoldLight,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.4.sp
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = "👑", fontSize = 14.sp)
        Spacer(modifier = Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(Brush.horizontalGradient(listOf(accentColor.copy(alpha = 0.45f), Color.Transparent)))
        )
    }
}

@Composable
private fun VipIdentificationTile(
    privilege: VipStylePrivilege,
    selectedTier: VipTier,
    theme: VipVisualTheme,
    profile: UserProfile,
    frameAssetName: String?,
    frameColors: List<Color>?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(74.dp),
            contentAlignment = Alignment.Center
        ) {
            VipIdentificationPreviewContent(
                priv = privilege,
                selectedTier = selectedTier,
                theme = theme,
                profile = profile,
                frameAssetName = frameAssetName,
                frameColors = frameColors,
                playLiveVideo = false
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = privilege.title,
            color = Color.White.copy(alpha = 0.88f),
            fontSize = 12.sp,
            lineHeight = 14.sp,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun VipIdentificationPreviewContent(
    priv: VipStylePrivilege,
    selectedTier: VipTier,
    theme: VipVisualTheme,
    profile: UserProfile,
    frameAssetName: String?,
    frameColors: List<Color>?,
    playLiveVideo: Boolean
) {
    val catalogRev = ProfileStoreData.catalogRevision
    val slotKey = when (priv.id) {
        "style_nameplate" -> "nameplate"
        "style_tiara" -> "frame"
        "style_chat_skin" -> "bubble"
        "style_entry_effect" -> "entry"
        "style_gift_tassel" -> "gift_tassel"
        "style_profile_card", "style_card_skin" -> "profile_card"
        else -> ""
    }
    val remoteAsset = remember(selectedTier.level, slotKey, catalogRev) {
        when (slotKey) {
            "profile_card" -> ProfileStoreData.vipProfileCardAssetFor(selectedTier.level)
            "" -> null
            else -> ProfileStoreData.vipAssetFor(selectedTier.level, slotKey)
        }
    }

    if (priv.id == "style_tiara") {
        val frameSz = if (playLiveVideo) 110.dp else 64.dp
        AvatarWithFrame(
            name = profile.name.ifBlank { "VIP" },
            avatarIndex = profile.avatarIndex,
            svgaSource = remoteAsset?.url ?: frameAssetName,
            size = frameSz,
            frameColors = frameColors,
            avatarUrl = profile.avatarUrl
        )
        return
    }

    if (remoteAsset != null) {
        val previewMod = if (playLiveVideo) {
            Modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(14.dp))
        } else {
            Modifier.fillMaxWidth(0.88f).height(66.dp).clip(RoundedCornerShape(10.dp))
        }
        VipAssetPreviewTile(
            asset = remoteAsset,
            playLiveVideo = playLiveVideo,
            modifier = previewMod
        )
        return
    }

    // Tier-themed floating fallbacks when R2 asset isn't uploaded yet for this tier
    when (priv.id) {
        "style_nameplate" -> {
            Surface(
                shape = RoundedCornerShape(50),
                color = theme.heroTop,
                border = BorderStroke(1.3.dp, theme.trimBorder)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "VIP${selectedTier.level}",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontStyle = FontStyle.Italic
                    )
                }
            }
        }
        "style_chat_skin" -> {
            Box(
                modifier = Modifier
                    .width(74.dp)
                    .height(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Brush.verticalGradient(listOf(theme.heroMid, theme.heroTop)))
                    .border(1.5.dp, theme.trimBorder, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text("VIP${selectedTier.level}", color = NobleGoldLight, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
        "style_entry_effect" -> {
            Surface(
                modifier = Modifier.width(86.dp).height(34.dp),
                shape = RoundedCornerShape(50),
                color = Color.Transparent,
                border = BorderStroke(1.2.dp, theme.trimBorder)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.horizontalGradient(listOf(theme.heroMid, theme.crestAccent.copy(alpha = 0.55f), theme.heroTop))),
                    contentAlignment = Alignment.Center
                ) {
                    Text("✨ Entry", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        "style_gift_tassel" -> {
            Row(
                modifier = Modifier
                    .width(88.dp)
                    .height(38.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Brush.horizontalGradient(listOf(theme.heroMid, theme.heroTop)))
                    .border(1.2.dp, theme.trimBorder, RoundedCornerShape(50))
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(theme.crestAccent.copy(alpha = 0.35f))
                        .border(1.dp, theme.trimBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.CardGiftcard, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text("Gift ✨", color = NobleGoldLight, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
        else -> {
            // Distinguished Card fallback
            Box(
                modifier = Modifier
                    .width(64.dp)
                    .height(66.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Brush.verticalGradient(listOf(theme.heroMid, theme.bodyBottom)))
                    .border(1.5.dp, theme.trimBorder, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, tint = theme.trimBorder, modifier = Modifier.size(28.dp))
            }
        }
    }
}

@Composable
private fun VipAssetPreviewTile(
    asset: R2VipAsset,
    playLiveVideo: Boolean,
    modifier: Modifier = Modifier
) {
    when (asset.mediaType) {
        "svga" -> if (playLiveVideo) {
            SvgaFrameView(svgaSource = asset.url, loops = 0, modifier = modifier)
        } else {
            SvgaStaticIcon(
                svgaSource = asset.url,
                fallbackEmoji = "👑",
                fallbackFontSize = 24.sp,
                modifier = modifier
            )
        }
        "video" -> if (playLiveVideo) {
            AlphaMaskMp4Player(
                mp4Source = asset.url,
                fallbackEmoji = "👑",
                withAudio = true,
                isLooping = true,
                scaleMode = AlphaVideoScaleMode.FIT,
                modifier = modifier
            )
        } else {
            EntryVideoThumbImage(
                videoUrl = asset.url,
                fallbackEmoji = "👑",
                modifier = modifier
            )
        }
        else -> AsyncImage(
            model = asset.url,
            contentDescription = asset.name,
            contentScale = ContentScale.Fit,
            modifier = modifier
        )
    }
}

@Composable
private fun VipPrivilegeCircleTile(
    feature: VipFeaturePrivilege,
    unlocked: Boolean,
    accentColor: Color,
    badgeFill: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val ringColor = if (unlocked) Color(0xFFFACC15) else Color(0xFF9CA3AF).copy(alpha = 0.55f)
    val iconTint = if (unlocked) Color(0xFFFACC15) else Color(0xFF9CA3AF).copy(alpha = 0.65f)
    val icon = remember(feature.id) { privilegeIconFor(feature.id) }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(68.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(
                            if (unlocked) accentColor.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.04f),
                            badgeFill.copy(alpha = 0.72f)
                        )
                    )
                )
                .border(if (unlocked) 2.2.dp else 1.4.dp, ringColor, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = feature.title,
                tint = iconTint,
                modifier = Modifier.size(30.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = feature.title,
            color = if (unlocked) Color.White.copy(alpha = 0.90f) else Color.White.copy(alpha = 0.62f),
            fontSize = 11.5.sp,
            lineHeight = 14.sp,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun privilegeIconFor(featureId: String): ImageVector = when (featureId) {
    "feat_room_priority" -> Icons.Rounded.FormatListBulleted
    "feat_priv_gifts" -> Icons.Rounded.CardGiftcard
    "feat_mic_emoji" -> Icons.Rounded.SentimentSatisfiedAlt
    "feat_birthday_gift" -> Icons.Rounded.Cake
    "feat_free_family" -> Icons.Rounded.Castle
    "feat_discount" -> Icons.Rounded.Percent
    "feat_refuse_strangers" -> Icons.Rounded.PersonOff
    "feat_invisibility" -> Icons.Rounded.VisibilityOff
    "feat_rare_vehicle" -> Icons.Rounded.DirectionsCar
    "feat_anti_block" -> Icons.Rounded.Block
    "feat_kick_defense" -> Icons.Rounded.Shield
    "feat_nickname" -> Icons.Rounded.WorkspacePremium
    "feat_gift_floating" -> Icons.Rounded.VerifiedUser
    "feat_refuse_strangers_2" -> Icons.Rounded.Security
    "feat_announcement" -> Icons.Rounded.Campaign
    else -> Icons.Rounded.AutoAwesome
}
