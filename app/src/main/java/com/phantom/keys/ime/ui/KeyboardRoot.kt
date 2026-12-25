package com.phantom.keys.ime.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.EnhancedEncryption
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.phantom.keys.data.prefs.OneHandedMode
import com.phantom.keys.data.prefs.PerformanceMode
import com.phantom.keys.ime.ImeUiState
import com.phantom.keys.ime.KeyboardController
import com.phantom.keys.ime.KeyboardPalette
import com.phantom.keys.ime.KeyboardPanel
import com.phantom.keys.ime.PhantomDisplayFont
import com.phantom.keys.ime.PhantomMonoFont
import com.phantom.keys.ime.paletteFor

@Composable
fun KeyboardRoot(
    state: ImeUiState,
    controller: KeyboardController,
    modifier: Modifier = Modifier
) {
    val palette = remember(state.settings.themeId) { paletteFor(state.settings.themeId) }
    val ultraMode = state.settings.performanceMode == PerformanceMode.ULTRA
    val ghostMode = state.settings.ghostModeEnabled
    var popupLabel by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(listOf(palette.chassisTop, palette.chassisBottom))
            )
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Precision Top Rim Divider
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(
                        if (ghostMode) palette.divider else palette.keyBevelTop.copy(alpha = 0.7f)
                    )
            )

            // Utility Bar
            UtilityBar(
                state = state,
                palette = palette,
                ghostMode = ghostMode,
                onToggleGhost = { controller.toggleGhostMode() },
                onToggleTrackpad = {
                    controller.setPanel(if (state.panel == KeyboardPanel.TRACKPAD) KeyboardPanel.KEYS else KeyboardPanel.TRACKPAD)
                },
                onToggleCipher = {
                    controller.setPanel(if (state.panel == KeyboardPanel.CIPHER) KeyboardPanel.KEYS else KeyboardPanel.CIPHER)
                },
                onToggleClipboard = {
                    controller.setPanel(if (state.panel == KeyboardPanel.CLIPBOARD || state.panel == KeyboardPanel.VAULT) KeyboardPanel.KEYS else KeyboardPanel.CLIPBOARD)
                },
                onToggleVault = {
                    controller.setPanel(if (state.panel == KeyboardPanel.VAULT) KeyboardPanel.KEYS else KeyboardPanel.VAULT)
                },
                onCycleOneHand = { controller.cycleOneHandedMode() },
                onOpenSettings = { controller.openCompanionApp() },
                onPanicNuke = { controller.triggerPanicNuke() }
            )

            // Dynamic Smart Strip (Shield / Status / Cipher Strip Decrypt / Math / Expander / EN+UR Suggestions)
            SmartStrip(
                state = state,
                palette = palette,
                ghostMode = ghostMode,
                onApplySuggestion = { controller.applySuggestion(it) },
                onApplyMath = { controller.applySmartResult(replaceExpression = true) },
                onApplyExpander = { controller.applyExpander(it) },
                onDecryptClip = { controller.decryptDetectedClipInStrip() },
                onInsertPlaintext = { plain ->
                    controller.insertDirectText(plain)
                    controller.dismissStripDecrypt()
                },
                onDismissDecrypt = { controller.dismissStripDecrypt() }
            )

            // Main Keyboard Area with optional One-Handed Side Rail
            Row(modifier = Modifier.fillMaxWidth()) {
                if (state.settings.oneHandedMode == OneHandedMode.RIGHT) {
                    OneHandedRail(
                        palette = palette,
                        onSwap = { controller.swapOneHandedSide() },
                        onExpand = { controller.cycleOneHandedMode() }
                    )
                }

                Box(modifier = Modifier.weight(1f)) {
                    AnimatedContent(
                        targetState = state.panel,
                        transitionSpec = {
                            if (ultraMode && !ghostMode) {
                                (fadeIn(tween(140)) + slideInVertically(tween(160)) { it / 8 }) togetherWith
                                    (fadeOut(tween(100)) + slideOutVertically(tween(120)) { it / 12 })
                            } else {
                                fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                            }
                        },
                        label = "keyboardPanelMorph"
                    ) { panel ->
                        val keyHeight = state.settings.keyHeightDp.dp
                        when (panel) {
                            KeyboardPanel.KEYS -> QwertyPanel(
                                palette = palette,
                                keyHeight = keyHeight,
                                showNumberRow = state.settings.showNumberRow,
                                shiftMode = state.shiftMode,
                                imeAction = state.imeAction,
                                ultraMode = ultraMode,
                                ghostMode = ghostMode,
                                showPopups = state.settings.showKeyPopups,
                                onKeyPress = { ch, applyShift -> controller.commitText(ch, applyShift) },
                                onShiftToggle = { controller.toggleShift() },
                                onBackspace = { controller.onBackspace() },
                                onDeleteWord = { controller.onDeletePreviousWord() },
                                onSpaceGlide = { steps -> controller.moveCursorHorizontal(steps) },
                                onEnter = { controller.onEnter() },
                                onOpenSymbols = { controller.setPanel(KeyboardPanel.SYMBOLS) },
                                onOpenEmoji = { controller.setPanel(KeyboardPanel.EMOJI) },
                                onShowPopup = { popupLabel = it }
                            )

                            KeyboardPanel.SYMBOLS, KeyboardPanel.SYMBOLS_EXTRA -> SymbolsPanel(
                                extraPage = panel == KeyboardPanel.SYMBOLS_EXTRA,
                                palette = palette,
                                keyHeight = keyHeight,
                                imeAction = state.imeAction,
                                ultraMode = ultraMode,
                                ghostMode = ghostMode,
                                onKeyPress = { ch -> controller.commitText(ch, applyShift = false) },
                                onBackspace = { controller.onBackspace() },
                                onEnter = { controller.onEnter() },
                                onToggleExtraPage = {
                                    controller.setPanel(
                                        if (panel == KeyboardPanel.SYMBOLS) KeyboardPanel.SYMBOLS_EXTRA else KeyboardPanel.SYMBOLS
                                    )
                                },
                                onBackToKeys = { controller.setPanel(KeyboardPanel.KEYS) }
                            )

                            KeyboardPanel.TRACKPAD -> TrackpadPanel(
                                palette = palette,
                                ultraMode = ultraMode,
                                ghostMode = ghostMode,
                                shiftSelectActive = state.shiftSelectActive,
                                onMoveHorizontal = { controller.moveCursorHorizontal(it) },
                                onMoveVertical = { controller.moveCursorVertical(it) },
                                onToggleShiftSelect = { controller.toggleShiftSelect() },
                                onSelectAll = { controller.performEditAction(android.R.id.selectAll, "Selected All") },
                                onCopy = { controller.performEditAction(android.R.id.copy, "Copied") },
                                onCut = { controller.performEditAction(android.R.id.cut, "Cut") },
                                onPaste = { controller.performEditAction(android.R.id.paste, "Pasted") },
                                onUndo = { controller.performUndo() },
                                onRedo = { controller.performRedo() },
                                onHome = { controller.moveToLineEdge(end = false) },
                                onEnd = { controller.moveToLineEdge(end = true) },
                                onBackToKeys = { controller.setPanel(KeyboardPanel.KEYS) }
                            )

                            KeyboardPanel.CIPHER -> CipherPanel(
                                state = state.cipherPreview,
                                hasPassphrase = state.settings.hasCipherPassphrase,
                                palette = palette,
                                onSetMode = { controller.setCipherMode(it) },
                                onReloadSource = { controller.loadCipherSourceFromEditorOrClipboard() },
                                onRunCipher = { controller.runInlineCipher() },
                                onInsertOutput = { controller.replaceOrInsertCipherOutput() },
                                onCopyOutput = { controller.copyToClipboard(it, "Cipher copied") },
                                onOpenSettings = { controller.openCompanionApp() },
                                onBackToKeys = { controller.setPanel(KeyboardPanel.KEYS) }
                            )

                            KeyboardPanel.CLIPBOARD, KeyboardPanel.VAULT -> ClipboardVaultPanel(
                                showVaultTab = panel == KeyboardPanel.VAULT,
                                palette = palette,
                                clipboardItems = state.clipboardItems,
                                vaultUnlocked = state.vaultUnlocked,
                                vaultItems = state.vaultItems,
                                hasVaultPin = state.settings.hasVaultPin,
                                biometricEnabled = state.settings.biometricVaultUnlock,
                                pinError = state.vaultPinError,
                                onSelectTab = { vault ->
                                    controller.setPanel(if (vault) KeyboardPanel.VAULT else KeyboardPanel.CLIPBOARD)
                                },
                                onInsertText = { controller.insertDirectText(it) },
                                onTogglePin = { controller.togglePinClipboard(it) },
                                onDeleteClip = { controller.deleteClipboard(it) },
                                onClearUnpinned = { controller.clearUnpinnedClipboard() },
                                onSubmitPin = { controller.attemptVaultPinUnlock(it) },
                                onTriggerBiometric = { controller.launchBiometricUnlock() },
                                onLockVault = { controller.lockVaultNow() },
                                onSaveClipToVault = { controller.saveSystemClipboardToVault() },
                                onDeleteVaultItem = { controller.deleteVaultEntry(it) },
                                onOpenSettings = { controller.openCompanionApp() },
                                onBackToKeys = { controller.setPanel(KeyboardPanel.KEYS) }
                            )

                            KeyboardPanel.EMOJI -> EmojiPanel(
                                palette = palette,
                                onEmojiTap = { controller.commitText(it, applyShift = false) },
                                onBackspace = { controller.onBackspace() },
                                onBackToKeys = { controller.setPanel(KeyboardPanel.KEYS) }
                            )
                        }
                    }
                }

                if (state.settings.oneHandedMode == OneHandedMode.LEFT) {
                    OneHandedRail(
                        palette = palette,
                        onSwap = { controller.swapOneHandedSide() },
                        onExpand = { controller.cycleOneHandedMode() }
                    )
                }
            }
        }

        // Tactile key-press preview popup (completely suppressed in Ghost Mode)
        if (popupLabel != null && !ghostMode && state.settings.showKeyPopups) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 6.dp)
                    .size(width = 48.dp, height = 40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.keySurfacePressed)
                    .border(1.dp, palette.accent, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = popupLabel.orEmpty(),
                    color = palette.accent,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = PhantomDisplayFont
                )
            }
        }
    }
}

@Composable
private fun UtilityBar(
    state: ImeUiState,
    palette: KeyboardPalette,
    ghostMode: Boolean,
    onToggleGhost: () -> Unit,
    onToggleTrackpad: () -> Unit,
    onToggleCipher: () -> Unit,
    onToggleClipboard: () -> Unit,
    onToggleVault: () -> Unit,
    onCycleOneHand: () -> Unit,
    onOpenSettings: () -> Unit,
    onPanicNuke: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(42.dp)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        UtilityIconBtn(
            icon = Icons.Default.VisibilityOff,
            description = "Ghost Typing Mode",
            active = ghostMode,
            activeColor = palette.warningAmber,
            palette = palette,
            onClick = onToggleGhost
        )
        UtilityIconBtn(
            icon = Icons.Default.TouchApp,
            description = "2D Trackpad",
            active = state.panel == KeyboardPanel.TRACKPAD,
            activeColor = palette.accent,
            palette = palette,
            onClick = onToggleTrackpad
        )
        UtilityIconBtn(
            icon = Icons.Default.EnhancedEncryption,
            description = "Inline AES-256-GCM Cipher",
            active = state.panel == KeyboardPanel.CIPHER,
            activeColor = palette.accent,
            palette = palette,
            onClick = onToggleCipher
        )
        UtilityIconBtn(
            icon = Icons.Default.ContentPaste,
            description = "Smart Clipboard",
            active = state.panel == KeyboardPanel.CLIPBOARD,
            activeColor = palette.accent,
            palette = palette,
            onClick = onToggleClipboard
        )
        UtilityIconBtn(
            icon = Icons.Default.Lock,
            description = "Private Vault",
            active = state.panel == KeyboardPanel.VAULT || state.vaultUnlocked,
            activeColor = if (state.vaultUnlocked) palette.shieldGreen else palette.accent,
            palette = palette,
            onClick = onToggleVault
        )
        UtilityIconBtn(
            icon = Icons.Default.OpenWith,
            description = "One-Handed Mode",
            active = state.settings.oneHandedMode != OneHandedMode.OFF,
            activeColor = palette.accent,
            palette = palette,
            onClick = onCycleOneHand
        )
        UtilityIconBtn(
            icon = Icons.Default.Settings,
            description = "PhantomKeys Control App",
            active = false,
            activeColor = palette.accent,
            palette = palette,
            onClick = onOpenSettings
        )
        if (state.settings.showPanicButtonOnBar) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(palette.panicRed.copy(alpha = 0.16f))
                    .border(0.75.dp, palette.panicRed.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                    .clickable(onClick = onPanicNuke),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteSweep,
                    contentDescription = "Panic Nuke: wipe clipboard and lock vault",
                    tint = palette.panicRed,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun UtilityIconBtn(
    icon: ImageVector,
    description: String,
    active: Boolean,
    activeColor: androidx.compose.ui.graphics.Color,
    palette: KeyboardPalette,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (active) activeColor.copy(alpha = 0.16f) else androidx.compose.ui.graphics.Color.Transparent)
            .border(
                width = if (active) 0.75.dp else 0.dp,
                color = if (active) activeColor.copy(alpha = 0.55f) else androidx.compose.ui.graphics.Color.Transparent,
                shape = RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = if (active) activeColor else palette.textSecondary,
            modifier = Modifier.size(19.dp)
        )
    }
}

@Composable
private fun SmartStrip(
    state: ImeUiState,
    palette: KeyboardPalette,
    ghostMode: Boolean,
    onApplySuggestion: (String) -> Unit,
    onApplyMath: () -> Unit,
    onApplyExpander: (com.phantom.keys.data.local.TextExpander) -> Unit,
    onDecryptClip: () -> Unit,
    onInsertPlaintext: (String) -> Unit,
    onDismissDecrypt: () -> Unit
) {
    val chipShape = RoundedCornerShape(8.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp)
            .background(palette.deckSurface)
            .border(width = 0.5.dp, color = palette.divider)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        when {
            state.statusBanner != null -> {
                Text(
                    text = state.statusBanner,
                    color = if (state.statusIsAlert) palette.panicRed else palette.shieldGreen,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.9.sp,
                    fontFamily = PhantomMonoFont,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            state.cipherPreview.stripDecryptedPreview != null -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = state.cipherPreview.stripDecryptedPreview,
                        color = palette.shieldGreen,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onInsertPlaintext(state.cipherPreview.stripDecryptedPreview) }
                    )
                    Text(
                        text = "INSERT",
                        color = palette.onAccent,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PhantomMonoFont,
                        modifier = Modifier
                            .clip(chipShape)
                            .background(palette.shieldGreen)
                            .clickable { onInsertPlaintext(state.cipherPreview.stripDecryptedPreview) }
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onDismissDecrypt),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Dismiss", tint = palette.textSecondary, modifier = Modifier.size(14.dp))
                    }
                }
            }

            state.smartResult != null -> {
                val res = state.smartResult
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(chipShape)
                        .clickable(onClick = onApplyMath),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Calculate, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                        Text(
                            text = res.displayResult,
                            color = palette.accent,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PhantomMonoFont
                        )
                        if (res.secondaryDisplay != null) {
                            Text(
                                text = "• ${res.secondaryDisplay}",
                                color = palette.textSecondary,
                                fontSize = 11.sp,
                                fontFamily = PhantomMonoFont
                            )
                        }
                    }
                    Text(
                        text = "TAP TO INSERT",
                        color = palette.onAccent,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PhantomMonoFont,
                        modifier = Modifier
                            .clip(chipShape)
                            .background(palette.accent)
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }

            state.matchingExpander != null -> {
                val exp = state.matchingExpander
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onApplyExpander(exp) },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.Bolt, contentDescription = null, tint = palette.warningAmber, modifier = Modifier.size(15.dp))
                        Text(
                            text = exp.trigger,
                            color = palette.warningAmber,
                            fontSize = 11.sp,
                            fontFamily = PhantomMonoFont,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = exp.expansion,
                            color = palette.textPrimary,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "EXPAND",
                        color = palette.onAccent,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PhantomMonoFont,
                        modifier = Modifier
                            .clip(chipShape)
                            .background(palette.warningAmber)
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }

            state.shieldState.isSensitiveField -> {
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.Shield, contentDescription = null, tint = palette.shieldGreen, modifier = Modifier.size(14.dp))
                    Text(
                        text = "${state.shieldState.reason ?: "Zero-Trace Shield"} • Learning & Clip Disabled",
                        color = palette.shieldGreen,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = PhantomMonoFont
                    )
                }
            }

            state.detectedCipherInClip != null -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onDecryptClip),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.EnhancedEncryption, contentDescription = null, tint = palette.accent, modifier = Modifier.size(14.dp))
                        Text(
                            text = "Encrypted message detected in clipboard",
                            color = palette.textPrimary,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "DECRYPT",
                        color = palette.onAccent,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PhantomMonoFont,
                        modifier = Modifier
                            .clip(chipShape)
                            .background(palette.accent)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            state.suggestions.isNotEmpty() && !ghostMode -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    state.suggestions.forEachIndexed { idx, word ->
                        if (idx > 0) {
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(16.dp)
                                    .background(palette.divider)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(30.dp)
                                .clip(chipShape)
                                .clickable { onApplySuggestion(word) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = word,
                                color = if (idx == 0) palette.textPrimary else palette.textSecondary,
                                fontSize = 13.sp,
                                fontWeight = if (idx == 0) FontWeight.SemiBold else FontWeight.Normal,
                                fontFamily = PhantomDisplayFont,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            else -> {
                Text(
                    text = if (ghostMode) "GHOST MODE • POPUPS & GLOW SUPPRESSED" else "PHANTOMKEYS • 100% OFFLINE • EN + ROMAN URDU",
                    color = palette.textSecondary.copy(alpha = 0.65f),
                    fontSize = 9.sp,
                    letterSpacing = 1.4.sp,
                    fontFamily = PhantomMonoFont,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }
    }
}

@Composable
private fun OneHandedRail(
    palette: KeyboardPalette,
    onSwap: () -> Unit,
    onExpand: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(42.dp)
            .padding(vertical = 12.dp, horizontal = 4.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(palette.keyModifierSurface)
                .border(0.75.dp, palette.divider, RoundedCornerShape(8.dp))
                .clickable(onClick = onSwap),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.SwapHoriz, contentDescription = "Swap hand side", tint = palette.textPrimary, modifier = Modifier.size(18.dp))
        }
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(palette.keyModifierSurface)
                .border(0.75.dp, palette.divider, RoundedCornerShape(8.dp))
                .clickable(onClick = onExpand),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.OpenInFull, contentDescription = "Expand full width", tint = palette.accent, modifier = Modifier.size(18.dp))
        }
    }
}
