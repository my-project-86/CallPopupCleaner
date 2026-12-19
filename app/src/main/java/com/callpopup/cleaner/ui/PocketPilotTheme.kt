package com.callpopup.cleaner.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Navy = Color(0xFF080F22)
private val Blue = Color(0xFF62A0FF)
private val Cyan = Color(0xFF35D9E8)
private val DarkScheme = darkColorScheme(
    primary = Blue, secondary = Cyan, tertiary = Color(0xFFB18AFF),
    background = Navy, surface = Color(0xFF111C34),
    surfaceVariant = Color(0xFF202D49),
    onBackground = Color(0xFFF3F6FF), onSurface = Color(0xFFF3F6FF),
    onSurfaceVariant = Color(0xFFB8C6DF)
)
private val LightScheme = lightColorScheme(
    primary = Color(0xFF2868D8), secondary = Color(0xFF008C9B),
    tertiary = Color(0xFF7551C8),
    background = Color(0xFFF3F6FC), surface = Color.White
)

@Composable
fun PocketPilotTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) DarkScheme else LightScheme, content = content)
}
