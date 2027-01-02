package com.auralive.app.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.media.MediaMetadataRetriever
import android.os.Build
import java.io.File
import kotlin.math.max
import kotlin.math.min
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.auralive.app.data.AppIconManager
import com.auralive.app.data.ProfileStoreData
import com.auralive.app.data.R2LevelAsset
import com.auralive.app.data.R2VipAsset
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.rememberLottieComposition
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import coil.decode.SvgDecoder
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import com.auralive.app.ui.theme.AuraHorizontalBrush
import com.auralive.app.ui.theme.AuraOnlineGreen
import com.auralive.app.ui.theme.AuraOrange
import com.auralive.app.ui.theme.AuraPink
import com.auralive.app.ui.theme.AuraPrimaryBrush
import com.auralive.app.ui.theme.AuraPurple
import com.auralive.app.ui.theme.AuraTheme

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
    backgroundContent: (@Composable BoxScope.() -> Unit)? = null,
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
        Box(modifier = Modifier.fillMaxWidth()) {
            backgroundContent?.invoke(this)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(contentPadding),
                content = content
            )
        }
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
    trailingContent: (@Composable () -> Unit)? = null,
    visualTransformation: androidx.compose.ui.text.input.VisualTransformation = androidx.compose.ui.text.input.VisualTransformation.None,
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
            trailingIcon = trailingContent,
            visualTransformation = visualTransformation,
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

private object AuraFrameImageLoader {
    @Volatile
    private var instance: ImageLoader? = null

    fun get(context: Context): ImageLoader {
        return instance ?: synchronized(this) {
            instance ?: ImageLoader.Builder(context.applicationContext)
                .components {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        add(ImageDecoderDecoder.Factory())
                    } else {
                        add(GifDecoder.Factory())
                    }
                    add(SvgDecoder.Factory())
                }
                .build()
                .also { instance = it }
        }
    }
}

@Composable
fun AnimatedWebpFrameOverlay(
    assetFileName: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val imageLoader = remember(context) { AuraFrameImageLoader.get(context) }
    val cleanSource = assetFileName.trim()
    val modelData = remember(cleanSource) {
        when {
            cleanSource.startsWith("http://", ignoreCase = true) ||
                cleanSource.startsWith("https://", ignoreCase = true) ||
                cleanSource.startsWith("file://", ignoreCase = true) ||
                cleanSource.startsWith("content://", ignoreCase = true) -> cleanSource
            cleanSource.startsWith("/") -> java.io.File(cleanSource)
            else -> "file:///android_asset/${cleanSource.removePrefix("assets/")}"
        }
    }
    val request = remember(context, modelData) {
        ImageRequest.Builder(context)
            .data(modelData)
            .allowHardware(false)
            .build()
    }

    AsyncImage(
        model = request,
        imageLoader = imageLoader,
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = modifier
    )
}

@Composable
fun FramedAvatar(
    name: String,
    avatarIndex: Int,
    frameAssetName: String,
    modifier: Modifier = Modifier,
    size: Dp = 96.dp,
    showOnlineDot: Boolean = false,
    frameColors: List<Color>? = null,
    showRadialGlow: Boolean = true,
    avatarUrl: String? = null,
    onClick: (() -> Unit)? = null
) {
    AvatarWithFrame(
        name = name,
        avatarIndex = avatarIndex,
        svgaSource = frameAssetName,
        modifier = modifier,
        size = size,
        showOnlineDot = showOnlineDot,
        frameColors = frameColors,
        showRadialGlow = showRadialGlow,
        avatarUrl = avatarUrl,
        onClick = onClick
    )
}

@Composable
fun GradientRingAvatar(
    name: String,
    avatarIndex: Int,
    modifier: Modifier = Modifier,
    size: Dp = 96.dp,
    showOnlineDot: Boolean = false,
    frameColors: List<Color>? = null,
    frameAssetName: String? = null,
    showRadialGlow: Boolean = true,
    avatarUrl: String? = null,
    onClick: (() -> Unit)? = null
) {
    if (!frameAssetName.isNullOrBlank()) {
        FramedAvatar(
            name = name,
            avatarIndex = avatarIndex,
            frameAssetName = frameAssetName,
            modifier = modifier,
            size = size,
            showOnlineDot = showOnlineDot,
            frameColors = frameColors,
            showRadialGlow = showRadialGlow,
            avatarUrl = avatarUrl,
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
            val photoModel = avatarUrl?.trim()?.takeIf { it.isNotBlank() }?.let { src ->
                if (src.startsWith("http://") || src.startsWith("https://")) src else java.io.File(src)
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
    frameAssetName: String? = null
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
                AvatarWithFrame(
                    name = userName,
                    avatarIndex = avatarIndex,
                    svgaSource = frameAssetName,
                    size = 110.dp,
                    frameColors = itemColors,
                    showRadialGlow = true
                )
            }
            com.auralive.app.data.ShopCategory.ENTRY -> {
                val asset = frameAssetName?.trim().orEmpty()
                val context = LocalContext.current
                var playingEntry by remember(asset) { mutableStateOf(false) }
                if (asset.isNotEmpty()) {
                    val isMp4 = asset.endsWith(".mp4", ignoreCase = true) ||
                        asset.endsWith(".webm", ignoreCase = true) ||
                        asset.endsWith(".m4v", ignoreCase = true)
                    val isSvga = asset.endsWith(".svga", ignoreCase = true)
                    var resolvedLocalPath by remember(asset) { mutableStateOf<String?>(null) }
                    LaunchedEffect(asset, isMp4) {
                        if (isMp4) {
                            resolvedLocalPath = RoomEntryVideoPrefetcher.cachedPath(context, asset)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(92.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { playingEntry = true },
                        contentAlignment = Alignment.Center
                    ) {
                        if (playingEntry) {
                            if (isMp4) {
                                AlphaMaskMp4Player(
                                    mp4Source = resolvedLocalPath ?: asset,
                                    fallbackEmoji = emoji,
                                    withAudio = true,
                                    isLooping = false,
                                    scaleMode = AlphaVideoScaleMode.FIT,
                                    modifier = Modifier.fillMaxSize(),
                                    onFinished = { playingEntry = false }
                                )
                            } else if (isSvga) {
                                SvgaFrameView(
                                    svgaSource = asset,
                                    loops = 1,
                                    onFinished = { playingEntry = false },
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                AsyncImage(
                                    model = asset,
                                    contentDescription = previewLabel,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        } else {
                            when {
                                isMp4 -> {
                                    EntryVideoThumbImage(
                                        videoUrl = asset,
                                        fallbackEmoji = emoji,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                isSvga -> {
                                    SvgaStaticIcon(
                                        svgaSource = asset,
                                        fallbackEmoji = emoji,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                else -> {
                                    AsyncImage(
                                        model = asset,
                                        contentDescription = previewLabel,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(4.dp)
                                    .size(22.dp)
                                    .background(Color.Black.copy(alpha = 0.6f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                androidx.compose.material3.Icon(
                                    imageVector = androidx.compose.material.icons.Icons.Rounded.PlayArrow,
                                    contentDescription = "Play entry preview",
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                } else {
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
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            com.auralive.app.data.ShopCategory.CHAT_BUBBLE -> {
                val asset = frameAssetName?.trim().orEmpty()
                if (asset.isNotEmpty() && asset.endsWith(".svga", ignoreCase = true)) {
                    SvgaFrameView(svgaSource = asset, modifier = Modifier.size(92.dp))
                } else if (asset.startsWith("http://", true) || asset.startsWith("https://", true)) {
                    val context = LocalContext.current
                    AsyncImage(
                        model = asset,
                        imageLoader = remember(context) { AuraFrameImageLoader.get(context) },
                        contentDescription = previewLabel,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(92.dp)
                    )
                } else {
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
                            text = "Hello! $emoji",
                            color = colors.onGradient,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            com.auralive.app.data.ShopCategory.SPECIAL_UID -> {
                val asset = frameAssetName?.trim().orEmpty()
                if (asset.startsWith("http://", true) || asset.startsWith("https://", true)) {
                    Box(contentAlignment = Alignment.Center) {
                        AsyncImage(
                            model = asset,
                            contentDescription = previewLabel,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(86.dp)
                        )
                    }
                } else {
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
            }
            com.auralive.app.data.ShopCategory.GIFT_PATTI -> {
                val asset = frameAssetName?.trim().orEmpty()
                if (asset.isNotEmpty() && asset.endsWith(".svga", ignoreCase = true)) {
                    SvgaFrameView(svgaSource = asset, modifier = Modifier.fillMaxSize())
                } else if (asset.startsWith("http://", true) || asset.startsWith("https://", true)) {
                    AsyncImage(
                        model = asset,
                        contentDescription = previewLabel,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize().padding(6.dp)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 8.dp)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(50))
                            .background(brush)
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$emoji $previewLabel",
                            color = colors.onGradient,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            com.auralive.app.data.ShopCategory.PROFILE_CARD -> {
                val asset = frameAssetName?.trim().orEmpty()
                when {
                    asset.endsWith(".mp4", ignoreCase = true) ||
                        asset.endsWith(".webm", ignoreCase = true) ||
                        asset.endsWith(".m4v", ignoreCase = true) -> {
                        EntryVideoThumbImage(
                            videoUrl = asset,
                            fallbackEmoji = emoji,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(14.dp))
                        )
                    }
                    asset.endsWith(".svga", ignoreCase = true) -> {
                        SvgaStaticIcon(
                            svgaSource = asset,
                            fallbackEmoji = emoji,
                            fallbackFontSize = 28.sp,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    asset.startsWith("http://", true) || asset.startsWith("https://", true) -> {
                        AsyncImage(
                            model = asset,
                            contentDescription = previewLabel,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize().padding(6.dp)
                        )
                    }
                    else -> {
                        Box(
                            modifier = Modifier
                                .size(78.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(brush),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = "$emoji $previewLabel", color = colors.onGradient, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            com.auralive.app.data.ShopCategory.WALLPAPER,
            com.auralive.app.data.ShopCategory.VIP,
            com.auralive.app.data.ShopCategory.GIFT,
            com.auralive.app.data.ShopCategory.PROP -> {
                val asset = frameAssetName?.trim().orEmpty()
                if (asset.startsWith("http", ignoreCase = true)) {
                    AsyncImage(
                        model = asset,
                        contentDescription = previewLabel,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(14.dp))
                    )
                } else {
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
}

private val entryThumbCache = ConcurrentHashMap<String, ImageBitmap>()

private fun extractAlphaMaskedThumb(raw: Bitmap, layout: AlphaVideoLayout): Bitmap {
    val w = raw.width
    val h = raw.height
    val rgb = layout.rgbRect
    val alpha = layout.alphaRect ?: return raw

    val rx = (rgb.left * w).toInt().coerceIn(0, (w - 2).coerceAtLeast(0))
    val ry = (rgb.top * h).toInt().coerceIn(0, (h - 2).coerceAtLeast(0))
    val rw = (rgb.width * w).toInt().coerceIn(1, w - rx)
    val rh = (rgb.height * h).toInt().coerceIn(1, h - ry)

    val ax0 = (alpha.left * w).toInt().coerceIn(0, w - 1)
    val ay0 = (alpha.top * h).toInt().coerceIn(0, h - 1)
    val aw = (alpha.width * w).toInt().coerceIn(1, w - ax0)
    val ah = (alpha.height * h).toInt().coerceIn(1, h - ay0)

    val srcPixels = IntArray(w * h)
    raw.getPixels(srcPixels, 0, w, 0, 0, w, h)
    val outPixels = IntArray(rw * rh)

    for (y in 0 until rh) {
        val srcY = ry + y
        val aY = (ay0 + (y.toLong() * ah.toLong() / rh.toLong()).toInt()).coerceIn(0, h - 1)
        val rgbRow = srcY * w
        val alphaRow = aY * w
        val outRow = y * rw
        for (x in 0 until rw) {
            val srcX = rx + x
            val aX = (ax0 + (x.toLong() * aw.toLong() / rw.toLong()).toInt()).coerceIn(0, w - 1)
            val rgbPx = srcPixels[rgbRow + srcX]
            val alphaPx = srcPixels[alphaRow + aX]
            val rawA = (alphaPx shr 8) and 0xFF
            val a = (((rawA - 6).coerceAtLeast(0)) * 255 / 243).coerceIn(0, 255)
            outPixels[outRow + x] = (a shl 24) or (rgbPx and 0x00FFFFFF)
        }
    }
    return Bitmap.createBitmap(outPixels, rw, rh, Bitmap.Config.ARGB_8888)
}

@Composable
internal fun EntryVideoThumbImage(
    videoUrl: String,
    fallbackEmoji: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val cleanUrl = videoUrl.trim()
    val cacheKey = "v2_alpha:$cleanUrl"
    var thumb by remember(cacheKey) { mutableStateOf(entryThumbCache[cacheKey]) }

    LaunchedEffect(cacheKey) {
        if (thumb == null && cleanUrl.isNotEmpty()) {
            val loaded = withContext(Dispatchers.IO) {
                var retriever: MediaMetadataRetriever? = null
                try {
                    val localPath = RoomEntryVideoPrefetcher.cachedPath(context, cleanUrl)
                        ?: RoomEntryVideoPrefetcher.downloadNow(context, cleanUrl)
                    retriever = MediaMetadataRetriever()
                    if (localPath != null) {
                        retriever.setDataSource(localPath)
                    } else {
                        retriever.setDataSource(
                            cleanUrl,
                            mapOf("User-Agent" to "Mozilla/5.0 (Linux; Android) AuraLive/1.0")
                        )
                    }
                    val durMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                        ?.toLongOrNull() ?: 0L
                    val targetUs = if (durMs > 600L) durMs * 450L else 1_000_000L
                    val rawBmp = retriever.getFrameAtTime(targetUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                        ?: retriever.getFrameAtTime(1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                        ?: retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                        ?: return@withContext null

                    val localFile = localPath?.let { File(it) }?.takeIf { it.exists() && it.length() > 0L }
                    val finalBmp = if (localFile != null) {
                        val layout = AlphaVideoLayoutDetector.detect(context, localFile)
                        if (layout.hasAlphaMask && layout.alphaRect != null) {
                            extractAlphaMaskedThumb(rawBmp, layout).also {
                                if (it !== rawBmp) rawBmp.recycle()
                            }
                        } else {
                            rawBmp
                        }
                    } else {
                        rawBmp
                    }
                    finalBmp.asImageBitmap()
                } catch (_: Throwable) {
                    null
                } finally {
                    try {
                        retriever?.release()
                    } catch (_: Throwable) {
                    }
                }
            }
            if (loaded != null) {
                entryThumbCache[cacheKey] = loaded
                thumb = loaded
            }
        }
    }

    val ready = thumb
    if (ready != null) {
        Image(
            bitmap = ready,
            contentDescription = "Entry preview",
            contentScale = ContentScale.Fit,
            modifier = modifier
        )
    } else {
        Text(text = fallbackEmoji, fontSize = 34.sp)
    }
}

/** Tier color palette matching Wealth Level 0..200 progression. */
fun wealthTierColors(level: Int): List<Color> = when (level.coerceIn(0, 200)) {
    0 -> listOf(Color(0xFF64748B), Color(0xFF334155), Color(0xFFCBD5E1))
    in 1..9 -> listOf(Color(0xFF92701E), Color(0xFF4E3809), Color(0xFFFDE68A))
    in 10..19 -> listOf(Color(0xFF8E4022), Color(0xFF4A1D0E), Color(0xFFFDBA74))
    in 20..29 -> listOf(Color(0xFF234E8C), Color(0xFF102850), Color(0xFF93C5FD))
    in 30..39 -> listOf(Color(0xFF0E7490), Color(0xFF083344), Color(0xFF67E8F9))
    in 40..59 -> listOf(Color(0xFF0D9488), Color(0xFF115E59), Color(0xFF5EEAD4))
    in 60..79 -> listOf(Color(0xFF059669), Color(0xFF064E3B), Color(0xFF6EE7B7))
    in 80..99 -> listOf(Color(0xFF65A30D), Color(0xFF365314), Color(0xFFBEF264))
    in 100..119 -> listOf(Color(0xFFD97706), Color(0xFF78350F), Color(0xFFFDE047))
    in 120..139 -> listOf(Color(0xFFDC2626), Color(0xFF7F1D1D), Color(0xFFFCA5A5))
    in 140..159 -> listOf(Color(0xFF9333EA), Color(0xFF581C87), Color(0xFFD8B4FE))
    in 160..179 -> listOf(Color(0xFF16A34A), Color(0xFF14532D), Color(0xFF86EFAC))
    in 180..199 -> listOf(Color(0xFF2563EB), Color(0xFF1E3A8A), Color(0xFF93C5FD))
    else -> listOf(Color(0xFFE11D48), Color(0xFF881337), Color(0xFFFFD700))
}

/**
 * Displays the user's Wealth Level badge fetched from Cloudflare R2 (`level/level_icon/`)
 * with a matching tier-colored emblem fallback when no remote file is uploaded for [level].
 */
@Composable
fun WealthLevelIconBadge(
    level: Int,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    showNumber: Boolean = true,
    assetOverride: R2LevelAsset? = null
) {
    val cleanLevel = level.coerceIn(0, 200)
    val catalogRev = ProfileStoreData.catalogRevision
    val levelAsset = assetOverride ?: remember(cleanLevel, catalogRev) {
        ProfileStoreData.levelIconAssetFor(cleanLevel)
    }
    val h = if (compact) 18.dp else 24.dp
    val w = if (compact) 46.dp else 62.dp

    if (levelAsset != null && levelAsset.url.isNotBlank()) {
        Box(
            modifier = modifier.height(h).widthIn(min = w, max = if (compact) 58.dp else 78.dp),
            contentAlignment = Alignment.Center
        ) {
            val cleanUrl = levelAsset.url.substringBefore('?').lowercase()
            if (cleanUrl.endsWith(".svga")) {
                SvgaStaticIcon(
                    svgaSource = levelAsset.url,
                    fallbackEmoji = "$cleanLevel",
                    fallbackFontSize = if (compact) 9.sp else 11.sp,
                    modifier = Modifier.matchParentSize()
                )
            } else {
                AsyncImage(
                    model = levelAsset.url,
                    contentDescription = "Lv.$cleanLevel Icon",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.matchParentSize()
                )
            }
            if (showNumber) {
                Text(
                    text = "$cleanLevel",
                    color = Color.White,
                    fontSize = if (compact) 9.sp else 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    style = androidx.compose.ui.text.TextStyle(
                        shadow = androidx.compose.ui.graphics.Shadow(
                            color = Color.Black.copy(alpha = 0.85f),
                            offset = androidx.compose.ui.geometry.Offset(0f, 1f),
                            blurRadius = 3f
                        )
                    ),
                    modifier = Modifier.padding(start = if (compact) 13.dp else 18.dp, end = 4.dp)
                )
            }
        }
    } else {
        val tierPalette = remember(cleanLevel) { wealthTierColors(cleanLevel) }
        val leftColor = tierPalette[0]
        val rightColor = tierPalette[1]
        val rimColor = tierPalette[2]
        Row(
            modifier = modifier
                .height(h)
                .background(
                    Brush.horizontalGradient(listOf(leftColor, rightColor)),
                    RoundedCornerShape(50)
                )
                .border(0.9.dp, rimColor.copy(alpha = 0.85f), RoundedCornerShape(50))
                .padding(horizontal = if (compact) 6.dp else 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(if (compact) 10.dp else 13.dp)
                    .background(rimColor.copy(alpha = 0.28f), CircleShape)
                    .border(0.8.dp, rimColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "▲",
                    color = rimColor,
                    fontSize = if (compact) 6.sp else 7.sp,
                    fontWeight = FontWeight.Black
                )
            }
            Text(
                text = if (showNumber) "$cleanLevel" else "Lv.$cleanLevel",
                color = Color.White,
                fontSize = if (compact) 9.sp else 11.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
        }
    }
}

/**
 * Displays the user's active VIP nameplate fetched automatically from Cloudflare R2 (`vip/nameplate/`),
 * with a clean Royal Gold fallback pill if no image/SVGA is uploaded yet for [vipLevel].
 */
@Composable
fun VipNameplateBadge(
    vipLevel: Int,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    if (vipLevel !in 1..7) return
    val catalogRev = ProfileStoreData.catalogRevision
    val nameplateUrl = remember(vipLevel, catalogRev) {
        ProfileStoreData.vipNameplateUrlFor(vipLevel)
            ?: ProfileStoreData.vipBadgeUrlFor(vipLevel)
    }
    if (!nameplateUrl.isNullOrBlank()) {
        val h = if (compact) 16.dp else 24.dp
        val maxW = if (compact) 56.dp else 88.dp
        if (nameplateUrl.substringBefore('?').lowercase().endsWith(".svga")) {
            SvgaStaticIcon(
                svgaSource = nameplateUrl,
                fallbackEmoji = "VIP$vipLevel",
                fallbackFontSize = if (compact) 8.sp else 10.sp,
                modifier = modifier.height(h).widthIn(min = h, max = maxW)
            )
        } else {
            AsyncImage(
                model = nameplateUrl,
                contentDescription = "VIP $vipLevel Nameplate",
                contentScale = ContentScale.Fit,
                modifier = modifier.height(h).widthIn(min = h, max = maxW)
            )
        }
    } else {
        Box(
            modifier = modifier
                .background(
                    Brush.horizontalGradient(listOf(Color(0xFF3B1A00), Color(0xFF78350F))),
                    RoundedCornerShape(50)
                )
                .border(0.8.dp, Color(0xFFFFD700), RoundedCornerShape(50))
                .padding(horizontal = if (compact) 5.dp else 8.dp, vertical = if (compact) 1.dp else 2.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "👑 VIP$vipLevel",
                color = Color(0xFFFFEB3B),
                fontSize = if (compact) 8.sp else 10.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
        }
    }
}

/**
 * Renders any VIP R2 visual asset (`video` alpha-mask/normal MP4, `svga`, or `image`) as an
 * animated background layer for profile cards and profile wall covers.
 */
@Composable
fun VipAssetVisualLayer(
    asset: R2VipAsset?,
    modifier: Modifier = Modifier,
    scaleMode: AlphaVideoScaleMode = AlphaVideoScaleMode.CENTER_CROP,
    withAudio: Boolean = false,
    scrimAlpha: Float = 0.24f
) {
    if (asset == null || asset.url.isBlank()) return
    Box(modifier = modifier.clipToBounds()) {
        when (asset.mediaType) {
            "video" -> {
                AlphaMaskMp4Player(
                    mp4Source = asset.url,
                    fallbackEmoji = "",
                    withAudio = withAudio,
                    isLooping = true,
                    scaleMode = scaleMode,
                    modifier = Modifier.fillMaxSize()
                )
            }
            "svga" -> {
                SvgaFrameView(
                    svgaSource = asset.url,
                    loops = 0,
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                AsyncImage(
                    model = asset.url,
                    contentDescription = asset.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        if (scrimAlpha > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = scrimAlpha))
            )
        }
    }
}

/**
 * Renders a dynamically installed app icon from Cloudflare `app_icon/` cached privately in
 * internal storage via [AppIconManager], falling back seamlessly to [fallbackVector].
 */
@Composable
fun DynamicAppIcon(
    slotKey: String,
    fallbackVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    aliases: List<String> = emptyList(),
    tint: Color = LocalContentColor.current,
    contentScale: ContentScale = ContentScale.Fit,
    remoteModifier: Modifier? = null
) {
    val rev = AppIconManager.iconRevision
    val cached = remember(slotKey, aliases, rev) {
        AppIconManager.resolve(slotKey, aliases)
    }
    if (cached != null) {
        val activeModifier = remoteModifier ?: modifier
        val context = LocalContext.current
        when (cached.mediaType) {
            "svga" -> {
                SvgaFrameView(
                    svgaSource = cached.file.absolutePath,
                    loops = 0,
                    modifier = activeModifier
                )
            }
            "lottie" -> {
                val composition by rememberLottieComposition(
                    LottieCompositionSpec.File(cached.file.absolutePath)
                )
                if (composition != null) {
                    LottieAnimation(
                        composition = composition,
                        iterations = LottieConstants.IterateForever,
                        modifier = activeModifier
                    )
                } else {
                    Icon(
                        imageVector = fallbackVector,
                        contentDescription = contentDescription,
                        tint = tint,
                        modifier = modifier
                    )
                }
            }
            else -> {
                val request = remember(cached.file.absolutePath, cached.mediaType, cached.size, cached.trimVer) {
                    ImageRequest.Builder(context)
                        .data(cached.file)
                        .apply {
                            if (cached.mediaType == "svg") {
                                decoderFactory(SvgDecoder.Factory())
                            } else {
                                decoderFactory(
                                    if (Build.VERSION.SDK_INT >= 28) ImageDecoderDecoder.Factory()
                                    else GifDecoder.Factory()
                                )
                            }
                        }
                        .crossfade(false)
                        .build()
                }
                AsyncImage(
                    model = request,
                    contentDescription = contentDescription,
                    contentScale = contentScale,
                    modifier = activeModifier
                )
            }
        }
    } else {
        Icon(
            imageVector = fallbackVector,
            contentDescription = contentDescription,
            tint = tint,
            modifier = modifier
        )
    }
}

private data class TrimmedNameplateData(
    val imageBitmap: ImageBitmap,
    val aspectRatio: Float,
    val isLightSurface: Boolean
)

private val trimmedNameplateCache = ConcurrentHashMap<String, TrimmedNameplateData>()

private suspend fun loadTrimmedNameplate(
    context: Context,
    url: String
): TrimmedNameplateData? = withContext(Dispatchers.IO) {
    trimmedNameplateCache[url]?.let { return@withContext it }
    runCatching {
        val loader = ImageLoader(context)
        val req = ImageRequest.Builder(context)
            .data(url)
            .allowHardware(false)
            .size(1200, 480)
            .build()
        val result = loader.execute(req) as? SuccessResult ?: return@withContext null
        val src = (result.drawable as? BitmapDrawable)?.bitmap ?: return@withContext null
        val w = src.width
        val h = src.height
        if (w <= 2 || h <= 2) return@withContext null

        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)
        var minX = w
        var minY = h
        var maxX = -1
        var maxY = -1
        for (y in 0 until h) {
            val row = y * w
            for (x in 0 until w) {
                val a = (pixels[row + x] ushr 24) and 0xFF
                if (a > 12) {
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                }
            }
        }
        val cropX: Int
        val cropY: Int
        val cropW: Int
        val cropH: Int
        if (maxX >= minX && maxY >= minY) {
            cropX = minX
            cropY = minY
            cropW = (maxX - minX + 1).coerceAtLeast(1)
            cropH = (maxY - minY + 1).coerceAtLeast(1)
        } else {
            cropX = 0
            cropY = 0
            cropW = w
            cropH = h
        }
        val cropped = if (cropX == 0 && cropY == 0 && cropW == w && cropH == h) {
            src
        } else {
            Bitmap.createBitmap(src, cropX, cropY, cropW, cropH)
        }

        // Sample inner center window of the plaque to adapt text contrast cleanly
        var lumaSum = 0.0
        var lumaCount = 0
        val sx0 = cropX + (cropW * 0.30f).toInt()
        val sx1 = cropX + (cropW * 0.70f).toInt()
        val sy0 = cropY + (cropH * 0.35f).toInt()
        val sy1 = cropY + (cropH * 0.65f).toInt()
        for (y in sy0..sy1 step 4) {
            val row = y.coerceIn(0, h - 1) * w
            for (x in sx0..sx1 step 4) {
                val px = pixels[row + x.coerceIn(0, w - 1)]
                val a = (px ushr 24) and 0xFF
                if (a > 120) {
                    val r = ((px ushr 16) and 0xFF) / 255.0
                    val g = ((px ushr 8) and 0xFF) / 255.0
                    val b = (px and 0xFF) / 255.0
                    lumaSum += 0.299 * r + 0.587 * g + 0.114 * b
                    lumaCount++
                }
            }
        }
        val isLight = if (lumaCount > 0) (lumaSum / lumaCount) > 0.52 else false
        val out = TrimmedNameplateData(
            imageBitmap = cropped.asImageBitmap(),
            aspectRatio = (cropW.toFloat() / cropH.toFloat()).coerceIn(2.6f, 6.0f),
            isLightSurface = isLight
        )
        trimmedNameplateCache[url] = out
        out
    }.getOrNull()
}

/**
 * Renders the Family Nameplate Badge using the nameplate graphic uploaded to Cloudflare R2
 * (`family/nameplate/` or `family/`) with the dynamic [familyName] text overlaid cleanly inside
 * the inner plate window, trimming transparent margins and auto-fitting the text.
 */
@Composable
fun FamilyNameplateBadge(
    familyName: String,
    familyLevel: Int = 1,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val cleanName = familyName.trim()
    if (cleanName.isBlank()) return

    val context = LocalContext.current
    val catalogRev = ProfileStoreData.catalogRevision
    val nameplateAsset = remember(familyLevel, catalogRev) {
        ProfileStoreData.familyNameplateAssetFor(familyLevel)
    }

    val badgeHeight = if (compact) 30.dp else 42.dp
    val clickModifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier

    if (nameplateAsset != null && nameplateAsset.url.isNotBlank()) {
        val isSvga = nameplateAsset.mediaType == "svga"
        var trimmed by remember(nameplateAsset.url, isSvga) {
            mutableStateOf(if (isSvga) null else trimmedNameplateCache[nameplateAsset.url])
        }
        if (!isSvga) {
            LaunchedEffect(nameplateAsset.url) {
                if (trimmed == null) {
                    trimmed = loadTrimmedNameplate(context, nameplateAsset.url)
                }
            }
        }

        val ratio = trimmed?.aspectRatio ?: 4.8f
        val plateWidth = (badgeHeight * ratio).let { raw ->
            if (compact) raw.coerceIn(136.dp, 172.dp) else raw.coerceIn(184.dp, 240.dp)
        }
        val startPad = plateWidth * 0.17f
        val endPad = plateWidth * 0.19f
        val vertPad = badgeHeight * 0.16f

        val baseFontSp = if (compact) 10f else 12.5f
        var fittedFontSp by remember(cleanName, compact, plateWidth) { mutableFloatStateOf(baseFontSp) }
        val isLight = trimmed?.isLightSurface == true

        Box(
            modifier = modifier
                .size(width = plateWidth, height = badgeHeight)
                .then(clickModifier),
            contentAlignment = Alignment.Center
        ) {
            when {
                isSvga -> {
                    SvgaFrameView(
                        svgaSource = nameplateAsset.url,
                        loops = 0,
                        modifier = Modifier.matchParentSize()
                    )
                }
                trimmed != null -> {
                    Image(
                        bitmap = trimmed!!.imageBitmap,
                        contentDescription = cleanName,
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier.matchParentSize()
                    )
                }
                else -> {
                    AsyncImage(
                        model = nameplateAsset.url,
                        contentDescription = cleanName,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.matchParentSize()
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = startPad, end = endPad, top = vertPad, bottom = vertPad),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = cleanName,
                    style = TextStyle(
                        color = if (isLight) Color(0xFF3E1907) else Color.White,
                        fontSize = fittedFontSp.sp,
                        fontWeight = FontWeight.ExtraBold,
                        shadow = if (isLight) {
                            Shadow(
                                color = Color(0xFFFFF8E7).copy(alpha = 0.65f),
                                offset = Offset(0f, 1f),
                                blurRadius = 2f
                            )
                        } else {
                            Shadow(
                                color = Color.Black.copy(alpha = 0.85f),
                                offset = Offset(0f, 1.5f),
                                blurRadius = 4f
                            )
                        }
                    ),
                    textAlign = TextAlign.Center,
                    softWrap = false,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    onTextLayout = { result ->
                        if (result.didOverflowWidth && fittedFontSp > 7.5f) {
                            fittedFontSp = (fittedFontSp - 0.5f).coerceAtLeast(7.5f)
                        }
                    }
                )
            }
        }
    } else {
        Surface(
            modifier = modifier
                .height(if (compact) 24.dp else 28.dp)
                .widthIn(min = if (compact) 76.dp else 90.dp, max = if (compact) 168.dp else 210.dp)
                .then(clickModifier),
            shape = RoundedCornerShape(
                topStart = 12.dp,
                bottomStart = 12.dp,
                topEnd = 14.dp,
                bottomEnd = 14.dp
            ),
            color = Color.Transparent,
            border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.85f))
        ) {
            Row(
                modifier = Modifier
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color(0xFF7C2D12),
                                Color(0xFFB45309),
                                Color(0xFF78350F)
                            )
                        )
                    )
                    .padding(horizontal = if (compact) 8.dp else 10.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = Color(0xFFFDE047),
                    modifier = Modifier.size(if (compact) 13.dp else 15.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = cleanName,
                    color = Color.White,
                    fontSize = if (compact) 10.sp else 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

data class AuraReportReasonOption(
    val label: String,
    val baseAdminType: String
)

val AURA_REPORT_REASONS: List<AuraReportReasonOption> = listOf(
    AuraReportReasonOption("Gaali / Bura Bartav", "chat_abuse"),
    AuraReportReasonOption("Galat Photo", "user_report"),
    AuraReportReasonOption("Dhokha / Fraud", "fake_fraud"),
    AuraReportReasonOption("Spam / Prachar", "other"),
    AuraReportReasonOption("Bachcha Lagta Hai", "user_report"),
    AuraReportReasonOption("Dusra Karan", "other")
)

fun resolveAdminReportType(
    reasonOption: AuraReportReasonOption,
    isRoomReport: Boolean,
    isChatReport: Boolean
): String {
    return when {
        reasonOption.baseAdminType == "fake_fraud" -> "fake_fraud"
        isRoomReport -> "room_report"
        isChatReport && reasonOption.label == "Spam / Prachar" -> "chat_abuse"
        else -> reasonOption.baseAdminType
    }
}

@Composable
fun AuraReportDialog(
    targetTitle: String,
    isRoomReport: Boolean = false,
    isChatReport: Boolean = false,
    messagePreview: String? = null,
    canBlockUser: Boolean = true,
    isSubmitting: Boolean = false,
    onDismiss: () -> Unit,
    onSubmit: (reason: String, detail: String, adminType: String, alsoBlockUser: Boolean) -> Unit
) {
    val colors = AuraTheme.colors
    var selectedReason by remember { mutableStateOf(AURA_REPORT_REASONS.first()) }
    var detailText by remember { mutableStateOf("") }
    var alsoBlock by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        containerColor = colors.surface,
        titleContentColor = colors.textPrimary,
        textContentColor = colors.textSecondary,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Flag,
                    contentDescription = null,
                    tint = colors.error,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = targetTitle,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (!messagePreview.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.statContainerBackground,
                        border = BorderStroke(0.6.dp, colors.cardBorder)
                    ) {
                        Text(
                            text = "\"${messagePreview.trim()}\"",
                            color = colors.textPrimary,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                }

                Text(
                    text = "Karan chunen:",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.SemiBold
                )

                AURA_REPORT_REASONS.forEach { option ->
                    val isSelected = selectedReason.label == option.label
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (isSelected) colors.accentPink.copy(alpha = 0.14f)
                                else colors.statContainerBackground
                            )
                            .clickable(enabled = !isSubmitting) { selectedReason = option }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = { if (!isSubmitting) selectedReason = option },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = colors.accentPink,
                                unselectedColor = colors.textSecondary
                            )
                        )
                        Text(
                            text = option.label,
                            color = colors.textPrimary,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
                OutlinedTextField(
                    value = detailText,
                    onValueChange = { if (it.length <= 300) detailText = it },
                    enabled = !isSubmitting,
                    label = { Text("Apni baat likhein (optional)") },
                    placeholder = { Text("Khali chhod sakte hain...") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.accentPink,
                        unfocusedBorderColor = colors.cardBorder,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary
                    )
                )

                if (canBlockUser) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = !isSubmitting) { alsoBlock = !alsoBlock },
                        shape = RoundedCornerShape(10.dp),
                        color = if (alsoBlock) colors.error.copy(alpha = 0.12f) else colors.statContainerBackground,
                        border = BorderStroke(
                            0.8.dp,
                            if (alsoBlock) colors.error.copy(alpha = 0.45f) else colors.cardBorder
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = alsoBlock,
                                onCheckedChange = { if (!isSubmitting) alsoBlock = it },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = colors.error,
                                    uncheckedColor = colors.textSecondary
                                )
                            )
                            Icon(
                                imageVector = Icons.Rounded.Block,
                                contentDescription = null,
                                tint = if (alsoBlock) colors.error else colors.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Is user ko Block bhi karo",
                                color = colors.textPrimary,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !isSubmitting,
                onClick = {
                    val adminType = resolveAdminReportType(
                        reasonOption = selectedReason,
                        isRoomReport = isRoomReport,
                        isChatReport = isChatReport
                    )
                    onSubmit(selectedReason.label, detailText.trim(), adminType, alsoBlock && canBlockUser)
                }
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        color = colors.error,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(
                    text = if (isSubmitting) "Bhej rahe hain..." else "Report Bhejo",
                    color = colors.error,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(
                enabled = !isSubmitting,
                onClick = onDismiss
            ) {
                Text("Cancel", color = colors.textSecondary)
            }
        }
    )
}
