package com.phantom.keys.ime

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.example.R
import com.phantom.keys.data.prefs.KeyboardThemeId

val PhantomDisplayFont = FontFamily(
    Font(R.font.space_grotesk, FontWeight.Normal)
)

val PhantomMonoFont = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal)
)

val PhantomBodyFont = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal)
)

@Immutable
data class KeyboardPalette(
    val chassisTop: Color,
    val chassisBottom: Color,
    val deckSurface: Color,
    val keySurface: Color,
    val keySurfacePressed: Color,
    val keyModifierSurface: Color,
    val keyBevelTop: Color,
    val keyBevelBottom: Color,
    val divider: Color,
    val accent: Color,
    val accentDim: Color,
    val shieldGreen: Color,
    val panicRed: Color,
    val warningAmber: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val onAccent: Color,
    val isAmoled: Boolean
)

fun paletteFor(themeId: KeyboardThemeId): KeyboardPalette = when (themeId) {
    KeyboardThemeId.OBSIDIAN_MONOLITH -> KeyboardPalette(
        chassisTop = Color(0xFF0A0D12),
        chassisBottom = Color(0xFF05070A),
        deckSurface = Color(0xFF0F131B),
        keySurface = Color(0xFF181E29),
        keySurfacePressed = Color(0xFF232C3C),
        keyModifierSurface = Color(0xFF121720),
        keyBevelTop = Color(0xFF333F52),
        keyBevelBottom = Color(0xFF040507),
        divider = Color(0xFF1E2532),
        accent = Color(0xFF00E5FF),
        accentDim = Color(0xFF0D2F3A),
        shieldGreen = Color(0xFF10F0A0),
        panicRed = Color(0xFFFF3B5C),
        warningAmber = Color(0xFFFFC145),
        textPrimary = Color(0xFFF3F6FB),
        textSecondary = Color(0xFF8390A6),
        onAccent = Color(0xFF041318),
        isAmoled = false
    )
    KeyboardThemeId.BRUSHED_TITANIUM -> KeyboardPalette(
        chassisTop = Color(0xFF181B20),
        chassisBottom = Color(0xFF0F1114),
        deckSurface = Color(0xFF1E2229),
        keySurface = Color(0xFF2B303A),
        keySurfacePressed = Color(0xFF3A414E),
        keyModifierSurface = Color(0xFF21262E),
        keyBevelTop = Color(0xFF4D5564),
        keyBevelBottom = Color(0xFF090B0D),
        divider = Color(0xFF343B47),
        accent = Color(0xFFF5B74C),
        accentDim = Color(0xFF3B2E17),
        shieldGreen = Color(0xFF4AE3A5),
        panicRed = Color(0xFFFF5266),
        warningAmber = Color(0xFFFFC966),
        textPrimary = Color(0xFFF5F6F8),
        textSecondary = Color(0xFF9AA3B2),
        onAccent = Color(0xFF1A1204),
        isAmoled = false
    )
    KeyboardThemeId.AMOLED_STEALTH -> KeyboardPalette(
        chassisTop = Color(0xFF000000),
        chassisBottom = Color(0xFF000000),
        deckSurface = Color(0xFF050608),
        keySurface = Color(0xFF0E1116),
        keySurfacePressed = Color(0xFF192029),
        keyModifierSurface = Color(0xFF080A0E),
        keyBevelTop = Color(0xFF222933),
        keyBevelBottom = Color(0xFF000000),
        divider = Color(0xFF151921),
        accent = Color(0xFF39FF88),
        accentDim = Color(0xFF0B2B18),
        shieldGreen = Color(0xFF39FF88),
        panicRed = Color(0xFFFF455E),
        warningAmber = Color(0xFFFFCC4D),
        textPrimary = Color(0xFFE3E9F2),
        textSecondary = Color(0xFF6B7687),
        onAccent = Color(0xFF031A0B),
        isAmoled = true
    )
}
