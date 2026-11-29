package com.sys.assist.x7k2

import android.app.*
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.TextView
import androidx.core.app.ServiceCompat
import kotlin.math.abs

class OverlayService : Service() {
    private lateinit var wm: WindowManager
    private lateinit var ball: TextView
    private lateinit var params: WindowManager.LayoutParams

    override fun onCreate() {
        super.onCreate()
        val notification = buildNotification()
        val type = if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0
        
        try {
            ServiceCompat.startForeground(this, 1001, notification, type)
        } catch (e: Exception) { }

        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        ball = TextView(this).apply {
            textSize = 14f
            setPadding(20, 10, 20, 10)
            setTextColor(0xFFFFFFFF.toInt())
        }
        applyState(Prefs.isSkipEnabled(this))

        params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 100
            y = 300
        }

        wm.addView(ball, params)

        ball.setOnTouchListener(object : View.OnTouchListener {
            private var sx = 0; private var sy = 0
            private var ox = 0; private var oy = 0
            private var isDrag = false

            override fun onTouch(v: View, e: MotionEvent): Boolean {
                when (e.action) {
                    MotionEvent.ACTION_DOWN -> {
                        sx = e.rawX.toInt(); sy = e.rawY.toInt()
                        ox = params.x; oy = params.y
                        isDrag = false
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = e.rawX.toInt() - sx
                        val dy = e.rawY.toInt() - sy
                        if (abs(dx) > 15 || abs(dy) > 15) isDrag = true
                        if (isDrag) {
                            val dm = resources.displayMetrics
                            params.x = (ox + dx).coerceIn(0, dm.widthPixels - 100)
                            params.y = (oy + dy).coerceIn(0, dm.heightPixels - 150)
                            wm.updateViewLayout(ball, params)
                        }
                    }
                    MotionEvent.ACTION_UP -> {
                        if (!isDrag) toggle()
                    }
                }
                return true
            }
        })
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    private fun toggle() {
        val isOn = !Prefs.isSkipEnabled(this)
        Prefs.setSkipEnabled(this, isOn)
        applyState(isOn)
    }

    private fun applyState(on: Boolean) {
        ball.text = if (on) "开" else "关"
        ball.setBackgroundColor(if (on) 0xAA0B6E0B.toInt() else 0xAA111111.toInt())
    }

    private fun buildNotification(): Notification {
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) {
            val ch = NotificationChannel("assist_ch", "辅助服务", NotificationManager.IMPORTANCE_MIN)
            nm.createNotificationChannel(ch)
        }
        val b = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, "assist_ch") else Notification.Builder(this)
        return b.setContentTitle("辅助服务运行中").setSmallIcon(android.R.drawable.ic_menu_manage).setOngoing(true).build()
    }

    override fun onBind(intent: Intent?): IBinder? = null
    override fun onDestroy() {
        try { if (this::ball.isInitialized) wm.removeView(ball) } catch (_: Throwable) {}
        super.onDestroy()
    }
}
