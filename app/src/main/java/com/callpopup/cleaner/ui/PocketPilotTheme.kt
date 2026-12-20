package com.callpopup.cleaner.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkScheme = darkColorScheme(
    primary = Color(0xFFFF9A24), onPrimary = Color(0xFF281300),
    secondary = Color(0xFF58C9F4), tertiary = Color(0xFFFFC45C),
    background = Color(0xFF080F22), surface = Color(0xFF111C34),
    surfaceVariant = Color(0xFF202D49), onBackground = Color(0xFFF3F6FF),
    onSurface = Color(0xFFF3F6FF), onSurfaceVariant = Color(0xFFB8C6DF),
    outline = Color(0xFF71809C)
)
private val LightScheme = lightColorScheme(
    primary = Color(0xFFB95A08), onPrimary = Color.White,
    secondary = Color(0xFF087EAA), tertiary = Color(0xFFB47712),
    background = Color(0xFFF5F7FB), surface = Color.White,
    surfaceVariant = Color(0xFFE8EEF7), outline = Color(0xFF8796AC)
)

@Composable
fun PocketPilotTheme(darkTheme: Boolean = true, content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (darkTheme) DarkScheme else LightScheme, content = content)
}
