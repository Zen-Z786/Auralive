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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.auralive.app.data.ProfileStoreData
import com.auralive.app.data.R2LevelAsset
import com.auralive.app.data.UserProfile
import com.auralive.app.data.appStr
import com.auralive.app.data.runtimeStr
import com.auralive.app.ui.components.AlphaMaskMp4Player
import com.auralive.app.ui.components.AlphaVideoScaleMode
import com.auralive.app.ui.components.AvatarWithFrame
import com.auralive.app.ui.components.SvgaFrameView
import com.auralive.app.ui.components.SvgaStaticIcon
import com.auralive.app.ui.components.WealthLevelIconBadge
import com.auralive.app.ui.components.wealthTierColors

private val CosmicTopBar = Color(0xFF191D52)
private val CosmicBg = Color(0xFF120624)
private val CosmicCardBg = Color(0xFF2B0E47)
private val CosmicTableRowA = Color(0xFF17072B)
private val CosmicTableRowB = Color(0xFF1E0B36)
private val CosmicDivider = Color(0xFF39195E)

private enum class LevelPrivilegeDialog {
    LEVEL_ICON,
    ENTRY_SHOW,
    EXCLUSIVE_SERVICE
}

@Composable
fun WealthLevelScreen(
    profile: UserProfile,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val tiers = ProfileStoreData.wealthLevels
    val catalogRev = ProfileStoreData.catalogRevision
    val resolvedLevel = remember(profile.level, profile.wealthXp) {
        maxOf(profile.level.coerceIn(0, 200), ProfileStoreData.wealthLevelForXp(profile.wealthXp))
    }
    val currentTier = tiers.firstOrNull { it.level == resolvedLevel } ?: tiers.first()
    val nextTier = tiers.firstOrNull { it.level == resolvedLevel + 1 }

    val progressFraction = if (nextTier == null) {
        1f
    } else {
        val span = (nextTier.requiredXp - currentTier.requiredXp).coerceAtLeast(1L)
        val gained = (profile.wealthXp - currentTier.requiredXp).coerceAtLeast(0L)
        (gained.toFloat() / span.toFloat()).coerceIn(0.03f, 1f)
    }
    val remainingXp = if (nextTier == null) 0L else (nextTier.requiredXp - profile.wealthXp).coerceAtLeast(0L)

    var activeDialog by remember { mutableStateOf<LevelPrivilegeDialog?>(null) }

    LaunchedEffect(Unit) {
        ProfileStoreData.ensureRemoteCatalogLoaded()
    }

    val currentIconAsset = remember(resolvedLevel, catalogRev) {
        ProfileStoreData.levelIconAssetFor(resolvedLevel)
    }
    val currentEntryShowAsset = remember(resolvedLevel, catalogRev) {
        ProfileStoreData.entryShowAssetFor(resolvedLevel.coerceAtLeast(1))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CosmicBg)
            .navigationBarsPadding()
    ) {
        // Top Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(listOf(CosmicTopBar, Color(0xFF1E1348)))
                )
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 10.dp),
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
                text = appStr("Wealth level", "वेल्थ लेवल"),
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.width(48.dp))
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            // 1. Cosmic Stage Hero Banner
            item(key = "hero_stage") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0xFF1A0935),
                                    Color(0xFF2E1252),
                                    CosmicBg
                                )
                            )
                        )
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Stage emblem + podium glow
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(128.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth(0.72f)
                                    .height(34.dp)
                                    .background(
                                        Brush.radialGradient(
                                            listOf(
                                                Color(0xFF9333EA).copy(alpha = 0.45f),
                                                Color(0xFF4C1D95).copy(alpha = 0.25f),
                                                Color.Transparent
                                            )
                                        ),
                                        RoundedCornerShape(50)
                                    )
                            )
                            WealthHeroEmblem(
                                level = resolvedLevel,
                                levelAsset = currentIconAsset
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Wealth value ${profile.wealthXp}",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (nextTier == null) {
                                    appStr("Max level Lv.200", "अधिकतम स्तर Lv.200")
                                } else {
                                    "Still need $remainingXp to upgrade"
                                },
                                color = Color.White.copy(alpha = 0.78f),
                                fontSize = 12.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.14f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(progressFraction)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(Color(0xFF9333EA), Color(0xFFD946EF))
                                        )
                                    )
                            )
                        }
                    }
                }
            }

            // 2. Privileges of Levels Section (Grid of cards like SS2)
            item(key = "privileges_section") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Text(
                        text = appStr("Privileges of Levels", "लेवल के विशेषाधिकार"),
                        color = Color.White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PrivilegeGridCard(
                            title = "Level Icon",
                            unlockText = "Lv.1 Unlock",
                            isUnlocked = resolvedLevel >= 1,
                            modifier = Modifier.weight(1f),
                            onClick = { activeDialog = LevelPrivilegeDialog.LEVEL_ICON }
                        ) {
                            WealthLevelIconBadge(
                                level = resolvedLevel,
                                compact = false
                            )
                        }

                        PrivilegeGridCard(
                            title = "Entry Show",
                            unlockText = "Lv.1 Unlock",
                            isUnlocked = resolvedLevel >= 1,
                            modifier = Modifier.weight(1f),
                            onClick = { activeDialog = LevelPrivilegeDialog.ENTRY_SHOW }
                        ) {
                            EntryShowRibbonPreview(
                                level = resolvedLevel.coerceAtLeast(1),
                                asset = currentEntryShowAsset,
                                compact = true
                            )
                        }

                        PrivilegeGridCard(
                            title = "Exclusive service",
                            unlockText = "Lv.30 Unlock",
                            isUnlocked = resolvedLevel >= 30,
                            modifier = Modifier.weight(1f),
                            onClick = { activeDialog = LevelPrivilegeDialog.EXCLUSIVE_SERVICE }
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(
                                        Brush.linearGradient(listOf(Color(0xFFC026D3), Color(0xFF7E22CE))),
                                        RoundedCornerShape(12.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ChatBubble,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PrivilegeGridCard(
                            title = "Stay tuned",
                            unlockText = "",
                            isUnlocked = false,
                            modifier = Modifier.weight(1f),
                            onClick = {}
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreHoriz,
                                contentDescription = null,
                                tint = Color(0xFFC084FC),
                                modifier = Modifier.size(34.dp)
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

            // 3. Description of Levels
            item(key = "description_section") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = appStr("Description of Levels", "लेवल का विवरण"),
                        color = Color.White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "There are currently a total of 200 wealth levels. The behavior of consuming coins in the app will increase the wealth value, and the accumulated wealth value will increase the level to unlock the level privileges.",
                        color = Color.White.copy(alpha = 0.78f),
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    )
                }
            }

            // 4. Full Lv.0..Lv.200 Table Header
            item(key = "table_header") {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF281243))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Wealth level",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Wealth value",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1.2f),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Upgrading needs",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1.1f),
                        textAlign = TextAlign.Center
                    )
                }
                HorizontalDivider(color = CosmicDivider, thickness = 0.7.dp)
            }

            // 5. All 201 rows (Lv.0 to Lv.200)
            items(tiers, key = { it.level }) { tier ->
                val isCurrent = tier.level == resolvedLevel
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            when {
                                isCurrent -> Color(0xFF42186E)
                                tier.level % 2 == 0 -> CosmicTableRowA
                                else -> CosmicTableRowB
                            }
                        )
                        .then(
                            if (isCurrent) {
                                Modifier.border(0.8.dp, Color(0xFFC084FC))
                            } else Modifier
                        )
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Lv.${tier.level}",
                        color = if (isCurrent) Color(0xFFFDE047) else Color.White.copy(alpha = 0.85f),
                        fontSize = 13.sp,
                        fontWeight = if (isCurrent) FontWeight.ExtraBold else FontWeight.Medium,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = tier.requiredXp.toString(),
                        color = if (isCurrent) Color.White else Color.White.copy(alpha = 0.82f),
                        fontSize = 13.sp,
                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                        modifier = Modifier.weight(1.2f),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = if (tier.level >= 200) "--" else tier.upgradeNeed.toString(),
                        color = if (isCurrent) Color(0xFFE9D5FF) else Color.White.copy(alpha = 0.76f),
                        fontSize = 13.sp,
                        modifier = Modifier.weight(1.1f),
                        textAlign = TextAlign.Center
                    )
                }
                HorizontalDivider(color = CosmicDivider.copy(alpha = 0.65f), thickness = 0.5.dp)
            }
        }
    }

    when (activeDialog) {
        LevelPrivilegeDialog.LEVEL_ICON -> LevelIconPrivilegeDialog(
            userLevel = resolvedLevel,
            onDismiss = { activeDialog = null }
        )
        LevelPrivilegeDialog.ENTRY_SHOW -> EntryShowPrivilegeDialog(
            profile = profile,
            userLevel = resolvedLevel,
            onDismiss = { activeDialog = null }
        )
        LevelPrivilegeDialog.EXCLUSIVE_SERVICE -> ExclusiveServiceDialog(
            userLevel = resolvedLevel,
            onContact = {
                activeDialog = null
                Toast.makeText(
                    context,
                    runtimeStr("24-hour Exclusive VIP Support request opened!", "24-घंटे की एक्सक्लूसिव VIP सपोर्ट सेवा खुल गई है!"),
                    Toast.LENGTH_SHORT
                ).show()
            },
            onDismiss = { activeDialog = null }
        )
        null -> Unit
    }
}

@Composable
private fun WealthHeroEmblem(
    level: Int,
    levelAsset: R2LevelAsset?
) {
    val tierColors = remember(level) { wealthTierColors(level) }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        if (levelAsset != null && levelAsset.url.isNotBlank()) {
            val cleanUrl = levelAsset.url.substringBefore('?').lowercase()
            Box(
                modifier = Modifier.size(92.dp),
                contentAlignment = Alignment.Center
            ) {
                if (cleanUrl.endsWith(".svga")) {
                    SvgaStaticIcon(
                        svgaSource = levelAsset.url,
                        fallbackEmoji = "Lv.$level",
                        fallbackFontSize = 16.sp,
                        modifier = Modifier.size(84.dp)
                    )
                } else {
                    AsyncImage(
                        model = levelAsset.url,
                        contentDescription = "Lv.$level",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(84.dp)
                    )
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .size(78.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(tierColors[2].copy(alpha = 0.85f), tierColors[0], tierColors[1])
                        )
                    )
                    .border(2.5.dp, tierColors[2], CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "▲",
                    color = Color.White,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Lv.$level",
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
private fun PrivilegeGridCard(
    title: String,
    unlockText: String,
    isUnlocked: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    preview: @Composable () -> Unit
) {
    Surface(
        modifier = modifier
            .height(142.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = CosmicCardBg,
        border = BorderStroke(0.8.dp, Color(0xFF4B2173))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(62.dp),
                contentAlignment = Alignment.Center
            ) {
                preview()
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    lineHeight = 14.sp,
                    overflow = TextOverflow.Ellipsis
                )
                if (unlockText.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = unlockText,
                        color = if (isUnlocked) Color(0xFFC084FC) else Color.White.copy(alpha = 0.52f),
                        fontSize = 11.sp,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun EntryShowRibbonPreview(
    level: Int,
    asset: R2LevelAsset?,
    compact: Boolean = false
) {
    val h = if (compact) 26.dp else 34.dp
    val avatarSize = if (compact) 24.dp else 30.dp
    val tierColors = remember(level) { wealthTierColors(level) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(h),
        contentAlignment = Alignment.CenterStart
    ) {
        if (asset != null && asset.url.isNotBlank()) {
            val cleanUrl = asset.url.substringBefore('?').lowercase()
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(h)
                    .clip(RoundedCornerShape(50))
            ) {
                when (asset.mediaType) {
                    "video" -> AlphaMaskMp4Player(
                        mp4Source = asset.url,
                        fallbackEmoji = "",
                        withAudio = false,
                        isLooping = true,
                        scaleMode = AlphaVideoScaleMode.CENTER_CROP,
                        modifier = Modifier.matchParentSize()
                    )
                    "svga" -> SvgaFrameView(
                        svgaSource = asset.url,
                        loops = 0,
                        modifier = Modifier.matchParentSize()
                    )
                    else -> AsyncImage(
                        model = asset.url,
                        contentDescription = asset.name,
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier.matchParentSize()
                    )
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(h * 0.72f)
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                tierColors[0].copy(alpha = 0.92f),
                                tierColors[1].copy(alpha = 0.75f),
                                Color.Transparent
                            )
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .size(avatarSize)
                    .clip(CircleShape)
                    .background(Brush.radialGradient(listOf(tierColors[2], tierColors[0])))
                    .border(1.5.dp, tierColors[2], CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "▲",
                    color = Color.White,
                    fontSize = if (compact) 10.sp else 12.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}

@Composable
private fun LevelIconPrivilegeDialog(
    userLevel: Int,
    onDismiss: () -> Unit
) {
    val tierStarts = ProfileStoreData.levelAssetTierStarts
    val catalogRev = ProfileStoreData.catalogRevision

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 580.dp),
            shape = RoundedCornerShape(22.dp),
            color = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Level Icon",
                    color = Color(0xFF1F2937),
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Lv.1 Unlock",
                    color = Color(0xFF6B7280),
                    fontSize = 12.sp
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Preview box matching SS9
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(122.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF2E1E40), Color(0xFF422854), Color(0xFF261738))
                            )
                        )
                        .padding(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 6.dp, end = 6.dp)
                    ) {
                        WealthLevelIconBadge(level = userLevel, compact = false)
                    }
                    Row(
                        modifier = Modifier.align(Alignment.BottomStart),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        WealthLevelIconBadge(level = userLevel.coerceAtLeast(1), compact = true)
                        Box(
                            modifier = Modifier
                                .width(56.dp)
                                .height(14.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xFF22C55E).copy(alpha = 0.55f))
                        )
                        Box(
                            modifier = Modifier
                                .width(42.dp)
                                .height(14.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xFFF59E0B).copy(alpha = 0.55f))
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "The level icon will be displayed in the public screen speech and information card in the room. The higher the level reached, the more noble the level icon.",
                    color = Color(0xFF374151),
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 18.sp
                )

                Spacer(modifier = Modifier.height(12.dp))

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    items(tierStarts, key = { it }) { startLv ->
                        val label = if (startLv >= 200) "Reach Lv.200" else "Reach Lv.${startLv}~${startLv + 9}"
                        val unlocked = userLevel >= startLv
                        val asset = remember(startLv, catalogRev) {
                            ProfileStoreData.levelIconAssetFor(startLv)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = label,
                                    color = if (unlocked) Color(0xFF111827) else Color(0xFF6B7280),
                                    fontSize = 14.sp,
                                    fontWeight = if (unlocked) FontWeight.SemiBold else FontWeight.Normal
                                )
                                if (unlocked) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Unlocked",
                                        tint = Color(0xFF8B5CF6),
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                            WealthLevelIconBadge(
                                level = startLv,
                                compact = false,
                                showNumber = false,
                                assetOverride = asset
                            )
                        }
                        HorizontalDivider(color = Color(0xFFF3F4F6), thickness = 0.8.dp)
                    }
                }
            }
        }
    }
}

@Composable
private fun EntryShowPrivilegeDialog(
    profile: UserProfile,
    userLevel: Int,
    onDismiss: () -> Unit
) {
    val tierStarts = ProfileStoreData.levelAssetTierStarts
    val catalogRev = ProfileStoreData.catalogRevision
    val heroAsset = remember(userLevel, catalogRev) {
        ProfileStoreData.entryShowAssetFor(userLevel.coerceAtLeast(1))
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 580.dp),
            shape = RoundedCornerShape(22.dp),
            color = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Entry Show",
                    color = Color(0xFF1F2937),
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Lv.1 Unlock",
                    color = Color(0xFF6B7280),
                    fontSize = 12.sp
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Preview banner matching SS12
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(114.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF28173F), Color(0xFF3E1960), Color(0xFF1A0B2E))
                            )
                        )
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    EntryShowRibbonPreview(
                        level = userLevel.coerceAtLeast(1),
                        asset = heroAsset,
                        compact = false
                    )
                    AvatarWithFrame(
                        name = profile.name.ifBlank { "Aura User" },
                        avatarIndex = profile.avatarIndex,
                        svgaSource = null,
                        size = 40.dp,
                        avatarUrl = profile.avatarUrl
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "When you enter the room, the entrance show will be displayed. Repeatedly entering the same room will only appear once within 10 minutes. The higher the level reached, the more noble the entrance show.",
                    color = Color(0xFF374151),
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 18.sp
                )

                Spacer(modifier = Modifier.height(12.dp))

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    items(tierStarts, key = { it }) { startLv ->
                        val unlocked = userLevel >= startLv
                        val asset = remember(startLv, catalogRev) {
                            ProfileStoreData.entryShowAssetFor(startLv)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Reach Lv.$startLv",
                                    color = if (unlocked) Color(0xFF111827) else Color(0xFF6B7280),
                                    fontSize = 14.sp,
                                    fontWeight = if (unlocked) FontWeight.SemiBold else FontWeight.Normal
                                )
                                if (unlocked) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Unlocked",
                                        tint = Color(0xFF8B5CF6),
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                            Box(modifier = Modifier.width(120.dp)) {
                                EntryShowRibbonPreview(
                                    level = startLv,
                                    asset = asset,
                                    compact = true
                                )
                            }
                        }
                        HorizontalDivider(color = Color(0xFFF3F4F6), thickness = 0.8.dp)
                    }
                }
            }
        }
    }
}

@Composable
private fun ExclusiveServiceDialog(
    userLevel: Int,
    onContact: () -> Unit,
    onDismiss: () -> Unit
) {
    val unlocked = userLevel >= 30
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Exclusive service",
                    color = Color(0xFF1F2937),
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Lv.30 Unlock",
                    color = Color(0xFF6B7280),
                    fontSize = 12.sp
                )

                Spacer(modifier = Modifier.height(14.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(128.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF2D1E42), Color(0xFF422A5C), Color(0xFF261738))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(66.dp)
                            .background(
                                Brush.linearGradient(listOf(Color(0xFFC026D3), Color(0xFF7E22CE))),
                                RoundedCornerShape(18.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChatBubble,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Enjoy exclusive customer service, 24-hour caring service, to solve your problems.",
                    color = Color(0xFF374151),
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 19.sp
                )

                Spacer(modifier = Modifier.height(18.dp))

                Button(
                    onClick = onContact,
                    enabled = unlocked,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (unlocked) Color(0xFF7C3AED) else Color(0xFFD1D5DB),
                        disabledContainerColor = Color(0xFFD1D5DB),
                        contentColor = Color.White,
                        disabledContentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth(0.78f)
                        .height(44.dp)
                        .alpha(if (unlocked) 1f else 0.85f)
                ) {
                    Text(
                        text = "Contact service",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
