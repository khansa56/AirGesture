package com.example.airgesture.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.airgesture.auth.UserProfile

enum class MainTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Filled.Home),
    VOICE("Voice", Icons.Filled.Mic),
    GESTURES("Gestures", Icons.Filled.PanTool),
    SETTINGS("Settings", Icons.Filled.Settings),
    HELP("Help", Icons.Filled.Info),
}

/** The main part of the app: the five screens with a bar at the bottom to switch between them. */
@Composable
fun MainShell(
    user: UserProfile?,
    onSignOut: () -> Unit,
    onStart: (Mode) -> Unit,
    onDeveloper: () -> Unit,
) {
    var tab by remember { mutableStateOf(MainTab.HOME) }
    val goHome = { tab = MainTab.HOME }

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Box(
            Modifier
                .weight(1f)
                .consumeWindowInsets(WindowInsets.navigationBars)
        ) {
            when (tab) {
                MainTab.HOME -> HomeScreen(user = user, onSignOut = onSignOut, onStart = onStart)
                MainTab.VOICE -> VoiceScreen(onBack = goHome)
                MainTab.GESTURES -> GesturesScreen(onBack = goHome)
                MainTab.SETTINGS -> SettingsScreen(onBack = goHome, onDeveloper = onDeveloper)
                MainTab.HELP -> InfoScreen(onBack = goHome)
            }
        }
        BottomBar(selected = tab, onSelect = { tab = it })
    }
}

@Composable
private fun BottomBar(selected: MainTab, onSelect: (MainTab) -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(CardBg)
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(CardBorder)
        )
        Row(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(vertical = 4.dp)
        ) {
            MainTab.values().forEach { t ->
                val on = t == selected
                Column(
                    Modifier
                        .weight(1f)
                        .clickable { onSelect(t) }
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        t.icon,
                        contentDescription = t.label,
                        tint = if (on) Teal else MutedText,
                        modifier = Modifier.size(24.dp),
                    )
                    Text(
                        t.label,
                        color = if (on) Teal else MutedText,
                        fontSize = 11.sp,
                    )
                }
            }
        }
    }
}