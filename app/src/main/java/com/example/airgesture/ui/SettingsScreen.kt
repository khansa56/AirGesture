package com.example.airgesture.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.airgesture.gesture.AppSettings
import com.example.airgesture.gesture.GestureClassifier
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(onBack: () -> Unit, onDeveloper: () -> Unit) {
    val context = LocalContext.current
    val textColor = MaterialTheme.colorScheme.onBackground

    val pointerDp by AppSettings.pointerDp.collectAsState()
    val smoothing by AppSettings.smoothing.collectAsState()
    val holdMs by AppSettings.holdMs.collectAsState()
    val tremor by AppSettings.tremor.collectAsState()
    val dwellOn by AppSettings.dwellOn.collectAsState()
    val dwellMs by AppSettings.dwellMs.collectAsState()
    val useModel by AppSettings.useModel.collectAsState()
    val darkTheme by AppSettings.darkTheme.collectAsState()

    // Load the model, so we can show whether the file was found
    var modelReady by remember { mutableStateOf(GestureClassifier.isReady) }
    LaunchedEffect(Unit) {
        GestureClassifier.init(context)
        modelReady = GestureClassifier.isReady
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
        Text("Settings", style = MaterialTheme.typography.headlineLarge, color = textColor)
        Spacer(Modifier.height(20.dp))

        SwitchCard(
            title = "Dark theme",
            subtitle = if (darkTheme) "Dark" else "Light",
            checked = darkTheme,
            onChange = { AppSettings.setDarkTheme(it) },
        )

        SwitchCard(
            title = "AI gesture model",
            subtitle = if (modelReady) "Model loaded" else "Model file not found",
            checked = useModel,
            onChange = { AppSettings.setUseModel(it) },
        )

        SwitchCard(
            title = "Tremor mode",
            subtitle = "Steadier pointer for shaky hands",
            checked = tremor,
            onChange = { AppSettings.setTremor(it) },
        )

        SettingCard {
            SwitchRow(
                title = "Dwell click",
                subtitle = "Hold still to tap",
                checked = dwellOn,
                onChange = { AppSettings.setDwellOn(it) },
            )
            if (dwellOn) {
                Spacer(Modifier.height(12.dp))
                Text("${"%.1f".format(dwellMs / 1000f)} seconds", color = Teal)
                Slider(
                    value = dwellMs.toFloat(),
                    onValueChange = { AppSettings.setDwellMs((it / 100f).roundToInt() * 100) },
                    valueRange = 800f..2500f,
                    colors = sliderColors(),
                )
            }
        }

        SettingCard {
            Text("Pointer size", style = MaterialTheme.typography.titleMedium, color = textColor)
            Text("${pointerDp} dp", color = Teal)
            Slider(
                value = pointerDp.toFloat(),
                onValueChange = { AppSettings.setPointerDp(it.roundToInt()) },
                valueRange = 32f..80f,
                colors = sliderColors(),
            )
        }

        SettingCard {
            Text("Pointer smoothness", style = MaterialTheme.typography.titleMedium, color = textColor)
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("Responsive", "Balanced", "Steady").forEachIndexed { i, label ->
                    ChoiceChip(
                        label = label,
                        selected = smoothing == i,
                        modifier = Modifier.weight(1f),
                    ) { AppSettings.setSmoothing(i) }
                }
            }
        }

        SettingCard {
            Text("Hold time", style = MaterialTheme.typography.titleMedium, color = textColor)
            Text("${holdMs} ms", color = Teal)
            Slider(
                value = holdMs.toFloat(),
                onValueChange = { AppSettings.setHoldMs(((it / 50f).roundToInt() * 50)) },
                valueRange = 300f..1000f,
                colors = sliderColors(),
            )
        }

        TextButton(
            onClick = { AppSettings.resetDefaults() },
            modifier = Modifier.align(Alignment.CenterHorizontally),
        ) { Text("Reset to defaults", color = SoftBlue) }

        TextButton(
            onClick = onDeveloper,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        ) { Text("Developer tools", color = MutedText) }
    }
}

@Composable
private fun sliderColors() = SliderDefaults.colors(
    thumbColor = Teal,
    activeTrackColor = Teal,
    inactiveTrackColor = CardBorder,
)

@Composable
private fun SwitchCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    SettingCard {
        SwitchRow(title, subtitle, checked, onChange)
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MutedText)
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = Teal, checkedThumbColor = Navy),
        )
    }
}

@Composable
private fun SettingCard(content: @Composable () -> Unit) {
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
    Spacer(Modifier.height(14.dp))
}

@Composable
private fun ChoiceChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(50)
    Text(
        label,
        color = if (selected) Teal else MutedText,
        fontSize = 13.sp,
        maxLines = 1,
        textAlign = TextAlign.Center,
        modifier = modifier
            .clip(shape)
            .background(
                if (selected) Teal.copy(alpha = 0.18f)
                else MaterialTheme.colorScheme.background
            )
            .border(1.5.dp, if (selected) Teal else CardBorder, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 10.dp),
    )
}