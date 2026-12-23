package com.auralive.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.auralive.app.ui.theme.AuraOnlineGreen
import java.io.File
import com.auralive.app.ui.theme.AuraOrange
import com.auralive.app.ui.theme.AuraPink
import com.auralive.app.ui.theme.AuraPurple
import com.auralive.app.ui.theme.AuraTheme

private val AvatarFramePalettes = listOf(
    listOf(Color(0xFF7C3AED), Color(0xFFEC4899)),
    listOf(Color(0xFFEC4899), Color(0xFFF97316)),
    listOf(Color(0xFF2563EB), Color(0xFF22D3EE)),
    listOf(Color(0xFF9333EA), Color(0xFFF59E0B)),
    listOf(Color(0xFF059669), Color(0xFF22D3EE)),
    listOf(Color(0xFFE11D48), Color(0xFF8B5CF6))
)

/**
 * Shared avatar + SVGA frame overlay used across Profile, Room Seat, Home, Shop, and Backpack.
 * Renders the circular profile photo underneath and the larger transparent-center SVGA frame on top
 * so the frame extends cleanly outside the circular photo without getting clipped.
 */
@Composable
fun AvatarWithFrame(
    name: String,
    avatarIndex: Int,
    svgaSource: String? = null,
    modifier: Modifier = Modifier,
    size: Dp = 96.dp,
    showOnlineDot: Boolean = false,
    frameColors: List<Color>? = null,
    showRadialGlow: Boolean = false,
    photoBorderWidth: Dp = 0.dp,
    photoBorderColor: Color? = null,
    avatarUrl: String? = null,
    photoScale: Float? = null,
    onClick: (() -> Unit)? = null
) {
    val colors = AuraTheme.colors
    val palette = AvatarFramePalettes[avatarIndex.mod(AvatarFramePalettes.size)]
    val glowPalette = if (!frameColors.isNullOrEmpty()) frameColors else listOf(AuraPurple, AuraPink, AuraOrange)
    val hasFrame = !svgaSource.isNullOrBlank()
    val initials = name.trim()
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercaseChar().toString() }
        .ifBlank { "AL" }

    // Circular photo is 62% of the outer frame container (100%) so animated WebP/SVGA wings/rings
    // sit cleanly around and outside the photo without cutting off.
    val photoSize = photoScale?.let { size * it.coerceIn(0.4f, 1f) }
        ?: if (hasFrame) size * 0.62f else size * 0.88f

    Box(
        modifier = modifier
            .size(size)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        if (hasFrame && showRadialGlow) {
            val primaryGlow = glowPalette.firstOrNull() ?: AuraPurple
            val secondaryGlow = glowPalette.lastOrNull() ?: AuraPink
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(0f)
            ) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primaryGlow.copy(alpha = if (colors.isDark) 0.30f else 0.18f),
                            secondaryGlow.copy(alpha = if (colors.isDark) 0.14f else 0.08f),
                            Color.Transparent
                        )
                    ),
                    radius = this.size.minDimension * 0.48f
                )
            }
        }

        // Layer 1 (Bottom): Circular profile photo
        if (hasFrame) {
            Box(
                modifier = Modifier
                    .size(photoSize)
                    .zIndex(1f)
                    .clip(CircleShape)
                    .then(
                        if (photoBorderWidth > 0.dp && photoBorderColor != null) {
                            Modifier.border(photoBorderWidth, photoBorderColor, CircleShape)
                        } else {
                            Modifier
                        }
                    )
                    .background(Brush.linearGradient(palette)),
                contentAlignment = Alignment.Center
            ) {
                val photoModel = avatarUrl?.trim()?.takeIf { it.isNotBlank() }?.let { src ->
                    if (src.startsWith("http://") || src.startsWith("https://")) src else File(src)
                }
                if (photoModel != null) {
                    AsyncImage(
                        model = photoModel,
                        contentDescription = name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = initials,
                        color = colors.onGradient,
                        fontSize = (photoSize.value * 0.40f).sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            // Layer 2 (Top): Larger transparent-center frame overlay (Animated WebP or SVGA)
            val cleanFrameSource = svgaSource.trim()
            if (cleanFrameSource.endsWith(".svga", ignoreCase = true)) {
                SvgaFrameView(
                    svgaSource = cleanFrameSource,
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(2f)
                )
            } else {
                AnimatedWebpFrameOverlay(
                    assetFileName = cleanFrameSource,
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(2f)
                )
            }
        } else {
            val ringBorderWidth = if (photoBorderWidth > 0.dp) {
                photoBorderWidth
            } else {
                (size.value * 0.045f).coerceIn(1.5f, 3.5f).dp
            }
            val borderBrush = if (photoBorderColor != null) {
                SolidColor(photoBorderColor)
            } else {
                Brush.linearGradient(glowPalette)
            }
            Box(
                modifier = Modifier
                    .size(photoSize)
                    .zIndex(1f)
                    .clip(CircleShape)
                    .border(ringBorderWidth, borderBrush, CircleShape)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(palette)),
                contentAlignment = Alignment.Center
            ) {
                val photoModel = avatarUrl?.trim()?.takeIf { it.isNotBlank() }?.let { src ->
                    if (src.startsWith("http://") || src.startsWith("https://")) src else File(src)
                }
                if (photoModel != null) {
                    AsyncImage(
                        model = photoModel,
                        contentDescription = name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = initials,
                        color = colors.onGradient,
                        fontSize = (photoSize.value * 0.36f).sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }

        if (showOnlineDot) {
            val dotSize = (size.value * 0.20f).coerceIn(9f, 16f).dp
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .zIndex(3f)
                    .size(dotSize)
                    .background(AuraOnlineGreen, CircleShape)
                    .border(2.dp, colors.background, CircleShape)
            )
        }
    }
}
