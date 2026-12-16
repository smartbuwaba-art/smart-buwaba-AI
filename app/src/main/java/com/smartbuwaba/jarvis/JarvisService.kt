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
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

class JarvisService : Service(), RecognitionListener {
    private val handler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var isSpeaking = false
    private var restarting = false
    private var commandArmed = false
    private var lastStatus = "Starting voice assistant"
    private val disarmCommand = Runnable { commandArmed = false }

    override fun onCreate() {
        super.onCreate()
        createChannel()
        tts = TextToSpeech(this) { result ->
            ttsReady = result == TextToSpeech.SUCCESS
            if (ttsReady) {
                val preferred = tts?.setLanguage(Locale.getDefault()) ?: TextToSpeech.LANG_NOT_SUPPORTED
                if (preferred == TextToSpeech.LANG_MISSING_DATA ||
                    preferred == TextToSpeech.LANG_NOT_SUPPORTED) {
                    tts?.language = Locale.US
                }
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        isSpeaking = true
                    }
                    override fun onDone(utteranceId: String?) {
                        handler.post {
                            isSpeaking = false
                            scheduleRestart(500)
                        }
                    }
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        handler.post {
                            isSpeaking = false
                            scheduleRestart(700)
                        }
                    }
                    override fun onError(utteranceId: String?, errorCode: Int) {
                        onError(utteranceId)
                    }
                })
            }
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
        if (isSpeaking) return
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            updateStatus("Speech recognition unavailable on this phone")
            speak("Speech recognition is not available on this phone.")
            return
        }
        try {
            if (recognizer == null) {
                recognizer = SpeechRecognizer.createSpeechRecognizer(this).also {
                    it.setRecognitionListener(this)
                }
            }
            val language = Locale.getDefault().toLanguageTag().ifBlank { "en-US" }
            val request = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, language)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, language)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
                putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, packageName)
            }
            updateStatus("Listening for Hey Buwaba")
            recognizer?.startListening(request)
        } catch (_: SecurityException) {
            updateStatus("Microphone permission is missing")
            speak("Please allow microphone permission for Hey Buwaba.")
        } catch (_: Exception) {
            resetRecognizer()
            scheduleRestart(1600)
        }
    }

    override fun onReadyForSpeech(params: Bundle?) {
        updateStatus("Listening — say Hey Buwaba")
    }

    override fun onBeginningOfSpeech() {
        updateStatus("Hearing you")
    }

    override fun onResults(results: Bundle?) {
        val choices = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
        val heard = choices?.firstOrNull().orEmpty().lowercase(Locale.ROOT).trim()
        if (heard.isNotBlank()) {
            updateStatus("Heard: " + heard.take(70))
            processHeardWords(heard)
        } else {
            updateStatus("I did not catch that — try again")
        }
        if (!isSpeaking) scheduleRestart(650)
    }

    private fun processHeardWords(heard: String) {
        val wakePhrases = listOf("hey buwaba", "hi buwaba", "hei buwaba", "hey bwaba", "hey bwaba")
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
            command.contains("youtube") || command.contains("you tube") ->
                openPackage("com.google.android.youtube", "Opening YouTube")
            command.contains("chrome") || command.contains("browser") || command.contains("internet") ->
                openPackage("com.android.chrome", "Opening Chrome")
            command.contains("settings") || command.contains("setting") ->
                openSettings()
            command.contains("stop listening") || command.contains("stop jarvis") ||
                command.contains("stop buwaba") -> {
                speak("Stopping voice assistant.")
                handler.postDelayed({ stopSelf() }, 900)
            }
            else -> speak("I heard you, but I do not know that command yet.")
        }
    }

    private fun openSettings() {
        try {
            startActivity(Intent(android.provider.Settings.ACTION_SETTINGS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            speak("Opening Settings.")
        } catch (_: Exception) {
            speak("I could not open Settings.")
        }
    }

    private fun openPackage(packageName: String, message: String) {
        val launch = packageManager.getLaunchIntentForPackage(packageName)
        if (launch == null) {
            speak("That app is not installed.")
            return
        }
        try {
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(launch)
            speak(message)
        } catch (_: Exception) {
            speak("Android did not allow opening that app.")
        }
    }

    private fun resetRecognizer() {
        try { recognizer?.cancel() } catch (_: Exception) {}
        try { recognizer?.destroy() } catch (_: Exception) {}
        recognizer = null
    }

    private fun scheduleRestart(delay: Long) {
        if (restarting || isSpeaking) return
        restarting = true
        handler.postDelayed({
            restarting = false
            if (recognizer != null || SpeechRecognizer.isRecognitionAvailable(this)) {
                beginRecognition()
            }
        }, delay)
    }

    override fun onError(error: Int) {
        val reason = when (error) {
            SpeechRecognizer.ERROR_AUDIO -> "Microphone audio error"
            SpeechRecognizer.ERROR_CLIENT -> "Voice service restarting"
            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission missing"
            SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Check your internet connection"
            SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "I did not hear a clear command"
            SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Voice service busy — restarting"
            else -> "Voice recognition restarting"
        }
        updateStatus(reason)
        resetRecognizer()
        scheduleRestart(1200)
    }

    private fun speak(message: String) {
        if (!ttsReady || tts == null) {
            updateStatus("Voice reply is still starting")
            return
        }
        try {
            restarting = false
            handler.removeCallbacksAndMessages(null)
            commandArmed = commandArmed
            isSpeaking = true
            try { recognizer?.cancel() } catch (_: Exception) {}
            tts?.speak(message, TextToSpeech.QUEUE_FLUSH, null,
                "buwaba-" + System.currentTimeMillis())
            updateStatus("Speaking")
        } catch (_: Exception) {
            isSpeaking = false
            scheduleRestart(700)
        }
    }

    private fun updateStatus(status: String) {
        lastStatus = status
        if (Build.VERSION.SDK_INT >= 26) {
            val manager = getSystemService(NotificationManager::class.java)
            manager.notify(NOTIFICATION_ID, buildNotification())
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
            .setContentTitle("Hey Buwaba")
            .setContentText(lastStatus)
            .setContentIntent(open)
            .setOngoing(true)
            .addAction(android.R.drawable.ic_media_pause, "Stop", stop)
            .build()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        resetRecognizer()
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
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
