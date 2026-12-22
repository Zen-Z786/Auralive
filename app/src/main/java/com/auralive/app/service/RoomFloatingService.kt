package com.auralive.app.service

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.view.animation.LinearInterpolator
import androidx.compose.ui.graphics.toArgb
import androidx.core.app.NotificationCompat
import com.auralive.app.MainActivity
import com.auralive.app.R
import com.auralive.app.data.RoomCatalog
import com.auralive.app.data.runtimeStr
import com.auralive.app.room.FloatingRoomBridge
import com.auralive.app.room.FloatingRoomSnapshot
import com.auralive.app.utils.MomentImageHelper
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sin

class RoomFloatingService : Service() {

    companion object {
        const val ACTION_START = "com.auralive.app.action.START_FLOATING"
        const val ACTION_STOP_ROOM = "com.auralive.app.action.STOP_ROOM"
        const val EXTRA_OPEN_ROOM = "extra_open_room"

        private const val CHANNEL_ID = "aura_live_room_channel"
        private const val NOTIFICATION_ID = 4101

        fun start(context: Context) {
            val intent = Intent(context, RoomFloatingService::class.java).apply {
                action = ACTION_START
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, RoomFloatingService::class.java))
        }
    }

    private var windowManager: WindowManager? = null
    private var overlayView: FloatingOverlayView? = null
    private var overlayParams: WindowManager.LayoutParams? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP_ROOM) {
            FloatingRoomBridge.requestCloseRoom()
            stopSelf()
            return START_NOT_STICKY
        }

        val snapshot = FloatingRoomBridge.snapshot.value
        val roomName = snapshot?.roomName ?: runtimeStr("Live Voice Room", "लाइव वॉइस रूम")
        val hostName = snapshot?.hostName ?: "Aura Live"

        createNotificationChannel()
        val notification = buildNotification(roomName = roomName, hostName = hostName)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        if (Settings.canDrawOverlays(this)) {
            showOrUpdateOverlay(snapshot)
        }

        return START_NOT_STICKY
    }

    override fun onDestroy() {
        removeOverlay()
        super.onDestroy()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java) ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Aura Live Room",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = runtimeStr(
                    "Active Aura Live voice room notification",
                    "ऑरा लाइव के सक्रिय रूम की सूचना"
                )
            }
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(roomName: String, hostName: String): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPEN_ROOM, true)
        }
        val openPendingIntent = PendingIntent.getActivity(
            this,
            101,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, RoomFloatingService::class.java).apply {
            action = ACTION_STOP_ROOM
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            102,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(runtimeStr("Aura Live room is active", "ऑरा लाइव रूम चल रहा है"))
            .setContentText("$roomName • ${runtimeStr("Host", "होस्ट")}: $hostName")
            .setOngoing(true)
            .setContentIntent(openPendingIntent)
            .addAction(0, runtimeStr("Close", "बंद करें"), stopPendingIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun showOrUpdateOverlay(snapshot: FloatingRoomSnapshot?) {
        val roomPhotoPath = snapshot?.roomPhotoPath
        val roomGradientIndex = snapshot?.roomGradientIndex ?: 0
        val roomEmoji = snapshot?.roomEmoji?.ifBlank { "🎵" } ?: "🎵"
        if (overlayView != null) {
            overlayView?.updateRoomVisual(roomPhotoPath, roomGradientIndex, roomEmoji)
            return
        }

        val wm = getSystemService(WINDOW_SERVICE) as? WindowManager ?: return
        windowManager = wm

        val density = resources.displayMetrics.density
        val bubbleSizePx = (82 * density).toInt()
        val layoutType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            bubbleSizePx,
            bubbleSizePx,
            layoutType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (24 * density).toInt()
            y = (220 * density).toInt()
        }
        overlayParams = params

        val view = FloatingOverlayView(
            context = this,
            roomPhotoPath = roomPhotoPath,
            roomGradientIndex = roomGradientIndex,
            roomEmoji = roomEmoji,
            onTapOpen = {
                FloatingRoomBridge.requestOpenRoom()
                val intent = Intent(this, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    putExtra(EXTRA_OPEN_ROOM, true)
                }
                startActivity(intent)
                stopSelf()
            },
            onTapClose = {
                FloatingRoomBridge.requestCloseRoom()
                stopSelf()
            },
            onDragBy = { dx, dy ->
                val p = overlayParams ?: return@FloatingOverlayView
                p.x += dx
                p.y += dy
                try {
                    windowManager?.updateViewLayout(overlayView, p)
                } catch (_: Exception) {
                }
            }
        )
        overlayView = view

        try {
            wm.addView(view, params)
        } catch (_: Exception) {
            overlayView = null
        }
    }

    private fun removeOverlay() {
        val view = overlayView ?: return
        view.stopAnimation()
        try {
            windowManager?.removeView(view)
        } catch (_: Exception) {
        }
        overlayView = null
    }
}

@SuppressLint("ViewConstructor")
private class FloatingOverlayView(
    context: Context,
    roomPhotoPath: String?,
    roomGradientIndex: Int,
    roomEmoji: String,
    private val onTapOpen: () -> Unit,
    private val onTapClose: () -> Unit,
    private val onDragBy: (Int, Int) -> Unit
) : View(context) {

    private var currentPhotoPath: String? = null
    private var currentGradientIndex: Int = roomGradientIndex
    private var currentEmoji: String = roomEmoji
    private var roomBitmap: Bitmap? = null
    private val clipPath = Path()
    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private var showCloseBadge = false
    private var wavePhase = 0f

    private val handler = Handler(Looper.getMainLooper())
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private var downRawX = 0f
    private var downRawY = 0f
    private var lastRawX = 0f
    private var lastRawY = 0f
    private var isDragging = false
    private var longPressTriggered = false

    private val longPressRunnable = Runnable {
        longPressTriggered = true
        showCloseBadge = !showCloseBadge
        invalidate()
    }

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#140D24")
        style = Paint.Style.FILL
    }
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }
    private val wavePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FBCFE8")
        strokeCap = Paint.Cap.ROUND
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    private val closeCirclePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#EF4444")
        style = Paint.Style.FILL
    }
    private val closeBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.STROKE
    }
    private val closeXPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        strokeCap = Paint.Cap.ROUND
    }

    private var closeBadgeCenterX = 0f
    private var closeBadgeCenterY = 0f
    private var closeBadgeRadius = 0f

    private val animator = ValueAnimator.ofFloat(0f, (2 * Math.PI).toFloat()).apply {
        duration = 1200L
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener {
            wavePhase = it.animatedValue as Float
            invalidate()
        }
        start()
    }

    init {
        updateRoomVisual(roomPhotoPath, roomGradientIndex, roomEmoji)
    }

    fun updateRoomVisual(photoPath: String?, gradientIndex: Int, emoji: String) {
        currentGradientIndex = gradientIndex
        currentEmoji = emoji.ifBlank { "🎵" }
        val normalized = photoPath?.trim()?.takeIf { it.isNotEmpty() }
        if (normalized != currentPhotoPath) {
            currentPhotoPath = normalized
            roomBitmap = null
            if (normalized != null) {
                loadRoomDpBitmapAsync(normalized)
            }
        }
        invalidate()
    }

    private fun loadRoomDpBitmapAsync(path: String) {
        Thread {
            val loaded = try {
                if (path.startsWith("http://") || path.startsWith("https://")) {
                    val conn = (URL(path).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 5000
                        readTimeout = 7000
                        instanceFollowRedirects = true
                    }
                    try {
                        conn.inputStream.use { stream -> BitmapFactory.decodeStream(stream) }
                    } finally {
                        conn.disconnect()
                    }
                } else if (File(path).exists()) {
                    MomentImageHelper.loadBitmapFromPath(path)
                } else {
                    null
                }
            } catch (_: Exception) {
                null
            }
            handler.post {
                if (currentPhotoPath == path) {
                    roomBitmap = loaded
                    invalidate()
                }
            }
        }.start()
    }

    fun stopAnimation() {
        handler.removeCallbacks(longPressRunnable)
        animator.cancel()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        val cx = w / 2f
        val cy = h / 2f
        val radius = (minOf(w, h) * 0.40f)

        ringPaint.strokeWidth = w * 0.065f
        ringPaint.shader = LinearGradient(
            0f,
            0f,
            w,
            h,
            intArrayOf(
                Color.parseColor("#8B5CF6"),
                Color.parseColor("#EC4899"),
                Color.parseColor("#F97316")
            ),
            null,
            Shader.TileMode.CLAMP
        )

        val grads = RoomCatalog.roomCardGradients[currentGradientIndex.mod(RoomCatalog.roomCardGradients.size)]
        bgPaint.shader = LinearGradient(
            cx - radius,
            cy - radius,
            cx + radius,
            cy + radius,
            grads.map { it.toArgb() }.toIntArray(),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, radius, bgPaint)

        val bmp = roomBitmap
        if (bmp != null && !bmp.isRecycled) {
            clipPath.reset()
            clipPath.addCircle(cx, cy, radius, Path.Direction.CW)
            canvas.save()
            canvas.clipPath(clipPath)
            val srcSize = min(bmp.width, bmp.height)
            val srcLeft = (bmp.width - srcSize) / 2
            val srcTop = (bmp.height - srcSize) / 2
            val srcRect = Rect(srcLeft, srcTop, srcLeft + srcSize, srcTop + srcSize)
            val dstRect = RectF(cx - radius, cy - radius, cx + radius, cy + radius)
            canvas.drawBitmap(bmp, srcRect, dstRect, bitmapPaint)
            canvas.restore()
        } else {
            // Room emoji fallback when no custom room DP bitmap is loaded
            textPaint.textSize = radius * 0.72f
            canvas.drawText(currentEmoji, cx, cy + radius * 0.22f, textPaint)
        }

        canvas.drawCircle(cx, cy, radius, ringPaint)

        // Animated 5-bar sound wave at bottom of Room DP
        val barOffsets = floatArrayOf(-0.28f, -0.14f, 0f, 0.14f, 0.28f)
        wavePaint.strokeWidth = radius * 0.10f
        barOffsets.forEachIndexed { idx, xRatio ->
            val mod = 0.55f + 0.45f * sin(wavePhase + idx * 1.1f)
            val barH = radius * 0.30f * mod
            val bx = cx + radius * xRatio
            val baseY = cy + radius * 0.58f
            canvas.drawLine(bx, baseY - barH / 2f, bx, baseY + barH / 2f, wavePaint)
        }

        if (showCloseBadge) {
            closeBadgeRadius = radius * 0.36f
            closeBadgeCenterX = cx + radius * 0.78f
            closeBadgeCenterY = cy - radius * 0.78f
            closeBorderPaint.strokeWidth = radius * 0.06f
            closeXPaint.strokeWidth = radius * 0.08f

            canvas.drawCircle(closeBadgeCenterX, closeBadgeCenterY, closeBadgeRadius, closeCirclePaint)
            canvas.drawCircle(closeBadgeCenterX, closeBadgeCenterY, closeBadgeRadius, closeBorderPaint)

            val xr = closeBadgeRadius * 0.42f
            canvas.drawLine(
                closeBadgeCenterX - xr,
                closeBadgeCenterY - xr,
                closeBadgeCenterX + xr,
                closeBadgeCenterY + xr,
                closeXPaint
            )
            canvas.drawLine(
                closeBadgeCenterX + xr,
                closeBadgeCenterY - xr,
                closeBadgeCenterX - xr,
                closeBadgeCenterY + xr,
                closeXPaint
            )
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downRawX = event.rawX
                downRawY = event.rawY
                lastRawX = event.rawX
                lastRawY = event.rawY
                isDragging = false
                longPressTriggered = false
                handler.postDelayed(longPressRunnable, 480L)
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val totalDx = event.rawX - downRawX
                val totalDy = event.rawY - downRawY
                if (!isDragging && (abs(totalDx) > touchSlop || abs(totalDy) > touchSlop)) {
                    isDragging = true
                    handler.removeCallbacks(longPressRunnable)
                }
                if (isDragging) {
                    val dx = (event.rawX - lastRawX).toInt()
                    val dy = (event.rawY - lastRawY).toInt()
                    onDragBy(dx, dy)
                    lastRawX = event.rawX
                    lastRawY = event.rawY
                }
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                handler.removeCallbacks(longPressRunnable)
                if (!isDragging && !longPressTriggered && event.actionMasked == MotionEvent.ACTION_UP) {
                    if (showCloseBadge && isInsideCloseBadge(event.x, event.y)) {
                        onTapClose()
                    } else if (showCloseBadge) {
                        showCloseBadge = false
                        invalidate()
                    } else {
                        onTapOpen()
                    }
                }
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun isInsideCloseBadge(x: Float, y: Float): Boolean {
        val dx = x - closeBadgeCenterX
        val dy = y - closeBadgeCenterY
        val hitR = closeBadgeRadius * 1.6f
        return dx * dx + dy * dy <= hitR * hitR
    }

    private fun extractInitials(name: String): String {
        return name.trim()
            .split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifBlank { "AL" }
    }
}
