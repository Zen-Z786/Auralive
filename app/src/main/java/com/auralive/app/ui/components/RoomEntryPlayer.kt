package com.auralive.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.auralive.app.room.RoomEntryEvent
import kotlinx.coroutines.delay

/**
 * Full-screen entry effect for a user who just entered the room.
 * Plays SVGA or MP4 exactly once, with the user's name plate overlaid on top
 * (VIP patti behind the plate when equipped).
 */
@Composable
fun RoomEntryFullscreenOverlay(
    event: RoomEntryEvent,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    var finished by remember(event.id) { mutableStateOf(false) }
    fun finishOnce() {
        if (!finished) {
            finished = true
            onFinished()
        }
    }

    val entryUrl = event.entryUrl?.trim().orEmpty()
    val isVideo = event.entryMediaType.equals("mp4", ignoreCase = true) ||
        entryUrl.endsWith(".mp4", ignoreCase = true) ||
        entryUrl.endsWith(".webm", ignoreCase = true)
    LaunchedEffect(event.id) {
        // Safety timeout: a broken media file must never block the entry queue.
        // Name plate + video run for at least ~4.5s even if the media fails to load.
        delay(if (entryUrl.isBlank()) 3000L else 9000L)
        finishOnce()
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        // Entry video/SVGA is played separately over the seat/room stage area,
        // not used as the background of the name plate.
        if (entryUrl.isNotBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 148.dp)
                    .zIndex(2f),
                contentAlignment = Alignment.Center
            ) {
                if (isVideo) {
                    Mp4GiftTexturePlayer(
                        mp4Source = entryUrl,
                        fallbackEmoji = "✨",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(320.dp),
                        onFinished = { finishOnce() }
                    )
                } else {
                    SvgaFrameView(
                        svgaSource = entryUrl,
                        loops = 1,
                        onFinished = { finishOnce() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(320.dp)
                    )
                }
            }
        }

        EntryNamePlate(
            event = event,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 84.dp)
                .zIndex(3f)
        )
    }
}

@Composable
private fun EntryNamePlate(
    event: RoomEntryEvent,
    modifier: Modifier = Modifier
) {
    val pattiUrl = event.giftPattiUrl?.trim().orEmpty()
    Box(
        modifier = modifier
            .widthIn(max = 320.dp)
            .height(54.dp),
        contentAlignment = Alignment.Center
    ) {
        if (pattiUrl.isNotBlank()) {
            if (pattiUrl.endsWith(".svga", ignoreCase = true)) {
                SvgaFrameView(
                    svgaSource = pattiUrl,
                    loops = 0,
                    modifier = Modifier.matchParentSize()
                )
            } else {
                AsyncImage(
                    model = pattiUrl,
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier.matchParentSize()
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xCC9333EA), Color(0xCCEC4899), Color(0xCCF59E0B))
                        )
                    )
            )
        }

        Row(
            modifier = Modifier.padding(horizontal = 30.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AvatarWithFrame(
                name = event.userName,
                avatarIndex = event.avatarIndex,
                svgaSource = null,
                size = 34.dp,
                avatarUrl = event.avatarUrl,
                photoScale = 0.9f
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = event.userName,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "UID ${event.numericUid} • Lv.${event.level}",
                    color = Color.White.copy(alpha = 0.88f),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }
    }
}
