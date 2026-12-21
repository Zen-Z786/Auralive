package com.auralive.app.ui.components

import android.content.Context
import android.net.Uri
import android.widget.ImageView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.opensource.svgaplayer.SVGAImageView
import com.opensource.svgaplayer.SVGAParser
import com.opensource.svgaplayer.SVGAVideoEntity
import java.io.File
import java.io.FileInputStream
import java.net.URL

private object AuraSvgaParser {
    @Volatile
    private var initialized = false

    fun get(context: Context): SVGAParser {
        val parser = SVGAParser.shareParser()
        if (!initialized) {
            synchronized(this) {
                if (!initialized) {
                    parser.init(context.applicationContext)
                    initialized = true
                }
            }
        }
        return parser
    }
}

/**
 * Plays an SVGA animation seamlessly in an infinite loop from any of 3 sources:
 * 1. App assets folder (e.g. "sample_aura_frame.svga", "file:///android_asset/...")
 * 2. Phone local file (e.g. "/storage/...", "file:///...", "content://...")
 * 3. Internet URL (e.g. "https://...", "http://...")
 *
 * Fails silently with zero crash if the SVGA file is missing or cannot be decoded,
 * leaving only the profile photo visible underneath.
 */
@Composable
fun SvgaFrameView(
    svgaSource: String?,
    modifier: Modifier = Modifier
) {
    val cleanSource = svgaSource?.trim().orEmpty()
    if (cleanSource.isEmpty()) return

    val context = LocalContext.current
    var videoEntity by remember(cleanSource) { mutableStateOf<SVGAVideoEntity?>(null) }

    DisposableEffect(cleanSource) {
        var isCancelled = false
        var cancelNetwork: (() -> Unit)? = null
        videoEntity = null

        val callback = object : SVGAParser.ParseCompletion {
            override fun onComplete(videoItem: SVGAVideoEntity) {
                if (!isCancelled) {
                    videoEntity = videoItem
                }
            }

            override fun onError() {
                if (!isCancelled) {
                    videoEntity = null
                }
            }
        }

        try {
            val parser = AuraSvgaParser.get(context)
            when {
                cleanSource.startsWith("http://", ignoreCase = true) ||
                    cleanSource.startsWith("https://", ignoreCase = true) -> {
                    cancelNetwork = parser.decodeFromURL(URL(cleanSource), callback)
                }

                cleanSource.startsWith("content://", ignoreCase = true) -> {
                    val stream = context.contentResolver.openInputStream(Uri.parse(cleanSource))
                    if (stream != null) {
                        parser.decodeFromInputStream(stream, cleanSource, callback, true)
                    } else {
                        videoEntity = null
                    }
                }

                cleanSource.startsWith("file://", ignoreCase = true) &&
                    !cleanSource.startsWith("file:///android_asset/", ignoreCase = true) -> {
                    val filePath = Uri.parse(cleanSource).path.orEmpty()
                    val file = File(filePath)
                    if (file.exists() && file.canRead() && file.length() > 0L) {
                        parser.decodeFromInputStream(
                            FileInputStream(file),
                            file.absolutePath,
                            callback,
                            true
                        )
                    } else {
                        videoEntity = null
                    }
                }

                cleanSource.startsWith("/") -> {
                    val file = File(cleanSource)
                    if (file.exists() && file.canRead() && file.length() > 0L) {
                        parser.decodeFromInputStream(
                            FileInputStream(file),
                            file.absolutePath,
                            callback,
                            true
                        )
                    } else {
                        videoEntity = null
                    }
                }

                else -> {
                    val assetPath = cleanSource
                        .removePrefix("file:///android_asset/")
                        .removePrefix("assets/")
                    val assetExists = try {
                        context.assets.open(assetPath).use { true }
                    } catch (_: Throwable) {
                        false
                    }
                    if (assetExists) {
                        parser.decodeFromAssets(assetPath, callback)
                    } else {
                        videoEntity = null
                    }
                }
            }
        } catch (_: Throwable) {
            videoEntity = null
        }

        onDispose {
            isCancelled = true
            try {
                cancelNetwork?.invoke()
            } catch (_: Throwable) {
            }
            videoEntity = null
        }
    }

    val entity = videoEntity ?: return
    var svgaViewRef by remember { mutableStateOf<SVGAImageView?>(null) }

    DisposableEffect(entity) {
        onDispose {
            svgaViewRef?.let { view ->
                try {
                    view.stopAnimation(true)
                    view.clear()
                } catch (_: Throwable) {
                }
            }
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            SVGAImageView(ctx).apply {
                scaleType = ImageView.ScaleType.FIT_CENTER
                loops = 0 // infinite loop
                clearsAfterStop = false
                clearsAfterDetached = false
                isClickable = false
                isFocusable = false
                setBackgroundColor(android.graphics.Color.TRANSPARENT)
                svgaViewRef = this
            }
        },
        update = { view ->
            svgaViewRef = view
            try {
                if (view.tag !== entity) {
                    view.tag = entity
                    view.loops = 0
                    view.setVideoItem(entity)
                    view.startAnimation()
                } else if (!view.isAnimating) {
                    view.startAnimation()
                }
            } catch (_: Throwable) {
            }
        }
    )
}
