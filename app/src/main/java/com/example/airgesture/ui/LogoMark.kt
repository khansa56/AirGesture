package com.example.airgesture.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The AirGesture+ logo: a gradient tile with a hand and a pointer dot. */
@Composable
fun LogoMark(size: Dp = 96.dp, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.28f))
            .background(Brush.linearGradient(listOf(Teal, SoftBlue))),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            Icons.Filled.PanTool,
            contentDescription = "AirGesture+",
            tint = Navy,
            modifier = Modifier.size(size * 0.5f),
        )
        // The pointer: a small dot with a ring, at the top right
        Canvas(Modifier.size(size)) {
            val c = Offset(this.size.width * 0.74f, this.size.height * 0.24f)
            drawCircle(Navy, radius = this.size.width * 0.045f, center = c)
            drawCircle(
                Navy.copy(alpha = 0.7f),
                radius = this.size.width * 0.09f,
                center = c,
                style = Stroke(width = this.size.width * 0.02f),
            )
        }
    }
}