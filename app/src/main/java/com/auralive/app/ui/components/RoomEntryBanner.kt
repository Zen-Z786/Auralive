package com.auralive.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.auralive.app.data.ProfileStoreData
import com.auralive.app.data.appStr
import com.auralive.app.room.RoomEntryBannerEvent
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * Sliding room entry banner ("entry show") positioned at the Room Chat entrance.
 * Slides in from right -> left with user's avatar, equipped frame, name, and "enters in this room".
 */
@Composable
fun RoomEntryBanner(
    event: RoomEntryBannerEvent,
    onFinished: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val offsetFraction = remember(event.id) { Animatable(1.05f) }
    var consumed by remember(event.id) { mutableStateOf(false) }

    fun finishBannerOnce() {
        if (!consumed) {
            consumed = true
            onFinished(event.id)
        }
    }

    DisposableEffect(event.id) {
        onDispose { finishBannerOnce() }
    }
    val frameAsset = remember(event.frameId) { ProfileStoreData.frameSvgaForId(event.frameId) }
    val frameColors = remember(event.frameId) {
        ProfileStoreData.frameColorsForId(event.frameId)?.map { Color(it) }
    }
    val entryEffect = remember(event.entryEffectId) {
        event.entryEffectId?.let { id ->
            ProfileStoreData.shopItemById(id)
        }
    }

    val bannerColors = remember(entryEffect) {
        val effectColors = entryEffect?.colorHexList?.map { Color(it) }
        if (effectColors != null && effectColors.size >= 2) {
            listOf(
                effectColors[0].copy(alpha = 0.92f),
                effectColors[1].copy(alpha = 0.86f),
                Color(0xD91A102B)
            )
        } else {
            listOf(
                Color(0xE86D28D9),
                Color(0xDFEC4899),
                Color(0xD91A102B)
            )
        }
    }
    val borderBrush = remember(entryEffect) {
        val effectColors = entryEffect?.colorHexList?.map { Color(it) }
        if (effectColors != null && effectColors.size >= 2) {
            Brush.horizontalGradient(listOf(Color(0xFFFFF3B0), effectColors[0], effectColors[1]))
        } else {
            Brush.horizontalGradient(listOf(Color(0xFFFFD700), Color(0xFFEC4899), Color(0xFF38BDF8)))
        }
    }

    LaunchedEffect(event.id) {
        offsetFraction.snapTo(1.05f)
        offsetFraction.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
        )
        delay(3000L)
        offsetFraction.animateTo(
            targetValue = -1.05f,
            animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing)
        )
        finishBannerOnce()
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clipToBounds()
    ) {
        val travelPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val xPx = (offsetFraction.value * travelPx).roundToInt()

        Surface(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth(0.92f)
                .offset { IntOffset(x = xPx, y = 0) },
            shape = RoundedCornerShape(50),
            color = Color.Transparent,
            shadowElevation = 6.dp,
            border = BorderStroke(1.2.dp, borderBrush)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.horizontalGradient(bannerColors))
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AvatarWithFrame(
                    name = event.userName,
                    avatarIndex = event.avatarIndex,
                    svgaSource = frameAsset,
                    size = 44.dp,
                    frameColors = frameColors,
                    photoBorderWidth = 1.2.dp,
                    photoBorderColor = Color.White.copy(alpha = 0.85f),
                    avatarUrl = event.avatarUrl
                )

                Spacer(modifier = Modifier.width(8.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = event.userName,
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (event.vipLevel >= 1) {
                            Box(
                                modifier = Modifier
                                    .background(Color(0xCC3B1A00), RoundedCornerShape(50))
                                    .border(0.7.dp, Color(0xFFFFD700), RoundedCornerShape(50))
                                    .padding(horizontal = 5.dp, vertical = 0.5.dp)
                            ) {
                                Text(
                                    text = "VIP${event.vipLevel}",
                                    color = Color(0xFFFFEB3B),
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Text(
                        text = appStr(
                            "enters in this room",
                            "रूम में आए"
                        ),
                        color = Color(0xFFFFF3B0),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                val entryAsset = entryEffect?.frameAssetName?.trim().orEmpty()
                if (entryAsset.endsWith(".svga", ignoreCase = true)) {
                    SvgaFrameView(
                        svgaSource = entryAsset,
                        modifier = Modifier.size(34.dp)
                    )
                } else if (entryAsset.startsWith("http://", true) || entryAsset.startsWith("https://", true)) {
                    AsyncImage(
                        model = entryAsset,
                        contentDescription = entryEffect?.name,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(34.dp)
                    )
                } else {
                    Text(
                        text = entryEffect?.emoji ?: "✨",
                        fontSize = 16.sp,
                        modifier = Modifier.padding(end = 4.dp)
                    )
                }
            }
        }
    }
}
