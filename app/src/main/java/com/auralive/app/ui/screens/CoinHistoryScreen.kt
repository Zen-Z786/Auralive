package com.auralive.app.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.auralive.app.data.CoinHistoryRecord
import com.auralive.app.data.FirebaseRoomRepository
import com.auralive.app.data.UserProfile
import com.auralive.app.ui.components.AuraBackground
import com.auralive.app.ui.theme.AuraHorizontalBrush
import com.auralive.app.ui.theme.AuraTheme
import com.google.firebase.firestore.DocumentSnapshot
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

private fun formatHistoryCount(v: Long): String =
    NumberFormat.getNumberInstance(Locale("en", "IN")).format(kotlin.math.abs(v))

private fun formatHistorySummaryLine(entry: CoinHistoryRecord): String {
    val t = entry.type.lowercase()
    val gName = entry.giftName.trim()
    val iName = entry.itemName.trim()
    val other = entry.otherUid.trim()
    return when (t) {
        "gift_sent" -> buildString {
            append("Gift Bheja")
            if (gName.isNotBlank()) append(" - $gName")
            if (other.isNotBlank()) append(", UID $other ko")
        }
        "gift_received" -> buildString {
            append("Gift Mila")
            if (gName.isNotBlank()) append(" - $gName")
            if (other.isNotBlank()) append(", UID $other se")
        }
        "shop_buy", "shop_purchase" -> buildString {
            append("Shop Kharid")
            if (iName.isNotBlank()) append(" - $iName")
        }
        "seller_received", "seller_recharge" -> buildString {
            append("Seller Se Coin Mila")
            if (other.isNotBlank()) append(", UID $other se")
        }
        "seller_sold", "coin_sold" -> buildString {
            append("Coin Becha")
            if (other.isNotBlank()) append(", UID $other ko")
        }
        "salary_withdraw", "salary" -> "Salary Withdraw"
        "admin_add", "coins_added", "diamonds_added" ->
            if (entry.currency == "diamond") "Admin ne Diamond Diye" else "Admin ne Coin Diye"
        "admin_cut", "coins_cut", "diamonds_cut" ->
            if (entry.currency == "diamond") "Admin ne Diamond Kate" else "Admin ne Coin Kate"
        else -> entry.note.ifBlank { entry.type }
    }
}

@Composable
fun CoinHistoryScreen(
    profile: UserProfile,
    onBack: () -> Unit
) {
    val colors = AuraTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Coin, 1 = Diamond
    var loadedItems by remember { mutableStateOf<List<CoinHistoryRecord>>(emptyList()) }
    var nextCursor by remember { mutableStateOf<DocumentSnapshot?>(null) }
    var hasMore by remember { mutableStateOf(false) }
    var isLoadingInitial by remember { mutableStateOf(true) }
    var isLoadingMore by remember { mutableStateOf(false) }

    LaunchedEffect(profile.uid) {
        isLoadingInitial = true
        val page = FirebaseRoomRepository.fetchCoinHistoryPage(
            context = context,
            numericUid = profile.uid,
            cursor = null,
            pageSize = 50L
        )
        loadedItems = page.items.sortedByDescending { it.createdAtMs }
        nextCursor = page.nextCursor
        hasMore = page.hasMore
        isLoadingInitial = false
    }

    val targetCurrency = if (selectedTab == 0) "coin" else "diamond"
    val visibleItems = remember(loadedItems, targetCurrency) {
        loadedItems
            .filter { it.currency == targetCurrency }
            .sortedByDescending { it.createdAtMs }
    }

    AuraBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            // Top Bar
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
                    text = "Coin History",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Top 2 Tabs: Coin | Diamond
            Surface(
                modifier = Modifier.fillMaxWidth(),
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
                    listOf("Coin", "Diamond").forEachIndexed { idx, label ->
                        val isSelected = selectedTab == idx
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectedTab = idx },
                            shape = RoundedCornerShape(12.dp),
                            color = Color.Transparent
                        ) {
                            Box(
                                modifier = if (isSelected) {
                                    Modifier
                                        .fillMaxSize()
                                        .background(AuraHorizontalBrush, RoundedCornerShape(12.dp))
                                } else {
                                    Modifier.fillMaxSize()
                                },
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (idx == 0) Icons.Rounded.MonetizationOn else Icons.Rounded.Diamond,
                                        contentDescription = null,
                                        tint = if (isSelected) colors.onGradient else colors.textSecondary,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Text(
                                        text = label,
                                        color = if (isSelected) colors.onGradient else colors.textPrimary,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            when {
                isLoadingInitial -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = colors.accentPink)
                    }
                }

                visibleItems.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ReceiptLong,
                            contentDescription = null,
                            tint = colors.textMuted,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Abhi koi history nahi hai",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center
                        )
                        if (hasMore) {
                            Spacer(modifier = Modifier.height(14.dp))
                            Button(
                                enabled = !isLoadingMore,
                                onClick = {
                                    isLoadingMore = true
                                    scope.launch {
                                        val next = FirebaseRoomRepository.fetchCoinHistoryPage(
                                            context = context,
                                            numericUid = profile.uid,
                                            cursor = nextCursor,
                                            pageSize = 50L
                                        )
                                        loadedItems = (loadedItems + next.items)
                                            .distinctBy { it.id }
                                            .sortedByDescending { it.createdAtMs }
                                        nextCursor = next.nextCursor
                                        hasMore = next.hasMore
                                        isLoadingMore = false
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = colors.accentPink)
                            ) {
                                Text(if (isLoadingMore) "Loading..." else "Load More", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(visibleItems, key = { it.id }) { entry ->
                            val isPlus = entry.amount >= 0L
                            val currLabel = if (entry.currency == "diamond") "Diamond" else "Coin"
                            val amountLabel = "${if (isPlus) "+" else "-"}${formatHistoryCount(entry.amount)} $currLabel"
                            val headline = formatHistorySummaryLine(entry)

                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                color = colors.cardBackground,
                                border = BorderStroke(1.dp, colors.cardBorder)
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
                                            text = headline,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = colors.textPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Text(
                                            text = entry.dateTime,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textSecondary
                                        )
                                        if (entry.balanceAfter >= 0L) {
                                            Text(
                                                text = "Bache: ${formatHistoryCount(entry.balanceAfter)} $currLabel",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.textMuted
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = amountLabel,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (isPlus) Color(0xFF22C55E) else Color(0xFFEF4444),
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.sp
                                    )
                                }
                            }
                        }

                        if (hasMore) {
                            item(key = "load_more_btn") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Button(
                                        enabled = !isLoadingMore,
                                        onClick = {
                                            isLoadingMore = true
                                            scope.launch {
                                                val next = FirebaseRoomRepository.fetchCoinHistoryPage(
                                                    context = context,
                                                    numericUid = profile.uid,
                                                    cursor = nextCursor,
                                                    pageSize = 50L
                                                )
                                                loadedItems = (loadedItems + next.items)
                                                    .distinctBy { it.id }
                                                    .sortedByDescending { it.createdAtMs }
                                                nextCursor = next.nextCursor
                                                hasMore = next.hasMore
                                                isLoadingMore = false
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = colors.accentPink)
                                    ) {
                                        if (isLoadingMore) {
                                            CircularProgressIndicator(
                                                color = Color.White,
                                                strokeWidth = 2.dp,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                        }
                                        Text("Load More", fontWeight = FontWeight.Bold)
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
