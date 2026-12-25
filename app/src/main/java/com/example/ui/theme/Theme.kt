package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import com.phantom.keys.data.prefs.KeyboardThemeId
import com.phantom.keys.ime.paletteFor

@Composable
fun PhantomKeysTheme(
    themeId: KeyboardThemeId = KeyboardThemeId.OBSIDIAN_MONOLITH,
    content: @Composable () -> Unit
) {
    val kp = paletteFor(themeId)
    val colorScheme = darkColorScheme(
        primary = kp.accent,
        onPrimary = kp.onAccent,
        primaryContainer = kp.accentDim,
        onPrimaryContainer = kp.accent,
        secondary = kp.shieldGreen,
        onSecondary = kp.onAccent,
        tertiary = kp.warningAmber,
        background = kp.chassisBottom,
        onBackground = kp.textPrimary,
        surface = kp.deckSurface,
        onSurface = kp.textPrimary,
        surfaceVariant = kp.keySurface,
        onSurfaceVariant = kp.textSecondary,
        outline = kp.keyBevelTop,
        outlineVariant = kp.divider,
        error = kp.panicRed,
        onError = kp.textPrimary
    )

    MaterialTheme(
        colorScheme = colorScheme,
        typography = PhantomTypography,
        content = content
    )
}
