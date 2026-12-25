package com.gaur.lockify

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.ComponentName
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.view.MotionEvent
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.animation.ValueAnimator
import android.view.animation.LinearInterpolator
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Optional third-party AOD overlay. It uses a dim screen wake lock because Android
 * apps cannot draw on a fully powered-off panel. This is not Samsung's native low-power AOD.
 */
class AodService : Service() {
    companion object {
        const val ACTION_START = "com.gaur.lockify.AOD_START"
        const val ACTION_STOP = "com.gaur.lockify.AOD_STOP"
        private const val CHANNEL = "lockify_aod"
        private const val NOTIFICATION_ID = 7401
    }

    private lateinit var windowManager: WindowManager
    private lateinit var powerManager: PowerManager
    private var overlay: AodClockView? = null
    private var unlockOverlay: View? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private val handler = Handler(Looper.getMainLooper())
    private var receiverRegistered = false

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> showAod()
                Intent.ACTION_SCREEN_ON -> hideAod()
                Intent.ACTION_USER_PRESENT -> { hideAod(); showUnlockFlourish() }
                MusicNotificationListener.ACTION_MEDIA_CHANGED -> overlay?.invalidate()
            }
        }
    }

    private val minuteTick = object : Runnable {
        override fun run() {
            overlay?.invalidate()
            handler.postDelayed(this, 60_000L)
        }
    }

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        powerManager = getSystemService(POWER_SERVICE) as PowerManager
        createNotificationChannel()
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
            addAction(MusicNotificationListener.ACTION_MEDIA_CHANGED)
        }
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(screenReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        else @Suppress("DEPRECATION") registerReceiver(screenReceiver, filter)
        receiverRegistered = true
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            hideAod()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }
        startForeground(NOTIFICATION_ID, buildNotification())
        // Recover the AOD if Android recreates the sticky service while the display is already off.
        if (!powerManager.isInteractive) handler.post { showAod() }
        return START_STICKY
    }

    private fun showAod() {
        if (!android.provider.Settings.canDrawOverlays(this) || overlay != null) return
        try {
            val lock = powerManager.newWakeLock(
                PowerManager.SCREEN_DIM_WAKE_LOCK,
                "GaurLockify:AOD"
            )
            lock.setReferenceCounted(false)
            lock.acquire()
            wakeLock = lock

            val view = AodClockView(this)
            overlay = view
            val type = if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                android.graphics.PixelFormat.OPAQUE
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                screenBrightness = 0.005f
            }
            windowManager.addView(view, params)
            handler.removeCallbacks(minuteTick)
            handler.postDelayed(minuteTick, 60_000L)
        } catch (_: Exception) {
            overlay = null
            wakeLock?.let { if (it.isHeld) it.release() }
            wakeLock = null
        }
    }

    private fun showUnlockFlourish() {
        if (!android.provider.Settings.canDrawOverlays(this)) return
        try {
            unlockOverlay?.let { try { windowManager.removeView(it) } catch (_: Exception) { } }
            val view = UnlockFlourishView(this)
            unlockOverlay = view
            val type = if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE
            val params = WindowManager.LayoutParams(
                150, 150, type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                android.graphics.PixelFormat.TRANSLUCENT
            ).apply { gravity = Gravity.CENTER; screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE }
            windowManager.addView(view, params)
            handler.postDelayed({
                try { windowManager.removeView(view) } catch (_: Exception) { }
                if (unlockOverlay === view) unlockOverlay = null
            }, 720L)
        } catch (_: Exception) { unlockOverlay = null }
    }

    private fun hideAod() {
        handler.removeCallbacks(minuteTick)
        overlay?.let { view ->
            try { windowManager.removeView(view) } catch (_: Exception) { }
        }
        overlay = null
        wakeLock?.let { if (it.isHeld) it.release() }
        wakeLock = null
    }

    override fun onDestroy() {
        hideAod()
        if (receiverRegistered) {
            try { unregisterReceiver(screenReceiver) } catch (_: Exception) { }
        }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(CHANNEL, "Always-On Display", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val builder = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, CHANNEL) else Notification.Builder(this)
        return builder.setContentTitle("GAUR LOCKIFY is active")
            .setContentText("Screen-off AOD service is ready")
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setOngoing(true)
            .build()
    }
}


private class UnlockFlourishView(context: Context) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF9BD8FF.toInt()
        style = Paint.Style.STROKE
        strokeWidth = 3f
    }
    private var progress = 0f
    private val animator = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 680L
        interpolator = android.view.animation.DecelerateInterpolator()
        addUpdateListener { progress = it.animatedValue as Float; invalidate() }
    }
    override fun onAttachedToWindow() { super.onAttachedToWindow(); animator.start() }
    override fun onDetachedFromWindow() { animator.cancel(); super.onDetachedFromWindow() }
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val radius = (18f + progress * 46f) * resources.displayMetrics.density
        paint.alpha = ((1f-progress)*220).toInt().coerceIn(0,220)
        canvas.drawCircle(width/2f, height/2f, radius, paint)
        paint.alpha = ((1f-progress)*110).toInt().coerceIn(0,110)
        canvas.drawCircle(width/2f, height/2f, radius*.58f, paint)
    }
}

private class AodClockView(context: Context) : View(context) {
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFE5F2FF.toInt()
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
    }
    private val dimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF7890A8.toInt()
        textAlign = Paint.Align.CENTER
        textSize = 13f
    }
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF6DCBFF.toInt()
        style = Paint.Style.STROKE
        strokeWidth = 4f
        strokeCap = Paint.Cap.ROUND
    }
    private var battery = 0
    private var charging = false
    private val mediaManager = context.getSystemService(MediaSessionManager::class.java)
    private var animationPhase = 0f
    private val chargePrefs = context.getSharedPreferences("lockify", Context.MODE_PRIVATE)
    private val chargeAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
        val speed = chargePrefs.getFloat("charge_speed", 1f).coerceIn(0.5f, 2.5f)
        duration = (1400L / speed).toLong()
        repeatCount = ValueAnimator.INFINITE
        repeatMode = ValueAnimator.REVERSE
        interpolator = LinearInterpolator()
        addUpdateListener { animationPhase = it.animatedValue as Float; invalidate() }
    }
    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) ?: 0
            val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
            battery = if (scale > 0) level * 100 / scale else level
            val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
            if (charging && !chargeAnimator.isStarted) chargeAnimator.start()
            if (!charging && chargeAnimator.isStarted) chargeAnimator.cancel()
            invalidate()
        }
    }

    init {
        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        context.registerReceiver(batteryReceiver, filter)
        val sticky = context.registerReceiver(null, filter)
        val level = sticky?.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) ?: 0
        val scale = sticky?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        battery = if (scale > 0) level * 100 / scale else level
        val status = sticky?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
        if (charging) chargeAnimator.start()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (charging && !chargeAnimator.isStarted) chargeAnimator.start()
    }

    override fun onDetachedFromWindow() {
        chargeAnimator.cancel()
        try { context.unregisterReceiver(batteryReceiver) } catch (_: Exception) { }
        super.onDetachedFromWindow()
    }

    private fun activePlayingController(): MediaController? {
        return try {
            mediaManager.getActiveSessions(ComponentName(context, MusicNotificationListener::class.java))
                .firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
        } catch (_: Exception) { null }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action != MotionEvent.ACTION_UP || event.y < height - 115f) return true
        val controller = activePlayingController() ?: return true
        when {
            event.x < width * .38f -> controller.transportControls.skipToPrevious()
            event.x > width * .62f -> controller.transportControls.skipToNext()
            else -> controller.transportControls.pause()
        }
        invalidate()
        return true
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(android.graphics.Color.BLACK)
        val cx = width / 2f
        val cy = height / 2f
        val now = Date()
        textPaint.textSize = 72f
        canvas.drawText(SimpleDateFormat("HH:mm", Locale.getDefault()).format(now), cx, cy, textPaint)
        dimPaint.textSize = 15f
        canvas.drawText(SimpleDateFormat("EEE, d MMM", Locale.getDefault()).format(now), cx, cy + 35f, dimPaint)
        dimPaint.textSize = 12f
        canvas.drawText("BATTERY  $battery%", cx, cy + 100f, dimPaint)
        val controller = activePlayingController()
        if (controller != null) {
            val metadata = controller.metadata
            val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty().take(32)
            val artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST).orEmpty().take(38)
            dimPaint.textSize = 13f
            canvas.drawText(title, cx, height - 145f, dimPaint)
            dimPaint.textSize = 10f
            canvas.drawText(artist, cx, height - 125f, dimPaint)
            val buttonY = height - 76f
            val buttonRadius = 18f
            for (x in floatArrayOf(width * .25f, width * .5f, width * .75f)) {
                canvas.drawCircle(x, buttonY, buttonRadius, ringPaint.apply { style = Paint.Style.STROKE; strokeWidth = 1.5f })
            }
            dimPaint.textSize = 18f
            canvas.drawText("‹", width * .25f, buttonY + 6f, textPaint)
            canvas.drawText(if (controller.playbackState?.state == PlaybackState.STATE_PLAYING) "Ⅱ" else "▶", width * .5f, buttonY + 6f, textPaint)
            canvas.drawText("›", width * .75f, buttonY + 6f, textPaint)
        }
        if (charging) {
            val radius = 35f
            val style = chargePrefs.getInt("charge_style", 0).coerceIn(0, 9)
            val color = chargePrefs.getInt("charge_color", 0xFF6DCBFF.toInt())
            val centerY = cy + 130f
            val sweep = 100f + animationPhase * 260f
            ringPaint.color = color
            ringPaint.strokeWidth = 4f
            ringPaint.style = Paint.Style.STROKE
            when (style) {
                0 -> canvas.drawArc(cx-radius, centerY-radius, cx+radius, centerY+radius, -90f, sweep, false, ringPaint)
                1 -> {
                    ringPaint.style = Paint.Style.FILL
                    val fill = 0.18f + animationPhase * 0.64f
                    canvas.drawRoundRect(cx-13f, centerY+25f-70f*fill, cx+13f, centerY+25f, 13f, 13f, ringPaint)
                    ringPaint.style = Paint.Style.STROKE
                    canvas.drawRoundRect(cx-18f, centerY-50f, cx+18f, centerY+30f, 12f, 12f, ringPaint)
                }
                2 -> for (i in 0..2) canvas.drawCircle(cx, centerY, 13f+i*13f+animationPhase*7f, ringPaint)
                3 -> for (i in 0..7) {
                    val p = (i+1)/8f
                    ringPaint.alpha = if (p <= animationPhase) 255 else 70
                    canvas.drawRoundRect(cx-28f+p*7f, centerY+28f, cx-23f+p*7f, centerY-8f, 3f, 3f, ringPaint)
                }
                4 -> for (i in 0..11) {
                    val a = (i * 30f + animationPhase * 360f) * Math.PI / 180.0
                    val x = cx + kotlin.math.cos(a).toFloat() * 28f
                    val y = centerY + kotlin.math.sin(a).toFloat() * 28f
                    canvas.drawCircle(x, y, 2.5f, ringPaint)
                }
                5 -> {
                    canvas.drawArc(cx-39f, centerY-39f, cx+39f, centerY+39f, -90f, sweep, false, ringPaint)
                    canvas.drawArc(cx-27f, centerY-27f, cx+27f, centerY+27f, 90f, -sweep, false, ringPaint)
                }
                6 -> {
                    canvas.drawCircle(cx, centerY, 12f+animationPhase*5f, ringPaint)
                    canvas.drawCircle(cx, centerY, 29f, ringPaint)
                    canvas.drawCircle(cx, centerY, 39f, ringPaint)
                }
                7 -> {
                    canvas.drawCircle(cx, centerY, 33f, ringPaint)
                    val a = animationPhase * 6.28318f
                    canvas.drawCircle(cx+kotlin.math.cos(a)*33f, centerY+kotlin.math.sin(a)*33f, 5f, ringPaint)
                }
                8 -> for (i in 0..8) {
                    val x = cx - 32f + i*8f
                    val h = 9f + kotlin.math.abs(kotlin.math.sin(animationPhase*6.28f+i*.7f))*25f
                    canvas.drawLine(x, centerY+h, x, centerY-h, ringPaint)
                }
                else -> {
                    ringPaint.alpha = 90
                    canvas.drawCircle(cx, centerY, 40f, ringPaint)
                    ringPaint.alpha = 190
                    canvas.drawCircle(cx, centerY, 28f+animationPhase*5f, ringPaint)
                    ringPaint.alpha = 255
                    canvas.drawArc(cx-38f, centerY-38f, cx+38f, centerY+38f, -90f, sweep, false, ringPaint)
                }
            }
            ringPaint.alpha = 255
            ringPaint.style = Paint.Style.STROKE
            dimPaint.textSize = 12f
            canvas.drawText("CHARGING  ·  $battery%", cx, cy + 190f, dimPaint)
        }
    }
}
