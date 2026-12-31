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
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Hexagon
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.auralive.app.data.FirebaseRoomRepository
import com.auralive.app.data.ProfileStoreData
import com.auralive.app.data.UserProfile
import com.auralive.app.data.VipStylePrivilege
import com.auralive.app.data.VipTier
import com.auralive.app.ui.components.AlphaMaskMp4Player
import com.auralive.app.ui.components.AlphaVideoScaleMode
import com.auralive.app.ui.components.AvatarWithFrame
import com.auralive.app.ui.components.EntryVideoThumbImage
import com.auralive.app.ui.components.SvgaFrameView
import com.auralive.app.ui.components.SvgaStaticIcon
import com.auralive.app.ui.components.VipNameplateBadge
import java.text.NumberFormat
import java.util.Locale

private val NobleBgTop = Color(0xFF0F0B09)
private val NobleBgMid = Color(0xFF1A120C)
private val NobleBgBot = Color(0xFF120C08)
private val NobleCardBg = Color(0xFF21160F)
private val NobleCardBorder = Color(0xFF4A3520)
private val NobleGoldLight = Color(0xFFFDF0B3)
private val NobleGold = Color(0xFFE5B95C)
private val NobleGoldDeep = Color(0xFFB5802B)
private val NobleBarBronze = Color(0xFF5D4424)
private val NobleTextMuted = Color(0xFFA8947A)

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
    var selectedRightTab by remember { mutableIntStateOf(0) } // 0 = Exclusive rights, 1 = Birthday privileges
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showHelpDialog by remember { mutableStateOf(false) }
    var previewStyle by remember { mutableStateOf<VipStylePrivilege?>(null) }
    val catalogRev = ProfileStoreData.catalogRevision

    LaunchedEffect(Unit) {
        ProfileStoreData.ensureRemoteCatalogLoaded(forceRefresh = true)
    }

    val selectedTier = ProfileStoreData.vipTiers.first { it.level == selectedLevel }
    val isOwned = profile.ownedVipLevels.contains(selectedTier.level) ||
        profile.vipLevel >= selectedTier.level ||
        profile.noblePoints >= selectedTier.requiredNoblePoints

    val vipFrameItem = remember(selectedTier.frameItemId, catalogRev) {
        ProfileStoreData.frameItemById(selectedTier.frameItemId)
    }
    val vipFrameColors = remember(vipFrameItem) {
        vipFrameItem?.colorHexList?.map { Color(it) }
    }
    val tierGradient = remember(selectedTier) {
        Brush.horizontalGradient(
            listOf(Color(selectedTier.primaryColorHex), Color(selectedTier.secondaryColorHex))
        )
    }
    val goldPillBrush = remember {
        Brush.horizontalGradient(listOf(NobleGoldLight, NobleGold, NobleGoldDeep))
    }

    val unlockedStylesCount = remember(selectedLevel) {
        ProfileStoreData.vipStylePrivileges.count { selectedLevel >= it.minVipLevel }
    }
    val unlockedFeaturesCount = remember(selectedLevel) {
        ProfileStoreData.vipFeaturePrivileges.count { selectedLevel >= it.minVipLevel }
    }

    val displayProgress = if (isOwned) {
        selectedTier.requiredNoblePoints
    } else {
        profile.noblePoints.coerceAtMost(selectedTier.requiredNoblePoints)
    }
    val remainingToActivate = (selectedTier.requiredNoblePoints - profile.noblePoints).coerceAtLeast(0L)
    val progressFrac = (displayProgress.toFloat() / selectedTier.requiredNoblePoints.coerceAtLeast(1L).toFloat())
        .coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(NobleBgTop, NobleBgMid, NobleBgBot)))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Top Bar: < Become a Noble + Settings Hexagon + Help
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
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
                    text = "Become a Noble",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { showSettingsDialog = true }) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Hexagon,
                            contentDescription = "Noble Settings",
                            tint = Color.White,
                            modifier = Modifier.size(23.dp)
                        )
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = null,
                            tint = NobleBgTop,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }
                IconButton(onClick = { showHelpDialog = true }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                        contentDescription = "Noble Rules",
                        tint = Color.White,
                        modifier = Modifier.size(23.dp)
                    )
                }
            }

            // VIP1 .. VIP7 Horizontal Selector Bar
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(bottom = 10.dp)
            ) {
                items(ProfileStoreData.vipTiers, key = { it.level }) { tier ->
                    val selected = tier.level == selectedLevel
                    val tierOwned = profile.ownedVipLevels.contains(tier.level) ||
                        profile.vipLevel >= tier.level ||
                        profile.noblePoints >= tier.requiredNoblePoints
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { selectedLevel = tier.level },
                        shape = RoundedCornerShape(50),
                        color = Color.Transparent,
                        border = if (selected) null else BorderStroke(1.dp, Color(0xFF3E3024))
                    ) {
                        Box(
                            modifier = if (selected) {
                                Modifier.background(goldPillBrush)
                            } else {
                                Modifier.background(Color(0xFF1A140F))
                            }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text = "VIP${tier.level}",
                                    color = if (selected) Color(0xFF3D2709) else Color(0xFFA89984),
                                    fontSize = 13.sp,
                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold
                                )
                                if (tierOwned) {
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = if (selected) Color(0xFF3D2709) else NobleGold,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Main Scrollable Noble Body
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 110.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Curtain & Metallic Pedestal Hero Stage (matches Reference Screenshot 1)
                item {
                    NoblePedestalHeroStage(
                        profile = profile,
                        tier = selectedTier,
                        isOwned = isOwned,
                        displayProgress = displayProgress,
                        progressFrac = progressFrac,
                        frameAssetName = vipFrameItem?.frameAssetName,
                        frameColors = vipFrameColors,
                        goldBrush = goldPillBrush
                    )
                }

                // 2. Segmented Switcher: Exclusive rights | Birthday privileges
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(50),
                        color = Color(0xFF1A130E),
                        border = BorderStroke(1.dp, Color(0xFF3D2D1E))
                    ) {
                        Row(modifier = Modifier.fillMaxWidth().padding(3.dp)) {
                            listOf("Exclusive rights", "Birthday privileges").forEachIndexed { idx, title ->
                                val active = selectedRightTab == idx
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(50))
                                        .then(if (active) Modifier.background(goldPillBrush) else Modifier)
                                        .clickable { selectedRightTab = idx }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = title,
                                        color = if (active) Color(0xFF3D2608) else Color(0xFFEDE0CE),
                                        fontSize = 14.sp,
                                        fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }

                if (selectedRightTab == 0) {
                    // 3. Style Privilege Header
                    item {
                        NobleSectionTitle(text = "Style Privilege $unlockedStylesCount/11")
                    }

                    // Row 1: 3 cards (Car, Noble Identity, Nameplate)
                    item {
                        val items = ProfileStoreData.vipStylePrivileges
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items.take(3).forEach { priv ->
                                StylePrivilegeCard(
                                    privilege = priv,
                                    selectedTier = selectedTier,
                                    profile = profile,
                                    frameAssetName = vipFrameItem?.frameAssetName,
                                    frameColors = vipFrameColors,
                                    unlocked = selectedLevel >= priv.minVipLevel,
                                    tierGradient = tierGradient,
                                    modifier = Modifier.weight(1f).height(136.dp),
                                    onClick = { previewStyle = priv }
                                )
                            }
                        }
                    }

                    // Row 2: Wide Royal Entry Announcement (2f) + Exclusive Tiara (1f)
                    item {
                        val items = ProfileStoreData.vipStylePrivileges
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StylePrivilegeCard(
                                privilege = items[3],
                                selectedTier = selectedTier,
                                profile = profile,
                                frameAssetName = vipFrameItem?.frameAssetName,
                                frameColors = vipFrameColors,
                                unlocked = selectedLevel >= items[3].minVipLevel,
                                tierGradient = tierGradient,
                                modifier = Modifier.weight(1.9f).height(140.dp),
                                onClick = { previewStyle = items[3] }
                            )
                            StylePrivilegeCard(
                                privilege = items[4],
                                selectedTier = selectedTier,
                                profile = profile,
                                frameAssetName = vipFrameItem?.frameAssetName,
                                frameColors = vipFrameColors,
                                unlocked = selectedLevel >= items[4].minVipLevel,
                                tierGradient = tierGradient,
                                modifier = Modifier.weight(1f).height(140.dp),
                                onClick = { previewStyle = items[4] }
                            )
                        }
                    }

                    // Row 3: Exclusive Taillight (1f) + Exclusive Entry Effect (2f)
                    item {
                        val items = ProfileStoreData.vipStylePrivileges
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StylePrivilegeCard(
                                privilege = items[5],
                                selectedTier = selectedTier,
                                profile = profile,
                                frameAssetName = vipFrameItem?.frameAssetName,
                                frameColors = vipFrameColors,
                                unlocked = selectedLevel >= items[5].minVipLevel,
                                tierGradient = tierGradient,
                                modifier = Modifier.weight(1f).height(136.dp),
                                onClick = { previewStyle = items[5] }
                            )
                            StylePrivilegeCard(
                                privilege = items[6],
                                selectedTier = selectedTier,
                                profile = profile,
                                frameAssetName = vipFrameItem?.frameAssetName,
                                frameColors = vipFrameColors,
                                unlocked = selectedLevel >= items[6].minVipLevel,
                                tierGradient = tierGradient,
                                modifier = Modifier.weight(1.9f).height(136.dp),
                                onClick = { previewStyle = items[6] }
                            )
                        }
                    }

                    // Row 4: Profile Background (1.6f) + Exclusive Colorful Nickname (1f)
                    item {
                        val items = ProfileStoreData.vipStylePrivileges
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StylePrivilegeCard(
                                privilege = items[7],
                                selectedTier = selectedTier,
                                profile = profile,
                                frameAssetName = vipFrameItem?.frameAssetName,
                                frameColors = vipFrameColors,
                                unlocked = selectedLevel >= items[7].minVipLevel,
                                tierGradient = tierGradient,
                                modifier = Modifier.weight(1.5f).height(140.dp),
                                onClick = { previewStyle = items[7] }
                            )
                            StylePrivilegeCard(
                                privilege = items[8],
                                selectedTier = selectedTier,
                                profile = profile,
                                frameAssetName = vipFrameItem?.frameAssetName,
                                frameColors = vipFrameColors,
                                unlocked = selectedLevel >= items[8].minVipLevel,
                                tierGradient = tierGradient,
                                modifier = Modifier.weight(1f).height(140.dp),
                                onClick = { previewStyle = items[8] }
                            )
                        }
                    }

                    // Row 5: Exclusive Chat Skin (1f) + Exclusive Card Skin (1.8f)
                    item {
                        val items = ProfileStoreData.vipStylePrivileges
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StylePrivilegeCard(
                                privilege = items[9],
                                selectedTier = selectedTier,
                                profile = profile,
                                frameAssetName = vipFrameItem?.frameAssetName,
                                frameColors = vipFrameColors,
                                unlocked = selectedLevel >= items[9].minVipLevel,
                                tierGradient = tierGradient,
                                modifier = Modifier.weight(1f).height(140.dp),
                                onClick = { previewStyle = items[9] }
                            )
                            StylePrivilegeCard(
                                privilege = items[10],
                                selectedTier = selectedTier,
                                profile = profile,
                                frameAssetName = vipFrameItem?.frameAssetName,
                                frameColors = vipFrameColors,
                                unlocked = selectedLevel >= items[10].minVipLevel,
                                tierGradient = tierGradient,
                                modifier = Modifier.weight(1.8f).height(140.dp),
                                onClick = { previewStyle = items[10] }
                            )
                        }
                    }

                    // 4. Feature Privilege Header
                    item {
                        Spacer(modifier = Modifier.height(6.dp))
                        NobleSectionTitle(text = "Feature Privilege $unlockedFeaturesCount/18")
                    }

                    // Daily Noble Allowance Quick Claim Card
                    item {
                        val todayKey = remember { FirebaseRoomRepository.currentDayKey() }
                        val activeHighestTier = ProfileStoreData.vipTiers.firstOrNull { it.level == profile.vipLevel }
                        val claimedToday = profile.vipLastDailyBonusDay == todayKey
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = NobleCardBg,
                            border = BorderStroke(1.dp, NobleGold.copy(alpha = 0.6f))
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF3A2611)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.CardGiftcard, contentDescription = null, tint = NobleGold)
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Daily Noble Allowance",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        text = if (activeHighestTier != null) {
                                            "Claim +${activeHighestTier.dailyBonusDiamonds} 🪙 every day (VIP${activeHighestTier.level})"
                                        } else {
                                            "Activate VIP${selectedTier.level} for +${selectedTier.dailyBonusDiamonds} 🪙 daily"
                                        },
                                        color = NobleTextMuted,
                                        fontSize = 11.sp
                                    )
                                }
                                if (activeHighestTier != null) {
                                    Surface(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .clickable(enabled = !claimedToday) {
                                                onClaimDailyBonus(activeHighestTier.dailyBonusDiamonds)
                                            },
                                        shape = RoundedCornerShape(50),
                                        color = if (claimedToday) Color(0xFF2D2218) else NobleGold
                                    ) {
                                        Text(
                                            text = if (claimedToday) "Claimed ✓" else "Claim +${activeHighestTier.dailyBonusDiamonds}",
                                            color = if (claimedToday) NobleGoldSoftOrMuted() else Color(0xFF3D2608),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 18 Feature Privileges 2-column grid
                    item {
                        val rows = remember { ProfileStoreData.vipFeaturePrivileges.chunked(2) }
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            rows.forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    pair.forEach { feat ->
                                        val unlocked = selectedLevel >= feat.minVipLevel
                                        Surface(
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(12.dp),
                                            color = NobleCardBg,
                                            border = BorderStroke(
                                                1.dp,
                                                if (unlocked) NobleCardBorder else Color(0xFF2C2017)
                                            )
                                        ) {
                                            Column(modifier = Modifier.padding(12.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(
                                                        imageVector = if (unlocked) Icons.Rounded.VerifiedUser else Icons.Rounded.Lock,
                                                        contentDescription = null,
                                                        tint = if (unlocked) NobleGold else Color(0xFF6E5C49),
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Text(
                                                        text = if (unlocked) "Unlocked" else "VIP${feat.minVipLevel}",
                                                        color = if (unlocked) NobleGold else Color(0xFF8C7760),
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                                Spacer(modifier = Modifier.height(8.dp))
                                                Text(
                                                    text = feat.title,
                                                    color = if (unlocked) Color.White else Color.White.copy(alpha = 0.55f),
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Spacer(modifier = Modifier.height(3.dp))
                                                Text(
                                                    text = feat.description,
                                                    color = NobleTextMuted,
                                                    fontSize = 11.sp,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                } else {
                    // Birthday Privileges Tab
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = NobleCardBg,
                            border = BorderStroke(1.2.dp, NobleGold.copy(alpha = 0.7f))
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF3A2510))
                                        .border(1.5.dp, NobleGold, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Cake, contentDescription = null, tint = NobleGold, modifier = Modifier.size(34.dp))
                                }
                                Text(
                                    text = "VIP${selectedTier.level} Birthday Gift Package",
                                    color = NobleGoldLight,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "Active VIP${selectedTier.level} Nobles receive ${fmtNum(selectedTier.birthdayDiamonds.toLong())} Bonus Coins + Exclusive Birthday Crown & Room Celebration Banner during their birthday month!",
                                    color = Color.White.copy(alpha = 0.82f),
                                    fontSize = 13.sp,
                                    textAlign = TextAlign.Center
                                )
                                val perks = listOf(
                                    "🎁 ${fmtNum(selectedTier.birthdayDiamonds.toLong())} Birthday Coins Box",
                                    "👑 Limited Birthday Noble Avatar Frame",
                                    "🎉 Golden Birthday Entrance Greeting in Rooms"
                                )
                                perks.forEach { p ->
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color(0xFF160E09)
                                    ) {
                                        Text(
                                            text = p,
                                            color = Color.White,
                                            fontSize = 13.sp,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Sticky Bottom Bar (matches Reference Screenshots 1-3: Noble Point + Recharge X more to activate VIP + Recharge button)
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
            color = Color.Transparent
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFF473317), Color(0xFF694D26), Color(0xFF8C6937))
                        )
                    )
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Noble Point: ${fmtNum(profile.noblePoints)}",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (isOwned) {
                            "VIP${selectedTier.level} Active ✓ • ${selectedTier.rankTitle}"
                        } else {
                            "Recharge ${fmtNum(remainingToActivate)} more to activate VIP${selectedTier.level}"
                        },
                        color = NobleGoldLight.copy(alpha = 0.9f),
                        fontSize = 12.sp
                    )
                }

                if (isOwned) {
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
                        color = Color(0xFF2B1C0B),
                        border = BorderStroke(1.dp, NobleGold)
                    ) {
                        Text(
                            text = if (frameEquipped) "Equipped ✓" else "Equip",
                            color = NobleGoldLight,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(goldPillBrush)
                        .clickable(onClick = onOpenWallet)
                        .padding(horizontal = 24.dp, vertical = 11.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Recharge",
                        color = Color(0xFF3A2406),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }

    // Style Preview & Equip Dialog
    previewStyle?.let { priv ->
        val styleUnlocked = isOwned && selectedLevel >= priv.minVipLevel
        val isFrameCard = priv.id == "style_tiara"
        val isBubbleCard = priv.id == "style_chat_skin"
        AlertDialog(
            onDismissRequest = { previewStyle = null },
            containerColor = NobleCardBg,
            titleContentColor = NobleGoldLight,
            textContentColor = Color.White,
            title = { Text(priv.title, fontWeight = FontWeight.ExtraBold) },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    StylePreviewVisual(
                        priv = priv,
                        selectedTier = selectedTier,
                        profile = profile,
                        frameAssetName = vipFrameItem?.frameAssetName,
                        frameColors = vipFrameColors,
                        tierGradient = tierGradient,
                        playLiveVideo = true
                    )
                    Text(priv.subtitle, color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp, textAlign = TextAlign.Center)
                    Text(
                        text = if (styleUnlocked) {
                            "Unlocked with VIP${selectedTier.level}!"
                        } else if (!isOwned) {
                            "Recharge ${fmtNum(remainingToActivate)} more Noble Points to unlock VIP${selectedTier.level}"
                        } else {
                            "Available at VIP${priv.minVipLevel} & above"
                        },
                        color = NobleGold,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            confirmButton = {
                when {
                    styleUnlocked && isFrameCard -> {
                        Button(
                            onClick = {
                                onEquipFrame(selectedTier.frameItemId)
                                previewStyle = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = NobleGold, contentColor = Color(0xFF3A2406))
                        ) {
                            Text(
                                if (profile.equippedFrameId == selectedTier.frameItemId) "Remove Tiara" else "Equip Tiara",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    styleUnlocked && isBubbleCard -> {
                        val effectiveBubbleId = remember(selectedTier.level, catalogRev) {
                            ProfileStoreData.shopItemById("vip_bubble_${selectedTier.level}")?.id
                                ?: selectedTier.bubbleItemId
                        }
                        Button(
                            onClick = {
                                onEquipBubble(effectiveBubbleId)
                                previewStyle = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = NobleGold, contentColor = Color(0xFF3A2406))
                        ) {
                            Text(
                                if (profile.equippedBubbleId == effectiveBubbleId) "Remove Chat Skin" else "Equip Chat Skin",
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
                            colors = ButtonDefaults.buttonColors(containerColor = NobleGold, contentColor = Color(0xFF3A2406))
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

    // Hexagon Settings Dialog
    if (showSettingsDialog) {
        AlertDialog(
            onDismissRequest = { showSettingsDialog = false },
            containerColor = NobleCardBg,
            titleContentColor = NobleGoldLight,
            textContentColor = Color.White,
            title = { Text("Noble Privilege Settings", fontWeight = FontWeight.ExtraBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Hide Noble Badge in Rooms", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("Mystery visit without displaying VIP badge", color = NobleTextMuted, fontSize = 11.sp)
                        }
                        Switch(
                            checked = profile.vipHideBadge,
                            onCheckedChange = { onUpdateVipSettings(it, null) },
                            colors = SwitchDefaults.colors(checkedThumbColor = NobleBgTop, checkedTrackColor = NobleGold)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Royal Entry Announcement", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("Show Noble banner when entering live rooms", color = NobleTextMuted, fontSize = 11.sp)
                        }
                        Switch(
                            checked = profile.vipShowEntryAnnouncement,
                            onCheckedChange = { onUpdateVipSettings(null, it) },
                            colors = SwitchDefaults.colors(checkedThumbColor = NobleBgTop, checkedTrackColor = NobleGold)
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
            containerColor = NobleCardBg,
            titleContentColor = NobleGoldLight,
            textContentColor = Color.White,
            title = { Text("How Noble VIP Works", fontWeight = FontWeight.ExtraBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "• Every 1 Coin recharged gives ${ProfileStoreData.NOBLE_POINTS_PER_DIAMOND} Noble Points.",
                        color = NobleGoldLight,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "• Noble VIP activates automatically based on your cumulative Noble Points (no extra Coin fee):",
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
private fun NobleGoldSoftOrMuted(): Color = NobleTextMuted

@Composable
private fun NoblePedestalHeroStage(
    profile: UserProfile,
    tier: VipTier,
    isOwned: Boolean,
    displayProgress: Long,
    progressFrac: Float,
    frameAssetName: String?,
    frameColors: List<Color>?,
    goldBrush: Brush
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, Color(0xFF3E2D1D))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xFF140E0A), Color(0xFF1B1926), Color(0xFF232638))
                    )
                )
                .padding(horizontal = 16.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left User & Noble Point Info
            Column(modifier = Modifier.weight(1.1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF2A1D13))
                            .border(1.dp, NobleGold, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (profile.avatarUrl.isNotBlank()) {
                            AsyncImage(
                                model = profile.avatarUrl,
                                contentDescription = profile.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Text(
                                text = profile.name.take(1).uppercase(),
                                color = NobleGold,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("👑", fontSize = 11.sp)
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = profile.name.ifBlank { "Aura User" },
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color(0xFF2E2721),
                            border = BorderStroke(0.7.dp, NobleGold.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = if (profile.vipLevel > 0) "VIP ${profile.vipLevel}" else "Lv.${profile.level}",
                                color = NobleGoldLight,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "VIP${tier.level}",
                    color = NobleGoldLight,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = FontFamily.Serif
                )
                Text(
                    text = tier.rankTitle,
                    color = NobleGold,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Spacer(modifier = Modifier.height(10.dp))

                LinearProgressIndicator(
                    progress = { progressFrac },
                    color = NobleGold,
                    trackColor = Color(0xFF332D2B),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(50))
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "${fmtNum(displayProgress)}/${fmtNum(tier.requiredNoblePoints)}",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )

                Spacer(modifier = Modifier.height(10.dp))

                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isOwned) Color.Transparent else Color(0xFF1D1714),
                    border = if (isOwned) null else BorderStroke(1.dp, Color(0xFF5C4D40))
                ) {
                    Box(
                        modifier = if (isOwned) {
                            Modifier.background(goldBrush, RoundedCornerShape(50))
                        } else {
                            Modifier
                        }
                    ) {
                        Text(
                            text = if (isOwned) "Activated ✓" else "Not Activated",
                            color = if (isOwned) Color(0xFF3A2406) else Color(0xFFCBBBA9),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Right Metallic Pedestal & VIP Frame Crest
            Column(
                modifier = Modifier.weight(0.9f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier.size(118.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AvatarWithFrame(
                        name = profile.name.ifBlank { "VIP" },
                        avatarIndex = profile.avatarIndex,
                        svgaSource = frameAssetName,
                        size = 96.dp,
                        frameColors = frameColors,
                        avatarUrl = profile.avatarUrl
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFF28190A),
                        border = BorderStroke(1.dp, NobleGold),
                        modifier = Modifier.align(Alignment.BottomCenter)
                    ) {
                        Text(
                            text = "VIP${tier.level}",
                            color = NobleGoldLight,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                // Metallic Champagne Pedestal Base
                Box(
                    modifier = Modifier
                        .width(126.dp)
                        .height(14.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF5A4322), Color(0xFFE7CE9B), Color(0xFF5A4322))
                            )
                        )
                        .border(0.8.dp, Color(0xFFFDF0B3), RoundedCornerShape(50))
                )
                Box(
                    modifier = Modifier
                        .width(106.dp)
                        .height(8.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF241B10), Color(0xFF9E7B42), Color(0xFF241B10))
                            ),
                            RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp)
                        )
                )
            }
        }
    }
}

@Composable
private fun NobleSectionTitle(text: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = NobleGold, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            color = NobleGoldLight,
            fontSize = 17.sp,
            fontWeight = FontWeight.ExtraBold
        )
        Spacer(modifier = Modifier.width(8.dp))
        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = NobleGold, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun StylePrivilegeCard(
    privilege: VipStylePrivilege,
    selectedTier: VipTier,
    profile: UserProfile,
    frameAssetName: String?,
    frameColors: List<Color>?,
    unlocked: Boolean,
    tierGradient: Brush,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, if (unlocked) NobleCardBorder else Color(0xFF2E2218))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(listOf(Color(0xFF2C1E14), Color(0xFF17100B)))
                )
                .padding(8.dp)
        ) {
            // Subtle watermark
            Text(
                text = "VIP",
                color = Color.White.copy(alpha = 0.04f),
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.align(Alignment.TopStart)
            )
            if (!unlocked) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.Black.copy(alpha = 0.65f),
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Text(
                        text = "VIP${privilege.minVipLevel}",
                        color = NobleGold,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    StylePreviewVisual(
                        priv = privilege,
                        selectedTier = selectedTier,
                        profile = profile,
                        frameAssetName = frameAssetName,
                        frameColors = frameColors,
                        tierGradient = tierGradient
                    )
                }
                Text(
                    text = privilege.title,
                    color = if (unlocked) Color(0xFFE7D7C1) else Color.White.copy(alpha = 0.5f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    lineHeight = 13.sp,
                    textAlign = TextAlign.Center,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun VipR2AssetPreview(
    asset: com.auralive.app.data.R2VipAsset,
    playLiveVideo: Boolean = false,
    modifier: Modifier = Modifier
) {
    when (asset.mediaType) {
        "svga" -> if (playLiveVideo) {
            SvgaFrameView(
                svgaSource = asset.url,
                loops = 0,
                modifier = modifier
            )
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
private fun StylePreviewVisual(
    priv: VipStylePrivilege,
    selectedTier: VipTier,
    profile: UserProfile,
    frameAssetName: String?,
    frameColors: List<Color>?,
    tierGradient: Brush,
    playLiveVideo: Boolean = false
) {
    val catalogRev = ProfileStoreData.catalogRevision
    val slotKey = when (priv.id) {
        "style_car" -> "car"
        "style_identity" -> "badge"
        "style_nameplate" -> "nameplate"
        "style_royal_entry", "style_entry_effect" -> "entry"
        "style_tiara" -> "frame"
        "style_taillight" -> "taillight"
        "style_profile_bg" -> "profile_bg"
        "style_chat_skin" -> "bubble"
        "style_card_skin" -> "card_skin"
        else -> ""
    }
    val remoteAsset = remember(selectedTier.level, slotKey, catalogRev) {
        if (slotKey.isNotBlank()) ProfileStoreData.vipAssetFor(selectedTier.level, slotKey) else null
    }

    if (priv.id == "style_tiara") {
        AvatarWithFrame(
            name = profile.name.ifBlank { "VIP" },
            avatarIndex = profile.avatarIndex,
            svgaSource = remoteAsset?.url ?: frameAssetName,
            size = 66.dp,
            frameColors = frameColors,
            avatarUrl = profile.avatarUrl
        )
        return
    }

    if (remoteAsset != null) {
        VipR2AssetPreview(
            asset = remoteAsset,
            playLiveVideo = playLiveVideo,
            modifier = when {
                playLiveVideo -> Modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(14.dp))
                priv.isWide -> Modifier.fillMaxWidth(0.86f).height(64.dp).clip(RoundedCornerShape(10.dp))
                else -> Modifier.size(72.dp).clip(RoundedCornerShape(10.dp))
            }
        )
        return
    }

    when (priv.id) {
        "style_car" -> {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(Brush.radialGradient(listOf(NobleGold.copy(alpha = 0.35f), Color.Transparent))),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.DirectionsCar, contentDescription = null, tint = NobleGoldLight, modifier = Modifier.size(40.dp))
            }
        }
        "style_identity" -> {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(Brush.radialGradient(listOf(Color(selectedTier.primaryColorHex).copy(alpha = 0.35f), Color.Transparent)))
                    .border(1.5.dp, NobleGold, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = NobleGold, modifier = Modifier.size(26.dp))
                    Text("VIP${selectedTier.level}", color = NobleGoldLight, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
        "style_nameplate" -> {
            Surface(
                shape = RoundedCornerShape(50),
                color = Color(0xFF1F2937),
                border = BorderStroke(1.2.dp, NobleGold)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text("VIP ${selectedTier.level}", color = NobleGoldLight, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp)
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, tint = NobleGold, modifier = Modifier.size(13.dp))
                }
            }
        }
        "style_royal_entry" -> {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
                shape = RoundedCornerShape(50),
                color = Color.Transparent,
                border = BorderStroke(1.3.dp, NobleGold)
            ) {
                Row(
                    modifier = Modifier
                        .background(Brush.horizontalGradient(listOf(Color(0xFF581C87), Color(0xFF9333EA), Color(0xFF6B21A8))))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text("👑 VIP${selectedTier.level} Royal Entry", color = NobleGoldLight, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
        "style_tiara" -> {
            AvatarWithFrame(
                name = profile.name.ifBlank { "VIP" },
                avatarIndex = profile.avatarIndex,
                svgaSource = frameAssetName,
                size = 66.dp,
                frameColors = frameColors,
                avatarUrl = profile.avatarUrl
            )
        }
        "style_taillight" -> {
            Text(
                text = "Tail Light 🪽",
                color = NobleGoldLight,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }
        "style_entry_effect" -> {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
                shape = RoundedCornerShape(50),
                color = Color.Transparent,
                border = BorderStroke(1.2.dp, Color(0xFF93C5FD))
            ) {
                Row(
                    modifier = Modifier
                        .background(Brush.horizontalGradient(listOf(Color(0xFF334155), Color(0xFF60A5FA).copy(alpha = 0.7f), Color(0xFF334155))))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("🛡️ VIP${selectedTier.level}", color = NobleGoldLight, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    Text("Enters Room ✨", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        "style_profile_bg" -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.8f)
                    .height(64.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        Brush.verticalGradient(listOf(Color(0xFF1E3A8A), Color(0xFF0F172A)))
                    )
                    .border(1.dp, Color(0xFF38BDF8), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text("🌌 Royal Theme", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
        "style_colorful_nick" -> {
            Text(
                text = profile.name.ifBlank { "Aura King" }.take(10),
                color = NobleGold,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
        "style_chat_skin" -> {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF1E293B),
                border = BorderStroke(1.2.dp, NobleGold)
            ) {
                Text(
                    text = "VIP${selectedTier.level} 👑",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                )
            }
        }
        "style_card_skin" -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.82f)
                    .height(64.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        Brush.verticalGradient(listOf(Color(0xFFE0F2FE), Color(0xFFBAE6FD)))
                    )
                    .border(1.5.dp, Color(0xFF38BDF8), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.TopCenter
            ) {
                Text("👑 VIP${selectedTier.level} Card", color = Color(0xFF0F172A), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(top = 6.dp))
            }
        }
        else -> {
            Icon(Icons.Rounded.Star, contentDescription = null, tint = NobleGold, modifier = Modifier.size(32.dp))
        }
    }
}
