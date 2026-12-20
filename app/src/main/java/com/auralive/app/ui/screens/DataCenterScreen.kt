package com.auralive.app.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.auralive.app.data.AgencyState
import com.auralive.app.data.UserProfile
import com.auralive.app.ui.components.AuraBackground
import com.auralive.app.ui.components.AuraGradientButton
import com.auralive.app.ui.components.AuraInputField
import com.auralive.app.ui.components.GlassCard
import com.auralive.app.ui.theme.AuraCyan
import com.auralive.app.ui.theme.AuraOrange
import com.auralive.app.ui.theme.AuraPink
import com.auralive.app.ui.theme.AuraPurple
import com.auralive.app.ui.theme.AuraTheme

private enum class DataCenterPage(val title: String) {
    MAIN("Data Center"),
    JOIN_AGENCY("Agency Join Karo"),
    MY_AGENCY("Meri Agency"),
    HOST_EARNINGS("Host ki Kamai"),
    WITHDRAW("Withdraw")
}

@Composable
fun DataCenterScreen(
    profile: UserProfile,
    agencyState: AgencyState,
    onBack: () -> Unit,
    onJoinAgency: (name: String, code: String) -> Unit
) {
    val colors = AuraTheme.colors
    var currentPage by remember { mutableStateOf(DataCenterPage.MAIN) }

    BackHandler(enabled = currentPage != DataCenterPage.MAIN) {
        currentPage = DataCenterPage.MAIN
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
                    onClick = {
                        if (currentPage == DataCenterPage.MAIN) {
                            onBack()
                        } else {
                            currentPage = DataCenterPage.MAIN
                        }
                    },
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
                    text = currentPage.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.textPrimary
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (currentPage) {
                    DataCenterPage.MAIN -> {
                        DataCenterMainContent(
                            profile = profile,
                            agencyState = agencyState,
                            onNavigate = { currentPage = it }
                        )
                    }
                    DataCenterPage.JOIN_AGENCY -> {
                        JoinAgencyPage(
                            agencyState = agencyState,
                            onJoinAgency = { name, code ->
                                onJoinAgency(name, code)
                                currentPage = DataCenterPage.MY_AGENCY
                            }
                        )
                    }
                    DataCenterPage.MY_AGENCY -> {
                        MyAgencyPage(
                            agencyState = agencyState,
                            onGoToJoin = { currentPage = DataCenterPage.JOIN_AGENCY }
                        )
                    }
                    DataCenterPage.HOST_EARNINGS -> {
                        HostEarningsPage()
                    }
                    DataCenterPage.WITHDRAW -> {
                        WithdrawPage()
                    }
                }
            }
        }
    }
}

@Composable
private fun DataCenterMainContent(
    profile: UserProfile,
    agencyState: AgencyState,
    onNavigate: (DataCenterPage) -> Unit
) {
    val colors = AuraTheme.colors

    // Top Earnings Card ("Meri Kamai")
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xFF1A143B), Color(0xFF3E1C6D), Color(0xFF6B1E66))
                    )
                )
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Meri Kamai",
                    color = colors.onGradient.copy(alpha = 0.85f),
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "UID: ${profile.uid}",
                    color = colors.onGradient,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier
                        .background(Color(0x38000000), RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Diamond,
                    contentDescription = null,
                    tint = AuraCyan,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "0 Diamonds",
                    color = colors.onGradient,
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = if (agencyState.joinedAgencyName.isNotBlank()) {
                    "Agency: ${agencyState.joinedAgencyName} (${agencyState.joinedAgencyCode})"
                } else {
                    "Agency Status: Abhi kisi agency se nahi jude"
                },
                color = colors.onGradient.copy(alpha = 0.85f),
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }

    GlassCard(cornerRadius = 20.dp, contentPadding = PaddingValues(14.dp)) {
        DataCenterMenuRow(
            icon = Icons.Rounded.GroupAdd,
            title = "Agency Join Karo",
            subtitle = "Agency code daalkar host ban jao",
            tint = AuraPurple,
            onClick = { onNavigate(DataCenterPage.JOIN_AGENCY) }
        )
        DataCenterMenuRow(
            icon = Icons.Rounded.Apartment,
            title = "Meri Agency",
            subtitle = if (agencyState.joinedAgencyName.isNotBlank()) agencyState.joinedAgencyName else "Agency details dekho",
            tint = AuraCyan,
            onClick = { onNavigate(DataCenterPage.MY_AGENCY) }
        )
        DataCenterMenuRow(
            icon = Icons.Rounded.TrendingUp,
            title = "Host ki Kamai",
            subtitle = "Daily aur monthly live earning report",
            tint = AuraPink,
            onClick = { onNavigate(DataCenterPage.HOST_EARNINGS) }
        )
        DataCenterMenuRow(
            icon = Icons.Rounded.Payments,
            title = "Withdraw",
            subtitle = "Kamai ke diamonds bank/UPI me nikalo",
            tint = AuraOrange,
            onClick = { onNavigate(DataCenterPage.WITHDRAW) }
        )
    }
}

@Composable
private fun JoinAgencyPage(
    agencyState: AgencyState,
    onJoinAgency: (name: String, code: String) -> Unit
) {
    val colors = AuraTheme.colors
    val context = LocalContext.current
    var agencyCode by remember { mutableStateOf("") }
    var agencyName by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    GlassCard(cornerRadius = 20.dp, contentPadding = PaddingValues(18.dp)) {
        Text(
            text = "Agency Join Request",
            style = MaterialTheme.typography.titleLarge,
            color = colors.textPrimary
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Agar aapko kisi agency ne invite kiya hai to code aur naam daalo",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary
        )
        Spacer(modifier = Modifier.height(14.dp))

        AuraInputField(
            value = agencyCode,
            onValueChange = {
                agencyCode = it
                errorText = null
            },
            label = "Agency Code",
            placeholder = "Jaise: AG101",
            isError = errorText != null,
            leadingContent = {
                Icon(Icons.Rounded.Badge, contentDescription = null, tint = colors.accentPurple)
            }
        )
        Spacer(modifier = Modifier.height(12.dp))
        AuraInputField(
            value = agencyName,
            onValueChange = {
                agencyName = it
                errorText = null
            },
            label = "Agency ka Naam",
            placeholder = "Jaise: Star Voice Agency",
            errorText = errorText,
            isError = errorText != null,
            leadingContent = {
                Icon(Icons.Rounded.Apartment, contentDescription = null, tint = colors.accentPink)
            }
        )
        Spacer(modifier = Modifier.height(18.dp))
        AuraGradientButton(
            text = "Agency Join Karo",
            onClick = {
                if (agencyCode.trim().isBlank() || agencyName.trim().isBlank()) {
                    errorText = "Agency code aur naam dono daalo"
                } else {
                    onJoinAgency(agencyName.trim(), agencyCode.trim().uppercase())
                    Toast.makeText(context, "Agency join ho gayi!", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    if (agencyState.joinedAgencyName.isBlank()) {
        GlassCard(cornerRadius = 18.dp, contentPadding = PaddingValues(16.dp)) {
            Text(
                text = "Available Agencies",
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Abhi koi public agency list nahi hai — upar code daalkar join kar sakte hain.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )
        }
    }
}

@Composable
private fun MyAgencyPage(
    agencyState: AgencyState,
    onGoToJoin: () -> Unit
) {
    val colors = AuraTheme.colors
    if (agencyState.joinedAgencyName.isBlank()) {
        GlassCard(cornerRadius = 20.dp, contentPadding = PaddingValues(24.dp)) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Rounded.Apartment,
                    contentDescription = null,
                    tint = colors.accentCyan,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Abhi aap kisi agency me nahi hain",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Agency join karke host benefits aur bonus paayein",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(16.dp))
                AuraGradientButton(
                    text = "Agency Join Karo",
                    onClick = onGoToJoin
                )
            }
        }
    } else {
        GlassCard(cornerRadius = 20.dp, contentPadding = PaddingValues(18.dp)) {
            Text(
                text = agencyState.joinedAgencyName,
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Agency Code: ${agencyState.joinedAgencyCode}",
                style = MaterialTheme.typography.titleMedium,
                color = colors.accentPink
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                StatSmallBox("Members", "1", Modifier.weight(1f))
                Spacer(modifier = Modifier.width(10.dp))
                StatSmallBox("Month Kamai", "0 💎", Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun HostEarningsPage() {
    val colors = AuraTheme.colors
    GlassCard(cornerRadius = 20.dp, contentPadding = PaddingValues(18.dp)) {
        Text(
            text = "Kamai ka Hisaab",
            style = MaterialTheme.typography.titleLarge,
            color = colors.textPrimary
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatSmallBox("Aaj ki Kamai", "0 💎", Modifier.weight(1f))
            StatSmallBox("Is Mahine", "0 💎", Modifier.weight(1f))
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatSmallBox("Live Time", "0 min", Modifier.weight(1f))
            StatSmallBox("Gifts Mile", "0", Modifier.weight(1f))
        }
    }

    GlassCard(cornerRadius = 18.dp, contentPadding = PaddingValues(22.dp)) {
        Text(
            text = "Abhi koi kamai record nahi hai",
            style = MaterialTheme.typography.bodyLarge,
            color = colors.textSecondary,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun WithdrawPage() {
    val colors = AuraTheme.colors
    val context = LocalContext.current
    var upiId by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }

    GlassCard(cornerRadius = 20.dp, contentPadding = PaddingValues(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.AccountBalanceWallet,
                contentDescription = null,
                tint = AuraOrange,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = "Withdraw Balance",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textSecondary
                )
                Text(
                    text = "0 Diamonds (₹0.00)",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        AuraInputField(
            value = upiId,
            onValueChange = { upiId = it },
            label = "UPI ID / Bank Account",
            placeholder = "name@upi"
        )
        Spacer(modifier = Modifier.height(12.dp))
        AuraInputField(
            value = amountText,
            onValueChange = { amountText = it.filter { c -> c.isDigit() } },
            label = "Diamonds",
            placeholder = "Minimum 500 Diamonds"
        )
        Spacer(modifier = Modifier.height(16.dp))
        AuraGradientButton(
            text = "Withdraw Request Bhejo",
            onClick = {
                Toast.makeText(
                    context,
                    "Kam se kam 500 Diamonds kamai hone par withdraw kar sakte hain",
                    Toast.LENGTH_SHORT
                ).show()
            }
        )
    }

    GlassCard(cornerRadius = 18.dp, contentPadding = PaddingValues(20.dp)) {
        Text(
            text = "Abhi koi withdraw history nahi hai",
            style = MaterialTheme.typography.bodyLarge,
            color = colors.textSecondary,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun StatSmallBox(label: String, value: String, modifier: Modifier = Modifier) {
    val colors = AuraTheme.colors
    Column(
        modifier = modifier
            .background(colors.statContainerBackground, RoundedCornerShape(14.dp))
            .border(1.dp, colors.cardBorder, RoundedCornerShape(14.dp))
            .padding(vertical = 12.dp, horizontal = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = colors.textPrimary,
            fontWeight = FontWeight.ExtraBold
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = colors.textSecondary
        )
    }
}

@Composable
private fun DataCenterMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tint: Color,
    onClick: () -> Unit
) {
    val colors = AuraTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(tint.copy(alpha = if (colors.isDark) 0.18f else 0.12f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = title, tint = tint, modifier = Modifier.size(21.dp))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = colors.textMuted
        )
    }
}
