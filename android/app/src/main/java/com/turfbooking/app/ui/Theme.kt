package com.turfbooking.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object GameOnColors {
    val Background = Color(0xFFF4F7F5)
    val Surface = Color(0xFFFFFFFF)
    val Border = Color(0xFFE3E8E5)
    val Forest = Color(0xFF123D2B)
    val Green = Color(0xFF2E7D5B)
    val Lime = Color(0xFFDDF3A8)
    val Ink = Color(0xFF14231B)
    val Muted = Color(0xFF6B7871)
    val Accent = Color(0xFFFF5A3C)
    val Navy = Color(0xFF14305F)
    val LogoGreen = Color(0xFF3FA535)
}

@Composable
fun GameOnTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = GameOnColors.Forest,
            onPrimary = Color.White,
            background = GameOnColors.Background,
            surface = GameOnColors.Surface,
            onSurface = GameOnColors.Ink,
        ),
        content = content,
    )
}
