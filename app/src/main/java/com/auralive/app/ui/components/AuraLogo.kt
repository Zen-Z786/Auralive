package com.auralive.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.auralive.app.ui.theme.AuraOrange
import com.auralive.app.ui.theme.AuraPink
import com.auralive.app.ui.theme.AuraPurple
import kotlin.math.sin

@Composable
fun AuraLogo(
    modifier: Modifier = Modifier,
    size: Dp = 96.dp,
    animate: Boolean = true
) {
    val transition = rememberInfiniteTransition(label = "aura_logo")

    val rotation by if (animate) {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 7000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "aura_rotation"
        )
    } else {
        androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    }

    val wavePhase by if (animate) {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * Math.PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "wave_phase"
        )
    } else {
        androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    }

    val glowPulse by if (animate) {
        transition.animateFloat(
            initialValue = 0.85f,
            targetValue = 1.08f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "glow_pulse"
        )
    } else {
        androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(1f) }
    }

    Canvas(modifier = modifier.size(size)) {
        val canvasMin = this.size.minDimension
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        val mainRadius = canvasMin * 0.36f

        // Ambient radial aura glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    AuraPink.copy(alpha = 0.36f),
                    AuraPurple.copy(alpha = 0.18f),
                    Color.Transparent
                ),
                center = center,
                radius = canvasMin * 0.52f * glowPulse
            ),
            radius = canvasMin * 0.52f * glowPulse,
            center = center
        )

        // Inner dark glass disc
        drawCircle(
            color = Color(0xFF140E29),
            radius = mainRadius,
            center = center
        )

        // Outer soft halo ring + crisp rotating gradient ring
        rotate(degrees = rotation, pivot = center) {
            val ringBrush = Brush.sweepGradient(
                colors = listOf(
                    AuraPurple,
                    AuraPink,
                    AuraOrange,
                    AuraPink,
                    AuraPurple
                ),
                center = center
            )

            drawCircle(
                brush = ringBrush,
                radius = mainRadius + canvasMin * 0.035f,
                center = center,
                alpha = 0.25f,
                style = Stroke(width = canvasMin * 0.085f)
            )

            drawCircle(
                brush = ringBrush,
                radius = mainRadius,
                center = center,
                style = Stroke(width = canvasMin * 0.055f)
            )
        }

        // Centered 5-bar sound wave inside the aura ring
        val barOffsets = listOf(-0.18f, -0.09f, 0f, 0.09f, 0.18f)
        val baseHeights = listOf(0.11f, 0.21f, 0.31f, 0.21f, 0.11f)
        val barStroke = canvasMin * 0.048f
        val waveBrush = Brush.verticalGradient(
            colors = listOf(
                Color.White,
                Color(0xFFFBCFE8),
                Color(0xFFFDBA74)
            )
        )

        barOffsets.forEachIndexed { index, xRatio ->
            val dynamicMod = if (animate) {
                1f + 0.22f * sin(wavePhase + index * 1.1f)
            } else {
                1f
            }
            val halfHeight = (canvasMin * baseHeights[index] * dynamicMod) / 2f
            val x = center.x + canvasMin * xRatio
            drawLine(
                brush = waveBrush,
                start = Offset(x, center.y - halfHeight),
                end = Offset(x, center.y + halfHeight),
                strokeWidth = barStroke,
                cap = StrokeCap.Round
            )
        }
    }
}
