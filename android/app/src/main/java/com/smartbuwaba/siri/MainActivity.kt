package com.smartbuwaba.siri

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.provider.Settings
import android.webkit.JavascriptInterface
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : ComponentActivity() {
    private lateinit var webView: WebView
    private val microphoneRequestCode = 4102
    private var pendingWebPermission: PermissionRequest? = null

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        webView = WebView(this)
        setContentView(webView)

        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.settings.mediaPlaybackRequiresUserGesture = false
        webView.settings.allowFileAccess = false
        webView.settings.allowContentAccess = false
        webView.addJavascriptInterface(BuwabaAndroidBridge(), "SmartBuwabaNative")

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: android.webkit.WebResourceRequest): Boolean {
                val uri = request.url
                return if (uri.host == "smart-buwaba-ai-app.vercel.app") {
                    false
                } else {
                    try {
                        startActivity(Intent(Intent.ACTION_VIEW, uri))
                    } catch (_: Exception) {
                        Toast.makeText(this@MainActivity, "Sindingathe kutsegula link imeneyi.", Toast.LENGTH_SHORT).show()
                    }
                    true
                }
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onPermissionRequest(request: PermissionRequest) {
                val wantsAudio = request.resources.contains(PermissionRequest.RESOURCE_AUDIO_CAPTURE)
                if (!wantsAudio) {
                    request.deny()
                    return
                }
                if (ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                    request.grant(arrayOf(PermissionRequest.RESOURCE_AUDIO_CAPTURE))
                } else {
                    pendingWebPermission = request
                    ActivityCompat.requestPermissions(this@MainActivity, arrayOf(Manifest.permission.RECORD_AUDIO), microphoneRequestCode)
                }
            }
        }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), microphoneRequestCode)
        }

        if (savedInstanceState == null) {
            webView.loadUrl("https://smart-buwaba-ai-app.vercel.app/")
        } else {
            webView.restoreState(savedInstanceState)
        }
    }

    inner class BuwabaAndroidBridge {
        @JavascriptInterface
        fun openApp(appName: String): Boolean {
            return runOnUiThreadAndReturn {
                try {
                    val intent = when (appName.lowercase()) {
                        "camera" -> Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
                        "settings" -> Intent(Settings.ACTION_SETTINGS)
                        "calculator" -> packageIntent("com.google.android.calculator") ?: packageIntent("com.android.calculator2")
                        "whatsapp" -> packageIntent("com.whatsapp") ?: Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/"))
                        "youtube" -> packageIntent("com.google.android.youtube") ?: Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/"))
                        "youtube_music" -> packageIntent("com.google.android.apps.youtube.music") ?: Intent(Intent.ACTION_VIEW, Uri.parse("https://music.youtube.com/"))
                        "spotify" -> packageIntent("com.spotify.music") ?: Intent(Intent.ACTION_VIEW, Uri.parse("https://open.spotify.com/"))
                        "facebook" -> packageIntent("com.facebook.katana") ?: Intent(Intent.ACTION_VIEW, Uri.parse("https://www.facebook.com/"))
                        "instagram" -> packageIntent("com.instagram.android") ?: Intent(Intent.ACTION_VIEW, Uri.parse("https://www.instagram.com/"))
                        "google_maps" -> packageIntent("com.google.android.apps.maps") ?: Intent(Intent.ACTION_VIEW, Uri.parse("https://maps.google.com/"))
                        "gmail" -> packageIntent("com.google.android.gm") ?: Intent(Intent.ACTION_VIEW, Uri.parse("https://mail.google.com/"))
                        "chrome" -> packageIntent("com.android.chrome") ?: Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/"))
                        "play_store" -> Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store"))
                        else -> null
                    }
                    if (intent == null) {
                        Toast.makeText(this@MainActivity, "App imeneyi sinapezeke pa phone.", Toast.LENGTH_SHORT).show()
                        false
                    } else {
                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        startActivity(intent)
                        true
                    }
                } catch (_: Exception) {
                    false
                }
            }
        }

        private fun packageIntent(packageName: String): Intent? =
            packageManager.getLaunchIntentForPackage(packageName)

        private fun runOnUiThreadAndReturn(action: () -> Boolean): Boolean {
            // JavaScript bridge calls run on a WebView thread; resolve synchronously for the web app.
            return action()
        }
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
