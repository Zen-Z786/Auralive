package com.auralive.app.ui.components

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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.auralive.app.data.EmojiMediaType
import com.auralive.app.data.RoomEmoji
import com.auralive.app.data.appStr
import com.auralive.app.ui.theme.AuraTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay

private const val EMOJI_PLAY_WINDOW_MS = 3500L

@Composable
private fun rememberLottieFile(path: String): com.airbnb.lottie.compose.LottieComposition? {
    val ctx = LocalContext.current
    return remember(path) {
        try {
            val json = java.io.File(path).readText()
            var result: com.airbnb.lottie.compose.LottieComposition? = null
            com.airbnb.lottie.LottieCompositionFactory.fromJsonStringSync(json, null)
                ?.value?.let { result = it }
            result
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
        when {
            emojiType.equals("mp4", ignoreCase = true) || source.endsWith(".mp4", true) -> {
                Mp4GiftTexturePlayer(
                    mp4Source = source,
                    fallbackEmoji = "✨",
                    modifier = Modifier.fillMaxSize(),
                    onFinished = { visible = false }
                )
            }
            source.endsWith(".json", true) -> {
                // Lottie JSON animated emoji
                com.airbnb.lottie.compose.LottieAnimation(
                    composition = rememberLottieFile(source),
                    iterations = 1,
                    modifier = Modifier.fillMaxSize()
                )
            }
            source.endsWith(".svg", true) || emojiType.equals("svg", true) -> {
                coil.compose.AsyncImage(
                    model = source,
                    contentDescription = "Emoji",
                    contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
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
                            "No emojis uploaded yet.\nUpload SVGA or MP4 files to the emoji/ folder in Cloudflare R2.",
                            "अभी कोई इमोजी अपलोड नहीं हुई।\nCloudflare R2 के emoji/ फ़ोल्डर में SVGA या MP4 फ़ाइलें अपलोड करें।"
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
                                if (emoji.url.endsWith(".json", true)) {
                                    val lottie = rememberLottieFile(emoji.url)
                                    if (lottie != null) {
                                        com.airbnb.lottie.compose.LottieAnimation(
                                            composition = lottie,
                                            iterations = com.airbnb.lottie.compose.LottieConstants.IterateForever,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Text("🎬", fontSize = 22.sp)
                                    }
                                } else if (emoji.url.endsWith(".svg", true)) {
                                    // Show real SVG image from local cache (avoids Cloudflare 403).
                                    val ctx = LocalContext.current
                                    var localSvg by remember(emoji.url) { mutableStateOf<String?>(null) }
                                    LaunchedEffect(emoji.url) {
                                        localSvg = withContext(Dispatchers.IO) {
                                            RoomEntryVideoPrefetcher.cachedPath(ctx, emoji.url)
                                                ?: RoomEntryVideoPrefetcher.downloadNow(ctx, emoji.url)
                                        }
                                    }
                                    if (localSvg != null) {
                                        coil.compose.AsyncImage(
                                            model = java.io.File(localSvg!!),
                                            contentDescription = emoji.name,
                                            contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        coil.compose.AsyncImage(
                                            model = emoji.url,
                                            contentDescription = emoji.name,
                                            contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                } else if (emoji.url.endsWith(".svga", true)) {
                                    SvgaStaticIcon(
                                        svgaSource = emoji.url,
                                        fallbackEmoji = "✨",
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Text(
                                        text = if (emoji.mediaType == EmojiMediaType.MP4) "🎬" else "✨",
                                        fontSize = 24.sp
                                    )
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
