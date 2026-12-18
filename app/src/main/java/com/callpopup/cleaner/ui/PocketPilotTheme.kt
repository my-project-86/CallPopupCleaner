package com.callpopup.cleaner.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Navy = Color(0xFF080F22)
private val Blue = Color(0xFF4C8DFF)
private val Cyan = Color(0xFF35D9E8)
private val DarkScheme = darkColorScheme(
    primary = Blue, secondary = Cyan, tertiary = Color(0xFF9A7BFF),
    background = Navy, surface = Color(0xFF111C34),
    onBackground = Color(0xFFF3F6FF), onSurface = Color(0xFFF3F6FF)
)
private val LightScheme = lightColorScheme(
    primary = Color(0xFF2868D8), secondary = Color(0xFF008C9B),
    background = Color(0xFFF3F6FC), surface = Color.White
)

@Composable
fun PocketPilotTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) DarkScheme else LightScheme, content = content)
}
