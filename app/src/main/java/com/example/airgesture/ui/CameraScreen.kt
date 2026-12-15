package com.example.airgesture.ui

import android.util.Size
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.airgesture.vision.HandTracker
import com.example.airgesture.vision.HandViewModel
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker
import java.util.concurrent.Executors

@Composable
fun CameraScreen(vm: HandViewModel = viewModel()) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val landmarks by vm.landmarks.collectAsState()
    val fps by vm.fps.collectAsState()
    val executor = remember { Executors.newSingleThreadExecutor() }
    val tracker = remember { HandTracker(context) { vm.onResult(it) } }

    DisposableEffect(Unit) {
        onDispose {
            tracker.close()
            executor.shutdown()
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Navy),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(3f / 4f)
        ) {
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
                            .setTargetResolution(Size(480, 640))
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
            Canvas(Modifier.fillMaxSize()) {
                if (landmarks.isNotEmpty()) {
                    HandLandmarker.HAND_CONNECTIONS.forEach { c ->
                        val a = landmarks[c.start()]
                        val b = landmarks[c.end()]
                        drawLine(
                            Teal,
                            Offset(a.x() * size.width, a.y() * size.height),
                            Offset(b.x() * size.width, b.y() * size.height),
                            strokeWidth = 4f,
                        )
                    }
                    landmarks.forEach {
                        drawCircle(
                            Color.White,
                            6f,
                            Offset(it.x() * size.width, it.y() * size.height),
                        )
                    }
                }
            }
        }
        Text(
            "FPS: $fps",
            color = Teal,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(16.dp),
        )
    }
}