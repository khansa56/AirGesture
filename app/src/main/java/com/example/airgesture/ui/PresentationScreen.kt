
package com.example.airgesture.ui

import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.airgesture.gesture.GameSettings
import com.example.airgesture.service.AirAccessibilityService
import com.example.airgesture.service.ControllerService
import kotlinx.coroutines.delay

@Composable
fun PresentationScreen() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val presentation by GameSettings.presentation.collectAsState()
    val reverse by GameSettings.reversePresentation.collectAsState()

    var accessibilityOn by remember {
        mutableStateOf(AirAccessibilityService.instance != null)
    }

    var running by remember {
        mutableStateOf(ControllerService.running)
    }

    // Refresh actual service status
    LaunchedEffect(Unit) {
        while (true) {
            running = ControllerService.running
            accessibilityOn = AirAccessibilityService.instance != null
            delay(500)
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                accessibilityOn = AirAccessibilityService.instance != null
                running = ControllerService.running
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val shape = RoundedCornerShape(22.dp)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Navy)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {

        Text(
            "Presentation Mode",
            style = MaterialTheme.typography.headlineMedium,
            color = Color.White
        )

        Text(
            "Control your slides with simple hand gestures.",
            color = MutedText
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatusChip(
                if (accessibilityOn) "Accessibility ON"
                else "Accessibility OFF",
                if (accessibilityOn) Success else Danger
            )

            StatusChip(
                if (running && presentation) "Active" else "Stopped",
                if (running && presentation) Success else Warning
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(CardBg)
                .border(1.dp, CardBorder, shape)
                .padding(18.dp)
        ) {
            Text(
                "Gesture Controls",
                style = MaterialTheme.typography.titleLarge,
                color = Color.White
            )

            Spacer(Modifier.height(16.dp))

            GestureItem("☝️", "Index finger", "Move the laser pointer")
            GestureItem("🖐️", "Open palm → Right", "Next slide")
            GestureItem("🖐️", "Open palm → Left", "Previous slide")
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(CardBg)
                .border(1.dp, CardBorder, shape)
                .padding(18.dp)
        ) {
            Text(
                "Presentation Settings",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White
            )

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Reverse slide direction",
                        color = Color.White
                    )

                    Text(
                        "Swap left and right wave actions",
                        color = MutedText,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Switch(
                    checked = reverse,
                    onCheckedChange = {
                        GameSettings.setReversePresentation(it)
                    },
                    colors = SwitchDefaults.colors(
                        checkedTrackColor = Teal,
                        checkedThumbColor = Navy
                    )
                )
            }
        }

        Spacer(Modifier.weight(1f))

        when {
            !accessibilityOn -> {
                GradientButton(
                    "Enable Accessibility",
                    {
                        context.startActivity(
                            Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    },
                    Modifier.fillMaxWidth()
                )
            }

            !presentation || !running -> {
                GradientButton(
                    "Start Presentation",
                    {
                        try {
                            GameSettings.setPresentation(true)
                            ControllerService.start(context)

                            Toast.makeText(
                                context,
                                "Starting Presentation...",
                                Toast.LENGTH_SHORT
                            ).show()
                        } catch (e: Exception) {
                            GameSettings.setPresentation(false)

                            Toast.makeText(
                                context,
                                "Could not start: ${e.message}",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    },
                    Modifier.fillMaxWidth()
                )
            }

            else -> {
                GradientButton(
                    "Stop Presentation",
                    {
                        GameSettings.setPresentation(false)
                        ControllerService.stop(context)
                        running = false

                        Toast.makeText(
                            context,
                            "Presentation stopped",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    Modifier.fillMaxWidth()
                )
            }
        }

        Text(
            "Keep your hand visible in front of the camera.",
            color = MutedText,
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
private fun GestureItem(
    emoji: String,
    gesture: String,
    action: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            emoji,
            modifier = Modifier.width(38.dp)
        )

        Column {
            Text(gesture, color = Teal)
            Text(action, color = MutedText)
        }
    }
}
