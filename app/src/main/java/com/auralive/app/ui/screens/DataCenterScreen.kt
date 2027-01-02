package com.auralive.app.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.TrendingUp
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.auralive.app.data.AgencyState
import com.auralive.app.data.AppSettings
import com.auralive.app.data.FirebaseRoomRepository
import com.auralive.app.data.GlobalBlockedUser
import com.auralive.app.data.SalaryRequestRecord
import com.auralive.app.data.SellerHistoryRecord
import com.auralive.app.data.SellerProfileRecord
import com.auralive.app.data.UserProfile
import com.auralive.app.data.appStr
import com.auralive.app.data.runtimeStr
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt
import com.auralive.app.ui.components.AuraBackground
import com.auralive.app.ui.components.AuraGradientButton
import com.auralive.app.ui.components.AuraInputField
import com.auralive.app.ui.components.GlassCard
import com.auralive.app.ui.components.GradientRingAvatar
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
    WITHDRAW("Withdraw", "निकासी"),
    SELLER_PANEL("Seller Panel", "सेलर पैनल")
}

@Composable
fun DataCenterScreen(
    profile: UserProfile,
    agencyState: AgencyState,
    onBack: () -> Unit,
    onJoinAgency: (name: String, code: String) -> Unit,
    onDiamondsUpdated: (Int) -> Unit = {},
    onContactSeller: (SellerProfileRecord) -> Unit = {}
) {
    val colors = AuraTheme.colors
    val context = LocalContext.current
    var currentPage by remember { mutableStateOf(DataCenterPage.MAIN) }
    var refreshTick by remember { mutableIntStateOf(0) }
    var salaryHistory by remember { mutableStateOf<List<SalaryRequestRecord>>(emptyList()) }
    var sellerProfile by remember { mutableStateOf<SellerProfileRecord?>(null) }
    var sellerHistory by remember { mutableStateOf<List<SellerHistoryRecord>>(emptyList()) }
    var publicSellers by remember { mutableStateOf<List<SellerProfileRecord>>(emptyList()) }
    var isLoadingPublicSellers by remember { mutableStateOf(true) }

    LaunchedEffect(profile.uid, refreshTick) {
        val cleanUid = profile.uid.trim()
        salaryHistory = FirebaseRoomRepository.fetchMySalaryRequests(context, cleanUid)
        if (cleanUid.isNotBlank()) {
            val (sp, sh) = FirebaseRoomRepository.fetchMySellerProfile(context, cleanUid)
            sellerProfile = sp
            sellerHistory = sh
        }
        isLoadingPublicSellers = true
        publicSellers = FirebaseRoomRepository.fetchPublicSellersAndAgencies(context)
        isLoadingPublicSellers = false
    }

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
                            sellerProfile = sellerProfile,
                            publicSellers = publicSellers,
                            isLoadingPublicSellers = isLoadingPublicSellers,
                            onContactSeller = onContactSeller,
                            onNavigate = { currentPage = it }
                        )
                    }
                    DataCenterPage.JOIN_AGENCY -> {
                        JoinAgencyPage(
                            agencyState = agencyState,
                            publicSellers = publicSellers,
                            onContactSeller = onContactSeller,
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
                        HostEarningsPage(profile = profile)
                    }
                    DataCenterPage.WITHDRAW -> {
                        WithdrawPage(
                            profile = profile,
                            agencyState = agencyState,
                            salaryHistory = salaryHistory,
                            onSubmitted = { newDiamonds ->
                                onDiamondsUpdated(newDiamonds)
                                refreshTick++
                            }
                        )
                    }
                    DataCenterPage.SELLER_PANEL -> {
                        SellerPanelPage(
                            myUid = profile.uid,
                            myName = profile.name,
                            sellerProfile = sellerProfile,
                            sellerHistory = sellerHistory,
                            onSoldSuccess = { refreshTick++ }
                        )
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
    sellerProfile: SellerProfileRecord?,
    publicSellers: List<SellerProfileRecord>,
    isLoadingPublicSellers: Boolean,
    onContactSeller: (SellerProfileRecord) -> Unit,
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
                    text = "${profile.diamonds} Diamonds",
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
        if (sellerProfile != null) {
            DataCenterMenuRow(
                icon = Icons.Rounded.Storefront,
                title = appStr("Seller / Agency Panel", "सेलर / एजेंसी पैनल"),
                subtitle = if (sellerProfile.isBlocked) {
                    appStr("Account Blocked • Balance: ${sellerProfile.coinBalance} Coins", "ब्लॉक है • बैलेंस: ${sellerProfile.coinBalance} कॉइन")
                } else {
                    appStr("Balance: ${sellerProfile.coinBalance} Coins • Sell Coins", "बैलेंस: ${sellerProfile.coinBalance} कॉइन • कॉइन बेचें")
                },
                tint = Color(0xFFF59E0B),
                onClick = { onNavigate(DataCenterPage.SELLER_PANEL) }
            )
        }
    }

    SellerAndAgencyDirectorySection(
        publicSellers = publicSellers,
        isLoading = isLoadingPublicSellers,
        onContactSeller = onContactSeller
    )
}

@Composable
private fun SellerAndAgencyDirectorySection(
    publicSellers: List<SellerProfileRecord>,
    isLoading: Boolean,
    onContactSeller: (SellerProfileRecord) -> Unit
) {
    val colors = AuraTheme.colors
    val coinSellers = remember(publicSellers) {
        publicSellers.filter { it.sellerType != "agency" }
    }
    val agencies = remember(publicSellers) {
        publicSellers.filter { it.sellerType == "agency" }
    }

    GlassCard(cornerRadius = 20.dp, contentPadding = PaddingValues(16.dp)) {
        Text(
            text = "Coin Sellers",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = colors.textPrimary
        )
        Spacer(modifier = Modifier.height(8.dp))
        when {
            isLoading -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), color = colors.accentPink)
                }
            }
            coinSellers.isEmpty() -> {
                Text(
                    text = "Abhi koi Coin Seller nahi hai",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
            else -> {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    coinSellers.forEach { seller ->
                        SellerDirectoryCard(
                            seller = seller,
                            roleLabel = "Coin Seller",
                            accentColor = Color(0xFFF59E0B),
                            onContact = { onContactSeller(seller) }
                        )
                    }
                }
            }
        }
    }

    if (agencies.isNotEmpty()) {
        GlassCard(cornerRadius = 20.dp, contentPadding = PaddingValues(16.dp)) {
            Text(
                text = "Agencies",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                agencies.forEach { agency ->
                    SellerDirectoryCard(
                        seller = agency,
                        roleLabel = "Agency",
                        accentColor = AuraCyan,
                        onContact = { onContactSeller(agency) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SellerDirectoryCard(
    seller: SellerProfileRecord,
    roleLabel: String,
    accentColor: Color,
    onContact: () -> Unit
) {
    val colors = AuraTheme.colors
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val hasValidUid = seller.uid.isNotBlank()

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = colors.statContainerBackground,
        border = BorderStroke(1.dp, colors.cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GradientRingAvatar(
                    name = seller.name,
                    avatarIndex = 0,
                    avatarUrl = seller.avatarUrl,
                    size = 44.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = seller.name,
                        color = colors.textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = accentColor.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = roleLabel,
                            color = accentColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable {
                            if (hasValidUid) {
                                onContact()
                            } else {
                                Toast.makeText(
                                    context,
                                    "UID Admin se set nahi hai",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                    shape = RoundedCornerShape(50),
                    color = if (hasValidUid) accentColor else Color(0xFF6B7280).copy(alpha = 0.35f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChatBubbleOutline,
                            contentDescription = "Contact",
                            tint = if (hasValidUid) Color.Black else Color.White.copy(alpha = 0.7f),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Contact",
                            color = if (hasValidUid) Color.Black else Color.White.copy(alpha = 0.7f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = colors.cardBackground,
                border = BorderStroke(
                    1.dp,
                    if (hasValidUid) accentColor.copy(alpha = 0.4f) else Color(0xFFEF4444).copy(alpha = 0.5f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (hasValidUid) "UID: ${seller.uid}" else "UID Admin se set nahi hai",
                        color = if (hasValidUid) accentColor else Color(0xFFEF4444),
                        fontSize = if (hasValidUid) 16.sp else 13.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    if (hasValidUid) {
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    clipboardManager.setText(AnnotatedString(seller.uid))
                                    Toast.makeText(
                                        context,
                                        "UID Copy Ho Gayi",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                            shape = RoundedCornerShape(8.dp),
                            color = accentColor.copy(alpha = 0.16f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "Copy UID",
                                    tint = accentColor,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Copy",
                                    color = accentColor,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun JoinAgencyPage(
    agencyState: AgencyState,
    publicSellers: List<SellerProfileRecord>,
    onContactSeller: (SellerProfileRecord) -> Unit,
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
        val agencies = remember(publicSellers) {
            publicSellers.filter { it.sellerType == "agency" }
        }
        GlassCard(cornerRadius = 18.dp, contentPadding = PaddingValues(16.dp)) {
            Text(
                text = appStr("Available Agencies", "उपलब्ध एजेंसियां"),
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            if (agencies.isEmpty()) {
                Text(
                    text = appStr(
                        "No public agencies listed yet — enter an invite code above to join.",
                        "अभी कोई सार्वजनिक एजेंसी सूची नहीं है — ऊपर कोड डालकर जुड़ सकते हैं।"
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    agencies.forEach { agency ->
                        SellerDirectoryCard(
                            seller = agency,
                            roleLabel = "Agency",
                            accentColor = AuraCyan,
                            onContact = { onContactSeller(agency) }
                        )
                    }
                }
            }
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
private fun HostEarningsPage(profile: UserProfile) {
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
            StatSmallBox(appStr("Diamonds", "डायमंड"), "${profile.diamonds} 💎", Modifier.weight(1f))
            StatSmallBox(appStr("Coins", "कॉइन"), "${profile.coins} 🪙", Modifier.weight(1f))
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatSmallBox(appStr("Wealth XP", "वेल्थ XP"), "${profile.wealthXp}", Modifier.weight(1f))
            StatSmallBox(appStr("Level", "लेवल"), "Lv.${profile.level}", Modifier.weight(1f))
        }
    }

    GlassCard(cornerRadius = 18.dp, contentPadding = PaddingValues(20.dp)) {
        Text(
            text = appStr(
                "Tap Withdraw to request salary payout from your Diamonds.",
                "अपने डायमंड से सैलरी निकालने के लिए निकासी (Withdraw) पर जाएं।"
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun WithdrawPage(
    profile: UserProfile,
    agencyState: AgencyState,
    salaryHistory: List<SalaryRequestRecord>,
    onSubmitted: (newDiamonds: Int) -> Unit
) {
    val colors = AuraTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val resolvedCountry = profile.country.trim().ifBlank { "India" }
    val isIndiaUser = remember(resolvedCountry) {
        resolvedCountry.equals("India", ignoreCase = true) || resolvedCountry.equals("IN", ignoreCase = true)
    }
    val paymentMethods = remember(isIndiaUser) {
        if (isIndiaUser) listOf("UPI", "Bank", "USDT") else listOf("USDT")
    }
    val usdtNetworks = remember { listOf("TRC20", "BEP20") }
    var selectedMethod by remember(paymentMethods) { mutableStateOf(paymentMethods.first()) }
    var selectedUsdtNetwork by remember { mutableStateOf("TRC20") }
    var accountNumber by remember { mutableStateOf("") }
    var accountName by remember { mutableStateOf("") }
    var gmail by remember { mutableStateOf("") }
    var mobile by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var formError by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }

    LaunchedEffect(paymentMethods) {
        if (selectedMethod !in paymentMethods) {
            selectedMethod = paymentMethods.first()
        }
    }

    LaunchedEffect(Unit) {
        AppSettings.loadOnce(context)
    }

    val remoteConfig = AppSettings.config
    val rate = remoteConfig.diamondToRupeeRate.takeIf { it > 0.0 } ?: AppSettings.DEFAULT_DIAMOND_TO_RUPEE_RATE
    val rateDisplay = if (rate % 1.0 == 0.0) rate.toLong().toString() else String.format(Locale.ENGLISH, "%.2f", rate)
    val minWithdraw = remoteConfig.minWithdrawDiamonds.coerceAtLeast(1)
    val availableInr = AppSettings.calculateSalaryRupees(profile.diamonds)
    val requestedDiamonds = amountText.toIntOrNull() ?: 0
    val previewInr = AppSettings.calculateSalaryRupees(requestedDiamonds)
    val hasPendingRequest = remember(salaryHistory) {
        salaryHistory.any { it.status.equals("pending", ignoreCase = true) }
    }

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
                    text = appStr("Mere Kul Diamond", "मेरे कुल डायमंड"),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textSecondary
                )
                Text(
                    text = String.format(Locale.ENGLISH, "%d Diamonds", profile.diamonds),
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.statContainerBackground, RoundedCornerShape(12.dp))
                .border(1.dp, colors.cardBorder, RoundedCornerShape(12.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = appStr("Rate", "रेट"),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary
                )
                Text(
                    text = "$rateDisplay Diamonds = ₹1",
                    style = MaterialTheme.typography.labelMedium,
                    color = AuraCyan,
                    fontWeight = FontWeight.Bold
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = appStr("Kul Rupye Bante Hain", "कुल रुपये बनते हैं"),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary
                )
                Text(
                    text = String.format(Locale.ENGLISH, "₹%.2f", availableInr),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFF22C55E),
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = appStr("Kam Se Kam Salary", "कम से कम सैलरी"),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary
                )
                Text(
                    text = "$minWithdraw Diamonds",
                    style = MaterialTheme.typography.labelMedium,
                    color = AuraOrange,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (hasPendingRequest) {
            Spacer(modifier = Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFF59E0B).copy(alpha = 0.14f), RoundedCornerShape(10.dp))
                    .border(1.dp, Color(0xFFF59E0B).copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                    .padding(10.dp)
            ) {
                Text(
                    text = "Pehli request abhi pending hai",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color(0xFFF59E0B),
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        AuraInputField(
            value = amountText,
            onValueChange = {
                amountText = it.filter { c -> c.isDigit() }
                formError = null
            },
            label = appStr("Kitne Diamond Nikalne Hain (Min $minWithdraw)", "कितने डायमंड निकालने हैं (न्यूनतम $minWithdraw)"),
            placeholder = appStr("Minimum $minWithdraw Diamonds", "न्यूनतम $minWithdraw डायमंड")
        )
        if (requestedDiamonds > 0) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = String.format(
                    Locale.ENGLISH,
                    appStr("Kul Rupye: ₹%.2f", "कुल रुपये: ₹%.2f"),
                    previewInr
                ),
                style = MaterialTheme.typography.labelMedium,
                color = AuraCyan,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = appStr("Payment Kahan Chahiye", "पेमेंट कहाँ चाहिए"),
            style = MaterialTheme.typography.labelLarge,
            color = colors.textSecondary,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            paymentMethods.forEach { method ->
                val isSelected = selectedMethod == method
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clickable {
                            selectedMethod = method
                            formError = null
                        },
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) AuraOrange.copy(alpha = 0.2f) else colors.statContainerBackground,
                    border = BorderStroke(
                        1.dp,
                        if (isSelected) AuraOrange else colors.cardBorder
                    )
                ) {
                    Text(
                        text = method,
                        color = if (isSelected) AuraOrange else colors.textSecondary,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        if (selectedMethod == "USDT") {
            Text(
                text = appStr("USDT Network Chunein", "USDT नेटवर्क चुनें"),
                style = MaterialTheme.typography.labelLarge,
                color = colors.textSecondary,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                usdtNetworks.forEach { net ->
                    val isNetSelected = selectedUsdtNetwork == net
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                selectedUsdtNetwork = net
                                formError = null
                            },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isNetSelected) AuraCyan.copy(alpha = 0.2f) else colors.statContainerBackground,
                        border = BorderStroke(
                            1.dp,
                            if (isNetSelected) AuraCyan else colors.cardBorder
                        )
                    ) {
                        Text(
                            text = net,
                            color = if (isNetSelected) AuraCyan else colors.textSecondary,
                            fontSize = 12.sp,
                            fontWeight = if (isNetSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                            maxLines = 1
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.error.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
                    .border(1.dp, colors.error.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                    .padding(10.dp)
            ) {
                Text(
                    text = appStr(
                        "Galat network chuna to payment kho sakti hai! Wallet address aur network ($selectedUsdtNetwork) dhyan se check karein.",
                        "गलत नेटवर्क चुना तो पेमेंट खो सकती है! वॉलेट एड्रेस और नेटवर्क ($selectedUsdtNetwork) ध्यान से जांचें।"
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.error,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            AuraInputField(
                value = accountNumber,
                onValueChange = {
                    accountNumber = it
                    formError = null
                },
                label = appStr("USDT Wallet Address ($selectedUsdtNetwork)", "USDT वॉलेट एड्रेस ($selectedUsdtNetwork)"),
                placeholder = if (selectedUsdtNetwork == "TRC20") "T... (TRC20 Wallet Address)" else "0x... (BEP20 Wallet Address)"
            )
        } else {
            AuraInputField(
                value = accountNumber,
                onValueChange = {
                    accountNumber = it
                    formError = null
                },
                label = if (selectedMethod == "UPI") {
                    appStr("UPI ID", "UPI ID")
                } else {
                    appStr("Account Number ($selectedMethod)", "अकाउंट नंबर ($selectedMethod)")
                },
                placeholder = if (selectedMethod == "UPI") "name@upi" else "Account Number + IFSC"
            )
            Spacer(modifier = Modifier.height(12.dp))
            AuraInputField(
                value = accountName,
                onValueChange = {
                    accountName = it
                    formError = null
                },
                label = appStr("Account Par Naam", "अकाउंट पर नाम"),
                placeholder = appStr("Account holder name", "अकाउंट धारक का नाम")
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        AuraInputField(
            value = mobile,
            onValueChange = {
                mobile = it.filter { c -> c.isDigit() || c == '+' }.take(15)
                formError = null
            },
            label = appStr("Mobile Number", "मोबाइल नंबर"),
            placeholder = "+91 9876543210"
        )
        Spacer(modifier = Modifier.height(12.dp))
        AuraInputField(
            value = gmail,
            onValueChange = {
                gmail = it
                formError = null
            },
            label = appStr("Gmail", "जीमेल"),
            placeholder = "example@gmail.com"
        )

        if (!formError.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = formError.orEmpty(),
                style = MaterialTheme.typography.labelMedium,
                color = colors.error,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
        AuraGradientButton(
            text = if (isSubmitting) {
                appStr("Bheja ja raha hai...", "भेजा जा रहा है...")
            } else {
                appStr("Salary Request Bhejo", "सैलरी अनुरोध भेजें")
            },
            onClick = {
                if (isSubmitting) return@AuraGradientButton
                val isUsdt = selectedMethod == "USDT"
                val cleanAccount = accountNumber.trim()
                val cleanAccName = if (isUsdt) "" else accountName.trim()
                val cleanGmail = gmail.trim()
                val digitsOnly = mobile.filter { it.isDigit() }
                val validationError = when {
                    hasPendingRequest -> "Pehli request abhi pending hai"
                    requestedDiamonds < minWithdraw -> "Kam se kam $minWithdraw diamond chahiye"
                    requestedDiamonds > profile.diamonds -> "Aapke paas itne diamond nahi hain"
                    cleanAccount.isBlank() -> if (isUsdt) "USDT Wallet Address dalein" else "UPI ID ya account number dalein"
                    !isUsdt && cleanAccName.isBlank() -> "Account par naam likhein"
                    digitsOnly.length < 10 -> "Sahi mobile number dalein (kam se kam 10 ank)"
                    !cleanGmail.contains("@") || !cleanGmail.contains(".") -> "Sahi Gmail ID dalein"
                    else -> null
                }
                if (validationError != null) {
                    formError = validationError
                    Toast.makeText(context, validationError, Toast.LENGTH_SHORT).show()
                    return@AuraGradientButton
                }

                formError = null
                isSubmitting = true
                scope.launch {
                    val res = FirebaseRoomRepository.submitSalaryRequest(
                        context = context,
                        uid = profile.uid,
                        name = profile.name,
                        avatarUrl = profile.avatarUrl,
                        country = resolvedCountry,
                        paymentMethod = selectedMethod,
                        usdtNetwork = if (isUsdt) selectedUsdtNetwork else "",
                        accountNumber = cleanAccount,
                        accountName = cleanAccName,
                        gmail = cleanGmail,
                        mobile = mobile.trim(),
                        diamonds = requestedDiamonds,
                        agencyName = agencyState.joinedAgencyName,
                        agencyUid = agencyState.joinedAgencyCode
                    )
                    isSubmitting = false
                    res.onSuccess { outcome ->
                        accountNumber = ""
                        accountName = ""
                        gmail = ""
                        mobile = ""
                        amountText = ""
                        formError = null
                        onSubmitted(outcome.newDiamonds)
                        Toast.makeText(
                            context,
                            String.format(
                                Locale.ENGLISH,
                                "Salary request bheji gayi (₹%.2f)!",
                                outcome.rupees
                            ),
                            Toast.LENGTH_LONG
                        ).show()
                    }.onFailure { err ->
                        val msg = err.localizedMessage ?: "Salary request fail ho gayi"
                        formError = msg
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    }
                }
            }
        )
    }

    if (salaryHistory.isEmpty()) {
        GlassCard(cornerRadius = 18.dp, contentPadding = PaddingValues(20.dp)) {
            Text(
                text = "Abhi koi salary request nahi hai",
                style = MaterialTheme.typography.bodyLarge,
                color = colors.textSecondary,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
        }
    } else {
        GlassCard(cornerRadius = 18.dp, contentPadding = PaddingValues(16.dp)) {
            Text(
                text = "Meri Salary Request",
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                salaryHistory.forEach { rec ->
                    val (statusLabel, statusColor) = when (rec.status) {
                        "approved" -> "Approve" to Color(0xFF22C55E)
                        "rejected" -> "Reject" to colors.error
                        else -> "Pending" to Color(0xFFF59E0B)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(colors.statContainerBackground, RoundedCornerShape(12.dp))
                            .border(1.dp, colors.cardBorder, RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = String.format(
                                    Locale.ENGLISH,
                                    "%d Diamonds • ₹%.2f",
                                    rec.diamonds,
                                    rec.rupeesAmount
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.textPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = rec.requestedAt.ifBlank { "--" },
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                            if (rec.paymentMethod.isNotBlank() || rec.accountNumber.isNotBlank()) {
                                val methodText = if (rec.paymentMethod.equals("USDT", ignoreCase = true) && rec.usdtNetwork.isNotBlank()) {
                                    "USDT (${rec.usdtNetwork})"
                                } else {
                                    rec.paymentMethod
                                }
                                Text(
                                    text = listOf(methodText, rec.accountNumber)
                                        .filter { it.isNotBlank() }
                                        .joinToString(" • "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textSecondary
                                )
                            }
                            if (rec.status == "rejected" && rec.note.isNotBlank()) {
                                Text(
                                    text = "Karan: ${rec.note}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.error,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = statusColor.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, statusColor.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = statusLabel,
                                color = statusColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SellerPanelScreen(
    profile: UserProfile,
    sellerProfile: SellerProfileRecord?,
    sellerHistory: List<SellerHistoryRecord>,
    onBack: () -> Unit,
    onSoldSuccess: () -> Unit = {}
) {
    val colors = AuraTheme.colors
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
                        contentDescription = appStr("Back", "वापस"),
                        tint = colors.textPrimary
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Seller Panel",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SellerPanelPage(
                    myUid = profile.uid,
                    myName = profile.name,
                    sellerProfile = sellerProfile,
                    sellerHistory = sellerHistory,
                    onSoldSuccess = onSoldSuccess
                )
                Spacer(modifier = Modifier.height(18.dp))
            }
        }
    }
}

@Composable
private fun SellerPanelPage(
    myUid: String = "",
    myName: String = "",
    sellerProfile: SellerProfileRecord?,
    sellerHistory: List<SellerHistoryRecord>,
    onSoldSuccess: () -> Unit
) {
    val colors = AuraTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var buyerUid by remember { mutableStateOf("") }
    var coinAmountText by remember { mutableStateOf("") }
    var noteText by remember { mutableStateOf("") }
    var confirmSend by remember { mutableStateOf(false) }
    var isSending by remember { mutableStateOf(false) }
    var isLookingUpBuyer by remember { mutableStateOf(false) }
    var resolvedBuyer by remember { mutableStateOf<GlobalBlockedUser?>(null) }
    var lookupCompletedFor by remember { mutableStateOf("") }

    LaunchedEffect(buyerUid) {
        val clean = buyerUid.trim()
        if (clean.isBlank()) {
            resolvedBuyer = null
            lookupCompletedFor = ""
            isLookingUpBuyer = false
            return@LaunchedEffect
        }
        isLookingUpBuyer = true
        delay(320L)
        val found = FirebaseRoomRepository.resolveUserIdentity(context, clean)
        resolvedBuyer = found
        lookupCompletedFor = clean
        isLookingUpBuyer = false
    }

    if (sellerProfile == null) {
        GlassCard(cornerRadius = 20.dp, contentPadding = PaddingValues(20.dp)) {
            Text(
                text = appStr(
                    "You are not registered as a Seller / Agency.",
                    "आप सेलर / एजेंसी के रूप में पंजीकृत नहीं हैं।"
                ),
                style = MaterialTheme.typography.bodyLarge,
                color = colors.textSecondary,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
        }
        return
    }

    val salesOnly = remember(sellerHistory) {
        sellerHistory.filter { it.type == "coin_sale" }.sortedByDescending { it.createdAtMs }
    }
    val (soldToday, soldThisMonth) = remember(salesOnly) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val startOfDayMs = cal.timeInMillis
        cal.set(Calendar.DAY_OF_MONTH, 1)
        val startOfMonthMs = cal.timeInMillis
        val todaySum = salesOnly.filter { it.createdAtMs >= startOfDayMs }.sumOf { it.amount }
        val monthSum = salesOnly.filter { it.createdAtMs >= startOfMonthMs }.sumOf { it.amount }
        todaySum to monthSum
    }

    GlassCard(cornerRadius = 20.dp, contentPadding = PaddingValues(18.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = appStr("Selling Coins Balance", "Bechne wale coin bache hain"),
                    style = MaterialTheme.typography.labelLarge,
                    color = Color(0xFFF59E0B),
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MonetizationOn,
                        contentDescription = null,
                        tint = Color(0xFFFACC15),
                        modifier = Modifier.size(26.dp)
                    )
                    Text(
                        text = "${sellerProfile.coinBalance} Coins",
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = if (sellerProfile.isBlocked) colors.error.copy(alpha = 0.16f) else Color(0xFF22C55E).copy(alpha = 0.16f)
            ) {
                Text(
                    text = if (sellerProfile.isBlocked) "BLOCKED" else "ACTIVE",
                    color = if (sellerProfile.isBlocked) colors.error else Color(0xFF22C55E),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatSmallBox("Aaj Beche", "$soldToday", Modifier.weight(1f))
            StatSmallBox("Is Mahine Beche", "$soldThisMonth", Modifier.weight(1f))
        }
    }

    GlassCard(cornerRadius = 20.dp, contentPadding = PaddingValues(18.dp)) {
        Text(
            text = "Coin Bhejo",
            style = MaterialTheme.typography.titleMedium,
            color = colors.textPrimary,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(12.dp))
        AuraInputField(
            value = buyerUid,
            onValueChange = { buyerUid = it.filter { c -> c.isDigit() } },
            label = "User UID",
            placeholder = "1002"
        )

        if (buyerUid.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            when {
                isLookingUpBuyer -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        CircularProgressIndicator(
                            color = colors.accentPink,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "UID check ho rahi hai...",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary
                        )
                    }
                }
                resolvedBuyer != null -> {
                    val b = resolvedBuyer!!
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF22C55E).copy(alpha = 0.10f),
                        border = BorderStroke(1.dp, Color(0xFF22C55E).copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            GradientRingAvatar(
                                name = b.name,
                                avatarIndex = 0,
                                avatarUrl = b.avatarUrl,
                                size = 40.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = b.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "UID: ${b.uid}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFF22C55E),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
                lookupCompletedFor == buyerUid.trim() -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.error.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, colors.error.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = "Ye UID nahi mili",
                            color = colors.error,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 9.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        AuraInputField(
            value = coinAmountText,
            onValueChange = { coinAmountText = it.filter { c -> c.isDigit() } },
            label = "Kitne Coin Dene Hain",
            placeholder = "5000"
        )
        Spacer(modifier = Modifier.height(10.dp))
        AuraInputField(
            value = noteText,
            onValueChange = { noteText = it },
            label = appStr("Note (Optional)", "नोट (वैकल्पिक)"),
            placeholder = appStr("Recharge note", "रिचार्ज नोट")
        )
        Spacer(modifier = Modifier.height(14.dp))
        AuraGradientButton(
            text = if (isSending) "Bhej rahe hain..." else "Coin Bhejo",
            onClick = {
                if (isSending) return@AuraGradientButton
                if (sellerProfile.isBlocked) {
                    Toast.makeText(
                        context,
                        "Aapka seller account block hai",
                        Toast.LENGTH_SHORT
                    ).show()
                    return@AuraGradientButton
                }
                val cleanUid = buyerUid.trim()
                val buyer = resolvedBuyer
                val amt = coinAmountText.toLongOrNull() ?: 0L
                val selfUid = sellerProfile.uid.ifBlank { myUid.trim() }
                when {
                    cleanUid.isBlank() || buyer == null || buyer.name.isBlank() -> {
                        Toast.makeText(context, "Ye UID nahi mili", Toast.LENGTH_SHORT).show()
                    }
                    buyer.uid == selfUid || cleanUid == selfUid -> {
                        Toast.makeText(context, "Khud ko coin nahi bhej sakte", Toast.LENGTH_SHORT).show()
                    }
                    amt <= 0L -> {
                        Toast.makeText(context, "Sahi coin amount dalen", Toast.LENGTH_SHORT).show()
                    }
                    amt > sellerProfile.coinBalance -> {
                        Toast.makeText(context, "Coin kam hain, admin se aur lo", Toast.LENGTH_SHORT).show()
                    }
                    else -> confirmSend = true
                }
            }
        )
    }

    if (confirmSend && resolvedBuyer != null) {
        val buyer = resolvedBuyer!!
        val amt = coinAmountText.toLongOrNull() ?: 0L
        val remaining = (sellerProfile.coinBalance - amt).coerceAtLeast(0L)
        AlertDialog(
            onDismissRequest = { confirmSend = false },
            containerColor = colors.surface,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = { Text("Confirm Karein", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "UID ${buyer.uid} (${buyer.name}) ko $amt coin diye jayein?\nBache hue coin: $remaining"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmSend = false
                        isSending = true
                        scope.launch {
                            val res = FirebaseRoomRepository.sellCoinsAtomic(
                                context = context,
                                sellerNumericUid = sellerProfile.uid.ifBlank { myUid.trim() },
                                sellerName = sellerProfile.name.ifBlank { myName },
                                buyerUid = buyer.uid,
                                buyerAuthUid = buyer.authUid,
                                buyerName = buyer.name,
                                amount = amt,
                                note = noteText
                            )
                            isSending = false
                            res.onSuccess {
                                buyerUid = ""
                                coinAmountText = ""
                                noteText = ""
                                resolvedBuyer = null
                                lookupCompletedFor = ""
                                onSoldSuccess()
                                Toast.makeText(
                                    context,
                                    "UID ${buyer.uid} ko $amt coin bhej diye gaye!",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }.onFailure { err ->
                                Toast.makeText(
                                    context,
                                    err.localizedMessage ?: "Coin bhejne me dikkat aayi",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    }
                ) {
                    Text("Confirm", color = colors.accentPink, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmSend = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }

    GlassCard(cornerRadius = 18.dp, contentPadding = PaddingValues(16.dp)) {
        Text(
            text = "Meri Bikri",
            style = MaterialTheme.typography.titleMedium,
            color = colors.textPrimary,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(10.dp))
        if (salesOnly.isEmpty()) {
            Text(
                text = "Abhi koi coin nahi becha",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                textAlign = TextAlign.Center
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                salesOnly.forEach { entry ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(colors.statContainerBackground, RoundedCornerShape(12.dp))
                            .border(1.dp, colors.cardBorder, RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "UID: ${entry.targetUid}",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.textPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = entry.createdAt.ifBlank { "--" },
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                            if (entry.note.isNotBlank()) {
                                Text(
                                    text = entry.note,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textMuted
                                )
                            }
                        }
                        Text(
                            text = "-${entry.amount} Coins",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.accentOrange,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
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
