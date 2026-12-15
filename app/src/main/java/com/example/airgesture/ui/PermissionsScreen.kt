package com.example.airgesture.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Accessibility
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.airgesture.service.AirAccessibilityService

@Composable
fun PermissionsScreen(onContinue: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    fun has(permission: String) =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    var camera by remember { mutableStateOf(has(Manifest.permission.CAMERA)) }
    var mic by remember { mutableStateOf(has(Manifest.permission.RECORD_AUDIO)) }
    var notifications by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < 33 || has(Manifest.permission.POST_NOTIFICATIONS)
        )
    }
    var accessibility by remember { mutableStateOf(AirAccessibilityService.instance != null) }
    var showDisclosure by remember { mutableStateOf(false) }

    // Refresh the status when the user comes back from Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                camera = has(Manifest.permission.CAMERA)
                mic = has(Manifest.permission.RECORD_AUDIO)
                notifications = Build.VERSION.SDK_INT < 33 || has(Manifest.permission.POST_NOTIFICATIONS)
                accessibility = AirAccessibilityService.instance != null
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { camera = it }
    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { mic = it }
    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { notifications = it }

    val canContinue = camera && accessibility

    Column(
        Modifier
            .fillMaxSize()
            .background(Navy)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp)
    ) {
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                "Permissions",
                style = MaterialTheme.typography.headlineLarge,
                color = Color.White,
            )
            Spacer(Modifier.height(4.dp))
            Text("Allow these to get started", color = MutedText)
            Spacer(Modifier.height(24.dp))

            PermissionRow(
                icon = Icons.Filled.CameraAlt,
                title = "Camera",
                tag = "Required",
                granted = camera,
                buttonLabel = "Allow",
                onClick = { cameraLauncher.launch(Manifest.permission.CAMERA) },
            )
            Spacer(Modifier.height(12.dp))
            PermissionRow(
                icon = Icons.Filled.Accessibility,
                title = "Accessibility",
                tag = "Required",
                granted = accessibility,
                buttonLabel = "Enable",
                onClick = { showDisclosure = true },
            )
            Spacer(Modifier.height(12.dp))
            PermissionRow(
                icon = Icons.Filled.Mic,
                title = "Microphone",
                tag = "Optional",
                granted = mic,
                buttonLabel = "Allow",
                onClick = { micLauncher.launch(Manifest.permission.RECORD_AUDIO) },
            )
            if (Build.VERSION.SDK_INT >= 33) {
                Spacer(Modifier.height(12.dp))
                PermissionRow(
                    icon = Icons.Filled.Notifications,
                    title = "Notifications",
                    tag = "Optional",
                    granted = notifications,
                    buttonLabel = "Allow",
                    onClick = { notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                )
            }
            Spacer(Modifier.height(16.dp))
        }

        GradientButton("Continue", onContinue, Modifier.fillMaxWidth(), enabled = canContinue)
    }

    // Google Play requires this to be shown before Accessibility is requested
    if (showDisclosure) {
        AlertDialog(
            onDismissRequest = { showDisclosure = false },
            containerColor = CardBg,
            title = { Text("Accessibility permission", color = Color.White) },
            text = {
                Text(
                    "AirGesture+ uses Android's Accessibility Service to help people with " +
                            "limited hand movement use their phone.\n\n" +
                            "It is used to:\n" +
                            "• perform taps, swipes and scrolls that you request with hand " +
                            "gestures or voice\n" +
                            "• press Back, Home and Recents\n" +
                            "• find buttons on the screen, such as Send, when you ask for them " +
                            "by voice\n\n" +
                            "AirGesture+ does not collect, store or share anything that appears " +
                            "on your screen. You can turn this off at any time in Settings.",
                    color = MutedText,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showDisclosure = false
                    context.startActivity(
                        Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }) { Text("Agree and open Settings", color = Teal) }
            },
            dismissButton = {
                TextButton(onClick = { showDisclosure = false }) {
                    Text("Not now", color = MutedText)
                }
            },
        )
    }
}

@Composable
private fun PermissionRow(
    icon: ImageVector,
    title: String,
    tag: String,
    granted: Boolean,
    buttonLabel: String,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(20.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(CardBg)
            .border(1.dp, if (granted) Success.copy(alpha = 0.5f) else CardBorder, shape)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(Teal.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = Teal, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White)
            Text(
                tag,
                color = if (tag == "Required") Warning else MutedText,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        if (granted) {
            Icon(Icons.Filled.CheckCircle, contentDescription = "Allowed", tint = Success)
        } else {
            TextButton(onClick = onClick) { Text(buttonLabel, color = Teal) }
        }
    }
}