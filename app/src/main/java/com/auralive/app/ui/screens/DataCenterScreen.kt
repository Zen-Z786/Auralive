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
import com.auralive.app.data.appStr
import com.auralive.app.data.runtimeStr
import com.auralive.app.ui.components.AuraBackground
import com.auralive.app.ui.components.AuraGradientButton
import com.auralive.app.ui.components.AuraInputField
import com.auralive.app.ui.components.GlassCard
import com.auralive.app.ui.theme.AuraCyan
import com.auralive.app.ui.theme.AuraOrange
import com.auralive.app.ui.theme.AuraPink
import com.auralive.app.ui.theme.AuraPurple
import com.auralive.app.ui.theme.AuraTheme

private enum class DataCenterPage(val enTitle: String, val hiTitle: String) {
    MAIN("Data Center", "डेटा सेंटर"),
    JOIN_AGENCY("Join Agency", "एजेंसी जॉइन करें"),
    MY_AGENCY("My Agency", "मेरी एजेंसी"),
    HOST_EARNINGS("Host Earnings", "होस्ट की कमाई"),
    WITHDRAW("Withdraw", "निकासी")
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
                    text = appStr(currentPage.enTitle, currentPage.hiTitle),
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
                    text = appStr("My Earnings", "मेरी कमाई"),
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
                    "${appStr("Agency", "एजेंसी")}: ${agencyState.joinedAgencyName} (${agencyState.joinedAgencyCode})"
                } else {
                    appStr(
                        "Agency Status: Not joined any agency yet",
                        "एजेंसी स्टेटस: अभी किसी एजेंसी से नहीं जुड़े"
                    )
                },
                color = colors.onGradient.copy(alpha = 0.85f),
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }

    GlassCard(cornerRadius = 20.dp, contentPadding = PaddingValues(14.dp)) {
        DataCenterMenuRow(
            icon = Icons.Rounded.GroupAdd,
            title = appStr("Join Agency", "एजेंसी जॉइन करें"),
            subtitle = appStr("Enter agency code to become a host", "एजेंसी कोड डालकर होस्ट बनें"),
            tint = AuraPurple,
            onClick = { onNavigate(DataCenterPage.JOIN_AGENCY) }
        )
        DataCenterMenuRow(
            icon = Icons.Rounded.Apartment,
            title = appStr("My Agency", "मेरी एजेंसी"),
            subtitle = if (agencyState.joinedAgencyName.isNotBlank()) {
                agencyState.joinedAgencyName
            } else {
                appStr("View agency details", "एजेंसी विवरण देखें")
            },
            tint = AuraCyan,
            onClick = { onNavigate(DataCenterPage.MY_AGENCY) }
        )
        DataCenterMenuRow(
            icon = Icons.Rounded.TrendingUp,
            title = appStr("Host Earnings", "होस्ट की कमाई"),
            subtitle = appStr("Daily and monthly live earning report", "दैनिक और मासिक लाइव कमाई रिपोर्ट"),
            tint = AuraPink,
            onClick = { onNavigate(DataCenterPage.HOST_EARNINGS) }
        )
        DataCenterMenuRow(
            icon = Icons.Rounded.Payments,
            title = appStr("Withdraw", "निकासी"),
            subtitle = appStr("Withdraw earned diamonds to bank/UPI", "कमाए गए डायमंड बैंक/UPI में निकालें"),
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
            text = appStr("Agency Join Request", "एजेंसी जॉइन अनुरोध"),
            style = MaterialTheme.typography.titleLarge,
            color = colors.textPrimary
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = appStr(
                "If an agency invited you, enter the agency code and name",
                "अगर किसी एजेंसी ने आपको आमंत्रित किया है तो कोड और नाम डालें"
            ),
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
            label = appStr("Agency Code", "एजेंसी कोड"),
            placeholder = appStr("e.g. AG101", "जैसे: AG101"),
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
            label = appStr("Agency Name", "एजेंसी का नाम"),
            placeholder = appStr("e.g. Star Voice Agency", "जैसे: स्टार वॉइस एजेंसी"),
            errorText = errorText,
            isError = errorText != null,
            leadingContent = {
                Icon(Icons.Rounded.Apartment, contentDescription = null, tint = colors.accentPink)
            }
        )
        Spacer(modifier = Modifier.height(18.dp))
        AuraGradientButton(
            text = appStr("Join Agency", "एजेंसी जॉइन करें"),
            onClick = {
                if (agencyCode.trim().isBlank() || agencyName.trim().isBlank()) {
                    errorText = runtimeStr(
                        "Enter both agency code and name",
                        "एजेंसी कोड और नाम दोनों डालें"
                    )
                } else {
                    onJoinAgency(agencyName.trim(), agencyCode.trim().uppercase())
                    Toast.makeText(
                        context,
                        runtimeStr("Joined agency successfully!", "एजेंसी से जुड़ गए!"),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        )
    }

    if (agencyState.joinedAgencyName.isBlank()) {
        GlassCard(cornerRadius = 18.dp, contentPadding = PaddingValues(16.dp)) {
            Text(
                text = appStr("Available Agencies", "उपलब्ध एजेंसियां"),
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = appStr(
                    "No public agencies listed yet — enter an invite code above to join.",
                    "अभी कोई सार्वजनिक एजेंसी सूची नहीं है — ऊपर कोड डालकर जुड़ सकते हैं।"
                ),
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
                    text = appStr("You are not in any agency yet", "अभी आप किसी एजेंसी में नहीं हैं"),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = appStr(
                        "Join an agency to unlock host benefits and bonuses",
                        "एजेंसी जॉइन करके होस्ट लाभ और बोनस पाएं"
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(16.dp))
                AuraGradientButton(
                    text = appStr("Join Agency", "एजेंसी जॉइन करें"),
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
                text = "${appStr("Agency Code", "एजेंसी कोड")}: ${agencyState.joinedAgencyCode}",
                style = MaterialTheme.typography.titleMedium,
                color = colors.accentPink
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                StatSmallBox(appStr("Members", "सदस्य"), "1", Modifier.weight(1f))
                Spacer(modifier = Modifier.width(10.dp))
                StatSmallBox(appStr("Monthly Earnings", "मासिक कमाई"), "0 💎", Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun HostEarningsPage() {
    val colors = AuraTheme.colors
    GlassCard(cornerRadius = 20.dp, contentPadding = PaddingValues(18.dp)) {
        Text(
            text = appStr("Earnings Summary", "कमाई का हिसाब"),
            style = MaterialTheme.typography.titleLarge,
            color = colors.textPrimary
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatSmallBox(appStr("Today", "आज की कमाई"), "0 💎", Modifier.weight(1f))
            StatSmallBox(appStr("This Month", "इस महीने"), "0 💎", Modifier.weight(1f))
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatSmallBox(appStr("Live Time", "लाइव समय"), "0 min", Modifier.weight(1f))
            StatSmallBox(appStr("Gifts Received", "गिफ्ट मिले"), "0", Modifier.weight(1f))
        }
    }

    GlassCard(cornerRadius = 18.dp, contentPadding = PaddingValues(22.dp)) {
        Text(
            text = appStr("No earnings records yet", "अभी कोई कमाई रिकॉर्ड नहीं है"),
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
                    text = appStr("Withdraw Balance", "निकासी बैलेंस"),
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
            label = appStr("UPI ID / Bank Account", "UPI ID / बैंक खाता"),
            placeholder = "name@upi"
        )
        Spacer(modifier = Modifier.height(12.dp))
        AuraInputField(
            value = amountText,
            onValueChange = { amountText = it.filter { c -> c.isDigit() } },
            label = appStr("Diamonds", "डायमंड"),
            placeholder = appStr("Minimum 500 Diamonds", "न्यूनतम 500 डायमंड")
        )
        Spacer(modifier = Modifier.height(16.dp))
        AuraGradientButton(
            text = appStr("Submit Withdraw Request", "निकासी अनुरोध भेजें"),
            onClick = {
                Toast.makeText(
                    context,
                    runtimeStr(
                        "You need at least 500 earned Diamonds to withdraw",
                        "कम से कम 500 डायमंड कमाई होने पर ही निकासी कर सकते हैं"
                    ),
                    Toast.LENGTH_SHORT
                ).show()
            }
        )
    }

    GlassCard(cornerRadius = 18.dp, contentPadding = PaddingValues(20.dp)) {
        Text(
            text = appStr("No withdraw history yet", "अभी कोई निकासी इतिहास नहीं है"),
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
