package com.auralive.app.ui.components

import android.graphics.SurfaceTexture
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.util.Log
import android.view.Surface
import android.view.TextureView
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.auralive.app.room.RoomEntryEvent
import kotlinx.coroutines.delay

private const val TAG = "RoomEntryPlayer"

/**
 * Full-screen entry playback. The video/SVGA plays with audio across the entire screen
 * above seats, wallpaper and chat; the name plate is overlaid ON TOP of the video.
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
    var cachedPath by remember(event.id) { mutableStateOf<String?>(null) }

    fun finishOnce() {
        if (!finished) {
            finished = true
            onFinished()
        }
    }

    val entryUrl = event.entryUrl?.trim().orEmpty()
    val isMp4 = event.entryMediaType.equals("mp4", true) ||
        entryUrl.endsWith(".mp4", true) ||
        entryUrl.endsWith(".webm", true) ||
        entryUrl.endsWith(".m4v", true)

    LaunchedEffect(event.id, entryUrl) {
        if (entryUrl.isNotBlank() && isMp4) {
            cachedPath = RoomEntryVideoPrefetcher.cachedPath(context, entryUrl)
            Log.d(TAG, "Entry playback start: url=$entryUrl, cached=${cachedPath != null}, type=${event.entryMediaType}")
        }
        // Safety timeout: a broken file must never block the entry queue forever.
        delay(if (entryUrl.isBlank()) 2600L else 15000L)
        finishOnce()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.25f)),
        contentAlignment = Alignment.Center
    ) {
        if (entryUrl.isNotBlank()) {
            if (isMp4) {
                EntryMp4Player(
                    sourceUrl = entryUrl,
                    cachedPath = cachedPath,
                    onFinished = { finishOnce() },
                    onError = { reason ->
                        playbackError = reason
                        Log.e(TAG, "Entry MP4 playback failed: $reason (url=$entryUrl, cached=$cachedPath)")
                    },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                SvgaFrameView(
                    svgaSource = entryUrl,
                    loops = 1,
                    onFinished = { finishOnce() },
                    onError = { failed ->
                        playbackError = "SVGA load failed: $failed"
                        Log.e(TAG, "Entry SVGA playback failed: $failed")
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        } else {
            playbackError = "No entry URL in event"
            Log.e(TAG, "Entry event has empty URL: eventId=${event.id}, equippedEntryId=${event.frameId}")
        }

        // Name plate is overlaid ON TOP of the video, not above/separate from it.
        EntryNamePlate(
            event = event,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 84.dp)
                .zIndex(5f)
        )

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
private fun EntryMp4Player(
    sourceUrl: String,
    cachedPath: String?,
    onFinished: () -> Unit,
    onError: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var playerRef by remember { mutableStateOf<MediaPlayer?>(null) }

    DisposableEffect(sourceUrl, cachedPath) {
        onDispose {
            try {
                playerRef?.stop()
            } catch (_: Throwable) {
            }
            try {
                playerRef?.release()
            } catch (_: Throwable) {
            }
            playerRef = null
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            TextureView(ctx).apply {
                isOpaque = true
                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                    override fun onSurfaceTextureAvailable(st: SurfaceTexture, w: Int, h: Int) {
                        try {
                            val mp = MediaPlayer().apply {
                                setAudioAttributes(
                                    AudioAttributes.Builder()
                                        .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
                                        .setUsage(AudioAttributes.USAGE_MEDIA)
                                        .build()
                                )
                                setSurface(Surface(st))
                                isLooping = false
                                setOnPreparedListener { ready ->
                                    Log.d(TAG, "Entry MP4 prepared, starting playback (duration=${ready.duration}ms)")
                                    ready.start()
                                }
                                setOnCompletionListener {
                                    Log.d(TAG, "Entry MP4 finished")
                                    onFinished()
                                }
                                setOnErrorListener { _, what, extra ->
                                    onError("MediaPlayer error what=$what extra=$extra")
                                    true
                                }
                            }
                            playerRef = mp
                            val local = cachedPath
                            if (local != null) {
                                mp.setDataSource(local)
                                Log.d(TAG, "Using cached entry video: $local")
                            } else {
                                mp.setDataSource(ctx, Uri.parse(sourceUrl))
                                Log.d(TAG, "Using remote entry video: $sourceUrl")
                            }
                            mp.prepareAsync()
                        } catch (e: Exception) {
                            Log.e(TAG, "Entry MP4 setup exception", e)
                            onError(e.message ?: "Unable to start video")
                        }
                    }

                    override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, w: Int, h: Int) = Unit
                    override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                        try {
                            playerRef?.release()
                        } catch (_: Throwable) {
                        }
                        playerRef = null
                        return true
                    }
                    override fun onSurfaceTextureUpdated(st: SurfaceTexture) = Unit
                }
            }
        }
    )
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
