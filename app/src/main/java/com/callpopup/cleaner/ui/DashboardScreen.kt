package com.callpopup.cleaner.ui

import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import com.callpopup.cleaner.core.FeaturePreferences
import com.callpopup.cleaner.features.truecaller.TruecallerFeature

@Composable
fun PocketPilotApp() {
    val context = LocalContext.current
    var enabled by remember { mutableStateOf(TruecallerFeature.isEnabled(context)) }
    var permission by remember { mutableStateOf(TruecallerFeature.hasAccessibilityPermission(context)) }
    var darkMode by remember { mutableStateOf(FeaturePreferences.isEnabled(context, FeaturePreferences.DARK_THEME_KEY, true)) }
    var showSettings by remember { mutableStateOf(false) }

    BackHandler(enabled = showSettings) {
        showSettings = false
    }

    val colors = if (darkMode) darkColorScheme(
        primary = Color(0xFF62A0FF),
        secondary = Color(0xFF35D9E8),
        tertiary = Color(0xFFB18AFF),
        background = Color(0xFF080F22),
        surface = Color(0xFF111C34),
        surfaceVariant = Color(0xFF202D49),
        onBackground = Color(0xFFF3F6FF),
        onSurface = Color(0xFFF3F6FF),
        onSurfaceVariant = Color(0xFFB8C6DF)
    ) else lightColorScheme(
        primary = Color(0xFF2868D8),
        secondary = Color(0xFF008C9B),
        tertiary = Color(0xFF7551C8)
    )

    MaterialTheme(colorScheme = colors) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars)) {
                if (showSettings) {
                    SettingsScreen(
                        darkMode = darkMode,
                        onThemeChange = {
                            darkMode = it
                            FeaturePreferences.setEnabled(context, FeaturePreferences.DARK_THEME_KEY, it)
                        },
                        onBack = { showSettings = false }
                    )
                } else {
                    Column(
                        Modifier.fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("POCKETPILOT", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                                Text("Your phone, your controls.", style = MaterialTheme.typography.headlineSmall)
                            }
                            IconButton(onClick = { showSettings = true }) {
                                Icon(Icons.Rounded.Settings, contentDescription = "Settings")
                            }
                        }
                        AnimatedVisibility(true, enter = fadeIn() + slideInVertically()) {
                            Card(
                                shape = RoundedCornerShape(26.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Box(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(
                                    Color(0xFF1C4C9B), Color(0xFF142C5B), Color(0xFF20204C)
                                ))).padding(22.dp)) {
                                    Column {
                                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color(0xFF55E7F2))
                                        Spacer(Modifier.height(12.dp))
                                        Text("One hub. More control.", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                                        Text("Manage useful phone automations from one clean dashboard.", color = Color(0xFFD5E5FF))
                                        Spacer(Modifier.height(18.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color(0xFF65F0C1))
                                            Spacer(Modifier.width(8.dp))
                                            Text("1 feature available", color = Color.White)
                                        }
                                    }
                                }
                            }
                        }
                        Text("YOUR FEATURES", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                        FeatureCard(
                            title = "Truecaller Popup Cleaner",
                            subtitle = "Dismiss the after-call popup automatically.",
                            icon = Icons.Rounded.Call,
                            enabled = enabled,
                            status = if (!enabled) "Turned off" else if (permission) "Accessibility service connected" else "Needs Accessibility permission",
                            onToggle = { value ->
                                enabled = value
                                TruecallerFeature.setEnabled(context, value)
                                if (value && !permission) {
                                    context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                }
                            }
                        )
                        if (enabled && !permission) {
                            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                                Column(Modifier.padding(16.dp)) {
                                    Text("One more step", style = MaterialTheme.typography.titleMedium)
                                    Text("Enable PocketPilot in Android Accessibility settings to activate this feature.")
                                    TextButton(onClick = { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }) {
                                        Text("Open Accessibility settings")
                                    }
                                }
                            }
                        }
                        Text("More tools will appear here as separate modules.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(darkMode: Boolean, onThemeChange: (Boolean) -> Unit, onBack: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Surface(
            onClick = onBack,
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurface,
            tonalElevation = 2.dp
        ) {
            Row(
                Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                Text("Back", style = MaterialTheme.typography.labelLarge)
            }
        }
        Text("Settings", style = MaterialTheme.typography.headlineMedium)
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Row(
                Modifier.fillMaxWidth().padding(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Dark appearance", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text("Use the midnight PocketPilot theme.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(
                    checked = darkMode,
                    onCheckedChange = onThemeChange,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = MaterialTheme.colorScheme.primary,
                        uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                )
            }
        }
        Text("PocketPilot 2.1", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
