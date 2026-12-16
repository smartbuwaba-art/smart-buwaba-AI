package com.smartbuwaba.jarvis

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import java.util.Locale

class JarvisService : Service(), RecognitionListener {
    private val handler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var restarting = false
    private var commandArmed = false
    private val disarmCommand = Runnable { commandArmed = false }

    override fun onCreate() {
        super.onCreate()
        createChannel()
        tts = TextToSpeech(this) { result ->
            ttsReady = result == TextToSpeech.SUCCESS
            if (ttsReady) tts?.language = Locale.getDefault()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        startForeground(NOTIFICATION_ID, buildNotification())
        beginRecognition()
        return START_STICKY
    }

    private fun beginRecognition() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            speak("Speech recognition is not available on this phone.")
            stopSelf()
            return
        }
        if (recognizer == null) {
            recognizer = SpeechRecognizer.createSpeechRecognizer(this).also {
                it.setRecognitionListener(this)
            }
        }
        try {
            val request = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, Locale.getDefault().toLanguageTag())
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
                putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, packageName)
            }
            recognizer?.startListening(request)
        } catch (_: Exception) {
            scheduleRestart(1400)
        }
    }

    override fun onResults(results: Bundle?) {
        val heard = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            ?.firstOrNull().orEmpty().lowercase(Locale.ROOT).trim()
        if (heard.isNotBlank()) processHeardWords(heard)
        scheduleRestart(800)
    }

    private fun processHeardWords(heard: String) {
        val wakePhrases = listOf("hey buwaba", "hi buwaba", "hei buwaba", "hey bwaba")
        val wake = wakePhrases.firstOrNull { heard.contains(it) }
        if (wake != null) {
            commandArmed = true
            handler.removeCallbacks(disarmCommand)
            val command = heard.substringAfter(wake).trim()
            if (command.isBlank()) {
                speak("Yes, I am listening.")
                handler.postDelayed(disarmCommand, 10000)
            } else {
                commandArmed = false
                executeCommand(command)
            }
            return
        }
        if (commandArmed) {
            commandArmed = false
            handler.removeCallbacks(disarmCommand)
            executeCommand(heard)
        }
    }

    private fun executeCommand(command: String) {
        when {
            command.contains("whatsapp") || command.contains("watsapp") ->
                openPackage("com.whatsapp", "Opening WhatsApp")
            command.contains("youtube") ->
                openPackage("com.google.android.youtube", "Opening YouTube")
            command.contains("chrome") || command.contains("browser") ->
                openPackage("com.android.chrome", "Opening Chrome")
            command.contains("settings") || command.contains("setting") -> {
                speak("Opening Settings")
                try {
                    startActivity(Intent(android.provider.Settings.ACTION_SETTINGS)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                } catch (_: Exception) { speak("I could not open Settings.") }
            }
            command.contains("stop listening") || command.contains("stop jarvis") -> {
                speak("Stopping voice assistant.")
                stopSelf()
            }
            else -> speak("I heard you. That command is not available yet.")
        }
    }

    private fun openPackage(packageName: String, message: String) {
        val launch = packageManager.getLaunchIntentForPackage(packageName)
        if (launch == null) {
            speak("That app is not installed.")
            return
        }
        speak(message)
        try {
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(launch)
        } catch (_: Exception) {
            speak("Android did not allow opening that app from the background.")
        }
    }

    private fun scheduleRestart(delay: Long) {
        if (restarting) return
        restarting = true
        handler.postDelayed({
            restarting = false
            if (recognizer != null) beginRecognition()
        }, delay)
    }

    override fun onError(error: Int) {
        scheduleRestart(1300)
    }

    private fun speak(message: String) {
        if (ttsReady) {
            tts?.speak(message, TextToSpeech.QUEUE_FLUSH, null, "buwaba-" + System.currentTimeMillis())
        }
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(CHANNEL_ID, "Hey Buwaba voice assistant",
                NotificationManager.IMPORTANCE_LOW)
            channel.description = "Visible notification while Hey Buwaba voice assistant is active."
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val immutable = if (Build.VERSION.SDK_INT >= 23) PendingIntent.FLAG_IMMUTABLE else 0
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or immutable)
        val stop = PendingIntent.getService(this, 1,
            Intent(this, JarvisService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or immutable)
        val builder = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, CHANNEL_ID)
            else Notification.Builder(this)
        return builder.setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle("Hey Buwaba is active")
            .setContentText("Voice assistant listening • Tap to open")
            .setContentIntent(open)
            .setOngoing(true)
            .addAction(android.R.drawable.ic_media_pause, "Stop", stop)
            .build()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        recognizer?.destroy()
        recognizer = null
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
    override fun onReadyForSpeech(params: Bundle?) {}
    override fun onBeginningOfSpeech() {}
    override fun onRmsChanged(rmsdB: Float) {}
    override fun onBufferReceived(buffer: ByteArray?) {}
    override fun onEndOfSpeech() {}
    override fun onPartialResults(partialResults: Bundle?) {}
    override fun onEvent(eventType: Int, params: Bundle?) {}

    companion object {
        const val ACTION_START = "com.smartbuwaba.jarvis.START"
        const val ACTION_STOP = "com.smartbuwaba.jarvis.STOP"
        private const val CHANNEL_ID = "buwaba_jarvis_voice"
        private const val NOTIFICATION_ID = 1001
    }
}