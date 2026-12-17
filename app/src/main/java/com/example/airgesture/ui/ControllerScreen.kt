package com.example.airgesture.ui

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.airgesture.gesture.GameSettings
import com.example.airgesture.service.AirAccessibilityService
import com.example.airgesture.service.ControllerService

@Composable
fun ControllerScreen(mode: Mode, onBack: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val textColor = MaterialTheme.colorScheme.onBackground

    var accessibilityOn by remember { mutableStateOf(AirAccessibilityService.instance != null) }
    var running by remember { mutableStateOf(ControllerService.running) }
    val handGame by GameSettings.handGame.collectAsState()

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                accessibilityOn = AirAccessibilityService.instance != null
                running = ControllerService.running
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
    ) {
        Text("Controller", style = MaterialTheme.typography.headlineLarge, color = textColor)
        Text(mode.title, color = MutedText)
        Spacer(Modifier.height(20.dp))

        Row {
            StatusChip(
                if (accessibilityOn) "Accessibility on" else "Accessibility off",
                if (accessibilityOn) Success else Danger,
            )
        }
        Spacer(Modifier.height(8.dp))
        Row {
            StatusChip(
                if (running) "Running" else "Stopped",
                if (running) Success else Warning,
            )
        }

        // Game mode switch
        Spacer(Modifier.height(24.dp))
        val shape = RoundedCornerShape(20.dp)
        Row(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(CardBg)
                .border(1.dp, CardBorder, shape)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    "Game mode",
                    style = MaterialTheme.typography.titleMedium,
                    color = textColor,
                )
                Text(
                    "Swipe your hand left, right, up or down to play",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedText,
                )
            }
            Spacer(Modifier.width(12.dp))
            Switch(
                checked = handGame,
                onCheckedChange = { GameSettings.setHandGame(it) },
                colors = SwitchDefaults.colors(
                    checkedTrackColor = Teal,
                    checkedThumbColor = Navy,
                ),
            )
        }

        // Hand signs: one short line for each
        Spacer(Modifier.height(16.dp))
        Column(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(CardBg)
                .border(1.dp, CardBorder, shape)
                .padding(16.dp)
        ) {
            Text("Hand signs", style = MaterialTheme.typography.titleMedium, color = textColor)
            Spacer(Modifier.height(10.dp))
            SignRow("Index finger", "Move the pointer")
            SignRow("Pinch", "Tap")
            SignRow("Pinch and move", "Scroll")
            SignRow("Open palm", "Next video")
            SignRow("Fist", "Previous video")
        }

        Spacer(Modifier.height(28.dp))
        if (!accessibilityOn) {
            GradientButton("Enable Accessibility", {
                context.startActivity(
                    Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }, Modifier.fillMaxWidth())
        } else if (!running) {
            GradientButton("Start", {
                ControllerService.start(context)
                running = true
            }, Modifier.fillMaxWidth())
        } else {
            GradientButton("Stop", {
                ControllerService.stop(context)
                running = false
            }, Modifier.fillMaxWidth())
        }
        Spacer(Modifier.height(12.dp))
        TextButton(onClick = onBack, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text("Back", color = SoftBlue)
        }
    }
}

@Composable
private fun SignRow(sign: String, action: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(sign, color = Teal, modifier = Modifier.weight(1f))
        Text(action, color = MutedText)
    }
}