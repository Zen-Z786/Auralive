package com.auralive.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.auralive.app.R
import com.auralive.app.ui.theme.AuraOrange
import com.auralive.app.ui.theme.AuraPink
import com.auralive.app.ui.theme.AuraPurple
import com.auralive.app.ui.theme.AuraTheme

@Composable
fun AuraLogo(
    modifier: Modifier = Modifier,
    size: Dp = 96.dp,
    includeWordmark: Boolean = false,
    animate: Boolean = true
) {
    val isDark = AuraTheme.colors.isDark
    val transition = rememberInfiniteTransition(label = "aura_logo")

    val glowPulse by if (animate) {
        transition.animateFloat(
            initialValue = 0.88f,
            targetValue = 1.06f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "glow_pulse"
        )
    } else {
        remember { mutableFloatStateOf(1f) }
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val canvasMin = this.size.minDimension
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val glowAlpha = if (isDark) 0.32f else 0.16f

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        AuraPink.copy(alpha = glowAlpha),
                        AuraPurple.copy(alpha = glowAlpha * 0.65f),
                        AuraOrange.copy(alpha = glowAlpha * 0.30f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = canvasMin * 0.54f * glowPulse
                ),
                radius = canvasMin * 0.54f * glowPulse,
                center = center
            )
        }

        Image(
            painter = painterResource(
                id = if (includeWordmark) R.drawable.aura_live_logo else R.drawable.aura_live_mark
            ),
            contentDescription = "Aura Live Logo",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )
    }
}
