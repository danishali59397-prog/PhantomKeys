package com.phantom.keys.ime

import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.view.KeyEvent
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import com.example.MainActivity
import com.phantom.keys.data.local.ClipboardEntry
import com.phantom.keys.data.local.TextExpander
import com.phantom.keys.data.local.UserWord
import com.phantom.keys.data.prefs.OneHandedMode
import com.phantom.keys.data.prefs.PhantomSettings
import com.phantom.keys.data.repository.DecryptedVaultItem
import com.phantom.keys.data.repository.PhantomRepository
import com.phantom.keys.data.security.CryptoEngine
import com.phantom.keys.data.security.ZeroTrustGuard
import com.phantom.keys.engine.LocalDictionaryEngine
import com.phantom.keys.engine.MathAndUnitEngine
import com.phantom.keys.engine.SecretComboTracker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Orchestrates all InputConnection operations, offline smart engines, crypto actions,
 * secret combo detection, vault state, and Panic Nuke.
 */
class KeyboardController(
    private val context: Context,
    private val repository: PhantomRepository,
    private val haptics: HapticEngine,
    private val scope: CoroutineScope,
    private val connectionProvider: () -> InputConnection?
) {
    private val _uiState = MutableStateFlow(ImeUiState(settings = repository.prefs.settings.value))
    val uiState: StateFlow<ImeUiState> = _uiState.asStateFlow()

    private val comboTracker = SecretComboTracker()
    private var lastShiftTapMs = 0L
    private var statusClearJob: Job? = null
    private var cachedExpanders: List<TextExpander> = emptyList()
    private var cachedUserWords: List<UserWord> = emptyList()
    private var currentWordBuffer = StringBuilder()
    private var previousWord: String? = null

    init {
        scope.launch {
            repository.prefs.settings.collect { settings ->
                _uiState.update {
                    it.copy(
                        settings = settings,
                        showVaultPinSetupHint = !settings.hasVaultPin
                    )
                }
            }
        }
        scope.launch {
            repository.clipboardEntries.collect { items ->
                _uiState.update { it.copy(clipboardItems = items) }
            }
        }
        scope.launch {
            repository.expanders.collect { list ->
                cachedExpanders = list
                refreshStrip()
            }
        }
        scope.launch {
            repository.userWords.collect { list ->
                cachedUserWords = list
                refreshStrip()
            }
        }
        scope.launch {
            combine(repository.isVaultUnlocked, repository.rawVaultEntries) { unlocked, raw ->
                unlocked to if (unlocked) {
                    raw.mapNotNull { entry ->
                        repository.decryptVaultItem(entry)?.let { plain ->
                            DecryptedVaultItem(entry.id, entry.label, plain, entry.category, entry.createdAt)
                        }
                    }
                } else emptyList()
            }.collect { (unlocked, decrypted) ->
                _uiState.update {
                    it.copy(
                        vaultUnlocked = unlocked,
                        vaultItems = decrypted,
                        vaultPinError = if (unlocked) null else it.vaultPinError
                    )
                }
            }
        }
    }

    fun onStartInput(editorInfo: EditorInfo?) {
        val shield = ZeroTrustGuard.evaluate(editorInfo)
        val imeAction = (editorInfo?.imeOptions ?: 0) and EditorInfo.IME_MASK_ACTION
        currentWordBuffer.setLength(0)
        previousWord = null
        comboTracker.clear()

        // Inspect system clipboard for PK1 cipher token (never auto-records in sensitive fields)
        val clipText = repository.readSystemClipboardText()
        val cipherToken = if (clipText != null && !shield.isSensitiveField) {
            CryptoEngine.extractCipherToken(clipText)
        } else null

        if (clipText != null && !shield.blockClipboardCapture) {
            scope.launch {
                repository.purgeExpiredOtps()
                repository.recordClipboardText(clipText, blockedByShield = false)
            }
        }

        _uiState.update {
            it.copy(
                panel = KeyboardPanel.KEYS,
                shiftMode = ShiftMode.OFF,
                imeAction = imeAction,
                shieldState = shield,
                isPasswordField = shield.isSensitiveField,
                suggestions = emptyList(),
                smartResult = null,
                matchingExpander = null,
                detectedCipherInClip = cipherToken,
                shiftSelectActive = false,
                cipherPreview = it.cipherPreview.copy(stripDecryptedPreview = null)
            )
        }
        updateAutoCapitalize()
    }

    fun onFinishInput() {
        currentWordBuffer.setLength(0)
        comboTracker.clear()
        repository.lockVault()
        _uiState.update {
            it.copy(
                panel = KeyboardPanel.KEYS,
                vaultUnlocked = false,
                vaultItems = emptyList(),
                vaultPinError = null,
                shiftSelectActive = false,
                pressedKeyLabel = null
            )
        }
    }

    fun onClipboardChanged() {
        val shield = _uiState.value.shieldState
        val text = repository.readSystemClipboardText() ?: return
        val cipherToken = if (!shield.isSensitiveField) CryptoEngine.extractCipherToken(text) else null
        _uiState.update { it.copy(detectedCipherInClip = cipherToken) }

        if (!shield.blockClipboardCapture) {
            scope.launch {
                repository.purgeExpiredOtps()
                repository.recordClipboardText(text, blockedByShield = false)
            }
        }
    }

    fun setPanel(panel: KeyboardPanel) {
        haptic(HapticKind.MODIFIER)
        _uiState.update {
            it.copy(
                panel = panel,
                shiftSelectActive = if (panel == KeyboardPanel.TRACKPAD) it.shiftSelectActive else false,
                vaultPinError = null
            )
        }
        if (panel == KeyboardPanel.CLIPBOARD) {
            scope.launch { repository.purgeExpiredOtps() }
        }
        if (panel == KeyboardPanel.CIPHER) {
            loadCipherSourceFromEditorOrClipboard()
        }
    }

    fun toggleGhostMode() {
        val next = !_uiState.value.settings.ghostModeEnabled
        repository.prefs.setGhostModeEnabled(next)
        haptic(HapticKind.MODIFIER)
        showStatus(if (next) "Ghost Mode ON • Anti-Surf" else "Ghost Mode OFF", isAlert = false)
    }

    fun cycleOneHandedMode() {
        val next = when (_uiState.value.settings.oneHandedMode) {
            OneHandedMode.OFF -> OneHandedMode.RIGHT
            OneHandedMode.RIGHT -> OneHandedMode.LEFT
            OneHandedMode.LEFT -> OneHandedMode.OFF
        }
        repository.prefs.setOneHandedMode(next)
        haptic(HapticKind.MODIFIER)
    }

    fun swapOneHandedSide() {
        val next = when (_uiState.value.settings.oneHandedMode) {
            OneHandedMode.RIGHT -> OneHandedMode.LEFT
            OneHandedMode.LEFT -> OneHandedMode.RIGHT
            OneHandedMode.OFF -> OneHandedMode.RIGHT
        }
        repository.prefs.setOneHandedMode(next)
        haptic(HapticKind.MODIFIER)
    }

    fun toggleShift() {
        haptic(HapticKind.MODIFIER)
        val now = SystemClock.uptimeMillis()
        val state = _uiState.value
        val next = when {
            state.shiftMode == ShiftMode.LOCKED -> ShiftMode.OFF
            state.shiftMode == ShiftMode.ONCE && (now - lastShiftTapMs) < 350L -> ShiftMode.LOCKED
            state.shiftMode == ShiftMode.ONCE -> ShiftMode.OFF
            else -> ShiftMode.ONCE
        }
        lastShiftTapMs = now
        _uiState.update { it.copy(shiftMode = next) }
    }

    fun commitText(rawText: String, applyShift: Boolean = true) {
        val ic = connectionProvider() ?: return
        val state = _uiState.value
        val out = if (applyShift && state.shiftMode != ShiftMode.OFF && rawText.length == 1 && rawText[0].isLetter()) {
            rawText.uppercase()
        } else {
            rawText
        }

        haptic(if (out == " ") HapticKind.MODIFIER else HapticKind.ALPHA)
        ic.commitText(out, 1)

        // Reset one-shot shift after committing a letter
        if (applyShift && state.shiftMode == ShiftMode.ONCE && out.any { it.isLetter() }) {
            _uiState.update { it.copy(shiftMode = ShiftMode.OFF) }
        }

        // Check Secret App-Launch Combo
        if (state.settings.secretComboEnabled && state.settings.secretComboPackage.isNotBlank()) {
            if (comboTracker.onText(out, state.settings.secretComboSequence)) {
                val len = state.settings.secretComboSequence.length
                if (len > 0 && !state.shieldState.isSensitiveField) {
                    ic.deleteSurroundingText(len, 0)
                }
                launchSecretApp(state.settings.secretComboPackage, state.settings.secretComboAppLabel)
                return
            }
        }

        // Update word buffer for offline dictionary + expanders + learning
        if (out == " " || out == "\n") {
            val finishedWord = currentWordBuffer.toString()
            if (finishedWord.isNotEmpty()) {
                previousWord = finishedWord
                if (!state.shieldState.disableLearning && !finishedWord.startsWith("/")) {
                    scope.launch { repository.learnWord(finishedWord) }
                }
            }
            currentWordBuffer.setLength(0)
            if (out == " ") updateAutoCapitalize()
        } else if (out.length == 1 && (out[0].isLetter() || out[0] == '/' || out[0] == '\'' || out[0] == '-' || out[0].isDigit())) {
            currentWordBuffer.append(out)
        } else {
            currentWordBuffer.setLength(0)
        }

        refreshStrip()
    }

    fun onBackspace() {
        val ic = connectionProvider() ?: return
        haptic(HapticKind.ALPHA)
        comboTracker.onBackspace()

        val selected = ic.getSelectedText(0)
        if (!selected.isNullOrEmpty()) {
            ic.commitText("", 1)
        } else {
            ic.deleteSurroundingText(1, 0)
        }

        if (currentWordBuffer.isNotEmpty()) {
            currentWordBuffer.deleteCharAt(currentWordBuffer.length - 1)
        }
        refreshStrip()
    }

    fun onDeletePreviousWord() {
        val ic = connectionProvider() ?: return
        haptic(HapticKind.MODIFIER)
        val before = ic.getTextBeforeCursor(64, 0)?.toString().orEmpty()
        if (before.isEmpty()) return

        var idx = before.length
        while (idx > 0 && before[idx - 1].isWhitespace()) idx--
        while (idx > 0 && !before[idx - 1].isWhitespace()) idx--
        val count = before.length - idx
        if (count > 0) {
            ic.deleteSurroundingText(count, 0)
            currentWordBuffer.setLength(0)
            refreshStrip()
        }
    }

    fun onEnter() {
        val ic = connectionProvider() ?: return
        haptic(HapticKind.MODIFIER)
        val action = _uiState.value.imeAction
        val shouldPerformAction = action != EditorInfo.IME_ACTION_NONE && action != EditorInfo.IME_ACTION_UNSPECIFIED
        if (shouldPerformAction && ic.performEditorAction(action)) {
            currentWordBuffer.setLength(0)
            refreshStrip()
        } else {
            commitText("\n", applyShift = false)
        }
    }

    fun moveCursorHorizontal(steps: Int) {
        val ic = connectionProvider() ?: return
        if (steps == 0) return
        haptic(HapticKind.TRACKPAD_TICK)
        val keyCode = if (steps > 0) KeyEvent.KEYCODE_DPAD_RIGHT else KeyEvent.KEYCODE_DPAD_LEFT
        val meta = if (_uiState.value.shiftSelectActive) KeyEvent.META_SHIFT_ON else 0
        repeat(kotlin.math.abs(steps)) {
            sendKey(ic, keyCode, meta)
        }
    }

    fun moveCursorVertical(steps: Int) {
        val ic = connectionProvider() ?: return
        if (steps == 0) return
        haptic(HapticKind.TRACKPAD_TICK)
        val keyCode = if (steps > 0) KeyEvent.KEYCODE_DPAD_DOWN else KeyEvent.KEYCODE_DPAD_UP
        val meta = if (_uiState.value.shiftSelectActive) KeyEvent.META_SHIFT_ON else 0
        repeat(kotlin.math.abs(steps)) {
            sendKey(ic, keyCode, meta)
        }
    }

    fun toggleShiftSelect() {
        haptic(HapticKind.MODIFIER)
        _uiState.update { it.copy(shiftSelectActive = !it.shiftSelectActive) }
    }

    fun performEditAction(actionId: Int, label: String) {
        val ic = connectionProvider() ?: return
        haptic(HapticKind.MODIFIER)
        ic.performContextMenuAction(actionId)
        if (actionId == android.R.id.paste) {
            showStatus("Pasted", isAlert = false)
        } else {
            showStatus(label, isAlert = false)
        }
        refreshStrip()
    }

    fun performUndo() {
        val ic = connectionProvider() ?: return
        haptic(HapticKind.MODIFIER)
        sendKey(ic, KeyEvent.KEYCODE_Z, KeyEvent.META_CTRL_ON)
        showStatus("Undo", isAlert = false)
    }

    fun performRedo() {
        val ic = connectionProvider() ?: return
        haptic(HapticKind.MODIFIER)
        sendKey(ic, KeyEvent.KEYCODE_Z, KeyEvent.META_CTRL_ON or KeyEvent.META_SHIFT_ON)
        showStatus("Redo", isAlert = false)
    }

    fun moveToLineEdge(end: Boolean) {
        val ic = connectionProvider() ?: return
        haptic(HapticKind.MODIFIER)
        val meta = if (_uiState.value.shiftSelectActive) KeyEvent.META_SHIFT_ON else 0
        sendKey(ic, if (end) KeyEvent.KEYCODE_MOVE_END else KeyEvent.KEYCODE_MOVE_HOME, meta)
    }

    fun applySuggestion(word: String) {
        val ic = connectionProvider() ?: return
        haptic(HapticKind.ALPHA)
        val currentLen = currentWordBuffer.length
        if (currentLen > 0) {
            ic.deleteSurroundingText(currentLen, 0)
        }
        ic.commitText("$word ", 1)
        previousWord = word
        currentWordBuffer.setLength(0)
        if (!_uiState.value.shieldState.disableLearning) {
            scope.launch { repository.learnWord(word) }
        }
        refreshStrip()
    }

    fun applySmartResult(replaceExpression: Boolean = true) {
        val ic = connectionProvider() ?: return
        val result = _uiState.value.smartResult ?: return
        haptic(HapticKind.MODIFIER)
        if (replaceExpression) {
            ic.deleteSurroundingText(result.sourceExpression.length, 0)
            ic.commitText(result.insertValue, 1)
        } else {
            ic.commitText(result.insertValue, 1)
        }
        currentWordBuffer.setLength(0)
        _uiState.update { it.copy(smartResult = null) }
    }

    fun applyExpander(expander: TextExpander) {
        val ic = connectionProvider() ?: return
        haptic(HapticKind.MODIFIER)
        val before = ic.getTextBeforeCursor(24, 0)?.toString().orEmpty()
        val matchLen = expander.trigger.length
        if (before.endsWith(expander.trigger, ignoreCase = true)) {
            ic.deleteSurroundingText(matchLen, 0)
        } else if (currentWordBuffer.isNotEmpty()) {
            ic.deleteSurroundingText(currentWordBuffer.length, 0)
        }
        ic.commitText(expander.expansion, 1)
        currentWordBuffer.setLength(0)
        _uiState.update { it.copy(matchingExpander = null) }
    }

    fun insertDirectText(text: String) {
        val ic = connectionProvider() ?: return
        haptic(HapticKind.ALPHA)
        ic.commitText(text, 1)
    }

    fun triggerPanicNuke() {
        haptic(HapticKind.PANIC_NUKE)
        currentWordBuffer.setLength(0)
        previousWord = null
        comboTracker.clear()
        scope.launch {
            repository.executePanicNuke()
            _uiState.update {
                it.copy(
                    detectedCipherInClip = null,
                    smartResult = null,
                    matchingExpander = null,
                    suggestions = emptyList(),
                    vaultUnlocked = false,
                    vaultItems = emptyList(),
                    cipherPreview = CipherPreviewState()
                )
            }
            showStatus("PANIC NUKE • WIPED & LOCKED", isAlert = true)
        }
    }

    // Inline Cipher (AES-256-GCM)
    fun setCipherMode(encrypt: Boolean) {
        _uiState.update {
            it.copy(
                cipherPreview = it.cipherPreview.copy(
                    modeEncrypt = encrypt,
                    outputText = "",
                    errorText = null
                )
            )
        }
        loadCipherSourceFromEditorOrClipboard()
    }

    fun loadCipherSourceFromEditorOrClipboard() {
        val ic = connectionProvider()
        val selected = ic?.getSelectedText(0)?.toString()?.takeIf { it.isNotBlank() }
        val before = ic?.getTextBeforeCursor(240, 0)?.toString()?.takeIf { it.isNotBlank() }
        val clip = repository.readSystemClipboardText()

        val encrypt = _uiState.value.cipherPreview.modeEncrypt
        val source = if (encrypt) {
            selected ?: before ?: clip.orEmpty()
        } else {
            val fromClip = clip?.let { CryptoEngine.extractCipherToken(it) }
            val fromSel = selected?.let { CryptoEngine.extractCipherToken(it) }
            val fromBefore = before?.let { CryptoEngine.extractCipherToken(it) }
            fromSel ?: fromClip ?: fromBefore ?: clip.orEmpty()
        }
        _uiState.update {
            it.copy(cipherPreview = it.cipherPreview.copy(inputText = source, errorText = null))
        }
    }

    fun updateCipherInput(text: String) {
        _uiState.update {
            it.copy(cipherPreview = it.cipherPreview.copy(inputText = text, errorText = null))
        }
    }

    fun runInlineCipher() {
        val passphrase = repository.prefs.getCipherPassphrase()
        if (passphrase.isNullOrEmpty()) {
            haptic(HapticKind.ERROR)
            _uiState.update {
                it.copy(
                    cipherPreview = it.cipherPreview.copy(
                        errorText = "Set a Cipher Passphrase in PhantomKeys Companion first."
                    )
                )
            }
            return
        }

        val current = _uiState.value.cipherPreview
        scope.launch {
            val result = withContext(Dispatchers.Default) {
                if (current.modeEncrypt) {
                    CryptoEngine.encryptText(current.inputText, passphrase)
                } else {
                    CryptoEngine.decryptText(current.inputText, passphrase)
                }
            }
            result.onSuccess { output ->
                haptic(HapticKind.UNLOCK)
                _uiState.update {
                    it.copy(cipherPreview = it.cipherPreview.copy(outputText = output, errorText = null))
                }
            }.onFailure { err ->
                haptic(HapticKind.ERROR)
                _uiState.update {
                    it.copy(
                        cipherPreview = it.cipherPreview.copy(
                            outputText = "",
                            errorText = err.message ?: "Cipher failed • check passphrase"
                        )
                    )
                }
            }
        }
    }

    fun decryptDetectedClipInStrip() {
        val token = _uiState.value.detectedCipherInClip ?: return
        val passphrase = repository.prefs.getCipherPassphrase()
        if (passphrase.isNullOrEmpty()) {
            setPanel(KeyboardPanel.CIPHER)
            _uiState.update {
                it.copy(cipherPreview = it.cipherPreview.copy(modeEncrypt = false, inputText = token, errorText = "Set passphrase in Companion app."))
            }
            return
        }
        scope.launch {
            val res = withContext(Dispatchers.Default) { CryptoEngine.decryptText(token, passphrase) }
            res.onSuccess { plain ->
                haptic(HapticKind.UNLOCK)
                _uiState.update { it.copy(cipherPreview = it.cipherPreview.copy(stripDecryptedPreview = plain)) }
            }.onFailure {
                haptic(HapticKind.ERROR)
                showStatus("Wrong cipher passphrase", isAlert = true)
            }
        }
    }

    fun dismissStripDecrypt() {
        _uiState.update { it.copy(cipherPreview = it.cipherPreview.copy(stripDecryptedPreview = null)) }
    }

    fun replaceOrInsertCipherOutput() {
        val ic = connectionProvider() ?: return
        val output = _uiState.value.cipherPreview.outputText
        if (output.isBlank()) return
        haptic(HapticKind.MODIFIER)
        val selected = ic.getSelectedText(0)
        if (!selected.isNullOrEmpty()) {
            ic.commitText(output, 1)
        } else if (_uiState.value.cipherPreview.modeEncrypt) {
            val input = _uiState.value.cipherPreview.inputText
            val before = ic.getTextBeforeCursor(input.length + 2, 0)?.toString().orEmpty()
            if (input.isNotEmpty() && before.endsWith(input)) {
                ic.deleteSurroundingText(input.length, 0)
            }
            ic.commitText(output, 1)
        } else {
            ic.commitText(output, 1)
        }
        showStatus("Inserted cipher output", isAlert = false)
        setPanel(KeyboardPanel.KEYS)
    }

    fun copyToClipboard(text: String, notify: String = "Copied") {
        repository.copyToSystemClipboard(text)
        haptic(HapticKind.MODIFIER)
        showStatus(notify, isAlert = false)
    }

    // Clipboard & Vault
    fun togglePinClipboard(entry: ClipboardEntry) {
        haptic(HapticKind.ALPHA)
        scope.launch { repository.togglePinClipboard(entry) }
    }

    fun deleteClipboard(id: Long) {
        haptic(HapticKind.ALPHA)
        scope.launch { repository.deleteClipboard(id) }
    }

    fun clearUnpinnedClipboard() {
        haptic(HapticKind.MODIFIER)
        scope.launch {
            repository.clearUnpinnedClipboard()
            showStatus("Cleared clipboard history", isAlert = false)
        }
    }

    fun attemptVaultPinUnlock(pin: String) {
        if (!repository.prefs.settings.value.hasVaultPin) {
            haptic(HapticKind.ERROR)
            _uiState.update { it.copy(vaultPinError = "Create a Vault PIN in Companion App first.") }
            return
        }
        if (repository.prefs.verifyVaultPin(pin)) {
            haptic(HapticKind.UNLOCK)
            repository.unlockVault()
            _uiState.update { it.copy(vaultPinError = null) }
        } else {
            haptic(HapticKind.ERROR)
            _uiState.update { it.copy(vaultPinError = "Incorrect PIN") }
        }
    }

    fun lockVaultNow() {
        haptic(HapticKind.MODIFIER)
        repository.lockVault()
    }

    fun saveSystemClipboardToVault() {
        val clip = repository.readSystemClipboardText()
        if (clip.isNullOrBlank()) {
            showStatus("Clipboard is empty", isAlert = true)
            return
        }
        scope.launch {
            repository.saveVaultEntry(
                label = clip.take(24).replace("\n", " "),
                plainContent = clip,
                category = "Clip"
            ).onSuccess {
                haptic(HapticKind.UNLOCK)
                showStatus("Sealed in Vault", isAlert = false)
            }
        }
    }

    fun deleteVaultEntry(id: Long) {
        haptic(HapticKind.ALPHA)
        scope.launch { repository.deleteVaultEntry(id) }
    }

    fun launchBiometricUnlock() {
        haptic(HapticKind.MODIFIER)
        val intent = Intent(context, VaultUnlockActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
        }
        runCatching { context.startActivity(intent) }
    }

    fun openCompanionApp() {
        haptic(HapticKind.MODIFIER)
        val intent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    private fun launchSecretApp(packageName: String, label: String) {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
        if (launchIntent != null) {
            haptic(HapticKind.UNLOCK)
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(launchIntent)
            showStatus("Launched ${label.ifEmpty { packageName }}", isAlert = false)
        } else {
            haptic(HapticKind.ERROR)
            showStatus("Target app unavailable", isAlert = true)
        }
    }

    private fun refreshStrip() {
        val state = _uiState.value
        val ic = connectionProvider()
        val before = ic?.getTextBeforeCursor(64, 0)?.toString().orEmpty()

        // 1. Offline Math & Unit solver (=)
        val mathResult = MathAndUnitEngine.evaluateFromTrailingText(before)

        // 2. Text Expander trigger (/mail, /brb, etc.)
        val tailToken = before.substringAfterLast(' ').substringAfterLast('\n')
        val matchedExpander = if (tailToken.startsWith("/") && tailToken.length >= 2) {
            cachedExpanders.firstOrNull { it.trigger.equals(tailToken, ignoreCase = true) }
                ?: cachedExpanders.firstOrNull { it.trigger.startsWith(tailToken, ignoreCase = true) }
        } else null

        // 3. Offline English + Roman Urdu suggestions (disabled in password fields)
        val suggestions = if (state.shieldState.disableLearning || mathResult != null || matchedExpander != null) {
            emptyList()
        } else {
            LocalDictionaryEngine.suggest(
                currentWord = currentWordBuffer.toString(),
                previousWord = previousWord,
                userWords = cachedUserWords.map { it.word },
                limit = 3
            )
        }

        _uiState.update {
            it.copy(
                smartResult = mathResult,
                matchingExpander = matchedExpander,
                suggestions = suggestions
            )
        }
    }

    private fun updateAutoCapitalize() {
        val ic = connectionProvider() ?: return
        val state = _uiState.value
        if (state.isPasswordField || state.shiftMode == ShiftMode.LOCKED) return
        val before = ic.getTextBeforeCursor(4, 0)?.toString().orEmpty()
        val shouldCap = before.isEmpty() || before.endsWith(". ") || before.endsWith("! ") || before.endsWith("? ") || before.endsWith("\n")
        if (shouldCap && state.shiftMode == ShiftMode.OFF) {
            _uiState.update { it.copy(shiftMode = ShiftMode.ONCE) }
        }
    }

    private fun sendKey(ic: InputConnection, keyCode: Int, metaState: Int = 0) {
        val now = SystemClock.uptimeMillis()
        ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0, metaState))
        ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0, metaState))
    }

    private fun haptic(kind: HapticKind) {
        val s = _uiState.value.settings
        haptics.trigger(kind, s.hapticsEnabled, s.hapticStrength)
    }

    private fun showStatus(msg: String, isAlert: Boolean) {
        statusClearJob?.cancel()
        _uiState.update { it.copy(statusBanner = msg, statusIsAlert = isAlert) }
        statusClearJob = scope.launch {
            delay(2_200L)
            _uiState.update { it.copy(statusBanner = null, statusIsAlert = false) }
        }
    }
}
