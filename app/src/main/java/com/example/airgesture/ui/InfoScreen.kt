package com.example.airgesture.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun InfoScreen(onBack: () -> Unit) {
    var tab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Help", "Privacy", "About")

    Column(
        Modifier
            .fillMaxSize()
            .background(Navy)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp)
    ) {
        Text("Help and info", style = MaterialTheme.typography.headlineLarge, color = Color.White)
        Spacer(Modifier.height(16.dp))

        Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp)) {
            tabs.forEachIndexed { i, label ->
                val selected = tab == i
                val shape = RoundedCornerShape(50)
                Text(
                    label,
                    color = if (selected) Teal else MutedText,
                    modifier = Modifier
                        .clip(shape)
                        .background(if (selected) Teal.copy(alpha = 0.18f) else CardBg)
                        .border(1.5.dp, if (selected) Teal else CardBorder, shape)
                        .clickable { tab = i }
                        .padding(horizontal = 18.dp, vertical = 8.dp),
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            when (tab) {
                0 -> HelpTab()
                1 -> PrivacyTab()
                else -> AboutTab()
            }
        }

        TextButton(onClick = onBack, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text("Back to Home", color = SoftBlue)
        }
    }
}

@Composable
private fun InfoCard(title: String, body: String) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(CardBg)
            .border(1.dp, CardBorder, shape)
            .padding(16.dp)
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White)
        Spacer(Modifier.height(6.dp))
        Text(body, color = MutedText, style = MaterialTheme.typography.bodyMedium)
    }
    Spacer(Modifier.height(12.dp))
}

@Composable
private fun HelpTab() {
    InfoCard(
        "Getting started",
        "1. Turn on the Accessibility service.\n" +
                "2. Tap Start Controller.\n" +
                "3. Open any app and hold the phone upright. Keep your hand 30 to 50 cm " +
                "from the front camera, in good light."
    )
    InfoCard(
        "Hand signs",
        "Index finger up: the pointer follows your fingertip.\n" +
                "Pinch thumb and index finger: tap.\n" +
                "Pinch, move, then release: scroll.\n" +
                "Open palm, hold half a second: next video.\n" +
                "Fist, hold half a second: previous video."
    )
    InfoCard(
        "Voice commands",
        "\"Open TikTok\", \"Open Instagram\", \"Open YouTube\"\n" +
                "\"Go back\", \"Go home\", \"Recent apps\"\n" +
                "\"Scroll down\", \"Scroll up\"\n" +
                "\"Next video\", \"Previous video\"\n" +
                "\"Volume up\", \"Volume down\", \"Pause\"\n" +
                "\"Take screenshot\", \"Open notifications\"\n" +
                "\"Send WhatsApp message\", then a name or number, then your message, " +
                "then say \"Send\" to confirm.\n" +
                "\"Click Updates\", \"Click Home\"\n" +
                "\"Game mode\" then \"left\", \"right\", \"jump\", \"roll\""
    )
    InfoCard(
        "Tips",
        "Good light in front of you helps a lot. If the pointer shakes, move your hand " +
                "a little farther from the camera. To stop, use the Stop button in the " +
                "notification or turn off the controller in the app."
    )
}

@Composable
private fun PrivacyTab() {
    InfoCard(
        "Your hand and camera",
        "The camera is used only to find your hand. Each picture is processed on your " +
                "phone and then discarded. Video is never saved, shared or uploaded."
    )
    InfoCard(
        "Voice",
        "When you use voice commands, Android's speech recognition turns your speech into " +
                "text. Depending on your phone and internet connection, this may be done by " +
                "Google's speech service. AirGesture+ itself does not record or store audio."
    )
    InfoCard(
        "Accessibility service",
        "AirGesture+ uses the Accessibility service only to do what you ask: tap, scroll, " +
                "press Back or Home, and press buttons such as Send when you say so. " +
                "It does not collect, store or share what appears on your screen."
    )
    InfoCard(
        "Contacts",
        "If you allow it, contacts are searched on your phone only, to find a person's " +
                "number when you say their name. They are not uploaded or stored."
    )
    InfoCard(
        "Your control",
        "You can stop the controller or voice at any time, and turn off any permission " +
                "in your phone's Settings."
    )
}

@Composable
private fun AboutTab() {
    InfoCard(
        "AirGesture+",
        "Version 1.0\n\n" +
                "A hands-free controller for Android. Move your hand in front of the camera " +
                "or speak, and your phone responds, with no touching needed."
    )
    InfoCard(
        "Who it is for",
        "People with limited hand movement, tremors or injuries, and anyone whose hands " +
                "are busy or dirty."
    )
    InfoCard(
        "Good to know",
        "Some apps, such as banking apps and password screens, block accessibility " +
                "actions for security, so they cannot be controlled."
    )
}