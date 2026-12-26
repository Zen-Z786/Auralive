package com.auralive.app.ui.components

import android.util.Log
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.auralive.app.room.RoomController
import com.auralive.app.room.RoomEntryEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private const val TAG = "RoomEntryPlayer"

/**
 * Full-screen entry playback over seats, wallpaper and chat.
 * MP4 plays with audio through RoomVideoWallpaperBackdrop; SVGA/SVG plays through SvgaFrameView.
 * The name plate is overlaid ON TOP of the media.
 */
@Composable
fun RoomEntryFullscreenOverlay(
    event: RoomEntryEvent,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var finished by remember(event.id) { mutableStateOf(false) }
    var playbackError by remember(event.id) { mutableStateOf<String?>(null) }

    fun finishOnce() {
        if (!finished) {
            finished = true
            onFinished()
        }
    }

    DisposableEffect(event.id) {
        onDispose {
            // Leaving RoomScreen (minimize / RoomEdit / Settings) counts the entry as consumed.
            finishOnce()
        }
    }

    val entryUrl = event.entryUrl?.trim().orEmpty()
    val resolvedMediaType = RoomController.normalizeEntryMediaType(entryUrl, event.entryMediaType)
    val isMp4 = resolvedMediaType == "mp4"

    LaunchedEffect(event.id) {
        Log.d(
            TAG,
            "Entry started: event=${event.id}, user=${event.userName}, " +
                "url=$entryUrl, rawType=${event.entryMediaType}, normalizedType=$resolvedMediaType, isMp4=$isMp4"
        )
        // Fallback safety timeout if media never completes (MP4 longer than SVGA).
        delay(
            when {
                entryUrl.isBlank() -> 6000L
                isMp4 -> 14000L
                else -> 7500L
            }
        )
        Log.w(TAG, "Entry safety timeout reached: $entryUrl")
        finishOnce()
    }

    LaunchedEffect(event.id, playbackError) {
        if (playbackError != null) {
            // Keep EntryNamePlate visible briefly even when video/SVGA failed, then dismiss cleanly.
            delay(2600L)
            finishOnce()
        }
    }

    val screenWidthPx = with(LocalDensity.current) {
        LocalConfiguration.current.screenWidthDp.dp.toPx()
    }.coerceAtLeast(1080f)
    val namePlateOffsetX = remember(event.id) { Animatable(screenWidthPx) }
    var showNamePlate by remember(event.id) { mutableStateOf(true) }

    LaunchedEffect(event.id) {
        showNamePlate = true
        namePlateOffsetX.snapTo(screenWidthPx)
        namePlateOffsetX.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing)
        )
        delay(5000L)
        namePlateOffsetX.animateTo(
            targetValue = -screenWidthPx,
            animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing)
        )
        showNamePlate = false
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.22f)),
        contentAlignment = Alignment.Center
    ) {
        if (entryUrl.isNotBlank()) {
            key(event.id) {
                if (isMp4) {
                    var localEntryPath by remember(event.id, entryUrl) { mutableStateOf<String?>(null) }
                    LaunchedEffect(event.id, entryUrl) {
                        playbackError = null
                        val resolved = withContext(Dispatchers.IO) {
                            RoomEntryVideoPrefetcher.cachedPath(context, entryUrl)
                                ?: RoomEntryVideoPrefetcher.downloadNow(context, entryUrl)
                        }
                        localEntryPath = resolved
                        Log.d(TAG, "Entry MP4 local source: event=${event.id}, path=$resolved")
                        if (resolved == null) {
                            playbackError = "Entry video download failed (check R2 access)"
                            Log.e(TAG, "Entry MP4 failed to download (localEntryPath is null): event=${event.id}, url=$entryUrl")
                        }
                    }
                    val videoSource = localEntryPath
                    if (videoSource != null) {
                        // Same player as video wallpaper, with audio enabled & non-looping for entry.
                        com.auralive.app.ui.screens.RoomVideoWallpaperBackdrop(
                            videoUrl = videoSource,
                            withAudio = true,
                            onFinished = {
                                Log.d(TAG, "Entry playback completed: $entryUrl")
                                finishOnce()
                            },
                            onError = { reason ->
                                playbackError = reason
                                Log.e(TAG, "Entry MP4 playback error: $reason (url=$entryUrl)")
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                } else {
                    SvgaFrameView(
                        svgaSource = entryUrl,
                        loops = 1,
                        onFinished = { finishOnce() },
                        onError = { failed ->
                            playbackError = "SVGA load failed: $failed"
                            Log.e(TAG, "Entry SVGA failed: $failed")
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        } else {
            Log.d(TAG, "Entry event has no media URL (showing EntryNamePlate only): eventId=${event.id}")
        }

        if (showNamePlate) {
            EntryNamePlate(
                event = event,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 16.dp)
                    .graphicsLayer { translationX = namePlateOffsetX.value }
                    .zIndex(5f)
            )
        }

        if (playbackError != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 120.dp)
                    .zIndex(6f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xCC7F1D1D))
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Text(
                    text = "Entry video error: ${playbackError.orEmpty()}",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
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
