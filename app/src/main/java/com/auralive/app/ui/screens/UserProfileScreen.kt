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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.PersonAddAlt1
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.auralive.app.data.AppIconManager
import com.auralive.app.data.DiscoverUser
import com.auralive.app.data.MomentPost
import com.auralive.app.data.ProfileStoreData
import com.auralive.app.data.RoomCatalog
import com.auralive.app.data.RoomGift
import com.auralive.app.data.RoomGiftCatalog
import com.auralive.app.data.TopGifterEntry
import com.auralive.app.data.UserProfileWallData
import com.auralive.app.data.appStr
import com.auralive.app.ui.components.AlphaVideoScaleMode
import com.auralive.app.ui.components.AuraGlassButton
import com.auralive.app.ui.components.AuraGradientButton
import com.auralive.app.ui.components.AvatarWithFrame
import com.auralive.app.ui.components.DynamicAppIcon
import com.auralive.app.ui.components.FamilyNameplateBadge
import com.auralive.app.ui.components.GiftThumbIcon
import com.auralive.app.ui.components.VipAssetVisualLayer
import com.auralive.app.ui.components.VipNameplateBadge
import com.auralive.app.ui.components.WealthLevelIconBadge
import com.auralive.app.ui.theme.AuraPink
import com.auralive.app.ui.theme.AuraPurple
import com.auralive.app.ui.theme.AuraTheme

private val WallGold = Color(0xFFD4AF37)
private val WallBrightGold = Color(0xFFFACC15)
private val WallOliveTop = Color(0xFF282412)
private val WallOliveMid = Color(0xFF19170B)
private val WallOliveBottom = Color(0xFF0E0D06)
private val WallGlassFill = Color(0x14FFFFFF)
private val WallCardFill = Color(0xFF201D0F)
private val WallBorderSoft = Color(0x33D4AF37)

private data class WallBadgeItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val unlocked: Boolean
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserProfileScreen(
    user: DiscoverUser,
    wallData: UserProfileWallData?,
    isMe: Boolean,
    isFollowing: Boolean,
    isUploadingCover: Boolean = false,
    userMoments: List<MomentPost> = emptyList(),
    hasRoom: Boolean = false,
    onBack: () -> Unit,
    onToggleFollow: () -> Unit,
    onMessageClick: () -> Unit,
    onChangeCoverPhoto: () -> Unit = {},
    onOpenFamily: (String?) -> Unit = {},
    onOpenGifterProfile: (String) -> Unit = {},
    onReportUserClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val colors = AuraTheme.colors
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = About me, 1 = Trends
    var showAllGiftersSheet by remember { mutableStateOf(false) }

    val displayName = wallData?.name?.ifBlank { null } ?: user.name.ifBlank { "Aura User" }
    val displayUid = wallData?.uid?.ifBlank { null } ?: user.uid
    val displayAvatarUrl = wallData?.avatarUrl?.ifBlank { null } ?: user.avatarUrl
    val displayCoverUrl = wallData?.coverUrl.orEmpty()
    val displayBio = wallData?.bio?.ifBlank { null }
        ?: user.bio.takeIf { it.isNotBlank() && !it.startsWith("UID:") }
        ?: appStr("This user has not written a bio yet.", "इस यूज़र ने अभी बायो नहीं लिखा है।")
    val displayFrameId = wallData?.equippedFrameId ?: user.equippedFrameId
    val displayFrameSvga = remember(displayFrameId) {
        ProfileStoreData.frameAssetForId(displayFrameId)
    }
    val displayCountry = wallData?.country.orEmpty()
    val displayLevel = (wallData?.level ?: 1).coerceAtLeast(1)
    val displayVipLevel = wallData?.vipLevel ?: 0
    val vipCatalogRev = ProfileStoreData.catalogRevision
    val equippedCardId = wallData?.equippedProfileCardId
    val shouldShowProfileCard = displayVipLevel > 0 && if (isMe) {
        !equippedCardId.isNullOrBlank()
    } else {
        equippedCardId != "" && (!equippedCardId.isNullOrBlank() || equippedCardId == null)
    }
    val vipProfileCardAsset = remember(displayVipLevel, vipCatalogRev, shouldShowProfileCard) {
        if (shouldShowProfileCard) ProfileStoreData.vipProfileCardAssetFor(displayVipLevel) else null
    }
    val followCount = wallData?.followCount ?: user.followingCount
    val fansCount = (wallData?.fansCount ?: user.followersCount) + if (!isMe && isFollowing) 1 else 0
    val wealthCount = wallData?.wealthXp ?: 0L
    val charmCount = wallData?.charmTotal ?: 0L
    val receivedGifts = wallData?.receivedGifts ?: emptyMap()
    val topGifters = wallData?.topGifters ?: emptyList()

    val catalogGifts = remember(RoomGiftCatalog.catalogRevision) {
        RoomGiftCatalog.visibleGifts()
    }
    val collectedCount = remember(catalogGifts, receivedGifts) {
        catalogGifts.count { (receivedGifts[it.id] ?: 0) > 0 }
    }

    val badges = remember(
        displayLevel,
        displayVipLevel,
        charmCount,
        collectedCount,
        wallData?.familyName,
        hasRoom,
        topGifters.size
    ) {
        listOf(
            WallBadgeItem(
                id = "badge_wealth",
                title = "Wealth Lv.$displayLevel",
                subtitle = "Level Progress",
                icon = Icons.Rounded.Star,
                accent = WallBrightGold,
                unlocked = displayLevel >= 1
            ),
            WallBadgeItem(
                id = "badge_vip",
                title = if (displayVipLevel > 0) "VIP $displayVipLevel" else "Royal VIP",
                subtitle = if (displayVipLevel > 0) "Active Tier" else "Get VIP",
                icon = Icons.Rounded.AutoAwesome,
                accent = Color(0xFFF59E0B),
                unlocked = displayVipLevel > 0
            ),
            WallBadgeItem(
                id = "badge_charm",
                title = "Charm Star",
                subtitle = if (charmCount > 0) "${RoomCatalog.formatCompactCount(charmCount)} Charm" else "Receive Gifts",
                icon = Icons.Rounded.Favorite,
                accent = Color(0xFFEC4899),
                unlocked = charmCount > 0L
            ),
            WallBadgeItem(
                id = "badge_collector",
                title = "Gift Collector",
                subtitle = "$collectedCount Gifts",
                icon = Icons.Rounded.CardGiftcard,
                accent = Color(0xFFA855F7),
                unlocked = collectedCount > 0
            ),
            WallBadgeItem(
                id = "badge_family",
                title = "Family Honor",
                subtitle = wallData?.familyName?.ifBlank { "Join Family" } ?: "Join Family",
                icon = Icons.Rounded.Groups,
                accent = Color(0xFF38BDF8),
                unlocked = !wallData?.familyName.isNullOrBlank()
            ),
            WallBadgeItem(
                id = "badge_host",
                title = "Room Host",
                subtitle = if (hasRoom) "Room Owner" else "Create Room",
                icon = Icons.Rounded.Home,
                accent = Color(0xFF22C55E),
                unlocked = hasRoom || topGifters.isNotEmpty()
            )
        )
    }

    Scaffold(
        containerColor = WallOliveBottom,
        bottomBar = {
            if (!isMe) {
                Surface(
                    color = Color(0xEE141208),
                    border = BorderStroke(0.6.dp, WallBorderSoft)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (isFollowing) {
                            AuraGlassButton(
                                text = "Following",
                                onClick = onToggleFollow,
                                modifier = Modifier.weight(1f),
                                borderColor = WallGold.copy(alpha = 0.5f),
                                contentColor = Color.White,
                                leadingIcon = {
                                    DynamicAppIcon(
                                        slotKey = "wall_followed",
                                        aliases = listOf("wall_follow", "follow"),
                                        fallbackVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = WallBrightGold,
                                        modifier = Modifier.size(18.dp),
                                        remoteModifier = Modifier.size(22.dp)
                                    )
                                }
                            )
                        } else {
                            AuraGradientButton(
                                text = "Follow",
                                onClick = onToggleFollow,
                                modifier = Modifier.weight(1f),
                                leadingIcon = {
                                    DynamicAppIcon(
                                        slotKey = "wall_follow",
                                        aliases = listOf("follow"),
                                        fallbackVector = Icons.Rounded.PersonAddAlt1,
                                        contentDescription = null,
                                        tint = colors.onGradient,
                                        modifier = Modifier.size(18.dp),
                                        remoteModifier = Modifier.size(22.dp)
                                    )
                                }
                            )
                        }

                        AuraGradientButton(
                            text = "Message",
                            onClick = onMessageClick,
                            modifier = Modifier.weight(1f),
                            leadingIcon = {
                                DynamicAppIcon(
                                    slotKey = "wall_message",
                                    aliases = listOf("message"),
                                    fallbackVector = Icons.Rounded.ChatBubbleOutline,
                                    contentDescription = null,
                                    tint = colors.onGradient,
                                    modifier = Modifier.size(18.dp),
                                    remoteModifier = Modifier.size(22.dp)
                                )
                            }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (vipProfileCardAsset != null) {
                        Brush.verticalGradient(listOf(Color(0xFF0E1629), Color(0xFF070B14)))
                    } else {
                        Brush.verticalGradient(listOf(WallOliveTop, WallOliveMid, WallOliveBottom))
                    }
                )
                .padding(bottom = innerPadding.calculateBottomPadding())
                .verticalScroll(rememberScrollState())
        ) {
            // 1. Top Wall / Cover Photo Section
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (vipProfileCardAsset != null) 296.dp else 250.dp)
            ) {
                if (displayCoverUrl.isNotBlank()) {
                    AsyncImage(
                        model = displayCoverUrl,
                        contentDescription = "Profile Wall",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        Color(0xFF450A0A),
                                        Color(0xFF7F1D1D),
                                        Color(0xFF1E1B0C)
                                    )
                                )
                            )
                    ) {
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoCamera,
                                contentDescription = null,
                                tint = WallBrightGold.copy(alpha = 0.45f),
                                modifier = Modifier.size(34.dp)
                            )
                            if (isMe) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = appStr("Tap top-right to set Wall photo", "वॉल फोटो सेट करने के लिए ऊपर दाईं ओर टैप करें"),
                                    color = Color.White.copy(alpha = 0.72f),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                // Bottom fade into the curved profile sheet (subtle when Profile Card is overlaid)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (vipProfileCardAsset != null) 34.dp else 90.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Transparent,
                                    if (vipProfileCardAsset != null) Color(0x660B1020) else Color(0xCC19170B)
                                )
                            )
                        )
                )

                // Top Bar inside Cover
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val backIconRev = AppIconManager.iconRevision
                    val hasBackIcon = remember(backIconRev) {
                        AppIconManager.resolve("wall_back", listOf("back")) != null
                    }
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .then(
                                if (hasBackIcon) Modifier
                                else Modifier.background(Color.Black.copy(alpha = 0.45f))
                            )
                    ) {
                        DynamicAppIcon(
                            slotKey = "wall_back",
                            aliases = listOf("back"),
                            fallbackVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp),
                            remoteModifier = Modifier.size(32.dp)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (isMe) {
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable(enabled = !isUploadingCover, onClick = onChangeCoverPhoto),
                                shape = RoundedCornerShape(50),
                                color = Color.Black.copy(alpha = 0.56f),
                                border = BorderStroke(0.9.dp, WallGold.copy(alpha = 0.65f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (isUploadingCover) {
                                        CircularProgressIndicator(
                                            color = WallBrightGold,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    } else {
                                        DynamicAppIcon(
                                            slotKey = "wall_set_wall",
                                            aliases = listOf("set_wall"),
                                            fallbackVector = Icons.Rounded.Edit,
                                            contentDescription = "Set Wall",
                                            tint = WallBrightGold,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = if (isUploadingCover) "Uploading..." else appStr("Set Wall", "वॉल सेट करें"),
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        if (!isMe) {
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable(onClick = onReportUserClick),
                                shape = RoundedCornerShape(50),
                                color = Color.Black.copy(alpha = 0.56f),
                                border = BorderStroke(0.9.dp, Color(0xFFF87171).copy(alpha = 0.7f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Flag,
                                        contentDescription = "Report",
                                        tint = Color(0xFFF87171),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = appStr("Report", "रिपोर्ट"),
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.Black.copy(alpha = 0.48f)
                        ) {
                            Text(
                                text = if (displayCoverUrl.isNotBlank()) "1/1" else "0/1",
                                color = Color.White.copy(alpha = 0.88f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // 2. Overlapping Profile Wall Sheet (wing border aligns at banner bottom; avatar sits cleanly below wings)
            val sheetShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = if (vipProfileCardAsset != null) (-84).dp else (-24).dp),
                shape = if (vipProfileCardAsset != null) androidx.compose.ui.graphics.RectangleShape else sheetShape,
                color = if (vipProfileCardAsset != null) Color.Transparent else WallOliveMid,
                border = if (vipProfileCardAsset != null) null else BorderStroke(1.dp, WallGold.copy(alpha = 0.45f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (vipProfileCardAsset == null) Modifier.clip(sheetShape) else Modifier)
                        .clipToBounds()
                ) {
                    if (vipProfileCardAsset != null) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .padding(top = 84.dp)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.Transparent,
                                            Color(0xFF0E1629),
                                            Color(0xFF070B14)
                                        )
                                    )
                                )
                        )
                        VipAssetVisualLayer(
                            asset = vipProfileCardAsset,
                            scaleMode = AlphaVideoScaleMode.FILL_WIDTH_TOP,
                            scrimAlpha = 0f,
                            modifier = Modifier.matchParentSize()
                        )
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (vipProfileCardAsset == null) {
                                    Modifier
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(WallOliveTop, WallOliveMid, WallOliveBottom)
                                            )
                                        )
                                        .padding(horizontal = 16.dp, vertical = 16.dp)
                                } else {
                                    Modifier.padding(start = 16.dp, end = 16.dp, top = 124.dp, bottom = 16.dp)
                                }
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                    // Centered Avatar with Frame
                    AvatarWithFrame(
                        name = displayName,
                        avatarIndex = user.avatarIndex,
                        svgaSource = displayFrameSvga,
                        size = if (vipProfileCardAsset != null) 92.dp else 86.dp,
                        avatarUrl = displayAvatarUrl
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Name + VIP + Country Flag
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = displayName,
                            color = WallBrightGold,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (displayVipLevel > 0) {
                            Spacer(modifier = Modifier.width(6.dp))
                            VipNameplateBadge(
                                vipLevel = displayVipLevel,
                                compact = false
                            )
                        }
                        if (displayCountry.isNotBlank()) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = countryFlagEmoji(displayCountry),
                                fontSize = 15.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Wealth Level Badge + UID + Copy icon
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        WealthLevelIconBadge(
                            level = displayLevel,
                            compact = false
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    clipboard.setText(AnnotatedString(displayUid))
                                    Toast.makeText(context, "UID copied: $displayUid", Toast.LENGTH_SHORT).show()
                                }
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "UID:$displayUid",
                                color = Color.White.copy(alpha = 0.88f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Copy UID",
                                tint = Color.White.copy(alpha = 0.72f),
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }

                    // Family Nameplate Tag (Cloudflare family/nameplate overlay + Family Name text)
                    val famName = wallData?.familyName.orEmpty()
                    if (famName.isNotBlank()) {
                        val famTargetId = wallData?.familyId?.ifBlank { null }
                        Spacer(modifier = Modifier.height(8.dp))
                        FamilyNameplateBadge(
                            familyName = famName,
                            familyLevel = wallData?.familyLevel ?: 1,
                            compact = false,
                            onClick = if (isMe || !famTargetId.isNullOrBlank()) {
                                { onOpenFamily(famTargetId) }
                            } else null
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // 3. 4-Column Stats Pill Box: Follow | Fans | Wealth | Charm
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = WallGlassFill,
                        border = BorderStroke(0.7.dp, WallBorderSoft)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 13.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            WallStatColumn(
                                value = RoomCatalog.formatCompactCount(followCount),
                                label = "Follow"
                            )
                            WallStatColumn(
                                value = RoomCatalog.formatCompactCount(fansCount),
                                label = "Fans"
                            )
                            WallStatColumn(
                                value = RoomCatalog.formatCompactCount(wealthCount),
                                label = "Wealth"
                            )
                            WallStatColumn(
                                value = RoomCatalog.formatCompactCount(charmCount),
                                label = "Charm"
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Bio Line
                    Text(
                        text = displayBio,
                        color = Color.White.copy(alpha = 0.78f),
                        fontSize = 13.sp,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Start
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // 4. Tabs Row: About me | Trends
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(26.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf("About me", "Trends").forEachIndexed { idx, tabLabel ->
                            val isSelected = selectedTab == idx
                            Column(
                                modifier = Modifier
                                    .clickable { selectedTab = idx }
                                    .padding(vertical = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = tabLabel,
                                    color = if (isSelected) WallBrightGold else Color.White.copy(alpha = 0.65f),
                                    fontSize = 15.sp,
                                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .width(24.dp)
                                        .height(3.dp)
                                        .background(
                                            color = if (isSelected) WallBrightGold else Color.Transparent,
                                            shape = RoundedCornerShape(50)
                                        )
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    if (selectedTab == 0) {
                        // === ABOUT ME TAB ===

                        // A. Top 3 Gifters Ranking
                        WallSectionHeader(
                            title = appStr("Top 3 Gifters", "टॉप 3 गिफ्ट भेजने वाले"),
                            trailing = if (topGifters.isNotEmpty()) "${topGifters.size} Gifters" else "0 Gifters",
                            onTrailingClick = if (topGifters.size > 3) {
                                { showAllGiftersSheet = true }
                            } else null
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = WallCardFill,
                            border = BorderStroke(0.9.dp, WallBorderSoft)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val top3 = topGifters.take(3)
                                val rankColors = listOf(
                                    Color(0xFFFACC15), // Gold #1
                                    Color(0xFFE2E8F0), // Silver #2
                                    Color(0xFFF59E0B)  // Bronze #3
                                )
                                for (rankIdx in 0..2) {
                                    val gifter = top3.getOrNull(rankIdx)
                                    val rankTint = rankColors[rankIdx]
                                    TopGifterRankRow(
                                        rank = rankIdx + 1,
                                        rankColor = rankTint,
                                        gifter = gifter,
                                        onClick = {
                                            if (gifter != null && gifter.userId.isNotBlank()) {
                                                onOpenGifterProfile(gifter.userId)
                                            }
                                        }
                                    )
                                    if (rankIdx < 2) {
                                        HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // B. My Family Banner
                        val targetFamilyIdForClick = wallData?.familyId?.ifBlank { null }
                        val canOpenFamilyCard = isMe || !targetFamilyIdForClick.isNullOrBlank()
                        WallSectionHeader(
                            title = "My family",
                            trailing = null,
                            onTrailingClick = if (canOpenFamilyCard) {
                                { onOpenFamily(targetFamilyIdForClick) }
                            } else null
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .then(
                                    if (canOpenFamilyCard) {
                                        Modifier.clickable { onOpenFamily(targetFamilyIdForClick) }
                                    } else {
                                        Modifier
                                    }
                                ),
                            shape = RoundedCornerShape(16.dp),
                            color = Color.Transparent,
                            border = BorderStroke(1.3.dp, WallGold.copy(alpha = 0.8f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(
                                                Color(0xFF9A3412).copy(alpha = 0.72f),
                                                Color(0xFFEA580C).copy(alpha = 0.45f),
                                                Color(0xFF78350F).copy(alpha = 0.72f)
                                            )
                                        )
                                    )
                                    .padding(horizontal = 14.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.45f))
                                        .border(1.2.dp, WallBrightGold, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val famLogoUrl = wallData?.familyLogoUrl.orEmpty()
                                    if (famLogoUrl.isNotBlank()) {
                                        AsyncImage(
                                            model = famLogoUrl,
                                            contentDescription = famName,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.EmojiEvents,
                                            contentDescription = null,
                                            tint = WallBrightGold,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (famName.isNotBlank()) famName else appStr("No Family Joined", "कोई फैमिली नहीं जुड़ी"),
                                        color = Color.White,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Rounded.Groups,
                                            contentDescription = null,
                                            tint = WallBrightGold.copy(alpha = 0.85f),
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (famName.isNotBlank()) {
                                                "${(wallData?.familyMembersCount ?: 1).coerceAtLeast(1)}/140"
                                            } else if (isMe) {
                                                appStr("Tap to create or join a family", "फैमिली बनाने या जुड़ने के लिए टैप करें")
                                            } else {
                                                "0/140"
                                            },
                                            color = Color.White.copy(alpha = 0.8f),
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                                if (canOpenFamilyCard) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = WallBrightGold
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // C. Gift Wall
                        WallSectionHeader(
                            title = appStr("Gift Wall", "गिफ्ट वॉल"),
                            trailing = "$collectedCount/${catalogGifts.size}"
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = WallCardFill,
                            border = BorderStroke(0.9.dp, WallBorderSoft)
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                catalogGifts.chunked(4).forEach { rowGifts ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        rowGifts.forEach { gift ->
                                            val count = receivedGifts[gift.id] ?: 0
                                            GiftWallCell(
                                                gift = gift,
                                                receivedCount = count,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        repeat(4 - rowGifts.size) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // D. CP Wall
                        WallSectionHeader(
                            title = appStr("CP Wall", "सीपी वॉल"),
                            trailing = if (!wallData?.cpPartnerName.isNullOrBlank()) {
                                "${RoomCatalog.formatCompactCount(wallData?.cpPoints ?: 0L)} Intimacy"
                            } else "0 Intimacy"
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = Color.Transparent,
                            border = BorderStroke(1.dp, AuraPink.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(
                                                AuraPurple.copy(alpha = 0.25f),
                                                AuraPink.copy(alpha = 0.20f),
                                                WallCardFill
                                            )
                                        )
                                    )
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    AvatarWithFrame(
                                        name = displayName,
                                        avatarIndex = user.avatarIndex,
                                        svgaSource = null,
                                        size = 48.dp,
                                        avatarUrl = displayAvatarUrl
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = displayName,
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Rounded.Favorite,
                                        contentDescription = "CP Heart",
                                        tint = AuraPink,
                                        modifier = Modifier.size(26.dp)
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = if (!wallData?.cpPartnerName.isNullOrBlank()) "CP" else "Open",
                                        color = WallBrightGold,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }

                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    val cpName = wallData?.cpPartnerName.orEmpty()
                                    if (cpName.isNotBlank()) {
                                        AvatarWithFrame(
                                            name = cpName,
                                            avatarIndex = 0,
                                            svgaSource = null,
                                            size = 48.dp,
                                            avatarUrl = wallData?.cpPartnerAvatarUrl.orEmpty()
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(CircleShape)
                                                .background(Color.White.copy(alpha = 0.08f))
                                                .border(1.dp, AuraPink.copy(alpha = 0.45f), CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Favorite,
                                                contentDescription = null,
                                                tint = Color.White.copy(alpha = 0.35f),
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = cpName.ifBlank { appStr("No CP Yet", "अभी कोई सीपी नहीं") },
                                        color = Color.White.copy(alpha = if (cpName.isNotBlank()) 1f else 0.65f),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // E. Badge Wall
                        WallSectionHeader(
                            title = appStr("Badge Wall", "बैज वॉल"),
                            trailing = "${badges.count { it.unlocked }}/${badges.size}"
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = WallCardFill,
                            border = BorderStroke(0.9.dp, WallBorderSoft)
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                badges.chunked(3).forEach { rowBadges ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        rowBadges.forEach { badge ->
                                            BadgeWallCell(
                                                badge = badge,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        repeat(3 - rowBadges.size) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // === TRENDS TAB ===
                        if (userMoments.isEmpty()) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                color = WallCardFill,
                                border = BorderStroke(0.8.dp, WallBorderSoft)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 32.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Verified,
                                        contentDescription = null,
                                        tint = WallBrightGold.copy(alpha = 0.45f),
                                        modifier = Modifier.size(32.dp)
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = appStr("No trends posted yet", "अभी कोई पोस्ट नहीं है"),
                                        color = Color.White.copy(alpha = 0.65f),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                userMoments.forEach { post ->
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(14.dp),
                                        color = WallCardFill,
                                        border = BorderStroke(0.8.dp, WallBorderSoft)
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Text(
                                                text = post.timeLabel,
                                                color = Color.White.copy(alpha = 0.55f),
                                                fontSize = 10.sp
                                            )
                                            if (post.caption.isNotBlank()) {
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = post.caption,
                                                    color = Color.White,
                                                    fontSize = 13.sp
                                                )
                                            }
                                            val momentPhoto = post.photoFilePath?.trim().orEmpty()
                                            if (momentPhoto.isNotBlank()) {
                                                Spacer(modifier = Modifier.height(8.dp))
                                                AsyncImage(
                                                    model = momentPhoto,
                                                    contentDescription = null,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(170.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                    }
                }
            }
        }
    }

    if (showAllGiftersSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAllGiftersSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = WallOliveMid,
            contentColor = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = appStr("All Gifters (${topGifters.size})", "सभी गिफ्ट भेजने वाले (${topGifters.size})"),
                    color = WallBrightGold,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                HorizontalDivider(color = WallBorderSoft)
                topGifters.forEachIndexed { idx, gifter ->
                    TopGifterRankRow(
                        rank = idx + 1,
                        rankColor = when (idx) {
                            0 -> Color(0xFFFACC15)
                            1 -> Color(0xFFE2E8F0)
                            2 -> Color(0xFFF59E0B)
                            else -> Color(0xFF94A3B8)
                        },
                        gifter = gifter,
                        onClick = {
                            showAllGiftersSheet = false
                            if (gifter.userId.isNotBlank()) {
                                onOpenGifterProfile(gifter.userId)
                            }
                        }
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun WallStatColumn(
    value: String,
    label: String
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            color = WallBrightGold,
            fontSize = 17.sp,
            fontWeight = FontWeight.ExtraBold
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.78f),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun WallSectionHeader(
    title: String,
    trailing: String?,
    onTrailingClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onTrailingClick != null) Modifier.clickable(onClick = onTrailingClick) else Modifier),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            color = WallBrightGold,
            fontSize = 14.sp,
            fontWeight = FontWeight.ExtraBold
        )
        if (!trailing.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(50),
                color = WallGlassFill,
                border = BorderStroke(0.6.dp, WallBorderSoft)
            ) {
                Text(
                    text = trailing,
                    color = Color.White.copy(alpha = 0.88f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        } else if (onTrailingClick != null) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.75f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun TopGifterRankRow(
    rank: Int,
    rankColor: Color,
    gifter: TopGifterEntry?,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .then(if (gifter != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 6.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(rankColor.copy(alpha = if (gifter != null) 0.22f else 0.08f))
                .border(1.dp, rankColor.copy(alpha = if (gifter != null) 0.8f else 0.3f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "#$rank",
                color = if (gifter != null) rankColor else Color.White.copy(alpha = 0.4f),
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        if (gifter != null) {
            AvatarWithFrame(
                name = gifter.name,
                avatarIndex = 0,
                svgaSource = ProfileStoreData.frameAssetForId(gifter.frameId),
                size = 38.dp,
                avatarUrl = gifter.avatarUrl
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = gifter.name,
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (gifter.uid.isNotBlank()) {
                    Text(
                        text = "UID:${gifter.uid}",
                        color = Color.White.copy(alpha = 0.62f),
                        fontSize = 10.sp
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Diamond,
                    contentDescription = null,
                    tint = Color(0xFF38BDF8),
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = RoomCatalog.formatCompactCount(gifter.totalDiamonds),
                    color = WallBrightGold,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        } else {
            Text(
                text = appStr("No gifter yet", "अभी कोई गिफ्टर नहीं"),
                color = Color.White.copy(alpha = 0.42f),
                fontSize = 12.sp,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun GiftWallCell(
    gift: RoomGift,
    receivedCount: Int,
    modifier: Modifier = Modifier
) {
    val isReceived = receivedCount > 0
    Surface(
        modifier = modifier.alpha(if (isReceived) 1f else 0.42f),
        shape = RoundedCornerShape(12.dp),
        color = if (isReceived) WallGlassFill else Color.Black.copy(alpha = 0.22f),
        border = BorderStroke(
            0.8.dp,
            if (isReceived) WallBrightGold.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.08f)
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier.size(40.dp),
                contentAlignment = Alignment.Center
            ) {
                GiftThumbIcon(
                    mediaType = gift.mediaType,
                    mediaUrl = gift.mediaUrl,
                    fallbackEmoji = gift.emoji,
                    cornerRadius = 8.dp,
                    fallbackFontSize = 22.sp,
                    modifier = Modifier.size(38.dp)
                )
            }
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = gift.name,
                color = Color.White,
                fontSize = 9.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(2.dp))
            Surface(
                shape = RoundedCornerShape(50),
                color = if (isReceived) WallBrightGold.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.08f)
            ) {
                Text(
                    text = "x$receivedCount",
                    color = if (isReceived) WallBrightGold else Color.White.copy(alpha = 0.6f),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                )
            }
        }
    }
}

@Composable
private fun BadgeWallCell(
    badge: WallBadgeItem,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.alpha(if (badge.unlocked) 1f else 0.45f),
        shape = RoundedCornerShape(12.dp),
        color = if (badge.unlocked) badge.accent.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.22f),
        border = BorderStroke(
            0.8.dp,
            if (badge.unlocked) badge.accent.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.1f)
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(badge.accent.copy(alpha = if (badge.unlocked) 0.22f else 0.08f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (badge.unlocked) badge.icon else Icons.Rounded.Lock,
                    contentDescription = badge.title,
                    tint = if (badge.unlocked) badge.accent else Color.White.copy(alpha = 0.5f),
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = badge.title,
                color = Color.White,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Text(
                text = badge.subtitle,
                color = Color.White.copy(alpha = 0.68f),
                fontSize = 9.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

private fun countryFlagEmoji(country: String): String {
    return when (country.trim().lowercase()) {
        "india", "in" -> "🇮🇳"
        "pakistan", "pk" -> "🇵🇰"
        "bangladesh", "bd" -> "🇧🇩"
        "nepal", "np" -> "🇳🇵"
        "united arab emirates", "uae", "ae" -> "🇦🇪"
        "saudi arabia", "sa" -> "🇸🇦"
        "united states", "usa", "us" -> "🇺🇸"
        "united kingdom", "uk", "gb" -> "🇬🇧"
        "indonesia", "id" -> "🇮🇩"
        "malaysia", "my" -> "🇲🇾"
        else -> "🌍"
    }
}
