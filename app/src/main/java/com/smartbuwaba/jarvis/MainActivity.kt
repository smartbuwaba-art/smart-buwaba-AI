package com.smartbuwaba.jarvis

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.*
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
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private lateinit var status: TextView
    private val navy = Color.rgb(3, 8, 20)
    private val cyan = Color.rgb(25, 190, 255)
    private val blue = Color.rgb(25, 95, 255)
    private val green = Color.rgb(0, 235, 180)
    private val pale = Color.rgb(220, 242, 255)
    private var receiverRegistered = false
    private val statusReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val message = intent?.getStringExtra(JarvisService.EXTRA_STATUS) ?: return
            if (::status.isInitialized) status.text = message.uppercase()
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onStart() {
        super.onStart()
        val filter = IntentFilter(JarvisService.ACTION_STATUS)
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(statusReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        else registerReceiver(statusReceiver, filter)
        receiverRegistered = true
    }

    override fun onStop() {
        if (receiverRegistered) {
            unregisterReceiver(statusReceiver)
            receiverRegistered = false
        }
        super.onStop()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = navy
        window.navigationBarColor = navy
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        buildHome()
    }

    private fun rounded(color: Int, stroke: Int = cyan): GradientDrawable =
        GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(color, Color.rgb(5, 15, 35))).apply {
            cornerRadius = dp(24).toFloat()
            setStroke(1, stroke)
        }

    private fun label(value: String, size: Float, color: Int, bold: Boolean = false): TextView =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            gravity = Gravity.CENTER
            if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
            letterSpacing = 0.06f
        }

    private fun buildHome() {
        val scroll = ScrollView(this).apply { setBackgroundColor(navy); isFillViewport = true }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(18), dp(18), dp(18), dp(24))
            setBackgroundColor(navy)
        }

        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val logo = ImageView(this).apply {
            setImageResource(R.drawable.ic_launcher)
            scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = "Smart Buwaba SB logo"
        }
        top.addView(logo, LinearLayout.LayoutParams(dp(54), dp(54)).apply { marginEnd = dp(10) })
        val brand = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_VERTICAL }
        brand.addView(label("HEY BUWABA", 25f, cyan, true), LinearLayout.LayoutParams(-2, dp(38)))
        brand.addView(label("PERSONAL AI COMMAND CENTRE", 9f, green, true), LinearLayout.LayoutParams(-2, dp(22)))
        top.addView(brand, LinearLayout.LayoutParams(0, -2, 1f))
        top.addView(label("● VOICE OFF", 10f, pale, true), LinearLayout.LayoutParams(-2, dp(40)))
        root.addView(top, LinearLayout.LayoutParams(-1, dp(58)))

        val corePanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = rounded(Color.rgb(5, 20, 43))
            setPadding(dp(8), dp(8), dp(8), dp(12))
        }
        corePanel.addView(label("J.A.R.V.I.S  •  BUWABA CORE", 11f, pale, true))
        corePanel.addView(ArcReactorView(), LinearLayout.LayoutParams(-1, dp(248)))
        corePanel.addView(label("YOUR SMART ASSISTANT", 12f, cyan, true))
        corePanel.addView(label("Say  “Hey Buwaba”  to begin", 13f, pale))
        root.addView(corePanel, LinearLayout.LayoutParams(-1, dp(318)).apply { topMargin = dp(12); bottomMargin = dp(14) })

        val greeting = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = rounded(Color.rgb(5, 29, 54), green)
            setPadding(dp(12), dp(12), dp(12), dp(12))
        }
        greeting.addView(label("◖ )))   VOICE INTERFACE", 11f, green, true))
        greeting.addView(label("Hello. I’m Buwaba.", 19f, pale, true))
        greeting.addView(label("Ndili pano kukuthandiza.", 13f, pale))
        root.addView(greeting, LinearLayout.LayoutParams(-1, dp(98)).apply { bottomMargin = dp(12) })

        status = label("SYSTEM STANDBY", 12f, green, true)
        root.addView(status, LinearLayout.LayoutParams(-1, dp(32)))

        val start = Button(this).apply {
            text = "🎙   ACTIVATE HEY BUWABA"
            isAllCaps = false
            textSize = 14f
            setTextColor(Color.BLACK)
            setBackgroundTintList(android.content.res.ColorStateList.valueOf(green))
            setOnClickListener { requestAndStart() }
        }
        root.addView(start, LinearLayout.LayoutParams(-1, dp(54)).apply { bottomMargin = dp(8) })
        val stop = Button(this).apply {
            text = "■   STOP LISTENING"
            isAllCaps = false
            setOnClickListener { stopAssistant() }
        }
        root.addView(stop, LinearLayout.LayoutParams(-1, dp(46)).apply { bottomMargin = dp(16) })

        root.addView(label("COMMAND MODULES", 12f, cyan, true), LinearLayout.LayoutParams(-1, 32))
        val grid = GridLayout(this).apply { columnCount = 2 }
        val shortcuts = listOf(
            "◉  WhatsApp" to "com.whatsapp",
            "▶  YouTube" to "com.google.android.youtube",
            "◎  Chrome" to "com.android.chrome",
            "▣  Play Store" to "com.android.vending",
            "☎  Phone" to "com.google.android.dialer",
            "⚙  Settings" to "android.settings",
            "▧  Camera" to "android.camera",
            "✉  Messages" to "android.messages"
        )
        shortcuts.forEach { (title, target) ->
            val b = Button(this).apply {
                text = title
                isAllCaps = false
                textSize = 13f
                setTextColor(pale)
                setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(9, 35, 65)))
                setOnClickListener { openShortcut(target) }
            }
            grid.addView(b, GridLayout.LayoutParams().apply {
                width = 0
                height = dp(58)
                columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                setMargins(dp(4), dp(4), dp(4), dp(4))
            })
        }
        root.addView(grid, LinearLayout.LayoutParams(-1, -2))
        root.addView(label("HOME   •   AI ASSISTANT   •   DEVICE CONTROL", 9f, green, true), LinearLayout.LayoutParams(-1, dp(42)))
        scroll.addView(root)
        setContentView(scroll)
    }

    private fun openShortcut(target: String) {
        try {
            val intent = when (target) {
                "android.settings" -> Intent(Settings.ACTION_SETTINGS)
                "android.camera" -> Intent(MediaStore.ACTION_IMAGE_CAPTURE)
                "android.messages" -> Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_MESSAGING)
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
        try {
            val intent = Intent(this, JarvisService::class.java).setAction(JarvisService.ACTION_START)
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(intent) else startService(intent)
            status.text = "STARTING VOICE LISTENER..."
        } catch (_: Exception) {
            status.text = "COULD NOT START VOICE SERVICE"
            Toast.makeText(this, "Unable to start voice assistant", Toast.LENGTH_SHORT).show()
        }
    }

    private fun stopAssistant() {
        stopService(Intent(this, JarvisService::class.java))
        status.text = "SYSTEM STANDBY"
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 41) {
            val audioGranted = checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
            if (audioGranted) startAssistant()
            else if (::status.isInitialized) status.text = "MICROPHONE PERMISSION REQUIRED"
        }
    }

    private inner class ArcReactorView : View(this@MainActivity) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private fun ring(canvas: Canvas, cx: Float, cy: Float, radius: Float, color: Int, width: Float, style: Paint.Style = Paint.Style.STROKE) {
            paint.color = color
            paint.strokeWidth = width
            paint.style = style
            paint.setShadowLayer(if (style == Paint.Style.STROKE) 14f else 20f, 0f, 0f, color)
            canvas.drawCircle(cx, cy, radius, paint)
            paint.clearShadowLayer()
        }
        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val cx = width / 2f
            val cy = height / 2f
            val radius = minOf(width, height) * 0.37f
            paint.shader = RadialGradient(cx, cy, radius * 1.25f,
                intArrayOf(Color.rgb(0, 110, 190), Color.rgb(4, 35, 82), Color.TRANSPARENT),
                floatArrayOf(0f, 0.62f, 1f), Shader.TileMode.CLAMP)
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
            paint.shader = null
            ring(canvas, cx, cy, radius * 1.02f, cyan, 2.5f)
            ring(canvas, cx, cy, radius * 0.88f, blue, 5f)
            ring(canvas, cx, cy, radius * 0.70f, green, 2f)
            ring(canvas, cx, cy, radius * 0.49f, cyan, 3f)
            paint.color = Color.rgb(8, 65, 115)
            paint.style = Paint.Style.FILL
            paint.setShadowLayer(24f, 0f, 0f, cyan)
            canvas.drawCircle(cx, cy, radius * 0.37f, paint)
            paint.clearShadowLayer()
            paint.shader = RadialGradient(cx - radius * 0.12f, cy - radius * 0.14f, radius * 0.55f,
                intArrayOf(Color.WHITE, cyan, Color.rgb(0, 65, 130)), null, Shader.TileMode.CLAMP)
            canvas.drawCircle(cx, cy, radius * 0.24f, paint)
            paint.shader = null
            paint.color = navy
            paint.textAlign = Paint.Align.CENTER
            paint.typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
            paint.textSize = radius * 0.22f
            canvas.drawText("SB", cx, cy + radius * 0.075f, paint)
            paint.color = green
            paint.textSize = radius * 0.075f
            paint.typeface = Typeface.DEFAULT_BOLD
            canvas.drawText("BUWABA AI CORE", cx, cy + radius * 1.30f, paint)
            paint.color = cyan
            paint.strokeWidth = 2f
            paint.style = Paint.Style.STROKE
            for (angle in 0..330 step 30) {
                val rad = Math.toRadians(angle.toDouble())
                val x1 = cx + kotlin.math.cos(rad).toFloat() * radius * 1.08f
                val y1 = cy + kotlin.math.sin(rad).toFloat() * radius * 1.08f
                val x2 = cx + kotlin.math.cos(rad).toFloat() * radius * 1.17f
                val y2 = cy + kotlin.math.sin(rad).toFloat() * radius * 1.17f
                canvas.drawLine(x1, y1, x2, y2, paint)
            }
            paint.style = Paint.Style.FILL
        }
    }
}
