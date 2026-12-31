package com.auralive.app.ui.components

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.auralive.app.room.RoomController
import com.auralive.app.room.RoomEntryEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private const val TAG = "RoomEntryPlayer"

/**
 * Full-screen entry playback over seats, wallpaper and chat.
 * MP4 plays with audio through RoomVideoWallpaperBackdrop; SVGA/SVG plays through SvgaFrameView.
 * The sliding "enters in this room" RoomEntryBanner is overlaid on top in RoomScreen at higher zIndex.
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
        if (entryUrl.isBlank()) {
            finishOnce()
            return@LaunchedEffect
        }
        Log.d(
            TAG,
            "Entry started: event=${event.id}, user=${event.userName}, " +
                "url=$entryUrl, rawType=${event.entryMediaType}, normalizedType=$resolvedMediaType, isMp4=$isMp4"
        )
        // Fallback safety timeout if media never completes (MP4 longer than SVGA).
        delay(if (isMp4) 14000L else 7500L)
        Log.w(TAG, "Entry safety timeout reached: $entryUrl")
        finishOnce()
    }

    LaunchedEffect(event.id, playbackError) {
        if (playbackError != null) {
            delay(1800L)
            finishOnce()
        }
    }

    if (entryUrl.isBlank()) return

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent),
        contentAlignment = Alignment.Center
    ) {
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
                    // Transparent alpha-mask GL player (automatically handles side-by-side masks & normal MP4s).
                    AlphaMaskMp4Player(
                        mp4Source = videoSource,
                        withAudio = true,
                        isLooping = false,
                        scaleMode = AlphaVideoScaleMode.FIT,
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
