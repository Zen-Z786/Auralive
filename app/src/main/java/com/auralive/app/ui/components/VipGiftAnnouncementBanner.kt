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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

data class VipGiftBannerEvent(
    val id: Long,
    val roomId: String = "",
    val sourceBannerId: String = "",
    val comboGroupId: Long? = null,
    val revision: Long,
    val senderName: String,
    val senderAvatarIndex: Int,
    val senderAvatarUrl: String = "",
    val senderFrameSvga: String? = null,
    val vipLevel: Int,
    val wealthLevel: Int,
    val giftName: String,
    val giftEmoji: String,
    val giftIconUrl: String? = null,
    val count: Int,
    val recipientName: String,
    val giftPattiUrl: String? = null
)

private val VipBannerGoldBorder = Brush.horizontalGradient(
    listOf(Color(0xFFFFF3B0), Color(0xFFFFD700), Color(0xFFF59E0B), Color(0xFFFFF3B0))
)
private val VipBannerBgBrush = Brush.horizontalGradient(
    listOf(
        Color(0xF0421803),
        Color(0xF092400E),
        Color(0xF0D97706),
        Color(0xF09A3412),
        Color(0xF0421803)
    )
)
private val VipTagGradient = Brush.horizontalGradient(
    listOf(Color(0xFF7E22CE), Color(0xFFDB2777))
)
private val ProBadgeGradient = Brush.horizontalGradient(
    listOf(Color(0xFFFFF3B0), Color(0xFFFACC15), Color(0xFFD97706))
)

/**
 * Global top VIP gift ticker banner.
 * Slides in from the right edge, pauses briefly at the top of the screen,
 * updates live on combo taps, and slides out to the left edge.
 * Triggered only when a VIP user (VIP 1..7) sends a gift, visible across all screens.
 */
@Composable
fun VipGiftAnnouncementOverlay(
    banner: VipGiftBannerEvent,
    onFinished: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val offsetFraction = remember(banner.id) { Animatable(1.06f) }
    val countScale = remember(banner.id) { Animatable(1f) }
    var lastBumpMs by remember(banner.id) { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(banner.revision) {
        lastBumpMs = System.currentTimeMillis()
        if (banner.count > 1) {
            countScale.snapTo(1.24f)
            countScale.animateTo(1f, animationSpec = tween(durationMillis = 180))
        }
    }

    LaunchedEffect(banner.id) {
        offsetFraction.snapTo(1.06f)
        offsetFraction.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = 460, easing = FastOutSlowInEasing)
        )
        lastBumpMs = System.currentTimeMillis()
        while (System.currentTimeMillis() - lastBumpMs < 2300L) {
            delay(120L)
        }
        offsetFraction.animateTo(
            targetValue = -1.06f,
            animationSpec = tween(durationMillis = 460, easing = FastOutSlowInEasing)
        )
        onFinished(banner.id)
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = 6.dp)
            .clipToBounds()
    ) {
        val travelPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val xPx = (offsetFraction.value * travelPx).roundToInt()

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp)
                .offset { IntOffset(x = xPx, y = 0) },
            shape = RoundedCornerShape(28.dp),
            color = Color.Transparent,
            shadowElevation = 8.dp,
            border = BorderStroke(1.5.dp, VipBannerGoldBorder)
        ) {
            Box {
                val customPatti = banner.giftPattiUrl?.trim().orEmpty()
                if (customPatti.endsWith(".svga", ignoreCase = true)) {
                    SvgaFrameView(
                        svgaSource = customPatti,
                        modifier = Modifier.matchParentSize()
                    )
                } else if (customPatti.startsWith("http://", true) || customPatti.startsWith("https://", true)) {
                    AsyncImage(
                        model = customPatti,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (customPatti.isNotBlank()) Brush.horizontalGradient(
                                listOf(Color(0x991A0D02), Color(0x66421803), Color(0x991A0D02))
                            ) else VipBannerBgBrush
                        )
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                AvatarWithFrame(
                    name = banner.senderName,
                    avatarIndex = banner.senderAvatarIndex,
                    svgaSource = banner.senderFrameSvga,
                    size = 44.dp,
                    frameColors = listOf(Color(0xFFFFD700), Color(0xFFF59E0B)),
                    photoBorderWidth = 1.5.dp,
                    photoBorderColor = Color(0xFFFFEB3B),
                    avatarUrl = banner.senderAvatarUrl
                )

                Spacer(modifier = Modifier.width(8.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = banner.senderName,
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Box(
                            modifier = Modifier
                                .background(VipTagGradient, RoundedCornerShape(50))
                                .border(0.8.dp, Color(0xFFFFD700), RoundedCornerShape(50))
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = "👑 VIP${banner.vipLevel}",
                                color = Color(0xFFFFEB3B),
                                fontSize = 8.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                        Box(
                            modifier = Modifier
                                .background(Color(0xFF0284C7), RoundedCornerShape(50))
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = "Lv.${banner.wealthLevel}",
                                color = Color.White,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Sent ",
                            color = Color(0xFFFFF3B0),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                        val giftUrl = banner.giftIconUrl?.trim().orEmpty()
                        if (giftUrl.endsWith(".svga", ignoreCase = true)) {
                            SvgaStaticIcon(
                                svgaSource = giftUrl,
                                fallbackEmoji = banner.giftEmoji,
                                fallbackFontSize = 12.sp,
                                modifier = Modifier.size(16.dp)
                            )
                        } else if (giftUrl.startsWith("http://", true) || giftUrl.startsWith("https://", true)) {
                            AsyncImage(
                                model = giftUrl,
                                contentDescription = banner.giftName,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            Text(
                                text = banner.giftEmoji,
                                fontSize = 12.sp
                            )
                        }
                        Text(
                            text = " ${banner.giftName} to ${banner.recipientName}",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        modifier = Modifier.scale(countScale.value)
                    ) {
                        Text(
                            text = "x${banner.count}",
                            color = Color(0xFFFFEB3B),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1
                        )
                        Text(
                            text = " Times",
                            color = Color.White.copy(alpha = 0.90f),
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .background(ProBadgeGradient, RoundedCornerShape(50))
                            .border(0.8.dp, Color(0xFFFFF8DC), RoundedCornerShape(50))
                            .padding(horizontal = 7.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = "Pro",
                            color = Color(0xFF3B1A00),
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1
                        )
                    }
                }
                }
            }
        }
    }
}
