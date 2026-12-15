package com.example.airgesture.ui

import android.util.Size
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.airgesture.gesture.AppSettings
import com.example.airgesture.gesture.GestureClassifier
import com.example.airgesture.gesture.HandState
import com.example.airgesture.gesture.Point
import com.example.airgesture.service.ControllerService
import com.example.airgesture.vision.HandTracker
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker
import java.util.concurrent.Executors
import kotlin.math.hypot
import kotlin.math.roundToInt

@Composable
fun PreviewScreen(onBack: () -> Unit) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var serviceOn by remember { mutableStateOf(ControllerService.running) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) serviceOn = ControllerService.running
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val points by HandState.points.collectAsState()
    val fps by HandState.fps.collectAsState()
    val gesture by HandState.gesture.collectAsState()
    val ruleLabel by HandState.ruleLabel.collectAsState()
    val modelLabel by HandState.modelLabel.collectAsState()
    val confidence by HandState.modelConfidence.collectAsState()

    Column(
        Modifier
            .fillMaxSize()
            .background(Navy)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
    ) {
        Text("Live preview", style = MaterialTheme.typography.headlineLarge, color = Color.White)
        Spacer(Modifier.height(8.dp))
        Row {
            StatusChip(
                if (serviceOn) "Controller is running" else "Preview camera",
                if (serviceOn) Success else Teal,
            )
        }
        Spacer(Modifier.height(16.dp))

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
                OwnCamera()
            } else {
                Text(
                    "The camera is being used by the controller. Your hand is shown as a skeleton.",
                    color = MutedText,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp),
                )
            }

            // Skeleton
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

            // FPS
            Row(
                Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp)
            ) {
                Text(
                    "FPS $fps",
                    color = Teal,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Navy.copy(alpha = 0.7f))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        Text("Gesture", color = MutedText, style = MaterialTheme.typography.bodyMedium)
        Text(gesture, color = Color.White, style = MaterialTheme.typography.headlineLarge)

        // Rules and AI model, side by side
        Spacer(Modifier.height(16.dp))
        val cardShape = RoundedCornerShape(20.dp)
        Column(
            Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .background(CardBg)
                .border(1.dp, CardBorder, cardShape)
                .padding(16.dp)
        ) {
            Text(
                "What each method sees",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
            )
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                MethodBox(
                    title = "Rules",
                    value = ruleLabel,
                    note = "finger distances",
                    color = SoftBlue,
                    modifier = Modifier.weight(1f),
                )
                MethodBox(
                    title = "My model",
                    value = modelLabel,
                    note = if (modelLabel == "-") "off or no hand"
                    else "${(confidence * 100).roundToInt()}% sure",
                    color = Teal,
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                "On the test data the trained model was right 100% of the time and the rules " +
                        "69.5%. Try a pinch or an unusual hand shape and compare.",
                color = MutedText,
                style = MaterialTheme.typography.bodyMedium,
            )
        }

        Spacer(Modifier.height(16.dp))
        Text(
            "Hold your hand 30 to 50 cm from the front camera, in good light. " +
                    "If the skeleton does not appear, move closer or add more light.",
            color = MutedText,
        )

        Spacer(Modifier.height(16.dp))
        TextButton(
            onClick = onBack,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        ) { Text("Back to Home", color = SoftBlue) }
    }
}

@Composable
private fun MethodBox(
    title: String,
    value: String,
    note: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier
            .clip(shape)
            .background(color.copy(alpha = 0.12f))
            .border(1.5.dp, color, shape)
            .padding(14.dp)
    ) {
        Text(title, color = color, style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(4.dp))
        Text(value, color = Color.White, style = MaterialTheme.typography.headlineLarge)
        Text(note, color = MutedText, style = MaterialTheme.typography.bodyMedium)
    }
}

/**
 * The simple finger-distance rules, the same ones the AI model was compared with.
 * Returns point, pinch, palm, fist or other.
 */
private fun ruleOf(points: List<Point>): String {
    if (points.size < 21) return "-"
    val wrist = points[0]
    val scale = hypot(points[9].x - wrist.x, points[9].y - wrist.y)
    if (scale < 0.0001f) return "-"

    fun dist(i: Int) = hypot(points[i].x - wrist.x, points[i].y - wrist.y) / scale
    fun extended(tip: Int, pip: Int) = dist(tip) > dist(pip) * 1.15f

    val index = extended(8, 6)
    val middle = extended(12, 10)
    val ring = extended(16, 14)
    val pinky = extended(20, 18)
    val count = listOf(index, middle, ring, pinky).count { it }

    if (index && middle && ring && count >= 3) return "palm"
    if (count == 0 && dist(8) < dist(5) * 1.15f) return "fist"
    val pinch = hypot(points[4].x - points[8].x, points[4].y - points[8].y) / scale
    if (pinch < 0.30f) return "pinch"
    if (index) return "point"
    return "other"
}

/** Opens the front camera for the preview, only while the controller is off. */
@Composable
private fun OwnCamera() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val executor = remember { Executors.newSingleThreadExecutor() }
    val tracker = remember {
        AppSettings.init(context)
        GestureClassifier.init(context)
        HandTracker(context) { result ->
            val hand = result.landmarks().firstOrNull()
            HandState.update(hand)
            val pts = HandState.points.value
            if (hand == null) {
                HandState.setGesture("No hand")
                HandState.setLabels("-", "-", 0f)
            } else {
                val pred = if (AppSettings.useModel.value) GestureClassifier.classify(pts) else null
                HandState.setLabels(ruleOf(pts), pred?.label ?: "-", pred?.confidence ?: 0f)
                HandState.setGesture("Hand detected")
            }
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