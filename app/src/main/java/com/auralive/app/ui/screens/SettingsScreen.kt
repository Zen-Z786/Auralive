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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.auralive.app.data.AppLanguage
import com.auralive.app.data.AppThemeMode
import com.auralive.app.data.UserProfile
import com.auralive.app.data.appStr
import com.auralive.app.ui.components.AuraBackground
import com.auralive.app.ui.components.AuraGlassButton
import com.auralive.app.ui.components.GlassCard
import com.auralive.app.ui.theme.AuraHorizontalBrush
import com.auralive.app.ui.theme.AuraTheme

@Composable
fun SettingsScreen(
    profile: UserProfile,
    themeMode: AppThemeMode,
    appLanguage: AppLanguage,
    onBack: () -> Unit,
    onThemeModeChange: (AppThemeMode) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onEditProfile: () -> Unit,
    onOpenAccountSecurity: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenBlacklist: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenSoundQuality: () -> Unit,
    onOpenHelpFeedback: () -> Unit,
    onLogout: () -> Unit
) {
    val colors = AuraTheme.colors
    val context = LocalContext.current
    var showLogoutConfirm by remember { mutableStateOf(false) }

    val loginLabel = when (profile.loginMethod) {
        "google" -> if (profile.email.isNotBlank()) "Google • ${profile.email}" else appStr("Google Sign-In", "गूगल लॉगिन")
        "email" -> if (profile.email.isNotBlank()) profile.email else appStr("Email Sign-In", "ईमेल लॉगिन")
        else -> profile.email.ifBlank { appStr("Email Sign-In", "ईमेल लॉगिन") }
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
                    text = appStr("Settings", "सेटिंग्स"),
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
                // Account Section
                GlassCard(cornerRadius = 20.dp, contentPadding = PaddingValues(16.dp)) {
                    Text(
                        text = appStr("Account", "अकाउंट"),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.accentPink
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    SettingsRowItem(
                        icon = Icons.Rounded.Edit,
                        title = appStr("Edit Profile", "प्रोफ़ाइल एडिट करें"),
                        subtitle = "${profile.name.ifBlank { appStr("Aura User", "ऑरा यूज़र") }} • UID: ${profile.uid}",
                        iconTint = colors.accentPurple,
                        onClick = onEditProfile
                    )
                    HorizontalDivider(color = colors.divider)
                    SettingsRowItem(
                        icon = Icons.Rounded.Security,
                        title = appStr("Account & Security", "अकाउंट और सुरक्षा"),
                        subtitle = loginLabel,
                        iconTint = colors.accentCyan,
                        onClick = onOpenAccountSecurity
                    )
                    HorizontalDivider(color = colors.divider)
                    SettingsRowItem(
                        icon = Icons.Rounded.Lock,
                        title = appStr("Privacy Settings", "प्राइवेसी सेटिंग्स"),
                        subtitle = appStr(
                            "Profile visibility, room entry & message controls",
                            "प्रोफ़ाइल, रूम एंट्री और मैसेज कंट्रोल"
                        ),
                        iconTint = colors.accentOrange,
                        onClick = onOpenPrivacy
                    )
                    HorizontalDivider(color = colors.divider)
                    SettingsRowItem(
                        icon = Icons.Rounded.Block,
                        title = appStr("Blacklist", "ब्लॉक लिस्ट"),
                        subtitle = appStr(
                            "View and unblock blocked users",
                            "ब्लॉक किए गए यूज़र देखें और अनब्लॉक करें"
                        ),
                        iconTint = colors.error,
                        onClick = onOpenBlacklist
                    )
                }

                // App Preferences
                GlassCard(cornerRadius = 20.dp, contentPadding = PaddingValues(16.dp)) {
                    Text(
                        text = appStr("Preferences", "प्राथमिकताएं"),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.accentPink
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = appStr("App Theme", "ऐप थीम"),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppThemeMode.entries.forEach { mode ->
                            val isSelected = mode == themeMode
                            val icon = when (mode) {
                                AppThemeMode.SYSTEM -> Icons.Rounded.BrightnessAuto
                                AppThemeMode.DARK -> Icons.Rounded.DarkMode
                                AppThemeMode.LIGHT -> Icons.Rounded.LightMode
                            }
                            val modeLabel = when (mode) {
                                AppThemeMode.SYSTEM -> appStr("System", "सिस्टम")
                                AppThemeMode.DARK -> appStr("Dark", "डार्क")
                                AppThemeMode.LIGHT -> appStr("Light", "लाइट")
                            }
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onThemeModeChange(mode) },
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) Color.Transparent else colors.statContainerBackground,
                                border = if (isSelected) null else BorderStroke(1.dp, colors.cardBorder)
                            ) {
                                Row(
                                    modifier = if (isSelected) {
                                        Modifier.background(AuraHorizontalBrush, RoundedCornerShape(14.dp))
                                    } else {
                                        Modifier
                                    }.padding(vertical = 10.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = modeLabel,
                                        tint = if (isSelected) colors.onGradient else colors.textSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = modeLabel,
                                        color = if (isSelected) colors.onGradient else colors.textPrimary,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = appStr("App Language", "ऐप की भाषा"),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppLanguage.entries.forEach { lang ->
                            val isSelected = lang == appLanguage
                            val langIcon = if (lang == AppLanguage.ENGLISH) {
                                Icons.Rounded.Language
                            } else {
                                Icons.Rounded.Translate
                            }
                            val langTitle = if (lang == AppLanguage.ENGLISH) "English" else "हिन्दी (Hindi)"
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onLanguageChange(lang) },
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) Color.Transparent else colors.statContainerBackground,
                                border = if (isSelected) null else BorderStroke(1.dp, colors.cardBorder)
                            ) {
                                Row(
                                    modifier = if (isSelected) {
                                        Modifier.background(AuraHorizontalBrush, RoundedCornerShape(14.dp))
                                    } else {
                                        Modifier
                                    }.padding(vertical = 10.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = langIcon,
                                        contentDescription = langTitle,
                                        tint = if (isSelected) colors.onGradient else colors.textSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = langTitle,
                                        color = if (isSelected) colors.onGradient else colors.textPrimary,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = colors.divider)
                    SettingsRowItem(
                        icon = Icons.Rounded.NotificationsNone,
                        title = appStr("Notifications", "नोटिफिकेशन"),
                        subtitle = appStr(
                            "Message, live alert & family task toggles",
                            "मैसेज, लाइव अलर्ट और फैमिली टास्क कंट्रोल"
                        ),
                        iconTint = colors.accentPink,
                        onClick = onOpenNotifications
                    )
                    HorizontalDivider(color = colors.divider)
                    SettingsRowItem(
                        icon = Icons.Rounded.GraphicEq,
                        title = appStr("Voice & Sound Quality", "आवाज़ और साउंड क्वालिटी"),
                        subtitle = appStr(
                            "Audio quality presets & volume slider",
                            "आवाज़ की क्वालिटी और वॉल्यूम स्लाइडर"
                        ),
                        iconTint = colors.accentPurple,
                        onClick = onOpenSoundQuality
                    )
                }

                // Support & Info
                GlassCard(cornerRadius = 20.dp, contentPadding = PaddingValues(16.dp)) {
                    Text(
                        text = appStr("Support & Info", "सहायता और जानकारी"),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.accentPink
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    SettingsRowItem(
                        icon = Icons.AutoMirrored.Rounded.HelpOutline,
                        title = appStr("Help & Feedback", "सहायता और फ़ीडबैक"),
                        subtitle = appStr(
                            "Send your question or suggestion",
                            "अपना सवाल या सुझाव भेजें"
                        ),
                        iconTint = colors.accentCyan,
                        onClick = onOpenHelpFeedback
                    )
                    HorizontalDivider(color = colors.divider)
                    SettingsRowItem(
                        icon = Icons.Rounded.Info,
                        title = appStr("About Aura Live", "ऑरा लाइव के बारे में"),
                        subtitle = appStr("Version 1.0.0", "वर्ज़न 1.0.0"),
                        iconTint = colors.accentOrange,
                        onClick = {
                            Toast
                                .makeText(context, "Aura Live v1.0.0", Toast.LENGTH_SHORT)
                                .show()
                        }
                    )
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

                Spacer(modifier = Modifier.height(14.dp))
            }
        }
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
                        "Are you sure you want to log out? You will need to sign in again.",
                        "क्या आप लॉगआउट करना चाहते हैं? आपको दोबारा लॉगिन करना होगा।"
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
private fun SettingsRowItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    iconTint: Color,
    onClick: () -> Unit
) {
    val colors = AuraTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .background(iconTint.copy(alpha = if (colors.isDark) 0.16f else 0.12f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = iconTint,
                modifier = Modifier.size(19.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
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
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = colors.textMuted
        )
    }
}
