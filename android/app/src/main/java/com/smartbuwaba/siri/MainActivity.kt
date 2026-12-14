package com.smartbuwaba.siri

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.CalendarContract
import android.provider.ContactsContract
import android.provider.Settings
import android.webkit.JavascriptInterface
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class MainActivity : Activity() {
    private lateinit var webView: WebView
    private val microphoneRequestCode = 4102
    private var pendingWebPermission: PermissionRequest? = null
    private val trustedHost = "smart-buwaba-ai-app.vercel.app"

    @Suppress("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        webView = WebView(this)
        setContentView(webView)

        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.settings.mediaPlaybackRequiresUserGesture = false
        webView.settings.allowFileAccess = false
        webView.settings.allowContentAccess = false
        webView.settings.javaScriptCanOpenWindowsAutomatically = false
        webView.settings.setSupportMultipleWindows(false)
        webView.settings.safeBrowsingEnabled = true
        webView.addJavascriptInterface(BuwabaAndroidBridge(), "SmartBuwabaNative")

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                val uri = request.url
                if (uri.scheme == "https" && uri.host == trustedHost) return false
                if (uri.scheme == "https" || uri.scheme == "mailto" || uri.scheme == "tel") {
                    return try {
                        startActivity(Intent(Intent.ACTION_VIEW, uri))
                        true
                    } catch (_: Exception) {
                        true
                    }
                }
                return true
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onPermissionRequest(request: PermissionRequest) {
                val trustedOrigin = request.origin.scheme == "https" && request.origin.host == trustedHost
                val onlyAudio = request.resources.isNotEmpty() &&
                    request.resources.all { it == PermissionRequest.RESOURCE_AUDIO_CAPTURE }
                if (!trustedOrigin || !onlyAudio) {
                    request.deny()
                    return
                }
                if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                    request.grant(arrayOf(PermissionRequest.RESOURCE_AUDIO_CAPTURE))
                } else {
                    pendingWebPermission = request
                    requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), microphoneRequestCode)
                }
            }
        }

        if (savedInstanceState == null) {
            webView.loadUrl("https://$trustedHost/")
        } else {
            webView.restoreState(savedInstanceState)
        }
    }

    inner class BuwabaAndroidBridge {
        @JavascriptInterface
        fun canOpenApps(): Boolean = true

        @JavascriptInterface
        fun getPlatform(): String = "android"

        // Only opens allow-listed apps or system screens. It never silently places calls or sends messages.
        @JavascriptInterface
        fun openApp(appName: String): Boolean {
            val key = appName.trim().lowercase()
            val intent = try {
                when (key) {
                    "settings" -> Intent(Settings.ACTION_SETTINGS)
                    "wifi_settings" -> Intent(Settings.ACTION_WIFI_SETTINGS)
                    "bluetooth_settings" -> Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
                    "calculator" -> packageIntent("com.google.android.calculator")
                        ?: packageIntent("com.android.calculator2")
                    "file_explorer", "files" -> Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                        addCategory(Intent.CATEGORY_OPENABLE)
                        type = "*/*"
                    }
                    "whatsapp" -> packageIntent("com.whatsapp")
                        ?: webIntent("https://wa.me/")
                    "youtube" -> packageIntent("com.google.android.youtube")
                        ?: webIntent("https://www.youtube.com/")
                    "youtube_music" -> packageIntent("com.google.android.apps.youtube.music")
                        ?: webIntent("https://music.youtube.com/")
                    "spotify" -> packageIntent("com.spotify.music")
                        ?: webIntent("https://open.spotify.com/")
                    "facebook" -> packageIntent("com.facebook.katana")
                        ?: webIntent("https://www.facebook.com/")
                    "instagram" -> packageIntent("com.instagram.android")
                        ?: webIntent("https://www.instagram.com/")
                    "google_maps", "maps" -> packageIntent("com.google.android.apps.maps")
                        ?: webIntent("https://maps.google.com/")
                    "gmail" -> packageIntent("com.google.android.gm")
                        ?: webIntent("https://mail.google.com/")
                    "chrome", "browser" -> packageIntent("com.android.chrome")
                        ?: webIntent("https://www.google.com/")
                    "play_store" -> webIntent("https://play.google.com/store")
                    "phone", "dialer" -> Intent(Intent.ACTION_DIAL)
                    "messages", "sms" -> Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:"))
                    "contacts" -> Intent(Intent.ACTION_PICK, ContactsContract.Contacts.CONTENT_URI)
                    "calendar" -> Intent(Intent.ACTION_INSERT).setData(CalendarContract.Events.CONTENT_URI)
                    "clock", "alarms" -> Intent(AlarmIntents.SHOW_ALARMS)
                    else -> null
                }
            } catch (_: Exception) {
                null
            } ?: return false

            return try {
                val decision = CountDownLatch(1)
                var launched = false
                runOnUiThread {
                    if (isFinishing || isDestroyed) {
                        decision.countDown()
                    } else {
                        AlertDialog.Builder(this@MainActivity)
                            .setTitle("Allow JARVIS to open an app?")
                            .setMessage("Open ${key.replace('_', ' ')} on this phone?")
                            .setPositiveButton("Open") { _, _ ->
                                try {
                                    startActivity(intent)
                                    launched = true
                                } catch (_: Exception) {
                                    Toast.makeText(this@MainActivity, "App imeneyi sinapezeke pa phone.", Toast.LENGTH_SHORT).show()
                                }
                                decision.countDown()
                            }
                            .setNegativeButton("Cancel") { _, _ -> decision.countDown() }
                            .setOnCancelListener { decision.countDown() }
                            .show()
                    }
                }
                decision.await(35, TimeUnit.SECONDS)
                launched
            } catch (_: Exception) {
                false
            }
        }


        @JavascriptInterface
        fun openDialer(rawNumber: String): Boolean {
            val number = rawNumber.filter { it.isDigit() || it == '+' }
            if (number.count { it.isDigit() } !in 7..15) return false
            return confirmAndLaunch(
                Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number")),
                "Open phone dialer?",
                "Review $number, then tap Call yourself. JARVIS will not place the call."
            )
        }

        @JavascriptInterface
        fun openSmsComposer(rawNumber: String, message: String): Boolean {
            val number = rawNumber.filter { it.isDigit() || it == '+' }
            if (number.count { it.isDigit() } !in 7..15 || message.isBlank() || message.length > 4000) return false
            val uri = Uri.parse("smsto:$number").buildUpon()
                .appendQueryParameter("sms_body", message).build()
            return confirmAndLaunch(
                Intent(Intent.ACTION_SENDTO, uri),
                "Review SMS message?",
                "Check the recipient and message. You must tap Send in the Messages app."
            )
        }

        @JavascriptInterface
        fun openWhatsAppComposer(rawNumber: String, message: String): Boolean {
            val number = rawNumber.filter { it.isDigit() }
            if (number.length !in 7..15 || message.isBlank() || message.length > 4000) return false
            val uri = Uri.parse("https://wa.me/$number").buildUpon()
                .appendQueryParameter("text", message).build()
            return confirmAndLaunch(
                Intent(Intent.ACTION_VIEW, uri),
                "Open WhatsApp draft?",
                "Check the recipient and message in WhatsApp. You must tap Send yourself."
            )
        }

        private fun confirmAndLaunch(intent: Intent, title: String, message: String): Boolean {
            return try {
                val decision = CountDownLatch(1)
                var launched = false
                runOnUiThread {
                    if (isFinishing || isDestroyed) {
                        decision.countDown()
                    } else {
                        AlertDialog.Builder(this@MainActivity)
                            .setTitle(title)
                            .setMessage(message)
                            .setPositiveButton("Continue") { _, _ ->
                                try {
                                    startActivity(intent)
                                    launched = true
                                } catch (_: Exception) {
                                    Toast.makeText(this@MainActivity, "App imeneyi sinapezeke pa phone.", Toast.LENGTH_SHORT).show()
                                }
                                decision.countDown()
                            }
                            .setNegativeButton("Cancel") { _, _ -> decision.countDown() }
                            .setOnCancelListener { decision.countDown() }
                            .show()
                    }
                }
                decision.await(35, TimeUnit.SECONDS)
                launched
            } catch (_: Exception) { false }
        }

        private fun packageIntent(packageName: String): Intent? =
            packageManager.getLaunchIntentForPackage(packageName)

        private fun webIntent(url: String) = Intent(Intent.ACTION_VIEW, Uri.parse(url))
    }

    private object AlarmIntents {
        const val SHOW_ALARMS = "android.intent.action.SHOW_ALARMS"
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == microphoneRequestCode) {
            val granted = grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED
            pendingWebPermission?.let { request ->
                if (granted) request.grant(arrayOf(PermissionRequest.RESOURCE_AUDIO_CAPTURE)) else request.deny()
            }
            pendingWebPermission = null
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        webView.saveState(outState)
        super.onSaveInstanceState(outState)
    }

    @Deprecated("Deprecated in Android API")
    override fun onBackPressed() {
        if (::webView.isInitialized && webView.canGoBack()) webView.goBack() else super.onBackPressed()
    }
}
