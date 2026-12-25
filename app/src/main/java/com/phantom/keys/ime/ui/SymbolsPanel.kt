package com.phantom.keys.ime.ui

import android.view.inputmethod.EditorInfo
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.phantom.keys.ime.KeyboardLayouts
import com.phantom.keys.ime.KeyboardPalette

@Composable
fun SymbolsPanel(
    extraPage: Boolean,
    palette: KeyboardPalette,
    keyHeight: Dp,
    imeAction: Int,
    ultraMode: Boolean,
    ghostMode: Boolean,
    onKeyPress: (String) -> Unit,
    onBackspace: () -> Unit,
    onEnter: () -> Unit,
    onToggleExtraPage: () -> Unit,
    onBackToKeys: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rows = if (extraPage) KeyboardLayouts.SYMBOLS_2_ROWS else KeyboardLayouts.SYMBOLS_1_ROWS
    val gap = 4.dp
    val rowGap = 6.dp
    val shape = RoundedCornerShape(9.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(rowGap)
    ) {
        // Row 1
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(keyHeight),
            horizontalArrangement = Arrangement.spacedBy(gap)
        ) {
            rows[0].forEach { sym ->
                SculptedKey(
                    label = sym,
                    altLabel = null,
                    palette = palette,
                    ultraMode = ultraMode,
                    ghostMode = ghostMode,
                    useMono = true,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    onTap = { onKeyPress(sym) }
                )
            }
        }

        // Row 2
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(keyHeight),
            horizontalArrangement = Arrangement.spacedBy(gap)
        ) {
            rows[1].forEach { sym ->
                SculptedKey(
                    label = sym,
                    altLabel = null,
                    palette = palette,
                    ultraMode = ultraMode,
                    ghostMode = ghostMode,
                    useMono = true,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    onTap = { onKeyPress(sym) }
                )
            }
        }

        // Row 3 with page toggle + backspace
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(keyHeight),
            horizontalArrangement = Arrangement.spacedBy(gap)
        ) {
            SculptedKey(
                label = if (extraPage) "?123" else "=\\<",
                altLabel = null,
                palette = palette,
                ultraMode = ultraMode,
                ghostMode = ghostMode,
                isModifier = true,
                useMono = true,
                fontSize = 13.sp,
                modifier = Modifier
                    .weight(1.4f)
                    .fillMaxHeight(),
                onTap = onToggleExtraPage
            )
            rows[2].forEach { sym ->
                SculptedKey(
                    label = sym,
                    altLabel = null,
                    palette = palette,
                    ultraMode = ultraMode,
                    ghostMode = ghostMode,
                    useMono = true,
                    fontSize = 17.sp,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    onTap = { onKeyPress(sym) }
                )
            }
            Box(
                modifier = Modifier
                    .weight(1.4f)
                    .fillMaxHeight()
                    .clip(shape)
                    .background(palette.keyModifierSurface)
                    .border(0.75.dp, palette.keyBevelTop.copy(alpha = 0.4f), shape)
                    .pointerInput(Unit) { detectTapGestures(onTap = { onBackspace() }) },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Backspace,
                    contentDescription = "Backspace",
                    tint = palette.textPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Row 4
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height((keyHeight * 0.96f).coerceAtLeast(46.dp)),
            horizontalArrangement = Arrangement.spacedBy(gap)
        ) {
            SculptedKey(
                label = "ABC",
                altLabel = null,
                palette = palette,
                ultraMode = ultraMode,
                ghostMode = ghostMode,
                isModifier = true,
                useMono = true,
                fontSize = 13.sp,
                modifier = Modifier
                    .weight(1.5f)
                    .fillMaxHeight(),
                onTap = onBackToKeys
            )
            SculptedKey(
                label = ",",
                altLabel = null,
                palette = palette,
                ultraMode = ultraMode,
                ghostMode = ghostMode,
                isModifier = true,
                modifier = Modifier
                    .weight(0.95f)
                    .fillMaxHeight(),
                onTap = { onKeyPress(",") }
            )
            SculptedKey(
                label = "SPACE",
                altLabel = null,
                palette = palette,
                ultraMode = ultraMode,
                ghostMode = ghostMode,
                useMono = true,
                fontSize = 11.sp,
                modifier = Modifier
                    .weight(4.1f)
                    .fillMaxHeight(),
                onTap = { onKeyPress(" ") }
            )
            SculptedKey(
                label = ".",
                altLabel = null,
                palette = palette,
                ultraMode = ultraMode,
                ghostMode = ghostMode,
                isModifier = true,
                modifier = Modifier
                    .weight(0.95f)
                    .fillMaxHeight(),
                onTap = { onKeyPress(".") }
            )
            val icon = when (imeAction) {
                EditorInfo.IME_ACTION_SEARCH -> Icons.Default.Search
                EditorInfo.IME_ACTION_SEND -> Icons.Default.Send
                else -> Icons.AutoMirrored.Filled.KeyboardReturn
            }
            Box(
                modifier = Modifier
                    .weight(1.5f)
                    .fillMaxHeight()
                    .clip(shape)
                    .background(if (ghostMode) palette.keyModifierSurface else palette.accent)
                    .pointerInput(Unit) { detectTapGestures(onTap = { onEnter() }) },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = "Enter",
                    tint = if (ghostMode) palette.textPrimary else palette.onAccent,
                    modifier = Modifier.size(21.dp)
                )
            }
        }
    }
}
