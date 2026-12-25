package com.phantom.keys.ime

import android.view.inputmethod.EditorInfo
import com.phantom.keys.data.local.ClipboardEntry
import com.phantom.keys.data.local.TextExpander
import com.phantom.keys.data.prefs.PhantomSettings
import com.phantom.keys.data.repository.DecryptedVaultItem
import com.phantom.keys.data.security.ZeroTrustGuard
import com.phantom.keys.engine.MathAndUnitEngine

enum class KeyboardPanel {
    KEYS,
    SYMBOLS,
    SYMBOLS_EXTRA,
    TRACKPAD,
    CIPHER,
    CLIPBOARD,
    VAULT,
    EMOJI
}

enum class ShiftMode {
    OFF,
    ONCE,
    LOCKED
}

data class KeySpec(
    val primary: String,
    val shifted: String = primary.uppercase(),
    val alt: String? = null,
    val weight: Float = 1f
)

object KeyboardLayouts {
    val NUMBER_ROW = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0").map {
        KeySpec(primary = it, shifted = it)
    }

    val QWERTY_ROW_1 = listOf(
        KeySpec("q", alt = "1"),
        KeySpec("w", alt = "2"),
        KeySpec("e", alt = "3"),
        KeySpec("r", alt = "4"),
        KeySpec("t", alt = "5"),
        KeySpec("y", alt = "6"),
        KeySpec("u", alt = "7"),
        KeySpec("i", alt = "8"),
        KeySpec("o", alt = "9"),
        KeySpec("p", alt = "0")
    )

    val QWERTY_ROW_2 = listOf(
        KeySpec("a", alt = "@"),
        KeySpec("s", alt = "#"),
        KeySpec("d", alt = "$"),
        KeySpec("f", alt = "_"),
        KeySpec("g", alt = "&"),
        KeySpec("h", alt = "-"),
        KeySpec("j", alt = "+"),
        KeySpec("k", alt = "("),
        KeySpec("l", alt = ")")
    )

    val QWERTY_ROW_3 = listOf(
        KeySpec("z", alt = "*"),
        KeySpec("x", alt = "\""),
        KeySpec("c", alt = "'"),
        KeySpec("v", alt = ":"),
        KeySpec("b", alt = ";"),
        KeySpec("n", alt = "!"),
        KeySpec("m", alt = "?")
    )

    val SYMBOLS_1_ROWS = listOf(
        listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"),
        listOf("@", "#", "$", "_", "&", "-", "+", "(", ")", "/"),
        listOf("*", "\"", "'", ":", ";", "!", "?", "=", "%")
    )

    val SYMBOLS_2_ROWS = listOf(
        listOf("~", "`", "|", "•", "√", "π", "÷", "×", "¶", "△"),
        listOf("£", "¢", "€", "¥", "^", "°", "{", "}", "\\", "₹"),
        listOf("©", "®", "™", "✓", "[", "]", "<", ">", "—")
    )
}

data class CipherPreviewState(
    val modeEncrypt: Boolean = true,
    val inputText: String = "",
    val outputText: String = "",
    val errorText: String? = null,
    val stripDecryptedPreview: String? = null
)

data class ImeUiState(
    val panel: KeyboardPanel = KeyboardPanel.KEYS,
    val shiftMode: ShiftMode = ShiftMode.OFF,
    val imeAction: Int = EditorInfo.IME_ACTION_DONE,
    val settings: PhantomSettings = PhantomSettings(),
    val shieldState: ZeroTrustGuard.ShieldState = ZeroTrustGuard.ShieldState(),
    val suggestions: List<String> = emptyList(),
    val smartResult: MathAndUnitEngine.SmartResult? = null,
    val matchingExpander: TextExpander? = null,
    val detectedCipherInClip: String? = null,
    val cipherPreview: CipherPreviewState = CipherPreviewState(),
    val clipboardItems: List<ClipboardEntry> = emptyList(),
    val vaultUnlocked: Boolean = false,
    val vaultItems: List<DecryptedVaultItem> = emptyList(),
    val vaultPinError: String? = null,
    val shiftSelectActive: Boolean = false,
    val statusBanner: String? = null,
    val statusIsAlert: Boolean = false,
    val pressedKeyLabel: String? = null,
    val isPasswordField: Boolean = false,
    val showVaultPinSetupHint: Boolean = false
)
