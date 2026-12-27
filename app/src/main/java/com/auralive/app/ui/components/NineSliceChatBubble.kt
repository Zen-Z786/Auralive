package com.auralive.app.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.NinePatch
import android.graphics.Rect
import android.widget.ImageView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.decode.SvgDecoder
import coil.request.ImageRequest
import coil.size.Scale
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private object ChatBubbleBitmapCache {
    private val map = ConcurrentHashMap<String, Bitmap>()

    suspend fun getOrLoad(context: Context, url: String): Bitmap? {
        map[url]?.takeIf { !it.isRecycled }?.let { return it }
        return withContext(Dispatchers.IO) {
            val localPath = RoomEntryVideoPrefetcher.cachedPath(context, url)
                ?: RoomEntryVideoPrefetcher.downloadNow(context, url)
                ?: return@withContext null
            val bmp = runCatching { BitmapFactory.decodeFile(localPath) }.getOrNull()
                ?: return@withContext null
            if (map.size > 48) {
                map.clear()
            }
            map[url] = bmp
            bmp
        }
    }
}

/**
 * Shared R2 Chat Bubble background renderer for both Room Chat and Private Chat (DM):
 * - `.svga` plays animated SVGA stretched via `SvgaFrameView`.
 * - `.svg` renders vector drawable via Coil `SvgDecoder`.
 * - `.png` / `.webp` / `.jpg` renders via native Android `.9.png` chunk if present, or
 *   Automatic 9-Slice center stretching so decorative borders & crowns stay crisp at any size.
 * - [mirrorHorizontal] mirrors only the background artwork for outgoing right-side DM bubbles.
 */
@Composable
fun ChatBubbleBackgroundLayer(
    bubbleAsset: String,
    mirrorHorizontal: Boolean = false,
    modifier: Modifier = Modifier
) {
    val cleanUrl = bubbleAsset.trim()
    val normalized = cleanUrl.substringBefore('?').substringBefore('#').lowercase()
    val mirrorMod = if (mirrorHorizontal) Modifier.graphicsLayer { scaleX = -1f } else Modifier

    when {
        normalized.endsWith(".svga") -> {
            SvgaFrameView(
                svgaSource = cleanUrl,
                scaleType = ImageView.ScaleType.FIT_XY,
                modifier = modifier.then(mirrorMod)
            )
        }

        normalized.endsWith(".svg") -> {
            val context = LocalContext.current
            val request = remember(context, cleanUrl) {
                ImageRequest.Builder(context)
                    .data(cleanUrl)
                    .decoderFactory(SvgDecoder.Factory())
                    .scale(Scale.FILL)
                    .crossfade(false)
                    .build()
            }
            AsyncImage(
                model = request,
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = modifier.then(mirrorMod)
            )
        }

        else -> {
            val context = LocalContext.current
            val density = LocalDensity.current
            val singleLineRefPx = with(density) { 46.dp.toPx() }
            var loadedBitmap by remember(cleanUrl) { mutableStateOf<Bitmap?>(null) }

            LaunchedEffect(cleanUrl) {
                if (cleanUrl.isNotBlank()) {
                    loadedBitmap = ChatBubbleBitmapCache.getOrLoad(context, cleanUrl)
                }
            }

            val bmp = loadedBitmap
            if (bmp == null || bmp.isRecycled) {
                Box(
                    modifier = modifier
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0x88312E81), Color(0x88581C87))
                            ),
                            RoundedCornerShape(14.dp)
                        )
                        .border(0.8.dp, Color(0x66FDE68A), RoundedCornerShape(14.dp))
                )
            } else {
                val imageBitmap = remember(bmp) { bmp.asImageBitmap() }
                Box(
                    modifier = modifier.drawBehind {
                        val w = size.width.roundToInt()
                        val h = size.height.roundToInt()
                        if (w <= 0 || h <= 0) return@drawBehind

                        val chunk = bmp.ninePatchChunk
                        if (chunk != null && NinePatch.isNinePatchChunk(chunk)) {
                            withTransform({
                                if (mirrorHorizontal) {
                                    scale(scaleX = -1f, scaleY = 1f, pivot = Offset(size.width / 2f, size.height / 2f))
                                }
                            }) {
                                drawIntoCanvas { canvas ->
                                    val np = NinePatch(bmp, chunk, null)
                                    np.draw(canvas.nativeCanvas, Rect(0, 0, w, h))
                                }
                            }
                        } else {
                            withTransform({
                                if (mirrorHorizontal) {
                                    scale(scaleX = -1f, scaleY = 1f, pivot = Offset(size.width / 2f, size.height / 2f))
                                }
                            }) {
                                drawAutoNineSlice(
                                    image = imageBitmap,
                                    destW = w,
                                    destH = h,
                                    singleLineRefPx = singleLineRefPx
                                )
                            }
                        }
                    }
                )
            }
        }
    }
}

private fun DrawScope.drawAutoNineSlice(
    image: ImageBitmap,
    destW: Int,
    destH: Int,
    singleLineRefPx: Float
) {
    val srcW = image.width
    val srcH = image.height
    if (srcW < 4 || srcH < 4 || destW <= 0 || destH <= 0) return

    val capSrcL = (srcW * 0.34f).roundToInt().coerceIn(1, srcW / 2 - 1)
    val capSrcR = (srcW * 0.34f).roundToInt().coerceIn(1, srcW - capSrcL - 1)
    val capSrcMidW = (srcW - capSrcL - capSrcR).coerceAtLeast(1)

    val capSrcT = (srcH * 0.36f).roundToInt().coerceIn(1, srcH / 2 - 1)
    val capSrcB = (srcH * 0.36f).roundToInt().coerceIn(1, srcH - capSrcT - 1)
    val capSrcMidH = (srcH - capSrcT - capSrcB).coerceAtLeast(1)

    val preferredScale = (singleLineRefPx / srcH.toFloat()).coerceIn(0.45f, 1.35f)
    val maxScaleW = destW.toFloat() / (capSrcL + capSrcR + 2).toFloat()
    val maxScaleH = destH.toFloat() / (capSrcT + capSrcB + 2).toFloat()
    val capScale = minOf(preferredScale, maxScaleW, maxScaleH).coerceAtLeast(0.15f)

    val dstL = (capSrcL * capScale).roundToInt().coerceIn(1, (destW / 2 - 1).coerceAtLeast(1))
    val dstR = (capSrcR * capScale).roundToInt().coerceIn(1, (destW - dstL - 1).coerceAtLeast(1))
    val dstMidW = (destW - dstL - dstR).coerceAtLeast(0)

    val dstT = (capSrcT * capScale).roundToInt().coerceIn(1, (destH / 2 - 1).coerceAtLeast(1))
    val dstB = (capSrcB * capScale).roundToInt().coerceIn(1, (destH - dstT - 1).coerceAtLeast(1))
    val dstMidH = (destH - dstT - dstB).coerceAtLeast(0)

    fun patch(sx: Int, sy: Int, sw: Int, sh: Int, dx: Int, dy: Int, dw: Int, dh: Int) {
        if (sw <= 0 || sh <= 0 || dw <= 0 || dh <= 0) return
        drawImage(
            image = image,
            srcOffset = IntOffset(sx, sy),
            srcSize = IntSize(sw, sh),
            dstOffset = IntOffset(dx, dy),
            dstSize = IntSize(dw, dh)
        )
    }

    val sx1 = capSrcL
    val sx2 = capSrcL + capSrcMidW
    val sy1 = capSrcT
    val sy2 = capSrcT + capSrcMidH

    val dx1 = dstL
    val dx2 = dstL + dstMidW
    val dy1 = dstT
    val dy2 = dstT + dstMidH

    // Top row
    patch(0, 0, capSrcL, capSrcT, 0, 0, dstL, dstT)
    patch(sx1, 0, capSrcMidW, capSrcT, dx1, 0, dstMidW, dstT)
    patch(sx2, 0, capSrcR, capSrcT, dx2, 0, dstR, dstT)

    // Middle row
    patch(0, sy1, capSrcL, capSrcMidH, 0, dy1, dstL, dstMidH)
    patch(sx1, sy1, capSrcMidW, capSrcMidH, dx1, dy1, dstMidW, dstMidH)
    patch(sx2, sy1, capSrcR, capSrcMidH, dx2, dy1, dstR, dstMidH)

    // Bottom row
    patch(0, sy2, capSrcL, capSrcB, 0, dy2, dstL, dstB)
    patch(sx1, sy2, capSrcMidW, capSrcB, dx1, dy2, dstMidW, dstB)
    patch(sx2, sy2, capSrcR, capSrcB, dx2, dy2, dstR, dstB)
}
