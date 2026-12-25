package com.auralive.app.ui.components

import android.content.Context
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
import androidx.compose.runtime.key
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private const val TAG = "RoomEntryPlayer"

/**
 * Full-screen entry playback over seats, wallpaper and chat.
 * MP4 plays with audio through MediaPlayer; SVGA/SVG plays through SvgaFrameView.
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

    val entryUrl = event.entryUrl?.trim().orEmpty()
    val isMp4 = event.entryMediaType.equals("mp4", true) ||
        entryUrl.endsWith(".mp4", true) ||
        entryUrl.endsWith(".webm", true) ||
        entryUrl.endsWith(".m4v", true)

    LaunchedEffect(event.id) {
        Log.d(
            TAG,
            "Entry started: event=${event.id}, user=${event.userName}, " +
                "url=$entryUrl, type=${event.entryMediaType}, isMp4=$isMp4"
        )
        // Pre-resolve cached local file BEFORE composing the player, so the player
        // is created once with the final source and never torn down by recomposition.
        // Fallback timeout if media never completes (MP4 longer than SVGA).
        delay(when {
            entryUrl.isBlank() -> 2600L
            isMp4 -> 14000L
            else -> 7500L
        })
        Log.w(TAG, "Entry safety timeout reached: $entryUrl")
        finishOnce()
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
                    var localEntryPath by remember(entryUrl) { mutableStateOf<String?>(null) }
                    LaunchedEffect(entryUrl) {
                        playbackError = null
                        val resolved = withContext(Dispatchers.IO) {
                            RoomEntryVideoPrefetcher.cachedPath(context, entryUrl)
                                ?: RoomEntryVideoPrefetcher.downloadNow(context, entryUrl)
                        }
                        localEntryPath = resolved
                        Log.d(TAG, "Entry MP4 local source: $resolved")
                        if (resolved == null) {
                            playbackError = "Entry video download failed (check R2 access)"
                            Log.e(TAG, "Entry MP4 failed to download: $entryUrl")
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
                                Log.e(TAG, "Entry MP4 failed: $reason (url=$entryUrl)")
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
            playbackError = "No entry URL in event"
            Log.e(TAG, "Entry event has empty URL: eventId=${event.id}")
        }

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
    context: Context,
    sourceUrl: String,
    onFinished: () -> Unit,
    onError: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var playerRef by remember { mutableStateOf<MediaPlayer?>(null) }
    var resolvedSource by remember { mutableStateOf<String?>(null) }

    // Resolve local cached file asynchronously; once set, the player uses it without
    // changing any Compose state that would tear down the TextureView.
    LaunchedEffect(sourceUrl) {
        val cached = withContext(Dispatchers.IO) {
            RoomEntryVideoPrefetcher.cachedPath(context, sourceUrl)
                ?: RoomEntryVideoPrefetcher.downloadNow(context, sourceUrl)
        }
        resolvedSource = cached
        Log.d(TAG, "Entry source resolved: local=${cached != null}, url=$sourceUrl")
    }

    DisposableEffect(Unit) {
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
                        startEntryPlayback(
                            ctx = ctx,
                            surface = Surface(st),
                            sourceUrl = sourceUrl,
                            localPath = resolvedSource,
                            onPlayerReady = { mp -> playerRef = mp },
                            onFinished = onFinished,
                            onError = onError
                        )
                    }

                    override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, w: Int, h: Int) = Unit
                    override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                        try {
                            playerRef?.stop()
                        } catch (_: Throwable) {
                        }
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
        },
        update = { view ->
            // If the TextureView's surface became available before resolvedSource was ready,
            // this update runs on recomposition and starts playback with the cached file.
            if (resolvedSource != null && playerRef == null && view.isAvailable) {
                startEntryPlayback(
                    ctx = view.context,
                    surface = Surface(view.surfaceTexture),
                    sourceUrl = sourceUrl,
                    localPath = resolvedSource,
                    onPlayerReady = { mp -> playerRef = mp },
                    onFinished = onFinished,
                    onError = onError
                )
            }
        }
    )
}

private fun startEntryPlayback(
    ctx: Context,
    surface: Surface,
    sourceUrl: String,
    localPath: String?,
    onPlayerReady: (MediaPlayer) -> Unit,
    onFinished: () -> Unit,
    onError: (String) -> Unit
) {
    try {
        val mp = MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
            )
            setSurface(surface)
            isLooping = false
            setOnPreparedListener { ready ->
                Log.d(TAG, "Entry MP4 prepared, starting (duration=${ready.duration}ms)")
                ready.start()
            }
            setOnCompletionListener {
                Log.d(TAG, "Entry MP4 completed")
                onFinished()
            }
            setOnErrorListener { _, what, extra ->
                Log.e(TAG, "MediaPlayer error what=$what extra=$extra")
                onError("MediaPlayer error what=$what extra=$extra")
                true
            }
        }
        if (localPath != null) {
            mp.setDataSource(localPath)
            Log.d(TAG, "Playing local entry video: $localPath")
        } else {
            onError("Video download failed (HTTP/403 or network). Check R2 file access.")
            onPlayerReady(mp)
            return
        }
        onPlayerReady(mp)
        mp.prepareAsync()
    } catch (e: Exception) {
        Log.e(TAG, "Entry MP4 setup exception", e)
        onError(e.message ?: "Unable to start video")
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
