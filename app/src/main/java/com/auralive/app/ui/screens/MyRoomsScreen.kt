package com.auralive.app.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.MeetingRoom
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.auralive.app.data.LiveRoom
import com.auralive.app.data.appStr
import com.auralive.app.ui.components.AuraBackground
import com.auralive.app.ui.components.AuraGradientButton
import com.auralive.app.ui.components.GlassCard
import com.auralive.app.ui.theme.AuraHorizontalBrush
import com.auralive.app.ui.theme.AuraTheme

@Composable
fun MyRoomsScreen(
    myRoom: LiveRoom?,
    joinedRooms: List<LiveRoom>,
    onBack: () -> Unit,
    onCreateRoom: () -> Unit,
    onOpenRoom: (LiveRoom) -> Unit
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
                        contentDescription = appStr("Back", "वापस"),
                        tint = colors.textPrimary
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = appStr("My Room", "मेरा रूम"),
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                // 1st Room: User's own created room
                item(key = "section_my_created_room") {
                    Text(
                        text = appStr("My Created Room", "मेरा बनाया हुआ रूम"),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.accentPink,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (myRoom != null) {
                    item(key = "my_room_${myRoom.id}") {
                        MyRoomEntryCard(
                            room = myRoom,
                            badgeLabel = appStr("Host", "होस्ट"),
                            onClick = { onOpenRoom(myRoom) }
                        )
                    }
                } else {
                    item(key = "no_my_room") {
                        GlassCard(cornerRadius = 20.dp, contentPadding = PaddingValues(18.dp)) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MeetingRoom,
                                    contentDescription = null,
                                    tint = colors.accentPink,
                                    modifier = Modifier.size(36.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = appStr("You haven't created a room yet", "आपने अभी तक कोई रूम नहीं बनाया है"),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textSecondary
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                AuraGradientButton(
                                    text = appStr("Create Room", "रूम बनाएं"),
                                    onClick = onCreateRoom,
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = null,
                                            tint = colors.onGradient,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                )
                            }
                        }
                    }
                }

                // Joined Rooms Section
                item(key = "section_joined_rooms") {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = appStr("Joined Rooms (${joinedRooms.size})", "जुड़े हुए रूम्स (${joinedRooms.size})"),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.accentPink,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (joinedRooms.isEmpty()) {
                    item(key = "no_joined_rooms") {
                        GlassCard(cornerRadius = 18.dp, contentPadding = PaddingValues(18.dp)) {
                            Text(
                                text = appStr(
                                    "You haven't joined any other rooms yet. Tap Join inside any room to keep it here!",
                                    "आप अभी किसी और रूम से नहीं जुड़े हैं। किसी रूम के अंदर Join दबाएं ताकि वह यहां दिखे!"
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary
                            )
                        }
                    }
                } else {
                    items(joinedRooms, key = { "joined_${it.id}" }) { room ->
                        MyRoomEntryCard(
                            room = room,
                            badgeLabel = appStr("Joined", "जॉइन किया"),
                            onClick = { onOpenRoom(room) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MyRoomEntryCard(
    room: LiveRoom,
    badgeLabel: String,
    onClick: () -> Unit
) {
    val colors = AuraTheme.colors
    GlassCard(
        modifier = Modifier.clickable(onClick = onClick),
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RoomCirclePhoto(
                photoPath = room.photoPath,
                gradientIndex = room.gradientIndex,
                emoji = room.emoji,
                size = 56.dp
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = room.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Box(
                        modifier = Modifier
                            .background(
                                if (room.isLive) colors.error else colors.statContainerBackground,
                                RoundedCornerShape(50)
                            )
                            .border(
                                width = if (room.isLive) 0.dp else 1.dp,
                                color = if (room.isLive) Color.Transparent else colors.cardBorder,
                                shape = RoundedCornerShape(50)
                            )
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = if (room.isLive) "LIVE" else appStr("OFF", "बंद"),
                            color = if (room.isLive) colors.onGradient else colors.textSecondary,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(3.dp))

                Text(
                    text = "${room.hostName} • Room ID: ${room.uid}",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.Transparent
                    ) {
                        Text(
                            text = badgeLabel,
                            color = colors.onGradient,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .background(AuraHorizontalBrush, RoundedCornerShape(50))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Headphones,
                            contentDescription = null,
                            tint = colors.accentPink,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = if (room.isLive) room.listenerCount else "0",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = colors.textMuted
            )
        }
    }
}
