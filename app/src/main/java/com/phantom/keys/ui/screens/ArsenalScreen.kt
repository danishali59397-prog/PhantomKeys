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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EnhancedEncryption
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.phantom.keys.data.local.TextExpander
import com.phantom.keys.data.local.UserWord
import com.phantom.keys.data.prefs.PhantomSettings
import com.phantom.keys.data.repository.DecryptedVaultItem
import com.phantom.keys.ui.CipherLabState
import com.phantom.keys.ui.components.SculptedCard
import com.phantom.keys.ui.components.SectionEyebrow

@Composable
fun ArsenalScreen(
    settings: PhantomSettings,
    cipherLab: CipherLabState,
    vaultUnlocked: Boolean,
    vaultItems: List<DecryptedVaultItem>,
    expanders: List<TextExpander>,
    userWords: List<UserWord>,
    onSavePassphrase: (String) -> Unit,
    onClearPassphrase: () -> Unit,
    onCipherInputChange: (String) -> Unit,
    onRunCipherLab: (Boolean) -> Unit,
    onCopyText: (String) -> Unit,
    onSaveVaultPin: (String) -> Unit,
    onUnlockVault: (String) -> Boolean,
    onLockVault: () -> Unit,
    onAddVaultItem: (String, String, String) -> Unit,
    onDeleteVaultItem: (Long) -> Unit,
    onAddExpander: (String, String, String) -> Unit,
    onDeleteExpander: (Long) -> Unit,
    onAddWord: (String, String) -> Unit,
    onDeleteWord: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var passphraseInput by remember { mutableStateOf("") }
    var pinInput by remember { mutableStateOf("") }
    var vaultLabel by remember { mutableStateOf("") }
    var vaultContent by remember { mutableStateOf("") }
    var triggerInput by remember { mutableStateOf("") }
    var expansionInput by remember { mutableStateOf("") }
    var wordInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Crypto & Smart Arsenal", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Everything executes locally using Android Keystore & AES-256-GCM.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Inline AES-256-GCM Cipher Config + Lab
        item { SectionEyebrow("Inline AES-256-GCM Text Cipher") }
        item {
            SculptedCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            imageVector = Icons.Default.EnhancedEncryption,
                            contentDescription = null,
                            tint = if (settings.hasCipherPassphrase) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary
                        )
                        Text(
                            text = if (settings.hasCipherPassphrase) "Passphrase Sealed" else "Passphrase Required",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    if (settings.hasCipherPassphrase) {
                        TextButton(onClick = onClearPassphrase) {
                            Text("Clear", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = passphraseInput,
                    onValueChange = { passphraseInput = it },
                    label = { Text(if (settings.hasCipherPassphrase) "Rotate Passphrase" else "Set Cipher Passphrase (4+ chars)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("cipher_passphrase_input")
                )
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = {
                        onSavePassphrase(passphraseInput)
                        passphraseInput = ""
                    },
                    enabled = passphraseInput.length >= 4,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_passphrase_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Seal Passphrase Locally")
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text("Live Cipher Sandbox", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = cipherLab.input,
                    onValueChange = onCipherInputChange,
                    label = { Text("Plaintext or PK1:... token") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { onRunCipherLab(true) },
                        enabled = settings.hasCipherPassphrase && cipherLab.input.isNotBlank(),
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) { Text("Encrypt") }
                    OutlinedButton(
                        onClick = { onRunCipherLab(false) },
                        enabled = settings.hasCipherPassphrase && cipherLab.input.isNotBlank(),
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) { Text("Decrypt") }
                }
                if (cipherLab.error != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(cipherLab.error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                if (cipherLab.output.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
                            .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = cipherLab.output,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.weight(1f),
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                        IconButton(onClick = { onCopyText(cipherLab.output) }) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Copy output")
                        }
                    }
                }
            }
        }

        // Private Vault Manager
        item { SectionEyebrow("Locked Secret Clipboard Vault") }
        item {
            SculptedCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            imageVector = if (vaultUnlocked) Icons.Default.LockOpen else Icons.Default.Lock,
                            contentDescription = null,
                            tint = if (vaultUnlocked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = when {
                                !settings.hasVaultPin -> "No Vault PIN Set"
                                vaultUnlocked -> "Vault Unlocked"
                                else -> "Vault Locked"
                            },
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    if (vaultUnlocked) {
                        TextButton(onClick = onLockVault) { Text("Lock") }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) pinInput = it },
                    label = {
                        Text(
                            if (!settings.hasVaultPin) "Create Vault PIN (4–8 digits)"
                            else if (vaultUnlocked) "Change Vault PIN"
                            else "Enter PIN to Unlock"
                        )
                    },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("vault_pin_input")
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    if (settings.hasVaultPin && !vaultUnlocked) {
                        Button(
                            onClick = {
                                if (onUnlockVault(pinInput)) pinInput = ""
                            },
                            enabled = pinInput.length >= 4,
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text("Unlock Vault") }
                    }
                    OutlinedButton(
                        onClick = {
                            onSaveVaultPin(pinInput)
                            pinInput = ""
                        },
                        enabled = pinInput.length in 4..8,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("save_vault_pin_button")
                    ) { Text(if (settings.hasVaultPin) "Update PIN" else "Set PIN") }
                }

                if (vaultUnlocked) {
                    Spacer(modifier = Modifier.height(14.dp))
                    OutlinedTextField(
                        value = vaultLabel,
                        onValueChange = { vaultLabel = it },
                        label = { Text("Label (e.g. Private Link, Note)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = vaultContent,
                        onValueChange = { vaultContent = it },
                        label = { Text("Secret Snippet") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 3
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            onAddVaultItem(vaultLabel, vaultContent, "Note")
                            vaultLabel = ""
                            vaultContent = ""
                        },
                        enabled = vaultContent.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Encrypt & Store in Vault")
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    vaultItems.forEach { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                                .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                                Text(item.content, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                            IconButton(onClick = { onDeleteVaultItem(item.id) }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete vault snippet")
                            }
                        }
                    }
                }
            }
        }

        // Text Expanders
        item { SectionEyebrow("Custom Text Expanders") }
        item {
            SculptedCard {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = triggerInput,
                        onValueChange = { triggerInput = it },
                        label = { Text("/trigger") },
                        singleLine = true,
                        modifier = Modifier.weight(0.38f).testTag("expander_trigger_input")
                    )
                    OutlinedTextField(
                        value = expansionInput,
                        onValueChange = { expansionInput = it },
                        label = { Text("Expanded text") },
                        singleLine = true,
                        modifier = Modifier.weight(0.62f).testTag("expander_value_input")
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = {
                        onAddExpander(triggerInput, expansionInput, "")
                        triggerInput = ""
                        expansionInput = ""
                    },
                    enabled = triggerInput.isNotBlank() && expansionInput.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("add_expander_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Save Expander")
                }

                Spacer(modifier = Modifier.height(10.dp))
                expanders.forEach { exp ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                            .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(exp.trigger, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.tertiary, fontWeight = FontWeight.Bold)
                            Text(exp.expansion, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        IconButton(onClick = { onDeleteExpander(exp.id) }) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete expander")
                        }
                    }
                }
            }
        }

        // Personal Dictionary (English + Roman Urdu)
        item { SectionEyebrow("English + Roman Urdu Dictionary") }
        item {
            SculptedCard {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = wordInput,
                        onValueChange = { wordInput = it },
                        label = { Text("Add custom word") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            onAddWord(wordInput, "EN/UR")
                            wordInput = ""
                        },
                        enabled = wordInput.trim().length >= 2,
                        modifier = Modifier.height(52.dp)
                    ) { Text("Add") }
                }
                Spacer(modifier = Modifier.height(8.dp))
                if (userWords.isEmpty()) {
                    Text(
                        "Built-in offline English + Roman Urdu engine active. Words you type outside password fields appear here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    userWords.take(16).forEach { w ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${w.word}  •  ${w.frequency}x", style = MaterialTheme.typography.bodySmall)
                            IconButton(onClick = { onDeleteWord(w.id) }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Remove word", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
