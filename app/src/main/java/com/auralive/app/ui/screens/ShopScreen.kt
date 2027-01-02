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
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.auralive.app.data.AdminShopItemRecord
import com.auralive.app.data.FirebaseRoomRepository
import com.auralive.app.data.OwnedShopItemMeta
import com.auralive.app.data.ProfileStoreData
import com.auralive.app.data.RoomGiftCatalog
import com.auralive.app.data.ShopPurchaseOutcome
import com.auralive.app.data.UserProfile
import com.auralive.app.ui.components.AlphaMaskMp4Player
import com.auralive.app.ui.components.AlphaVideoScaleMode
import com.auralive.app.ui.components.AuraBackground
import com.auralive.app.ui.components.AvatarWithFrame
import com.auralive.app.ui.components.EntryVideoThumbImage
import com.auralive.app.ui.components.GlassCard
import com.auralive.app.ui.components.RoomEntryVideoPrefetcher
import com.auralive.app.ui.components.SvgaFrameView
import com.auralive.app.ui.components.SvgaStaticIcon
import com.auralive.app.ui.theme.AuraHorizontalBrush
import com.auralive.app.ui.theme.AuraTheme
import kotlinx.coroutines.launch

private enum class AdminShopTab(val categoryKey: String, val label: String) {
    FRAME("frame", "Frame"),
    ENTRY("entry", "Entry"),
    WALLPAPER("wallpaper", "Wallpaper"),
    VIP("vip", "VIP"),
    GIFT("gift", "Gift")
}

@Composable
fun ShopScreen(
    profile: UserProfile,
    ownedItemIds: Set<String>,
    ownedShopMeta: Map<String, OwnedShopItemMeta> = emptyMap(),
    onBack: () -> Unit,
    onPurchaseAdminItem: suspend (AdminShopItemRecord) -> Result<ShopPurchaseOutcome>,
    onEquipAdminItem: (AdminShopItemRecord) -> Unit,
    onOpenWallet: () -> Unit,
    onOpenBackpack: () -> Unit
) {
    val colors = AuraTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showMyItemsSection by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableStateOf(AdminShopTab.FRAME) }
    var allShopItems by remember { mutableStateOf(ProfileStoreData.adminShopRecords()) }
    var isLoadingShop by remember { mutableStateOf(allShopItems.isEmpty()) }
    var previewItem by remember { mutableStateOf<AdminShopItemRecord?>(null) }
    var confirmBuyItem by remember { mutableStateOf<AdminShopItemRecord?>(null) }
    var showLowCoinsDialogFor by remember { mutableStateOf<AdminShopItemRecord?>(null) }
    var isPurchasing by remember { mutableStateOf(false) }

    // Read Firestore shopItems once on Shop open; never re-read on tab switch or purchase.
    LaunchedEffect(Unit) {
        isLoadingShop = true
        val fetched = FirebaseRoomRepository.fetchAdminShopItems(context, forceRefresh = true)
        if (fetched.isNotEmpty()) {
            ProfileStoreData.mergeAdminShopItems(fetched)
            RoomGiftCatalog.mergeAdminGifts(fetched)
            allShopItems = fetched.filter { it.isActive && it.fileUrl.isNotBlank() }
        } else {
            allShopItems = ProfileStoreData.adminShopRecords().filter { it.isActive && it.fileUrl.isNotBlank() }
        }
        isLoadingShop = false
    }

    val nowMs = System.currentTimeMillis()
    fun isOwnedAndActive(itemId: String): Boolean {
        val meta = ownedShopMeta[itemId] ?: ownedShopMeta["admin_$itemId"]
        if (meta != null) return !meta.isExpired(nowMs)
        return itemId in ownedItemIds || "admin_$itemId" in ownedItemIds
    }

    fun isItemEquipped(item: AdminShopItemRecord): Boolean {
        val cat = item.category.trim().lowercase()
        return when (cat) {
            "frame" -> profile.equippedFrameId == item.id || profile.equippedFrameId == "admin_${item.id}"
            "entry", "entry_animation" -> profile.equippedEntryId == item.id || profile.equippedEntryId == "admin_${item.id}"
            else -> false
        }
    }

    val visibleCategoryItems = remember(allShopItems, selectedTab) {
        allShopItems.filter { item ->
            item.isActive &&
                item.visibleInShop &&
                matchesAdminCategory(item.category, selectedTab)
        }
    }

    val myActiveOwnedItems = remember(allShopItems, ownedItemIds, ownedShopMeta) {
        val now = System.currentTimeMillis()
        allShopItems.filter { item ->
            val meta = ownedShopMeta[item.id] ?: ownedShopMeta["admin_${item.id}"]
            if (meta != null) {
                !meta.isExpired(now)
            } else {
                item.id in ownedItemIds || "admin_${item.id}" in ownedItemIds
            }
        }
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
                        text = if (showMyItemsSection) "Mera Saman / My Items" else "Shop",
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.Bold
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

            Spacer(modifier = Modifier.height(12.dp))

            // Switch: Shop vs Mera Saman / My Items
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                listOf(false to "Shop", true to "Mera Saman / My Items (${myActiveOwnedItems.size})").forEach { (isMyTab, label) ->
                    val active = showMyItemsSection == isMyTab
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showMyItemsSection = isMyTab },
                        shape = RoundedCornerShape(12.dp),
                        color = if (active) Color.Transparent else colors.statContainerBackground,
                        border = if (active) null else BorderStroke(1.dp, colors.cardBorder)
                    ) {
                        Box(
                            modifier = if (active) {
                                Modifier.background(AuraHorizontalBrush, RoundedCornerShape(12.dp))
                            } else {
                                Modifier
                            },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = if (active) colors.onGradient else colors.textSecondary,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (!showMyItemsSection) {
                // Admin Shop Category Tabs: Frame, Entry, Wallpaper, VIP, Gift
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AdminShopTab.entries) { tab ->
                        val isSelected = tab == selectedTab
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { selectedTab = tab },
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
                                    text = tab.label,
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

                when {
                    isLoadingShop && visibleCategoryItems.isEmpty() -> {
                        Box(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = colors.accentPink)
                        }
                    }
                    visibleCategoryItems.isEmpty() -> {
                        ShopEmptyState(
                            text = "Abhi shop me kuch nahi hai",
                            modifier = Modifier.weight(1f).fillMaxWidth()
                        )
                    }
                    else -> {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(bottom = 18.dp)
                        ) {
                            items(visibleCategoryItems, key = { it.id }) { item ->
                                val owned = isOwnedAndActive(item.id)
                                val equipped = isItemEquipped(item)
                                val meta = ownedShopMeta[item.id] ?: ownedShopMeta["admin_${item.id}"]
                                AdminShopGridCard(
                                    item = item,
                                    profile = profile,
                                    isOwned = owned,
                                    isEquipped = equipped,
                                    expiryLabel = validityText(item.validityDays, meta),
                                    onCardTap = { previewItem = item },
                                    onBuyTap = {
                                        if (profile.coins < item.price.toLong()) {
                                            showLowCoinsDialogFor = item
                                        } else {
                                            confirmBuyItem = item
                                        }
                                    },
                                    onEquipTap = { onEquipAdminItem(item) }
                                )
                            }
                        }
                    }
                }
            } else {
                // "Mera Saman / My Items" view
                if (myActiveOwnedItems.isEmpty()) {
                    ShopEmptyState(
                        text = "Abhi aapke paas koi item nahi hai",
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 18.dp)
                    ) {
                        items(myActiveOwnedItems, key = { it.id }) { item ->
                            val equipped = isItemEquipped(item)
                            val meta = ownedShopMeta[item.id] ?: ownedShopMeta["admin_${item.id}"]
                            AdminShopGridCard(
                                item = item,
                                profile = profile,
                                isOwned = true,
                                isEquipped = equipped,
                                expiryLabel = myItemExpiryLabel(item, meta),
                                onCardTap = { previewItem = item },
                                onBuyTap = {},
                                onEquipTap = { onEquipAdminItem(item) }
                            )
                        }
                    }
                }
            }
        }
    }

    // Big Interactive Preview Dialog
    val activePreview = previewItem
    if (activePreview != null) {
        val owned = isOwnedAndActive(activePreview.id)
        val equipped = isItemEquipped(activePreview)
        val equippable = isEquippableCategory(activePreview.category)
        AlertDialog(
            onDismissRequest = { previewItem = null },
            containerColor = colors.surface,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = {
                Text(activePreview.name, fontWeight = FontWeight.Bold)
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    BigAdminItemPreview(
                        item = activePreview,
                        profile = profile
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "${activePreview.price} Coins • ${validityText(activePreview.validityDays, null)}",
                        color = Color(0xFFF59E0B),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            confirmButton = {
                if (owned) {
                    if (equippable) {
                        TextButton(
                            onClick = {
                                onEquipAdminItem(activePreview)
                                previewItem = null
                            }
                        ) {
                            Text(
                                text = if (equipped) "Hatao" else "Lagao",
                                color = colors.accentPink,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        TextButton(onClick = { previewItem = null }) {
                            Text("Kharida Hua ✓", color = Color(0xFF22C55E), fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    TextButton(
                        onClick = {
                            val chosen = activePreview
                            previewItem = null
                            if (profile.coins < chosen.price.toLong()) {
                                showLowCoinsDialogFor = chosen
                            } else {
                                confirmBuyItem = chosen
                            }
                        }
                    ) {
                        Text("Kharido", color = colors.accentPink, fontWeight = FontWeight.ExtraBold)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { previewItem = null }) {
                    Text("Band Karein", color = colors.textSecondary)
                }
            }
        )
    }

    // Purchase Confirmation Popup
    val pendingBuy = confirmBuyItem
    if (pendingBuy != null) {
        AlertDialog(
            onDismissRequest = { if (!isPurchasing) confirmBuyItem = null },
            containerColor = colors.surface,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = {
                Text("Kharidari Confirm Karein", fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Item: ${pendingBuy.name}", fontWeight = FontWeight.Bold, color = colors.textPrimary)
                    Text("Keemat: ${pendingBuy.price} Coins")
                    Text("Miyad: ${validityText(pendingBuy.validityDays, null)}")
                    Text("Aapke paas Coin: ${profile.coins} Coins", color = Color(0xFFF59E0B), fontWeight = FontWeight.Bold)
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !isPurchasing,
                    onClick = {
                        if (profile.coins < pendingBuy.price.toLong()) {
                            confirmBuyItem = null
                            showLowCoinsDialogFor = pendingBuy
                            return@TextButton
                        }
                        isPurchasing = true
                        scope.launch {
                            val res = onPurchaseAdminItem(pendingBuy)
                            isPurchasing = false
                            confirmBuyItem = null
                            res.onSuccess {
                                Toast.makeText(
                                    context,
                                    "${pendingBuy.name} kharid liya gaya!",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }.onFailure { err ->
                                val msg = err.localizedMessage.orEmpty()
                                if (msg.contains("Coin kam hain", ignoreCase = true)) {
                                    showLowCoinsDialogFor = pendingBuy
                                } else {
                                    Toast.makeText(
                                        context,
                                        msg.ifBlank { "Kharidari fail ho gayi" },
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        }
                    }
                ) {
                    Text(
                        text = if (isPurchasing) "Kharida ja raha hai..." else "Haan, Kharido",
                        color = colors.accentPink,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isPurchasing,
                    onClick = { confirmBuyItem = null }
                ) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }

    // Low Coins Alert with Recharge Button
    val lowCoinsItem = showLowCoinsDialogFor
    if (lowCoinsItem != null) {
        AlertDialog(
            onDismissRequest = { showLowCoinsDialogFor = null },
            containerColor = colors.surface,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = {
                Text("Coin kam hain", fontWeight = FontWeight.Bold, color = colors.error)
            },
            text = {
                Text(
                    "${lowCoinsItem.name} ke liye ${lowCoinsItem.price} Coins chahiye, abhi aapke paas ${profile.coins} Coins hain."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLowCoinsDialogFor = null
                        onOpenWallet()
                    }
                ) {
                    Text("Recharge Karo", color = colors.accentPink, fontWeight = FontWeight.ExtraBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLowCoinsDialogFor = null }) {
                    Text("Band Karein", color = colors.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun AdminShopGridCard(
    item: AdminShopItemRecord,
    profile: UserProfile,
    isOwned: Boolean,
    isEquipped: Boolean,
    expiryLabel: String,
    onCardTap: () -> Unit,
    onBuyTap: () -> Unit,
    onEquipTap: () -> Unit
) {
    val colors = AuraTheme.colors
    val equippable = isEquippableCategory(item.category)

    GlassCard(
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onCardTap)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(118.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.statContainerBackground)
                    .border(1.dp, colors.cardBorder, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                ShopCardThumbnail(item = item, profile = profile)

                Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp),
                    shape = RoundedCornerShape(50),
                    color = Color.Black.copy(alpha = 0.65f)
                ) {
                    Text(
                        text = expiryLabel,
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }

                if (isOwned) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp),
                        shape = RoundedCornerShape(50),
                        color = Color(0xFF16A34A).copy(alpha = 0.88f)
                    ) {
                        Text(
                            text = "Kharida Hua",
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }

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
                    text = "${item.price} Coins",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (isOwned) {
            if (equippable) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onEquipTap),
                    shape = RoundedCornerShape(50),
                    color = if (isEquipped) Color(0xFF22C55E).copy(alpha = 0.16f) else colors.statContainerBackground,
                    border = BorderStroke(
                        1.dp,
                        if (isEquipped) Color(0xFF22C55E) else colors.accentPink
                    )
                ) {
                    Text(
                        text = if (isEquipped) "Laga Hua ✓" else "Lagao",
                        color = if (isEquipped) Color(0xFF22C55E) else colors.accentPink,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(vertical = 8.dp),
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onCardTap),
                    shape = RoundedCornerShape(50),
                    color = colors.statContainerBackground,
                    border = BorderStroke(1.dp, Color(0xFF22C55E).copy(alpha = 0.55f))
                ) {
                    Text(
                        text = "Kharida Hua ✓",
                        color = Color(0xFF22C55E),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(vertical = 8.dp),
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(50))
                    .background(AuraHorizontalBrush)
                    .clickable(onClick = onBuyTap)
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Kharido",
                    color = colors.onGradient,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
private fun ShopCardThumbnail(
    item: AdminShopItemRecord,
    profile: UserProfile
) {
    val colors = AuraTheme.colors
    val cat = item.category.trim().lowercase()
    val thumbUrl = item.previewUrl.ifBlank { item.fileUrl }
    var imgState by remember(thumbUrl) { mutableIntStateOf(0) } // 0=loading,1=ok,2=err

    when {
        cat == "frame" && item.previewUrl.isBlank() -> {
            AvatarWithFrame(
                name = profile.name.ifBlank { "Aura" },
                avatarIndex = profile.avatarIndex,
                svgaSource = item.fileUrl,
                size = 96.dp,
                showRadialGlow = true,
                avatarUrl = profile.avatarUrl
            )
        }
        cat == "entry" && item.previewUrl.isBlank() -> {
            val asset = item.fileUrl
            val isMp4 = isVideoUrl(asset, item.animationFormat)
            val isSvga = asset.endsWith(".svga", ignoreCase = true)
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                when {
                    isMp4 -> EntryVideoThumbImage(videoUrl = asset, fallbackEmoji = "✨", modifier = Modifier.fillMaxSize())
                    isSvga -> SvgaStaticIcon(svgaSource = asset, fallbackEmoji = "✨", modifier = Modifier.size(86.dp))
                    else -> SafeAsyncThumb(url = asset, contentDescription = item.name)
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                        .size(22.dp)
                        .background(Color.Black.copy(alpha = 0.6f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                }
            }
        }
        thumbUrl.endsWith(".svga", ignoreCase = true) -> {
            SvgaStaticIcon(svgaSource = thumbUrl, fallbackEmoji = "🎁", modifier = Modifier.size(88.dp))
        }
        isVideoUrl(thumbUrl, item.animationFormat) -> {
            EntryVideoThumbImage(videoUrl = thumbUrl, fallbackEmoji = "🎁", modifier = Modifier.fillMaxSize())
        }
        else -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                if (imgState != 2) {
                    AsyncImage(
                        model = thumbUrl,
                        contentDescription = item.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                        onLoading = { imgState = 0 },
                        onSuccess = { imgState = 1 },
                        onError = { imgState = 2 }
                    )
                    if (imgState == 0) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.dp,
                            color = colors.accentPink
                        )
                    }
                } else {
                    Icon(
                        imageVector = Icons.Rounded.CardGiftcard,
                        contentDescription = null,
                        tint = colors.accentPink,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SafeAsyncThumb(url: String, contentDescription: String) {
    val colors = AuraTheme.colors
    var imgState by remember(url) { mutableIntStateOf(0) }
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        if (imgState != 2) {
            AsyncImage(
                model = url,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                onLoading = { imgState = 0 },
                onSuccess = { imgState = 1 },
                onError = { imgState = 2 }
            )
            if (imgState == 0) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.dp,
                    color = colors.accentPink
                )
            }
        } else {
            Icon(
                imageVector = Icons.Rounded.CardGiftcard,
                contentDescription = null,
                tint = colors.accentPink,
                modifier = Modifier.size(34.dp)
            )
        }
    }
}

@Composable
private fun BigAdminItemPreview(
    item: AdminShopItemRecord,
    profile: UserProfile
) {
    val colors = AuraTheme.colors
    val context = LocalContext.current
    val cat = item.category.trim().lowercase()
    val url = item.fileUrl.trim()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(210.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(colors.statContainerBackground)
            .border(1.dp, colors.cardBorder, RoundedCornerShape(18.dp)),
        contentAlignment = Alignment.Center
    ) {
        when (cat) {
            "frame" -> {
                AvatarWithFrame(
                    name = profile.name.ifBlank { "Aura" },
                    avatarIndex = profile.avatarIndex,
                    svgaSource = url,
                    size = 152.dp,
                    showRadialGlow = true,
                    avatarUrl = profile.avatarUrl
                )
            }
            "entry", "entry_animation" -> {
                val isMp4 = isVideoUrl(url, item.animationFormat)
                val isSvga = url.endsWith(".svga", ignoreCase = true)
                var localPath by remember(url) { mutableStateOf<String?>(null) }
                LaunchedEffect(url, isMp4) {
                    if (isMp4) {
                        localPath = RoomEntryVideoPrefetcher.cachedPath(context, url)
                    }
                }
                when {
                    isMp4 -> AlphaMaskMp4Player(
                        mp4Source = localPath ?: url,
                        fallbackEmoji = "✨",
                        withAudio = true,
                        isLooping = true,
                        scaleMode = AlphaVideoScaleMode.FIT,
                        modifier = Modifier.fillMaxSize()
                    )
                    isSvga -> SvgaFrameView(
                        svgaSource = url,
                        loops = 0,
                        modifier = Modifier.fillMaxSize()
                    )
                    else -> SafeAsyncThumb(url = url, contentDescription = item.name)
                }
            }
            else -> {
                val isMp4 = isVideoUrl(url, item.animationFormat)
                val isSvga = url.endsWith(".svga", ignoreCase = true)
                when {
                    isMp4 -> AlphaMaskMp4Player(
                        mp4Source = url,
                        fallbackEmoji = "🎁",
                        withAudio = false,
                        isLooping = true,
                        scaleMode = AlphaVideoScaleMode.FIT,
                        modifier = Modifier.fillMaxSize()
                    )
                    isSvga -> SvgaFrameView(
                        svgaSource = url,
                        loops = 0,
                        modifier = Modifier.fillMaxSize()
                    )
                    else -> SafeAsyncThumb(url = item.previewUrl.ifBlank { url }, contentDescription = item.name)
                }
            }
        }
    }
}

@Composable
private fun ShopEmptyState(text: String, modifier: Modifier = Modifier) {
    val colors = AuraTheme.colors
    Column(
        modifier = modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.Storefront,
            contentDescription = null,
            tint = colors.accentPink,
            modifier = Modifier.size(54.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            color = colors.textSecondary,
            textAlign = TextAlign.Center
        )
    }
}

private fun matchesAdminCategory(rawCategory: String, tab: AdminShopTab): Boolean {
    val cat = rawCategory.trim().lowercase()
    return when (tab) {
        AdminShopTab.FRAME -> cat == "frame"
        AdminShopTab.ENTRY -> cat == "entry" || cat == "entry_animation"
        AdminShopTab.WALLPAPER -> cat == "wallpaper"
        AdminShopTab.VIP -> cat == "vip"
        AdminShopTab.GIFT -> cat == "gift"
    }
}

private fun isEquippableCategory(rawCategory: String): Boolean {
    val cat = rawCategory.trim().lowercase()
    return cat == "frame" || cat == "entry" || cat == "entry_animation"
}

private fun isVideoUrl(url: String, animationFormat: String): Boolean {
    val low = url.lowercase()
    return animationFormat.equals("mp4", ignoreCase = true) ||
        animationFormat.equals("video", ignoreCase = true) ||
        low.endsWith(".mp4") ||
        low.endsWith(".webm") ||
        low.endsWith(".m4v")
}

private fun validityText(validityDays: Int, meta: OwnedShopItemMeta?): String {
    if (meta != null) {
        if (meta.isPermanent || meta.validityDays <= 0) return "Permanent"
        return "${meta.validityDays} din"
    }
    return if (validityDays <= 0) "Permanent" else "$validityDays din"
}

private fun myItemExpiryLabel(item: AdminShopItemRecord, meta: OwnedShopItemMeta?): String {
    if (meta == null) return validityText(item.validityDays, null)
    if (meta.isPermanent || meta.validityDays <= 0) return "Permanent"
    return if (meta.expiresAtFormatted.isNotBlank()) "Khatm: ${meta.expiresAtFormatted}" else "${meta.validityDays} din"
}
