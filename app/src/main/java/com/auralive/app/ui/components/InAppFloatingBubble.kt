package com.auralive.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.auralive.app.data.appStr
import com.auralive.app.ui.screens.RoomCirclePhoto
import com.auralive.app.ui.theme.AuraPink
import com.auralive.app.ui.theme.AuraPrimaryBrush
import com.auralive.app.ui.theme.AuraTheme
import kotlin.math.roundToInt

/**
 * In-app draggable circular floating room bubble shown when user minimizes
 * without system overlay permission (or while navigating inside the app).
 * Tap to reopen full RoomScreen; long-press to toggle the close (X) button.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun InAppFloatingBubble(
    hostName: String,
    hostAvatarIndex: Int,
    hostAvatarUrl: String = "",
    roomPhotoPath: String? = null,
    roomGradientIndex: Int = 0,
    roomEmoji: String = "🎵",
    onOpenRoom: () -> Unit,
    onCloseRoom: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AuraTheme.colors
    var offsetX by remember { mutableFloatStateOf(24f) }
    var offsetY by remember { mutableFloatStateOf(260f) }
    var showCloseBadge by remember { mutableStateOf(false) }

    val transition = rememberInfiniteTransition(label = "inapp_float_wave")
    val barPulse by transition.animateFloat(
        initialValue = 0.5f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bar_pulse"
    )

    Box(
        modifier = modifier
            .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    offsetX += dragAmount.x
                    offsetY += dragAmount.y
                }
            }
    ) {
        Box(
            modifier = Modifier
                .size(74.dp)
                .shadow(14.dp, CircleShape, ambientColor = AuraPink, spotColor = AuraPink)
                .clip(CircleShape)
                .combinedClickable(
                    onClick = {
                        if (showCloseBadge) {
                            showCloseBadge = false
                        } else {
                            onOpenRoom()
                        }
                    },
                    onLongClick = { showCloseBadge = !showCloseBadge }
                ),
            contentAlignment = Alignment.Center
        ) {
            RoomCirclePhoto(
                photoPath = roomPhotoPath,
                gradientIndex = roomGradientIndex,
                emoji = roomEmoji,
                size = 72.dp
            )

            // Animated mini sound wave overlay at bottom of avatar
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 8.dp)
                    .background(colors.background.copy(alpha = 0.72f), CircleShape)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(6f, 11f, 8f, 10f).forEachIndexed { idx, baseH ->
                    val factor = if (idx % 2 == 0) barPulse else (1.5f - barPulse)
                    Box(
                        modifier = Modifier
                            .width(2.5.dp)
                            .height((baseH * factor).dp)
                            .background(AuraPrimaryBrush, CircleShape)
                    )
                }
            }
        }

        if (showCloseBadge) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(colors.error)
                    .border(1.5.dp, colors.onGradient, CircleShape)
                    .clickable { onCloseRoom() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = appStr("Close Floating Room", "फ्लोटिंग रूम बंद करें"),
                    tint = colors.onGradient,
                    modifier = Modifier.size(14.dp)
                )
            }
        } else {
            Text(
                text = "LIVE",
                color = colors.onGradient,
                fontSize = 8.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .background(colors.error, CircleShape)
                    .padding(horizontal = 5.dp, vertical = 1.dp)
            )
        }
    }
}
