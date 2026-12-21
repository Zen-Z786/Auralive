package com.auralive.app.ui.components

import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.widget.ImageView
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import com.auralive.app.ui.theme.AuraHorizontalBrush
import com.auralive.app.ui.theme.AuraOnlineGreen
import com.auralive.app.ui.theme.AuraOrange
import com.auralive.app.ui.theme.AuraPink
import com.auralive.app.ui.theme.AuraPrimaryBrush
import com.auralive.app.ui.theme.AuraPurple
import com.auralive.app.ui.theme.AuraTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun AuraBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = AuraTheme.colors
    val alphaScale = colors.orbAlphaScale

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        Box(
            modifier = Modifier
                .size(260.dp)
                .offset(x = (-70).dp, y = (-50).dp)
                .blur(90.dp)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(AuraPurple.copy(alpha = 0.34f * alphaScale), Color.Transparent)
                    ),
                    shape = CircleShape
                )
        )
        Box(
            modifier = Modifier
                .size(240.dp)
                .align(Alignment.TopEnd)
                .offset(x = 80.dp, y = 90.dp)
                .blur(95.dp)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(AuraPink.copy(alpha = 0.28f * alphaScale), Color.Transparent)
                    ),
                    shape = CircleShape
                )
        )
        Box(
            modifier = Modifier
                .size(260.dp)
                .align(Alignment.BottomCenter)
                .offset(x = 40.dp, y = 90.dp)
                .blur(100.dp)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(AuraOrange.copy(alpha = 0.22f * alphaScale), Color.Transparent)
                    ),
                    shape = CircleShape
                )
        )
        content()
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    contentPadding: PaddingValues = PaddingValues(20.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = AuraTheme.colors
    val shape = RoundedCornerShape(cornerRadius)
    val borderBrush = if (colors.isDark) {
        Brush.linearGradient(
            colors = listOf(
                AuraPurple.copy(alpha = 0.55f),
                AuraPink.copy(alpha = 0.45f),
                AuraOrange.copy(alpha = 0.40f)
            )
        )
    } else {
        SolidColor(colors.cardBorder)
    }

    val shadowModifier = if (colors.cardShadowElevation > 0.dp) {
        Modifier.shadow(
            elevation = colors.cardShadowElevation,
            shape = shape,
            ambientColor = AuraPurple.copy(alpha = 0.14f),
            spotColor = AuraPurple.copy(alpha = 0.18f)
        )
    } else {
        Modifier
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(shadowModifier)
            .border(
                width = 1.dp,
                brush = borderBrush,
                shape = shape
            ),
        shape = shape,
        color = colors.cardBackground
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun AuraGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    val onGradientColor = AuraTheme.colors.onGradient

    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp),
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            disabledContainerColor = Color.Transparent,
            contentColor = onGradientColor
        ),
        contentPadding = PaddingValues(0.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = if (enabled) {
                        AuraHorizontalBrush
                    } else {
                        Brush.horizontalGradient(
                            listOf(
                                AuraPurple.copy(alpha = 0.45f),
                                AuraPink.copy(alpha = 0.45f)
                            )
                        )
                    },
                    shape = RoundedCornerShape(18.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (leadingIcon != null) {
                    leadingIcon()
                    Spacer(modifier = Modifier.width(10.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge,
                    color = onGradientColor
                )
            }
        }
    }
}

@Composable
fun AuraGlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    borderColor: Color = AuraTheme.colors.cardBorder,
    contentColor: Color = AuraTheme.colors.textPrimary,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    val colors = AuraTheme.colors
    val shape = RoundedCornerShape(16.dp)
    val shadowModifier = if (!colors.isDark) {
        Modifier.shadow(
            elevation = 3.dp,
            shape = shape,
            ambientColor = AuraPurple.copy(alpha = 0.10f),
            spotColor = AuraPurple.copy(alpha = 0.12f)
        )
    } else {
        Modifier
    }

    OutlinedButton(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .then(shadowModifier),
        shape = shape,
        border = BorderStroke(1.dp, borderColor),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = colors.cardBackground,
            contentColor = contentColor
        )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingIcon != null) {
                leadingIcon()
                Spacer(modifier = Modifier.width(10.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor
            )
        }
    }
}

@Composable
fun AuraInputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    errorText: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 4,
    leadingContent: (@Composable () -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    val colors = AuraTheme.colors

    Column(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(label) },
            placeholder = { Text(placeholder, color = colors.textMuted) },
            leadingIcon = leadingContent,
            isError = isError,
            singleLine = singleLine,
            minLines = minLines,
            maxLines = maxLines,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = colors.inputBackground,
                unfocusedContainerColor = colors.inputBackground,
                errorContainerColor = colors.error.copy(alpha = 0.08f),
                focusedBorderColor = colors.accentPink,
                unfocusedBorderColor = colors.cardBorder,
                errorBorderColor = colors.error,
                focusedTextColor = colors.textPrimary,
                unfocusedTextColor = colors.textPrimary,
                errorTextColor = colors.textPrimary,
                focusedLabelColor = colors.accentPink,
                unfocusedLabelColor = colors.textSecondary,
                errorLabelColor = colors.error,
                cursorColor = colors.accentOrange
            )
        )
        if (!errorText.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = errorText,
                color = colors.error,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(start = 6.dp)
            )
        }
    }
}

private val AvatarPalettes = listOf(
    listOf(Color(0xFF7C3AED), Color(0xFFEC4899)),
    listOf(Color(0xFFEC4899), Color(0xFFF97316)),
    listOf(Color(0xFF2563EB), Color(0xFF22D3EE)),
    listOf(Color(0xFF9333EA), Color(0xFFF59E0B)),
    listOf(Color(0xFF059669), Color(0xFF22D3EE)),
    listOf(Color(0xFFE11D48), Color(0xFF8B5CF6))
)

@Composable
fun AnimatedWebpFrameOverlay(
    @DrawableRes resId: Int,
    glowColors: List<Color>,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val decodedDrawable by produceState<Drawable?>(initialValue = null, key1 = resId) {
        value = withContext(Dispatchers.IO) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                try {
                    val source = ImageDecoder.createSource(context.resources, resId)
                    ImageDecoder.decodeDrawable(source)
                } catch (_: Exception) {
                    ContextCompat.getDrawable(context, resId)
                }
            } else {
                ContextCompat.getDrawable(context, resId)
            }
        }
    }

    val glowTransition = rememberInfiniteTransition(label = "webp_frame_glow_$resId")
    val glowAlpha by glowTransition.animateFloat(
        initialValue = 0.36f,
        targetValue = 0.80f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_alpha"
    )
    val glowScale by glowTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_scale"
    )

    val primaryGlow = glowColors.firstOrNull() ?: AuraPink
    val secondaryGlow = glowColors.lastOrNull() ?: AuraPurple

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        // Radiant animated glow behind & around the frame
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .scale(glowScale)
        ) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryGlow.copy(alpha = glowAlpha),
                        secondaryGlow.copy(alpha = glowAlpha * 0.55f),
                        Color.Transparent
                    )
                ),
                radius = size.minDimension * 0.50f
            )
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        primaryGlow.copy(alpha = glowAlpha * 0.85f),
                        secondaryGlow.copy(alpha = glowAlpha * 0.85f),
                        primaryGlow.copy(alpha = glowAlpha * 0.85f)
                    )
                ),
                radius = size.minDimension * 0.34f,
                style = Stroke(width = 3.dp.toPx())
            )
        }

        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                ImageView(ctx).apply {
                    scaleType = ImageView.ScaleType.FIT_CENTER
                    setBackgroundColor(android.graphics.Color.TRANSPARENT)
                }
            },
            update = { imageView ->
                val drawable = decodedDrawable
                if (drawable != null && imageView.drawable !== drawable) {
                    imageView.setImageDrawable(drawable)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && drawable is AnimatedImageDrawable) {
                        drawable.repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
                        drawable.start()
                    }
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    (imageView.drawable as? AnimatedImageDrawable)?.let { anim ->
                        if (!anim.isRunning) anim.start()
                    }
                }
            }
        )
    }
}

@Composable
fun GradientRingAvatar(
    name: String,
    avatarIndex: Int,
    modifier: Modifier = Modifier,
    size: Dp = 96.dp,
    showOnlineDot: Boolean = false,
    frameColors: List<Color>? = null,
    @DrawableRes frameDrawableRes: Int? = null,
    onClick: (() -> Unit)? = null
) {
    val colors = AuraTheme.colors
    val palette = AvatarPalettes[avatarIndex.mod(AvatarPalettes.size)]
    val glowPalette = if (!frameColors.isNullOrEmpty()) frameColors else listOf(AuraPurple, AuraPink, AuraOrange)
    val ringBrush = Brush.linearGradient(glowPalette)
    val initials = name.trim()
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercaseChar().toString() }
        .ifBlank { "AL" }

    Box(
        modifier = modifier
            .size(size)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        if (frameDrawableRes != null) {
            // Avatar photo centered inside the transparent circle of the frame
            val innerSize = size * 0.70f
            val overlaySize = size * 1.28f

            Box(
                modifier = Modifier
                    .size(innerSize)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(palette)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initials,
                    color = colors.onGradient,
                    fontSize = (innerSize.value * 0.38f).sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            AnimatedWebpFrameOverlay(
                resId = frameDrawableRes,
                glowColors = glowPalette,
                modifier = Modifier
                    .requiredSize(overlaySize)
                    .zIndex(1f)
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(ringBrush)
                    .padding(if (!frameColors.isNullOrEmpty()) 4.5.dp else 3.5.dp)
                    .clip(CircleShape)
                    .background(colors.background)
                    .padding(3.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(palette)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initials,
                    color = colors.onGradient,
                    fontSize = (size.value * 0.34f).sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        if (showOnlineDot) {
            val dotSize = (size.value * 0.24f).coerceIn(11f, 18f).dp
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .zIndex(2f)
                    .size(dotSize)
                    .background(AuraOnlineGreen, CircleShape)
                    .border(2.dp, colors.background, CircleShape)
            )
        }
    }
}

@Composable
fun FollowToggleButton(
    isFollowing: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AuraTheme.colors
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(50),
        color = if (isFollowing) Color.Transparent else Color.Transparent,
        border = if (isFollowing) BorderStroke(1.dp, colors.cardBorder) else null
    ) {
        Box(
            modifier = Modifier
                .then(
                    if (isFollowing) {
                        Modifier.background(colors.statContainerBackground, RoundedCornerShape(50))
                    } else {
                        Modifier.background(AuraHorizontalBrush, RoundedCornerShape(50))
                    }
                )
                .padding(horizontal = 16.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (isFollowing) "Following" else "Follow",
                color = if (isFollowing) colors.textPrimary else colors.onGradient,
                style = MaterialTheme.typography.labelLarge,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun AuraTagPill(
    text: String,
    modifier: Modifier = Modifier,
    accentColor: Color = AuraTheme.colors.accentCyan
) {
    val colors = AuraTheme.colors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = accentColor.copy(alpha = if (colors.isDark) 0.14f else 0.10f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f))
    ) {
        Text(
            text = text,
            color = colors.textPrimary,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
fun ShopItemVisualPreview(
    category: com.auralive.app.data.ShopCategory,
    emoji: String,
    previewLabel: String,
    itemColors: List<Color>,
    userName: String,
    avatarIndex: Int,
    modifier: Modifier = Modifier,
    @DrawableRes frameDrawableRes: Int? = null
) {
    val colors = AuraTheme.colors
    val brush = Brush.horizontalGradient(itemColors)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(106.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(colors.statContainerBackground)
            .border(1.dp, colors.cardBorder, RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center
    ) {
        when (category) {
            com.auralive.app.data.ShopCategory.FRAME -> {
                GradientRingAvatar(
                    name = userName,
                    avatarIndex = avatarIndex,
                    size = 72.dp,
                    frameColors = itemColors,
                    frameDrawableRes = frameDrawableRes
                )
            }
            com.auralive.app.data.ShopCategory.ENTRY -> {
                Box(
                    modifier = Modifier
                        .padding(horizontal = 10.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(50))
                        .background(brush)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$emoji $previewLabel",
                        color = colors.onGradient,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
            com.auralive.app.data.ShopCategory.CHAT_BUBBLE -> {
                Box(
                    modifier = Modifier
                        .padding(horizontal = 14.dp)
                        .clip(
                            RoundedCornerShape(
                                topStart = 14.dp,
                                topEnd = 14.dp,
                                bottomStart = 14.dp,
                                bottomEnd = 4.dp
                            )
                        )
                        .background(brush)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Namaste! $emoji",
                        color = colors.onGradient,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            com.auralive.app.data.ShopCategory.SPECIAL_UID -> {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(brush)
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "UID: $previewLabel",
                        color = colors.onGradient,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
            com.auralive.app.data.ShopCategory.PROP -> {
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .clip(CircleShape)
                        .background(brush.let { Brush.radialGradient(itemColors) }),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = emoji,
                        fontSize = 28.sp
                    )
                }
            }
        }
    }
}
