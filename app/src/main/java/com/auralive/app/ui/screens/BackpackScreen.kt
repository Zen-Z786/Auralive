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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.auralive.app.data.ProfileStoreData
import com.auralive.app.data.ShopCategory
import com.auralive.app.data.ShopItem
import com.auralive.app.data.UserProfile
import com.auralive.app.data.appStr
import com.auralive.app.data.runtimeStr
import com.auralive.app.ui.components.AuraBackground
import com.auralive.app.ui.components.AuraGradientButton
import com.auralive.app.ui.components.AvatarWithFrame
import com.auralive.app.ui.components.GlassCard
import com.auralive.app.ui.components.ShopItemVisualPreview
import com.auralive.app.ui.theme.AuraHorizontalBrush
import com.auralive.app.ui.theme.AuraTheme

@Composable
fun BackpackScreen(
    profile: UserProfile,
    ownedItemIds: Set<String>,
    onBack: () -> Unit,
    onEquipItem: (ShopItem) -> Unit,
    onEquipFrame: (String) -> Unit = {},
    onOpenShop: () -> Unit
) {
    val colors = AuraTheme.colors
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        ProfileStoreData.ensureRemoteCatalogLoaded()
    }
    var selectedCategory by remember { mutableStateOf(ShopCategory.FRAME) }
    val catalogRev = ProfileStoreData.catalogRevision

    val effectiveOwnedIds = remember(ownedItemIds, profile.vipLevel, catalogRev) {
        (ownedItemIds + ProfileStoreData.vipUnlockedBackpackItemIds(profile.vipLevel))
            .filterNot { ProfileStoreData.isVipCosmeticForOtherTier(it, profile.vipLevel) }
            .toSet()
    }
    val visibleCategories = remember(profile.vipLevel) {
        ShopCategory.entries.filter {
            it != ShopCategory.PROFILE_CARD || profile.vipLevel > 0
        }
    }

    val ownedFrames = remember(effectiveOwnedIds, selectedCategory, catalogRev) {
        if (selectedCategory == ShopCategory.FRAME) {
            ProfileStoreData.frames.filter { effectiveOwnedIds.contains(it.id) }
        } else {
            emptyList()
        }
    }
    val ownedInCategory = remember(effectiveOwnedIds, selectedCategory, catalogRev) {
        ProfileStoreData.shopItems.filter {
            it.category == selectedCategory && effectiveOwnedIds.contains(it.id)
        }
    }
    val isEmptyCategory = if (selectedCategory == ShopCategory.FRAME) {
        ownedFrames.isEmpty()
    } else {
        ownedInCategory.isEmpty()
    }

    AuraBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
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
                    text = "Backpack",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.textPrimary
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Tabs (Profile Card shown only for active VIP users)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(visibleCategories) { category ->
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

            if (isEmptyCategory) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(86.dp)
                            .background(colors.statContainerBackground, CircleShape)
                            .border(1.dp, colors.cardBorder, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Backpack,
                            contentDescription = null,
                            tint = colors.accentPurple,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = appStr(
                            "Your backpack is empty. Get items from the Shop!",
                            "बैकपैक खाली है, शॉप से कुछ खरीदें"
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    AuraGradientButton(
                        text = appStr("Go to Shop", "शॉप पर जाएं"),
                        onClick = onOpenShop,
                        modifier = Modifier.width(200.dp)
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 18.dp)
                ) {
                    if (selectedCategory == ShopCategory.FRAME) {
                        items(ownedFrames, key = { it.id }) { frame ->
                            val isEquipped = profile.equippedFrameId == frame.id
                            val frameColors = frame.colorHexList.map { Color(it) }
                            val toggleFrame = {
                                onEquipFrame(frame.id)
                                Toast.makeText(
                                    context,
                                    if (isEquipped) {
                                        runtimeStr(
                                            "${frame.name} unequipped",
                                            "${frame.name} हटा दिया गया"
                                        )
                                    } else {
                                        runtimeStr(
                                            "${frame.name} equipped on your profile!",
                                            "${frame.name} प्रोफ़ाइल पर लग गया!"
                                        )
                                    },
                                    Toast.LENGTH_SHORT
                                ).show()
                            }

                            GlassCard(
                                modifier = Modifier.clickable { toggleFrame() },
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

                                Spacer(modifier = Modifier.height(10.dp))

                                if (isEquipped) {
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(50))
                                            .clickable { toggleFrame() },
                                        shape = RoundedCornerShape(50),
                                        color = colors.statContainerBackground,
                                        border = BorderStroke(1.dp, colors.accentPink)
                                    ) {
                                        Text(
                                            text = appStr("Equipped ✓", "लगा हुआ ✓"),
                                            color = colors.accentPink,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(vertical = 8.dp)
                                        )
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(50))
                                            .background(AuraHorizontalBrush)
                                            .clickable { toggleFrame() }
                                            .padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = appStr("Equip", "लगाएं"),
                                            color = colors.onGradient,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        items(ownedInCategory, key = { it.id }) { item ->
                        val isEquipped = when (item.category) {
                            ShopCategory.FRAME -> profile.equippedFrameId == item.id
                            ShopCategory.ENTRY -> profile.equippedEntryId == item.id
                            ShopCategory.CHAT_BUBBLE -> profile.equippedBubbleId == item.id
                            ShopCategory.SPECIAL_UID -> profile.uid == item.previewLabel
                            ShopCategory.GIFT_PATTI -> profile.equippedGiftPattiId == item.id
                            ShopCategory.PROFILE_CARD -> profile.equippedProfileCardId == item.id
                            ShopCategory.WALLPAPER, ShopCategory.VIP, ShopCategory.GIFT, ShopCategory.PROP -> false
                        }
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

                            Spacer(modifier = Modifier.height(10.dp))

                            if (item.category in setOf(ShopCategory.PROP, ShopCategory.WALLPAPER, ShopCategory.VIP, ShopCategory.GIFT)) {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(50))
                                        .clickable {
                                            Toast.makeText(
                                                context,
                                                runtimeStr(
                                                    "${item.name} is ready to send in a room!",
                                                    "${item.name} रूम में भेजने के लिए तैयार है!"
                                                ),
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        },
                                    shape = RoundedCornerShape(50),
                                    color = colors.statContainerBackground,
                                    border = BorderStroke(1.dp, colors.cardBorder)
                                ) {
                                    Text(
                                        text = appStr("Ready in Room", "रूम में तैयार"),
                                        color = colors.accentPink,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 8.dp)
                                    )
                                }
                            } else if (isEquipped) {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(50))
                                        .clickable {
                                            onEquipItem(item)
                                            Toast.makeText(
                                                context,
                                                runtimeStr(
                                                    "${item.name} unequipped",
                                                    "${item.name} हटा दिया गया"
                                                ),
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        },
                                    shape = RoundedCornerShape(50),
                                    color = colors.statContainerBackground,
                                    border = BorderStroke(1.dp, colors.accentPink)
                                ) {
                                    Text(
                                        text = appStr("Equipped ✓", "लगा हुआ ✓"),
                                        color = colors.accentPink,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 8.dp)
                                    )
                                }
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(50))
                                        .background(AuraHorizontalBrush)
                                        .clickable {
                                            onEquipItem(item)
                                            Toast.makeText(
                                                context,
                                                runtimeStr(
                                                    "${item.name} equipped!",
                                                    "${item.name} लग गया!"
                                                ),
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = appStr("Equip", "लगाएं"),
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
    }
}
