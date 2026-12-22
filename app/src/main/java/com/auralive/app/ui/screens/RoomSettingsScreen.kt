package com.auralive.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.auralive.app.data.RoomCatalog
import com.auralive.app.data.appStr
import com.auralive.app.data.runtimeStr
import com.auralive.app.room.RoomParticipant
import com.auralive.app.room.RoomRole
import com.auralive.app.room.RoomSessionState
import com.auralive.app.ui.components.AuraBackground
import com.auralive.app.ui.components.AuraGlassButton
import com.auralive.app.ui.components.AuraGradientButton
import com.auralive.app.ui.components.AuraInputField
import com.auralive.app.ui.components.GlassCard
import com.auralive.app.ui.components.GradientRingAvatar
import com.auralive.app.ui.theme.AuraHorizontalBrush
import com.auralive.app.ui.theme.AuraTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoomSettingsScreen(
    session: RoomSessionState,
    myRole: RoomRole,
    onBack: () -> Unit,
    onSaveInfo: (name: String, category: String, hasPassword: Boolean, password: String) -> Unit,
    onToggleSeatLock: (Int) -> Unit,
    onLockAllEmptySeats: (Boolean) -> Unit,
    onMuteAll: () -> Unit,
    onUnblockUser: (String) -> Unit,
    onRemoveAdmin: (String) -> Unit,
    onCloseRoomForever: () -> Unit
) {
    val colors = AuraTheme.colors
    val room = session.room

    var roomName by remember(room.id) { mutableStateOf(room.name) }
    var category by remember(room.id) { mutableStateOf(room.category) }
    var hasPassword by remember(room.id) { mutableStateOf(room.hasPassword) }
    var password by remember(room.id) { mutableStateOf(room.password) }
    var nameError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }
    var showCloseConfirm by remember { mutableStateOf(false) }

    val currentAdmins: List<RoomParticipant> = remember(session) {
        session.adminIds.mapNotNull { id ->
            session.findParticipant(id)
        }
    }

    fun saveSettings() {
        val cleanName = roomName.trim()
        val cleanPass = password.trim()
        nameError = if (cleanName.isBlank()) runtimeStr("Enter room name", "रूम का नाम डालें") else null
        passwordError = if (hasPassword && cleanPass.length < 4) {
            runtimeStr(
                "Enter at least a 4-character password",
                "कम से कम 4 अक्षरों/अंकों का पासवर्ड डालें"
            )
        } else {
            null
        }
        if (nameError == null && passwordError == null) {
            onSaveInfo(cleanName, category, hasPassword, cleanPass)
        }
    }

    AuraBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 12.dp)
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
                Column {
                    Text(
                        text = appStr("Room Settings", "रूम सेटिंग्स"),
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.textPrimary
                    )
                    Text(
                        text = "Role: ${myRole.label}",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.accentPink
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Room Info + Category + Password
                GlassCard(contentPadding = PaddingValues(16.dp)) {
                    Text(
                        text = "Room Info & Password",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    AuraInputField(
                        value = roomName,
                        onValueChange = {
                            roomName = it
                            nameError = null
                        },
                        label = appStr("Room Name", "रूम का नाम"),
                        placeholder = appStr("Enter room name", "रूम का नाम लिखें"),
                        isError = nameError != null,
                        errorText = nameError
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Category",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RoomCatalog.createRoomCategories.forEach { cat ->
                            val isSelected = cat == category
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { category = cat },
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
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = colors.accentPink,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = appStr("Enable / Disable Password", "पासवर्ड लगाएं / हटाएं"),
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.textPrimary
                            )
                        }
                        Switch(
                            checked = hasPassword,
                            onCheckedChange = {
                                hasPassword = it
                                if (!it) passwordError = null
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = colors.onGradient,
                                checkedTrackColor = colors.accentPink
                            )
                        )
                    }

                    AnimatedVisibility(visible = hasPassword) {
                        Column {
                            Spacer(modifier = Modifier.height(10.dp))
                            AuraInputField(
                                value = password,
                                onValueChange = {
                                    password = it.take(12)
                                    passwordError = null
                                },
                                label = appStr("Room Password", "रूम पासवर्ड"),
                                placeholder = appStr("4+ character password", "4+ अक्षर का पासवर्ड"),
                                isError = passwordError != null,
                                errorText = passwordError
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    AuraGradientButton(
                        text = appStr("Save Changes", "बदलाव सेव करें"),
                        onClick = { saveSettings() },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = colors.onGradient,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    )
                }

                // 2. Seat Lock & Mute All Controls
                GlassCard(contentPadding = PaddingValues(16.dp)) {
                    Text(
                        text = appStr("Seat Lock & Mic Control", "सीट लॉक और माइक कंट्रोल"),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = appStr(
                            "Members cannot sit on locked seats",
                            "लॉक की हुई सीट पर सदस्य नहीं बैठ सकते"
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        session.seats.forEach { seat ->
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onToggleSeatLock(seat.seatNumber) },
                                shape = RoundedCornerShape(12.dp),
                                color = if (seat.isLocked) {
                                    colors.accentPink.copy(alpha = 0.16f)
                                } else {
                                    colors.statContainerBackground
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (seat.isLocked) colors.accentPink else colors.cardBorder
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (seat.isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                        contentDescription = null,
                                        tint = if (seat.isLocked) colors.accentPink else colors.textSecondary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Seat ${seat.seatNumber}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.textPrimary
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AuraGlassButton(
                            text = appStr("Lock Empty", "खाली लॉक करें"),
                            onClick = { onLockAllEmptySeats(true) },
                            modifier = Modifier.weight(1f),
                            borderColor = colors.cardBorder,
                            contentColor = colors.textPrimary
                        )
                        AuraGlassButton(
                            text = appStr("Unlock All", "सभी अनलॉक"),
                            onClick = { onLockAllEmptySeats(false) },
                            modifier = Modifier.weight(1f),
                            borderColor = colors.cardBorder,
                            contentColor = colors.textPrimary
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    AuraGradientButton(
                        text = appStr("Mute All Mics", "सभी के माइक बंद करें"),
                        onClick = onMuteAll,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.MicOff,
                                contentDescription = null,
                                tint = colors.onGradient,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    )
                }

                // 3. Admin List
                GlassCard(contentPadding = PaddingValues(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.AdminPanelSettings,
                            contentDescription = null,
                            tint = colors.accentPurple,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Admin List (${currentAdmins.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    if (currentAdmins.isEmpty()) {
                        Text(
                            text = appStr(
                                "No admins yet. Tap any user in the room to make them an Admin.",
                                "अभी कोई एडमिन नहीं है। किसी यूज़र पर टैप करके एडमिन बना सकते हैं।"
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            currentAdmins.forEach { admin ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    GradientRingAvatar(
                                        name = admin.name,
                                        avatarIndex = admin.avatarIndex,
                                        size = 40.dp,
                                        avatarUrl = admin.avatarUrl
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = admin.name,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = colors.textPrimary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "UID: ${admin.uid}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colors.accentPink
                                        )
                                    }
                                    if (myRole == RoomRole.OWNER) {
                                        TextButton(onClick = { onRemoveAdmin(admin.userId) }) {
                                            Text(
                                                appStr("Remove", "हटाएं"),
                                                color = colors.error,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. Block List
                GlassCard(contentPadding = PaddingValues(16.dp)) {
                    Text(
                        text = "Block List (${session.blockedUsers.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    if (session.blockedUsers.isEmpty()) {
                        Text(
                            text = appStr("No blocked users yet.", "अभी कोई यूज़र ब्लॉक नहीं है।"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            session.blockedUsers.forEach { blocked ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    GradientRingAvatar(
                                        name = blocked.name,
                                        avatarIndex = blocked.avatarIndex,
                                        size = 40.dp,
                                        avatarUrl = blocked.avatarUrl
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = blocked.name,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = colors.textPrimary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "UID: ${blocked.uid}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colors.textSecondary
                                        )
                                    }
                                    TextButton(onClick = { onUnblockUser(blocked.userId) }) {
                                        Text("Unblock", color = colors.accentPink, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                // 5. Room Band Karo (Owner Only)
                if (myRole == RoomRole.OWNER) {
                    AuraGlassButton(
                        text = appStr("Close Room", "रूम बंद करें"),
                        onClick = { showCloseConfirm = true },
                        borderColor = colors.error.copy(alpha = 0.7f),
                        contentColor = colors.error,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = null,
                                tint = colors.error,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showCloseConfirm) {
        AlertDialog(
            onDismissRequest = { showCloseConfirm = false },
            containerColor = colors.surface,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = {
                Text(appStr("Close Room?", "रूम बंद करें?"), fontWeight = FontWeight.Bold)
            },
            text = {
                Text(
                    appStr(
                        "Are you sure you want to close this room?",
                        "क्या आप पक्का रूम बंद करना चाहते हैं?"
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showCloseConfirm = false
                        onCloseRoomForever()
                    }
                ) {
                    Text(
                        text = appStr("Yes, Close", "हां, बंद करें"),
                        color = colors.error,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showCloseConfirm = false }) {
                    Text(appStr("No", "नहीं"), color = colors.textSecondary)
                }
            }
        )
    }
}
