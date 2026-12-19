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
                if (preferred == TextToSpeech.LANG_MISSING_DATA || preferred == TextToSpeech.LANG_NOT_SUPPORTED) {
                    tts?.setLanguage(Locale.US)
                }
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) { isSpeaking = true }
                    override fun onDone(utteranceId: String?) {
                        handler.post {
                            isSpeaking = false
                            scheduleRestart(650)
                        }
                    }
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        handler.post { isSpeaking = false; scheduleRestart(700) }
                    }
                    override fun onError(utteranceId: String?, errorCode: Int) { onError(utteranceId) }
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
        updateStatus("Voice assistant active — listening for Hey Buwaba")
        beginRecognition()
        return START_STICKY
    }

    private fun beginRecognition() {
        if (isSpeaking) return
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            updateStatus("Speech recognition unavailable")
            speak("Kukhala kwa mawu sikupezeka pa foni iyi.")
            return
        }
        try {
            if (recognizer == null) {
                recognizer = SpeechRecognizer.createSpeechRecognizer(this).also { it.setRecognitionListener(this) }
            }
            val locale = Locale.getDefault().toLanguageTag().ifBlank { "en-US" }
            val request = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, locale)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, locale)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
                putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, packageName)
            }
            updateStatus("Listening — say Hey Buwaba")
            recognizer?.startListening(request)
        } catch (_: SecurityException) {
            updateStatus("Microphone permission missing")
            speak("Chonde lolani HEY BUWABA kugwiritsa ntchito maikolofoni.")
        } catch (_: Exception) {
            resetRecognizer()
            scheduleRestart(1800)
        }
    }

    override fun onReadyForSpeech(params: Bundle?) { updateStatus("Listening — say Hey Buwaba") }
    override fun onBeginningOfSpeech() { updateStatus("I can hear you") }

    override fun onResults(results: Bundle?) {
        val heard = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            ?.firstOrNull().orEmpty().lowercase(Locale.ROOT).trim()
        if (heard.isNotBlank()) {
            updateStatus("Heard: " + heard.take(65))
            processHeardWords(heard)
        } else updateStatus("Sindikukumva bwino — yesaninso")
        if (!isSpeaking) scheduleRestart(650)
    }

    private fun processHeardWords(heard: String) {
        val wakePhrases = listOf("hey buwaba", "hi buwaba", "hei buwaba", "hey bwaba", "buwaba")
        val wake = wakePhrases.firstOrNull { heard.contains(it) }
        if (wake != null) {
            commandArmed = true
            handler.removeCallbacks(disarmCommand)
            val command = heard.substringAfter(wake).trim()
            if (command.isBlank()) {
                speak("Eya, ndikukumva. Ndingakuthandize bwanji?")
                handler.postDelayed(disarmCommand, 12000)
            } else {
                commandArmed = false
                handler.removeCallbacks(disarmCommand)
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

    private fun executeCommand(raw: String) {
        val command = raw.lowercase(Locale.ROOT)
        when {
            containsAny(command, "whatsapp", "watsapp", "whats app") ->
                openPackage("com.whatsapp", "Ndikutsegulira WhatsApp.")
            containsAny(command, "youtube", "you tube") ->
                openPackage("com.google.android.youtube", "Ndikutsegulira YouTube.")
            containsAny(command, "chrome", "browser", "internet") ->
                openPackage("com.android.chrome", "Ndikutsegulira Chrome.")
            containsAny(command, "settings", "setting", "zokonza", "makonzedwe") ->
                openSettings()
            containsAny(command, "camera", "kamera", "jambulani") ->
                launchIntent(Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE), "Ndikutsegulira kamera.")
            containsAny(command, "phone", "dialer", "imbira", "foni") ->
                launchIntent(Intent(Intent.ACTION_DIAL), "Ndatsegula malo oimbirira.")
            containsAny(command, "messages", "sms", "mauthenga") ->
                launchIntent(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_MESSAGING), "Ndatsegula mauthenga.")
            containsAny(command, "facebook") ->
                openPackage("com.facebook.katana", "Ndikutsegulira Facebook.")
            containsAny(command, "tiktok", "tik tok") ->
                openPackage("com.zhiliaoapp.musically", "Ndikutsegulira TikTok.")
            containsAny(command, "maps", "mapu") ->
                launchIntent(Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("geo:0,0?q=")), "Ndikutsegula mapu.")
            containsAny(command, "stop listening", "stop jarvis", "stop buwaba", "siyani kumvera", "leka kumvera") -> {
                speak("Chabwino, ndikuyimitsa kumvera.")
                handler.postDelayed({ stopSelf() }, 1100)
            }
            containsAny(command, "who are you", "ndani ndiwe", "dzina lako") ->
                speak("Ndine HEY BUWABA, wothandizira wanzeru wa Smart Buwaba.")
            containsAny(command, "how are you", "uli bwanji", "muli bwanji") ->
                speak("Ndili bwino, zikomo. Inu muli bwanji?")
            containsAny(command, "thank you", "zikomo") ->
                speak("Zikomo inunso. Ndili pano kuti ndikuthandizeni.")
            containsAny(command, "hello", "hi", "moni") ->
                speak("Moni! Ndine Buwaba. Mukufuna ndikuthandizeni chiyani?")
            containsAny(command, "what can you do", "ungachite chiyani", "umatha chiyani") ->
                speak("Ndingatsegule mapulogalamu monga WhatsApp, YouTube, Chrome ndi Settings. Ndingayankhenso mafunso osavuta.")
            else -> speak("Ndamva. Pakali pano sindingayankhe funso limeneli popanda kulumikizidwa ndi AI ya pa intaneti.")
        }
    }

    private fun containsAny(text: String, vararg terms: String): Boolean = terms.any { text.contains(it) }

    private fun launchIntent(intent: Intent, message: String) {
        try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(intent)
            speak(message)
        } catch (_: Exception) { speak("Pepani, sindinathe kutsegula zimenezo.") }
    }

    private fun openSettings() = launchIntent(Intent(android.provider.Settings.ACTION_SETTINGS), "Ndikutsegulira Settings.")

    private fun openPackage(packageName: String, message: String) {
        val launch = packageManager.getLaunchIntentForPackage(packageName)
        if (launch == null) { speak("Pepani, pulogalamuyi sinapezeke pa foni.") ; return }
        launchIntent(launch, message)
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
            if (recognizer != null || SpeechRecognizer.isRecognitionAvailable(this)) beginRecognition()
        }, delay)
    }

    override fun onError(error: Int) {
        val reason = when (error) {
            SpeechRecognizer.ERROR_AUDIO -> "Microphone audio error"
            SpeechRecognizer.ERROR_CLIENT -> "Voice listener restarting"
            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission missing"
            SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Check internet or speech service"
            SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No clear speech heard — listening again"
            SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Speech service busy — restarting"
            else -> "Voice recognition restarting"
        }
        updateStatus(reason)
        resetRecognizer()
        scheduleRestart(1300)
    }

    private fun speak(message: String) {
        if (!ttsReady || tts == null) { updateStatus("Voice reply is still starting"); return }
        try {
            restarting = false
            isSpeaking = true
            try { recognizer?.cancel() } catch (_: Exception) {}
            tts?.speak(message, TextToSpeech.QUEUE_FLUSH, null, "buwaba-" + System.currentTimeMillis())
            updateStatus("Speaking")
        } catch (_: Exception) { isSpeaking = false; scheduleRestart(800) }
    }

    private fun updateStatus(status: String) {
        lastStatus = status
        sendBroadcast(Intent(ACTION_STATUS).setPackage(packageName)
            .putExtra(EXTRA_STATUS, status))
        if (Build.VERSION.SDK_INT >= 26) getSystemService(NotificationManager::class.java)
            .notify(NOTIFICATION_ID, buildNotification())
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(CHANNEL_ID, "Hey Buwaba voice assistant", NotificationManager.IMPORTANCE_LOW)
            channel.description = "Visible notification while the voice assistant is active."
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val immutable = if (Build.VERSION.SDK_INT >= 23) PendingIntent.FLAG_IMMUTABLE else 0
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_UPDATE_CURRENT or immutable)
        val stop = PendingIntent.getService(this, 1, Intent(this, JarvisService::class.java).setAction(ACTION_STOP), PendingIntent.FLAG_UPDATE_CURRENT or immutable)
        val builder = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, CHANNEL_ID) else Notification.Builder(this)
        return builder.setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle("Hey Buwaba").setContentText(lastStatus).setContentIntent(open)
            .setOngoing(true).addAction(android.R.drawable.ic_media_pause, "Stop", stop).build()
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
        const val ACTION_STATUS = "com.smartbuwaba.jarvis.STATUS"
        const val EXTRA_STATUS = "status"
        private const val CHANNEL_ID = "buwaba_jarvis_voice"
        private const val NOTIFICATION_ID = 1001
    }
}