package com.example.airgesture.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.airgesture.MainActivity
import com.example.airgesture.voice.Command
import com.example.airgesture.voice.CommandParser
import com.example.airgesture.voice.VoiceAssistant
import com.example.airgesture.voice.VoiceRecognizer
import java.util.Locale

class VoiceService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private var recognizer: VoiceRecognizer? = null
    private var assistant: VoiceAssistant? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var active = false

    companion object {
        const val EXTRA_LANGUAGE = "language"
        private const val CHANNEL_ID = "airgesture_voice"
        private const val NOTIFICATION_ID = 2

        @Volatile
        var running = false

        fun start(context: Context, language: String) {
            val intent = Intent(context, VoiceService::class.java)
                .putExtra(EXTRA_LANGUAGE, language)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, VoiceService::class.java))
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "AirGesture voice", NotificationManager.IMPORTANCE_LOW)
        )
        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            buildNotification("Listening for voice commands"),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE,
        )

        assistant = VoiceAssistant(this)
        recognizer = VoiceRecognizer(
            context = this,
            onListening = {},
            onResult = { text -> handleResult(text) },
            onError = { message -> handleError(message) },
        )

        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.US
                ttsReady = true
            }
        }
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}
            override fun onDone(utteranceId: String?) {
                handler.post { listenAgain(300) }
            }
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                handler.post { listenAgain(300) }
            }
        })

        active = true
        running = true
        listen()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        intent?.getStringExtra(EXTRA_LANGUAGE)?.let { recognizer?.language = it }
        return START_NOT_STICKY
    }

    private fun listen() {
        if (!active) return
        recognizer?.start()
    }

    private fun listenAgain(delayMs: Long) {
        handler.postDelayed({ listen() }, delayMs)
    }

    private fun handleResult(text: String) {
        val helper = assistant ?: return
        val command = CommandParser.parse(text)
        val wasGameMode = helper.gameMode

        val reply = helper.handle(text)
        updateNotification("Heard: $text  >  $reply")

        // In game mode the app stays quiet so it can listen again straight away
        val silent = wasGameMode && (command is Command.GameMove || command == Command.Unknown)
        if (silent) {
            listenAgain(100)
        } else {
            speakThenListen(reply)
        }
    }

    private fun speakThenListen(reply: String) {
        if (ttsReady) {
            tts?.speak(reply, TextToSpeech.QUEUE_FLUSH, null, "air")
            // onDone of the utterance starts listening again
        } else {
            listenAgain(800)
        }
    }

    private fun handleError(message: String) {
        val fatal = message.contains("permission", ignoreCase = true) ||
                message.contains("not available", ignoreCase = true)
        if (fatal) {
            updateNotification(message)
            stopSelf()
        } else {
            listenAgain(if (assistant?.gameMode == true) 100 else 800)
        }
    }

    private fun buildNotification(text: String): Notification {
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("AirGesture+ voice is on")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentIntent(open)
            .setOngoing(true)
            .build()
    }

    private fun updateNotification(text: String) {
        getSystemService(NotificationManager::class.java)
            .notify(NOTIFICATION_ID, buildNotification(text))
    }

    override fun onDestroy() {
        active = false
        running = false
        handler.removeCallbacksAndMessages(null)
        recognizer?.stop()
        recognizer = null
        tts?.stop()
        tts?.shutdown()
        tts = null
        super.onDestroy()
    }
}