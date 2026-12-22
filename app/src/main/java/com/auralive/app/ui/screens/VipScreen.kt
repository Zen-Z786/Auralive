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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.auralive.app.data.ProfileStoreData
import com.auralive.app.data.UserProfile
import com.auralive.app.data.VipTier
import com.auralive.app.data.appStr
import com.auralive.app.data.runtimeStr
import com.auralive.app.ui.components.AuraBackground
import com.auralive.app.ui.components.AuraGlassButton
import com.auralive.app.ui.components.AuraGradientButton
import com.auralive.app.ui.components.AvatarWithFrame
import com.auralive.app.ui.components.GlassCard
import com.auralive.app.ui.theme.AuraCyan
import com.auralive.app.ui.theme.AuraHorizontalBrush
import com.auralive.app.ui.theme.AuraTheme

@Composable
fun VipScreen(
    profile: UserProfile,
    onBack: () -> Unit,
    onBuyVip: (VipTier) -> Unit,
    onEquipFrame: (String) -> Unit,
    onOpenWallet: () -> Unit
) {
    val colors = AuraTheme.colors
    val context = LocalContext.current
    var selectedLevel by remember { mutableIntStateOf(profile.vipLevel.coerceAtLeast(1)) }
    var showConfirmPurchase by remember { mutableStateOf(false) }

    val selectedTier = ProfileStoreData.vipTiers.first { it.level == selectedLevel }
    val isOwned = profile.ownedVipLevels.contains(selectedTier.level)
    val vipFrameItem = remember(selectedTier.frameItemId) {
        ProfileStoreData.frameItemById(selectedTier.frameItemId)
    }
    val vipFrameColors = remember(vipFrameItem) {
        vipFrameItem?.colorHexList?.map { Color(it) }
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
                        text = "VIP Center",
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.textPrimary
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = colors.cardBackground,
                    border = BorderStroke(1.dp, colors.accentCyan.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Diamond,
                            contentDescription = null,
                            tint = AuraCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = profile.diamonds.toString(),
                            color = colors.textPrimary,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // VIP 1 to VIP 7 Horizontal Tabs
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(ProfileStoreData.vipTiers, key = { it.level }) { tier ->
                    val isSelected = tier.level == selectedLevel
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { selectedLevel = tier.level },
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
                                text = "VIP ${tier.level}",
                                color = if (isSelected) colors.onGradient else colors.textSecondary,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Selected VIP Hero Banner
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = Color.Transparent
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                brush = Brush.horizontalGradient(
                                    listOf(Color(0xFF47331D), Color(0xFF8C6226), Color(0xFFB47B2B))
                                )
                            )
                            .padding(18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isOwned) {
                                    appStr("VIP Active", "VIP सक्रिय है")
                                } else {
                                    appStr("Not obtained", "प्राप्त नहीं")
                                },
                                color = colors.onGradient.copy(alpha = 0.85f),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = selectedTier.name,
                                color = colors.onGradient,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${selectedTier.priceDiamonds} Diamonds",
                                color = AuraCyan,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        AvatarWithFrame(
                            name = profile.name.ifBlank { "Aura User" },
                            avatarIndex = profile.avatarIndex,
                            svgaSource = vipFrameItem?.frameAssetName,
                            size = 76.dp,
                            frameColors = vipFrameColors,
                            avatarUrl = profile.avatarUrl
                        )
                    }
                }

                // Selected VIP Frame Preview Card
                if (vipFrameItem != null) {
                    GlassCard(cornerRadius = 20.dp, contentPadding = PaddingValues(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            AvatarWithFrame(
                                name = profile.name.ifBlank { "Aura User" },
                                avatarIndex = profile.avatarIndex,
                                svgaSource = vipFrameItem.frameAssetName,
                                size = 72.dp,
                                frameColors = vipFrameColors,
                                avatarUrl = profile.avatarUrl
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "VIP ${selectedTier.level} Special Frame",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = vipFrameItem.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.accentPink,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = if (isOwned) {
                                        appStr(
                                            "Unlocked in Backpack — shown on Profile & Room seats",
                                            "बैकपैक में अनलॉक है — प्रोफ़ाइल और रूम सीट पर दिखेगा"
                                        )
                                    } else {
                                        appStr(
                                            "Get VIP ${selectedTier.level} or buy in Shop to unlock in Backpack",
                                            "VIP ${selectedTier.level} लेने या शॉप से खरीदने पर बैकपैक में मिलेगा"
                                        )
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }
                        }
                    }
                }

                // VIP Benefits List
                GlassCard(cornerRadius = 20.dp, contentPadding = PaddingValues(18.dp)) {
                    Text(
                        text = appStr(
                            "VIP ${selectedTier.level} Benefits",
                            "VIP ${selectedTier.level} के फायदे"
                        ),
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        selectedTier.perks.forEach { perk ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = colors.accentPink,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = perk,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = colors.textPrimary
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (isOwned) {
                val isFrameEquipped = profile.equippedFrameId == selectedTier.frameItemId
                AuraGlassButton(
                    text = if (isFrameEquipped) {
                        appStr(
                            "VIP ${selectedTier.level} Frame Equipped ✓ (Tap to remove)",
                            "VIP ${selectedTier.level} फ्रेम लगा है ✓ (हटाने के लिए टैप करें)"
                        )
                    } else {
                        appStr(
                            "Equip VIP ${selectedTier.level} Frame",
                            "VIP ${selectedTier.level} फ्रेम लगाएं"
                        )
                    },
                    onClick = {
                        onEquipFrame(selectedTier.frameItemId)
                        Toast.makeText(
                            context,
                            if (isFrameEquipped) {
                                runtimeStr("Frame removed", "फ्रेम हटा दिया गया")
                            } else {
                                runtimeStr(
                                    "VIP ${selectedTier.level} frame equipped!",
                                    "VIP ${selectedTier.level} फ्रेम लग गया!"
                                )
                            },
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    borderColor = colors.accentPink.copy(alpha = 0.6f),
                    contentColor = colors.accentPink
                )
            } else {
                AuraGradientButton(
                    text = appStr(
                        "Get VIP • ${selectedTier.priceDiamonds} Diamonds",
                        "VIP लें • ${selectedTier.priceDiamonds} डायमंड"
                    ),
                    onClick = {
                        if (profile.diamonds < selectedTier.priceDiamonds) {
                            Toast.makeText(
                                context,
                                runtimeStr(
                                    "Not enough Diamonds. Recharge from Wallet.",
                                    "डायमंड कम हैं, वॉलेट से लें"
                                ),
                                Toast.LENGTH_SHORT
                            ).show()
                            onOpenWallet()
                        } else {
                            showConfirmPurchase = true
                        }
                    }
                )
            }
        }
    }

    if (showConfirmPurchase) {
        AlertDialog(
            onDismissRequest = { showConfirmPurchase = false },
            containerColor = colors.surface,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = {
                Text(
                    appStr("Unlock VIP ${selectedTier.level}?", "VIP ${selectedTier.level} खरीदें?"),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    appStr(
                        "Confirm getting ${selectedTier.name} for ${selectedTier.priceDiamonds} Diamonds?",
                        "${selectedTier.priceDiamonds} डायमंड में ${selectedTier.name} लेना कन्फर्म करें?"
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showConfirmPurchase = false
                        onBuyVip(selectedTier)
                        Toast.makeText(
                            context,
                            runtimeStr(
                                "${selectedTier.name} unlocked and frame equipped!",
                                "${selectedTier.name} मिल गया और फ्रेम लग गया!"
                            ),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                ) {
                    Text(
                        appStr("Yes, Get VIP", "हां, VIP लें"),
                        color = colors.accentPink,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmPurchase = false }) {
                    Text(appStr("Cancel", "रद्द करें"), color = colors.textSecondary)
                }
            }
        )
    }
}
