package com.example.airgesture.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.airgesture.service.VoiceService
import com.example.airgesture.voice.AppItem
import com.example.airgesture.voice.ContactLookup
import com.example.airgesture.voice.InstalledApps
import com.example.airgesture.voice.VoiceAssistant
import com.example.airgesture.voice.VoiceRecognizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

@Composable
fun VoiceScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val handler = remember { Handler(Looper.getMainLooper()) }

    var heard by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("Tap the microphone and say a command") }
    var listening by remember { mutableStateOf(false) }
    var language by remember { mutableStateOf("en-US") }
    var bgOn by remember { mutableStateOf(VoiceService.running) }
    var pending by remember { mutableStateOf("") }
    var micGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                    PackageManager.PERMISSION_GRANTED
        )
    }
    var contactsGranted by remember { mutableStateOf(ContactLookup.hasPermission(context)) }
    val installedApps = remember { InstalledApps.list(context) }

    // Keep the switches in sync when coming back to this screen
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                bgOn = VoiceService.running
                contactsGranted = ContactLookup.hasPermission(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Text-to-speech feedback
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    DisposableEffect(Unit) {
        val engine = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) tts?.language = Locale.US
        }
        tts = engine
        onDispose { engine.shutdown() }
    }

    val assistant = remember { VoiceAssistant(context) }
    val recognizerHolder = remember { arrayOfNulls<VoiceRecognizer>(1) }
    val recognizer = remember {
        VoiceRecognizer(
            context = context,
            onListening = { listening = true },
            onResult = { text ->
                listening = false
                heard = text
                val reply = assistant.handle(text)
                message = reply
                tts?.speak(reply, TextToSpeech.QUEUE_FLUSH, null, "air")
                // During a message conversation, listen again after the reply is spoken
                if (assistant.isBusy) {
                    handler.postDelayed({ recognizerHolder[0]?.start() }, 2800)
                }
            },
            onError = { msg ->
                listening = false
                message = msg
            },
        ).also { recognizerHolder[0] = it }
    }
    DisposableEffect(Unit) {
        onDispose {
            handler.removeCallbacksAndMessages(null)
            recognizer.stop()
        }
    }

    fun startBackground() {
        recognizer.stop()
        VoiceService.start(context, language)
        bgOn = true
        message = "Background voice is on. Open any app and speak."
    }

    val permissions = remember {
        buildList {
            add(Manifest.permission.RECORD_AUDIO)
            if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
        }.toTypedArray()
    }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        micGranted = result[Manifest.permission.RECORD_AUDIO] == true
        if (micGranted) {
            if (pending == "bg") {
                startBackground()
            } else if (pending == "mic") {
                recognizer.language = language
                recognizer.start()
            }
        } else {
            message = "Microphone permission is needed for voice control"
        }
        pending = ""
    }

    val contactsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        contactsGranted = granted
        message = if (granted) "Contacts access allowed" else "Contacts access was not allowed"
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Navy)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            "Voice control",
            style = MaterialTheme.typography.headlineLarge,
            color = Color.White,
            modifier = Modifier.align(Alignment.Start),
        )
        Spacer(Modifier.height(12.dp))
        Row(Modifier.align(Alignment.Start)) {
            StatusChip(
                recognizer.statusLabel(),
                if (recognizer.isOnline()) Success else Warning,
            )
        }

        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LanguageChip("English", language == "en-US") { language = "en-US" }
            LanguageChip("Urdu", language == "ur-PK") { language = "ur-PK" }
        }

        // Background voice switch
        Spacer(Modifier.height(24.dp))
        VoiceCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Background voice",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                    )
                    Text(
                        "Keep listening while you use other apps",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedText,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Switch(
                    checked = bgOn,
                    onCheckedChange = { on ->
                        if (on) {
                            if (micGranted) {
                                startBackground()
                            } else {
                                pending = "bg"
                                launcher.launch(permissions)
                            }
                        } else {
                            VoiceService.stop(context)
                            bgOn = false
                            message = "Background voice is off"
                        }
                    },
                    colors = SwitchDefaults.colors(
                        checkedTrackColor = Teal,
                        checkedThumbColor = Navy,
                    ),
                )
            }
        }

        // Contacts access
        Spacer(Modifier.height(14.dp))
        VoiceCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Contacts",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                    )
                    Text(
                        if (contactsGranted) "Allowed" else "Message people by name",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedText,
                    )
                }
                if (!contactsGranted) {
                    TextButton(onClick = {
                        contactsLauncher.launch(Manifest.permission.READ_CONTACTS)
                    }) {
                        Text("Allow", color = Teal)
                    }
                }
            }
        }

        // Apps you can open
        Spacer(Modifier.height(14.dp))
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(CardBg)
                .border(1.dp, CardBorder, RoundedCornerShape(20.dp))
                .padding(vertical = 16.dp)
        ) {
            Text(
                "Apps you can open",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            Text(
                "Say \"Open\" and the app name",
                style = MaterialTheme.typography.bodyMedium,
                color = MutedText,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
            Spacer(Modifier.height(8.dp))
            if (installedApps.isEmpty()) {
                Text(
                    "No apps found.",
                    color = MutedText,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            } else {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(installedApps, key = { it.packageName }) { app ->
                        AppChip(app) {
                            val ok = InstalledApps.launch(context, app.packageName)
                            message = if (ok) "Opening ${app.name}" else "Could not open ${app.name}"
                        }
                    }
                }
            }
        }

        // Mic button
        Spacer(Modifier.height(28.dp))
        Box(
            Modifier
                .size(104.dp)
                .clip(CircleShape)
                .background(if (listening) SolidColor(Danger) else BrandGradient)
                .clickable {
                    if (bgOn) {
                        message = "Background voice is on. Turn it off to use this button."
                    } else if (!micGranted) {
                        pending = "mic"
                        launcher.launch(permissions)
                    } else {
                        recognizer.language = language
                        message = "Starting..."
                        recognizer.start()
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Filled.Mic, contentDescription = "Speak", tint = Navy, modifier = Modifier.size(48.dp))
        }
        Spacer(Modifier.height(10.dp))
        Text(
            if (listening) "Listening..." else "Tap to speak",
            color = MutedText,
        )

        // What was heard
        Spacer(Modifier.height(24.dp))
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(CardBg)
                .border(1.dp, CardBorder, RoundedCornerShape(20.dp))
                .padding(16.dp)
        ) {
            Text("You said", color = MutedText, style = MaterialTheme.typography.bodyMedium)
            Text(
                if (heard.isEmpty()) "-" else heard,
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(Modifier.height(12.dp))
            Text("Result", color = MutedText, style = MaterialTheme.typography.bodyMedium)
            Text(message, color = Teal, style = MaterialTheme.typography.titleMedium)
        }

        // Commands you can say
        Spacer(Modifier.height(24.dp))
        Text(
            "Try saying",
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
            modifier = Modifier.align(Alignment.Start),
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "\"Open TikTok\"  \"Open Instagram\"  \"Open Subway Surfers\"\n" +
                    "\"Go back\"  \"Go home\"  \"Scroll down\"\n" +
                    "\"Next video\"  \"Previous video\"\n" +
                    "\"Volume up\"  \"Pause\"  \"Take screenshot\"\n" +
                    "\"Send WhatsApp message\"  then a name or number\n" +
                    "\"Click Updates\"  \"Click Home\"  \"Story\"",
            color = MutedText,
            textAlign = TextAlign.Start,
            modifier = Modifier.align(Alignment.Start),
        )

        Spacer(Modifier.height(16.dp))
        TextButton(onClick = onBack) { Text("Back", color = SoftBlue) }
    }
}

@Composable
private fun VoiceCard(content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(CardBg)
            .border(1.dp, CardBorder, shape)
            .padding(16.dp)
    ) {
        content()
    }
}

@Composable
private fun AppChip(app: AppItem, onClick: () -> Unit) {
    val context = LocalContext.current
    val icon by produceState<ImageBitmap?>(initialValue = null, app.packageName) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                context.packageManager.getApplicationIcon(app.packageName)
                    .toBitmap(96, 96)
                    .asImageBitmap()
            }.getOrNull()
        }
    }

    Column(
        Modifier
            .width(76.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
            icon?.let {
                Image(bitmap = it, contentDescription = app.name, modifier = Modifier.size(48.dp))
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            app.name,
            color = Color.White,
            fontSize = 11.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun LanguageChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Box(
        Modifier
            .clip(shape)
            .background(if (selected) Teal.copy(alpha = 0.18f) else CardBg)
            .border(1.5.dp, if (selected) Teal else CardBorder, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 10.dp),
    ) {
        Text(label, color = if (selected) Teal else MutedText)
    }
}