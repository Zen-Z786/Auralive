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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.auralive.app.data.FamilyState
import com.auralive.app.data.appStr
import com.auralive.app.data.runtimeStr
import com.auralive.app.ui.components.AuraBackground
import com.auralive.app.ui.components.AuraGlassButton
import com.auralive.app.ui.components.AuraGradientButton
import com.auralive.app.ui.components.AuraInputField
import com.auralive.app.ui.components.AuraTagPill
import com.auralive.app.ui.components.GlassCard
import com.auralive.app.ui.components.GradientRingAvatar
import com.auralive.app.ui.theme.AuraHorizontalBrush
import com.auralive.app.ui.theme.AuraOrange
import com.auralive.app.ui.theme.AuraPink
import com.auralive.app.ui.theme.AuraPurple
import com.auralive.app.ui.theme.AuraTheme

private data class DailyFamilyTask(
    val id: String,
    val enTitle: String,
    val hiTitle: String,
    val rewardPoints: Int
)

private val FamilyDailyTasks = listOf(
    DailyFamilyTask("ft_1", "Stay in a room for 30 minutes", "रूम में 30 मिनट रहें", 50),
    DailyFamilyTask("ft_2", "Send 5 gifts", "5 गिफ्ट भेजें", 40),
    DailyFamilyTask("ft_3", "Follow 2 new friends from Discover", "डिस्कवर से 2 नए दोस्त फॉलो करें", 30),
    DailyFamilyTask("ft_4", "Send 10 messages in live room chat today", "आज लाइव रूम चैट में 10 मैसेज भेजें", 20)
)

@Composable
fun FamilyScreen(
    familyState: FamilyState?,
    onBack: () -> Unit,
    onCreateOrJoinFamily: (String) -> Unit,
    onCompleteTask: (taskId: String, points: Int) -> Unit,
    onLeaveFamily: () -> Unit
) {
    val colors = AuraTheme.colors
    val context = LocalContext.current

    var showCreateDialog by remember { mutableStateOf(false) }
    var showJoinDialog by remember { mutableStateOf(false) }
    var showLeaveConfirm by remember { mutableStateOf(false) }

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
                    text = appStr("Family", "फैमिली"),
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.textPrimary
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (familyState == null) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(96.dp)
                            .background(colors.statContainerBackground, CircleShape)
                            .border(1.5.dp, colors.cardBorder, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Groups,
                            contentDescription = null,
                            tint = AuraOrange,
                            modifier = Modifier.size(48.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(18.dp))
                    Text(
                        text = appStr("Create or Join Your Aura Family", "अपनी ऑरा फैमिली बनाएं या जुड़ें"),
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.textPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = appStr(
                            "Join a family group with friends, complete daily tasks, and earn points!",
                            "दोस्तों के साथ एक फैमिली ग्रुप में जुड़ें, रोज़ के टास्क पूरे करें और पॉइंट्स कमाएं!"
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(26.dp))
                    AuraGradientButton(
                        text = appStr("Create Family", "फैमिली बनाएं"),
                        onClick = { showCreateDialog = true },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = colors.onGradient
                            )
                        }
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    AuraGlassButton(
                        text = appStr("Join Family", "फैमिली जॉइन करें"),
                        onClick = { showJoinDialog = true },
                        borderColor = colors.accentPurple.copy(alpha = 0.55f),
                        contentColor = colors.textPrimary,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.GroupAdd,
                                contentDescription = null,
                                tint = colors.accentPurple
                            )
                        }
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Family Hero Card
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = Color.Transparent
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(listOf(AuraPurple, AuraPink, AuraOrange))
                                )
                                .padding(18.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = familyState.name,
                                    color = colors.onGradient,
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "${familyState.members.size} Members • ${familyState.points} Family Points",
                                    color = colors.onGradient.copy(alpha = 0.9f),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .background(colors.onGradient.copy(alpha = 0.22f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = null,
                                    tint = colors.onGradient,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    }

                    // Members Card
                    GlassCard(cornerRadius = 20.dp, contentPadding = PaddingValues(16.dp)) {
                        Text(
                            text = "Family Members (${familyState.members.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            familyState.members.forEach { member ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    GradientRingAvatar(
                                        name = member.name,
                                        avatarIndex = member.avatarIndex,
                                        size = 44.dp
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = member.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = colors.textPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "UID: ${member.uid}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colors.textSecondary
                                        )
                                    }
                                    AuraTagPill(
                                        text = member.roleLabel,
                                        accentColor = if (member.roleLabel == "Leader") AuraOrange else colors.accentPurple
                                    )
                                }
                            }
                        }
                    }

                    // Daily Tasks Card
                    GlassCard(cornerRadius = 20.dp, contentPadding = PaddingValues(16.dp)) {
                        Text(
                            text = appStr("Daily Tasks", "दैनिक टास्क"),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            FamilyDailyTasks.forEach { task ->
                                val isDone = familyState.completedTaskIds.contains(task.id)
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    color = colors.statContainerBackground,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isDone) colors.accentPink else colors.cardBorder
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = appStr(task.enTitle, task.hiTitle),
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = colors.textPrimary,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = "+${task.rewardPoints} Points",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = colors.accentPink
                                            )
                                        }
                                        if (isDone) {
                                            Icon(
                                                imageVector = Icons.Rounded.CheckCircle,
                                                contentDescription = appStr("Task Completed", "टास्क पूरा हुआ"),
                                                tint = Color(0xFF22C55E),
                                                modifier = Modifier.size(26.dp)
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(50))
                                                    .background(AuraHorizontalBrush)
                                                    .clickable {
                                                        onCompleteTask(task.id, task.rewardPoints)
                                                        Toast
                                                            .makeText(
                                                                context,
                                                                runtimeStr(
                                                                    "+${task.rewardPoints} Points earned!",
                                                                    "+${task.rewardPoints} पॉइंट्स मिले!"
                                                                ),
                                                                Toast.LENGTH_SHORT
                                                            )
                                                            .show()
                                                    }
                                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                                            ) {
                                                Text(
                                                    text = appStr("Complete", "पूरा करें"),
                                                    color = colors.onGradient,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    AuraGlassButton(
                        text = appStr("Leave Family", "फैमिली छोड़ें"),
                        onClick = { showLeaveConfirm = true },
                        borderColor = colors.error.copy(alpha = 0.6f),
                        contentColor = colors.error
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                }
            }
        }
    }

    if (showCreateDialog) {
        var newName by remember { mutableStateOf("") }
        var nameError by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = colors.surface,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = { Text(appStr("Create Family", "फैमिली बनाएं"), fontWeight = FontWeight.Bold) },
            text = {
                AuraInputField(
                    value = newName,
                    onValueChange = {
                        newName = it
                        nameError = null
                    },
                    label = appStr("Family Name", "फैमिली का नाम"),
                    placeholder = appStr("e.g. Aura Legends", "जैसे: ऑरा लेजेंड्स"),
                    isError = nameError != null,
                    errorText = nameError
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newName.trim().length < 2) {
                            nameError = runtimeStr(
                                "Enter at least 2 characters",
                                "कम से कम 2 अक्षरों का नाम डालें"
                            )
                        } else {
                            onCreateOrJoinFamily(newName.trim())
                            showCreateDialog = false
                        }
                    }
                ) {
                    Text(
                        appStr("Create", "बनाएं"),
                        color = colors.accentPink,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text(appStr("Cancel", "रद्द करें"), color = colors.textSecondary)
                }
            }
        )
    }

    if (showJoinDialog) {
        var joinName by remember { mutableStateOf("") }
        var joinError by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showJoinDialog = false },
            containerColor = colors.surface,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = { Text(appStr("Join Family", "फैमिली जॉइन करें"), fontWeight = FontWeight.Bold) },
            text = {
                AuraInputField(
                    value = joinName,
                    onValueChange = {
                        joinName = it
                        joinError = null
                    },
                    label = appStr("Family Name / ID", "फैमिली नाम / ID"),
                    placeholder = appStr("Enter family name or code", "फैमिली का नाम या कोड डालें"),
                    isError = joinError != null,
                    errorText = joinError
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (joinName.trim().length < 2) {
                            joinError = runtimeStr(
                                "Enter at least 2 characters",
                                "कम से कम 2 अक्षरों का नाम डालें"
                            )
                        } else {
                            onCreateOrJoinFamily(joinName.trim())
                            showJoinDialog = false
                            Toast
                                .makeText(
                                    context,
                                    runtimeStr(
                                        "Joined ${joinName.trim()}!",
                                        "${joinName.trim()} से जुड़ गए!"
                                    ),
                                    Toast.LENGTH_SHORT
                                )
                                .show()
                        }
                    }
                ) {
                    Text(appStr("Join", "जॉइन करें"), color = colors.accentPink, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showJoinDialog = false }) {
                    Text(appStr("Cancel", "रद्द करें"), color = colors.textSecondary)
                }
            }
        )
    }

    if (showLeaveConfirm) {
        AlertDialog(
            onDismissRequest = { showLeaveConfirm = false },
            containerColor = colors.surface,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = { Text(appStr("Leave Family?", "फैमिली छोड़ें?"), fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    appStr(
                        "Are you sure you want to leave this family?",
                        "क्या आप पक्का यह फैमिली छोड़ना चाहते हैं?"
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLeaveConfirm = false
                        onLeaveFamily()
                    }
                ) {
                    Text(
                        appStr("Yes, Leave", "हां, छोड़ें"),
                        color = colors.error,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showLeaveConfirm = false }) {
                    Text(appStr("Cancel", "रद्द करें"), color = colors.textSecondary)
                }
            }
        )
    }
}
