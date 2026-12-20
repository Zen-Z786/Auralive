package com.auralive.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicNone
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.auralive.app.data.LiveRoom
import com.auralive.app.ui.components.AuraBackground
import com.auralive.app.ui.components.AuraGlassButton
import com.auralive.app.ui.components.AuraGradientButton
import com.auralive.app.ui.components.AuraTagPill
import com.auralive.app.ui.components.GlassCard
import com.auralive.app.ui.components.GradientRingAvatar
import com.auralive.app.ui.theme.AuraHorizontalBrush
import com.auralive.app.ui.theme.AuraPrimaryBrush
import com.auralive.app.ui.theme.AuraTheme

@Composable
fun RoomScreen(
    room: LiveRoom,
    onBack: () -> Unit
) {
    val colors = AuraTheme.colors
    val context = LocalContext.current

    fun showVoiceToast() {
        Toast.makeText(context, "Voice jald aa raha hai", Toast.LENGTH_SHORT).show()
    }

    AuraBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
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
                        contentDescription = "Back to Home",
                        tint = colors.textPrimary
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .background(colors.error, RoundedCornerShape(50))
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .background(colors.onGradient, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "LIVE",
                            color = colors.onGradient,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = colors.cardBackground,
                        border = BorderStroke(1.dp, colors.cardBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Headphones,
                                contentDescription = null,
                                tint = colors.accentPink,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = room.listenerCount,
                                color = colors.textPrimary,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(16.dp))

                // Room Title + Category
                Text(
                    text = room.emoji,
                    fontSize = 40.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = room.name,
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                AuraTagPill(text = room.category, accentColor = colors.accentPurple)

                Spacer(modifier = Modifier.height(18.dp))

                // Host Card
                GlassCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GradientRingAvatar(
                            name = room.hostName,
                            avatarIndex = room.hostAvatarIndex,
                            size = 64.dp
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "HOST",
                                    color = colors.onGradient,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier
                                        .background(AuraHorizontalBrush, RoundedCornerShape(50))
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = room.hostName,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "@${room.hostUsername}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.accentPink
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 8 Mic Seats in Circular Rings (2 rows of 4)
                GlassCard {
                    Text(
                        text = "Live Mic Seats (8)",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Kisi bhi mic seat par tap karein",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    val seats = listOf(
                        MicSeatData(1, room.hostName.split(" ").firstOrNull() ?: "Host", isHost = true, occupied = true),
                        MicSeatData(2, "Seat 2", isHost = false, occupied = false),
                        MicSeatData(3, "Seat 3", isHost = false, occupied = false),
                        MicSeatData(4, "Seat 4", isHost = false, occupied = false),
                        MicSeatData(5, "Seat 5", isHost = false, occupied = false),
                        MicSeatData(6, "Seat 6", isHost = false, occupied = false),
                        MicSeatData(7, "Seat 7", isHost = false, occupied = false),
                        MicSeatData(8, "Seat 8", isHost = false, occupied = false)
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            seats.take(4).forEach { seat ->
                                MicSeatCircle(
                                    seat = seat,
                                    hostName = room.hostName,
                                    hostAvatarIndex = room.hostAvatarIndex,
                                    onClick = { showVoiceToast() }
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            seats.drop(4).forEach { seat ->
                                MicSeatCircle(
                                    seat = seat,
                                    hostName = room.hostName,
                                    hostAvatarIndex = room.hostAvatarIndex,
                                    onClick = { showVoiceToast() }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }

            // Bottom Actions
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AuraGradientButton(
                    text = "Mic Join Karo",
                    onClick = { showVoiceToast() },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = null,
                            tint = colors.onGradient,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                )
                AuraGlassButton(
                    text = "Room Chhodo",
                    onClick = onBack,
                    borderColor = colors.cardBorder,
                    contentColor = colors.textPrimary
                )
            }
        }
    }
}

private data class MicSeatData(
    val number: Int,
    val label: String,
    val isHost: Boolean,
    val occupied: Boolean
)

@Composable
private fun MicSeatCircle(
    seat: MicSeatData,
    hostName: String,
    hostAvatarIndex: Int,
    onClick: () -> Unit
) {
    val colors = AuraTheme.colors

    Column(
        modifier = Modifier
            .width(68.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (seat.isHost) {
            Box(contentAlignment = Alignment.BottomEnd) {
                GradientRingAvatar(
                    name = hostName,
                    avatarIndex = hostAvatarIndex,
                    size = 56.dp
                )
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .background(AuraPrimaryBrush, CircleShape)
                        .border(1.5.dp, colors.background, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Mic,
                        contentDescription = null,
                        tint = colors.onGradient,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(colors.statContainerBackground)
                    .border(
                        width = 1.5.dp,
                        brush = AuraPrimaryBrush,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.MicNone,
                    contentDescription = seat.label,
                    tint = colors.accentPink,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = seat.label,
            style = MaterialTheme.typography.labelMedium,
            color = if (seat.isHost) colors.accentPink else colors.textSecondary,
            fontWeight = if (seat.isHost) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}
