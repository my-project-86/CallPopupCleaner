package com.callpopup.cleaner.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

@Composable
fun FeatureCard(
    title: String, subtitle: String, icon: ImageVector, enabled: Boolean,
    status: String, onToggle: (Boolean) -> Unit, modifier: Modifier = Modifier
) {
    val scale by animateFloatAsState(if (enabled) 1f else .985f, label = "cardScale")
    val accent by animateColorAsState(if (enabled) Color(0xFF35D9E8) else Color(0xFF8794AA), label = "accent")
    Card(
        modifier = modifier.fillMaxWidth().scale(scale),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 5.dp)
    ) {
        Row(Modifier.padding(17.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(52.dp).background(
                    Brush.linearGradient(listOf(accent.copy(alpha = .30f), Color(0xFF526CFF).copy(alpha = .18f))),
                    RoundedCornerShape(17.dp)
                ), contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(27.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(3.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Text(status, style = MaterialTheme.typography.labelSmall, color = accent)
            }
            Switch(
                checked = enabled,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = Color(0xFF1678E8),
                    checkedBorderColor = Color(0xFF35D9E8),
                    checkedIconColor = Color(0xFF1678E8),
                    uncheckedThumbColor = Color(0xFFE0E6F0),
                    uncheckedTrackColor = Color(0xFF34435E),
                    uncheckedBorderColor = Color(0xFF71809C),
                    uncheckedIconColor = Color(0xFF34435E)
                )
            )
        }
    }
}
