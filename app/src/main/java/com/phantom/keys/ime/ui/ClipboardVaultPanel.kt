package com.phantom.keys.ime.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.phantom.keys.data.local.ClipboardEntry
import com.phantom.keys.data.repository.DecryptedVaultItem
import com.phantom.keys.ime.KeyboardPalette
import com.phantom.keys.ime.PhantomDisplayFont
import com.phantom.keys.ime.PhantomMonoFont
import kotlinx.coroutines.delay

@Composable
fun ClipboardVaultPanel(
    showVaultTab: Boolean,
    palette: KeyboardPalette,
    clipboardItems: List<ClipboardEntry>,
    vaultUnlocked: Boolean,
    vaultItems: List<DecryptedVaultItem>,
    hasVaultPin: Boolean,
    biometricEnabled: Boolean,
    pinError: String?,
    onSelectTab: (Boolean) -> Unit,
    onInsertText: (String) -> Unit,
    onTogglePin: (ClipboardEntry) -> Unit,
    onDeleteClip: (Long) -> Unit,
    onClearUnpinned: () -> Unit,
    onSubmitPin: (String) -> Unit,
    onTriggerBiometric: () -> Unit,
    onLockVault: () -> Unit,
    onSaveClipToVault: () -> Unit,
    onDeleteVaultItem: (Long) -> Unit,
    onOpenSettings: () -> Unit,
    onBackToKeys: () -> Unit,
    modifier: Modifier = Modifier
) {
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(showVaultTab, clipboardItems) {
        if (!showVaultTab && clipboardItems.any { it.expiresAt != null }) {
            while (true) {
                nowMs = System.currentTimeMillis()
                delay(1_000L)
            }
        }
    }

    val shape = RoundedCornerShape(10.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Tab switcher + Back
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PanelTabPill(
                label = "SMART CLIP (${clipboardItems.size})",
                active = !showVaultTab,
                palette = palette,
                modifier = Modifier.weight(1f),
                onClick = { onSelectTab(false) }
            )
            PanelTabPill(
                label = if (vaultUnlocked) "VAULT • OPEN" else "VAULT • LOCKED",
                active = showVaultTab,
                accentColor = if (vaultUnlocked) palette.shieldGreen else palette.accent,
                palette = palette,
                modifier = Modifier.weight(1f),
                onClick = { onSelectTab(true) }
            )
            Box(
                modifier = Modifier
                    .height(36.dp)
                    .clip(shape)
                    .background(palette.keySurface)
                    .border(0.75.dp, palette.keyBevelTop.copy(alpha = 0.4f), shape)
                    .clickable(onClick = onBackToKeys)
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Keyboard,
                    contentDescription = "Back to keys",
                    tint = palette.textPrimary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        if (!showVaultTab) {
            SmartClipboardBody(
                items = clipboardItems.filter { it.expiresAt == null || it.expiresAt > nowMs },
                nowMs = nowMs,
                palette = palette,
                onInsertText = onInsertText,
                onTogglePin = onTogglePin,
                onDeleteClip = onDeleteClip,
                onClearUnpinned = onClearUnpinned
            )
        } else {
            PrivateVaultBody(
                unlocked = vaultUnlocked,
                items = vaultItems,
                hasVaultPin = hasVaultPin,
                biometricEnabled = biometricEnabled,
                pinError = pinError,
                palette = palette,
                onSubmitPin = onSubmitPin,
                onTriggerBiometric = onTriggerBiometric,
                onLockVault = onLockVault,
                onSaveClipToVault = onSaveClipToVault,
                onInsertText = onInsertText,
                onDeleteVaultItem = onDeleteVaultItem,
                onOpenSettings = onOpenSettings
            )
        }
    }
}

@Composable
private fun SmartClipboardBody(
    items: List<ClipboardEntry>,
    nowMs: Long,
    palette: KeyboardPalette,
    onInsertText: (String) -> Unit,
    onTogglePin: (ClipboardEntry) -> Unit,
    onDeleteClip: (Long) -> Unit,
    onClearUnpinned: () -> Unit
) {
    val shape = RoundedCornerShape(10.dp)
    if (items.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
                .clip(shape)
                .background(palette.deckSurface)
                .border(0.75.dp, palette.divider, shape),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Default.ContentPaste,
                    contentDescription = null,
                    tint = palette.textSecondary.copy(alpha = 0.6f),
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Clipboard Vault Ready",
                    color = palette.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = PhantomDisplayFont
                )
                Text(
                    text = "OTPs auto-expire after 3 minutes",
                    color = palette.textSecondary,
                    fontSize = 11.sp,
                    fontFamily = PhantomMonoFont
                )
            }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(162.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                items(items, key = { it.id }) { entry ->
                    val remainingSec = entry.expiresAt?.let { ((it - nowMs) / 1000L).coerceAtLeast(0L) }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .background(palette.deckSurface)
                            .border(
                                0.75.dp,
                                when {
                                    entry.isOtp -> palette.warningAmber.copy(alpha = 0.6f)
                                    entry.isPinned -> palette.accent.copy(alpha = 0.55f)
                                    else -> palette.divider
                                },
                                shape
                            )
                            .clickable { onInsertText(entry.content) }
                            .padding(start = 10.dp, end = 4.dp, top = 7.dp, bottom = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.content.replace("\n", " "),
                                color = palette.textPrimary,
                                fontSize = 12.sp,
                                fontFamily = if (entry.isOtp) PhantomMonoFont else PhantomDisplayFont,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (entry.isOtp && remainingSec != null) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Timer,
                                        contentDescription = null,
                                        tint = palette.warningAmber,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    val mm = remainingSec / 60
                                    val ss = remainingSec % 60
                                    Text(
                                        text = "OTP • EXPIRES %d:%02d".format(mm, ss),
                                        color = palette.warningAmber,
                                        fontSize = 9.sp,
                                        fontFamily = PhantomMonoFont
                                    )
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .clickable { onTogglePin(entry) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (entry.isPinned) Icons.Default.PushPin else Icons.Outlined.PushPin,
                                contentDescription = if (entry.isPinned) "Unpin" else "Pin",
                                tint = if (entry.isPinned) palette.accent else palette.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .clickable { onDeleteClip(entry.id) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "Delete clip",
                                tint = palette.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Text(
                    text = "CLEAR UNPINNED",
                    color = palette.panicRed,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = PhantomMonoFont,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onClearUnpinned)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun PrivateVaultBody(
    unlocked: Boolean,
    items: List<DecryptedVaultItem>,
    hasVaultPin: Boolean,
    biometricEnabled: Boolean,
    pinError: String?,
    palette: KeyboardPalette,
    onSubmitPin: (String) -> Unit,
    onTriggerBiometric: () -> Unit,
    onLockVault: () -> Unit,
    onSaveClipToVault: () -> Unit,
    onInsertText: (String) -> Unit,
    onDeleteVaultItem: (Long) -> Unit,
    onOpenSettings: () -> Unit
) {
    val shape = RoundedCornerShape(10.dp)
    if (!unlocked) {
        var entered by remember { mutableStateOf("") }
        if (!hasVaultPin) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .clip(shape)
                    .background(palette.deckSurface)
                    .border(0.75.dp, palette.accent.copy(alpha = 0.5f), shape)
                    .clickable(onClick = onOpenSettings),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(16.dp)) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Configure Vault PIN",
                        color = palette.textPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = PhantomDisplayFont
                    )
                    Text(
                        text = "Tap to open Arsenal and lock private snippets with a PIN",
                        color = palette.textSecondary,
                        fontSize = 11.sp
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(palette.deckSurface)
                    .border(0.75.dp, palette.divider, shape)
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (entered.isEmpty()) "ENTER VAULT PIN" else "●".repeat(entered.length),
                        color = if (pinError != null) palette.panicRed else palette.accent,
                        fontSize = 13.sp,
                        letterSpacing = 3.sp,
                        fontFamily = PhantomMonoFont
                    )
                    if (pinError != null) {
                        Text(
                            text = pinError,
                            color = palette.panicRed,
                            fontSize = 10.sp,
                            fontFamily = PhantomMonoFont
                        )
                    }
                }

                val rows = listOf(
                    listOf("1", "2", "3", "4", "5"),
                    listOf("6", "7", "8", "9", "0")
                )
                rows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        row.forEach { digit ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(palette.keySurface)
                                    .border(0.75.dp, palette.keyBevelTop.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                                    .clickable {
                                        if (entered.length < 8) entered += digit
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = digit,
                                    color = palette.textPrimary,
                                    fontSize = 16.sp,
                                    fontFamily = PhantomMonoFont,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (biometricEnabled) {
                        Box(
                            modifier = Modifier
                                .height(38.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(palette.accentDim)
                                .border(0.75.dp, palette.accent.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                                .clickable(onClick = onTriggerBiometric)
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Fingerprint,
                                contentDescription = "Unlock with biometric",
                                tint = palette.accent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.keyModifierSurface)
                            .clickable { if (entered.isNotEmpty()) entered = entered.dropLast(1) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Backspace,
                            contentDescription = "Delete digit",
                            tint = palette.textPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1.8f)
                            .height(38.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.accent)
                            .clickable {
                                onSubmitPin(entered)
                                entered = ""
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "UNLOCK VAULT",
                            color = palette.onAccent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PhantomMonoFont
                        )
                    }
                }
            }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .clip(shape)
                        .background(palette.shieldGreen.copy(alpha = 0.14f))
                        .border(0.75.dp, palette.shieldGreen.copy(alpha = 0.5f), shape)
                        .clickable(onClick = onSaveClipToVault),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = palette.shieldGreen, modifier = Modifier.size(14.dp))
                        Text("SEAL CLIPBOARD", color = palette.shieldGreen, fontSize = 10.sp, fontFamily = PhantomMonoFont, fontWeight = FontWeight.SemiBold)
                    }
                }
                Box(
                    modifier = Modifier
                        .width(86.dp)
                        .height(34.dp)
                        .clip(shape)
                        .background(palette.panicRed.copy(alpha = 0.14f))
                        .border(0.75.dp, palette.panicRed.copy(alpha = 0.5f), shape)
                        .clickable(onClick = onLockVault),
                    contentAlignment = Alignment.Center
                ) {
                    Text("LOCK NOW", color = palette.panicRed, fontSize = 10.sp, fontFamily = PhantomMonoFont, fontWeight = FontWeight.SemiBold)
                }
            }

            if (items.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(145.dp)
                        .clip(shape)
                        .background(palette.deckSurface),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Vault empty • Add snippets in Arsenal or seal clipboard",
                        color = palette.textSecondary,
                        fontSize = 11.sp
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(145.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    items(items, key = { it.id }) { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(shape)
                                .background(palette.deckSurface)
                                .border(0.75.dp, palette.shieldGreen.copy(alpha = 0.35f), shape)
                                .clickable { onInsertText(item.content) }
                                .padding(start = 10.dp, end = 4.dp, top = 7.dp, bottom = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.label,
                                    color = palette.shieldGreen,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = PhantomMonoFont,
                                    maxLines = 1
                                )
                                Text(
                                    text = item.content.replace("\n", " "),
                                    color = palette.textPrimary,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .clickable { onDeleteVaultItem(item.id) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = "Delete vault item",
                                    tint = palette.textSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PanelTabPill(
    label: String,
    active: Boolean,
    palette: KeyboardPalette,
    modifier: Modifier = Modifier,
    accentColor: androidx.compose.ui.graphics.Color = palette.accent,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(9.dp)
    Box(
        modifier = modifier
            .height(36.dp)
            .clip(shape)
            .background(if (active) accentColor.copy(alpha = 0.16f) else palette.keyModifierSurface)
            .border(0.75.dp, if (active) accentColor else palette.divider, shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (active) accentColor else palette.textSecondary,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = PhantomMonoFont,
            maxLines = 1
        )
    }
}
