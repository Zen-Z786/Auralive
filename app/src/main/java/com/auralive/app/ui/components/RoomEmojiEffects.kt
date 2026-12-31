package com.auralive.app.ui.components

import android.media.MediaMetadataRetriever
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import coil.decode.SvgDecoder
import coil.request.ImageRequest
import com.auralive.app.data.EmojiMediaType
import com.auralive.app.data.RoomEmoji
import com.auralive.app.data.appStr
import com.auralive.app.data.resolveEmojiMediaType
import com.auralive.app.ui.theme.AuraTheme
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private const val EMOJI_PLAY_WINDOW_MS = 4500L
private val emojiVideoThumbCache = ConcurrentHashMap<String, ImageBitmap>()

private fun extractVideoEmojiThumbnail(localPath: String, cacheKey: String): ImageBitmap? {
    emojiVideoThumbCache[cacheKey]?.let { return it }
    val retriever = MediaMetadataRetriever()
    return try {
        retriever.setDataSource(localPath)
        val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
            ?.toLongOrNull() ?: 0L
        val candidateTimeUs = if (durationMs > 400L) (durationMs * 1000L) / 3L else 150_000L
        val bmp = retriever.getFrameAtTime(candidateTimeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            ?: retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            ?: retriever.frameAtTime
        bmp?.asImageBitmap()?.also { emojiVideoThumbCache[cacheKey] = it }
    } catch (_: Throwable) {
        null
    } finally {
        runCatching { retriever.release() }
    }
}

@Composable
private fun rememberLottieFile(path: String): com.airbnb.lottie.LottieComposition? {
    return remember(path) {
        try {
            val json = java.io.File(path).readText()
            @Suppress("UNCHECKED_CAST")
            com.airbnb.lottie.LottieCompositionFactory.fromJsonStringSync(json, null)
                ?.value as? com.airbnb.lottie.LottieComposition
        } catch (e: Exception) {
            android.util.Log.e("RoomEmojiEffects", "Lottie parse failed: $path", e)
            null
        }
    }
}

/**
 * Plays an animated emoji (SVGA or MP4) on a seated user's profile photo.
 * Triggered by [triggerAt] from the seat document, so every phone plays it once and
 * a snapshot refresh never restarts an already-finished emoji.
 */
@Composable
fun EmojiProfileOverlay(
    emojiUrl: String?,
    emojiType: String?,
    triggerAt: Long,
    modifier: Modifier = Modifier
) {
    if (emojiUrl.isNullOrBlank() || triggerAt <= 0L) return

    var visible by remember(emojiUrl, triggerAt) {
        mutableStateOf(System.currentTimeMillis() - triggerAt < EMOJI_PLAY_WINDOW_MS)
    }
    LaunchedEffect(emojiUrl, triggerAt) {
        if (!visible) return@LaunchedEffect
        delay(EMOJI_PLAY_WINDOW_MS)
        visible = false
    }
    if (!visible) return

    val context = LocalContext.current
    var localPath by remember(emojiUrl) { mutableStateOf<String?>(null) }
    LaunchedEffect(emojiUrl) {
        localPath = withContext(Dispatchers.IO) {
            RoomEntryVideoPrefetcher.cachedPath(context, emojiUrl)
                ?: RoomEntryVideoPrefetcher.downloadNow(context, emojiUrl)
        }
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        val source = localPath ?: return@Box
        val resolvedType = resolveEmojiMediaType(emojiType, emojiUrl)
        key(emojiUrl, triggerAt) {
            when (resolvedType) {
                EmojiMediaType.WEBM, EmojiMediaType.MP4 -> {
                    AlphaMaskMp4Player(
                        mp4Source = source,
                        fallbackEmoji = "",
                        withAudio = true,
                        isLooping = false,
                        scaleMode = AlphaVideoScaleMode.FIT,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape),
                        onFinished = { visible = false }
                    )
                }
                EmojiMediaType.LOTTIE -> {
                    com.airbnb.lottie.compose.LottieAnimation(
                        composition = rememberLottieFile(source),
                        iterations = 1,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                EmojiMediaType.SVG -> {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(File(source))
                            .decoderFactory(SvgDecoder.Factory())
                            .build(),
                        contentDescription = "Emoji",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                EmojiMediaType.WEBP, EmojiMediaType.GIF -> {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(File(source))
                            .decoderFactory(
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                                    ImageDecoderDecoder.Factory()
                                } else {
                                    GifDecoder.Factory()
                                }
                            )
                            .build(),
                        contentDescription = "Emoji",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                EmojiMediaType.SVGA -> {
                    SvgaFrameView(
                        svgaSource = source,
                        loops = 1,
                        onFinished = { visible = false },
                        onError = { failed ->
                            android.util.Log.e("RoomEmojiEffects", "Emoji SVGA failed: $failed (source=$source)")
                            visible = false
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

/**
 * Emoji picker for seated users. Emoji assets are listed from the Cloudflare R2
 * `auralive-media` bucket folder `emoji/` (SVGA and MP4 supported).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoomEmojiSheet(
    emojis: List<RoomEmoji>,
    onDismiss: () -> Unit,
    onSelect: (RoomEmoji) -> Unit
) {
    val colors = AuraTheme.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surface,
        contentColor = colors.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 8.dp)
        ) {
            Text(
                text = appStr("Room Emojis", "रूम इमोजी"),
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = appStr(
                    "Only seated users can play an emoji on their profile.",
                    "सिर्फ सीट पर बैठे यूज़र ही अपनी प्रोफाइल पर इमोजी चला सकते हैं।"
                ),
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary
            )
            Spacer(modifier = Modifier.height(12.dp))

            if (emojis.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = appStr(
                            "No emojis uploaded yet.\nUpload WebM, MP4, Lottie, SVG, or SVGA files to the emoji/ folder in Cloudflare R2.",
                            "अभी कोई इमोजी अपलोड नहीं हुई।\nCloudflare R2 के emoji/ फ़ोल्डर में WebM, MP4, Lottie, SVG या SVGA फ़ाइलें अपलोड करें।"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 300.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(emojis, key = { it.id }) { emoji ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelect(emoji) }
                                .padding(vertical = 4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(Color(0xFF9333EA), Color(0xFFEC4899))
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                val ctx = LocalContext.current
                                val resolvedType = resolveEmojiMediaType(emoji.mediaType.name, emoji.url)
                                if (resolvedType == EmojiMediaType.SVGA) {
                                    SvgaStaticIcon(
                                        svgaSource = emoji.url,
                                        fallbackEmoji = "✨",
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    var localFile by remember(emoji.url) { mutableStateOf<String?>(null) }
                                    var videoThumb by remember(emoji.url) {
                                        mutableStateOf(emojiVideoThumbCache[emoji.url])
                                    }
                                    LaunchedEffect(emoji.url, resolvedType) {
                                        val path = withContext(Dispatchers.IO) {
                                            RoomEntryVideoPrefetcher.cachedPath(ctx, emoji.url)
                                                ?: RoomEntryVideoPrefetcher.downloadNow(ctx, emoji.url)
                                        }
                                        localFile = path
                                        if (path != null &&
                                            (resolvedType == EmojiMediaType.WEBM || resolvedType == EmojiMediaType.MP4) &&
                                            videoThumb == null
                                        ) {
                                            videoThumb = withContext(Dispatchers.IO) {
                                                extractVideoEmojiThumbnail(path, emoji.url)
                                            }
                                        }
                                    }
                                    when (resolvedType) {
                                        EmojiMediaType.WEBM, EmojiMediaType.MP4 -> {
                                            val thumb = videoThumb
                                            if (thumb != null) {
                                                Image(
                                                    bitmap = thumb,
                                                    contentDescription = emoji.name,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            } else {
                                                Text("✨", fontSize = 22.sp)
                                            }
                                        }
                                        EmojiMediaType.LOTTIE -> {
                                            val path = localFile
                                            val lottie = if (path != null) rememberLottieFile(path) else null
                                            if (lottie != null) {
                                                com.airbnb.lottie.compose.LottieAnimation(
                                                    composition = lottie,
                                                    iterations = com.airbnb.lottie.compose.LottieConstants.IterateForever,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            } else {
                                                Text("✨", fontSize = 22.sp)
                                            }
                                        }
                                        EmojiMediaType.SVG -> {
                                            val modelData: Any = localFile?.let { File(it) } ?: emoji.url
                                            AsyncImage(
                                                model = ImageRequest.Builder(ctx)
                                                    .data(modelData)
                                                    .decoderFactory(SvgDecoder.Factory())
                                                    .build(),
                                                contentDescription = emoji.name,
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(6.dp)
                                            )
                                        }
                                        EmojiMediaType.WEBP, EmojiMediaType.GIF -> {
                                            val modelData: Any = localFile?.let { File(it) } ?: emoji.url
                                            AsyncImage(
                                                model = ImageRequest.Builder(ctx)
                                                    .data(modelData)
                                                    .decoderFactory(
                                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                                                            ImageDecoderDecoder.Factory()
                                                        } else {
                                                            GifDecoder.Factory()
                                                        }
                                                    )
                                                    .build(),
                                                contentDescription = emoji.name,
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                        EmojiMediaType.SVGA -> Unit
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = emoji.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}
