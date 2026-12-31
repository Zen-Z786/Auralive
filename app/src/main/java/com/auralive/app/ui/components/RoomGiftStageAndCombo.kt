package com.auralive.app.ui.components

import android.content.Context
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.util.Log
import android.view.Surface
import android.view.TextureView
import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.auralive.app.data.CloudflareR2Uploader
import com.auralive.app.data.GiftMediaType
import com.auralive.app.data.RoomGift
import com.auralive.app.data.appStr
import com.auralive.app.data.runtimeStr
import com.auralive.app.ui.theme.AuraCyan
import com.auralive.app.ui.theme.AuraOrange
import com.auralive.app.ui.theme.AuraPink
import com.auralive.app.ui.theme.AuraPrimaryBrush
import com.auralive.app.ui.theme.AuraPurple
import com.auralive.app.ui.theme.AuraTheme
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

private val giftVideoReleaseScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

object GiftVideoThumbCache {
    private val cache = ConcurrentHashMap<String, ImageBitmap>()

    suspend fun getOrExtract(context: Context, rawSource: String): ImageBitmap? {
        val cleanSource = rawSource.trim()
        if (cleanSource.isBlank()) return null
        cache[cleanSource]?.let { return it }

        return withContext(Dispatchers.IO) {
            cache[cleanSource]?.let { return@withContext it }
            val retriever = MediaMetadataRetriever()
            try {
                when {
                    cleanSource.startsWith("http://", true) || cleanSource.startsWith("https://", true) -> {
                        val localPath = RoomEntryVideoPrefetcher.cachedPath(context, cleanSource)
                            ?: RoomEntryVideoPrefetcher.downloadNow(context, cleanSource)
                            ?: return@withContext null
                        retriever.setDataSource(localPath)
                    }
                    cleanSource.startsWith("/") || cleanSource.startsWith("file://", true) -> {
                        val path = cleanSource.removePrefix("file://")
                        if (!File(path).exists()) return@withContext null
                        retriever.setDataSource(path)
                    }
                    else -> {
                        val assetPath = cleanSource.removePrefix("file:///android_asset/")
                        context.assets.openFd(assetPath).use { afd ->
                            retriever.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                        }
                    }
                }
                val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull() ?: 0L
                val candidateUs = if (durationMs > 500L) (durationMs * 1000L) / 3L else 150_000L
                val bmp = retriever.getFrameAtTime(candidateUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    ?: retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    ?: retriever.frameAtTime
                bmp?.asImageBitmap()?.also { cache[cleanSource] = it }
            } catch (_: Throwable) {
                null
            } finally {
                runCatching { retriever.release() }
            }
        }
    }
}

@Composable
fun GiftThumbIcon(
    mediaType: GiftMediaType,
    mediaUrl: String?,
    fallbackEmoji: String,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 10.dp,
    fallbackFontSize: TextUnit = 24.sp
) {
    val cleanUrl = mediaUrl?.trim().orEmpty()
    when {
        mediaType == GiftMediaType.SVGA && cleanUrl.isNotBlank() -> {
            SvgaStaticIcon(
                svgaSource = cleanUrl,
                fallbackEmoji = fallbackEmoji,
                fallbackFontSize = fallbackFontSize,
                modifier = modifier
            )
        }
        mediaType == GiftMediaType.IMAGE && cleanUrl.isNotBlank() -> {
            AsyncImage(
                model = cleanUrl,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = modifier
            )
        }
        mediaType == GiftMediaType.MP4 && cleanUrl.isNotBlank() -> {
            val context = LocalContext.current
            var thumb by remember(cleanUrl) { mutableStateOf<ImageBitmap?>(null) }
            LaunchedEffect(cleanUrl) {
                thumb = GiftVideoThumbCache.getOrExtract(context, cleanUrl)
            }
            val loadedThumb = thumb
            if (loadedThumb != null) {
                Image(
                    bitmap = loadedThumb,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = modifier.clip(RoundedCornerShape(cornerRadius))
                )
            } else {
                Box(modifier = modifier, contentAlignment = Alignment.Center) {
                    Text(
                        text = fallbackEmoji,
                        fontSize = fallbackFontSize
                    )
                }
            }
        }
        else -> {
            Box(modifier = modifier, contentAlignment = Alignment.Center) {
                Text(
                    text = fallbackEmoji,
                    fontSize = fallbackFontSize
                )
            }
        }
    }
}

@Composable
fun GiftUrlIcon(
    giftUrl: String?,
    fallbackEmoji: String,
    modifier: Modifier = Modifier,
    fallbackFontSize: TextUnit = 13.sp
) {
    val clean = giftUrl?.trim().orEmpty()
    val mediaType = when {
        clean.endsWith(".svga", ignoreCase = true) -> GiftMediaType.SVGA
        CloudflareR2Uploader.isVideoWallpaperUrl(clean) -> GiftMediaType.MP4
        clean.startsWith("http://", true) || clean.startsWith("https://", true) -> GiftMediaType.IMAGE
        else -> GiftMediaType.NONE
    }
    GiftThumbIcon(
        mediaType = mediaType,
        mediaUrl = clean.ifBlank { null },
        fallbackEmoji = fallbackEmoji,
        cornerRadius = 4.dp,
        fallbackFontSize = fallbackFontSize,
        modifier = modifier
    )
}

data class ActiveLaunchGift(
    val id: Long,
    val gift: RoomGift,
    val senderSeatNumber: Int? = null,
    val isRemoteSender: Boolean = false
)

data class ActiveStageGift(
    val id: Long,
    val gift: RoomGift,
    val senderName: String,
    val targetLabel: String
)

data class FlyGiftBurst(
    val id: Long,
    val gift: RoomGift,
    val fromSenderDirect: Boolean,
    val targetSeatNumbers: List<Int?>,
    val senderSeatNumber: Int? = null,
    val isRemoteSender: Boolean = false
)

/**
 * Phase 1A: Small gift launching from sender's seat profile (or Gift button if audience)
 * up/down into the center stage playback position.
 */
@Composable
fun GiftLaunchToStageOverlay(
    launchGift: ActiveLaunchGift,
    startOffset: Offset,
    endOffset: Offset,
    onArrived: () -> Unit
) {
    val density = LocalDensity.current
    val badgeHalfPx = with(density) { 23.dp.toPx() }
    val progress = remember(launchGift.id) { Animatable(0f) }

    LaunchedEffect(launchGift.id) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
        )
        onArrived()
    }

    val t = progress.value
    val curX = startOffset.x + (endOffset.x - startOffset.x) * t
    val curY = startOffset.y + (endOffset.y - startOffset.y) * t
    val scale = 0.65f + 0.55f * t

    Box(
        modifier = Modifier
            .offset {
                IntOffset(
                    x = (curX - badgeHalfPx).roundToInt(),
                    y = (curY - badgeHalfPx).roundToInt()
                )
            }
            .size(46.dp)
            .scale(scale),
        contentAlignment = Alignment.Center
    ) {
        GiftThumbIcon(
            mediaType = launchGift.gift.mediaType,
            mediaUrl = launchGift.gift.mediaUrl,
            fallbackEmoji = launchGift.gift.emoji,
            cornerRadius = 12.dp,
            fallbackFontSize = 26.sp,
            modifier = Modifier.fillMaxSize()
        )
    }
}

/**
 * Phase 1B: Gift animation stage.
 * - SVGA gifts: square box = exact 220.dp dead-center on screen.
 * - MP4 gifts: full screen.
 * No glow, gradient circle, tint, or shadow is added.
 */
@Composable
fun GiftStageCenterPlayer(
    stageGift: ActiveStageGift,
    svgaBoxSize: Dp,
    svgaTopLeftOffset: Offset,
    onCompleted: (succeeded: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AuraTheme.colors
    val context = LocalContext.current
    val gift = stageGift.gift
    var svgaPlaybackFinished by remember(stageGift.id) { mutableStateOf(false) }
    var svgaErrorSource by remember(stageGift.id) { mutableStateOf<String?>(null) }
    var mp4PlaybackFinished by remember(stageGift.id) { mutableStateOf(false) }
    var mp4ErrorReason by remember(stageGift.id) { mutableStateOf<String?>(null) }

    when (gift.mediaType) {
        GiftMediaType.SVGA -> {
            LaunchedEffect(stageGift.id) {
                delay(12000L)
                if (svgaErrorSource == null && !svgaPlaybackFinished) {
                    svgaPlaybackFinished = true
                }
            }

            LaunchedEffect(svgaPlaybackFinished) {
                if (svgaPlaybackFinished) {
                    onCompleted(true)
                }
            }

            LaunchedEffect(svgaErrorSource) {
                val failedFile = svgaErrorSource
                if (failedFile != null) {
                    Toast.makeText(
                        context,
                        runtimeStr(
                            "Failed to play SVGA file: $failedFile",
                            "SVGA फ़ाइल नहीं चली: $failedFile"
                        ),
                        Toast.LENGTH_LONG
                    ).show()
                    delay(2800L)
                    onCompleted(false)
                }
            }
        }
        GiftMediaType.MP4 -> {
            LaunchedEffect(stageGift.id) {
                // Full-screen heavy MP4 gifts can run longer; dismiss cleanly if playback stalls.
                delay(24000L)
                if (mp4ErrorReason == null && !mp4PlaybackFinished) {
                    mp4PlaybackFinished = true
                }
            }

            LaunchedEffect(mp4PlaybackFinished) {
                if (mp4PlaybackFinished) {
                    onCompleted(true)
                }
            }

            LaunchedEffect(mp4ErrorReason) {
                val reason = mp4ErrorReason
                if (reason != null) {
                    Toast.makeText(
                        context,
                        runtimeStr(
                            "Video gift failed: $reason",
                            "वीडियो गिफ्ट नहीं चला: $reason"
                        ),
                        Toast.LENGTH_SHORT
                    ).show()
                    delay(1200L)
                    onCompleted(true)
                }
            }
        }
        else -> {
            LaunchedEffect(stageGift.id) {
                delay(900L)
                onCompleted(true)
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (gift.mediaType == GiftMediaType.SVGA && svgaErrorSource != null) {
            Surface(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 24.dp),
                shape = RoundedCornerShape(18.dp),
                color = colors.surface,
                border = BorderStroke(1.5.dp, colors.error)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "SVGA Gift Load Error",
                        color = colors.error,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = appStr(
                            "Could not play file: $svgaErrorSource",
                            "यह फ़ाइल नहीं चली: $svgaErrorSource"
                        ),
                        color = colors.textPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            return@Box
        }

        androidx.compose.runtime.key(stageGift.id) {
            when (gift.mediaType) {
                GiftMediaType.SVGA -> {
                    // Square SVGA stage at exact 220.dp in the center of the screen
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(svgaBoxSize),
                        contentAlignment = Alignment.Center
                    ) {
                        SvgaFrameView(
                            svgaSource = gift.mediaUrl,
                            loops = 1,
                            onFinished = { svgaPlaybackFinished = true },
                            onError = { failedFile -> svgaErrorSource = failedFile },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                GiftMediaType.MP4 -> {
                    // Heavy MP4 gifts play full screen transparently (supports alpha-mask & normal MP4s)
                    AlphaMaskMp4Player(
                        mp4Source = gift.mediaUrl,
                        fallbackEmoji = gift.emoji,
                        withAudio = true,
                        isLooping = false,
                        scaleMode = AlphaVideoScaleMode.FIT,
                        onFinished = { mp4PlaybackFinished = true },
                        onError = { reason -> mp4ErrorReason = reason },
                        modifier = Modifier.fillMaxSize()
                    )
                }

                GiftMediaType.IMAGE -> {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(svgaBoxSize),
                        contentAlignment = Alignment.Center
                    ) {
                        AsyncImage(
                            model = gift.mediaUrl,
                            contentDescription = gift.name,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                GiftMediaType.NONE -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = gift.emoji,
                            fontSize = 84.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun Mp4GiftTexturePlayer(
    mp4Source: String?,
    fallbackEmoji: String,
    modifier: Modifier = Modifier,
    onFinished: (() -> Unit)? = null,
    onError: ((String) -> Unit)? = null
) {
    val context = LocalContext.current
    val cleanSource = mp4Source?.trim().orEmpty()
    var resolvedPath by remember(cleanSource) { mutableStateOf<String?>(null) }
    var isAssetSource by remember(cleanSource) { mutableStateOf(false) }
    var resolveFailed by remember(cleanSource) { mutableStateOf(false) }

    LaunchedEffect(cleanSource) {
        resolvedPath = null
        isAssetSource = false
        resolveFailed = false
        when {
            cleanSource.isEmpty() -> {
                resolveFailed = true
                onError?.invoke("Empty video path")
            }
            cleanSource.startsWith("http://", true) || cleanSource.startsWith("https://", true) -> {
                val localPath = withContext(Dispatchers.IO) {
                    RoomEntryVideoPrefetcher.cachedPath(context, cleanSource)
                        ?: RoomEntryVideoPrefetcher.downloadNow(context, cleanSource)
                }
                if (localPath != null) {
                    resolvedPath = localPath
                } else {
                    resolveFailed = true
                    onError?.invoke("Download failed")
                }
            }
            cleanSource.startsWith("/") || cleanSource.startsWith("file://", true) -> {
                val path = cleanSource.removePrefix("file://")
                if (File(path).exists()) {
                    resolvedPath = path
                } else {
                    resolveFailed = true
                    onError?.invoke("File missing")
                }
            }
            else -> {
                val assetPath = cleanSource.removePrefix("file:///android_asset/")
                val exists = runCatching {
                    context.assets.openFd(assetPath).close()
                    true
                }.getOrDefault(false)
                if (exists) {
                    isAssetSource = true
                    resolvedPath = assetPath
                } else {
                    resolveFailed = true
                    onError?.invoke("Asset not found")
                }
            }
        }
    }

    if (resolveFailed) {
        AnimatedGiftBurstFallback(
            emoji = fallbackEmoji,
            modifier = modifier
        )
        return
    }

    val playableSource = resolvedPath
    if (playableSource == null) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            androidx.compose.material3.CircularProgressIndicator(color = AuraPink)
        }
        return
    }

    var playerRef by remember { mutableStateOf<MediaPlayer?>(null) }
    var activeSurface by remember { mutableStateOf<Surface?>(null) }
    var isDisposed by remember { mutableStateOf(false) }
    var videoAspectRatio by remember(playableSource) { mutableStateOf<Float?>(null) }

    fun releaseResources() {
        val mp = playerRef
        val surface = activeSurface
        playerRef = null
        activeSurface = null
        if (mp == null && surface == null) return
        giftVideoReleaseScope.launch {
            try { mp?.stop() } catch (_: Throwable) {}
            try { mp?.release() } catch (_: Throwable) {}
            try { surface?.release() } catch (_: Throwable) {}
        }
    }

    DisposableEffect(playableSource) {
        isDisposed = false
        onDispose {
            isDisposed = true
            releaseResources()
        }
    }

    BoxWithConstraints(
        modifier = modifier.background(Color.Black.copy(alpha = 0.88f)),
        contentAlignment = Alignment.Center
    ) {
        val ratio = videoAspectRatio
        val videoViewModifier = if (ratio != null && ratio > 0f && maxWidth.value > 0f && maxHeight.value > 0f) {
            val containerRatio = maxWidth.value / maxHeight.value
            if (containerRatio > ratio) {
                Modifier.height(maxHeight).width(maxHeight * ratio)
            } else {
                Modifier.width(maxWidth).height(maxWidth / ratio)
            }
        } else {
            Modifier.fillMaxSize()
        }

        AndroidView(
            modifier = videoViewModifier,
            factory = { ctx ->
                TextureView(ctx).apply {
                    isOpaque = false
                    var videoW = 0
                    var videoH = 0

                    fun applyFitCenter(viewW: Int, viewH: Int) {
                        if (viewW <= 0 || viewH <= 0 || videoW <= 0 || videoH <= 0) return
                        val scaleX = viewW.toFloat() / videoW.toFloat()
                        val scaleY = viewH.toFloat() / videoH.toFloat()
                        val fitScale = minOf(scaleX, scaleY)
                        val scaledW = videoW * fitScale
                        val scaledH = videoH * fitScale
                        val matrix = Matrix().apply {
                            setScale(scaledW / viewW.toFloat(), scaledH / viewH.toFloat(), viewW / 2f, viewH / 2f)
                        }
                        setTransform(matrix)
                    }

                    surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                        override fun onSurfaceTextureAvailable(st: SurfaceTexture, w: Int, h: Int) {
                            if (isDisposed) return
                            try {
                                releaseResources()
                                val mp = MediaPlayer()
                                playerRef = mp
                                val surface = Surface(st)
                                activeSurface = surface
                                mp.setSurface(surface)
                                mp.isLooping = false
                                val am = ctx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                                val inVoiceRoute = am != null &&
                                    (am.mode == AudioManager.MODE_IN_COMMUNICATION || am.mode == AudioManager.MODE_IN_CALL) &&
                                    am.isSpeakerphoneOn
                                mp.setAudioAttributes(
                                    AudioAttributes.Builder()
                                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                                        .setUsage(
                                            if (inVoiceRoute) AudioAttributes.USAGE_VOICE_COMMUNICATION
                                            else AudioAttributes.USAGE_MEDIA
                                        )
                                        .build()
                                )
                                if (isAssetSource) {
                                    ctx.assets.openFd(playableSource).use { afd ->
                                        mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                                    }
                                } else {
                                    mp.setDataSource(playableSource)
                                }
                                mp.setOnVideoSizeChangedListener { _, vw, vh ->
                                    if (isDisposed) return@setOnVideoSizeChangedListener
                                    videoW = vw
                                    videoH = vh
                                    if (vw > 0 && vh > 0) {
                                        videoAspectRatio = vw.toFloat() / vh.toFloat()
                                    }
                                    applyFitCenter(width, height)
                                }
                                mp.setOnPreparedListener { readyMp ->
                                    if (isDisposed || playerRef !== readyMp) {
                                        giftVideoReleaseScope.launch {
                                            try { readyMp.stop() } catch (_: Throwable) {}
                                            try { readyMp.release() } catch (_: Throwable) {}
                                        }
                                        return@setOnPreparedListener
                                    }
                                    readyMp.setVolume(1f, 1f)
                                    videoW = readyMp.videoWidth
                                    videoH = readyMp.videoHeight
                                    if (videoW > 0 && videoH > 0) {
                                        videoAspectRatio = videoW.toFloat() / videoH.toFloat()
                                    }
                                    applyFitCenter(width, height)
                                    readyMp.start()
                                }
                                mp.setOnCompletionListener {
                                    if (!isDisposed) onFinished?.invoke()
                                }
                                mp.setOnErrorListener { _, what, extra ->
                                    Log.e("Mp4GiftTexturePlayer", "Video playback error what=$what extra=$extra source=$playableSource")
                                    if (!isDisposed) onError?.invoke("MediaPlayer error $what/$extra")
                                    true
                                }
                                mp.prepareAsync()
                            } catch (e: Throwable) {
                                Log.e("Mp4GiftTexturePlayer", "Video setup failed for $playableSource", e)
                                if (!isDisposed) onError?.invoke(e.message ?: "Video setup failed")
                            }
                        }

                        override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, w: Int, h: Int) {
                            applyFitCenter(w, h)
                        }
                        override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                            isDisposed = true
                            releaseResources()
                            return true
                        }
                        override fun onSurfaceTextureUpdated(st: SurfaceTexture) = Unit
                    }
                }
            }
        )
    }
}

@Composable
private fun AnimatedGiftBurstFallback(
    emoji: String,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Text(
            text = emoji,
            fontSize = 112.sp
        )
    }
}

/**
 * Animates one or multiple copies simultaneously (for All) from [startOffset] to every target in [endOffsets].
 * If a copy starts and ends at the same seat (Self), it rises smoothly in an arc and returns to the seat.
 */
@Composable
fun GiftFlyOverlay(
    flyGift: FlyGiftBurst,
    startOffset: Offset,
    endOffsets: List<Offset>,
    onArrived: (seatNumbers: List<Int?>) -> Unit
) {
    val density = LocalDensity.current
    val badgeHalfPx = with(density) { 24.dp.toPx() }
    val selfArcLiftPx = with(density) { 54.dp.toPx() }
    val progress = remember(flyGift.id) { Animatable(0f) }

    LaunchedEffect(flyGift.id) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)
        )
        onArrived(flyGift.targetSeatNumbers)
    }

    val t = progress.value
    val scale = if (flyGift.fromSenderDirect) {
        1.0f - 0.30f * t
    } else {
        1.35f - 0.72f * t
    }

    endOffsets.forEach { endOffset ->
        val dist = hypot(endOffset.x - startOffset.x, endOffset.y - startOffset.y)
        val arcOffset = if (dist < 28f) -selfArcLiftPx * sin(PI * t).toFloat() else 0f
        val curX = startOffset.x + (endOffset.x - startOffset.x) * t
        val curY = startOffset.y + (endOffset.y - startOffset.y) * t + arcOffset

        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        x = (curX - badgeHalfPx).roundToInt(),
                        y = (curY - badgeHalfPx).roundToInt()
                    )
                }
                .size(48.dp)
                .scale(scale),
            contentAlignment = Alignment.Center
        ) {
            GiftThumbIcon(
                mediaType = flyGift.gift.mediaType,
                mediaUrl = flyGift.gift.mediaUrl,
                fallbackEmoji = flyGift.gift.emoji,
                cornerRadius = 12.dp,
                fallbackFontSize = 26.sp,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

/**
 * Clean scale bounce pop on the recipient's seat profile when the gift arrives (no glow ring).
 */
@Composable
fun SeatGiftArrivalBurst(
    gift: RoomGift,
    triggerId: Long,
    modifier: Modifier = Modifier
) {
    val progress = remember(triggerId) { Animatable(0f) }
    LaunchedEffect(triggerId) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
        )
    }

    val t = progress.value
    if (t >= 0.99f) return
    val scale = if (t < 0.45f) {
        0.85f + (0.45f * (t / 0.45f))
    } else {
        1.30f * (1f - ((t - 0.45f) / 0.55f))
    }.coerceAtLeast(0f)

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        GiftThumbIcon(
            mediaType = gift.mediaType,
            mediaUrl = gift.mediaUrl,
            fallbackEmoji = gift.emoji,
            cornerRadius = 10.dp,
            fallbackFontSize = 22.sp,
            modifier = Modifier
                .size(34.dp)
                .scale(scale)
        )
    }
}

/**
 * Glowing circular COMBO button on the right side with a 5-second clockwise draining neon ring.
 */
@Composable
fun RoomComboFloatingButton(
    comboCount: Int,
    resetToken: Long,
    onComboTap: () -> Unit,
    onExpired: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AuraTheme.colors
    val remainingFraction = remember(resetToken) { Animatable(1f) }
    val tapScale = remember { Animatable(1f) }
    val interactionSource = remember { MutableInteractionSource() }

    LaunchedEffect(resetToken) {
        tapScale.snapTo(1.16f)
        tapScale.animateTo(1f, animationSpec = tween(180, easing = FastOutSlowInEasing))
    }

    LaunchedEffect(resetToken) {
        remainingFraction.snapTo(1f)
        remainingFraction.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = 5000, easing = LinearEasing)
        )
        onExpired()
    }

    val frac = remainingFraction.value
    val neonGlow = listOf(AuraCyan, AuraPink, AuraOrange, AuraPurple, AuraCyan)

    Box(
        modifier = modifier
            .size(84.dp)
            .scale(tapScale.value)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onComboTap
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 6.dp.toPx()
            val inset = strokePx / 2f + 3.dp.toPx()
            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
            val topLeft = Offset(inset, inset)

            drawArc(
                color = colors.cardBorder.copy(alpha = 0.5f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx * 0.7f, cap = StrokeCap.Round)
            )

            if (frac > 0.01f) {
                val startAng = -90f + (1f - frac) * 360f
                val sweep = frac * 360f
                drawArc(
                    brush = Brush.sweepGradient(neonGlow),
                    startAngle = startAng,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    alpha = 0.35f,
                    style = Stroke(width = strokePx * 2.1f, cap = StrokeCap.Round)
                )
                drawArc(
                    brush = Brush.sweepGradient(neonGlow),
                    startAngle = startAng,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }

        Box(
            modifier = Modifier
                .size(62.dp)
                .shadow(
                    elevation = 10.dp,
                    shape = CircleShape,
                    ambientColor = AuraPink,
                    spotColor = AuraOrange
                )
                .clip(CircleShape)
                .background(AuraPrimaryBrush)
                .border(1.5.dp, colors.onGradient.copy(alpha = 0.7f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "COMBO",
                    color = colors.onGradient,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.6.sp
                )
                Text(
                    text = "x$comboCount",
                    color = colors.onGradient,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}
