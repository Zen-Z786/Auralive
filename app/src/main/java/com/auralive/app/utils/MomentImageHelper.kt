package com.auralive.app.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Image compressor matching Picxora specs:
 * - Avatar: max 512px WebP, quality 80, ~120 KB cap
 * - Photo (Moment / Room cover): max 1080px WebP, quality 80, ~240 KB cap
 * - Thumbnail: max 360px WebP, quality 70, ~40 KB cap
 */
object MomentImageHelper {

    const val AVATAR_MAX_DIMENSION = 512
    const val AVATAR_QUALITY = 80
    const val AVATAR_MAX_BYTES = 120 * 1024

    const val PHOTO_MAX_DIMENSION = 1080
    const val PHOTO_QUALITY = 80
    const val PHOTO_MAX_BYTES = 240 * 1024

    const val THUMB_MAX_DIMENSION = 360
    const val THUMB_QUALITY = 70
    const val THUMB_MAX_BYTES = 40 * 1024

    @Suppress("DEPRECATION")
    private fun webpLossyFormat(): Bitmap.CompressFormat =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            Bitmap.CompressFormat.WEBP
        }

    fun createTempCameraImage(context: Context): Pair<File, Uri> {
        val cacheDir = File(context.cacheDir, "camera").apply { mkdirs() }
        val file = File(cacheDir, "cam_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        return file to uri
    }

    fun compressAvatarToWebpBytes(context: Context, sourceUri: Uri): ByteArray? {
        return compressUriToWebpBytes(
            context = context,
            sourceUri = sourceUri,
            maxDimension = AVATAR_MAX_DIMENSION,
            initialQuality = AVATAR_QUALITY,
            maxBytes = AVATAR_MAX_BYTES
        )
    }

    fun compressPhotoToWebpBytes(
        context: Context,
        sourceUri: Uri,
        maxDimension: Int = PHOTO_MAX_DIMENSION,
        initialQuality: Int = PHOTO_QUALITY,
        maxBytes: Int = PHOTO_MAX_BYTES
    ): ByteArray? {
        return compressUriToWebpBytes(
            context = context,
            sourceUri = sourceUri,
            maxDimension = maxDimension,
            initialQuality = initialQuality,
            maxBytes = maxBytes
        )
    }

    fun compressUriToWebpBytes(
        context: Context,
        sourceUri: Uri,
        maxDimension: Int = PHOTO_MAX_DIMENSION,
        initialQuality: Int = PHOTO_QUALITY,
        maxBytes: Int = PHOTO_MAX_BYTES
    ): ByteArray? {
        return try {
            val decoded = decodeOrientedBitmap(context, sourceUri, maxDimension) ?: return null
            val largest = max(decoded.width, decoded.height)
            val scaled = if (largest > maxDimension) {
                val ratio = maxDimension.toFloat() / largest.toFloat()
                val w = (decoded.width * ratio).roundToInt().coerceAtLeast(1)
                val h = (decoded.height * ratio).roundToInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(decoded, w, h, true).also {
                    if (it !== decoded) decoded.recycle()
                }
            } else {
                decoded
            }

            val format = webpLossyFormat()
            var quality = initialQuality.coerceIn(28, 100)
            var resultBytes: ByteArray
            try {
                do {
                    val baos = ByteArrayOutputStream()
                    scaled.compress(format, quality, baos)
                    resultBytes = baos.toByteArray()
                    quality -= 8
                } while (resultBytes.size > maxBytes && quality >= 28)
            } finally {
                if (!scaled.isRecycled) scaled.recycle()
            }
            resultBytes
        } catch (_: Exception) {
            null
        }
    }

    fun persistWebpBytesToFile(
        context: Context,
        bytes: ByteArray,
        subDir: String = "media_cache",
        filePrefix: String = "aura"
    ): String? {
        return try {
            val dir = File(context.filesDir, subDir).apply { mkdirs() }
            val destFile = File(dir, "${filePrefix}_${System.currentTimeMillis()}.webp")
            FileOutputStream(destFile).use { it.write(bytes) }
            destFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    fun persistUriToMomentFile(context: Context, sourceUri: Uri): String? {
        val bytes = compressPhotoToWebpBytes(context, sourceUri) ?: return null
        return persistWebpBytesToFile(
            context = context,
            bytes = bytes,
            subDir = "moments",
            filePrefix = "moment"
        )
    }

    fun loadBitmapFromPath(path: String): Bitmap? {
        if (path.startsWith("http://") || path.startsWith("https://")) return null
        return try {
            val file = File(path)
            if (!file.exists()) return null
            BitmapFactory.decodeFile(file.absolutePath)
        } catch (_: Exception) {
            null
        }
    }

    private fun decodeOrientedBitmap(context: Context, sourceUri: Uri, maxDim: Int): Bitmap? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(sourceUri)?.use { input ->
            BitmapFactory.decodeStream(input, null, boundsOpts)
        }
        var sampleSize = 1
        val longest = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
        if (longest > maxDim) {
            while ((longest / sampleSize) > maxDim * 2) {
                sampleSize *= 2
            }
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val rawBitmap = context.contentResolver.openInputStream(sourceUri)?.use { input ->
            BitmapFactory.decodeStream(input, null, decodeOpts)
        } ?: return null

        val rotation = readExifRotation(context, sourceUri)
        return if (rotation != 0f) {
            val matrix = Matrix().apply { postRotate(rotation) }
            Bitmap.createBitmap(rawBitmap, 0, 0, rawBitmap.width, rawBitmap.height, matrix, true)
                .also { if (it !== rawBitmap) rawBitmap.recycle() }
        } else {
            rawBitmap
        }
    }

    private fun readExifRotation(context: Context, uri: Uri): Float {
        return try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                val exif = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    ExifInterface(input)
                } else {
                    return 0f
                }
                when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f
        } catch (_: Exception) {
            0f
        }
    }
}
