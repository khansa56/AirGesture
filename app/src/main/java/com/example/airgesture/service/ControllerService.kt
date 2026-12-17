
package com.example.airgesture.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.util.Size
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleService
import com.example.airgesture.MainActivity
import com.example.airgesture.gesture.AppSettings
import com.example.airgesture.gesture.GameSettings
import com.example.airgesture.gesture.GestureClassifier
import com.example.airgesture.gesture.GestureEngine
import com.example.airgesture.gesture.HandState
import com.example.airgesture.gesture.PresentationGestureEngine
import com.example.airgesture.vision.HandTracker
import java.util.concurrent.Executors

class ControllerService : LifecycleService() {

    private var tracker: HandTracker? = null
    private var engine: GestureEngine? = null
    private var presentationEngine: PresentationGestureEngine? = null
    private var provider: ProcessCameraProvider? = null

    private val executor = Executors.newSingleThreadExecutor()
    private var lastNotify = 0L
    private var lastText = ""

    companion object {
        private const val CHANNEL_ID = "airgesture_controller"
        private const val NOTIFICATION_ID = 1
        private const val ACTION_STOP = "com.example.airgesture.STOP_CONTROLLER"

        @Volatile
        var running = false

        fun start(context: Context) {
            ContextCompat.startForegroundService(
                context,
                Intent(context, ControllerService::class.java)
            )
        }

        fun stop(context: Context) {
            context.stopService(
                Intent(context, ControllerService::class.java)
            )
        }
    }

    override fun onCreate() {
        super.onCreate()

        AppSettings.init(this)
        GestureClassifier.init(this)

        val nm = getSystemService(NotificationManager::class.java)

        nm.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                "AirGesture controller",
                NotificationManager.IMPORTANCE_LOW
            )
        )

        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            buildNotification("Starting camera..."),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA
        )

        val dm = resources.displayMetrics

        engine = GestureEngine(
            dm.widthPixels.toFloat(),
            dm.heightPixels.toFloat()
        )

        presentationEngine = PresentationGestureEngine(
            dm.widthPixels.toFloat(),
            dm.heightPixels.toFloat()
        )

        tracker = HandTracker(this) { result ->

            val now = System.currentTimeMillis()
            val landmarks = result.landmarks().firstOrNull()

            // Presentation mode aur normal mode alag rakhein
            if (GameSettings.presentation.value) {
                presentationEngine?.onHand(landmarks, now)
            } else {
                engine?.onHand(landmarks, now)
            }

            val text =
                "Hand: ${HandState.gesture.value} | FPS ${HandState.fps.value}"

            if (now - lastNotify > 1000 && text != lastText) {
                lastNotify = now
                lastText = text

                getSystemService(NotificationManager::class.java)
                    .notify(NOTIFICATION_ID, buildNotification(text))
            }
        }

        bindCamera()
        running = true
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {
        super.onStartCommand(intent, flags, startId)

        if (intent?.action == ACTION_STOP) {
            stopSelf()
        }

        return START_NOT_STICKY
    }

    private fun buildNotification(text: String): Notification {

        val open = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )

        val stop = PendingIntent.getService(
            this,
            1,
            Intent(this, ControllerService::class.java)
                .setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("AirGesture+ is running")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .setContentIntent(open)
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                "Stop",
                stop
            )
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .build()
    }

    private fun bindCamera() {

        val future = ProcessCameraProvider.getInstance(this)

        future.addListener({

            val p = future.get()
            provider = p

            val analysis = ImageAnalysis.Builder()
                .setTargetResolution(Size(240, 320))
                .setBackpressureStrategy(
                    ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST
                )
                .setOutputImageFormat(
                    ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888
                )
                .build()
                .also {
                    it.setAnalyzer(executor) { img ->
                        tracker?.detect(img)
                    }
                }

            p.unbindAll()

            p.bindToLifecycle(
                this,
                CameraSelector.DEFAULT_FRONT_CAMERA,
                analysis
            )

        }, ContextCompat.getMainExecutor(this))
    }

    override fun onDestroy() {

        running = false

        try {
            provider?.unbindAll()
        } catch (e: Exception) {
            e.printStackTrace()
        }

        tracker?.close()
        tracker = null

        engine = null
        presentationEngine = null

        executor.shutdown()

        AirAccessibilityService.instance?.hidePointer()
        HandState.reset()

        super.onDestroy()
    }
}
