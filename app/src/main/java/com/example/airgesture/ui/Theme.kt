package com.example.airgesture.ui

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

/** True for the dark theme, false for the light theme. Screens redraw when it changes. */
object ThemeState {
    var dark by mutableStateOf(true)
}

// Always the same dark navy. Used for text on bright gradients and for the logo.
val Navy = Color(0xFF0B1220)

// These change with the theme
val AppBg: Color get() = if (ThemeState.dark) Color(0xFF0B1220) else Color(0xFFF4F7FB)
val AppBg2: Color get() = if (ThemeState.dark) Color(0xFF0E1A33) else Color(0xFFE6EDF8)
val CardBg: Color get() = if (ThemeState.dark) Color(0xFF141E33) else Color(0xFFFFFFFF)
val CardBorder: Color get() = if (ThemeState.dark) Color(0xFF22304D) else Color(0xFFD5DDEB)
val TextMain: Color get() = if (ThemeState.dark) Color.White else Color(0xFF0B1220)
val MutedText: Color get() = if (ThemeState.dark) Color(0xFF9AA7BD) else Color(0xFF5B6B85)

val Teal: Color get() = if (ThemeState.dark) Color(0xFF19D3C5) else Color(0xFF0E9F94)
val SoftBlue: Color get() = if (ThemeState.dark) Color(0xFF6C8CFF) else Color(0xFF4A68E0)
val Success: Color get() = if (ThemeState.dark) Color(0xFF3DDC97) else Color(0xFF1E9E6A)
val Warning: Color get() = if (ThemeState.dark) Color(0xFFFFB74D) else Color(0xFFC77700)
val Danger: Color get() = if (ThemeState.dark) Color(0xFFFF5C6C) else Color(0xFFD63A4A)

// The brand gradient stays bright in both themes
val BrandGradient = Brush.horizontalGradient(listOf(Color(0xFF19D3C5), Color(0xFF6C8CFF)))

val AppFont = FontFamily.Default

val AppTypography = Typography(
    headlineLarge = TextStyle(fontFamily = AppFont, fontWeight = FontWeight.SemiBold, fontSize = 30.sp),
    titleLarge = TextStyle(fontFamily = AppFont, fontWeight = FontWeight.SemiBold, fontSize = 22.sp),
    titleMedium = TextStyle(fontFamily = AppFont, fontWeight = FontWeight.Medium, fontSize = 17.sp),
    bodyLarge = TextStyle(fontFamily = AppFont, fontWeight = FontWeight.Normal, fontSize = 16.sp),
    bodyMedium = TextStyle(fontFamily = AppFont, fontWeight = FontWeight.Normal, fontSize = 14.sp),
    labelLarge = TextStyle(fontFamily = AppFont, fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
)

@Composable
fun AirGestureTheme(content: @Composable () -> Unit) {
    val dark = ThemeState.dark

    // Make the status bar and navigation bar icons readable on this background
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !dark
                controller.isAppearanceLightNavigationBars = !dark
            }
        }
    }

    val colors = if (dark) {
        darkColorScheme(
            primary = Teal,
            secondary = SoftBlue,
            background = AppBg,
            surface = CardBg,
            onPrimary = Navy,
            onBackground = TextMain,
            onSurface = TextMain,
        )
    } else {
        lightColorScheme(
            primary = Teal,
            secondary = SoftBlue,
            background = AppBg,
            surface = CardBg,
            onPrimary = Color.White,
            onBackground = TextMain,
            onSurface = TextMain,
        )
    }

    MaterialTheme(
        colorScheme = colors,
        typography = AppTypography,
        content = content,
    )
}