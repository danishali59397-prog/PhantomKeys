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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.phantom.keys.data.prefs.PhantomSettings
import com.phantom.keys.ui.ImeSetupStatus
import com.phantom.keys.ui.components.HeroBanner
import com.phantom.keys.ui.components.MiniKeyboardPreview
import com.phantom.keys.ui.components.SculptedCard
import com.phantom.keys.ui.components.SectionEyebrow

@Composable
fun StudioScreen(
    settings: PhantomSettings,
    setupStatus: ImeSetupStatus,
    clipboardCount: Int,
    expanderCount: Int,
    onOpenImeSettings: () -> Unit,
    onPickKeyboard: () -> Unit,
    onRefreshStatus: () -> Unit,
    onPanicNuke: () -> Unit,
    modifier: Modifier = Modifier
) {
    var sandboxText by remember { mutableStateOf("") }
    var passwordTest by remember { mutableStateOf("") }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { HeroBanner() }

        // Quick Status Telemetry Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricTile(
                    label = "ENGINE",
                    value = if (settings.performanceMode.name == "ULTRA") "120fps" else "60fps",
                    sub = settings.performanceMode.badge,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "CIPHER",
                    value = if (settings.hasCipherPassphrase) "ARMED" else "UNSET",
                    sub = "AES-256-GCM",
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "CLIPS",
                    value = clipboardCount.toString(),
                    sub = "$expanderCount expanders",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Step-by-Step IME Activation Guide
        item { SectionEyebrow("Activation Protocol") }
        item {
            SculptedCard(
                borderColor = if (setupStatus.isEnabled && setupStatus.isSelected) {
                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f)
                } else {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (setupStatus.isEnabled && setupStatus.isSelected) {
                            "PhantomKeys Active"
                        } else {
                            "Enable PhantomKeys"
                        },
                        style = MaterialTheme.typography.titleMedium
                    )
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Refresh keyboard status",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onRefreshStatus)
                            .padding(13.dp)
                            .testTag("refresh_ime_status")
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                SetupStepRow(
                    step = "STEP 01",
                    title = "Enable in Android Input Settings",
                    done = setupStatus.isEnabled
                )
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = onOpenImeSettings,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("enable_ime_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Keyboard, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(if (setupStatus.isEnabled) "Manage Input Methods" else "Enable PhantomKeys")
                }

                Spacer(modifier = Modifier.height(14.dp))
                SetupStepRow(
                    step = "STEP 02",
                    title = "Switch Default Keyboard",
                    done = setupStatus.isSelected
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onPickKeyboard,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("select_ime_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(if (setupStatus.isSelected) "Switch Keyboard" else "Select PhantomKeys")
                }
            }
        }

        // Live Preview + Typing Sandbox
        item { SectionEyebrow("Live Typing Sandbox") }
        item {
            SculptedCard {
                MiniKeyboardPreview(
                    themeId = settings.themeId,
                    showNumberRow = settings.showNumberRow,
                    oneHandedMode = settings.oneHandedMode,
                    ghostMode = settings.ghostModeEnabled
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = sandboxText,
                    onValueChange = { sandboxText = it },
                    label = { Text("Try: 4850*3=  |  10km=  |  37c=  |  /salam") },
                    placeholder = { Text("Tap here with PhantomKeys active...") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sandbox_input"),
                    minLines = 2
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = passwordTest,
                    onValueChange = { passwordTest = it },
                    label = { Text("Zero-Trace Password Field Test") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("password_shield_input")
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Focusing the password field automatically triggers Zero-Trace Shield (disables learning & clipboard capture).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Instant Panic Nuke Test
        item {
            SculptedCard(borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.55f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.error.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Security, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("1-Tap Panic Nuke", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Instantly wipes system clipboard, purges OTPs & locks Private Vault.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onPanicNuke,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("panic_nuke_button")
                ) {
                    Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(8.dp))
                    Text("Execute Panic Nuke")
                }
            }
        }
    }
}

@Composable
private fun MetricTile(label: String, value: String, sub: String, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), shape)
            .padding(12.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.height(4.dp))
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
    }
}

@Composable
private fun SetupStepRow(step: String, title: String, done: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = if (done) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (done) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
        Column {
            Text(
                text = step,
                style = MaterialTheme.typography.labelSmall,
                color = if (done) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
            )
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
