package com.example.airgesture.ui

import android.content.Intent
import android.util.Size
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.airgesture.gesture.GestureRecorder
import com.example.airgesture.gesture.HandState
import com.example.airgesture.service.ControllerService
import com.example.airgesture.vision.HandTracker
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker
import kotlinx.coroutines.delay
import java.util.concurrent.Executors

private const val TARGET = 300

private val gestureLabels = listOf(
    "point" to "Pointing (index finger up)",
    "pinch" to "Pinch (thumb and index together)",
    "palm" to "Open palm",
    "fist" to "Fist",
    "other" to "Other (any other hand shape)",
)

@Composable
fun RecordScreen(onBack: () -> Unit) {
    val context = LocalContext.current

    val recording by GestureRecorder.recording.collectAsState()
    val counts by GestureRecorder.counts.collectAsState()
    val points by HandState.points.collectAsState()

    var selected by remember { mutableStateOf("point") }
    var starting by remember { mutableStateOf(false) }
    var countdown by remember { mutableIntStateOf(0) }
    var confirmClear by remember { mutableStateOf(false) }
    val serviceOn = remember { ControllerService.running }

    LaunchedEffect(starting) {
        if (starting) {
            for (i in 3 downTo 1) {
                countdown = i
                delay(1000)
            }
            countdown = 0
            GestureRecorder.start(selected)
            starting = false
        }
    }

    DisposableEffect(Unit) {
        onDispose { GestureRecorder.stop() }
    }

    val total = counts.values.sum()

    Column(
        Modifier
            .fillMaxSize()
            .background(Navy)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
    ) {
        Text("Record gestures", style = MaterialTheme.typography.headlineLarge, color = Color.White)
        Text(
            "Record your hand data to train the gesture model. Aim for $TARGET samples " +
                    "for every gesture, in different light and distances.",
            color = MutedText,
        )
        Spacer(Modifier.height(16.dp))

        // Camera and skeleton
        val shape = RoundedCornerShape(20.dp)
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(3f / 4f)
                .clip(shape)
                .background(CardBg)
                .border(1.dp, CardBorder, shape)
        ) {
            if (!serviceOn) {
                RecordCamera()
            } else {
                Text(
                    "The controller is running and is using the camera. Your hand is shown " +
                            "as a skeleton. Stop the controller to see the camera picture.",
                    color = MutedText,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp),
                )
            }
            Canvas(Modifier.fillMaxSize()) {
                if (points.size >= 21) {
                    HandLandmarker.HAND_CONNECTIONS.forEach { c ->
                        val a = points[c.start()]
                        val b = points[c.end()]
                        drawLine(
                            Teal,
                            Offset(a.x * size.width, a.y * size.height),
                            Offset(b.x * size.width, b.y * size.height),
                            strokeWidth = 5f,
                        )
                    }
                    points.forEach {
                        drawCircle(Color.White, 7f, Offset(it.x * size.width, it.y * size.height))
                    }
                }
            }
            if (countdown > 0) {
                Text(
                    "$countdown",
                    color = Color.White,
                    style = MaterialTheme.typography.displayLarge,
                    modifier = Modifier.align(Alignment.Center),
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatusChip(
                if (points.size >= 21) "Hand detected" else "No hand",
                if (points.size >= 21) Success else Warning,
            )
            if (recording) StatusChip("Recording ${GestureRecorder.label.value}", Danger)
        }

        Spacer(Modifier.height(20.dp))
        Text("Choose the gesture, then record it", color = Color.White, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(10.dp))

        gestureLabels.forEach { (key, title) ->
            val isSelected = selected == key
            val n = counts[key] ?: 0
            val cardShape = RoundedCornerShape(16.dp)
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(if (isSelected) Teal.copy(alpha = 0.12f) else CardBg)
                    .border(1.5.dp, if (isSelected) Teal else CardBorder, cardShape)
                    .clickable(enabled = !recording && !starting) { selected = key }
                    .padding(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(title, color = Color.White, modifier = Modifier.weight(1f))
                    Text("$n", color = if (n >= TARGET) Success else Teal)
                }
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { (n.toFloat() / TARGET).coerceIn(0f, 1f) },
                    color = if (n >= TARGET) Success else Teal,
                    trackColor = CardBorder,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.height(10.dp))
        }

        Spacer(Modifier.height(6.dp))
        Text("Total samples: $total", color = MutedText)
        Spacer(Modifier.height(12.dp))

        when {
            recording -> GradientButton("Stop recording", { GestureRecorder.stop() }, Modifier.fillMaxWidth())
            starting -> GradientButton("Get ready...", {}, Modifier.fillMaxWidth(), enabled = false)
            else -> GradientButton(
                "Start recording ${gestureLabels.first { it.first == selected }.first}",
                { starting = true },
                Modifier.fillMaxWidth(),
            )
        }

        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            TextButton(onClick = {
                val file = GestureRecorder.csvFile()
                if (file != null && file.exists() && file.length() > 0) {
                    val uri = FileProvider.getUriForFile(
                        context, context.packageName + ".fileprovider", file
                    )
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/csv"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(send, "Share gesture data"))
                }
            }) { Text("Share data (CSV)", color = Teal) }
            TextButton(onClick = { confirmClear = true }) { Text("Clear all", color = Danger) }
        }

        TextButton(onClick = onBack, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text("Back to Home", color = SoftBlue)
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            containerColor = CardBg,
            title = { Text("Delete all recorded data?", color = Color.White) },
            text = { Text("This removes every sample you recorded.", color = MutedText) },
            confirmButton = {
                TextButton(onClick = {
                    GestureRecorder.clear()
                    confirmClear = false
                }) { Text("Delete", color = Danger) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("Cancel", color = MutedText) }
            },
        )
    }
}

/** Opens the front camera for recording, only while the controller is off. */
@Composable
private fun RecordCamera() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val executor = remember { Executors.newSingleThreadExecutor() }
    val tracker = remember {
        HandTracker(context) { result ->
            HandState.update(result.landmarks().firstOrNull())
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            tracker.close()
            executor.shutdown()
            HandState.reset()
        }
    }

    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx ->
            val previewView = PreviewView(ctx).apply {
                scaleType = PreviewView.ScaleType.FIT_CENTER
            }
            val providerFuture = ProcessCameraProvider.getInstance(ctx)
            providerFuture.addListener({
                val provider = providerFuture.get()
                val preview = Preview.Builder()
                    .setTargetResolution(Size(480, 640))
                    .build()
                    .also { it.setSurfaceProvider(previewView.surfaceProvider) }
                val analysis = ImageAnalysis.Builder()
                    .setTargetResolution(Size(240, 320))
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                    .build()
                    .also { it.setAnalyzer(executor) { img -> tracker.detect(img) } }
                provider.unbindAll()
                provider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_FRONT_CAMERA,
                    preview,
                    analysis,
                )
            }, ContextCompat.getMainExecutor(ctx))
            previewView
        },
    )
}