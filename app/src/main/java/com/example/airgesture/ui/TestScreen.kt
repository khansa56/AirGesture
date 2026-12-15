package com.example.airgesture.ui

import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.airgesture.service.AirAccessibilityService

private fun later(block: () -> Unit) {
    Handler(Looper.getMainLooper()).postDelayed(block, 3000)
}

@Composable
fun TestScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var active by remember { mutableStateOf(AirAccessibilityService.instance != null) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                active = AirAccessibilityService.instance != null
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val dm = context.resources.displayMetrics
    val w = dm.widthPixels.toFloat()
    val h = dm.heightPixels.toFloat()

    Column(
        Modifier
            .fillMaxSize()
            .background(Navy)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
    ) {
        Text("Developer tools", style = MaterialTheme.typography.headlineLarge, color = Color.White)
        Spacer(Modifier.height(8.dp))
        StatusChip(
            if (active) "Accessibility ON" else "Accessibility OFF",
            if (active) Success else Danger,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            "Tap an action, then switch to another app within 3 seconds. " +
                    "The action will run there.",
            color = MutedText,
        )
        Spacer(Modifier.height(20.dp))

        GradientButton("Open Accessibility settings", {
            context.startActivity(
                Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }, Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
        GradientButton("Back (after 3 sec)", {
            later { AirAccessibilityService.instance?.goBack() }
        }, Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
        GradientButton("Home (after 3 sec)", {
            later { AirAccessibilityService.instance?.goHome() }
        }, Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
        GradientButton("Notifications (after 3 sec)", {
            later { AirAccessibilityService.instance?.openNotifications() }
        }, Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
        GradientButton("Recents (after 3 sec)", {
            later { AirAccessibilityService.instance?.openRecents() }
        }, Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
        GradientButton("Tap center (after 3 sec)", {
            later { AirAccessibilityService.instance?.tap(w / 2, h / 2) }
        }, Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
        GradientButton("Scroll down (after 3 sec)", {
            later { AirAccessibilityService.instance?.swipe(w / 2, h * 0.7f, w / 2, h * 0.3f) }
        }, Modifier.fillMaxWidth())
        Spacer(Modifier.height(20.dp))
        GradientButton("Back to Home", onBack, Modifier.fillMaxWidth())
    }
}