package com.phantom.keys.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.phantom.keys.data.prefs.KeyboardThemeId
import com.phantom.keys.data.prefs.OneHandedMode
import com.phantom.keys.data.prefs.PerformanceMode
import com.phantom.keys.data.prefs.PhantomSettings
import com.phantom.keys.ime.paletteFor
import com.phantom.keys.ui.components.MiniKeyboardPreview
import com.phantom.keys.ui.components.SculptedCard
import com.phantom.keys.ui.components.SectionEyebrow
import com.phantom.keys.ui.components.TacticalSwitchRow
import kotlin.math.roundToInt

@Composable
fun VisualsScreen(
    settings: PhantomSettings,
    onSelectTheme: (KeyboardThemeId) -> Unit,
    onSelectPerfMode: (PerformanceMode) -> Unit,
    onKeyHeightChange: (Int) -> Unit,
    onNumberRowChange: (Boolean) -> Unit,
    onOneHandedChange: (OneHandedMode) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onHapticStrengthChange: (Float) -> Unit,
    onPopupsChange: (Boolean) -> Unit,
    onGhostDefaultChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Chassis & Performance",
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                text = "Changes sync instantaneously to the live keyboard engine.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Live Keyboard Preview
        item {
            MiniKeyboardPreview(
                themeId = settings.themeId,
                showNumberRow = settings.showNumberRow,
                oneHandedMode = settings.oneHandedMode,
                ghostMode = settings.ghostModeEnabled
            )
        }

        // Theme Picker
        item { SectionEyebrow("Sculpted Hardware Themes") }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                KeyboardThemeId.entries.forEach { theme ->
                    val palette = paletteFor(theme)
                    val selected = settings.themeId == theme
                    val shape = RoundedCornerShape(14.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .background(if (selected) palette.accentDim.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surface)
                            .border(
                                width = if (selected) 1.5.dp else 0.75.dp,
                                color = if (selected) palette.accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                shape = shape
                            )
                            .clickable { onSelectTheme(theme) }
                            .padding(14.dp)
                            .testTag("theme_${theme.name.lowercase()}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(palette.chassisBottom)
                                .border(2.dp, palette.accent, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(theme.displayName, style = MaterialTheme.typography.titleMedium)
                            Text(theme.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        // Dual-Mode Performance Engine
        item { SectionEyebrow("Adaptive Performance Engine") }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PerformanceMode.entries.forEach { mode ->
                    val selected = settings.performanceMode == mode
                    val shape = RoundedCornerShape(14.dp)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(shape)
                            .background(
                                if (selected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surface
                            )
                            .border(
                                width = if (selected) 1.5.dp else 0.75.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                shape = shape
                            )
                            .clickable { onSelectPerfMode(mode) }
                            .padding(14.dp)
                            .testTag("perf_${mode.name.lowercase()}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Speed,
                                contentDescription = null,
                                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = mode.badge,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(mode.displayName, style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(mode.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        // Layout & Ergonomics
        item { SectionEyebrow("Ergonomics & Tactile Feel") }
        item {
            SculptedCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Key Height", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Text("${settings.keyHeightDp}.dp", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
                Slider(
                    value = settings.keyHeightDp.toFloat(),
                    onValueChange = { onKeyHeightChange(it.roundToInt()) },
                    valueRange = 42f..62f,
                    modifier = Modifier.testTag("key_height_slider")
                )

                Spacer(modifier = Modifier.height(8.dp))
                Text("One-Handed Reach", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OneHandedMode.entries.forEach { mode ->
                        val active = settings.oneHandedMode == mode
                        val shape = RoundedCornerShape(10.dp)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(shape)
                                .background(if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
                                .border(1.dp, if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, shape)
                                .clickable { onOneHandedChange(mode) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                TacticalSwitchRow(
                    title = "Dedicated Number Row",
                    subtitle = "Pin digits 1–0 above QWERTY for faster entry",
                    checked = settings.showNumberRow,
                    onCheckedChange = onNumberRowChange
                )
                TacticalSwitchRow(
                    title = "Key Press Popups",
                    subtitle = "Automatically suppressed whenever Ghost Mode is active",
                    checked = settings.showKeyPopups,
                    onCheckedChange = onPopupsChange
                )
                TacticalSwitchRow(
                    title = "Ghost Typing Mode (Default)",
                    subtitle = "Anti-shoulder-surfing: zero popups, zero glow, stealth spacebar",
                    checked = settings.ghostModeEnabled,
                    onCheckedChange = onGhostDefaultChange
                )
                TacticalSwitchRow(
                    title = "Mechanical Haptics",
                    subtitle = "Distinct pulses for alpha, modifiers, trackpad & Panic Nuke",
                    checked = settings.hapticsEnabled,
                    onCheckedChange = onHapticsChange
                )
                if (settings.hapticsEnabled) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Haptic Strength", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${(settings.hapticStrength * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    Slider(
                        value = settings.hapticStrength,
                        onValueChange = onHapticStrengthChange,
                        valueRange = 0.2f..1.0f
                    )
                }
            }
        }
    }
}
