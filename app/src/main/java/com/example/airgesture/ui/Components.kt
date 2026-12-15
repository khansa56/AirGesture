package com.example.airgesture.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

enum class Mode(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val colors: List<Color>,
) {
    HAND("Hand Only", "Control with pointer and gestures", Icons.Filled.PanTool, listOf(Color(0xFF19D3C5), Color(0xFF19D3C5))),
    VOICE("Voice Only", "Urdu and English voice commands", Icons.Filled.Mic, listOf(Color(0xFF6C8CFF), Color(0xFF6C8CFF))),
    COMBINED("Combined", "Hand and voice together", Icons.Filled.AutoAwesome, listOf(Color(0xFF19D3C5), Color(0xFF6C8CFF))),
}

@Composable
fun GradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Box(
        modifier
            .height(56.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(if (enabled) BrandGradient else SolidColor(CardBorder))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = Navy, style = MaterialTheme.typography.labelLarge)
    }
}

/** A mode card: just the icon and the name. */
@Composable
fun ModeCard(mode: Mode, selected: Boolean, onClick: () -> Unit) {
    val glow by animateFloatAsState(if (selected) 1f else 0f, tween(300), label = "glow")
    val scale by animateFloatAsState(if (selected) 1.02f else 1f, tween(300), label = "scale")
    val accent = mode.colors.first()
    val shape = RoundedCornerShape(20.dp)

    Row(
        Modifier
            .fillMaxWidth()
            .scale(scale)
            .clip(shape)
            .background(CardBg)
            .drawBehind {
                if (glow > 0f) {
                    drawRoundRect(
                        brush = Brush.radialGradient(
                            listOf(accent.copy(alpha = 0.28f * glow), Color.Transparent),
                            center = center,
                            radius = size.maxDimension,
                        ),
                        cornerRadius = CornerRadius(20.dp.toPx()),
                    )
                }
            }
            .border(
                1.5.dp,
                if (selected) Brush.horizontalGradient(mode.colors) else SolidColor(CardBorder),
                shape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(mode.colors.map { it.copy(alpha = 0.22f) })),
            contentAlignment = Alignment.Center,
        ) {
            Icon(mode.icon, contentDescription = null, tint = accent, modifier = Modifier.size(26.dp))
        }
        Spacer(Modifier.width(16.dp))
        Text(
            mode.title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
        )
        if (selected) Icon(Icons.Filled.CheckCircle, contentDescription = "Selected", tint = accent)
    }
}

@Composable
fun StatusChip(text: String, color: Color) {
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.15f))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(8.dp))
        Text(text, color = color, style = MaterialTheme.typography.bodyMedium)
    }
}