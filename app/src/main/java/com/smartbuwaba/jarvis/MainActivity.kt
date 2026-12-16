package com.smartbuwaba.jarvis

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var status: TextView
    private var listening = false
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(5, 12, 24)
        window.navigationBarColor = Color.rgb(5, 12, 24)
        buildHome()
    }
    private fun buildHome() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(28, 36, 28, 32)
            setBackgroundColor(Color.rgb(5, 12, 24))
        }
        root.addView(TextView(this).apply {
            text = "HEY BUWABA"; textSize = 30f; setTextColor(Color.rgb(91, 220, 255))
            gravity = Gravity.CENTER; letterSpacing = 0.22f
        }, match())
        root.addView(TextView(this).apply {
            text = "YOUR ANDROID VOICE ASSISTANT"; textSize = 14f; setTextColor(Color.rgb(155, 190, 210))
            gravity = Gravity.CENTER; letterSpacing = 0.35f
        }, match())
        root.addView(TextView(this).apply {
            text = "◉"; textSize = 112f; setTextColor(Color.rgb(45, 196, 255))
            gravity = Gravity.CENTER; setPadding(0, 30, 0, 18)
        }, LinearLayout.LayoutParams(-1, 0, 1f))
        status = TextView(this).apply {
            text = "SYSTEM STANDBY"; textSize = 14f
            setTextColor(Color.rgb(155, 190, 210)); gravity = Gravity.CENTER
            setPadding(0, 8, 0, 30)
        }
        root.addView(status, match())
        root.addView(Button(this).apply {
            text = "START VOICE ASSISTANT"; isAllCaps = false
            setOnClickListener { requestAndStart() }
        }, LinearLayout.LayoutParams(-1, 54).apply { bottomMargin = 10 })
        root.addView(Button(this).apply {
            text = "STOP LISTENING"; isAllCaps = false
            setOnClickListener { stopAssistant() }
        }, LinearLayout.LayoutParams(-1, 54))
        root.addView(TextView(this).apply {
            text = "Try: “Open WhatsApp”, “Open YouTube”, or “Open Settings”.\nThe notification stays visible while Jarvis is active."
            textSize = 13f; setTextColor(Color.rgb(155, 177, 195)); gravity = Gravity.CENTER
            setPadding(12, 26, 12, 0)
        }, match())
        setContentView(root)
    }
    private fun match() = LinearLayout.LayoutParams(-1, -2)
    private fun requestAndStart() {
        val permissions = mutableListOf(Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT >= 33) permissions.add(Manifest.permission.POST_NOTIFICATIONS)
        val missing = permissions.filter { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }
        if (missing.isNotEmpty()) requestPermissions(missing.toTypedArray(), 41) else startAssistant()
    }
    private fun startAssistant() {
        val intent = Intent(this, JarvisService::class.java).setAction(JarvisService.ACTION_START)
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(intent) else startService(intent)
        listening = true
        status.text = "JARVIS ACTIVE • LISTENING IN BACKGROUND"
    }
    private fun stopAssistant() {
        stopService(Intent(this, JarvisService::class.java))
        listening = false
        status.text = "SYSTEM STANDBY"
    }
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 41 && grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) startAssistant()
        else status.text = "MICROPHONE PERMISSION REQUIRED"
    }
    override fun onResume() {
        super.onResume()
        if (::status.isInitialized && listening) status.text = "JARVIS ACTIVE • BACKGROUND SERVICE"
    }
}