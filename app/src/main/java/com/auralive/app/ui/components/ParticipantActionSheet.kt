package com.auralive.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.EventSeat
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    onBlockUser: () -> Unit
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

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        contentColor = colors.textPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp)
                .padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                GradientRingAvatar(
                    name = participant.name,
                    avatarIndex = participant.avatarIndex,
                    size = 78.dp,
                    avatarUrl = participant.avatarUrl,
                    modifier = Modifier.align(Alignment.Center)
                )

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
                        color = colors.accentPink.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, colors.accentPink.copy(alpha = 0.55f))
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
                                color = colors.textPrimary,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = participant.name,
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary
            )
            Text(
                text = "UID: ${participant.uid}",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.accentPink
            )
            Spacer(modifier = Modifier.height(6.dp))
            AuraTagPill(
                text = participant.role.label,
                accentColor = if (participant.role == RoomRole.OWNER) colors.accentOrange else colors.accentPurple
            )

            Spacer(modifier = Modifier.height(18.dp))

            if (isSelf) {
                if (isSeated) {
                    AuraGradientButton(
                        text = if (participant.isMicOn) "Apna Mic Band Karo" else "Apna Mic Chalu Karo",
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
                        text = "Seat Chhodo (Audience)",
                        onClick = {
                            onRemoveFromSeat()
                            onDismiss()
                        },
                        borderColor = colors.accentOrange.copy(alpha = 0.55f),
                        contentColor = colors.textPrimary,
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
                    text = "Apni Profile Dekho",
                    onClick = {
                        onDismiss()
                        onViewProfile()
                    },
                    borderColor = colors.cardBorder,
                    contentColor = colors.textPrimary
                )
            } else {
                // Profile & Message buttons (Available to everyone)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AuraGlassButton(
                        text = "Profile Dekho",
                        onClick = {
                            onDismiss()
                            onViewProfile()
                        },
                        modifier = Modifier.weight(1f),
                        borderColor = colors.cardBorder,
                        contentColor = colors.textPrimary,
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
                        text = "Message",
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
                                text = "Seat se Uthao",
                                onClick = {
                                    onRemoveFromSeat()
                                    onDismiss()
                                },
                                modifier = Modifier.weight(1f),
                                borderColor = colors.cardBorder,
                                contentColor = colors.textPrimary,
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
                                text = if (participant.isMicOn && !participant.isMutedByMod) "Mic Band Karo" else "Unmute Karo",
                                onClick = {
                                    onToggleMute()
                                    onDismiss()
                                },
                                modifier = Modifier.weight(1f),
                                borderColor = colors.cardBorder,
                                contentColor = colors.textPrimary,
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
                            text = "Seat ${nextSeat.seatNumber} par Bithao",
                            onClick = {
                                onAssignToSeat(nextSeat.seatNumber)
                                onDismiss()
                            },
                            borderColor = colors.accentPurple.copy(alpha = 0.5f),
                            contentColor = colors.textPrimary,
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
                            text = if (isAdmin) "Admin Hatao" else "Admin Banao",
                            onClick = {
                                onToggleAdmin()
                                onDismiss()
                            },
                            borderColor = colors.accentPurple.copy(alpha = 0.6f),
                            contentColor = colors.textPrimary,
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
                            text = "Kick Out",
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
                            text = "Block Karo",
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
            }
        }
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
                    text = if (isBlock) "User Block Karein?" else "User Kick Out Karein?",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = if (isBlock) {
                        "Pakka ${participant.name} ko Block karna hai? Ye is room me dobara nahi aa payega."
                    } else {
                        "Pakka ${participant.name} ko room se Kick Out karna hai? Wo baad me dobara aa sakta hai."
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
                        text = if (isBlock) "Haan, Block Karo" else "Haan, Kick Karo",
                        color = if (isBlock) colors.error else colors.accentOrange,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmAction = null }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }
}
