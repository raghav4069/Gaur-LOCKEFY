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
    private var wakeLock: PowerManager.WakeLock? = null
    private val handler = Handler(Looper.getMainLooper())
    private var receiverRegistered = false

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> showAod()
                Intent.ACTION_SCREEN_ON, Intent.ACTION_USER_PRESENT -> hideAod()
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
        return START_STICKY
    }

    private fun showAod() {
        if (!android.provider.Settings.canDrawOverlays(this) || overlay != null) return
        try {
            val lock = powerManager.newWakeLock(
                PowerManager.SCREEN_DIM_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP,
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
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
                android.graphics.PixelFormat.OPAQUE
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                screenBrightness = 0.01f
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
    private val chargeAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 1400L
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
            val style = getContext().getSharedPreferences("lockify", Context.MODE_PRIVATE).getInt("charge_style", 0)
            val sweep = when (style) { 1, 3, 8 -> 120f + animationPhase * 220f; 2, 4, 7 -> 90f + animationPhase * 180f; else -> 180f + animationPhase * 180f }
            ringPaint.color = 0xFF6DCBFF.toInt()
            canvas.drawArc(cx-radius, cy+130f-radius, cx+radius, cy+130f+radius, -90f, sweep, false, ringPaint)
            canvas.drawText("CHARGING", cx, cy + 190f, dimPaint)
        }
    }
}
