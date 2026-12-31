package com.auralive.app.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.SurfaceTexture
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.opengl.EGL14
import android.opengl.GLES11Ext
import android.opengl.GLES20
import android.opengl.Matrix
import android.os.Build
import android.util.Log
import android.view.Surface
import android.view.TextureView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import javax.microedition.khronos.egl.EGL10
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.egl.EGLContext
import javax.microedition.khronos.egl.EGLDisplay
import javax.microedition.khronos.egl.EGLSurface
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

enum class AlphaVideoScaleMode {
    FIT,
    CENTER_CROP,
    FILL_WIDTH_TOP
}

internal data class NormalizedVideoRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
) {
    val width: Float get() = (right - left).coerceAtLeast(0.01f)
    val height: Float get() = (bottom - top).coerceAtLeast(0.01f)
}

internal data class AlphaVideoLayout(
    val hasAlphaMask: Boolean,
    val rgbRect: NormalizedVideoRect,
    val alphaRect: NormalizedVideoRect?,
    val videoWidth: Int,
    val videoHeight: Int,
    val displayAspectRatio: Float
) {
    fun serialize(): String = listOf(
        hasAlphaMask,
        rgbRect.left, rgbRect.top, rgbRect.right, rgbRect.bottom,
        alphaRect?.left ?: 0f, alphaRect?.top ?: 0f, alphaRect?.right ?: 1f, alphaRect?.bottom ?: 1f,
        videoWidth, videoHeight, displayAspectRatio
    ).joinToString(",")

    companion object {
        fun fullFrame(videoWidth: Int = 720, videoHeight: Int = 1280): AlphaVideoLayout {
            val w = videoWidth.coerceAtLeast(1)
            val h = videoHeight.coerceAtLeast(1)
            return AlphaVideoLayout(
                hasAlphaMask = false,
                rgbRect = NormalizedVideoRect(0f, 0f, 1f, 1f),
                alphaRect = null,
                videoWidth = w,
                videoHeight = h,
                displayAspectRatio = w.toFloat() / h.toFloat()
            )
        }

        fun deserialize(raw: String): AlphaVideoLayout? {
            val parts = raw.trim().split(',')
            if (parts.size != 12) return null
            return runCatching {
                val hasAlpha = parts[0].toBooleanStrict()
                val rgb = NormalizedVideoRect(
                    parts[1].toFloat(), parts[2].toFloat(), parts[3].toFloat(), parts[4].toFloat()
                )
                val alpha = if (hasAlpha) {
                    NormalizedVideoRect(
                        parts[5].toFloat(), parts[6].toFloat(), parts[7].toFloat(), parts[8].toFloat()
                    )
                } else {
                    null
                }
                val vw = parts[9].toInt().coerceAtLeast(1)
                val vh = parts[10].toInt().coerceAtLeast(1)
                val dar = parts[11].toFloat().coerceIn(0.1f, 10f)
                AlphaVideoLayout(hasAlpha, rgb, alpha, vw, vh, dar)
            }.getOrNull()
        }
    }
}

internal object AlphaVideoLayoutDetector {
    private const val TAG = "AlphaVideoDetector"
    private const val CACHE_VERSION = "v1"
    private val memoryCache = ConcurrentHashMap<String, AlphaVideoLayout>()

    fun detect(context: Context, localFile: File): AlphaVideoLayout {
        val cacheKey = "${localFile.absolutePath}:${localFile.length()}"
        memoryCache[cacheKey]?.let { return it }

        val appCtx = context.applicationContext ?: context
        val sidecar = File(appCtx.cacheDir, "alpha_layout_${CACHE_VERSION}_${cacheKey.hashCode()}.txt")
        if (sidecar.exists()) {
            runCatching { sidecar.readText() }
                .getOrNull()
                ?.let { AlphaVideoLayout.deserialize(it) }
                ?.let { cached ->
                    memoryCache[cacheKey] = cached
                    return cached
                }
        }

        val detected = runCatching {
            parseVapcOrYyevaMetadata(localFile) ?: detectBySamplingFrames(localFile)
        }.onFailure { err ->
            Log.w(TAG, "Alpha layout detection failed for ${localFile.name}: ${err.message}")
        }.getOrNull() ?: AlphaVideoLayout.fullFrame()

        memoryCache[cacheKey] = detected
        runCatching { sidecar.writeText(detected.serialize()) }
        Log.d(
            TAG,
            "Layout(${localFile.name}): hasAlpha=${detected.hasAlphaMask}, rgb=${detected.rgbRect}, alpha=${detected.alphaRect}, aspect=${detected.displayAspectRatio}"
        )
        return detected
    }

    /**
     * Reads Tencent VAP (`vapc`) or YYEVA (`yyeva`) metadata atoms directly from MP4 boxes without
     * loading `mdat` into memory.
     */
    private fun parseVapcOrYyevaMetadata(file: File): AlphaVideoLayout? {
        if (!file.exists() || file.length() < 32L) return null
        RandomAccessFile(file, "r").use { raf ->
            val fileLen = raf.length()
            val header = ByteArray(16)
            var pos = 0L
            while (pos + 8L <= fileLen) {
                raf.seek(pos)
                if (raf.read(header, 0, 8) != 8) break
                val size32 = ByteBuffer.wrap(header, 0, 4).order(ByteOrder.BIG_ENDIAN).int.toLong() and 0xFFFFFFFFL
                val type = String(header, 4, 4, Charsets.US_ASCII)
                var boxHeader = 8L
                var boxSize = size32
                if (size32 == 1L) {
                    if (pos + 16L > fileLen) break
                    if (raf.read(header, 8, 8) != 8) break
                    boxSize = ByteBuffer.wrap(header, 8, 8).order(ByteOrder.BIG_ENDIAN).long
                    boxHeader = 16L
                } else if (size32 == 0L) {
                    boxSize = fileLen - pos
                }
                if (boxSize < boxHeader || pos + boxSize > fileLen) break

                if (type == "vapc" || type == "yyeva") {
                    val payloadLen = (boxSize - boxHeader).toInt().coerceAtMost(256 * 1024)
                    if (payloadLen > 16) {
                        val payload = ByteArray(payloadLen)
                        raf.seek(pos + boxHeader)
                        raf.readFully(payload)
                        parseMetadataJson(String(payload, Charsets.UTF_8))?.let { return it }
                    }
                } else if (type == "moov" && boxSize <= 8L * 1024L * 1024L) {
                    // Check inside moov for vapc/yyeva/udta without scanning mdat.
                    val moovBytes = ByteArray(boxSize.toInt())
                    raf.seek(pos)
                    raf.readFully(moovBytes)
                    val moovStr = String(moovBytes, Charsets.ISO_8859_1)
                    val vapcIdx = moovStr.indexOf("vapc").takeIf { it >= 4 } ?: moovStr.indexOf("yyeva")
                    if (vapcIdx >= 4) {
                        val jsonStart = moovStr.indexOf('{', vapcIdx)
                        val jsonEnd = moovStr.lastIndexOf('}')
                        if (jsonStart in (vapcIdx + 4) until jsonEnd) {
                            parseMetadataJson(moovStr.substring(jsonStart, jsonEnd + 1))?.let { return it }
                        }
                    }
                }
                pos += boxSize
            }
        }
        return null
    }

    private fun parseMetadataJson(raw: String): AlphaVideoLayout? {
        val start = raw.indexOf('{')
        val end = raw.lastIndexOf('}')
        if (start < 0 || end <= start) return null
        return runCatching {
            val root = JSONObject(raw.substring(start, end + 1))
            val info = root.optJSONObject("info") ?: root.optJSONObject("descript") ?: root
            val videoW = info.optInt("videoW", info.optInt("width", 0))
            val videoH = info.optInt("videoH", info.optInt("height", 0))
            val rgbArr = info.optJSONArray("rgbFrame") ?: return@runCatching null
            val alphaArr = info.optJSONArray("aFrame") ?: info.optJSONArray("alphaFrame") ?: return@runCatching null
            if (videoW <= 0 || videoH <= 0 || rgbArr.length() < 4 || alphaArr.length() < 4) {
                return@runCatching null
            }
            val rx = rgbArr.getDouble(0).toFloat()
            val ry = rgbArr.getDouble(1).toFloat()
            val rw = rgbArr.getDouble(2).toFloat()
            val rh = rgbArr.getDouble(3).toFloat()
            val ax = alphaArr.getDouble(0).toFloat()
            val ay = alphaArr.getDouble(1).toFloat()
            val aw = alphaArr.getDouble(2).toFloat()
            val ah = alphaArr.getDouble(3).toFloat()
            if (rw <= 0f || rh <= 0f || aw <= 0f || ah <= 0f) return@runCatching null

            val outW = info.optDouble("w", rw.toDouble()).toFloat()
            val outH = info.optDouble("h", rh.toDouble()).toFloat()
            val padU = 1.5f / videoW.toFloat()
            val padV = 1.5f / videoH.toFloat()

            AlphaVideoLayout(
                hasAlphaMask = true,
                rgbRect = NormalizedVideoRect(
                    left = (rx / videoW + padU).coerceIn(0f, 1f),
                    top = (ry / videoH + padV).coerceIn(0f, 1f),
                    right = ((rx + rw) / videoW - padU).coerceIn(0f, 1f),
                    bottom = ((ry + rh) / videoH - padV).coerceIn(0f, 1f)
                ),
                alphaRect = NormalizedVideoRect(
                    left = (ax / videoW + padU).coerceIn(0f, 1f),
                    top = (ay / videoH + padV).coerceIn(0f, 1f),
                    right = ((ax + aw) / videoW - padU).coerceIn(0f, 1f),
                    bottom = ((ay + ah) / videoH - padV).coerceIn(0f, 1f)
                ),
                videoWidth = videoW,
                videoHeight = videoH,
                displayAspectRatio = if (outH > 0f) outW / outH else rw / rh
            )
        }.getOrNull()
    }

    /**
     * Decodes up to 3 keyframes using MediaMetadataRetriever and inspects column/row color saturation
     * + alpha-silhouette alignment to find exact `[RGB | Alpha]`, `[Alpha | RGB]`, or `[RGB / Alpha]` splits.
     */
    private fun detectBySamplingFrames(file: File): AlphaVideoLayout {
        val retriever = MediaMetadataRetriever()
        val frames = mutableListOf<Bitmap>()
        var nativeW = 720
        var nativeH = 1280
        try {
            retriever.setDataSource(file.absolutePath)
            val rawW = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 720
            val rawH = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 1280
            val rot = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
            if (rot == 90 || rot == 270) {
                nativeW = rawH.coerceAtLeast(1)
                nativeH = rawW.coerceAtLeast(1)
            } else {
                nativeW = rawW.coerceAtLeast(1)
                nativeH = rawH.coerceAtLeast(1)
            }
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            val sampleTimesUs = if (durationMs > 300L) {
                listOf(
                    (durationMs * 180L),
                    (durationMs * 420L),
                    (durationMs * 680L)
                )
            } else {
                listOf(0L)
            }

            val maxSampleDim = 360
            val scale = min(1f, maxSampleDim.toFloat() / max(nativeW, nativeH).toFloat())
            val reqW = (nativeW * scale).toInt().coerceAtLeast(64)
            val reqH = (nativeH * scale).toInt().coerceAtLeast(64)

            for (tUs in sampleTimesUs) {
                val bmp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                    retriever.getScaledFrameAtTime(tUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, reqW, reqH)
                } else {
                    retriever.getFrameAtTime(tUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                }
                if (bmp != null) frames.add(bmp)
            }

            if (frames.isEmpty()) {
                return AlphaVideoLayout.fullFrame(nativeW, nativeH)
            }
            return analyzeSampledBitmaps(frames, nativeW, nativeH)
        } finally {
            frames.forEach { runCatching { it.recycle() } }
            runCatching { retriever.release() }
        }
    }

    private data class FramePixels(
        val w: Int,
        val h: Int,
        val px: IntArray
    ) {
        fun luma(x: Int, y: Int): Int {
            val c = px[y * w + x]
            val r = (c shr 16) and 0xFF
            val g = (c shr 8) and 0xFF
            val b = c and 0xFF
            return (r * 3 + g * 6 + b) / 10
        }

        fun sat(x: Int, y: Int): Int {
            val c = px[y * w + x]
            val r = (c shr 16) and 0xFF
            val g = (c shr 8) and 0xFF
            val b = c and 0xFF
            return max(r, max(g, b)) - min(r, min(g, b))
        }
    }

    private fun analyzeSampledBitmaps(bitmaps: List<Bitmap>, nativeW: Int, nativeH: Int): AlphaVideoLayout {
        val w = bitmaps.first().width
        val h = bitmaps.first().height
        if (w < 32 || h < 32) return AlphaVideoLayout.fullFrame(nativeW, nativeH)

        val frames = bitmaps.filter { it.width == w && it.height == h }.map { bmp ->
            val arr = IntArray(w * h)
            bmp.getPixels(arr, 0, w, 0, 0, w, h)
            FramePixels(w, h, arr)
        }
        if (frames.isEmpty()) return AlphaVideoLayout.fullFrame(nativeW, nativeH)

        // 1. Try [RGB | Alpha] (Right side greyscale mask)
        detectRightAlpha(frames, w, h, nativeW, nativeH)?.let { return it }
        // 2. Try [Alpha | RGB] (Left side greyscale mask)
        detectLeftAlpha(frames, w, h, nativeW, nativeH)?.let { return it }
        // 3. Try [RGB / Alpha] (Bottom greyscale mask)
        detectBottomAlpha(frames, w, h, nativeW, nativeH)?.let { return it }

        return AlphaVideoLayout.fullFrame(nativeW, nativeH)
    }

    private fun detectRightAlpha(
        frames: List<FramePixels>,
        w: Int,
        h: Int,
        nativeW: Int,
        nativeH: Int
    ): AlphaVideoLayout? {
        val colNonBlack = IntArray(w)
        val colGrey = IntArray(w)
        val colSatSum = LongArray(w)
        val colSamples = IntArray(w)
        val yStep = max(1, h / 120)

        for (f in frames) {
            for (x in 0 until w) {
                var y = 0
                while (y < h) {
                    val c = f.px[y * w + x]
                    val r = (c shr 16) and 0xFF
                    val g = (c shr 8) and 0xFF
                    val b = c and 0xFF
                    val luma = (r * 3 + g * 6 + b) / 10
                    val sat = max(r, max(g, b)) - min(r, min(g, b))
                    colSamples[x]++
                    colSatSum[x] += sat.toLong()
                    if (luma > 18) {
                        colNonBlack[x]++
                        if (sat <= 22) colGrey[x]++
                    }
                    y += yStep
                }
            }
        }

        val minSplitX = (w * 0.42f).toInt().coerceAtLeast(16)
        val maxSplitX = (w * 0.86f).toInt().coerceAtMost(w - 16)

        // Scan from right edge inward to find where greyscale region starts.
        var cumNonBlack = 0L
        var cumGrey = 0L
        var cumSat = 0L
        var cumSamples = 0L
        var bestSplitX = -1

        for (x in (w - 2) downTo minSplitX) {
            cumNonBlack += colNonBlack[x]
            cumGrey += colGrey[x]
            cumSat += colSatSum[x]
            cumSamples += colSamples[x]
            if (x > maxSplitX) continue

            val greyRatio = if (cumNonBlack > 0) cumGrey.toFloat() / cumNonBlack.toFloat() else 0f
            val meanSat = if (cumSamples > 0) cumSat.toFloat() / cumSamples.toFloat() else 999f

            if (greyRatio >= 0.94f && meanSat <= 8f) {
                bestSplitX = x
            } else if (bestSplitX != -1 && colNonBlack[x] > 4) {
                // Stop once we hit genuine colored RGB columns.
                val colMeanSat = colSatSum[x].toFloat() / colSamples[x].coerceAtLeast(1).toFloat()
                if (colMeanSat > 16f) break
            }
        }

        if (bestSplitX < minSplitX || cumNonBlack < (w * 0.05f).toInt()) return null

        // Snap bestSplitX onto the exact local transition column around [bestSplitX - 4 .. bestSplitX + 4].
        var refinedSplitX = bestSplitX
        var maxJumpScore = -1f
        for (cx in max(minSplitX, bestSplitX - 4)..min(maxSplitX, bestSplitX + 4)) {
            val leftSat = ((cx - 4) until cx).sumOf { colSatSum[it.coerceIn(0, w - 1)] }.toFloat() /
                max(1L, ((cx - 4) until cx).sumOf { colSamples[it.coerceIn(0, w - 1)].toLong() }).toFloat()
            val rightSat = ((cx + 1)..(cx + 4)).sumOf { colSatSum[it.coerceIn(0, w - 1)] }.toFloat() /
                max(1L, ((cx + 1)..(cx + 4)).sumOf { colSamples[it.coerceIn(0, w - 1)].toLong() }).toFloat()
            val jump = leftSat - rightSat
            if (leftSat > 14f && rightSat <= 9f && jump > maxJumpScore) {
                maxJumpScore = jump
                refinedSplitX = cx
            }
        }

        // Verify left region actually has genuine colored content (avoid false triggers on pure monochrome video).
        var leftSatPixels = 0L
        var leftNonBlack = 0L
        for (x in 2 until (refinedSplitX - 2)) {
            leftNonBlack += colNonBlack[x]
            if (colSatSum[x].toFloat() / colSamples[x].coerceAtLeast(1).toFloat() >= 14f) {
                leftSatPixels += colSamples[x]
            }
        }
        val leftTotalSamples = (2 until (refinedSplitX - 2)).sumOf { colSamples[it].toLong() }.coerceAtLeast(1L)
        if (leftNonBlack < 20L || leftSatPixels.toFloat() / leftTotalSamples.toFloat() < 0.04f) {
            return null
        }

        val splitU = refinedSplitX.toFloat() / w.toFloat()
        val padU = 2f / nativeW.toFloat()
        val padV = 1.5f / nativeH.toFloat()
        val rgbRect = NormalizedVideoRect(0f, 0f, (splitU - padU).coerceIn(0.2f, 0.9f), 1f)

        // Determine vertical bounds of the right-side alpha mask (full 0..1, top-half 0..0.5, or bottom-half 0.5..1).
        val alphaRect = selectVerticalAlphaSubRect(
            frames = frames,
            w = w,
            h = h,
            rgbRect = rgbRect,
            alphaLeftNorm = (splitU + padU).coerceIn(0.3f, 0.95f),
            alphaRightNorm = (1f - padU).coerceIn(0.4f, 1f),
            padV = padV
        ) ?: return null

        val rgbPixelW = nativeW.toFloat() * rgbRect.width
        val rgbPixelH = nativeH.toFloat() * rgbRect.height
        return AlphaVideoLayout(
            hasAlphaMask = true,
            rgbRect = rgbRect,
            alphaRect = alphaRect,
            videoWidth = nativeW,
            videoHeight = nativeH,
            displayAspectRatio = (rgbPixelW / rgbPixelH).coerceIn(0.2f, 5f)
        )
    }

    private fun detectLeftAlpha(
        frames: List<FramePixels>,
        w: Int,
        h: Int,
        nativeW: Int,
        nativeH: Int
    ): AlphaVideoLayout? {
        val colNonBlack = IntArray(w)
        val colGrey = IntArray(w)
        val colSatSum = LongArray(w)
        val colSamples = IntArray(w)
        val yStep = max(1, h / 120)

        for (f in frames) {
            for (x in 0 until w) {
                var y = 0
                while (y < h) {
                    val c = f.px[y * w + x]
                    val r = (c shr 16) and 0xFF
                    val g = (c shr 8) and 0xFF
                    val b = c and 0xFF
                    val luma = (r * 3 + g * 6 + b) / 10
                    val sat = max(r, max(g, b)) - min(r, min(g, b))
                    colSamples[x]++
                    colSatSum[x] += sat.toLong()
                    if (luma > 18) {
                        colNonBlack[x]++
                        if (sat <= 22) colGrey[x]++
                    }
                    y += yStep
                }
            }
        }

        val minSplitX = (w * 0.14f).toInt().coerceAtLeast(16)
        val maxSplitX = (w * 0.58f).toInt().coerceAtMost(w - 16)
        var cumNonBlack = 0L
        var cumGrey = 0L
        var cumSat = 0L
        var cumSamples = 0L
        var bestSplitX = -1

        for (x in 2..maxSplitX) {
            cumNonBlack += colNonBlack[x]
            cumGrey += colGrey[x]
            cumSat += colSatSum[x]
            cumSamples += colSamples[x]
            if (x < minSplitX) continue

            val greyRatio = if (cumNonBlack > 0) cumGrey.toFloat() / cumNonBlack.toFloat() else 0f
            val meanSat = if (cumSamples > 0) cumSat.toFloat() / cumSamples.toFloat() else 999f
            if (greyRatio >= 0.94f && meanSat <= 8f) {
                bestSplitX = x
            } else if (bestSplitX != -1 && colNonBlack[x] > 4) {
                val colMeanSat = colSatSum[x].toFloat() / colSamples[x].coerceAtLeast(1).toFloat()
                if (colMeanSat > 16f) break
            }
        }
        if (bestSplitX < minSplitX || cumNonBlack < (w * 0.05f).toInt()) return null

        val rightSamples = ((bestSplitX + 2) until (w - 2)).sumOf { colSamples[it].toLong() }.coerceAtLeast(1L)
        val rightColored = ((bestSplitX + 2) until (w - 2))
            .filter { colSatSum[it].toFloat() / colSamples[it].coerceAtLeast(1).toFloat() >= 14f }
            .sumOf { colSamples[it].toLong() }
        if (rightColored.toFloat() / rightSamples.toFloat() < 0.04f) return null

        val splitU = bestSplitX.toFloat() / w.toFloat()
        val padU = 2f / nativeW.toFloat()
        val padV = 1.5f / nativeH.toFloat()
        val rgbRect = NormalizedVideoRect((splitU + padU).coerceIn(0.1f, 0.8f), 0f, 1f, 1f)
        val alphaRect = selectVerticalAlphaSubRect(
            frames = frames,
            w = w,
            h = h,
            rgbRect = rgbRect,
            alphaLeftNorm = padU.coerceIn(0f, 0.1f),
            alphaRightNorm = (splitU - padU).coerceIn(0.1f, 0.7f),
            padV = padV
        ) ?: return null

        val rgbPixelW = nativeW.toFloat() * rgbRect.width
        val rgbPixelH = nativeH.toFloat() * rgbRect.height
        return AlphaVideoLayout(
            hasAlphaMask = true,
            rgbRect = rgbRect,
            alphaRect = alphaRect,
            videoWidth = nativeW,
            videoHeight = nativeH,
            displayAspectRatio = (rgbPixelW / rgbPixelH).coerceIn(0.2f, 5f)
        )
    }

    private fun detectBottomAlpha(
        frames: List<FramePixels>,
        w: Int,
        h: Int,
        nativeW: Int,
        nativeH: Int
    ): AlphaVideoLayout? {
        val rowNonBlack = IntArray(h)
        val rowGrey = IntArray(h)
        val rowSatSum = LongArray(h)
        val rowSamples = IntArray(h)
        val xStep = max(1, w / 96)

        for (f in frames) {
            for (y in 0 until h) {
                var x = 0
                while (x < w) {
                    val luma = f.luma(x, y)
                    val sat = f.sat(x, y)
                    rowSamples[y]++
                    rowSatSum[y] += sat.toLong()
                    if (luma > 18) {
                        rowNonBlack[y]++
                        if (sat <= 22) rowGrey[y]++
                    }
                    x += xStep
                }
            }
        }

        val minSplitY = (h * 0.45f).toInt().coerceAtLeast(16)
        val maxSplitY = (h * 0.78f).toInt().coerceAtMost(h - 16)
        var cumNonBlack = 0L
        var cumGrey = 0L
        var cumSat = 0L
        var cumSamples = 0L
        var bestSplitY = -1

        for (y in (h - 2) downTo minSplitY) {
            cumNonBlack += rowNonBlack[y]
            cumGrey += rowGrey[y]
            cumSat += rowSatSum[y]
            cumSamples += rowSamples[y]
            if (y > maxSplitY) continue
            val greyRatio = if (cumNonBlack > 0) cumGrey.toFloat() / cumNonBlack.toFloat() else 0f
            val meanSat = if (cumSamples > 0) cumSat.toFloat() / cumSamples.toFloat() else 999f
            if (greyRatio >= 0.94f && meanSat <= 8f) {
                bestSplitY = y
            } else if (bestSplitY != -1 && rowNonBlack[y] > 4) {
                val rSat = rowSatSum[y].toFloat() / rowSamples[y].coerceAtLeast(1).toFloat()
                if (rSat > 16f) break
            }
        }
        if (bestSplitY < minSplitY || cumNonBlack < (h * 0.05f).toInt()) return null

        val topSamples = (2 until (bestSplitY - 2)).sumOf { rowSamples[it].toLong() }.coerceAtLeast(1L)
        val topColored = (2 until (bestSplitY - 2))
            .filter { rowSatSum[it].toFloat() / rowSamples[it].coerceAtLeast(1).toFloat() >= 14f }
            .sumOf { rowSamples[it].toLong() }
        if (topColored.toFloat() / topSamples.toFloat() < 0.04f) return null

        val splitV = bestSplitY.toFloat() / h.toFloat()
        val padV = 2f / nativeH.toFloat()
        val rgbRect = NormalizedVideoRect(0f, 0f, 1f, (splitV - padV).coerceIn(0.3f, 0.85f))
        val alphaRect = NormalizedVideoRect(0f, (splitV + padV).coerceIn(0.35f, 0.9f), 1f, (1f - padV).coerceIn(0.5f, 1f))
        if (scoreMaskOverlap(frames, w, h, rgbRect, alphaRect) < 0.65f) return null

        val rgbPixelW = nativeW.toFloat() * rgbRect.width
        val rgbPixelH = nativeH.toFloat() * rgbRect.height
        return AlphaVideoLayout(
            hasAlphaMask = true,
            rgbRect = rgbRect,
            alphaRect = alphaRect,
            videoWidth = nativeW,
            videoHeight = nativeH,
            displayAspectRatio = (rgbPixelW / rgbPixelH).coerceIn(0.2f, 5f)
        )
    }

    /**
     * Picks whether a side-mounted alpha mask occupies full height (`0..1`), top half (`0..0.5`),
     * or bottom half (`0.5..1`) by maximizing RGB-vs-Alpha silhouette alignment across frames.
     */
    private fun selectVerticalAlphaSubRect(
        frames: List<FramePixels>,
        w: Int,
        h: Int,
        rgbRect: NormalizedVideoRect,
        alphaLeftNorm: Float,
        alphaRightNorm: Float,
        padV: Float
    ): NormalizedVideoRect? {
        val axStart = (alphaLeftNorm * w).toInt().coerceIn(0, w - 1)
        val axEnd = (alphaRightNorm * w).toInt().coerceIn(axStart + 1, w)
        var minActiveY = h
        var maxActiveY = -1
        var brightMaskCount = 0
        var darkMaskCount = 0

        for (f in frames) {
            for (y in 0 until h step 2) {
                for (x in axStart until axEnd step 2) {
                    val l = f.luma(x, y)
                    if (l > 24) {
                        if (y < minActiveY) minActiveY = y
                        if (y > maxActiveY) maxActiveY = y
                    }
                    if (l >= 160) brightMaskCount++
                    if (l <= 24) darkMaskCount++
                }
            }
        }
        // Alpha mask must actually show opaque foreground AND transparent background.
        if (brightMaskCount == 0 || darkMaskCount == 0 || maxActiveY < 0) return null

        val candidates = buildList {
            add(NormalizedVideoRect(alphaLeftNorm, padV, alphaRightNorm, 1f - padV))
            if (maxActiveY <= (h * 0.53f).toInt()) {
                add(NormalizedVideoRect(alphaLeftNorm, padV, alphaRightNorm, 0.5f - padV))
            }
            if (minActiveY >= (h * 0.47f).toInt()) {
                add(NormalizedVideoRect(alphaLeftNorm, 0.5f + padV, alphaRightNorm, 1f - padV))
            }
        }

        var bestRect: NormalizedVideoRect? = null
        var bestScore = Float.NEGATIVE_INFINITY
        for (cand in candidates) {
            val score = scoreMaskOverlap(frames, w, h, rgbRect, cand)
            if (score > bestScore) {
                bestScore = score
                bestRect = cand
            }
        }
        return if (bestScore >= 0.65f) bestRect else null
    }

    /**
     * Measures how well bright RGB content (`luma > 38`) sits inside opaque alpha (`alpha > 24`)
     * AND transparent regions (`alpha < 12`) align with black RGB (`luma < 38`).
     */
    private fun scoreMaskOverlap(
        frames: List<FramePixels>,
        w: Int,
        h: Int,
        rgbRect: NormalizedVideoRect,
        alphaRect: NormalizedVideoRect
    ): Float {
        var totalSamples = 0
        var consistent = 0
        var brightRgbCovered = 0
        var brightRgbTotal = 0

        val gridCols = 24
        val gridRows = 36
        for (f in frames) {
            for (gy in 0 until gridRows) {
                val ny = (gy + 0.5f) / gridRows.toFloat()
                val ry = ((rgbRect.top + ny * rgbRect.height) * h).toInt().coerceIn(0, h - 1)
                val ay = ((alphaRect.top + ny * alphaRect.height) * h).toInt().coerceIn(0, h - 1)
                for (gx in 0 until gridCols) {
                    val nx = (gx + 0.5f) / gridCols.toFloat()
                    val rx = ((rgbRect.left + nx * rgbRect.width) * w).toInt().coerceIn(0, w - 1)
                    val ax = ((alphaRect.left + nx * alphaRect.width) * w).toInt().coerceIn(0, w - 1)

                    val rgbLuma = f.luma(rx, ry)
                    val alphaLuma = f.luma(ax, ay)
                    totalSamples++
                    if (rgbLuma > 38) {
                        brightRgbTotal++
                        if (alphaLuma > 22) {
                            brightRgbCovered++
                            consistent++
                        }
                    } else if (alphaLuma < 18 || rgbLuma <= 38) {
                        consistent++
                    }
                }
            }
        }
        if (totalSamples == 0 || brightRgbTotal < 8) return 0f
        val recall = brightRgbCovered.toFloat() / brightRgbTotal.toFloat()
        val overall = consistent.toFloat() / totalSamples.toFloat()
        return recall * 0.7f + overall * 0.3f
    }
}

private val sharedVideoReleaseScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

/**
 * Shared transparent OpenGL ES MP4/WebM player supporting side-by-side / stacked Alpha-Mask MP4s
 * as well as standard non-masked MP4s on a transparent `TextureView`.
 */
@Composable
fun AlphaMaskMp4Player(
    mp4Source: String?,
    fallbackEmoji: String = "",
    withAudio: Boolean = true,
    isLooping: Boolean = false,
    scaleMode: AlphaVideoScaleMode = AlphaVideoScaleMode.FIT,
    modifier: Modifier = Modifier,
    onFirstFrame: (() -> Unit)? = null,
    onFinished: (() -> Unit)? = null,
    onError: ((String) -> Unit)? = null
) {
    val cleanSource = mp4Source?.trim().orEmpty()
    val context = LocalContext.current

    var playableFile by remember(cleanSource) { mutableStateOf<File?>(null) }
    var detectedLayout by remember(cleanSource) { mutableStateOf<AlphaVideoLayout?>(null) }
    var prepFailed by remember(cleanSource) { mutableStateOf(false) }

    LaunchedEffect(cleanSource) {
        playableFile = null
        detectedLayout = null
        prepFailed = false
        if (cleanSource.isEmpty()) {
            prepFailed = true
            onError?.invoke("Empty video source")
            return@LaunchedEffect
        }
        val resolvedFile = withContext(Dispatchers.IO) {
            if (cleanSource.startsWith("/")) {
                File(cleanSource).takeIf { it.exists() && it.length() > 0L }
            } else {
                val cached = RoomEntryVideoPrefetcher.cachedPath(context, cleanSource)
                val path = cached ?: RoomEntryVideoPrefetcher.downloadNow(context, cleanSource)
                path?.let { File(it) }?.takeIf { it.exists() && it.length() > 0L }
            }
        }
        if (resolvedFile == null) {
            prepFailed = true
            onError?.invoke("Failed to load video: $cleanSource")
            return@LaunchedEffect
        }
        val layout = withContext(Dispatchers.IO) {
            AlphaVideoLayoutDetector.detect(context, resolvedFile)
        }
        playableFile = resolvedFile
        detectedLayout = layout
    }

    val readyFile = playableFile
    val readyLayout = detectedLayout

    if (prepFailed && fallbackEmoji.isNotEmpty()) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Text(text = fallbackEmoji, fontSize = 96.sp)
        }
        return
    }

    if (readyFile == null || readyLayout == null) {
        Box(modifier = modifier)
        return
    }

    Box(modifier = modifier.clipToBounds()) {
        var playerRef by remember(readyFile.absolutePath) { mutableStateOf<MediaPlayer?>(null) }
        var renderThreadRef by remember(readyFile.absolutePath) { mutableStateOf<AlphaGlRenderThread?>(null) }
        var audioFocusRequestRef by remember(readyFile.absolutePath) { mutableStateOf<AudioFocusRequest?>(null) }
        var legacyFocusListenerRef by remember(readyFile.absolutePath) {
            mutableStateOf<AudioManager.OnAudioFocusChangeListener?>(null)
        }
        var isDisposed by remember(readyFile.absolutePath) { mutableStateOf(false) }

        fun abandonAudioFocusIfHeld() {
            if (!withAudio) return
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            val req = audioFocusRequestRef
            val listener = legacyFocusListenerRef
            audioFocusRequestRef = null
            legacyFocusListenerRef = null
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && req != null) {
                runCatching { am.abandonAudioFocusRequest(req) }
            } else if (listener != null) {
                @Suppress("DEPRECATION")
                runCatching { am.abandonAudioFocus(listener) }
            }
        }

        fun requestAudioFocusIfNeeded(audioAttrs: AudioAttributes) {
            if (!withAudio) return
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            abandonAudioFocusIfHeld()
            val listener = AudioManager.OnAudioFocusChangeListener { }
            legacyFocusListenerRef = listener
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(audioAttrs)
                    .setOnAudioFocusChangeListener(listener)
                    .build()
                audioFocusRequestRef = req
                runCatching { am.requestAudioFocus(req) }
            } else {
                @Suppress("DEPRECATION")
                runCatching {
                    am.requestAudioFocus(
                        listener,
                        AudioManager.STREAM_MUSIC,
                        AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
                    )
                }
            }
        }

        fun releaseResourcesAsync() {
            val mp = playerRef
            val renderer = renderThreadRef
            playerRef = null
            renderThreadRef = null
            abandonAudioFocusIfHeld()
            if (mp == null && renderer == null) return
            renderer?.shutdown()
            sharedVideoReleaseScope.launch {
                runCatching { mp?.stop() }
                runCatching { mp?.release() }
            }
        }

        DisposableEffect(readyFile.absolutePath, withAudio, isLooping, scaleMode) {
            isDisposed = false
            onDispose {
                isDisposed = true
                releaseResourcesAsync()
            }
        }

        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                TextureView(ctx).apply {
                    isOpaque = false
                    surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                        override fun onSurfaceTextureAvailable(st: SurfaceTexture, w: Int, h: Int) {
                            if (isDisposed) return
                            releaseResourcesAsync()

                            val firstFrameNotified = AtomicBoolean(false)
                            val renderer = AlphaGlRenderThread(
                                outputTexture = st,
                                initialWidth = w,
                                initialHeight = h,
                                layout = readyLayout,
                                scaleMode = scaleMode,
                                onVideoSurfaceReady = { videoSurface ->
                                    if (isDisposed) {
                                        runCatching { videoSurface.release() }
                                        return@AlphaGlRenderThread
                                    }
                                    try {
                                        val mp = MediaPlayer()
                                        playerRef = mp
                                        mp.setSurface(videoSurface)
                                        mp.isLooping = isLooping
                                        if (withAudio) {
                                            val audioAttrs = resolveMediaAudioAttributes(ctx)
                                            mp.setAudioAttributes(audioAttrs)
                                            requestAudioFocusIfNeeded(audioAttrs)
                                        }
                                        mp.setDataSource(readyFile.absolutePath)
                                        mp.setOnPreparedListener { readyMp ->
                                            if (isDisposed || playerRef !== readyMp) {
                                                sharedVideoReleaseScope.launch {
                                                    runCatching { readyMp.stop() }
                                                    runCatching { readyMp.release() }
                                                }
                                                return@setOnPreparedListener
                                            }
                                            if (!withAudio) {
                                                readyMp.setVolume(0f, 0f)
                                            } else {
                                                readyMp.setVolume(1f, 1f)
                                            }
                                            readyMp.start()
                                        }
                                        mp.setOnCompletionListener {
                                            abandonAudioFocusIfHeld()
                                            if (!isDisposed) post { onFinished?.invoke() }
                                        }
                                        mp.setOnErrorListener { _, what, extra ->
                                            abandonAudioFocusIfHeld()
                                            if (!isDisposed) {
                                                post { onError?.invoke("MediaPlayer error what=$what extra=$extra") }
                                            }
                                            true
                                        }
                                        mp.prepareAsync()
                                    } catch (t: Throwable) {
                                        abandonAudioFocusIfHeld()
                                        if (!isDisposed) {
                                            post { onError?.invoke(t.message ?: "Video setup failed") }
                                        }
                                    }
                                },
                                onFirstFrameRendered = {
                                    if (firstFrameNotified.compareAndSet(false, true) && !isDisposed) {
                                        post { onFirstFrame?.invoke() }
                                    }
                                }
                            )
                            renderThreadRef = renderer
                            renderer.start()
                        }

                        override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, w: Int, h: Int) {
                            renderThreadRef?.updateViewport(w, h)
                        }

                        override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                            releaseResourcesAsync()
                            return true
                        }

                        override fun onSurfaceTextureUpdated(st: SurfaceTexture) = Unit
                    }
                }
            }
        )
    }
}

private fun resolveMediaAudioAttributes(ctx: Context): AudioAttributes {
    val am = ctx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    @Suppress("DEPRECATION")
    val voiceCommActive = am != null && (
        am.mode == AudioManager.MODE_IN_COMMUNICATION || am.isSpeakerphoneOn
        )
    return if (voiceCommActive) {
        AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
    } else {
        AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
            .build()
    }
}

/**
 * Renders video frames from a `MediaPlayer`-backed `SurfaceTexture` onto a transparent `TextureView`
 * using OpenGL ES 2.0, compositing RGB and Alpha-Mask rectangles with premultiplied alpha.
 */
private class AlphaGlRenderThread(
    private val outputTexture: SurfaceTexture,
    initialWidth: Int,
    initialHeight: Int,
    private val layout: AlphaVideoLayout,
    private val scaleMode: AlphaVideoScaleMode,
    private val onVideoSurfaceReady: (Surface) -> Unit,
    private val onFirstFrameRendered: () -> Unit
) : Thread("AuraAlphaGlRenderer") {

    private val lock = Object()
    private val stopped = AtomicBoolean(false)
    private var frameAvailable = false
    private var viewW = initialWidth.coerceAtLeast(1)
    private var viewH = initialHeight.coerceAtLeast(1)

    private var egl: EGL10? = null
    private var eglDisplay: EGLDisplay = EGL10.EGL_NO_DISPLAY
    private var eglContext: EGLContext = EGL10.EGL_NO_CONTEXT
    private var eglSurface: EGLSurface = EGL10.EGL_NO_SURFACE

    private var videoTexId = 0
    private var videoSurfaceTexture: SurfaceTexture? = null
    private var videoSurface: Surface? = null

    private var program = 0
    private var aPosLoc = -1
    private var aTexLoc = -1
    private var uStMatrixLoc = -1
    private var uTexLoc = -1
    private var uRgbRectLoc = -1
    private var uAlphaRectLoc = -1
    private var uHasAlphaLoc = -1

    private val stMatrix = FloatArray(16).apply { Matrix.setIdentityM(this, 0) }
    private val vertexData = FloatArray(16)
    private val vertexBuffer: FloatBuffer = ByteBuffer
        .allocateDirect(16 * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()

    fun updateViewport(w: Int, h: Int) {
        synchronized(lock) {
            viewW = w.coerceAtLeast(1)
            viewH = h.coerceAtLeast(1)
            lock.notifyAll()
        }
    }

    fun shutdown() {
        stopped.set(true)
        synchronized(lock) {
            lock.notifyAll()
        }
    }

    override fun run() {
        if (!initEgl()) {
            cleanup()
            return
        }
        if (!initGl()) {
            cleanup()
            return
        }

        // Clear initial EGL surface to full transparent so TextureView never flashes black/uninitialized pixels.
        GLES20.glViewport(0, 0, viewW, viewH)
        GLES20.glClearColor(0f, 0f, 0f, 0f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)
        egl?.eglSwapBuffers(eglDisplay, eglSurface)

        val vst = SurfaceTexture(videoTexId)
        videoSurfaceTexture = vst
        vst.setOnFrameAvailableListener {
            synchronized(lock) {
                frameAvailable = true
                lock.notifyAll()
            }
        }
        val vs = Surface(vst)
        videoSurface = vs
        onVideoSurfaceReady(vs)

        var firstFrameSent = false
        while (!stopped.get()) {
            var drawNow = false
            synchronized(lock) {
                if (!frameAvailable && !stopped.get()) {
                    try {
                        lock.wait(500L)
                    } catch (_: InterruptedException) {
                    }
                }
                if (frameAvailable && !stopped.get()) {
                    frameAvailable = false
                    drawNow = true
                }
            }
            if (stopped.get()) break
            if (!drawNow) continue

            val updated = runCatching {
                vst.updateTexImage()
                vst.getTransformMatrix(stMatrix)
                true
            }.getOrDefault(false)
            if (!updated) continue

            drawFrame()
            egl?.eglSwapBuffers(eglDisplay, eglSurface)
            if (!firstFrameSent) {
                firstFrameSent = true
                onFirstFrameRendered()
            }
        }

        cleanup()
    }

    private fun initEgl(): Boolean {
        val eglInst = EGLContext.getEGL() as? EGL10 ?: return false
        egl = eglInst
        val display = eglInst.eglGetDisplay(EGL10.EGL_DEFAULT_DISPLAY)
        if (display == EGL10.EGL_NO_DISPLAY) return false
        eglDisplay = display

        val version = IntArray(2)
        if (!eglInst.eglInitialize(display, version)) return false

        val configSpec = intArrayOf(
            EGL10.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
            EGL10.EGL_SURFACE_TYPE, EGL10.EGL_WINDOW_BIT,
            EGL10.EGL_RED_SIZE, 8,
            EGL10.EGL_GREEN_SIZE, 8,
            EGL10.EGL_BLUE_SIZE, 8,
            EGL10.EGL_ALPHA_SIZE, 8,
            EGL10.EGL_DEPTH_SIZE, 0,
            EGL10.EGL_STENCIL_SIZE, 0,
            EGL10.EGL_NONE
        )
        val configs = arrayOfNulls<EGLConfig>(1)
        val numConfigs = IntArray(1)
        if (!eglInst.eglChooseConfig(display, configSpec, configs, 1, numConfigs) || numConfigs[0] <= 0) {
            return false
        }
        val config = configs[0] ?: return false

        val ctxAttribs = intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL10.EGL_NONE)
        val ctx = eglInst.eglCreateContext(display, config, EGL10.EGL_NO_CONTEXT, ctxAttribs)
        if (ctx == null || ctx == EGL10.EGL_NO_CONTEXT) return false
        eglContext = ctx

        val surface = eglInst.eglCreateWindowSurface(display, config, outputTexture, null)
        if (surface == null || surface == EGL10.EGL_NO_SURFACE) return false
        eglSurface = surface

        return eglInst.eglMakeCurrent(display, surface, surface, ctx)
    }

    private fun initGl(): Boolean {
        val vsCode = """
            attribute vec2 aPosition;
            attribute vec2 aNormUv;
            varying vec2 vNormUv;
            void main() {
                gl_Position = vec4(aPosition, 0.0, 1.0);
                vNormUv = aNormUv;
            }
        """.trimIndent()

        val fsCode = """
            #extension GL_OES_EGL_image_external : require
            precision mediump float;
            varying vec2 vNormUv;
            uniform samplerExternalOES sTexture;
            uniform mat4 uSTMatrix;
            uniform vec4 uRgbRect;
            uniform vec4 uAlphaRect;
            uniform int uHasAlpha;
            void main() {
                vec2 rgbImg = vec2(
                    mix(uRgbRect.x, uRgbRect.z, vNormUv.x),
                    mix(uRgbRect.y, uRgbRect.w, vNormUv.y)
                );
                vec2 rgbTex = (uSTMatrix * vec4(rgbImg.x, 1.0 - rgbImg.y, 0.0, 1.0)).xy;
                vec3 rgb = texture2D(sTexture, rgbTex).rgb;
                if (uHasAlpha == 0) {
                    gl_FragColor = vec4(rgb, 1.0);
                    return;
                }
                vec2 alphaImg = vec2(
                    mix(uAlphaRect.x, uAlphaRect.z, vNormUv.x),
                    mix(uAlphaRect.y, uAlphaRect.w, vNormUv.y)
                );
                vec2 alphaTex = (uSTMatrix * vec4(alphaImg.x, 1.0 - alphaImg.y, 0.0, 1.0)).xy;
                float rawAlpha = texture2D(sTexture, alphaTex).g;
                float alpha = clamp((rawAlpha - 0.025) / 0.95, 0.0, 1.0);
                gl_FragColor = vec4(rgb * alpha, alpha);
            }
        """.trimIndent()

        val vs = compileShader(GLES20.GL_VERTEX_SHADER, vsCode)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fsCode)
        if (vs == 0 || fs == 0) return false

        program = GLES20.glCreateProgram().also { prog ->
            GLES20.glAttachShader(prog, vs)
            GLES20.glAttachShader(prog, fs)
            GLES20.glLinkProgram(prog)
        }
        GLES20.glDeleteShader(vs)
        GLES20.glDeleteShader(fs)

        val linkStatus = IntArray(1)
        GLES20.glGetProgramiv(program, GLES20.GL_LINK_STATUS, linkStatus, 0)
        if (linkStatus[0] != GLES20.GL_TRUE) {
            Log.e("AlphaGlRender", "Program link failed: ${GLES20.glGetProgramInfoLog(program)}")
            return false
        }

        aPosLoc = GLES20.glGetAttribLocation(program, "aPosition")
        aTexLoc = GLES20.glGetAttribLocation(program, "aNormUv")
        uStMatrixLoc = GLES20.glGetUniformLocation(program, "uSTMatrix")
        uTexLoc = GLES20.glGetUniformLocation(program, "sTexture")
        uRgbRectLoc = GLES20.glGetUniformLocation(program, "uRgbRect")
        uAlphaRectLoc = GLES20.glGetUniformLocation(program, "uAlphaRect")
        uHasAlphaLoc = GLES20.glGetUniformLocation(program, "uHasAlpha")

        val textures = IntArray(1)
        GLES20.glGenTextures(1, textures, 0)
        videoTexId = textures[0]
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, videoTexId)
        GLES20.glTexParameteri(
            GLES11Ext.GL_TEXTURE_EXTERNAL_OES,
            GLES20.GL_TEXTURE_MIN_FILTER,
            GLES20.GL_LINEAR
        )
        GLES20.glTexParameteri(
            GLES11Ext.GL_TEXTURE_EXTERNAL_OES,
            GLES20.GL_TEXTURE_MAG_FILTER,
            GLES20.GL_LINEAR
        )
        GLES20.glTexParameteri(
            GLES11Ext.GL_TEXTURE_EXTERNAL_OES,
            GLES20.GL_TEXTURE_WRAP_S,
            GLES20.GL_CLAMP_TO_EDGE
        )
        GLES20.glTexParameteri(
            GLES11Ext.GL_TEXTURE_EXTERNAL_OES,
            GLES20.GL_TEXTURE_WRAP_T,
            GLES20.GL_CLAMP_TO_EDGE
        )

        return videoTexId != 0
    }

    private fun drawFrame() {
        val w: Int
        val h: Int
        synchronized(lock) {
            w = viewW
            h = viewH
        }
        GLES20.glViewport(0, 0, w, h)
        GLES20.glDisable(GLES20.GL_BLEND)
        GLES20.glClearColor(0f, 0f, 0f, 0f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)

        val viewAspect = w.toFloat() / h.toFloat()
        val videoAspect = layout.displayAspectRatio.coerceIn(0.1f, 10f)
        val topY: Float
        val botY: Float
        val leftX: Float
        val rightX: Float
        when (scaleMode) {
            AlphaVideoScaleMode.FIT -> {
                val sx: Float
                val sy: Float
                if (videoAspect > viewAspect) {
                    sx = 1f
                    sy = viewAspect / videoAspect
                } else {
                    sx = videoAspect / viewAspect
                    sy = 1f
                }
                leftX = -sx; rightX = sx; topY = sy; botY = -sy
            }
            AlphaVideoScaleMode.CENTER_CROP -> {
                val sx: Float
                val sy: Float
                if (videoAspect > viewAspect) {
                    sx = videoAspect / viewAspect
                    sy = 1f
                } else {
                    sx = 1f
                    sy = viewAspect / videoAspect
                }
                leftX = -sx; rightX = sx; topY = sy; botY = -sy
            }
            AlphaVideoScaleMode.FILL_WIDTH_TOP -> {
                val syHeight = (viewAspect / videoAspect) * 2f
                leftX = -1f
                rightX = 1f
                topY = 1f
                botY = 1f - syHeight
            }
        }

        // Triangle strip: Top-Left, Bottom-Left, Top-Right, Bottom-Right (with top-down UV 0..1)
        vertexData[0] = leftX;  vertexData[1] = topY;  vertexData[2] = 0f; vertexData[3] = 0f
        vertexData[4] = leftX;  vertexData[5] = botY;  vertexData[6] = 0f; vertexData[7] = 1f
        vertexData[8] = rightX; vertexData[9] = topY;  vertexData[10] = 1f; vertexData[11] = 0f
        vertexData[12] = rightX; vertexData[13] = botY; vertexData[14] = 1f; vertexData[15] = 1f
        vertexBuffer.clear()
        vertexBuffer.put(vertexData).position(0)

        GLES20.glUseProgram(program)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, videoTexId)
        GLES20.glUniform1i(uTexLoc, 0)
        GLES20.glUniformMatrix4fv(uStMatrixLoc, 1, false, stMatrix, 0)

        val rgb = layout.rgbRect
        GLES20.glUniform4f(uRgbRectLoc, rgb.left, rgb.top, rgb.right, rgb.bottom)
        val alpha = layout.alphaRect
        if (layout.hasAlphaMask && alpha != null) {
            GLES20.glUniform1i(uHasAlphaLoc, 1)
            GLES20.glUniform4f(uAlphaRectLoc, alpha.left, alpha.top, alpha.right, alpha.bottom)
        } else {
            GLES20.glUniform1i(uHasAlphaLoc, 0)
            GLES20.glUniform4f(uAlphaRectLoc, 0f, 0f, 1f, 1f)
        }

        vertexBuffer.position(0)
        GLES20.glVertexAttribPointer(aPosLoc, 2, GLES20.GL_FLOAT, false, 16, vertexBuffer)
        GLES20.glEnableVertexAttribArray(aPosLoc)

        vertexBuffer.position(2)
        GLES20.glVertexAttribPointer(aTexLoc, 2, GLES20.GL_FLOAT, false, 16, vertexBuffer)
        GLES20.glEnableVertexAttribArray(aTexLoc)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)

        GLES20.glDisableVertexAttribArray(aPosLoc)
        GLES20.glDisableVertexAttribArray(aTexLoc)
    }

    private fun compileShader(type: Int, code: String): Int {
        val shader = GLES20.glCreateShader(type)
        if (shader == 0) return 0
        GLES20.glShaderSource(shader, code)
        GLES20.glCompileShader(shader)
        val status = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) {
            Log.e("AlphaGlRender", "Shader compile error: ${GLES20.glGetShaderInfoLog(shader)}")
            GLES20.glDeleteShader(shader)
            return 0
        }
        return shader
    }

    private fun cleanup() {
        runCatching { videoSurface?.release() }
        videoSurface = null
        runCatching { videoSurfaceTexture?.setOnFrameAvailableListener(null) }
        runCatching { videoSurfaceTexture?.release() }
        videoSurfaceTexture = null

        if (videoTexId != 0) {
            runCatching { GLES20.glDeleteTextures(1, intArrayOf(videoTexId), 0) }
            videoTexId = 0
        }
        if (program != 0) {
            runCatching { GLES20.glDeleteProgram(program) }
            program = 0
        }

        val e = egl
        if (e != null && eglDisplay != EGL10.EGL_NO_DISPLAY) {
            runCatching {
                e.eglMakeCurrent(
                    eglDisplay,
                    EGL10.EGL_NO_SURFACE,
                    EGL10.EGL_NO_SURFACE,
                    EGL10.EGL_NO_CONTEXT
                )
            }
            if (eglSurface != EGL10.EGL_NO_SURFACE) {
                runCatching { e.eglDestroySurface(eglDisplay, eglSurface) }
                eglSurface = EGL10.EGL_NO_SURFACE
            }
            if (eglContext != EGL10.EGL_NO_CONTEXT) {
                runCatching { e.eglDestroyContext(eglDisplay, eglContext) }
                eglContext = EGL10.EGL_NO_CONTEXT
            }
            runCatching { e.eglTerminate(eglDisplay) }
            eglDisplay = EGL10.EGL_NO_DISPLAY
        }
        egl = null
    }
}
