package com.ciel.assistant

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.widget.Toast
import androidx.core.app.NotificationCompat
import kotlin.math.abs

class FloatingOrbService : Service() {

    companion object {
        @Volatile
        var isRunning = false
        private const val CHANNEL_ID = "ciel_orb_channel"
        private const val NOTIF_ID = 1001
        private const val FOCUS_CHECK_MS = 20_000L
    }

    private lateinit var windowManager: WindowManager
    private var orbView: ImageView? = null
    private lateinit var params: WindowManager.LayoutParams
    private val handler = Handler(Looper.getMainLooper())
    private var lastAlertTime = 0L

    private val focusRunnable = object : Runnable {
        override fun run() {
            if (FocusMonitor.hasUsagePermission(this@FloatingOrbService)) {
                val pkg = FocusMonitor.getRecentForegroundApp(this@FloatingOrbService)
                if (pkg != null && pkg != packageName && FocusMonitor.isDistractingApp(pkg)) {
                    val now = System.currentTimeMillis()
                    if (now - lastAlertTime > 120_000L) {
                        lastAlertTime = now
                        Toast.makeText(
                            this@FloatingOrbService,
                            "Сиэль: обнаружено отвлечение. Вернитесь к плану IELTS / SAT.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
            handler.postDelayed(this, FOCUS_CHECK_MS)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    @SuppressLint("ClickableViewAccessibility")
    override fun onCreate() {
        super.onCreate()
        isRunning = true
        createNotificationChannel()
        startForeground(NOTIF_ID, buildNotification())

        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        val sizePx = (56 * resources.displayMetrics.density).toInt()
        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        params = WindowManager.LayoutParams(
            sizePx,
            sizePx,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 24
            y = 320
        }

        val iv = ImageView(this).apply {
            setImageResource(R.drawable.ic_ciel_orb)
            alpha = 0.92f
            contentDescription = getString(R.string.app_name)
        }

        var initialX = 0
        var initialY = 0
        var touchX = 0f
        var touchY = 0f
        var moved = false

        iv.setOnTouchListener { _: View, event: MotionEvent ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    touchX = event.rawX
                    touchY = event.rawY
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - touchX).toInt()
                    val dy = (event.rawY - touchY).toInt()
                    if (abs(dx) > 10 || abs(dy) > 10) moved = true
                    params.x = initialX + dx
                    params.y = initialY + dy
                    windowManager.updateViewLayout(iv, params)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) {
                        val openIntent = Intent(this, MainActivity::class.java).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                        }
                        startActivity(openIntent)
                    }
                    true
                }
                else -> false
            }
        }

        orbView = iv
        windowManager.addView(iv, params)
        handler.postDelayed(focusRunnable, FOCUS_CHECK_MS)
    }

    override fun onDestroy() {
        super.onDestroy()
        isRunning = false
        handler.removeCallbacks(focusRunnable)
        orbView?.let {
            try {
                windowManager.removeView(it)
            } catch (_: Exception) {}
        }
        orbView = null
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(
                CHANNEL_ID,
                "CIEL Floating Orb",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Фоновый индикатор плавающей сферы Манас: Сиэль"
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(ch)
        }
    }

    private fun buildNotification(): Notification {
        val openIntent = Intent(this, MainActivity::class.java)
        val pi = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Манас: Сиэль активна")
            .setContentText("Нажмите на сферу, чтобы открыть CIEL OS")
            .setSmallIcon(R.drawable.ic_ciel_orb)
            .setContentIntent(pi)
            .setOngoing(true)
            .build()
    }
}
