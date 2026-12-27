package com.auralive.app.ui.components

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.widget.ImageView
import androidx.compose.foundation.Image
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.opensource.svgaplayer.SVGACallback
import com.opensource.svgaplayer.SVGAImageView
import com.opensource.svgaplayer.SVGAParser
import com.opensource.svgaplayer.SVGAVideoEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.InputStream
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
import java.util.zip.ZipInputStream

object AuraSvgaParser {
    @Volatile
    private var initialized = false
    val iconCache = ConcurrentHashMap<String, ImageBitmap>()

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

    fun getOrLoadIconBitmap(context: Context, rawSource: String?): ImageBitmap? {
        val cleanSource = rawSource?.trim().orEmpty()
        if (cleanSource.isEmpty()) return null
        iconCache[cleanSource]?.let { return it }

        val stream: InputStream? = try {
            when {
                cleanSource.startsWith("http://", true) ||
                    cleanSource.startsWith("https://", true) -> {
                    val cached = RoomEntryVideoPrefetcher.cachedPath(context, cleanSource)
                    val file = cached?.let(::File)
                    if (file != null && file.exists() && file.canRead() && file.length() > 0L) {
                        FileInputStream(file)
                    } else {
                        null
                    }
                }
                cleanSource.startsWith("content://", true) ->
                    context.contentResolver.openInputStream(Uri.parse(cleanSource))
                cleanSource.startsWith("file://", true) &&
                    !cleanSource.startsWith("file:///android_asset/", true) -> {
                    val file = File(Uri.parse(cleanSource).path.orEmpty())
                    if (file.exists() && file.canRead()) FileInputStream(file) else null
                }
                cleanSource.startsWith("/") -> {
                    val file = File(cleanSource)
                    if (file.exists() && file.canRead()) FileInputStream(file) else null
                }
                else -> {
                    val assetPath = cleanSource
                        .removePrefix("file:///android_asset/")
                        .removePrefix("assets/")
                    context.assets.open(assetPath)
                }
            }
        } catch (_: Throwable) {
            null
        }

        val extracted = stream?.use { raw ->
            try {
                ZipInputStream(raw).use { zis ->
                    var found: ImageBitmap? = null
                    var entry = zis.nextEntry
                    while (entry != null) {
                        val name = entry.name.lowercase()
                        if (!entry.isDirectory &&
                            (name.endsWith(".png") || name.endsWith(".webp") || name.endsWith(".jpg"))
                        ) {
                            val bmp = BitmapFactory.decodeStream(zis)
                            if (bmp != null) {
                                found = bmp.asImageBitmap()
                                break
                            }
                        }
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                    found
                }
            } catch (_: Throwable) {
                null
            }
        }

        if (extracted != null) {
            iconCache[cleanSource] = extracted
        }
        return extracted
    }
}

/**
 * Renders the opaque gift icon extracted from an SVGA file at frame 0 (zero fade-in delay)
 * for launch-from-seat, fly-to-seat, and arrival animations.
 */
@Composable
fun SvgaStaticIcon(
    svgaSource: String?,
    fallbackEmoji: String,
    modifier: Modifier = Modifier,
    fallbackFontSize: TextUnit = 26.sp
) {
    val cleanSource = svgaSource?.trim().orEmpty()
    val context = LocalContext.current
    var bitmap by remember(cleanSource) {
        mutableStateOf(
            if (cleanSource.isNotEmpty()) AuraSvgaParser.iconCache[cleanSource] else null
        )
    }

    LaunchedEffect(cleanSource) {
        if (bitmap == null && cleanSource.isNotEmpty()) {
            bitmap = withContext(Dispatchers.IO) {
                AuraSvgaParser.getOrLoadIconBitmap(context, cleanSource)
            }
        }
    }

    val readyBmp = bitmap
    val isRemoteUrl = cleanSource.startsWith("http://", ignoreCase = true) ||
        cleanSource.startsWith("https://", ignoreCase = true)
    if (readyBmp != null) {
        Image(
            bitmap = readyBmp,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = modifier
        )
    } else if (isRemoteUrl) {
        SvgaFrameView(
            svgaSource = cleanSource,
            loops = 0,
            modifier = modifier
        )
    } else {
        androidx.compose.foundation.layout.Box(
            modifier = modifier,
            contentAlignment = androidx.compose.ui.Alignment.Center
        ) {
            Text(
                text = fallbackEmoji,
                fontSize = fallbackFontSize
            )
        }
    }
}

/**
 * Plays an SVGA animation from any of 3 sources:
 * 1. App assets folder (e.g. "gifts/red_rose.svga", "sample_aura_frame.svga", "file:///android_asset/...")
 * 2. Phone local file (e.g. "/storage/...", "file:///...", "content://...")
 * 3. Internet URL (e.g. "https://...", "http://...")
 *
 * Uses [loops] = 0 for infinite looping (frames) or [loops] = 1 for single-play gifts.
 * Never crashes on missing/invalid files; reports failure via [onError].
 */
@Composable
fun SvgaFrameView(
    svgaSource: String?,
    modifier: Modifier = Modifier,
    loops: Int = 0,
    scaleType: ImageView.ScaleType = ImageView.ScaleType.FIT_CENTER,
    onFinished: (() -> Unit)? = null,
    onError: ((failedSource: String) -> Unit)? = null
) {
    val cleanSource = svgaSource?.trim().orEmpty()
    val latestOnFinished by rememberUpdatedState(onFinished)
    val latestOnError by rememberUpdatedState(onError)

    if (cleanSource.isEmpty()) {
        DisposableEffect(Unit) {
            latestOnError?.invoke("(empty SVGA path)")
            onDispose {}
        }
        return
    }

    val context = LocalContext.current
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    var videoEntity by remember(cleanSource) {
        mutableStateOf<SVGAVideoEntity?>(null)
    }

    DisposableEffect(cleanSource) {
        var isCancelled = false
        var cancelNetwork: (() -> Unit)? = null
        var downloadJob: Job? = null
        videoEntity = null

        fun dispatchError() {
            mainHandler.post {
                if (!isCancelled) {
                    videoEntity = null
                    latestOnError?.invoke(cleanSource)
                }
            }
        }

        val callback = object : SVGAParser.ParseCompletion {
            override fun onComplete(videoItem: SVGAVideoEntity) {
                mainHandler.post {
                    if (!isCancelled) {
                        videoEntity = videoItem
                    }
                }
            }

            override fun onError() {
                dispatchError()
            }
        }

        try {
            val parser = AuraSvgaParser.get(context)
            when {
                cleanSource.startsWith("http://", ignoreCase = true) ||
                    cleanSource.startsWith("https://", ignoreCase = true) -> {
                    fun decodeCachedFileOrFallback(file: File) {
                        val cacheCallback = object : SVGAParser.ParseCompletion {
                            override fun onComplete(videoItem: SVGAVideoEntity) {
                                callback.onComplete(videoItem)
                            }

                            override fun onError() {
                                runCatching { file.delete() }
                                if (!isCancelled) {
                                    mainHandler.post {
                                        if (!isCancelled) {
                                            runCatching {
                                                cancelNetwork = parser.decodeFromURL(URL(cleanSource), callback)
                                            }.onFailure { dispatchError() }
                                        }
                                    }
                                }
                            }
                        }
                        parser.decodeFromInputStream(
                            FileInputStream(file),
                            file.absolutePath,
                            cacheCallback,
                            true
                        )
                    }

                    val cachedPath = RoomEntryVideoPrefetcher.cachedPath(context, cleanSource)
                    val cachedFile = cachedPath?.let(::File)
                    if (cachedFile != null && cachedFile.exists() && cachedFile.canRead() && cachedFile.length() > 0L) {
                        decodeCachedFileOrFallback(cachedFile)
                    } else {
                        downloadJob = CoroutineScope(Dispatchers.IO).launch {
                            val downloadedPath = RoomEntryVideoPrefetcher.downloadNow(context, cleanSource)
                            if (isCancelled) return@launch
                            val file = downloadedPath?.let(::File)
                            mainHandler.post {
                                if (isCancelled) return@post
                                try {
                                    if (file != null && file.exists() && file.canRead() && file.length() > 0L) {
                                        decodeCachedFileOrFallback(file)
                                    } else {
                                        cancelNetwork = parser.decodeFromURL(URL(cleanSource), callback)
                                    }
                                } catch (_: Throwable) {
                                    dispatchError()
                                }
                            }
                        }
                    }
                }

                cleanSource.startsWith("content://", ignoreCase = true) -> {
                    val stream = context.contentResolver.openInputStream(Uri.parse(cleanSource))
                    if (stream != null) {
                        parser.decodeFromInputStream(stream, cleanSource, callback, true)
                    } else {
                        dispatchError()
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
                        dispatchError()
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
                        dispatchError()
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
                        dispatchError()
                    }
                }
            }
        } catch (_: Throwable) {
            dispatchError()
        }

        onDispose {
            isCancelled = true
            downloadJob?.cancel()
            try {
                cancelNetwork?.invoke()
            } catch (_: Throwable) {
            }
            videoEntity = null
        }
    }

    val entity = videoEntity ?: return
    key(cleanSource, entity) {
        var svgaViewRef by remember { mutableStateOf<SVGAImageView?>(null) }

        DisposableEffect(cleanSource, entity) {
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
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    this.scaleType = scaleType
                    this.loops = loops
                    clearsAfterStop = false
                    clearsAfterDetached = false
                    isClickable = false
                    isFocusable = false
                    alpha = 1f
                    elevation = 0f
                    clearColorFilter()
                    setBackgroundColor(android.graphics.Color.TRANSPARENT)
                    callback = object : SVGACallback {
                        override fun onPause() = Unit
                        override fun onFinished() {
                            mainHandler.post {
                                latestOnFinished?.invoke()
                            }
                        }
                        override fun onRepeat() = Unit
                        override fun onStep(frame: Int, percentage: Double) = Unit
                    }
                    svgaViewRef = this
                }
            },
            update = { view ->
                svgaViewRef = view
                try {
                    if (view.tag !== entity) {
                        view.tag = entity
                        view.loops = loops
                        view.setVideoItem(entity)
                        view.startAnimation()
                    } else if (loops == 0 && !view.isAnimating) {
                        view.startAnimation()
                    }
                } catch (_: Throwable) {
                    latestOnError?.invoke(cleanSource)
                }
            }
        )
    }
}
