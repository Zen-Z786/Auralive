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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.auralive.app.data.AppSettings
import com.auralive.app.data.ProfileStoreData
import com.auralive.app.data.RechargePack
import com.auralive.app.data.UserProfile
import com.auralive.app.data.WalletTransaction
import com.auralive.app.data.appStr
import com.auralive.app.data.runtimeStr
import java.text.NumberFormat
import java.util.Locale

private val WalletBgGrey = Color(0xFFEBE8E1)
private val WalletGold = Color(0xFF9F7A29)
private val WalletGoldBright = Color(0xFFF6D365)
private val WalletPackBg = Color(0xFFFAF5EC)
private val WalletPackStrip = Color(0xFFFCE298)
private val WalletTextBrown = Color(0xFF6B4212)
private val WalletOliveBtn = Color(0xFF56440A)
private val WalletEmerald = Color(0xFF065F46)

private fun fmtWalletNum(value: Long): String = NumberFormat.getNumberInstance(Locale.US).format(value)

@Composable
fun WalletScreen(
    profile: UserProfile,
    transactions: List<WalletTransaction>,
    onBack: () -> Unit,
    onRechargePack: (RechargePack) -> Unit = {},
    onOpenCoinHistory: () -> Unit = {},
    onOpenSellerContact: (() -> Unit)? = null
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Recharge Coins, 1 = Details
    val coinPrice99 = AppSettings.config.coinPrice99
    val packs = remember(coinPrice99, ProfileStoreData.rechargePacks) {
        if (coinPrice99 > 0) {
            listOf(RechargePack("pack_99", coinPrice99, "Starter ₹99", "INR 99")) +
                ProfileStoreData.rechargePacks
        } else {
            ProfileStoreData.rechargePacks
        }
    }
    var selectedPack by remember(packs) {
        mutableStateOf(packs.first())
    }
    var showSellerNoticeDialog by remember { mutableStateOf(false) }
    var showRulesDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WalletBgGrey)
            .statusBarsPadding()
    ) {
        // Top Header: X   My Wallet
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close",
                    tint = Color(0xFF1F2937)
                )
            }
            Text(
                text = "My Wallet",
                color = Color(0xFF111827),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onOpenCoinHistory) {
                Icon(
                    imageVector = Icons.Rounded.ReceiptLong,
                    contentDescription = "Coin History",
                    tint = Color(0xFFB45309)
                )
            }
        }

        // Balance Cards + Recharge Event Promo Banner
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFFF3EFE6))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Coin Balance Pill
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { selectedTab = 1 },
                    shape = RoundedCornerShape(14.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.2.dp, Color(0xFFE5C158))
                ) {
                    Row(
                        modifier = Modifier
                            .background(
                                Brush.horizontalGradient(listOf(Color(0xFFB48A3E), Color(0xFF7D5C21)))
                            )
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Coin Details >",
                                color = Color.White.copy(alpha = 0.88f),
                                fontSize = 10.sp
                            )
                            Text(
                                text = "🪙 ${fmtWalletNum(profile.coins)}",
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Noble Points Pill
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { showRulesDialog = true },
                    shape = RoundedCornerShape(14.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.2.dp, Color(0xFF34D399))
                ) {
                    Row(
                        modifier = Modifier
                            .background(
                                Brush.horizontalGradient(listOf(Color(0xFF047857), Color(0xFF065F46)))
                            )
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Noble Points >",
                                color = Color.White.copy(alpha = 0.88f),
                                fontSize = 10.sp
                            )
                            Text(
                                text = "👑 ${fmtWalletNum(profile.noblePoints)}",
                                color = Color(0xFFFDE68A),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Gold-Emerald Recharge Event Banner (matching Reference Screenshots)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = Color.Transparent,
                border = BorderStroke(1.2.dp, Color(0xFFD4AF37))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF1F2E22), Color(0xFF0E442F), Color(0xFF533E16))
                            )
                        )
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = Color(0xFFFCD34D),
                        modifier = Modifier.size(34.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Recharge Event • Noble VIP",
                            color = Color(0xFFFDE68A),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp
                        )
                        Text(
                            text = "Every Coin recharged gives 1 Noble Point to unlock VIP1–VIP7!",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 11.sp,
                            maxLines = 2
                        )
                    }
                }
            }
        }

        // Tabs Row: Recharge Diamonds  |  Transaction Details   (?)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFFDFDCD3))
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable { selectedTab = 0 },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Recharge Coins",
                    color = if (selectedTab == 0) Color(0xFF111827) else Color(0xFF6B7280),
                    fontWeight = if (selectedTab == 0) FontWeight.ExtraBold else FontWeight.Medium,
                    fontSize = 15.sp
                )
                if (selectedTab == 0) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .width(42.dp)
                            .height(3.dp)
                            .background(Color(0xFFEAB308), RoundedCornerShape(50))
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable { selectedTab = 1 },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Transaction History",
                    color = if (selectedTab == 1) Color(0xFF111827) else Color(0xFF6B7280),
                    fontWeight = if (selectedTab == 1) FontWeight.ExtraBold else FontWeight.Medium,
                    fontSize = 15.sp
                )
                if (selectedTab == 1) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .width(42.dp)
                            .height(3.dp)
                            .background(Color(0xFFEAB308), RoundedCornerShape(50))
                    )
                }
            }

            IconButton(
                onClick = { showRulesDialog = true },
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                    contentDescription = "Help",
                    tint = Color(0xFF4B5563),
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // White GooglePay / Packs Sheet Container (matches Reference Screenshots 1 & 2)
        Surface(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
            color = Color.White
        ) {
            if (selectedTab == 0) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Coin Recharge",
                            color = Color(0xFF111827),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Coin lene ke liye Coin Seller se sampark karo",
                            color = Color(0xFFB45309),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 16.sp
                        )
                    }

                    // 3x3 Packs Grid matching Screenshot 1 & 2 exact packs & INR prices
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(packs, key = { it.id }) { pack ->
                            val isSelected = selectedPack.id == pack.id
                            val tierIndex = packs.indexOf(pack)
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        selectedPack = pack
                                        showSellerNoticeDialog = true
                                    },
                                shape = RoundedCornerShape(14.dp),
                                color = WalletPackBg,
                                border = BorderStroke(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) Color(0xFFD97706) else Color(0xFFF3E5C8)
                                )
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    // Stacked Diamond cluster visual scaled by pack size
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.radialGradient(
                                                    listOf(Color(0xFFFDE68A).copy(alpha = 0.65f), Color.Transparent)
                                                )
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy((-6).dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            val gemCount = when {
                                                tierIndex >= 6 -> 3
                                                tierIndex >= 3 -> 2
                                                else -> 1
                                            }
                                            repeat(gemCount) { idx ->
                                                Icon(
                                                    imageVector = Icons.Rounded.MonetizationOn,
                                                    contentDescription = null,
                                                    tint = if (idx % 2 == 0) Color(0xFFF59E0B) else Color(0xFFD97706),
                                                    modifier = Modifier.size(if (gemCount == 1) 28.dp else 22.dp)
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = pack.diamonds.toString(),
                                        color = WalletTextBrown,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 15.sp,
                                        maxLines = 1
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(
                                                if (isSelected) Color(0xFFFCD34D) else WalletPackStrip
                                            )
                                            .padding(vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = pack.priceLabel,
                                            color = Color(0xFF451A03),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Bottom Bar: Balance + Recharge Button (matching Screenshot 1 & 2)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.White)
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFFEF3C7))
                                    .border(1.dp, Color(0xFFF59E0B), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MonetizationOn,
                                    contentDescription = null,
                                    tint = Color(0xFFF59E0B),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = fmtWalletNum(profile.coins),
                                color = Color(0xFF78350F),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(WalletOliveBtn)
                                .clickable { showSellerNoticeDialog = true }
                                .padding(horizontal = 28.dp, vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Coin Seller",
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            } else {
                // Transaction History Tab
                if (transactions.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .navigationBarsPadding()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ReceiptLong,
                            contentDescription = null,
                            tint = Color(0xFF9CA3AF),
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = appStr("No transaction history yet", "अभी कोई इतिहास नहीं है"),
                            color = Color(0xFF6B7280),
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Surface(
                            modifier = Modifier.clickable(onClick = onOpenCoinHistory),
                            shape = RoundedCornerShape(999.dp),
                            color = Color(0xFFFEF3C7),
                            border = BorderStroke(1.dp, Color(0xFFF59E0B))
                        ) {
                            Text(
                                text = "Coin & Diamond History >",
                                color = Color(0xFFB45309),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .navigationBarsPadding(),
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(onClick = onOpenCoinHistory),
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFFFEF3C7),
                                border = BorderStroke(1.dp, Color(0xFFF59E0B))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Coin & Diamond History (Firestore)",
                                        color = Color(0xFFB45309),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = Color(0xFFB45309)
                                    )
                                }
                            }
                        }
                        items(transactions, key = { it.id }) { tx ->
                            val isPositive = tx.amountDelta >= 0
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = WalletPackBg,
                                border = BorderStroke(1.dp, Color(0xFFF3E5C8))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = tx.title,
                                            color = Color(0xFF111827),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                        Text(
                                            text = tx.timeLabel,
                                            color = Color(0xFF6B7280),
                                            fontSize = 11.sp
                                        )
                                    }
                                    Text(
                                        text = if (isPositive) "+${fmtWalletNum(tx.amountDelta.toLong())} 🪙" else "${fmtWalletNum(tx.amountDelta.toLong())} 🪙",
                                        color = if (isPositive) Color(0xFF16A34A) else Color(0xFFDC2626),
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSellerNoticeDialog) {
        AlertDialog(
            onDismissRequest = { showSellerNoticeDialog = false },
            containerColor = Color.White,
            titleContentColor = Color(0xFF111827),
            textContentColor = Color(0xFF4B5563),
            title = {
                Text("Coin Recharge", fontWeight = FontWeight.ExtraBold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Coin lene ke liye Coin Seller se sampark karo",
                        color = Color(0xFF111827),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Selected pack: ${fmtWalletNum(selectedPack.diamonds.toLong())} Coins (${selectedPack.priceLabel}). Abhi online payment active nahi hai.",
                        color = Color(0xFF6B7280),
                        fontSize = 12.sp
                    )
                }
            },
            confirmButton = {
                if (onOpenSellerContact != null) {
                    TextButton(
                        onClick = {
                            showSellerNoticeDialog = false
                            onOpenSellerContact()
                        }
                    ) {
                        Text("Seller / Agency Contact", color = WalletOliveBtn, fontWeight = FontWeight.ExtraBold)
                    }
                } else {
                    TextButton(onClick = { showSellerNoticeDialog = false }) {
                        Text("OK", color = WalletOliveBtn, fontWeight = FontWeight.ExtraBold)
                    }
                }
            },
            dismissButton = {
                if (onOpenSellerContact != null) {
                    TextButton(onClick = { showSellerNoticeDialog = false }) {
                        Text("Close", color = Color(0xFF6B7280))
                    }
                }
            }
        )
    }

    if (showRulesDialog) {
        AlertDialog(
            onDismissRequest = { showRulesDialog = false },
            containerColor = Color.White,
            titleContentColor = Color(0xFF111827),
            textContentColor = Color(0xFF4B5563),
            title = { Text("Recharge & Noble Points", fontWeight = FontWeight.ExtraBold) },
            text = {
                Text(
                    "Each Coin recharged adds 1 Noble Point automatically. Crossing VIP thresholds (165,000 for VIP1 up to 12,000,000 for VIP7) unlocks Noble perks & frames immediately!",
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                TextButton(onClick = { showRulesDialog = false }) {
                    Text("OK", color = WalletOliveBtn, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}
