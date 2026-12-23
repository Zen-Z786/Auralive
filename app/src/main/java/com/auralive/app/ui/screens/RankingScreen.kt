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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.WorkspacePremium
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.auralive.app.data.DiscoverCatalog
import java.io.File
import com.auralive.app.data.DiscoverUser
import com.auralive.app.data.FamilyState
import com.auralive.app.data.FirebaseFamilyRankRecord
import com.auralive.app.data.FirebaseUserRankRecord
import com.auralive.app.data.LiveRoom
import com.auralive.app.data.ProfileStoreData
import com.auralive.app.data.RankedEntry
import com.auralive.app.data.RankingKind
import com.auralive.app.data.RankingPeriod
import com.auralive.app.data.RoomCatalog
import com.auralive.app.data.UserProfile
import com.auralive.app.data.appStr
import com.auralive.app.data.runtimeStr
import com.auralive.app.ui.components.AuraBackground
import com.auralive.app.ui.components.GlassCard
import com.auralive.app.ui.components.GradientRingAvatar
import com.auralive.app.ui.theme.AuraPink
import com.auralive.app.ui.theme.AuraPrimaryBrush
import com.auralive.app.ui.theme.AuraPurple
import com.auralive.app.ui.theme.AuraTheme
import java.text.NumberFormat
import java.util.Locale

@Composable
fun RankingScreen(
    rankingId: String,
    activeRooms: List<LiveRoom>,
    currentProfile: UserProfile,
    familyState: FamilyState?,
    giftScoreBoosts: Map<String, Long>,
    myGiftActivityScore: Long,
    remoteUsers: List<FirebaseUserRankRecord> = emptyList(),
    remoteFamilies: List<FirebaseFamilyRankRecord> = emptyList(),
    onBack: () -> Unit,
    onUserClick: (DiscoverUser) -> Unit,
    onOwnProfileClick: () -> Unit,
    onRoomClick: (LiveRoom) -> Unit,
    onFamilyClick: () -> Unit
) {
    val colors = AuraTheme.colors
    val context = LocalContext.current
    val option = remember(rankingId) { DiscoverCatalog.getOption(rankingId) }
    var selectedPeriodName by rememberSaveable { mutableStateOf(RankingPeriod.TODAY.name) }
    val selectedPeriod = remember(selectedPeriodName) {
        RankingPeriod.entries.firstOrNull { it.name == selectedPeriodName } ?: RankingPeriod.TODAY
    }

    val leaderboard = remember(
        option,
        selectedPeriod,
        activeRooms,
        currentProfile,
        familyState,
        giftScoreBoosts,
        myGiftActivityScore,
        remoteUsers,
        remoteFamilies
    ) {
        DiscoverCatalog.computeLeaderboard(
            option = option,
            period = selectedPeriod,
            activeRooms = activeRooms,
            currentProfile = currentProfile,
            familyState = familyState,
            giftScoreBoosts = giftScoreBoosts,
            myGiftActivityScore = myGiftActivityScore,
            remoteUsers = remoteUsers,
            remoteFamilies = remoteFamilies
        )
    }

    val topThree = leaderboard.entries.take(3)
    val remaining = leaderboard.entries.drop(3)
    val myEquippedFrameAsset = remember(currentProfile.equippedFrameId) {
        ProfileStoreData.frameAssetForId(currentProfile.equippedFrameId)
    }

    fun handleEntryTap(entry: RankedEntry) {
        when (option.kind) {
            RankingKind.USER -> {
                if (entry.isCurrentUser) {
                    onOwnProfileClick()
                } else if (entry.user != null) {
                    onUserClick(entry.user)
                }
            }
            RankingKind.ROOM -> {
                if (entry.room != null) {
                    onRoomClick(entry.room)
                } else {
                    Toast.makeText(
                        context,
                        runtimeStr("Please start your room first", "पहले अपना रूम शुरू करें"),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            RankingKind.FAMILY -> {
                if (entry.isCurrentUser) {
                    onFamilyClick()
                } else {
                    Toast.makeText(
                        context,
                        "${entry.title} • ${entry.memberCount} Members",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        bottomBar = {
            StickyMyRankBar(
                optionUnit = option.metricUnit,
                kind = option.kind,
                myEntry = leaderboard.myEntry,
                myFrameAssetName = myEquippedFrameAsset,
                myAvatarUrl = currentProfile.avatarUrl,
                onClick = { handleEntryTap(leaderboard.myEntry) }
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
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(42.dp)
                            .background(colors.cardBackground, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = colors.textPrimary
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = option.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.textPrimary,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "${option.metricLabel} Leaderboard",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary
                        )
                    }
                }

                // 3 Tabs: Aaj, Is Hafte, Is Mahine
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = colors.cardBackground,
                    border = BorderStroke(1.dp, colors.cardBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(5.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        RankingPeriod.entries.forEach { period ->
                            val selected = period == selectedPeriod
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { selectedPeriodName = period.name },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) Color.Transparent else colors.statContainerBackground
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .then(
                                            if (selected) {
                                                Modifier.background(
                                                    Brush.horizontalGradient(option.gradientColors),
                                                    RoundedCornerShape(12.dp)
                                                )
                                            } else {
                                                Modifier
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = appStr(period.enLabel, period.hiLabel),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) colors.onGradient else colors.textSecondary,
                                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (topThree.isNotEmpty()) {
                        item(key = "podium") {
                            TopThreePodium(
                                entries = topThree,
                                kind = option.kind,
                                metricUnit = option.metricUnit,
                                accentGradient = option.gradientColors,
                                myFrameAssetName = myEquippedFrameAsset,
                                myAvatarUrl = currentProfile.avatarUrl,
                                onEntryClick = ::handleEntryTap
                            )
                        }
                    }

                    items(remaining, key = { "${it.rank}_${it.entityId}" }) { entry ->
                        RankingListRow(
                            entry = entry,
                            kind = option.kind,
                            metricUnit = option.metricUnit,
                            myFrameAssetName = myEquippedFrameAsset,
                            myAvatarUrl = currentProfile.avatarUrl,
                            onClick = { handleEntryTap(entry) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TopThreePodium(
    entries: List<RankedEntry>,
    kind: RankingKind,
    metricUnit: String,
    accentGradient: List<Color>,
    myFrameAssetName: String?,
    myAvatarUrl: String?,
    onEntryClick: (RankedEntry) -> Unit
) {
    val first = entries.getOrNull(0)
    val second = entries.getOrNull(1)
    val third = entries.getOrNull(2)

    GlassCard(cornerRadius = 24.dp, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Left: #2
            Box(modifier = Modifier.weight(1f)) {
                if (second != null) {
                    PodiumSpotCard(
                        entry = second,
                        kind = kind,
                        metricUnit = metricUnit,
                        avatarSize = 62.dp,
                        pedestalHeight = 56.dp,
                        showCrown = false,
                        badgeColor = Color(0xFF94A3B8),
                        myFrameAssetName = myFrameAssetName,
                        myAvatarUrl = myAvatarUrl,
                        onClick = { onEntryClick(second) }
                    )
                }
            }

            // Center: #1 Biggest + Crown (Taaj)
            Box(modifier = Modifier.weight(1.16f)) {
                if (first != null) {
                    PodiumSpotCard(
                        entry = first,
                        kind = kind,
                        metricUnit = metricUnit,
                        avatarSize = 80.dp,
                        pedestalHeight = 76.dp,
                        showCrown = true,
                        badgeColor = Color(0xFFF59E0B),
                        accentGradient = accentGradient,
                        myFrameAssetName = myFrameAssetName,
                        myAvatarUrl = myAvatarUrl,
                        onClick = { onEntryClick(first) }
                    )
                }
            }

            // Right: #3
            Box(modifier = Modifier.weight(1f)) {
                if (third != null) {
                    PodiumSpotCard(
                        entry = third,
                        kind = kind,
                        metricUnit = metricUnit,
                        avatarSize = 58.dp,
                        pedestalHeight = 46.dp,
                        showCrown = false,
                        badgeColor = Color(0xFFD97706),
                        myFrameAssetName = myFrameAssetName,
                        myAvatarUrl = myAvatarUrl,
                        onClick = { onEntryClick(third) }
                    )
                }
            }
        }
    }
}

@Composable
private fun PodiumSpotCard(
    entry: RankedEntry,
    kind: RankingKind,
    metricUnit: String,
    avatarSize: Dp,
    pedestalHeight: Dp,
    showCrown: Boolean,
    badgeColor: Color,
    accentGradient: List<Color>? = null,
    myFrameAssetName: String? = null,
    myAvatarUrl: String? = null,
    onClick: () -> Unit
) {
    val colors = AuraTheme.colors
    val pedestalBrush = if (accentGradient != null) {
        Brush.verticalGradient(accentGradient.map { it.copy(alpha = if (colors.isDark) 0.34f else 0.22f) })
    } else {
        Brush.verticalGradient(
            listOf(
                badgeColor.copy(alpha = if (colors.isDark) 0.26f else 0.16f),
                colors.statContainerBackground
            )
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (showCrown) {
            Text(
                text = "👑",
                fontSize = 26.sp,
                modifier = Modifier.offset(y = 4.dp)
            )
        } else {
            Spacer(modifier = Modifier.height(14.dp))
        }

        Box(contentAlignment = Alignment.BottomCenter) {
            if (kind == RankingKind.ROOM && entry.room != null) {
                RoomRankThumb(
                    room = entry.room,
                    size = avatarSize,
                    frameColors = entry.frameColors
                )
            } else {
                val entryFrame = ProfileStoreData.frameAssetForId(entry.equippedFrameId)
                    ?: if (entry.isCurrentUser) myFrameAssetName else null
                val entryAvatar = entry.avatarUrl.ifBlank {
                    if (entry.isCurrentUser) myAvatarUrl.orEmpty() else ""
                }
                GradientRingAvatar(
                    name = entry.title,
                    avatarIndex = entry.avatarIndex,
                    size = avatarSize,
                    frameColors = entry.frameColors,
                    frameAssetName = entryFrame,
                    avatarUrl = entryAvatar
                )
            }
            Box(
                modifier = Modifier
                    .offset(y = 8.dp)
                    .zIndex(2f)
                    .background(badgeColor, RoundedCornerShape(50))
                    .border(1.5.dp, colors.surface, RoundedCornerShape(50))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "#${entry.rank}",
                    color = colors.onGradient,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = entry.title,
            style = MaterialTheme.typography.labelLarge,
            color = colors.textPrimary,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )

        if (kind == RankingKind.ROOM) {
            Text(
                text = entry.livePeopleLabel,
                style = MaterialTheme.typography.labelSmall,
                color = colors.accentPink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        } else if (kind == RankingKind.FAMILY) {
            Text(
                text = "${entry.memberCount} Members",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary,
                maxLines = 1
            )
        } else {
            Text(
                text = "UID: ${entry.uid}",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary,
                maxLines = 1
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(pedestalHeight)
                .clip(RoundedCornerShape(14.dp))
                .background(pedestalBrush)
                .border(1.dp, badgeColor.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                .padding(horizontal = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "${formatRankScore(entry.score)} $metricUnit",
                style = MaterialTheme.typography.labelMedium,
                color = colors.textPrimary,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun RankingListRow(
    entry: RankedEntry,
    kind: RankingKind,
    metricUnit: String,
    myFrameAssetName: String?,
    myAvatarUrl: String? = null,
    onClick: () -> Unit
) {
    val colors = AuraTheme.colors
    val shape = RoundedCornerShape(18.dp)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = if (entry.isCurrentUser) {
            colors.accentPink.copy(alpha = if (colors.isDark) 0.16f else 0.10f)
        } else {
            colors.cardBackground
        },
        shadowElevation = if (colors.isDark) 0.dp else 3.dp,
        border = BorderStroke(
            1.dp,
            if (entry.isCurrentUser) colors.accentPink else colors.cardBorder
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${entry.rank}",
                style = MaterialTheme.typography.titleMedium,
                color = colors.textSecondary,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.width(30.dp),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.width(6.dp))

            if (kind == RankingKind.ROOM && entry.room != null) {
                RoomRankThumb(
                    room = entry.room,
                    size = 48.dp,
                    frameColors = entry.frameColors
                )
            } else {
                val entryFrame = ProfileStoreData.frameAssetForId(entry.equippedFrameId)
                    ?: if (entry.isCurrentUser) myFrameAssetName else null
                val entryAvatar = entry.avatarUrl.ifBlank {
                    if (entry.isCurrentUser) myAvatarUrl.orEmpty() else ""
                }
                GradientRingAvatar(
                    name = entry.title,
                    avatarIndex = entry.avatarIndex,
                    size = 48.dp,
                    frameColors = entry.frameColors,
                    frameAssetName = entryFrame,
                    avatarUrl = entryAvatar
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                when (kind) {
                    RankingKind.USER -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "UID: ${entry.uid}",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textSecondary
                            )
                            LevelTinyBadge(level = entry.level)
                        }
                    }
                    RankingKind.ROOM -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Room ID: ${entry.uid}",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textSecondary
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Headphones,
                                    contentDescription = null,
                                    tint = colors.accentPink,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = entry.livePeopleLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.accentPink,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                    RankingKind.FAMILY -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Groups,
                                contentDescription = null,
                                tint = colors.accentCyan,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "${entry.memberCount} Members",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textSecondary
                            )
                            LevelTinyBadge(level = entry.level)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formatRankScore(entry.score),
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.accentOrange,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = metricUnit,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary
                )
            }
        }
    }
}

@Composable
private fun StickyMyRankBar(
    optionUnit: String,
    kind: RankingKind,
    myEntry: RankedEntry,
    myFrameAssetName: String?,
    myAvatarUrl: String? = null,
    onClick: () -> Unit
) {
    val colors = AuraTheme.colors

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 10.dp,
                ambientColor = AuraPurple.copy(alpha = 0.25f),
                spotColor = AuraPink.copy(alpha = 0.25f)
            )
            .clickable(onClick = onClick),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.cardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .background(AuraPrimaryBrush, RoundedCornerShape(50))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = if (myEntry.rank > 0) {
                        appStr("My Rank: ${myEntry.rank}", "मेरी रैंक: ${myEntry.rank}")
                    } else {
                        appStr("My Rank: -", "मेरी रैंक: -")
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onGradient,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            if (kind == RankingKind.ROOM && myEntry.room != null) {
                RoomRankThumb(
                    room = myEntry.room,
                    size = 40.dp,
                    frameColors = myEntry.frameColors
                )
            } else {
                GradientRingAvatar(
                    name = myEntry.title,
                    avatarIndex = myEntry.avatarIndex,
                    size = 40.dp,
                    frameColors = myEntry.frameColors,
                    frameAssetName = myFrameAssetName,
                    avatarUrl = myAvatarUrl
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = myEntry.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = when (kind) {
                        RankingKind.ROOM -> "Room ID: ${myEntry.uid}"
                        RankingKind.FAMILY -> "${myEntry.memberCount} Members"
                        RankingKind.USER -> "UID: ${myEntry.uid} • Lv.${myEntry.level}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = "${formatRankScore(myEntry.score)} $optionUnit",
                style = MaterialTheme.typography.titleSmall,
                color = colors.accentPink,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
private fun RoomRankThumb(
    room: LiveRoom,
    size: Dp,
    frameColors: List<Color>
) {
    val colors = AuraTheme.colors
    val coverColors = RoomCatalog.roomCardGradients[
        room.gradientIndex.mod(RoomCatalog.roomCardGradients.size)
    ]
    val shape = RoundedCornerShape(14.dp)

    Box(
        modifier = Modifier
            .size(size)
            .clip(shape)
            .background(Brush.linearGradient(coverColors))
            .border(2.dp, Brush.linearGradient(frameColors), shape),
        contentAlignment = Alignment.Center
    ) {
        val coverModel = room.photoPath?.trim()?.takeIf { it.isNotBlank() }?.let { src ->
            if (src.startsWith("http://") || src.startsWith("https://")) src else File(src)
        }
        if (coverModel != null) {
            AsyncImage(
                model = coverModel,
                contentDescription = room.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = room.emoji,
                fontSize = (size.value * 0.44f).sp,
                color = colors.onGradient
            )
        }
    }
}

@Composable
private fun LevelTinyBadge(level: Int) {
    val colors = AuraTheme.colors
    Row(
        modifier = Modifier
            .background(AuraPrimaryBrush, RoundedCornerShape(50))
            .padding(horizontal = 7.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.WorkspacePremium,
            contentDescription = null,
            tint = colors.onGradient,
            modifier = Modifier.size(11.dp)
        )
        Spacer(modifier = Modifier.width(2.dp))
        Text(
            text = "Lv.$level",
            color = colors.onGradient,
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

private fun formatRankScore(score: Long): String {
    return NumberFormat.getNumberInstance(Locale("en", "IN")).format(score)
}
