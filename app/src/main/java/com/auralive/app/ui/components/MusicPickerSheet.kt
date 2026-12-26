package com.auralive.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlin.math.roundToLong
import com.auralive.app.audio.LocalSong
import com.auralive.app.data.appStr
import com.auralive.app.ui.theme.AuraPrimaryBrush
import com.auralive.app.ui.theme.AuraTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MusicPickerSheet(
    songs: List<LocalSong>,
    currentSong: LocalSong?,
    isPlaying: Boolean,
    isLoading: Boolean,
    hasAudioPermission: Boolean,
    roomMusicTitle: String = "",
    roomMusicArtist: String = "",
    isRoomMusicPlaying: Boolean = false,
    roomMusicStarter: String = "",
    musicPositionMs: Long = 0L,
    musicDurationMs: Long = 0L,
    onSeekMusic: (Long) -> Unit = {},
    onPreviousSong: () -> Unit = {},
    onTogglePlayPause: () -> Unit = {},
    onNextSong: () -> Unit = {},
    onStopSong: () -> Unit = {},
    onRequestPermission: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onSelectSong: (LocalSong) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = AuraTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        contentColor = colors.textPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(AuraPrimaryBrush, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = colors.onGradient
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = appStr("Room Music Player", "रूम म्यूज़िक प्लेयर"),
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary
                    )
                    Text(
                        text = appStr(
                            "Play songs from your phone inside the room",
                            "अपने फोन के गाने रूम में बजाएं"
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            val activeTitle = currentSong?.title ?: roomMusicTitle
            val activeArtist = currentSong?.artist ?: roomMusicArtist
            val activePlaying = if (currentSong != null) isPlaying else isRoomMusicPlaying
            if (activeTitle.isNotBlank()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = colors.statContainerBackground,
                    border = BorderStroke(1.dp, colors.accentPink.copy(alpha = 0.45f))
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(AuraPrimaryBrush, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (activePlaying) Icons.Rounded.GraphicEq else Icons.Rounded.MusicNote,
                                    contentDescription = null,
                                    tint = colors.onGradient,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = activeTitle,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE)
                                )
                                Text(
                                    text = when {
                                        currentSong != null -> activeArtist.ifBlank { appStr("Playing in room", "रूम में चल रहा है") }
                                        roomMusicStarter.isNotBlank() -> appStr(
                                            "$roomMusicStarter is playing",
                                            "$roomMusicStarter बजा रहे हैं"
                                        )
                                        else -> appStr("Playing in room", "रूम में चल रहा है")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textSecondary,
                                    maxLines = 1
                                )
                            }
                            if (currentSong != null) {
                                IconButton(onClick = onPreviousSong, modifier = Modifier.size(32.dp)) {
                                    Icon(
                                        imageVector = Icons.Rounded.SkipPrevious,
                                        contentDescription = appStr("Previous Track", "पिछला गाना"),
                                        tint = colors.textPrimary
                                    )
                                }
                                IconButton(onClick = onTogglePlayPause, modifier = Modifier.size(32.dp)) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = appStr("Play or Pause", "चलाएं या रोकें"),
                                        tint = colors.accentPink
                                    )
                                }
                                IconButton(onClick = onNextSong, modifier = Modifier.size(32.dp)) {
                                    Icon(
                                        imageVector = Icons.Rounded.SkipNext,
                                        contentDescription = appStr("Next Track", "अगला गाना"),
                                        tint = colors.textPrimary
                                    )
                                }
                                IconButton(onClick = onStopSong, modifier = Modifier.size(32.dp)) {
                                    Icon(
                                        imageVector = Icons.Rounded.Stop,
                                        contentDescription = appStr("Stop Music", "संगीत रोकें"),
                                        tint = colors.error
                                    )
                                }
                            }
                        }
                        if (currentSong != null) {
                            MusicSeekSlider(
                                positionMs = musicPositionMs,
                                durationMs = musicDurationMs.takeIf { it > 0L } ?: currentSong.durationMs,
                                onSeek = onSeekMusic,
                                modifier = Modifier
                                    .padding(horizontal = 12.dp)
                                    .padding(bottom = 8.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            if (!hasAudioPermission) {
                GlassCard(contentPadding = PaddingValues(16.dp)) {
                    Text(
                        text = appStr("Music Permission Required", "संगीत अनुमति आवश्यक है"),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = appStr(
                            "Audio permission is needed to list saved songs on your phone and play them in the room.",
                            "आपके फोन के गाने दिखाने और रूम में चलाने के लिए ऑडियो/म्यूज़िक अनुमति चाहिए।"
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    AuraGradientButton(
                        text = appStr("Grant Permission", "अनुमति दें"),
                        onClick = onRequestPermission
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    AuraGlassButton(
                        text = appStr("Open Phone Settings", "फोन सेटिंग्स खोलें"),
                        onClick = onOpenAppSettings,
                        borderColor = colors.cardBorder,
                        contentColor = colors.textPrimary
                    )
                }
            } else if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = colors.accentPink)
                }
            } else if (songs.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = appStr(
                            "No audio or music files found on this phone",
                            "फोन में कोई ऑडियो या संगीत फ़ाइल नहीं मिली"
                        ),
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(songs, key = { it.id }) { song ->
                        val isCurrent = currentSong?.id == song.id
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    onSelectSong(song)
                                    onDismiss()
                                },
                            shape = RoundedCornerShape(16.dp),
                            color = if (isCurrent) {
                                colors.accentPink.copy(alpha = 0.14f)
                            } else {
                                colors.statContainerBackground
                            },
                            border = BorderStroke(
                                1.dp,
                                if (isCurrent) colors.accentPink else colors.cardBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .background(
                                            brush = if (isCurrent) AuraPrimaryBrush else androidx.compose.ui.graphics.Brush.linearGradient(
                                                listOf(colors.surfaceElevated, colors.surfaceElevated)
                                            ),
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isCurrent && isPlaying) {
                                            Icons.Rounded.GraphicEq
                                        } else {
                                            Icons.Rounded.PlayArrow
                                        },
                                        contentDescription = null,
                                        tint = if (isCurrent) colors.onGradient else colors.accentPink
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = song.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.textPrimary,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = song.artist,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = formatMusicDuration(song.durationMs),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textMuted
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MusicSeekSlider(
    positionMs: Long,
    durationMs: Long,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AuraTheme.colors
    val safeDuration = durationMs.coerceAtLeast(0L)
    val playbackFraction = if (safeDuration > 0L) {
        (positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
    } else 0f
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(playbackFraction) }
    val activeFraction = if (isDragging) dragFraction else playbackFraction
    val displayPosMs = if (isDragging && safeDuration > 0L) {
        (dragFraction * safeDuration).roundToLong()
    } else {
        positionMs.coerceIn(0L, safeDuration)
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = formatMusicDuration(displayPosMs),
            style = MaterialTheme.typography.labelSmall,
            color = colors.textSecondary
        )
        Spacer(modifier = Modifier.width(6.dp))
        Slider(
            value = activeFraction,
            onValueChange = { fraction ->
                if (safeDuration > 0L) {
                    isDragging = true
                    dragFraction = fraction.coerceIn(0f, 1f)
                }
            },
            onValueChangeFinished = {
                if (isDragging && safeDuration > 0L) {
                    val targetMs = (dragFraction * safeDuration).roundToLong()
                    isDragging = false
                    onSeek(targetMs)
                } else {
                    isDragging = false
                }
            },
            enabled = safeDuration > 0L,
            valueRange = 0f..1f,
            modifier = Modifier
                .weight(1f)
                .height(26.dp),
            colors = SliderDefaults.colors(
                thumbColor = colors.accentCyan,
                activeTrackColor = colors.accentCyan,
                inactiveTrackColor = colors.cardBorder
            )
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = formatMusicDuration(safeDuration),
            style = MaterialTheme.typography.labelSmall,
            color = colors.textSecondary
        )
    }
}

internal fun formatMusicDuration(ms: Long): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    val hrs = totalSec / 3600
    val min = (totalSec % 3600) / 60
    val sec = totalSec % 60
    return if (hrs > 0) "%d:%02d:%02d".format(hrs, min, sec) else "%d:%02d".format(min, sec)
}
