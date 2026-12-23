package com.auralive.app.ui.components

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.auralive.app.data.CloudflareR2Uploader
import com.auralive.app.data.GiftMediaType
import com.auralive.app.data.ProfileStoreData
import com.auralive.app.data.RoomGift
import com.auralive.app.data.RoomGiftCatalog
import com.auralive.app.data.UserProfile
import com.auralive.app.data.appStr
import com.auralive.app.room.RoomController
import com.auralive.app.room.RoomParticipant
import com.auralive.app.room.RoomSessionState
import com.auralive.app.ui.theme.AuraCyan
import com.auralive.app.ui.theme.AuraHorizontalBrush
import com.auralive.app.ui.theme.AuraPink
import com.auralive.app.ui.theme.AuraPrimaryBrush
import com.auralive.app.ui.theme.AuraPurple
import com.auralive.app.ui.theme.AuraTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoomGiftSheet(
    session: RoomSessionState,
    profile: UserProfile,
    ownedItemIds: Set<String> = emptySet(),
    onDismiss: () -> Unit,
    onOpenWallet: () -> Unit,
    onSendGift: (gift: RoomGift, recipients: List<RoomParticipant>, isAll: Boolean, isSelf: Boolean) -> Unit
) {
    val colors = AuraTheme.colors
    val context = LocalContext.current
    val screenHeight = LocalConfiguration.current.screenHeightDp.dp
    val maxSheetHeight = (screenHeight * 0.68f).coerceIn(480.dp, 580.dp)

    LaunchedEffect(Unit) {
        CloudflareR2Uploader.fetchR2Catalog()?.let { catalog ->
            ProfileStoreData.mergeRemoteCatalog(catalog)
            RoomGiftCatalog.mergeRemoteGifts(catalog.publicItems + catalog.hiddenItems)
        }
        withContext(Dispatchers.IO) {
            RoomGiftCatalog.allGifts
                .filter { it.mediaType == GiftMediaType.SVGA }
                .forEach { gift ->
                    AuraSvgaParser.getOrLoadIconBitmap(context, gift.mediaUrl)
                }
        }
    }

    val mySeatNumber = session.seatNumberOf(RoomController.LOCAL_USER_ID)
    val occupiedSeats = remember(session) {
        session.seats.filter { it.occupant != null }
    }
    val allSeatedParticipants = remember(occupiedSeats) {
        occupiedSeats.mapNotNull { it.occupant }
    }

    // Selection is bound to userId (person), NOT seatNumber.
    var isAllSelected by remember { mutableStateOf(false) }
    var selectedRecipients by remember { mutableStateOf<Map<String, RoomParticipant>>(emptyMap()) }
    var selectedGift by remember { mutableStateOf<RoomGift?>(null) }
    var lowDiamondWarning by remember { mutableStateOf(false) }

    // Audience user cannot send Self gift: clear LOCAL_USER_ID if local user leaves seat while sheet is open.
    LaunchedEffect(mySeatNumber) {
        if (mySeatNumber == null && selectedRecipients.containsKey(RoomController.LOCAL_USER_ID)) {
            selectedRecipients = selectedRecipients - RoomController.LOCAL_USER_ID
            isAllSelected = false
        }
    }

    // Keep "All" synchronized if seats change while "All" is toggled on.
    LaunchedEffect(isAllSelected, allSeatedParticipants) {
        if (isAllSelected) {
            selectedRecipients = allSeatedParticipants.associateBy { it.userId }
        }
    }

    val effectiveTargets = remember(selectedRecipients) {
        selectedRecipients.values.toList()
    }
    val offSeatSelected = remember(selectedRecipients, session) {
        selectedRecipients.values.filter { target ->
            session.seatNumberOf(target.userId) == null
        }
    }
    val myEquippedSvga = remember(profile.equippedFrameId) {
        ProfileStoreData.frameSvgaForId(profile.equippedFrameId)
    }

    val currentGift = selectedGift
    val totalCost = if (currentGift != null && effectiveTargets.isNotEmpty()) {
        currentGift.priceDiamonds * effectiveTargets.size
    } else {
        0
    }
    val canSend = currentGift != null && effectiveTargets.isNotEmpty()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surface,
        contentColor = colors.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = maxSheetHeight)
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 4.dp)
        ) {
            // Top Dynamic Recipient Row: ONLY currently seated users (with seat number), and "All" ALWAYS at the end.
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp)
            ) {
                // 1. Currently Occupied Seat Users (live updated; empty seats never shown; scrolls left-right cleanly)
                items(
                    items = occupiedSeats,
                    key = { seat -> "seat_${seat.seatNumber}_${seat.occupant?.userId.orEmpty()}" }
                ) { seat ->
                    val occupant = seat.occupant ?: return@items
                    val isMe = occupant.userId == RoomController.LOCAL_USER_ID
                    val isSelected = !isAllSelected && selectedRecipients.containsKey(occupant.userId)
                    val displayName = if (isMe) {
                        profile.name.ifBlank { occupant.name }
                    } else {
                        occupant.name
                    }
                    val labelBelow = if (isMe) {
                        "Self"
                    } else {
                        displayName.trim().split(" ").firstOrNull().orEmpty().ifBlank { displayName }
                    }
                    val displayAvatarIndex = if (isMe) profile.avatarIndex else occupant.avatarIndex
                    val displayAvatarUrl = if (isMe) profile.avatarUrl else occupant.avatarUrl
                    val displaySvga = if (isMe) {
                        myEquippedSvga
                    } else {
                        occupant.frameId?.let { ProfileStoreData.frameSvgaForId(it) }
                    }

                    Column(
                        modifier = Modifier
                            .width(62.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                lowDiamondWarning = false
                                isAllSelected = false
                                selectedRecipients = if (isSelected) {
                                    emptyMap()
                                } else {
                                    mapOf(occupant.userId to occupant)
                                }
                            }
                            .padding(vertical = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier.size(54.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
                                    .then(
                                        if (isSelected) {
                                            Modifier.border(3.dp, AuraHorizontalBrush, CircleShape)
                                        } else {
                                            Modifier.border(1.dp, colors.cardBorder, CircleShape)
                                        }
                                    )
                                    .padding(3.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                AvatarWithFrame(
                                    name = displayName,
                                    avatarIndex = displayAvatarIndex,
                                    svgaSource = displaySvga,
                                    size = 44.dp,
                                    avatarUrl = displayAvatarUrl
                                )
                            }

                            // Small seat number badge at top-right corner
                            Surface(
                                modifier = Modifier.align(Alignment.TopEnd),
                                shape = CircleShape,
                                color = if (isSelected) colors.accentPink else colors.surface,
                                border = BorderStroke(1.dp, if (isSelected) colors.onGradient else colors.cardBorder)
                            ) {
                                Text(
                                    text = seat.seatNumber.toString(),
                                    color = if (isSelected) colors.onGradient else colors.textPrimary,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = labelBelow,
                            color = if (isSelected) colors.accentPink else colors.textSecondary,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // 2. "All" Circle ALWAYS at the end of the line
                item(key = "recipient_all") {
                    val hasSeatedUsers = allSeatedParticipants.isNotEmpty()
                    Column(
                        modifier = Modifier
                            .width(62.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = hasSeatedUsers) {
                                lowDiamondWarning = false
                                if (isAllSelected) {
                                    isAllSelected = false
                                    selectedRecipients = emptyMap()
                                } else {
                                    isAllSelected = true
                                    selectedRecipients = allSeatedParticipants.associateBy { it.userId }
                                }
                            }
                            .padding(vertical = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier.size(54.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(CircleShape)
                                    .background(
                                        brush = if (isAllSelected) AuraPrimaryBrush else SolidColor(colors.statContainerBackground)
                                    )
                                    .border(
                                        width = if (isAllSelected) 3.dp else 1.2.dp,
                                        brush = if (isAllSelected) AuraHorizontalBrush else SolidColor(colors.cardBorder),
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Rounded.Groups,
                                        contentDescription = "All",
                                        tint = if (isAllSelected) colors.onGradient else colors.accentPink,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "All",
                                        color = if (isAllSelected) colors.onGradient else colors.textPrimary,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "All",
                            color = if (isAllSelected) colors.accentPink else colors.textSecondary,
                            fontSize = 11.sp,
                            fontWeight = if (isAllSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }

            // Show chip if a selected person left their seat so user sees gift still tracks that person
            if (offSeatSelected.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(top = 2.dp, bottom = 4.dp)
                ) {
                    items(offSeatSelected, key = { "off_${it.userId}" }) { person ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = colors.accentPurple.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, colors.accentPink.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .clickable {
                                        selectedRecipients = selectedRecipients - person.userId
                                    }
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Selected: ${person.name.split(" ").firstOrNull() ?: person.name}",
                                    color = colors.accentPink,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Remove",
                                    tint = colors.accentPink,
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = colors.cardBorder, thickness = 0.6.dp)
            Spacer(modifier = Modifier.height(6.dp))

            if (lowDiamondWarning) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = colors.error.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, colors.error.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = appStr(
                                "Not enough Diamonds! Recharge from Wallet.",
                                "डायमंड कम हैं! वॉलेट से रिचार्ज करें।"
                            ),
                            color = colors.error,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    onDismiss()
                                    onOpenWallet()
                                },
                            shape = RoundedCornerShape(50),
                            color = colors.error
                        ) {
                            Text(
                                text = "Wallet",
                                color = colors.onGradient,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // Gifts Grid (taller sheet so 2 full rows display clearly without clipping, scrolls vertically for more)
            val giftList = remember(ownedItemIds, RoomGiftCatalog.catalogRevision) {
                RoomGiftCatalog.visibleGifts(ownedItemIds)
            }
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 240.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(top = 4.dp, bottom = 12.dp)
            ) {
                items(giftList, key = { it.id }) { gift ->
                    val isSelected = selectedGift?.id == gift.id
                    val giftColors = gift.accentColors.map { Color(it) }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                lowDiamondWarning = false
                                selectedGift = gift
                            },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) {
                            colors.accentPurple.copy(alpha = if (colors.isDark) 0.22f else 0.12f)
                        } else {
                            colors.statContainerBackground
                        },
                        border = BorderStroke(
                            width = if (isSelected) 1.6.dp else 0.8.dp,
                            brush = if (isSelected) AuraHorizontalBrush else SolidColor(colors.cardBorder)
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            if (gift.mediaType == GiftMediaType.SVGA && !gift.mediaUrl.isNullOrBlank()) {
                                Box(
                                    modifier = Modifier.size(50.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    SvgaStaticIcon(
                                        svgaSource = gift.mediaUrl,
                                        fallbackEmoji = gift.emoji,
                                        fallbackFontSize = 26.sp,
                                        modifier = Modifier.size(48.dp)
                                    )
                                }
                            } else if (gift.mediaType == GiftMediaType.IMAGE && !gift.mediaUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = gift.mediaUrl,
                                    contentDescription = gift.name,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size(48.dp)
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(50.dp)
                                        .background(
                                            Brush.radialGradient(
                                                listOf(
                                                    giftColors.first().copy(alpha = 0.28f),
                                                    Color.Transparent
                                                )
                                            ),
                                            CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = gift.emoji,
                                        fontSize = 26.sp
                                    )
                                    Text(
                                        text = "MP4",
                                        color = colors.accentPink,
                                        fontSize = 7.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .background(colors.surface, RoundedCornerShape(4.dp))
                                            .padding(horizontal = 3.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                AutoSizeGiftNameText(
                                    text = gift.name,
                                    color = colors.textPrimary
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Diamond,
                                    contentDescription = null,
                                    tint = AuraCyan,
                                    modifier = Modifier.size(11.dp)
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Text(
                                    text = gift.priceDiamonds.toString(),
                                    color = colors.textSecondary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Bottom Row: Diamond Balance + Send Button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable {
                            onDismiss()
                            onOpenWallet()
                        },
                    shape = RoundedCornerShape(50),
                    color = colors.statContainerBackground,
                    border = BorderStroke(1.dp, colors.cardBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Diamond,
                            contentDescription = "Diamonds",
                            tint = AuraCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = profile.diamonds.toString(),
                            color = colors.textPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "+",
                            color = colors.accentPink,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(
                            brush = if (canSend) {
                                AuraHorizontalBrush
                            } else {
                                SolidColor(colors.statContainerBackground)
                            }
                        )
                        .then(
                            if (!canSend) {
                                Modifier.border(1.dp, colors.cardBorder, RoundedCornerShape(50))
                            } else {
                                Modifier
                            }
                        )
                        .clickable(enabled = canSend) {
                            val gift = selectedGift ?: return@clickable
                            if (effectiveTargets.isEmpty()) return@clickable
                            val cost = gift.priceDiamonds * effectiveTargets.size
                            if (profile.diamonds < cost) {
                                lowDiamondWarning = true
                            } else {
                                val isSelfOnly = effectiveTargets.size == 1 &&
                                    effectiveTargets.first().userId == RoomController.LOCAL_USER_ID
                                onSendGift(gift, effectiveTargets, isAllSelected, isSelfOnly)
                            }
                        }
                        .padding(horizontal = 24.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = if (canSend) colors.onGradient else colors.textMuted,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (canSend) "Send (💎 $totalCost)" else "Send",
                            color = if (canSend) colors.onGradient else colors.textMuted,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AutoSizeGiftNameText(
    text: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    val initialSize = when {
        text.length > 16 -> 8.5f
        text.length > 11 -> 9.5f
        else -> 11f
    }
    var fontSizeSp by remember(text) { mutableStateOf(initialSize) }
    var allowTwoLines by remember(text) { mutableStateOf(false) }

    Text(
        text = text,
        color = color,
        fontSize = fontSizeSp.sp,
        lineHeight = (fontSizeSp + 2f).sp,
        fontWeight = FontWeight.Bold,
        maxLines = if (allowTwoLines) 2 else 1,
        softWrap = allowTwoLines,
        overflow = TextOverflow.Clip,
        textAlign = TextAlign.Center,
        modifier = modifier.fillMaxWidth(),
        onTextLayout = { result ->
            if (result.didOverflowWidth || result.hasVisualOverflow) {
                if (fontSizeSp > 7.5f) {
                    fontSizeSp = (fontSizeSp - 0.5f).coerceAtLeast(7.5f)
                } else if (!allowTwoLines) {
                    allowTwoLines = true
                }
            }
        }
    )
}
