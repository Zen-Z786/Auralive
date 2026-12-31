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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Backpack
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.auralive.app.data.CloudflareR2Uploader
import com.auralive.app.data.FirebaseRoomRepository
import com.auralive.app.data.FrameItem
import com.auralive.app.data.ProfileStoreData
import com.auralive.app.data.RoomGiftCatalog
import com.auralive.app.data.ShopCategory
import com.auralive.app.data.ShopItem
import com.auralive.app.data.UserProfile
import com.auralive.app.data.appStr
import com.auralive.app.data.runtimeStr
import com.auralive.app.ui.components.AuraBackground
import com.auralive.app.ui.components.AvatarWithFrame
import com.auralive.app.ui.components.GlassCard
import com.auralive.app.ui.components.ShopItemVisualPreview
import com.auralive.app.ui.theme.AuraCyan
import com.auralive.app.ui.theme.AuraHorizontalBrush
import com.auralive.app.ui.theme.AuraTheme

@Composable
fun ShopScreen(
    profile: UserProfile,
    ownedItemIds: Set<String>,
    onBack: () -> Unit,
    onBuyItem: (ShopItem) -> Unit,
    onBuyFrame: (FrameItem) -> Unit = {},
    onOpenWallet: () -> Unit,
    onOpenBackpack: () -> Unit
) {
    val colors = AuraTheme.colors
    val context = LocalContext.current
    var selectedCategory by remember { mutableStateOf(ShopCategory.FRAME) }
    var pendingItem by remember { mutableStateOf<ShopItem?>(null) }
    var pendingFrame by remember { mutableStateOf<FrameItem?>(null) }
    val catalogRev = ProfileStoreData.catalogRevision

    LaunchedEffect(Unit) {
        CloudflareR2Uploader.fetchR2Catalog()?.let { catalog ->
            ProfileStoreData.mergeRemoteCatalog(catalog)
            RoomGiftCatalog.mergeRemoteGifts(catalog.publicItems + catalog.hiddenItems)
        }
        val adminItems = FirebaseRoomRepository.fetchAdminShopItems(context)
        if (adminItems.isNotEmpty()) {
            ProfileStoreData.mergeAdminShopItems(adminItems)
            RoomGiftCatalog.mergeAdminGifts(adminItems)
        }
    }

    val shopFrames = remember(selectedCategory, catalogRev) {
        if (selectedCategory == ShopCategory.FRAME) {
            ProfileStoreData.shopVisibleFrames()
        } else {
            emptyList()
        }
    }
    val categoryItems = remember(selectedCategory, catalogRev) {
        ProfileStoreData.shopVisibleItems(selectedCategory)
    }

    AuraBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(42.dp)
                            .background(colors.cardBackground, CircleShape)
                            .border(1.dp, colors.cardBorder, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = colors.textPrimary
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Shop",
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.textPrimary
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = onOpenBackpack,
                        modifier = Modifier
                            .size(38.dp)
                            .background(colors.cardBackground, CircleShape)
                            .border(1.dp, colors.cardBorder, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Backpack,
                            contentDescription = "Backpack",
                            tint = colors.accentPurple,
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onOpenWallet),
                        shape = RoundedCornerShape(50),
                        color = colors.cardBackground,
                        border = BorderStroke(1.dp, colors.accentCyan.copy(alpha = 0.55f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MonetizationOn,
                                contentDescription = "Coins",
                                tint = Color(0xFFF59E0B),
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = profile.coins.toString(),
                                color = colors.textPrimary,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Tabs: exclude VIP-only Profile Card from public Store
            val storeCategories = remember {
                ShopCategory.entries.filter { it != ShopCategory.PROFILE_CARD }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(storeCategories) { category ->
                    val isSelected = category == selectedCategory
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { selectedCategory = category },
                        shape = RoundedCornerShape(50),
                        color = if (isSelected) Color.Transparent else colors.statContainerBackground,
                        border = if (isSelected) null else BorderStroke(1.dp, colors.cardBorder)
                    ) {
                        Box(
                            modifier = if (isSelected) {
                                Modifier.background(AuraHorizontalBrush, RoundedCornerShape(50))
                            } else {
                                Modifier
                            }
                        ) {
                            Text(
                                text = category.label,
                                color = if (isSelected) colors.onGradient else colors.textSecondary,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 15.dp, vertical = 9.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 2-Column Grid: Frame tab uses FrameItem with live SVGA preview (!isHidden)
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 18.dp)
            ) {
                if (selectedCategory == ShopCategory.FRAME) {
                    items(shopFrames, key = { it.id }) { frame ->
                        val isOwned = ownedItemIds.contains(frame.id)
                        val frameColors = frame.colorHexList.map { Color(it) }

                        GlassCard(
                            cornerRadius = 18.dp,
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(126.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                AvatarWithFrame(
                                    name = profile.name.ifBlank { "Aura" },
                                    avatarIndex = profile.avatarIndex,
                                    svgaSource = frame.svgaUrl,
                                    size = 110.dp,
                                    frameColors = frameColors,
                                    showRadialGlow = true,
                                    avatarUrl = profile.avatarUrl
                                )
                                if (frame.vipLevel > 0) {
                                    Surface(
                                        modifier = Modifier.align(Alignment.TopEnd),
                                        shape = RoundedCornerShape(50),
                                        color = colors.accentPurple.copy(alpha = 0.20f),
                                        border = BorderStroke(1.dp, colors.accentPurple.copy(alpha = 0.5f))
                                    ) {
                                        Text(
                                            text = "VIP ${frame.vipLevel}",
                                            color = colors.accentPink,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = frame.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.MonetizationOn,
                                    contentDescription = null,
                                    tint = Color(0xFFF59E0B),
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "${frame.priceDiamonds} Coins",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textSecondary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            if (isOwned) {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(50))
                                        .clickable(onClick = onOpenBackpack),
                                    shape = RoundedCornerShape(50),
                                    color = colors.statContainerBackground,
                                    border = BorderStroke(1.dp, colors.cardBorder)
                                ) {
                                    Text(
                                        text = appStr("In Backpack ✓", "बैकपैक में ✓"),
                                        color = colors.accentPink,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(vertical = 8.dp),
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                    )
                                }
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(50))
                                        .background(AuraHorizontalBrush)
                                        .clickable { pendingFrame = frame }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = appStr("Buy", "खरीदें"),
                                        color = colors.onGradient,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }
                } else {
                    items(categoryItems, key = { it.id }) { item ->
                        val isOwned = ownedItemIds.contains(item.id)
                        val itemColors = item.colorHexList.map { Color(it) }

                        GlassCard(
                            cornerRadius = 18.dp,
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            ShopItemVisualPreview(
                                category = item.category,
                                emoji = item.emoji,
                                previewLabel = item.previewLabel,
                                itemColors = itemColors,
                                userName = profile.name.ifBlank { "Aura" },
                                avatarIndex = profile.avatarIndex,
                                frameAssetName = item.frameAssetName
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = item.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.MonetizationOn,
                                    contentDescription = null,
                                    tint = Color(0xFFF59E0B),
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "${item.priceDiamonds} Coins",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textSecondary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            if (isOwned && item.category != ShopCategory.PROP) {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(50))
                                        .clickable(onClick = onOpenBackpack),
                                    shape = RoundedCornerShape(50),
                                    color = colors.statContainerBackground,
                                    border = BorderStroke(1.dp, colors.cardBorder)
                                ) {
                                    Text(
                                        text = appStr("In Backpack ✓", "बैकपैक में ✓"),
                                        color = colors.accentPink,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(vertical = 8.dp),
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                    )
                                }
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(50))
                                        .background(AuraHorizontalBrush)
                                        .clickable { pendingItem = item }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = appStr("Buy", "खरीदें"),
                                        color = colors.onGradient,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val selected = pendingItem
    if (selected != null) {
        AlertDialog(
            onDismissRequest = { pendingItem = null },
            containerColor = colors.surface,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = {
                Text(appStr("Confirm Purchase", "खरीदारी कन्फर्म करें"), fontWeight = FontWeight.Bold)
            },
            text = {
                Text(
                    appStr(
                        "Buy ${selected.name} for ${selected.priceDiamonds} Coins and add to Backpack?",
                        "${selected.name} (${selected.priceDiamonds} कॉइन) खरीदकर बैकपैक में रखें?"
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingItem = null
                        if (profile.coins < selected.priceDiamonds.toLong()) {
                            Toast.makeText(
                                context,
                                runtimeStr(
                                    "Not enough Coins. Recharge from Wallet.",
                                    "कॉइन कम हैं, वॉलेट से लें"
                                ),
                                Toast.LENGTH_SHORT
                            ).show()
                            onOpenWallet()
                        } else {
                            onBuyItem(selected)
                            Toast.makeText(
                                context,
                                runtimeStr(
                                    "${selected.name} added to your Backpack!",
                                    "${selected.name} बैकपैक में आ गया!"
                                ),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                ) {
                    Text(
                        appStr("Yes, Buy", "हां, खरीदें"),
                        color = colors.accentPink,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingItem = null }) {
                    Text(appStr("Cancel", "रद्द करें"), color = colors.textSecondary)
                }
            }
        )
    }

    val selectedFrame = pendingFrame
    if (selectedFrame != null) {
        AlertDialog(
            onDismissRequest = { pendingFrame = null },
            containerColor = colors.surface,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = {
                Text(appStr("Confirm Purchase", "खरीदारी कन्फर्म करें"), fontWeight = FontWeight.Bold)
            },
            text = {
                Text(
                    appStr(
                        "Buy ${selectedFrame.name} for ${selectedFrame.priceDiamonds} Coins and add to Backpack?",
                        "${selectedFrame.name} (${selectedFrame.priceDiamonds} कॉइन) खरीदकर बैकपैक में रखें?"
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingFrame = null
                        if (profile.coins < selectedFrame.priceDiamonds.toLong()) {
                            Toast.makeText(
                                context,
                                runtimeStr(
                                    "Not enough Coins. Recharge from Wallet.",
                                    "कॉइन कम हैं, वॉलेट से लें"
                                ),
                                Toast.LENGTH_SHORT
                            ).show()
                            onOpenWallet()
                        } else {
                            onBuyFrame(selectedFrame)
                            Toast.makeText(
                                context,
                                runtimeStr(
                                    "${selectedFrame.name} added to your Backpack!",
                                    "${selectedFrame.name} बैकपैक में आ गया!"
                                ),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                ) {
                    Text(
                        appStr("Yes, Buy", "हां, खरीदें"),
                        color = colors.accentPink,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingFrame = null }) {
                    Text(appStr("Cancel", "रद्द करें"), color = colors.textSecondary)
                }
            }
        )
    }
}
