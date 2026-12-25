package com.phantom.keys.ime.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EnhancedEncryption
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.phantom.keys.ime.CipherPreviewState
import com.phantom.keys.ime.KeyboardPalette
import com.phantom.keys.ime.PhantomDisplayFont
import com.phantom.keys.ime.PhantomMonoFont

@Composable
fun CipherPanel(
    state: CipherPreviewState,
    hasPassphrase: Boolean,
    palette: KeyboardPalette,
    onSetMode: (Boolean) -> Unit,
    onReloadSource: () -> Unit,
    onRunCipher: () -> Unit,
    onInsertOutput: () -> Unit,
    onCopyOutput: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onBackToKeys: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(10.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Header + Mode Switcher
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CipherModePill(
                label = "ENCRYPT",
                active = state.modeEncrypt,
                palette = palette,
                modifier = Modifier.weight(1f),
                onClick = { onSetMode(true) }
            )
            CipherModePill(
                label = "DECRYPT",
                active = !state.modeEncrypt,
                palette = palette,
                modifier = Modifier.weight(1f),
                onClick = { onSetMode(false) }
            )
            Box(
                modifier = Modifier
                    .height(38.dp)
                    .clip(shape)
                    .background(palette.keySurface)
                    .border(0.75.dp, palette.keyBevelTop.copy(alpha = 0.45f), shape)
                    .clickable(onClick = onReloadSource)
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Reload text from editor or clipboard",
                    tint = palette.textPrimary,
                    modifier = Modifier.size(16.dp)
                )
            }
            Box(
                modifier = Modifier
                    .height(38.dp)
                    .clip(shape)
                    .background(palette.keySurface)
                    .border(0.75.dp, palette.keyBevelTop.copy(alpha = 0.45f), shape)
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

        // Source Buffer Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(palette.deckSurface)
                .border(0.75.dp, palette.divider, shape)
                .padding(10.dp)
        ) {
            Text(
                text = if (state.modeEncrypt) "SOURCE • SELECTION / FIELD / CLIP" else "CIPHER TOKEN • PK1:...",
                color = palette.textSecondary,
                fontSize = 9.sp,
                letterSpacing = 1.2.sp,
                fontFamily = PhantomMonoFont
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = state.inputText.ifBlank {
                    if (state.modeEncrypt) "Type or select a message, then tap Reload."
                    else "Copy a PK1:... message to decrypt inline."
                },
                color = if (state.inputText.isBlank()) palette.textSecondary else palette.textPrimary,
                fontSize = 12.sp,
                fontFamily = if (state.modeEncrypt) PhantomDisplayFont else PhantomMonoFont,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Passphrase missing callout OR Output Preview
        if (!hasPassphrase) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(palette.warningAmber.copy(alpha = 0.14f))
                    .border(0.75.dp, palette.warningAmber.copy(alpha = 0.5f), shape)
                    .clickable(onClick = onOpenSettings)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Passphrase Not Configured",
                        color = palette.warningAmber,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = PhantomDisplayFont
                    )
                    Text(
                        text = "Tap to set your local AES-256-GCM passphrase in Arsenal.",
                        color = palette.textSecondary,
                        fontSize = 11.sp
                    )
                }
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "Open settings",
                    tint = palette.warningAmber,
                    modifier = Modifier.size(18.dp)
                )
            }
        } else if (state.errorText != null) {
            Text(
                text = state.errorText,
                color = palette.panicRed,
                fontSize = 11.sp,
                fontFamily = PhantomMonoFont,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(palette.panicRed.copy(alpha = 0.12f))
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            )
        } else if (state.outputText.isNotBlank()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(palette.accentDim.copy(alpha = 0.55f))
                    .border(0.75.dp, palette.accent.copy(alpha = 0.6f), shape)
                    .padding(10.dp)
            ) {
                Text(
                    text = if (state.modeEncrypt) "AES-256-GCM OUTPUT" else "DECRYPTED PLAINTEXT",
                    color = palette.accent,
                    fontSize = 9.sp,
                    letterSpacing = 1.2.sp,
                    fontFamily = PhantomMonoFont
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = state.outputText,
                    color = palette.textPrimary,
                    fontSize = 12.sp,
                    fontFamily = if (state.modeEncrypt) PhantomMonoFont else PhantomDisplayFont,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Action Buttons
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1.3f)
                    .height(44.dp)
                    .clip(shape)
                    .background(palette.accent)
                    .clickable(enabled = hasPassphrase && state.inputText.isNotBlank(), onClick = onRunCipher),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (state.modeEncrypt) Icons.Default.EnhancedEncryption else Icons.Default.LockOpen,
                        contentDescription = null,
                        tint = palette.onAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (state.modeEncrypt) "ENCRYPT NOW" else "DECRYPT NOW",
                        color = palette.onAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PhantomMonoFont
                    )
                }
            }

            if (state.outputText.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(shape)
                        .background(palette.keySurface)
                        .border(0.75.dp, palette.accent.copy(alpha = 0.6f), shape)
                        .clickable(onClick = onInsertOutput),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (state.modeEncrypt) "REPLACE" else "INSERT",
                        color = palette.accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = PhantomMonoFont
                    )
                }
                Box(
                    modifier = Modifier
                        .height(44.dp)
                        .clip(shape)
                        .background(palette.keySurface)
                        .border(0.75.dp, palette.keyBevelTop.copy(alpha = 0.45f), shape)
                        .clickable { onCopyOutput(state.outputText) }
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = "Copy cipher output",
                        tint = palette.textPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CipherModePill(
    label: String,
    active: Boolean,
    palette: KeyboardPalette,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(9.dp)
    Box(
        modifier = modifier
            .height(38.dp)
            .clip(shape)
            .background(if (active) palette.accentDim else palette.keyModifierSurface)
            .border(
                0.75.dp,
                if (active) palette.accent else palette.keyBevelTop.copy(alpha = 0.35f),
                shape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (active) palette.accent else palette.textSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = PhantomMonoFont,
            letterSpacing = 1.sp
        )
    }
}
