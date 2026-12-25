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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.phantom.keys.data.prefs.PhantomSettings
import com.phantom.keys.ui.LaunchableApp
import com.phantom.keys.ui.components.AppDrawableIcon
import com.phantom.keys.ui.components.AppPickerDialog
import com.phantom.keys.ui.components.SculptedCard
import com.phantom.keys.ui.components.SectionEyebrow
import com.phantom.keys.ui.components.TacticalSwitchRow

@Composable
fun StealthScreen(
    settings: PhantomSettings,
    installedApps: List<LaunchableApp>,
    appsLoading: Boolean,
    onLoadApps: () -> Unit,
    onSaveCombo: (Boolean, String, String, String) -> Unit,
    onAutoExpireOtpChange: (Boolean) -> Unit,
    onPanicWipesHistoryChange: (Boolean) -> Unit,
    onShowPanicButtonChange: (Boolean) -> Unit,
    onBiometricVaultChange: (Boolean) -> Unit,
    onClearUnpinnedClipboard: () -> Unit,
    modifier: Modifier = Modifier
) {
    var comboSeq by remember(settings.secretComboSequence) { mutableStateOf(settings.secretComboSequence) }
    var selectedPkg by remember(settings.secretComboPackage) { mutableStateOf(settings.secretComboPackage) }
    var selectedLabel by remember(settings.secretComboAppLabel) { mutableStateOf(settings.secretComboAppLabel) }
    var showPicker by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { onLoadApps() }
    val matchedApp = remember(installedApps, selectedPkg) {
        installedApps.firstOrNull { it.packageName == selectedPkg }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Stealth & Zero-Trust", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Hardware-grade privacy invariants verified locally inside this build.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Zero-Trust Security Audit Card
        item { SectionEyebrow("Zero-Trust Architecture Audit") }
        item {
            SculptedCard(borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)) {
                AuditLine("android.permission.INTERNET", "STRIPPED • 100% OFFLINE")
                AuditLine("Cloud Backup & Transfer", "DISABLED (allowBackup=false)")
                AuditLine("Password / PIN / OTP Fields", "ZERO-TRACE SHIELD AUTO-ON")
                AuditLine("Vault Encryption", "ANDROID KEYSTORE AES-256-GCM")
                AuditLine("Vault Auto-Lock", "LOCKS IMMEDIATELY ON HIDE")
            }
        }

        // Secret App-Launch Combo
        item { SectionEyebrow("Secret App-Launch Combo") }
        item {
            SculptedCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.RocketLaunch, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column {
                        Text("Silent App Launcher", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Type your secret sequence anywhere on PhantomKeys to silently launch a chosen app.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = comboSeq,
                    onValueChange = { if (it.length <= 12) comboSeq = it },
                    label = { Text("Secret Key Sequence (e.g. *#*77)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("secret_combo_input")
                )
                Spacer(modifier = Modifier.height(10.dp))

                // Selected App Preview Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                        .border(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                        .clickable { showPicker = true }
                        .padding(12.dp)
                        .testTag("pick_secret_app_row"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (matchedApp != null) {
                        AppDrawableIcon(drawable = matchedApp.icon, contentDescription = matchedApp.label, sizeDp = 40)
                    } else {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Apps, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = selectedLabel.ifBlank { "Choose Installed App" },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = selectedPkg.ifBlank { "Tap to browse apps with icons" },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text("PICK", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { onSaveCombo(true, comboSeq, selectedPkg, selectedLabel) },
                        enabled = comboSeq.trim().length >= 3 && selectedPkg.isNotBlank(),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("arm_secret_combo_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text(if (settings.secretComboEnabled) "Update Combo" else "Arm Combo") }

                    if (settings.secretComboEnabled) {
                        OutlinedButton(
                            onClick = { onSaveCombo(false, comboSeq, selectedPkg, selectedLabel) },
                            modifier = Modifier.height(48.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) { Text("Disable") }
                    }
                }
            }
        }

        // Security & OTP Behavior Policies
        item { SectionEyebrow("Defense & Clipboard Policy") }
        item {
            SculptedCard {
                TacticalSwitchRow(
                    title = "Auto-Expire OTPs (3 min)",
                    subtitle = "Automatically deletes copied 4–8 digit verification codes",
                    checked = settings.autoExpireOtps,
                    onCheckedChange = onAutoExpireOtpChange
                )
                TacticalSwitchRow(
                    title = "Show Panic Nuke Button on Bar",
                    subtitle = "Keep 1-tap crimson nuke trigger visible on keyboard utility bar",
                    checked = settings.showPanicButtonOnBar,
                    onCheckedChange = onShowPanicButtonChange
                )
                TacticalSwitchRow(
                    title = "Panic Nuke Wipes Full History",
                    subtitle = "When enabled, Panic Nuke also wipes pinned & saved clipboard clips",
                    checked = settings.panicWipesClipboardHistory,
                    onCheckedChange = onPanicWipesHistoryChange
                )
                TacticalSwitchRow(
                    title = "Biometric Vault Unlock",
                    subtitle = "Allow fingerprint/face unlock alongside Vault PIN inside keyboard",
                    checked = settings.biometricVaultUnlock,
                    onCheckedChange = onBiometricVaultChange
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onClearUnpinnedClipboard,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Purge Unpinned Clipboard History")
                }
            }
        }
    }

    if (showPicker) {
        AppPickerDialog(
            apps = installedApps,
            loading = appsLoading,
            selectedPackage = selectedPkg,
            onSelect = { app ->
                selectedPkg = app.packageName
                selectedLabel = app.label
                showPicker = false
            },
            onDismiss = { showPicker = false }
        )
    }
}

@Composable
private fun AuditLine(label: String, status: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(16.dp)
            )
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
        }
        Text(
            text = status,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.secondary
        )
    }
}
