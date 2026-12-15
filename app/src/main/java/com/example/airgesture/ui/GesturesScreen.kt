package com.example.airgesture.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** One screen for the two gesture tools: Live preview and Record. */
@Composable
fun GesturesScreen(onBack: () -> Unit) {
    var section by remember { mutableIntStateOf(0) }

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            listOf("Live preview", "Record").forEachIndexed { i, label ->
                val selected = section == i
                val shape = RoundedCornerShape(50)
                Box(
                    Modifier
                        .weight(1f)
                        .clip(shape)
                        .background(if (selected) Teal.copy(alpha = 0.18f) else CardBg)
                        .border(1.5.dp, if (selected) Teal else CardBorder, shape)
                        .clickable { section = i }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label,
                        color = if (selected) Teal else MutedText,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }

        Box(
            Modifier
                .weight(1f)
                .consumeWindowInsets(WindowInsets.statusBars)
        ) {
            if (section == 0) PreviewScreen(onBack) else RecordScreen(onBack)
        }
    }
}