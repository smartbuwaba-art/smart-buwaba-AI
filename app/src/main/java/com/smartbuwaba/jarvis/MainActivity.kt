package com.smartbuwaba.jarvis

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private lateinit var status: TextView
    private val navy = Color.rgb(5, 12, 24)
    private val cyan = Color.rgb(18, 207, 255)
    private val green = Color.rgb(0, 230, 118)
    private val pale = Color.rgb(220, 242, 255)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = navy
        window.navigationBarColor = navy
        buildHome()
    }

    private fun panel(color: Int = Color.rgb(8, 24, 43)): GradientDrawable =
        GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(color, Color.rgb(3, 10, 22))).apply {
            cornerRadius = 28f
            setStroke(2, cyan)
        }

    private fun label(value: String, size: Float, color: Int, bold: Boolean = false): TextView =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            gravity = Gravity.CENTER
            if (bold) setTypeface(typeface, Typeface.BOLD)
        }

    private fun buildHome() {
        val scroll = ScrollView(this).apply { setBackgroundColor(navy) }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(20, 20, 20, 26)
            setBackgroundColor(navy)
        }

        root.addView(label("HEY BUWABA", 29f, cyan, true), LinearLayout.LayoutParams(-1, 48))
        root.addView(label("SMART BUWABA JARVIS", 13f, green, true), LinearLayout.LayoutParams(-1, 28))

        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = panel()
            setPadding(16, 18, 16, 18)
        }
        hero.addView(label("♛", 28f, Color.rgb(255, 196, 35), true))
        hero.addView(label("◉", 88f, cyan, true))
        hero.addView(label("S B", 48f, green, true))
        hero.addView(label("YOUR SMART AI ASSISTANT", 12f, pale, true))
        root.addView(hero, LinearLayout.LayoutParams(-1, 245).apply { topMargin = 16; bottomMargin = 16 })

        val welcome = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = panel(Color.rgb(5, 35, 56))
            setPadding(12, 14, 12, 14)
        }
        welcome.addView(label("◖  )))", 22f, cyan, true))
        welcome.addView(label("Yes, I’m here…", 19f, pale, true))
        welcome.addView(label("How can I help you?", 15f, pale))
        root.addView(welcome, LinearLayout.LayoutParams(-1, 112).apply { bottomMargin = 14 })

        status = label("SYSTEM STANDBY", 14f, green, true)
        root.addView(status, LinearLayout.LayoutParams(-1, 38))

        val start = Button(this).apply {
            text = "🎙  START VOICE ASSISTANT"
            isAllCaps = false
            setTextColor(Color.BLACK)
            setBackgroundTintList(android.content.res.ColorStateList.valueOf(green))
            setOnClickListener { requestAndStart() }
        }
        root.addView(start, LinearLayout.LayoutParams(-1, 54).apply { bottomMargin = 8 })
        val stop = Button(this).apply {
            text = "STOP LISTENING"
            isAllCaps = false
            setOnClickListener { stopAssistant() }
        }
        root.addView(stop, LinearLayout.LayoutParams(-1, 48).apply { bottomMargin = 20 })

        root.addView(label("QUICK APP SHORTCUTS", 14f, cyan, true), LinearLayout.LayoutParams(-1, 34))
        val grid = GridLayout(this).apply { columnCount = 2 }
        val shortcuts = listOf(
            "🟢  WhatsApp" to "com.whatsapp",
            "▶  YouTube" to "com.google.android.youtube",
            "🌐  Chrome" to "com.android.chrome",
            "▶  Play Store" to "com.android.vending",
            "☎  Phone" to "com.google.android.dialer",
            "⚙  Settings" to "android.settings",
            "📷  Camera" to "android.camera"
        )
        shortcuts.forEach { (title, target) ->
            val b = Button(this).apply {
                text = title
                isAllCaps = false
                setTextColor(pale)
                setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(10, 39, 61)))
                setOnClickListener { openShortcut(target) }
            }
            grid.addView(b, GridLayout.LayoutParams().apply {
                width = 0
                height = 58
                columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                setMargins(4, 4, 4, 4)
            })
        }
        root.addView(grid, LinearLayout.LayoutParams(-1, -2))
        root.addView(label("GREEN + BLUE  •  SMART BUWABA", 12f, green, true), LinearLayout.LayoutParams(-1, 42))
        scroll.addView(root)
        setContentView(scroll)
    }

    private fun openShortcut(target: String) {
        try {
            val intent = when (target) {
                "android.settings" -> Intent(Settings.ACTION_SETTINGS)
                "android.camera" -> Intent(MediaStore.ACTION_IMAGE_CAPTURE)
                "com.google.android.dialer" -> Intent(Intent.ACTION_DIAL)
                else -> packageManager.getLaunchIntentForPackage(target)
                    ?: throw IllegalStateException("App not installed")
            }
            startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(this, "App not found or cannot be opened", Toast.LENGTH_SHORT).show()
        }
    }

    private fun requestAndStart() {
        val permissions = mutableListOf(Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT >= 33) permissions.add(Manifest.permission.POST_NOTIFICATIONS)
        val missing = permissions.filter { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }
        if (missing.isNotEmpty()) requestPermissions(missing.toTypedArray(), 41) else startAssistant()
    }

    private fun startAssistant() {
        val intent = Intent(this, JarvisService::class.java).setAction(JarvisService.ACTION_START)
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(intent) else startService(intent)
        status.text = "JARVIS ACTIVE • BACKGROUND SERVICE"
    }

    private fun stopAssistant() {
        stopService(Intent(this, JarvisService::class.java))
        status.text = "SYSTEM STANDBY"
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 41 && grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) startAssistant()
        else if (::status.isInitialized) status.text = "MICROPHONE PERMISSION REQUIRED"
    }
}