package com.phantom.keys.ui

import android.app.Application
import android.content.Intent
import android.content.pm.ResolveInfo
import android.graphics.drawable.Drawable
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.phantom.keys.PhantomApplication
import com.phantom.keys.data.local.ClipboardEntry
import com.phantom.keys.data.local.TextExpander
import com.phantom.keys.data.local.UserWord
import com.phantom.keys.data.prefs.KeyboardThemeId
import com.phantom.keys.data.prefs.OneHandedMode
import com.phantom.keys.data.prefs.PerformanceMode
import com.phantom.keys.data.prefs.PhantomSettings
import com.phantom.keys.data.repository.DecryptedVaultItem
import com.phantom.keys.data.security.CryptoEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class LaunchableApp(
    val label: String,
    val packageName: String,
    val icon: Drawable
)

data class ImeSetupStatus(
    val isEnabled: Boolean = false,
    val isSelected: Boolean = false
)

data class CipherLabState(
    val input: String = "",
    val output: String = "",
    val error: String? = null
)

class CompanionViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = (application as PhantomApplication).container.repository
    private val prefs = repo.prefs

    val settings: StateFlow<PhantomSettings> = prefs.settings
    val expanders: StateFlow<List<TextExpander>> = repo.expanders.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val userWords: StateFlow<List<UserWord>> = repo.userWords.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val clipboardEntries: StateFlow<List<ClipboardEntry>> = repo.clipboardEntries.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val vaultUnlocked: StateFlow<Boolean> = repo.isVaultUnlocked

    val vaultItems: StateFlow<List<DecryptedVaultItem>> = combine(
        repo.isVaultUnlocked,
        repo.rawVaultEntries
    ) { unlocked, raw ->
        if (!unlocked) emptyList()
        else raw.mapNotNull { e ->
            repo.decryptVaultItem(e)?.let { plain ->
                DecryptedVaultItem(e.id, e.label, plain, e.category, e.createdAt)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _setupStatus = MutableStateFlow(ImeSetupStatus())
    val setupStatus: StateFlow<ImeSetupStatus> = _setupStatus.asStateFlow()

    private val _installedApps = MutableStateFlow<List<LaunchableApp>>(emptyList())
    val installedApps: StateFlow<List<LaunchableApp>> = _installedApps.asStateFlow()

    private val _appsLoading = MutableStateFlow(false)
    val appsLoading: StateFlow<Boolean> = _appsLoading.asStateFlow()

    private val _cipherLab = MutableStateFlow(CipherLabState())
    val cipherLab: StateFlow<CipherLabState> = _cipherLab.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    init {
        refreshImeStatus()
        viewModelScope.launch { repo.purgeExpiredOtps() }
    }

    fun consumeToast() {
        _toastMessage.value = null
    }

    private fun postToast(msg: String) {
        _toastMessage.value = msg
    }

    fun refreshImeStatus() {
        val ctx = getApplication<Application>()
        val imm = ctx.getSystemService(InputMethodManager::class.java)
        val enabledList = imm?.enabledInputMethodList.orEmpty()
        val enabled = enabledList.any { it.packageName == ctx.packageName }
        val defaultIme = Settings.Secure.getString(ctx.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD).orEmpty()
        val selected = defaultIme.contains(ctx.packageName)
        _setupStatus.value = ImeSetupStatus(isEnabled = enabled, isSelected = selected)
    }

    fun openImeSettings() {
        val ctx = getApplication<Application>()
        val intent = Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { ctx.startActivity(intent) }
    }

    fun showImePicker() {
        val ctx = getApplication<Application>()
        val imm = ctx.getSystemService(InputMethodManager::class.java)
        imm?.showInputMethodPicker()
    }

    // Visuals & Performance
    fun setTheme(theme: KeyboardThemeId) = prefs.setTheme(theme)
    fun setPerformanceMode(mode: PerformanceMode) = prefs.setPerformanceMode(mode)
    fun setKeyHeight(dp: Int) = prefs.setKeyHeightDp(dp)
    fun setShowNumberRow(v: Boolean) = prefs.setShowNumberRow(v)
    fun setOneHandedMode(mode: OneHandedMode) = prefs.setOneHandedMode(mode)
    fun setHapticsEnabled(v: Boolean) = prefs.setHapticsEnabled(v)
    fun setHapticStrength(v: Float) = prefs.setHapticStrength(v)
    fun setShowKeyPopups(v: Boolean) = prefs.setShowKeyPopups(v)
    fun setGhostMode(v: Boolean) = prefs.setGhostModeEnabled(v)
    fun setAutoExpireOtps(v: Boolean) = prefs.setAutoExpireOtps(v)
    fun setPanicWipesHistory(v: Boolean) = prefs.setPanicWipesClipboardHistory(v)
    fun setBiometricVault(v: Boolean) = prefs.setBiometricVaultUnlock(v)
    fun setShowPanicButton(v: Boolean) = prefs.setShowPanicButtonOnBar(v)

    fun triggerPanicNuke() {
        viewModelScope.launch {
            repo.executePanicNuke()
            postToast("Panic Nuke complete • Clipboard wiped & Vault locked")
        }
    }

    // Inline Cipher
    fun saveCipherPassphrase(passphrase: String) {
        prefs.saveCipherPassphrase(passphrase)
            .onSuccess { postToast("AES-256-GCM passphrase sealed in Keystore") }
            .onFailure { postToast(it.message ?: "Invalid passphrase") }
    }

    fun clearCipherPassphrase() {
        prefs.clearCipherPassphrase()
        postToast("Cipher passphrase cleared")
    }

    fun updateCipherLabInput(text: String) {
        _cipherLab.update { it.copy(input = text, error = null) }
    }

    fun runCipherLab(encrypt: Boolean) {
        val pass = prefs.getCipherPassphrase()
        if (pass.isNullOrEmpty()) {
            _cipherLab.update { it.copy(error = "Set a cipher passphrase first") }
            return
        }
        val input = _cipherLab.value.input
        viewModelScope.launch {
            val res = withContext(Dispatchers.Default) {
                if (encrypt) CryptoEngine.encryptText(input, pass)
                else CryptoEngine.decryptText(input, pass)
            }
            res.onSuccess { out ->
                _cipherLab.update { it.copy(output = out, error = null) }
            }.onFailure { err ->
                _cipherLab.update { it.copy(output = "", error = err.message ?: "Cipher failed") }
            }
        }
    }

    fun copyToClipboard(text: String, msg: String = "Copied to clipboard") {
        repo.copyToSystemClipboard(text)
        postToast(msg)
    }

    // Vault PIN & Notes
    fun saveVaultPin(pin: String) {
        prefs.saveVaultPin(pin)
            .onSuccess {
                repo.unlockVault()
                postToast("Vault PIN set with salted PBKDF2-SHA256")
            }
            .onFailure { postToast(it.message ?: "PIN must be 4–8 digits") }
    }

    fun unlockVaultWithPin(pin: String): Boolean {
        return if (prefs.verifyVaultPin(pin)) {
            repo.unlockVault()
            postToast("Vault unlocked")
            true
        } else {
            postToast("Incorrect Vault PIN")
            false
        }
    }

    fun lockVault() {
        repo.lockVault()
        postToast("Vault locked")
    }

    fun addVaultItem(label: String, content: String, category: String) {
        viewModelScope.launch {
            repo.saveVaultEntry(label, content, category)
                .onSuccess { postToast("Encrypted & saved to Vault") }
                .onFailure { postToast(it.message ?: "Could not save item") }
        }
    }

    fun deleteVaultItem(id: Long) {
        viewModelScope.launch { repo.deleteVaultEntry(id) }
    }

    // Text Expanders
    fun addExpander(trigger: String, expansion: String, description: String) {
        viewModelScope.launch {
            repo.upsertExpander(trigger, expansion, description)
                .onSuccess { postToast("Expander saved") }
                .onFailure { postToast(it.message ?: "Could not save expander") }
        }
    }

    fun deleteExpander(id: Long) {
        viewModelScope.launch { repo.deleteExpander(id) }
    }

    // Personal Dictionary
    fun addUserWord(word: String, language: String) {
        viewModelScope.launch {
            repo.learnWord(word, language)
            postToast("Added '$word' to offline dictionary")
        }
    }

    fun deleteUserWord(id: Long) {
        viewModelScope.launch { repo.deleteUserWord(id) }
    }

    fun clearUnpinnedClipboard() {
        viewModelScope.launch {
            repo.clearUnpinnedClipboard()
            postToast("Cleared unpinned clipboard history")
        }
    }

    // Secret App-Launch Combo + Real Installed Apps Loader
    fun loadInstalledApps() {
        if (_installedApps.value.isNotEmpty() || _appsLoading.value) return
        _appsLoading.value = true
        viewModelScope.launch {
            val apps = withContext(Dispatchers.IO) {
                val pm = getApplication<Application>().packageManager
                val selfPkg = getApplication<Application>().packageName
                val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                val resolved: List<ResolveInfo> = pm.queryIntentActivities(intent, 0)
                resolved
                    .mapNotNull { info ->
                        val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                        if (pkg == selfPkg) return@mapNotNull null
                        LaunchableApp(
                            label = info.loadLabel(pm).toString(),
                            packageName = pkg,
                            icon = info.loadIcon(pm)
                        )
                    }
                    .distinctBy { it.packageName }
                    .sortedBy { it.label.lowercase() }
            }
            _installedApps.value = apps
            _appsLoading.value = false
        }
    }

    fun saveSecretCombo(enabled: Boolean, sequence: String, pkg: String, label: String) {
        if (enabled && sequence.trim().length < 3) {
            postToast("Secret combo needs at least 3 characters")
            return
        }
        prefs.saveSecretCombo(enabled, sequence, pkg, label)
        postToast(if (enabled) "Secret combo armed for $label" else "Secret combo disabled")
    }
}
