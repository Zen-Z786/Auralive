package com.auralive.app.ui.components

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.Rect
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.view.View
import androidx.annotation.DrawableRes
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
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

private class CleanWebpFrameView(context: android.content.Context) : View(context) {
    private val bufferSize = 220
    private val offscreenBitmap = Bitmap.createBitmap(bufferSize, bufferSize, Bitmap.Config.ARGB_8888)
    private val offscreenCanvas = android.graphics.Canvas(offscreenBitmap)
    private val pixels = IntArray(bufferSize * bufferSize)
    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val dstRect = Rect()

    private var currentResId: Int = 0
    private var frameDrawable: Drawable? = null

    init {
        setBackgroundColor(android.graphics.Color.TRANSPARENT)
    }

    override fun verifyDrawable(who: Drawable): Boolean {
        return who === frameDrawable || super.verifyDrawable(who)
    }

    fun setDecodedDrawable(resId: Int, drawable: Drawable?) {
        if (currentResId == resId && frameDrawable === drawable) {
            if (isAttachedToWindow && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                (frameDrawable as? AnimatedImageDrawable)?.let { if (!it.isRunning) it.start() }
            }
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            (frameDrawable as? AnimatedImageDrawable)?.stop()
        }
        frameDrawable?.callback = null
        currentResId = resId
        frameDrawable = drawable
        drawable?.let { d ->
            d.callback = this
            d.setBounds(0, 0, bufferSize, bufferSize)
            if (isAttachedToWindow && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && d is AnimatedImageDrawable) {
                d.repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
                d.start()
            }
        }
        invalidate()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            (frameDrawable as? AnimatedImageDrawable)?.let { anim ->
                anim.repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
                if (!anim.isRunning) anim.start()
            }
        }
    }

    override fun onDetachedFromWindow() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            (frameDrawable as? AnimatedImageDrawable)?.stop()
        }
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: android.graphics.Canvas) {
        val d = frameDrawable ?: return
        if (width <= 0 || height <= 0) return

        offscreenCanvas.drawColor(android.graphics.Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
        d.setBounds(0, 0, bufferSize, bufferSize)
        d.draw(offscreenCanvas)

        offscreenBitmap.getPixels(pixels, 0, bufferSize, 0, 0, bufferSize, bufferSize)
        cleanFrameBackgroundPixels(pixels)
        offscreenBitmap.setPixels(pixels, 0, bufferSize, 0, 0, bufferSize, bufferSize)

        dstRect.set(0, 0, width, height)
        canvas.drawBitmap(offscreenBitmap, null, dstRect, bitmapPaint)
    }

    private fun cleanFrameBackgroundPixels(buf: IntArray) {
        for (i in buf.indices) {
            val px = buf[i]
            val a = (px ushr 24) and 0xFF
            if (a < 26) {
                buf[i] = 0
                continue
            }
            val r = (px ushr 16) and 0xFF
            val g = (px ushr 8) and 0xFF
            val b = px and 0xFF
            val maxChannel = maxOf(r, maxOf(g, b))
            val isDarkPurpleOrBlackBg =
                maxChannel <= 76 && g <= 38 && (a <= 190 || (b >= g + 8 && r <= 65))
            if (isDarkPurpleOrBlackBg) {
                buf[i] = 0
            }
        }
    }
}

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

    AndroidView(
        modifier = modifier,
        factory = { ctx -> CleanWebpFrameView(ctx) },
        update = { view ->
            view.setDecodedDrawable(resId, decodedDrawable)
        }
    )
}

@Composable
fun FramedAvatar(
    name: String,
    avatarIndex: Int,
    @DrawableRes frameDrawableRes: Int,
    modifier: Modifier = Modifier,
    size: Dp = 96.dp,
    showOnlineDot: Boolean = false,
    frameColors: List<Color>? = null,
    showRadialGlow: Boolean = true,
    onClick: (() -> Unit)? = null
) {
    val colors = AuraTheme.colors
    val palette = AvatarPalettes[avatarIndex.mod(AvatarPalettes.size)]
    val glowPalette = if (!frameColors.isNullOrEmpty()) frameColors else listOf(AuraPurple, AuraPink, AuraOrange)
    val initials = name.trim()
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercaseChar().toString() }
        .ifBlank { "AL" }

    // 62% centered profile photo, 100% frame overlay
    val innerSize = size * 0.62f

    Box(
        modifier = modifier
            .size(size)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        if (showRadialGlow) {
            val primaryGlow = glowPalette.firstOrNull() ?: AuraPurple
            val secondaryGlow = glowPalette.lastOrNull() ?: AuraPink
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primaryGlow.copy(alpha = if (colors.isDark) 0.34f else 0.24f),
                            secondaryGlow.copy(alpha = if (colors.isDark) 0.16f else 0.10f),
                            Color.Transparent
                        )
                    ),
                    radius = this.size.minDimension * 0.48f
                )
            }
        }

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
                fontSize = (innerSize.value * 0.40f).sp,
                fontWeight = FontWeight.ExtraBold
            )
        }

        AnimatedWebpFrameOverlay(
            resId = frameDrawableRes,
            glowColors = glowPalette,
            modifier = Modifier
                .fillMaxSize()
                .zIndex(1f)
        )

        if (showOnlineDot) {
            val dotSize = (size.value * 0.20f).coerceIn(10f, 16f).dp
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
fun GradientRingAvatar(
    name: String,
    avatarIndex: Int,
    modifier: Modifier = Modifier,
    size: Dp = 96.dp,
    showOnlineDot: Boolean = false,
    frameColors: List<Color>? = null,
    @DrawableRes frameDrawableRes: Int? = null,
    showRadialGlow: Boolean = true,
    onClick: (() -> Unit)? = null
) {
    if (frameDrawableRes != null) {
        FramedAvatar(
            name = name,
            avatarIndex = avatarIndex,
            frameDrawableRes = frameDrawableRes,
            modifier = modifier,
            size = size,
            showOnlineDot = showOnlineDot,
            frameColors = frameColors,
            showRadialGlow = showRadialGlow,
            onClick = onClick
        )
        return
    }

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

    val isFramePreview = category == com.auralive.app.data.ShopCategory.FRAME

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(if (isFramePreview) 126.dp else 106.dp)
            .then(
                if (isFramePreview) {
                    Modifier
                } else {
                    Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.statContainerBackground)
                        .border(1.dp, colors.cardBorder, RoundedCornerShape(14.dp))
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        when (category) {
            com.auralive.app.data.ShopCategory.FRAME -> {
                if (frameDrawableRes != null) {
                    FramedAvatar(
                        name = userName,
                        avatarIndex = avatarIndex,
                        frameDrawableRes = frameDrawableRes,
                        size = 110.dp,
                        frameColors = itemColors,
                        showRadialGlow = true
                    )
                } else {
                    GradientRingAvatar(
                        name = userName,
                        avatarIndex = avatarIndex,
                        size = 110.dp,
                        frameColors = itemColors
                    )
                }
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
