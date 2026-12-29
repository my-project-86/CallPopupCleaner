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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import com.callpopup.cleaner.core.FeaturePreferences
import com.callpopup.cleaner.features.truecaller.TruecallerFeature

@Composable
fun PocketPilotApp() {
    val context = LocalContext.current
    var afterCallEnabled by remember { mutableStateOf(TruecallerFeature.isEnabled(context)) }
    var spamEnabled by remember { mutableStateOf(FeaturePreferences.isEnabled(context, FeaturePreferences.SPAM_AGENT_KEY, false)) }
    var blockEnabled by remember { mutableStateOf(FeaturePreferences.isEnabled(context, FeaturePreferences.BLOCK_POPUP_KEY, true)) }
    var rapidoMuteEnabled by remember { mutableStateOf(FeaturePreferences.isEnabled(context, FeaturePreferences.RAPIDO_MUTE_KEY, false)) }
    var spamRunning by remember { mutableStateOf(FeaturePreferences.isEnabled(context, FeaturePreferences.SPAM_RUNNING_KEY, false)) }
    var spamPaused by remember { mutableStateOf(FeaturePreferences.isEnabled(context, FeaturePreferences.SPAM_PAUSED_KEY, false)) }
    var permission by remember { mutableStateOf(TruecallerFeature.hasAccessibilityPermission(context)) }
    var darkMode by remember { mutableStateOf(FeaturePreferences.isEnabled(context, FeaturePreferences.DARK_THEME_KEY, true)) }
    var showSettings by remember { mutableStateOf(false) }

    BackHandler(enabled = showSettings) { showSettings = false }

    PocketPilotTheme(darkTheme = darkMode) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars)) {
                if (showSettings) {
                    SettingsScreen(darkMode, onThemeChange = {
                        darkMode = it
                        FeaturePreferences.setEnabled(context, FeaturePreferences.DARK_THEME_KEY, it)
                    }, onBack = { showSettings = false })
                } else {
                    Column(
                        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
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
                            Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                Box(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(Color(0xFF8E3C09), Color(0xFFE87912), Color(0xFF173A61)))).padding(20.dp)) {
                                    Column {
                                        Icon(Icons.Rounded.AutoAwesome, null, tint = Color(0xFFFFD36B))
                                        Spacer(Modifier.height(10.dp))
                                        Text("One hub. More control.", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                                        Text("Manage your phone automations.", color = Color.White.copy(alpha = .88f))
                                        Spacer(Modifier.height(8.dp))
                                        Text("4 feature modules", color = Color.White, style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                        }
                        Text("YOUR FEATURES", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                        FeatureCard(
                            title = "After-Call Popup Cleaner",
                            subtitle = "Dismiss the popup after a call ends. Incoming-call popups stay visible.",
                            icon = Icons.Rounded.Call,
                            enabled = afterCallEnabled,
                            status = if (afterCallEnabled && permission) "Accessibility connected" else if (afterCallEnabled) "Needs Accessibility permission" else "Turned off",
                            onToggle = { v ->
                                afterCallEnabled = v
                                TruecallerFeature.setEnabled(context, v)
                                if (v && !permission) context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                            }
                        )
                        FeatureCard(
                            title = "Spam History Agent",
                            subtitle = "Clean entries from the selected Truecaller Spam filter.",
                            icon = Icons.Rounded.DeleteSweep,
                            enabled = spamEnabled,
                            status = if (!spamEnabled) "Turned off" else if (spamRunning && spamPaused) "Paused" else if (spamRunning) "Agent running · Spam filter required" else "Ready · 15-minute periodic mode",
                            onToggle = {
                                spamEnabled = it
                                FeaturePreferences.setEnabled(context, FeaturePreferences.SPAM_AGENT_KEY, it)
                                if (!it) {
                                    spamRunning = false; spamPaused = false
                                    FeaturePreferences.setEnabled(context, FeaturePreferences.SPAM_RUNNING_KEY, false)
                                    FeaturePreferences.setEnabled(context, FeaturePreferences.SPAM_PAUSED_KEY, false)
                                }
                            }
                        )
                        if (spamEnabled) {
                            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("Spam agent controls", style = MaterialTheme.typography.titleMedium)
                                    Text("Open Truecaller → Calls → Spam. Start the agent there. It only attempts cleanup when Android exposes the Spam filter as selected. UI automation can temporarily use the screen; pause it before interacting.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(modifier = Modifier.weight(1f), enabled = !spamRunning, onClick = {
                                            spamRunning = true; spamPaused = false
                                            FeaturePreferences.setEnabled(context, FeaturePreferences.SPAM_RUNNING_KEY, true)
                                            FeaturePreferences.setEnabled(context, FeaturePreferences.SPAM_PAUSED_KEY, false)
                                            val launch = context.packageManager.getLaunchIntentForPackage("com.truecaller")
                                            if (launch != null) context.startActivity(launch)
                                        }) { Text("Start") }
                                        OutlinedButton(modifier = Modifier.weight(1f), enabled = spamRunning && !spamPaused, onClick = {
                                            spamPaused = true
                                            FeaturePreferences.setEnabled(context, FeaturePreferences.SPAM_PAUSED_KEY, true)
                                        }) { Text("Pause") }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(modifier = Modifier.weight(1f), enabled = spamRunning && spamPaused, onClick = {
                                            spamPaused = false
                                            FeaturePreferences.setEnabled(context, FeaturePreferences.SPAM_PAUSED_KEY, false)
                                        }) { Text("Resume") }
                                        OutlinedButton(modifier = Modifier.weight(1f), enabled = spamRunning, onClick = {
                                            spamRunning = false; spamPaused = false
                                            FeaturePreferences.setEnabled(context, FeaturePreferences.SPAM_RUNNING_KEY, false)
                                            FeaturePreferences.setEnabled(context, FeaturePreferences.SPAM_PAUSED_KEY, false)
                                        }) { Text("Stop") }
                                    }
                                    Text("Safety: deletion is restricted to a selected Spam filter and visible rows. If Truecaller does not expose selection controls, the agent will stop without deleting.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                        FeatureCard(
                            title = "Block Popup Cleaner",
                            subtitle = "Dismiss both post-block confirmation sheets only.",
                            icon = Icons.Rounded.Shield,
                            enabled = blockEnabled,
                            status = if (blockEnabled) "Watching for post-block confirmation" else "Turned off",
                            onToggle = {
                                blockEnabled = it
                                FeaturePreferences.setEnabled(context, FeaturePreferences.BLOCK_POPUP_KEY, it)
                            }
                        )
                        FeatureCard(
                            title = "Rapido Reached Announcement Blocker",
                            subtitle = "Temporarily mutes media audio when the Reached action is detected, then restores your previous volume.",
                            icon = Icons.Rounded.VolumeOff,
                            enabled = rapidoMuteEnabled,
                            status = if (rapidoMuteEnabled) "Watching for Rapido Reached action · 5-second mute" else "Turned off",
                            onToggle = {
                                rapidoMuteEnabled = it
                                FeaturePreferences.setEnabled(context, FeaturePreferences.RAPIDO_MUTE_KEY, it)
                                if (it && !permission) context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                            }
                        )
                        if ((afterCallEnabled || blockEnabled || spamEnabled || rapidoMuteEnabled) && !permission) {
                            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                                Column(Modifier.padding(16.dp)) {
                                    Text("Accessibility permission required", style = MaterialTheme.typography.titleMedium)
                                    Text("Enable PocketPilot in Android Accessibility settings.")
                                    TextButton(onClick = { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }) { Text("Open Accessibility settings") }
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(darkMode: Boolean, onThemeChange: (Boolean) -> Unit, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Surface(onClick = onBack, shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
            Text("‹   Back", Modifier.padding(horizontal = 16.dp, vertical = 12.dp), style = MaterialTheme.typography.labelLarge)
        }
        Text("Settings", style = MaterialTheme.typography.headlineMedium)
        Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Dark appearance", style = MaterialTheme.typography.titleMedium)
                    Text("Use the matching navy, orange and blue PocketPilot theme.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                PocketPilotSwitch(checked = darkMode, onCheckedChange = onThemeChange)
            }
        }
        Text("PocketPilot 2.3", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
