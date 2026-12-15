package com.example.airgesture.ui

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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.airgesture.auth.UserProfile

@Composable
fun HomeScreen(
    user: UserProfile?,
    onSignOut: () -> Unit,
    onStart: (Mode) -> Unit,
) {
    var selected by remember { mutableStateOf(Mode.COMBINED) }
    val textColor = MaterialTheme.colorScheme.onBackground

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
    ) {
        // Profile
        val shape = RoundedCornerShape(20.dp)
        Row(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(CardBg)
                .border(1.dp, CardBorder, shape)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(BrandGradient),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    (user?.name?.firstOrNull() ?: 'G').uppercase(),
                    color = Navy,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    user?.name ?: "Guest",
                    color = textColor,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    if (user == null || user.isGuest) "Guest mode" else user.email,
                    color = MutedText,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            TextButton(onClick = onSignOut) {
                Text(
                    if (user == null || user.isGuest) "Sign in" else "Sign out",
                    color = Teal,
                )
            }
        }

        Spacer(Modifier.height(28.dp))
        Text("AirGesture+", style = MaterialTheme.typography.headlineLarge, color = textColor)
        Text("Touch-free control", style = MaterialTheme.typography.bodyLarge, color = MutedText)

        Spacer(Modifier.height(28.dp))
        Text("Choose a mode", style = MaterialTheme.typography.titleLarge, color = textColor)
        Spacer(Modifier.height(16.dp))

        Mode.values().forEach { mode ->
            ModeCard(mode, selected == mode) { selected = mode }
            Spacer(Modifier.height(14.dp))
        }

        Spacer(Modifier.height(12.dp))
        GradientButton("Start Controller", { onStart(selected) }, Modifier.fillMaxWidth())
    }
}