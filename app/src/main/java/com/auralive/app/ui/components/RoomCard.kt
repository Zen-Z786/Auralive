package com.auralive.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.auralive.app.data.LiveRoom
import com.auralive.app.data.RoomCatalog
import com.auralive.app.data.appStr
import java.io.File
import com.auralive.app.ui.theme.AuraOrange
import com.auralive.app.ui.theme.AuraPink
import com.auralive.app.ui.theme.AuraPurple
import com.auralive.app.ui.theme.AuraTheme

@Composable
fun LiveRoomCard(
    room: LiveRoom,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    hostFrameSvgaUrl: String? = null,
    hostFrameColors: List<Color>? = null,
    hostAvatarUrl: String? = null
) {
    val colors = AuraTheme.colors
    val shape = RoundedCornerShape(20.dp)
    val coverColors = RoomCatalog.roomCardGradients[room.gradientIndex.mod(RoomCatalog.roomCardGradients.size)]

    val borderBrush = if (colors.isDark) {
        Brush.linearGradient(
            listOf(
                AuraPurple.copy(alpha = 0.48f),
                AuraPink.copy(alpha = 0.40f),
                AuraOrange.copy(alpha = 0.36f)
            )
        )
    } else {
        SolidColor(colors.cardBorder)
    }

    val shadowMod = if (colors.cardShadowElevation > 0.dp) {
        Modifier.shadow(
            elevation = 6.dp,
            shape = shape,
            ambientColor = AuraPurple.copy(alpha = 0.14f),
            spotColor = AuraPurple.copy(alpha = 0.16f)
        )
    } else {
        Modifier
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(shadowMod)
            .clip(shape)
            .border(1.dp, borderBrush, shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = colors.cardBackground
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(106.dp)
                    .background(Brush.linearGradient(coverColors))
            ) {
                val roomCoverModel = room.photoPath?.trim()?.takeIf { it.isNotBlank() }?.let { src ->
                    if (src.startsWith("http://") || src.startsWith("https://")) src else File(src)
                }
                if (roomCoverModel != null) {
                    AsyncImage(
                        model = roomCoverModel,
                        contentDescription = room.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.Black.copy(alpha = 0.28f),
                                        Color.Transparent,
                                        Color.Black.copy(alpha = 0.36f)
                                    )
                                )
                            )
                    )
                } else {
                    Text(
                        text = room.emoji,
                        fontSize = 38.sp,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .background(
                                if (room.isLive) colors.error else Color(0x9A0B0614),
                                RoundedCornerShape(50)
                            )
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .background(
                                    if (room.isLive) colors.onGradient else Color(0xFF94A3B8),
                                    CircleShape
                                )
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (room.isLive) "LIVE" else appStr("OFF", "बंद"),
                            color = colors.onGradient,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    if (!room.badge.isNullOrBlank()) {
                        val badgeBg = if (room.badge.equals("Hot", ignoreCase = true)) {
                            AuraOrange
                        } else {
                            AuraPurple
                        }
                        Text(
                            text = room.badge,
                            color = colors.onGradient,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .background(badgeBg, RoundedCornerShape(50))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }

                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .background(
                                color = Color(0x7A0B0614),
                                shape = RoundedCornerShape(50)
                            )
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Headphones,
                            contentDescription = null,
                            tint = colors.onGradient,
                            modifier = Modifier.size(11.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = if (room.isLive) room.listenerCount else "0",
                            color = colors.onGradient,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Text(
                    text = room.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AvatarWithFrame(
                        name = room.hostName,
                        avatarIndex = room.hostAvatarIndex,
                        svgaSource = hostFrameSvgaUrl,
                        size = 34.dp,
                        frameColors = hostFrameColors,
                        avatarUrl = hostAvatarUrl
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = room.hostName,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Room ID: ${room.uid}",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.accentPink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
