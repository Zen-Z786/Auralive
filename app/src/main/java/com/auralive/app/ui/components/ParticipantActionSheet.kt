package com.auralive.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.EventSeat
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.auralive.app.data.ProfileStoreData
import com.auralive.app.data.appStr
import com.auralive.app.room.RoomController
import com.auralive.app.room.RoomParticipant
import com.auralive.app.room.RoomRole
import com.auralive.app.room.RoomSeat
import com.auralive.app.ui.theme.AuraHorizontalBrush
import com.auralive.app.ui.theme.AuraTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ParticipantActionSheet(
    participant: RoomParticipant,
    myRole: RoomRole,
    isSeated: Boolean,
    availableEmptySeats: List<RoomSeat>,
    onDismiss: () -> Unit,
    onViewProfile: () -> Unit,
    onSendMessage: () -> Unit,
    onMentionUser: () -> Unit = {},
    onRemoveFromSeat: () -> Unit,
    onAssignToSeat: (Int) -> Unit,
    onToggleMute: () -> Unit,
    onToggleAdmin: () -> Unit,
    onKickOut: () -> Unit,
    onBlockUser: () -> Unit,
    onReportUser: (type: String, reason: String) -> Unit = { _, _ -> }
) {
    val colors = AuraTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isSelf = participant.userId == RoomController.LOCAL_USER_ID
    val canModerate = !isSelf && when (myRole) {
        RoomRole.OWNER -> participant.role != RoomRole.OWNER
        RoomRole.ADMIN -> participant.role == RoomRole.MEMBER
        RoomRole.MEMBER -> false
    }
    val isOwner = myRole == RoomRole.OWNER && !isSelf && participant.role != RoomRole.OWNER

    var confirmAction by remember { mutableStateOf<String?>(null) }
    var showReportDialog by remember { mutableStateOf(false) }
    var reportType by remember { mutableStateOf("user_report") }
    var reportReason by remember { mutableStateOf("") }

    val sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    val catalogRev = ProfileStoreData.catalogRevision
    val shouldShowProfileCard = participant.vipLevel > 0 && if (isSelf) {
        !participant.cardSkinId.isNullOrBlank()
    } else {
        participant.cardSkinId != "" && (!participant.cardSkinId.isNullOrBlank() || participant.cardSkinId == null)
    }
    val cardSkinAsset = remember(participant.vipLevel, catalogRev, shouldShowProfileCard) {
        if (shouldShowProfileCard) ProfileStoreData.vipProfileCardAssetFor(participant.vipLevel) else null
    }
    val frameUrl = remember(participant.frameId, catalogRev) {
        ProfileStoreData.frameAssetForId(participant.frameId)
    }
    val cardTextPrimary = if (cardSkinAsset != null) Color.White else colors.textPrimary
    val cardUidColor = if (cardSkinAsset != null) Color(0xFFFDE68A) else colors.accentPink

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = null,
        containerColor = if (cardSkinAsset != null) Color.Transparent else colors.surface,
        contentColor = colors.textPrimary,
        scrimColor = Color.Black.copy(alpha = if (cardSkinAsset != null) 0.35f else 0.5f),
        shape = if (cardSkinAsset != null) androidx.compose.ui.graphics.RectangleShape else sheetShape
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (cardSkinAsset == null) {
                        Modifier.clip(sheetShape)
                    } else {
                        Modifier.heightIn(min = 540.dp)
                    }
                )
                .clipToBounds()
        ) {
            if (cardSkinAsset != null) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .padding(top = 84.dp)
                        .background(
                            androidx.compose.ui.graphics.Brush.verticalGradient(
                                listOf(
                                    Color.Transparent,
                                    Color(0xEE0B1020),
                                    Color(0xFF070B14)
                                )
                            )
                        )
                )
                VipAssetVisualLayer(
                    asset = cardSkinAsset,
                    scaleMode = AlphaVideoScaleMode.FILL_WIDTH_TOP,
                    scrimAlpha = 0f,
                    modifier = Modifier.matchParentSize()
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = if (cardSkinAsset != null) 26.dp else 22.dp)
                    .padding(
                        top = if (cardSkinAsset != null) 128.dp else 12.dp,
                        bottom = 24.dp
                    ),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (cardSkinAsset == null) {
                    Box(
                        modifier = Modifier
                            .width(36.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(cardTextPrimary.copy(alpha = 0.38f))
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        if (!frameUrl.isNullOrBlank()) {
                            AvatarWithFrame(
                                name = participant.name,
                                avatarIndex = participant.avatarIndex,
                                svgaSource = frameUrl,
                                size = if (cardSkinAsset != null) 92.dp else 84.dp,
                                avatarUrl = participant.avatarUrl,
                                modifier = Modifier.align(Alignment.Center)
                            )
                        } else {
                            GradientRingAvatar(
                                name = participant.name,
                                avatarIndex = participant.avatarIndex,
                                size = 78.dp,
                                avatarUrl = participant.avatarUrl,
                                modifier = Modifier.align(Alignment.Center)
                            )
                        }

                        if (!isSelf) {
                            Surface(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .clip(RoundedCornerShape(50))
                                    .clickable {
                                        onDismiss()
                                        onMentionUser()
                                    },
                                shape = RoundedCornerShape(50),
                                color = if (cardSkinAsset != null) Color.Black.copy(alpha = 0.45f) else colors.accentPink.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, colors.accentPink.copy(alpha = 0.65f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "@",
                                        color = colors.accentPink,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = "Mention",
                                        color = cardTextPrimary,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = participant.name,
                            style = MaterialTheme.typography.titleLarge.merge(
                                androidx.compose.ui.text.TextStyle(
                                    shadow = if (cardSkinAsset != null) {
                                        androidx.compose.ui.graphics.Shadow(
                                            color = Color.Black.copy(alpha = 0.85f),
                                            offset = androidx.compose.ui.geometry.Offset(0f, 2f),
                                            blurRadius = 8f
                                        )
                                    } else null
                                )
                            ),
                            color = cardTextPrimary
                        )
                        if (participant.vipLevel > 0) {
                            VipNameplateBadge(vipLevel = participant.vipLevel, compact = true)
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        WealthLevelIconBadge(
                            level = participant.wealthLevel,
                            compact = true
                        )
                        Text(
                            text = "UID: ${participant.uid}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = cardUidColor
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    AuraTagPill(
                        text = participant.role.label,
                        accentColor = if (participant.role == RoomRole.OWNER) colors.accentOrange else colors.accentPurple
                    )
                }

            Spacer(modifier = Modifier.height(if (cardSkinAsset != null) 12.dp else 18.dp))

            if (isSelf) {
                if (isSeated) {
                    AuraGradientButton(
                        text = if (participant.isMicOn) {
                            appStr("Mute My Mic", "अपना माइक बंद करें")
                        } else {
                            appStr("Unmute My Mic", "अपना माइक चालू करें")
                        },
                        onClick = {
                            onToggleMute()
                            onDismiss()
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = if (participant.isMicOn) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                                contentDescription = null,
                                tint = colors.onGradient,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    AuraGlassButton(
                        text = appStr("Leave Seat (Audience)", "सीट छोड़ें (दर्शक)"),
                        onClick = {
                            onRemoveFromSeat()
                            onDismiss()
                        },
                        borderColor = colors.accentOrange.copy(alpha = 0.55f),
                        contentColor = cardTextPrimary,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.EventSeat,
                                contentDescription = null,
                                tint = colors.accentOrange,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
                AuraGlassButton(
                    text = appStr("View My Profile", "मेरी प्रोफ़ाइल देखें"),
                    onClick = {
                        onDismiss()
                        onViewProfile()
                    },
                    borderColor = colors.cardBorder,
                    contentColor = cardTextPrimary
                )
            } else {
                // Profile & Message buttons (Available to everyone)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AuraGlassButton(
                        text = appStr("View Profile", "प्रोफ़ाइल देखें"),
                        onClick = {
                            onDismiss()
                            onViewProfile()
                        },
                        modifier = Modifier.weight(1f),
                        borderColor = colors.cardBorder,
                        contentColor = cardTextPrimary,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = null,
                                tint = colors.accentPurple,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    )
                    AuraGradientButton(
                        text = appStr("Message", "मैसेज"),
                        onClick = {
                            onDismiss()
                            onSendMessage()
                        },
                        modifier = Modifier.weight(1f),
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.ChatBubbleOutline,
                                contentDescription = null,
                                tint = colors.onGradient,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    )
                }

                if (canModerate) {
                    Spacer(modifier = Modifier.height(14.dp))

                    if (isSeated) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AuraGlassButton(
                                text = appStr("Remove from Seat", "सीट से हटाएं"),
                                onClick = {
                                    onRemoveFromSeat()
                                    onDismiss()
                                },
                                modifier = Modifier.weight(1f),
                                borderColor = colors.cardBorder,
                                contentColor = cardTextPrimary,
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.EventSeat,
                                        contentDescription = null,
                                        tint = colors.accentOrange,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            )
                            AuraGlassButton(
                                text = if (participant.isMicOn && !participant.isMutedByMod) {
                                    appStr("Mute Mic", "माइक बंद करें")
                                } else {
                                    appStr("Unmute", "अनम्यूट करें")
                                },
                                onClick = {
                                    onToggleMute()
                                    onDismiss()
                                },
                                modifier = Modifier.weight(1f),
                                borderColor = colors.cardBorder,
                                contentColor = cardTextPrimary,
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (participant.isMicOn) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                                        contentDescription = null,
                                        tint = colors.accentPink,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            )
                        }
                    } else if (availableEmptySeats.isNotEmpty()) {
                        val nextSeat = availableEmptySeats.first()
                        AuraGlassButton(
                            text = appStr(
                                "Assign to Seat ${nextSeat.seatNumber}",
                                "सीट ${nextSeat.seatNumber} पर बैठाएं"
                            ),
                            onClick = {
                                onAssignToSeat(nextSeat.seatNumber)
                                onDismiss()
                            },
                            borderColor = colors.accentPurple.copy(alpha = 0.5f),
                            contentColor = cardTextPrimary,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.EventSeat,
                                    contentDescription = null,
                                    tint = colors.accentPurple,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        )
                    }

                    if (isOwner) {
                        Spacer(modifier = Modifier.height(10.dp))
                        val isAdmin = participant.role == RoomRole.ADMIN
                        AuraGlassButton(
                            text = if (isAdmin) {
                                appStr("Remove Admin", "एडमिन हटाएं")
                            } else {
                                appStr("Make Admin", "एडमिन बनाएं")
                            },
                            onClick = {
                                onToggleAdmin()
                                onDismiss()
                            },
                            borderColor = colors.accentPurple.copy(alpha = 0.6f),
                            contentColor = cardTextPrimary,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.AdminPanelSettings,
                                    contentDescription = null,
                                    tint = colors.accentPurple,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AuraGlassButton(
                            text = appStr("Kick Out", "बाहर निकालें"),
                            onClick = { confirmAction = "kick" },
                            modifier = Modifier.weight(1f),
                            borderColor = colors.accentOrange.copy(alpha = 0.6f),
                            contentColor = colors.accentOrange,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Logout,
                                    contentDescription = null,
                                    tint = colors.accentOrange,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        )
                        AuraGlassButton(
                            text = appStr("Block", "ब्लॉक करें"),
                            onClick = { confirmAction = "block" },
                            modifier = Modifier.weight(1f),
                            borderColor = colors.error.copy(alpha = 0.65f),
                            contentColor = colors.error,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Block,
                                    contentDescription = null,
                                    tint = colors.error,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        )
                    }
                }

                if (!isSelf) {
                    Spacer(modifier = Modifier.height(10.dp))
                    AuraGlassButton(
                        text = appStr("Report User", "यूज़र की रिपोर्ट करें"),
                        onClick = { showReportDialog = true },
                        borderColor = colors.error.copy(alpha = 0.45f),
                        contentColor = colors.error,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Flag,
                                contentDescription = null,
                                tint = colors.error,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    )
                }
            }
            }
        }
    }

    if (showReportDialog) {
        val types = listOf(
            "user_report" to appStr("User", "यूज़र"),
            "chat_abuse" to appStr("Abuse", "गाली/दुर्व्यवहार"),
            "fake_fraud" to appStr("Fraud", "धोखाधड़ी"),
            "other" to appStr("Other", "अन्य")
        )
        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            containerColor = colors.surface,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = {
                Text(
                    text = appStr("Report ${participant.name}", "${participant.name} की रिपोर्ट करें"),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        types.take(2).forEach { (key, label) ->
                            FilterChip(
                                selected = reportType == key,
                                onClick = { reportType = key },
                                label = { Text(label, fontSize = 11.sp) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        types.drop(2).forEach { (key, label) ->
                            FilterChip(
                                selected = reportType == key,
                                onClick = { reportType = key },
                                label = { Text(label, fontSize = 11.sp) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = reportReason,
                        onValueChange = { reportReason = it },
                        label = { Text(appStr("Reason / Details", "कारण लिखें")) },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val cleanReason = reportReason.trim().ifBlank { "Reported from room" }
                        showReportDialog = false
                        reportReason = ""
                        onReportUser(reportType, cleanReason)
                        onDismiss()
                    }
                ) {
                    Text(appStr("Submit Report", "रिपोर्ट भेजें"), color = colors.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showReportDialog = false }) {
                    Text(appStr("Cancel", "रद्द करें"), color = colors.textSecondary)
                }
            }
        )
    }

    if (confirmAction != null) {
        val isBlock = confirmAction == "block"
        AlertDialog(
            onDismissRequest = { confirmAction = null },
            containerColor = colors.surface,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = {
                Text(
                    text = if (isBlock) {
                        appStr("Block User?", "यूज़र को ब्लॉक करें?")
                    } else {
                        appStr("Kick Out User?", "यूज़र को रूम से निकालें?")
                    },
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = if (isBlock) {
                        appStr(
                            "Are you sure you want to block ${participant.name}? They won't be able to enter this room again.",
                            "क्या आप पक्का ${participant.name} को ब्लॉक करना चाहते हैं? वह इस रूम में दोबारा नहीं आ पाएगा।"
                        )
                    } else {
                        appStr(
                            "Are you sure you want to kick ${participant.name} from the room? They can rejoin later.",
                            "क्या आप पक्का ${participant.name} को रूम से निकालना चाहते हैं? वह बाद में दोबारा जुड़ सकता है।"
                        )
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmAction = null
                        if (isBlock) onBlockUser() else onKickOut()
                        onDismiss()
                    }
                ) {
                    Text(
                        text = if (isBlock) {
                            appStr("Yes, Block", "हां, ब्लॉक करें")
                        } else {
                            appStr("Yes, Kick Out", "हां, निकालें")
                        },
                        color = if (isBlock) colors.error else colors.accentOrange,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmAction = null }) {
                    Text(appStr("Cancel", "रद्द करें"), color = colors.textSecondary)
                }
            }
        )
    }
}
