package com.auralive.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
import com.auralive.app.data.AppSettingsState
import com.auralive.app.data.FeedbackEntry
import com.auralive.app.data.GlobalBlockedUser
import com.auralive.app.data.UserProfile
import com.auralive.app.data.appStr
import com.auralive.app.data.runtimeStr
import com.auralive.app.room.RoomParticipant
import com.auralive.app.ui.components.AuraBackground
import com.auralive.app.ui.components.AuraGlassButton
import com.auralive.app.ui.components.AuraGradientButton
import com.auralive.app.ui.components.AuraInputField
import com.auralive.app.ui.components.GlassCard
import com.auralive.app.ui.components.GradientRingAvatar
import com.auralive.app.ui.theme.AuraHorizontalBrush
import com.auralive.app.ui.theme.AuraTheme

@Composable
private fun SettingsSubScaffold(
    title: String,
    onBack: () -> Unit,
    content: @Composable () -> Unit
) {
    val colors = AuraTheme.colors
    AuraBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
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
                    text = title,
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
                content()
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = AuraTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.onGradient,
                checkedTrackColor = colors.accentPink
            )
        )
    }
}

@Composable
fun AccountSecurityScreen(
    profile: UserProfile,
    onBack: () -> Unit,
    onLogout: () -> Unit
) {
    val colors = AuraTheme.colors
    var showLogoutConfirm by remember { mutableStateOf(false) }

    val loginLabel = when (profile.loginMethod) {
        "google" -> appStr("Google Account", "गूगल अकाउंट")
        else -> appStr("Email & Password", "ईमेल और पासवर्ड")
    }

    SettingsSubScaffold(
        title = appStr("Account & Security", "अकाउंट और सुरक्षा"),
        onBack = onBack
    ) {
        GlassCard(cornerRadius = 20.dp, contentPadding = PaddingValues(16.dp)) {
            AccountDetailLine(
                label = appStr("Name", "नाम"),
                value = profile.name.ifBlank { appStr("Aura User", "ऑरा यूज़र") }
            )
            HorizontalDivider(color = colors.divider)
            AccountDetailLine(label = "UID", value = profile.uid)
            HorizontalDivider(color = colors.divider)
            AccountDetailLine(
                label = appStr("Email", "ईमेल"),
                value = profile.email.ifBlank { appStr("Not linked", "लिंक नहीं है") }
            )
            HorizontalDivider(color = colors.divider)
            AccountDetailLine(label = appStr("Sign-In Method", "लॉगिन तरीका"), value = loginLabel)
        }

        AuraGlassButton(
            text = appStr("Logout", "लॉगआउट"),
            onClick = { showLogoutConfirm = true },
            borderColor = colors.error.copy(alpha = 0.65f),
            contentColor = colors.error,
            leadingIcon = {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                    contentDescription = null,
                    tint = colors.error,
                    modifier = Modifier.size(18.dp)
                )
            }
        )
    }

    if (showLogoutConfirm) {
        AlertDialog(
            onDismissRequest = { showLogoutConfirm = false },
            containerColor = colors.surface,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = { Text(appStr("Log Out?", "लॉगआउट करें?"), fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    appStr(
                        "Are you sure you want to log out?",
                        "क्या आप पक्का लॉगआउट करना चाहते हैं?"
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLogoutConfirm = false
                        onLogout()
                    }
                ) {
                    Text(
                        appStr("Yes, Log Out", "हां, लॉगआउट"),
                        color = colors.error,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutConfirm = false }) {
                    Text(appStr("Cancel", "रद्द करें"), color = colors.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun AccountDetailLine(label: String, value: String) {
    val colors = AuraTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = colors.textSecondary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = colors.textPrimary,
            fontWeight = FontWeight.Bold
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PrivacySettingsScreen(
    settings: AppSettingsState,
    onBack: () -> Unit,
    onUpdateSettings: ((AppSettingsState) -> AppSettingsState) -> Unit
) {
    val colors = AuraTheme.colors
    val messageOptions = listOf(
        "Everyone" to appStr("Everyone", "सभी"),
        "Following Only" to appStr("Following Only", "केवल फॉलोइंग"),
        "No One" to appStr("No One", "कोई नहीं")
    )

    SettingsSubScaffold(
        title = appStr("Privacy Settings", "प्राइवेसी सेटिंग्स"),
        onBack = onBack
    ) {
        GlassCard(cornerRadius = 20.dp, contentPadding = PaddingValues(16.dp)) {
            SettingsToggleRow(
                title = appStr("Show profile to everyone", "प्रोफ़ाइल सभी को दिखे"),
                subtitle = appStr(
                    "Allow your profile to appear in Discover and search",
                    "डिस्कवर और सर्च में आपकी प्रोफ़ाइल दिखे"
                ),
                checked = settings.profileVisibleToAll,
                onCheckedChange = { checked ->
                    onUpdateSettings { it.copy(profileVisibleToAll = checked) }
                }
            )
            HorizontalDivider(color = colors.divider)
            SettingsToggleRow(
                title = appStr("Room entry notice", "रूम में आने की सूचना"),
                subtitle = appStr(
                    "Show an entry message when you join a room",
                    "रूम जॉइन करने पर एंट्री मैसेज दिखे"
                ),
                checked = settings.showRoomJoinNotice,
                onCheckedChange = { checked ->
                    onUpdateSettings { it.copy(showRoomJoinNotice = checked) }
                }
            )
        }

        GlassCard(cornerRadius = 20.dp, contentPadding = PaddingValues(16.dp)) {
            Text(
                text = appStr("Who can send messages", "मैसेज कौन भेज सकता है"),
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                messageOptions.forEach { (key, label) ->
                    val isSelected = settings.whoCanMessage == key ||
                        (key == "Everyone" && settings.whoCanMessage == "Sabhi") ||
                        (key == "Following Only" && settings.whoCanMessage == "Sirf Following") ||
                        (key == "No One" && settings.whoCanMessage == "Koi Nahi")
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable {
                                onUpdateSettings { it.copy(whoCanMessage = key) }
                            },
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
                                text = label,
                                color = if (isSelected) colors.onGradient else colors.textPrimary,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BlacklistScreen(
    globalBlockedUsers: List<GlobalBlockedUser> = emptyList(),
    blockedEntries: List<Pair<String, RoomParticipant>>,
    onBack: () -> Unit,
    onUnblockGlobal: (GlobalBlockedUser) -> Unit = {},
    onUnblock: (roomId: String, userId: String) -> Unit
) {
    val colors = AuraTheme.colors
    val context = LocalContext.current

    SettingsSubScaffold(title = appStr("Blacklist", "ब्लॉक लिस्ट"), onBack = onBack) {
        if (globalBlockedUsers.isEmpty() && blockedEntries.isEmpty()) {
            GlassCard(cornerRadius = 20.dp, contentPadding = PaddingValues(28.dp)) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Block,
                        contentDescription = null,
                        tint = colors.textMuted,
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = appStr("No blocked users", "कोई यूज़र ब्लॉक नहीं है"),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            if (globalBlockedUsers.isNotEmpty()) {
                GlassCard(cornerRadius = 20.dp, contentPadding = PaddingValues(16.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = appStr("Blocked Users", "ब्लॉक किए गए यूज़र"),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.accentPink
                        )
                        globalBlockedUsers.forEach { person ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                GradientRingAvatar(
                                    name = person.name,
                                    avatarIndex = 0,
                                    avatarUrl = person.avatarUrl,
                                    size = 46.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = person.name.ifBlank { "User" },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.textPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "UID: ${person.uid.ifBlank { person.authUid }}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.textSecondary
                                    )
                                }
                                TextButton(
                                    onClick = {
                                        onUnblockGlobal(person)
                                        Toast.makeText(
                                            context,
                                            runtimeStr(
                                                "${person.name} has been unblocked",
                                                "${person.name} अनब्लॉक हो गया"
                                            ),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                ) {
                                    Text(
                                        text = appStr("Unblock", "अनब्लॉक"),
                                        color = colors.accentPink,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
            if (blockedEntries.isNotEmpty()) {
                GlassCard(cornerRadius = 20.dp, contentPadding = PaddingValues(16.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = appStr("Room Block List", "रूम ब्लॉक लिस्ट"),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.accentPink
                        )
                        blockedEntries.forEach { (roomId, person) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                GradientRingAvatar(
                                    name = person.name,
                                    avatarIndex = person.avatarIndex,
                                    avatarUrl = person.avatarUrl,
                                    size = 46.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = person.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.textPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "UID: ${person.uid}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.textSecondary
                                    )
                                }
                                TextButton(
                                    onClick = {
                                        onUnblock(roomId, person.userId)
                                        Toast.makeText(
                                            context,
                                            runtimeStr(
                                                "${person.name} has been unblocked",
                                                "${person.name} अनब्लॉक हो गया"
                                            ),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                ) {
                                    Text(
                                        text = appStr("Unblock", "अनब्लॉक"),
                                        color = colors.accentPink,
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
}

@Composable
fun NotificationsSettingsScreen(
    settings: AppSettingsState,
    onBack: () -> Unit,
    onUpdateSettings: ((AppSettingsState) -> AppSettingsState) -> Unit
) {
    val colors = AuraTheme.colors
    SettingsSubScaffold(
        title = appStr("Notifications", "नोटिफिकेशन"),
        onBack = onBack
    ) {
        GlassCard(cornerRadius = 20.dp, contentPadding = PaddingValues(16.dp)) {
            SettingsToggleRow(
                title = appStr("Message Alerts", "मैसेज अलर्ट"),
                subtitle = appStr(
                    "Get notified when a new chat message arrives",
                    "नया चैट मैसेज आने पर नोटिफिकेशन"
                ),
                checked = settings.notifyMessages,
                onCheckedChange = { v -> onUpdateSettings { it.copy(notifyMessages = v) } }
            )
            HorizontalDivider(color = colors.divider)
            SettingsToggleRow(
                title = appStr("Live Alerts", "लाइव अलर्ट"),
                subtitle = appStr(
                    "Alert when hosts you follow go live",
                    "फॉलो किए हुए होस्ट के लाइव आने पर अलर्ट"
                ),
                checked = settings.notifyLiveAlerts,
                onCheckedChange = { v -> onUpdateSettings { it.copy(notifyLiveAlerts = v) } }
            )
            HorizontalDivider(color = colors.divider)
            SettingsToggleRow(
                title = appStr("Family Task Alerts", "फैमिली टास्क अलर्ट"),
                subtitle = appStr(
                    "Daily family tasks and points updates",
                    "दैनिक फैमिली टास्क और पॉइंट्स अपडेट"
                ),
                checked = settings.notifyFamilyTasks,
                onCheckedChange = { v -> onUpdateSettings { it.copy(notifyFamilyTasks = v) } }
            )
        }
    }
}

@Composable
fun SoundQualityScreen(
    settings: AppSettingsState,
    onBack: () -> Unit,
    onUpdateSettings: ((AppSettingsState) -> AppSettingsState) -> Unit
) {
    val colors = AuraTheme.colors
    val qualities = listOf(
        "Standard (48 kbps)",
        "HD Voice (96 kbps)",
        "Ultra Studio (128 kbps)"
    )

    SettingsSubScaffold(
        title = appStr("Voice & Sound Quality", "आवाज़ और साउंड क्वालिटी"),
        onBack = onBack
    ) {
        GlassCard(cornerRadius = 20.dp, contentPadding = PaddingValues(16.dp)) {
            Text(
                text = appStr("Choose Audio Quality", "आवाज़ की क्वालिटी चुनें"),
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                qualities.forEach { quality ->
                    val isSelected = settings.voiceQuality == quality
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                onUpdateSettings { it.copy(voiceQuality = quality) }
                            },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) colors.accentPink.copy(alpha = 0.14f) else colors.statContainerBackground,
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) colors.accentPink else colors.cardBorder
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = quality,
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.textPrimary,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = colors.accentPink
                                )
                            }
                        }
                    }
                }
            }
        }

        GlassCard(cornerRadius = 20.dp, contentPadding = PaddingValues(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.VolumeUp,
                    contentDescription = null,
                    tint = colors.accentPurple
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Voice Volume: ${(settings.voiceVolume * 100).toInt()}%",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Slider(
                value = settings.voiceVolume,
                onValueChange = { vol -> onUpdateSettings { it.copy(voiceVolume = vol) } },
                valueRange = 0f..1f,
                colors = SliderDefaults.colors(
                    thumbColor = colors.accentPink,
                    activeTrackColor = colors.accentPink,
                    inactiveTrackColor = colors.cardBorder
                )
            )
            HorizontalDivider(color = colors.divider)
            SettingsToggleRow(
                title = appStr("Noise Cancellation", "नॉइज़ कैंसलेशन"),
                subtitle = appStr("Reduce background noise", "बैकग्राउंड शोर कम रखें"),
                checked = settings.noiseCancellation,
                onCheckedChange = { v -> onUpdateSettings { it.copy(noiseCancellation = v) } }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HelpFeedbackScreen(
    feedbackList: List<FeedbackEntry>,
    onBack: () -> Unit,
    onSubmitFeedback: (category: String, message: String) -> Unit
) {
    val colors = AuraTheme.colors
    val context = LocalContext.current
    val categories = listOf("Bug", "Room Issue", "Diamonds", "Suggestion")
    var selectedCategory by remember { mutableStateOf(categories.first()) }
    var messageText by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    SettingsSubScaffold(
        title = appStr("Help & Feedback", "सहायता और फ़ीडबैक"),
        onBack = onBack
    ) {
        GlassCard(cornerRadius = 20.dp, contentPadding = PaddingValues(16.dp)) {
            Text(
                text = appStr("Choose Topic", "विषय चुनें"),
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { cat ->
                    val isSelected = selectedCategory == cat
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { selectedCategory = cat },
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
                                text = cat,
                                color = if (isSelected) colors.onGradient else colors.textPrimary,
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            AuraInputField(
                value = messageText,
                onValueChange = {
                    messageText = it
                    errorText = null
                },
                label = appStr("Your Question / Feedback", "आपका सवाल / फ़ीडबैक"),
                placeholder = appStr(
                    "Describe your issue or suggestion here...",
                    "यहां अपनी समस्या या सुझाव लिखें..."
                ),
                singleLine = false,
                minLines = 3,
                maxLines = 5,
                isError = errorText != null,
                errorText = errorText
            )

            Spacer(modifier = Modifier.height(14.dp))

            AuraGradientButton(
                text = appStr("Submit Feedback", "फ़ीडबैक भेजें"),
                onClick = {
                    if (messageText.trim().length < 5) {
                        errorText = runtimeStr(
                            "Enter at least 5 characters",
                            "कम से कम 5 अक्षर लिखें"
                        )
                    } else {
                        onSubmitFeedback(selectedCategory, messageText.trim())
                        messageText = ""
                        Toast.makeText(
                            context,
                            runtimeStr(
                                "Thank you! Your feedback has been received.",
                                "आपका फ़ीडबैक मिल गया, धन्यवाद!"
                            ),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            )
        }

        if (feedbackList.isNotEmpty()) {
            GlassCard(cornerRadius = 20.dp, contentPadding = PaddingValues(16.dp)) {
                Text(
                    text = appStr("Submitted Feedback", "भेजे गए फ़ीडबैक"),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    feedbackList.forEach { fb ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = colors.statContainerBackground,
                            border = BorderStroke(1.dp, colors.cardBorder)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = fb.category,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colors.accentPink
                                    )
                                    Text(
                                        text = fb.timeLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.textMuted
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = fb.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textPrimary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
