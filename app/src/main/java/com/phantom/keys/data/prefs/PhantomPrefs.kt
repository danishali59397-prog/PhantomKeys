package com.phantom.keys.data.prefs

import android.content.Context
import android.content.SharedPreferences
import com.phantom.keys.data.security.CryptoEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class KeyboardThemeId(val displayName: String, val subtitle: String) {
    OBSIDIAN_MONOLITH("Obsidian Monolith", "Deep void carbon with electric cyan bevels"),
    BRUSHED_TITANIUM("Brushed Titanium", "Machined graphite glass with amber-gold rim"),
    AMOLED_STEALTH("AMOLED Stealth", "True zero-pixel OLED with phosphor green")
}

enum class PerformanceMode(val displayName: String, val badge: String, val subtitle: String) {
    LITE("Lite Mode", "4GB • 60fps", "Minimal layers, instant pop-up, zero overhead"),
    ULTRA("Ultra Mode", "8GB+ • 120fps", "Rich bevel depth, rim light & spring physics")
}

enum class OneHandedMode(val label: String) {
    OFF("Full"),
    LEFT("Left"),
    RIGHT("Right")
}

data class PhantomSettings(
    val themeId: KeyboardThemeId = KeyboardThemeId.OBSIDIAN_MONOLITH,
    val performanceMode: PerformanceMode = PerformanceMode.ULTRA,
    val keyHeightDp: Int = 50,
    val showNumberRow: Boolean = true,
    val oneHandedMode: OneHandedMode = OneHandedMode.OFF,
    val hapticsEnabled: Boolean = true,
    val hapticStrength: Float = 0.85f,
    val showKeyPopups: Boolean = true,
    val ghostModeEnabled: Boolean = false,
    val autoExpireOtps: Boolean = true,
    val panicWipesClipboardHistory: Boolean = false,
    val biometricVaultUnlock: Boolean = true,
    val hasCipherPassphrase: Boolean = false,
    val hasVaultPin: Boolean = false,
    val secretComboEnabled: Boolean = false,
    val secretComboSequence: String = "",
    val secretComboPackage: String = "",
    val secretComboAppLabel: String = "",
    val showPanicButtonOnBar: Boolean = true
)

class PhantomPrefs(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(readSettings())
    val settings: StateFlow<PhantomSettings> = _settings.asStateFlow()

    private fun readSettings(): PhantomSettings {
        val theme = runCatching {
            KeyboardThemeId.valueOf(prefs.getString(KEY_THEME, null) ?: KeyboardThemeId.OBSIDIAN_MONOLITH.name)
        }.getOrDefault(KeyboardThemeId.OBSIDIAN_MONOLITH)

        val perf = runCatching {
            PerformanceMode.valueOf(prefs.getString(KEY_PERF, null) ?: PerformanceMode.ULTRA.name)
        }.getOrDefault(PerformanceMode.ULTRA)

        val oneHand = runCatching {
            OneHandedMode.valueOf(prefs.getString(KEY_ONE_HAND, null) ?: OneHandedMode.OFF.name)
        }.getOrDefault(OneHandedMode.OFF)

        return PhantomSettings(
            themeId = theme,
            performanceMode = perf,
            keyHeightDp = prefs.getInt(KEY_HEIGHT_DP, 50).coerceIn(42, 62),
            showNumberRow = prefs.getBoolean(KEY_NUMBER_ROW, true),
            oneHandedMode = oneHand,
            hapticsEnabled = prefs.getBoolean(KEY_HAPTICS, true),
            hapticStrength = prefs.getFloat(KEY_HAPTIC_STRENGTH, 0.85f).coerceIn(0.2f, 1.0f),
            showKeyPopups = prefs.getBoolean(KEY_POPUPS, true),
            ghostModeEnabled = prefs.getBoolean(KEY_GHOST, false),
            autoExpireOtps = prefs.getBoolean(KEY_AUTO_EXPIRE_OTP, true),
            panicWipesClipboardHistory = prefs.getBoolean(KEY_PANIC_WIPES_HISTORY, false),
            biometricVaultUnlock = prefs.getBoolean(KEY_BIOMETRIC_VAULT, true),
            hasCipherPassphrase = !prefs.getString(KEY_CIPHER_SEALED, null).isNullOrEmpty(),
            hasVaultPin = !prefs.getString(KEY_VAULT_PIN_HASH, null).isNullOrEmpty(),
            secretComboEnabled = prefs.getBoolean(KEY_COMBO_ENABLED, false),
            secretComboSequence = prefs.getString(KEY_COMBO_SEQ, "").orEmpty(),
            secretComboPackage = prefs.getString(KEY_COMBO_PKG, "").orEmpty(),
            secretComboAppLabel = prefs.getString(KEY_COMBO_LABEL, "").orEmpty(),
            showPanicButtonOnBar = prefs.getBoolean(KEY_PANIC_BAR_BTN, true)
        )
    }

    private fun refresh() {
        _settings.value = readSettings()
    }

    fun setTheme(theme: KeyboardThemeId) {
        prefs.edit().putString(KEY_THEME, theme.name).apply()
        refresh()
    }

    fun setPerformanceMode(mode: PerformanceMode) {
        prefs.edit().putString(KEY_PERF, mode.name).apply()
        refresh()
    }

    fun setKeyHeightDp(heightDp: Int) {
        prefs.edit().putInt(KEY_HEIGHT_DP, heightDp.coerceIn(42, 62)).apply()
        refresh()
    }

    fun setShowNumberRow(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_NUMBER_ROW, enabled).apply()
        refresh()
    }

    fun setOneHandedMode(mode: OneHandedMode) {
        prefs.edit().putString(KEY_ONE_HAND, mode.name).apply()
        refresh()
    }

    fun setHapticsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_HAPTICS, enabled).apply()
        refresh()
    }

    fun setHapticStrength(strength: Float) {
        prefs.edit().putFloat(KEY_HAPTIC_STRENGTH, strength.coerceIn(0.2f, 1.0f)).apply()
        refresh()
    }

    fun setShowKeyPopups(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_POPUPS, enabled).apply()
        refresh()
    }

    fun setGhostModeEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_GHOST, enabled).apply()
        refresh()
    }

    fun setAutoExpireOtps(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_EXPIRE_OTP, enabled).apply()
        refresh()
    }

    fun setPanicWipesClipboardHistory(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_PANIC_WIPES_HISTORY, enabled).apply()
        refresh()
    }

    fun setBiometricVaultUnlock(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BIOMETRIC_VAULT, enabled).apply()
        refresh()
    }

    fun setShowPanicButtonOnBar(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_PANIC_BAR_BTN, enabled).apply()
        refresh()
    }

    fun saveCipherPassphrase(passphrase: String): Result<Unit> = runCatching {
        require(passphrase.length >= 4) { "Passphrase must be at least 4 characters" }
        val sealed = CryptoEngine.sealLocal(passphrase)
        prefs.edit().putString(KEY_CIPHER_SEALED, sealed).apply()
        refresh()
    }

    fun getCipherPassphrase(): String? {
        val sealed = prefs.getString(KEY_CIPHER_SEALED, null) ?: return null
        return CryptoEngine.unsealLocal(sealed).getOrNull()
    }

    fun clearCipherPassphrase() {
        prefs.edit().remove(KEY_CIPHER_SEALED).apply()
        refresh()
    }

    fun saveVaultPin(pin: String): Result<Unit> = runCatching {
        require(pin.length in 4..8 && pin.all { it.isDigit() }) { "PIN must be 4–8 digits" }
        val salt = CryptoEngine.generateSaltBase64()
        val hash = CryptoEngine.hashSecret(pin, salt)
        prefs.edit()
            .putString(KEY_VAULT_PIN_SALT, salt)
            .putString(KEY_VAULT_PIN_HASH, hash)
            .apply()
        refresh()
    }

    fun verifyVaultPin(pin: String): Boolean {
        val salt = prefs.getString(KEY_VAULT_PIN_SALT, null) ?: return false
        val hash = prefs.getString(KEY_VAULT_PIN_HASH, null) ?: return false
        return CryptoEngine.verifySecret(pin, salt, hash)
    }

    fun clearVaultPin() {
        prefs.edit()
            .remove(KEY_VAULT_PIN_SALT)
            .remove(KEY_VAULT_PIN_HASH)
            .apply()
        refresh()
    }

    fun saveSecretCombo(enabled: Boolean, sequence: String, packageName: String, appLabel: String) {
        prefs.edit()
            .putBoolean(KEY_COMBO_ENABLED, enabled)
            .putString(KEY_COMBO_SEQ, sequence.trim())
            .putString(KEY_COMBO_PKG, packageName.trim())
            .putString(KEY_COMBO_LABEL, appLabel.trim())
            .apply()
        refresh()
    }

    companion object {
        private const val PREFS_NAME = "phantom_keys_prefs"
        private const val KEY_THEME = "theme_id"
        private const val KEY_PERF = "perf_mode"
        private const val KEY_HEIGHT_DP = "key_height_dp"
        private const val KEY_NUMBER_ROW = "show_number_row"
        private const val KEY_ONE_HAND = "one_handed_mode"
        private const val KEY_HAPTICS = "haptics_enabled"
        private const val KEY_HAPTIC_STRENGTH = "haptic_strength"
        private const val KEY_POPUPS = "show_popups"
        private const val KEY_GHOST = "ghost_mode"
        private const val KEY_AUTO_EXPIRE_OTP = "auto_expire_otp"
        private const val KEY_PANIC_WIPES_HISTORY = "panic_wipes_history"
        private const val KEY_BIOMETRIC_VAULT = "biometric_vault"
        private const val KEY_CIPHER_SEALED = "cipher_passphrase_sealed"
        private const val KEY_VAULT_PIN_SALT = "vault_pin_salt"
        private const val KEY_VAULT_PIN_HASH = "vault_pin_hash"
        private const val KEY_COMBO_ENABLED = "combo_enabled"
        private const val KEY_COMBO_SEQ = "combo_sequence"
        private const val KEY_COMBO_PKG = "combo_package"
        private const val KEY_COMBO_LABEL = "combo_label"
        private const val KEY_PANIC_BAR_BTN = "panic_bar_btn"
    }
}
