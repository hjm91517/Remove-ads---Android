package com.sys.assist.x7k2

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 1)
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 100, 48, 48)
        }

        val title = TextView(this).apply { text = "系统辅助服务"; textSize = 20f }
        status = TextView(this).apply { textSize = 14f; setPadding(0, 24, 0, 24) }

        val btnOverlay = Button(this).apply {
            text = "1. 开启悬浮窗权限"
            setOnClickListener {
                if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this@MainActivity)) {
                    startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
                } else {
                    Toast.makeText(this@MainActivity, "已有悬浮窗权限", Toast.LENGTH_SHORT).show()
                }
            }
        }

        val btnAcc = Button(this).apply {
            text = "2. 开启无障碍服务"
            setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        }

        val btnStart = Button(this).apply {
            text = "3. 启动悬浮球"
            setOnClickListener {
                if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this@MainActivity)) {
                    Toast.makeText(this@MainActivity, "先开悬浮窗权限！", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                val intent = Intent(this@MainActivity, OverlayService::class.java)
                if (Build.VERSION.SDK_INT >= 26) startForegroundService(intent) else startService(intent)
                Toast.makeText(this@MainActivity, "已启动", Toast.LENGTH_SHORT).show()
            }
        }

        val btnStop = Button(this).apply {
            text = "4. 停止悬浮球"
            setOnClickListener {
                stopService(Intent(this@MainActivity, OverlayService::class.java))
                Prefs.setSkipEnabled(this@MainActivity, false)
                Toast.makeText(this@MainActivity, "已停止", Toast.LENGTH_SHORT).show()
                refreshStatus()
            }
        }

        root.addView(title); root.addView(status)
        root.addView(btnOverlay); root.addView(btnAcc)
        root.addView(btnStart); root.addView(btnStop)
        setContentView(root)
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
    }

    private fun refreshStatus() {
        val overlayOk = if (Build.VERSION.SDK_INT >= 23) Settings.canDrawOverlays(this) else true
        val skip = Prefs.isSkipEnabled(this)
        status.text = "悬浮窗权限：" + (if (overlayOk) "已开" else "未开") + "\n辅助开关：" + (if (skip) "开" else "关")
    }
}
