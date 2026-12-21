package com.auralive.app.ui.components

import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.net.Uri
import android.view.Surface
import android.view.TextureView
import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.auralive.app.data.GiftMediaType
import com.auralive.app.data.RoomGift
import com.auralive.app.ui.theme.AuraCyan
import com.auralive.app.ui.theme.AuraOrange
import com.auralive.app.ui.theme.AuraPink
import com.auralive.app.ui.theme.AuraPrimaryBrush
import com.auralive.app.ui.theme.AuraPurple
import com.auralive.app.ui.theme.AuraTheme
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

data class ActiveStageGift(
    val id: Long,
    val gift: RoomGift,
    val senderName: String,
    val targetLabel: String
)

data class FlyGiftBurst(
    val id: Long,
    val gift: RoomGift,
    val targetSeatNumber: Int?
)

/**
 * Center-stage big gift animation (SVGA or MP4 video).
 * Runs over the seats stage without interrupting room audio/speaking indicators.
 * SVGA gifts play directly via SVGAPlayer and display an explicit file error if playback fails.
 */
@Composable
fun GiftStageCenterPlayer(
    stageGift: ActiveStageGift,
    onCompleted: (succeeded: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AuraTheme.colors
    val context = LocalContext.current
    val gift = stageGift.gift
    val accent = gift.accentColors.map { Color(it) }
    val scaleAnim = remember(stageGift.id) { Animatable(0.65f) }
    var svgaPlaybackFinished by remember(stageGift.id) { mutableStateOf(false) }
    var svgaErrorSource by remember(stageGift.id) { mutableStateOf<String?>(null) }

    if (gift.mediaType == GiftMediaType.SVGA) {
        LaunchedEffect(stageGift.id) {
            scaleAnim.animateTo(
                targetValue = 1.0f,
                animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing)
            )
            // Safety fallback timeout only if SVGAPlayer callback never fires
            delay(12000L)
            if (svgaErrorSource == null && !svgaPlaybackFinished) {
                svgaPlaybackFinished = true
            }
        }

        LaunchedEffect(svgaPlaybackFinished) {
            if (svgaPlaybackFinished) {
                scaleAnim.animateTo(
                    targetValue = 0.25f,
                    animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing)
                )
                onCompleted(true)
            }
        }

        LaunchedEffect(svgaErrorSource) {
            val failedFile = svgaErrorSource
            if (failedFile != null) {
                Toast.makeText(
                    context,
                    "SVGA file nahi chali: $failedFile",
                    Toast.LENGTH_LONG
                ).show()
                delay(2800L)
                onCompleted(false)
            }
        }
    } else {
        LaunchedEffect(stageGift.id) {
            scaleAnim.animateTo(
                targetValue = 1.0f,
                animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
            )
            delay(1750L)
            scaleAnim.animateTo(
                targetValue = 0.25f,
                animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)
            )
            onCompleted(true)
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        if (gift.mediaType == GiftMediaType.SVGA && svgaErrorSource != null) {
            Surface(
                modifier = Modifier.padding(horizontal = 24.dp),
                shape = RoundedCornerShape(18.dp),
                color = colors.surface,
                border = BorderStroke(1.5.dp, colors.error),
                shadowElevation = 8.dp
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
                        text = "Ye file nahi chali: $svgaErrorSource",
                        color = colors.textPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            return@Box
        }

        Column(
            modifier = Modifier.scale(scaleAnim.value),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier.size(260.dp),
                contentAlignment = Alignment.Center
            ) {
                when (gift.mediaType) {
                    GiftMediaType.SVGA -> {
                        SvgaFrameView(
                            svgaSource = gift.mediaUrl,
                            loops = 1,
                            onFinished = { svgaPlaybackFinished = true },
                            onError = { failedFile -> svgaErrorSource = failedFile },
                            modifier = Modifier.size(250.dp)
                        )
                    }

                    GiftMediaType.MP4 -> {
                        Mp4GiftTexturePlayer(
                            mp4Source = gift.mediaUrl,
                            fallbackEmoji = gift.emoji,
                            accentColors = accent,
                            modifier = Modifier
                                .size(220.dp)
                                .clip(RoundedCornerShape(24.dp))
                        )
                    }

                    GiftMediaType.NONE -> {
                        Text(
                            text = gift.emoji,
                            fontSize = 96.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Surface(
                shape = RoundedCornerShape(50),
                color = colors.surface.copy(alpha = 0.92f),
                shadowElevation = 6.dp
            ) {
                Text(
                    text = "${stageGift.senderName} ➔ ${stageGift.targetLabel} • ${gift.name}",
                    color = colors.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                )
            }
        }
    }
}

@Composable
private fun Mp4GiftTexturePlayer(
    mp4Source: String?,
    fallbackEmoji: String,
    accentColors: List<Color>,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val cleanSource = mp4Source?.trim().orEmpty()
    var videoReady by remember(cleanSource) { mutableStateOf(false) }
    var hasVideoSource by remember(cleanSource) { mutableStateOf(false) }

    LaunchedEffect(cleanSource) {
        hasVideoSource = when {
            cleanSource.isEmpty() -> false
            cleanSource.startsWith("http://", true) || cleanSource.startsWith("https://", true) -> true
            cleanSource.startsWith("/") || cleanSource.startsWith("file://", true) -> {
                val path = cleanSource.removePrefix("file://")
                java.io.File(path).exists()
            }
            else -> try {
                context.assets.openFd(cleanSource.removePrefix("file:///android_asset/")).close()
                true
            } catch (_: Throwable) {
                false
            }
        }
    }

    if (!hasVideoSource) {
        AnimatedGiftBurstFallback(
            emoji = fallbackEmoji,
            accentColors = accentColors,
            modifier = modifier
        )
        return
    }

    var playerRef by remember { mutableStateOf<MediaPlayer?>(null) }

    DisposableEffect(cleanSource) {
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

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                TextureView(ctx).apply {
                    isOpaque = false
                    surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                        override fun onSurfaceTextureAvailable(st: SurfaceTexture, w: Int, h: Int) {
                            try {
                                val mp = MediaPlayer()
                                playerRef = mp
                                mp.setSurface(Surface(st))
                                mp.isLooping = false
                                when {
                                    cleanSource.startsWith("http://", true) ||
                                        cleanSource.startsWith("https://", true) -> {
                                        mp.setDataSource(ctx, Uri.parse(cleanSource))
                                    }
                                    cleanSource.startsWith("/") ||
                                        cleanSource.startsWith("file://", true) -> {
                                        mp.setDataSource(cleanSource.removePrefix("file://"))
                                    }
                                    else -> {
                                        val afd = ctx.assets.openFd(cleanSource.removePrefix("file:///android_asset/"))
                                        mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                                        afd.close()
                                    }
                                }
                                mp.setOnPreparedListener { readyMp ->
                                    videoReady = true
                                    readyMp.start()
                                }
                                mp.setOnErrorListener { _, _, _ ->
                                    videoReady = false
                                    true
                                }
                                mp.prepareAsync()
                            } catch (_: Throwable) {
                                videoReady = false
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

        if (!videoReady) {
            AnimatedGiftBurstFallback(
                emoji = fallbackEmoji,
                accentColors = accentColors,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun AnimatedGiftBurstFallback(
    emoji: String,
    accentColors: List<Color>,
    modifier: Modifier = Modifier
) {
    val inf = rememberInfiniteTransition(label = "mp4_gift_fallback")
    val pulse by inf.animateFloat(
        initialValue = 0.90f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(450, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accentColors.first().copy(alpha = 0.55f),
                        accentColors.last().copy(alpha = 0.20f),
                        Color.Transparent
                    )
                ),
                radius = (size.minDimension * 0.45f) * pulse
            )
        }
        Text(
            text = emoji,
            fontSize = 86.sp,
            modifier = Modifier.scale(pulse)
        )
    }
}

/**
 * Animates a shrinking gift flying from the center of the room to a target seat avatar,
 * then notifies when landed so the seat avatar plays a local sparkle burst.
 */
@Composable
fun GiftFlyOverlay(
    flyGift: FlyGiftBurst,
    startOffset: Offset,
    endOffset: Offset,
    onArrived: (seatNumber: Int?) -> Unit
) {
    val density = LocalDensity.current
    val badgeHalfPx = with(density) { 26.dp.toPx() }
    val progress = remember(flyGift.id) { Animatable(0f) }

    LaunchedEffect(flyGift.id) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
        )
        onArrived(flyGift.targetSeatNumber)
    }

    val t = progress.value
    val curX = startOffset.x + (endOffset.x - startOffset.x) * t
    val curY = startOffset.y + (endOffset.y - startOffset.y) * t
    val scale = 1.45f - 0.85f * t
    val accent = flyGift.gift.accentColors.map { Color(it) }

    Box(
        modifier = Modifier
            .offset {
                IntOffset(
                    x = (curX - badgeHalfPx).roundToInt(),
                    y = (curY - badgeHalfPx).roundToInt()
                )
            }
            .size(52.dp)
            .scale(scale)
            .background(
                brush = Brush.radialGradient(
                    listOf(
                        accent.first().copy(alpha = 0.85f),
                        accent.last().copy(alpha = 0.25f),
                        Color.Transparent
                    )
                ),
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = flyGift.gift.emoji,
            fontSize = 28.sp
        )
    }
}

/**
 * Small radial sparkle burst shown right over the recipient's seat avatar when the gift lands.
 */
@Composable
fun SeatGiftArrivalBurst(
    emoji: String,
    triggerId: Long,
    modifier: Modifier = Modifier
) {
    val progress = remember(triggerId) { Animatable(0f) }
    LaunchedEffect(triggerId) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing)
        )
    }

    val t = progress.value
    if (t >= 0.99f) return

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = (size.minDimension * 0.42f) + (size.minDimension * 0.35f * t)
            val alpha = (1f - t).coerceIn(0f, 1f)
            drawCircle(
                brush = Brush.sweepGradient(listOf(AuraPurple, AuraPink, AuraOrange, AuraCyan, AuraPurple)),
                radius = radius,
                alpha = alpha,
                style = Stroke(width = 3.5.dp.toPx() * (1f - t * 0.5f))
            )
        }
        Text(
            text = emoji,
            fontSize = (22f - 6f * t).sp,
            modifier = Modifier
                .offset(y = (-14f * t).dp)
                .scale(1.1f - 0.35f * t)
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
        // Outer 5-second clockwise draining water-like neon ring
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 6.dp.toPx()
            val inset = strokePx / 2f + 3.dp.toPx()
            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
            val topLeft = Offset(inset, inset)

            // Faint track behind ring (theme-aware)
            drawArc(
                color = colors.cardBorder.copy(alpha = 0.5f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx * 0.7f, cap = StrokeCap.Round)
            )

            // Outer soft neon aura halo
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

        // Shiny Gradient Center Button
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
