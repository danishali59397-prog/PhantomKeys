package com.phantom.keys.ime.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.filled.KeyboardCapslock
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.SentimentSatisfiedAlt
import androidx.compose.material.icons.filled.SpaceBar
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.view.inputmethod.EditorInfo
import com.phantom.keys.ime.KeyboardLayouts
import com.phantom.keys.ime.KeyboardPalette
import com.phantom.keys.ime.KeySpec
import com.phantom.keys.ime.PhantomDisplayFont
import com.phantom.keys.ime.PhantomMonoFont
import com.phantom.keys.ime.ShiftMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun QwertyPanel(
    palette: KeyboardPalette,
    keyHeight: Dp,
    showNumberRow: Boolean,
    shiftMode: ShiftMode,
    imeAction: Int,
    ultraMode: Boolean,
    ghostMode: Boolean,
    showPopups: Boolean,
    onKeyPress: (String, Boolean) -> Unit,
    onShiftToggle: () -> Unit,
    onBackspace: () -> Unit,
    onDeleteWord: () -> Unit,
    onSpaceGlide: (Int) -> Unit,
    onEnter: () -> Unit,
    onOpenSymbols: () -> Unit,
    onOpenEmoji: () -> Unit,
    onShowPopup: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val gap = 4.dp
    val rowGap = 6.dp
    val isUpper = shiftMode != ShiftMode.OFF

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(rowGap)
    ) {
        if (showNumberRow) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height((keyHeight * 0.78f).coerceAtLeast(36.dp)),
                horizontalArrangement = Arrangement.spacedBy(gap)
            ) {
                KeyboardLayouts.NUMBER_ROW.forEach { key ->
                    SculptedKey(
                        label = key.primary,
                        altLabel = null,
                        palette = palette,
                        ultraMode = ultraMode,
                        ghostMode = ghostMode,
                        isModifier = true,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        useMono = true,
                        fontSize = 15.sp,
                        onTap = { onKeyPress(key.primary, false) },
                        onPopupChange = { if (showPopups && !ghostMode) onShowPopup(it) }
                    )
                }
            }
        }

        // Row 1: Q–P
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(keyHeight),
            horizontalArrangement = Arrangement.spacedBy(gap)
        ) {
            KeyboardLayouts.QWERTY_ROW_1.forEach { key ->
                val shown = if (isUpper) key.shifted else key.primary
                SculptedKey(
                    label = shown,
                    altLabel = key.alt,
                    palette = palette,
                    ultraMode = ultraMode,
                    ghostMode = ghostMode,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    onTap = { onKeyPress(key.primary, true) },
                    onLongPress = key.alt?.let { alt -> { onKeyPress(alt, false) } },
                    onPopupChange = { if (showPopups && !ghostMode) onShowPopup(it) }
                )
            }
        }

        // Row 2: A–L (slightly inset like hardware keyboards)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(keyHeight)
                .padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(gap)
        ) {
            KeyboardLayouts.QWERTY_ROW_2.forEach { key ->
                val shown = if (isUpper) key.shifted else key.primary
                SculptedKey(
                    label = shown,
                    altLabel = key.alt,
                    palette = palette,
                    ultraMode = ultraMode,
                    ghostMode = ghostMode,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    onTap = { onKeyPress(key.primary, true) },
                    onLongPress = key.alt?.let { alt -> { onKeyPress(alt, false) } },
                    onPopupChange = { if (showPopups && !ghostMode) onShowPopup(it) }
                )
            }
        }

        // Row 3: Shift + Z–M + Backspace (with left-swipe word delete)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(keyHeight),
            horizontalArrangement = Arrangement.spacedBy(gap)
        ) {
            ShiftKey(
                shiftMode = shiftMode,
                palette = palette,
                ultraMode = ultraMode,
                ghostMode = ghostMode,
                modifier = Modifier
                    .weight(1.45f)
                    .fillMaxHeight(),
                onTap = onShiftToggle
            )

            KeyboardLayouts.QWERTY_ROW_3.forEach { key ->
                val shown = if (isUpper) key.shifted else key.primary
                SculptedKey(
                    label = shown,
                    altLabel = key.alt,
                    palette = palette,
                    ultraMode = ultraMode,
                    ghostMode = ghostMode,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    onTap = { onKeyPress(key.primary, true) },
                    onLongPress = key.alt?.let { alt -> { onKeyPress(alt, false) } },
                    onPopupChange = { if (showPopups && !ghostMode) onShowPopup(it) }
                )
            }

            BackspaceKey(
                palette = palette,
                ultraMode = ultraMode,
                ghostMode = ghostMode,
                modifier = Modifier
                    .weight(1.45f)
                    .fillMaxHeight(),
                onBackspace = onBackspace,
                onDeleteWord = onDeleteWord
            )
        }

        // Row 4: Symbols, Emoji, Comma, Spacebar Glide, Period, Enter
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height((keyHeight * 0.96f).coerceAtLeast(46.dp)),
            horizontalArrangement = Arrangement.spacedBy(gap)
        ) {
            SculptedKey(
                label = "?123",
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
                onTap = onOpenSymbols
            )

            ModifierIconKey(
                palette = palette,
                ultraMode = ultraMode,
                ghostMode = ghostMode,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onTap = onOpenEmoji
            ) {
                Icon(
                    imageVector = Icons.Default.SentimentSatisfiedAlt,
                    contentDescription = "Emoji",
                    tint = palette.textSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }

            SculptedKey(
                label = ",",
                altLabel = "/",
                palette = palette,
                ultraMode = ultraMode,
                ghostMode = ghostMode,
                isModifier = true,
                modifier = Modifier
                    .weight(0.9f)
                    .fillMaxHeight(),
                onTap = { onKeyPress(",", false) },
                onLongPress = { onKeyPress("/", false) }
            )

            SpacebarGlideKey(
                palette = palette,
                ultraMode = ultraMode,
                ghostMode = ghostMode,
                modifier = Modifier
                    .weight(4.1f)
                    .fillMaxHeight(),
                onTap = { onKeyPress(" ", false) },
                onGlide = onSpaceGlide
            )

            SculptedKey(
                label = ".",
                altLabel = "=",
                palette = palette,
                ultraMode = ultraMode,
                ghostMode = ghostMode,
                isModifier = true,
                modifier = Modifier
                    .weight(0.9f)
                    .fillMaxHeight(),
                onTap = { onKeyPress(".", false) },
                onLongPress = { onKeyPress("=", false) }
            )

            EnterActionKey(
                imeAction = imeAction,
                palette = palette,
                ultraMode = ultraMode,
                ghostMode = ghostMode,
                modifier = Modifier
                    .weight(1.55f)
                    .fillMaxHeight(),
                onEnter = onEnter
            )
        }
    }
}

@Composable
fun SculptedKey(
    label: String,
    altLabel: String?,
    palette: KeyboardPalette,
    ultraMode: Boolean,
    ghostMode: Boolean,
    modifier: Modifier = Modifier,
    isModifier: Boolean = false,
    useMono: Boolean = false,
    fontSize: androidx.compose.ui.unit.TextUnit = 19.sp,
    onTap: () -> Unit,
    onLongPress: (() -> Unit)? = null,
    onPopupChange: ((String?) -> Unit)? = null
) {
    var pressed by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(9.dp)

    val pressOffset by animateDpAsState(
        targetValue = if (pressed && ultraMode && !ghostMode) 2.dp else 0.dp,
        animationSpec = spring(stiffness = 1200f),
        label = "keyOffset"
    )

    val fillBrush = when {
        pressed && !ghostMode -> Brush.verticalGradient(listOf(palette.keySurfacePressed, palette.keySurface))
        isModifier -> Brush.verticalGradient(listOf(palette.keyModifierSurface, palette.chassisBottom))
        ultraMode -> Brush.verticalGradient(listOf(palette.keySurface, palette.keyModifierSurface))
        else -> Brush.verticalGradient(listOf(palette.keySurface, palette.keySurface))
    }

    val borderColor = when {
        pressed && !ghostMode && ultraMode -> palette.accent.copy(alpha = 0.65f)
        ghostMode -> palette.divider.copy(alpha = 0.55f)
        else -> palette.keyBevelTop.copy(alpha = if (isModifier) 0.38f else 0.58f)
    }

    Box(
        modifier = modifier
            .offset(y = pressOffset)
            .clip(shape)
            .background(fillBrush)
            .border(width = 0.75.dp, color = borderColor, shape = shape)
            .drawBehind {
                // Sculpted bottom thickness lip
                drawRect(
                    color = palette.keyBevelBottom,
                    topLeft = Offset(0f, size.height - 3.dp.toPx()),
                    size = androidx.compose.ui.geometry.Size(size.width, 3.dp.toPx())
                )
            }
            .pointerInput(label, onTap, onLongPress) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        if (!ghostMode) onPopupChange?.invoke(label)
                        val released = tryAwaitRelease()
                        pressed = false
                        onPopupChange?.invoke(null)
                        if (released) Unit
                    },
                    onTap = { onTap() },
                    onLongPress = if (onLongPress != null) {
                        { onLongPress() }
                    } else null
                )
            },
        contentAlignment = Alignment.Center
    ) {
        if (altLabel != null && !ghostMode) {
            Text(
                text = altLabel,
                color = palette.textSecondary.copy(alpha = 0.62f),
                fontSize = 9.sp,
                fontFamily = PhantomMonoFont,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 3.dp, end = 5.dp)
            )
        }
        Text(
            text = label,
            color = if (pressed && !ghostMode && ultraMode) palette.accent else palette.textPrimary,
            fontSize = fontSize,
            fontWeight = if (isModifier) FontWeight.Medium else FontWeight.SemiBold,
            fontFamily = if (useMono) PhantomMonoFont else PhantomDisplayFont
        )
    }
}

@Composable
private fun ShiftKey(
    shiftMode: ShiftMode,
    palette: KeyboardPalette,
    ultraMode: Boolean,
    ghostMode: Boolean,
    modifier: Modifier,
    onTap: () -> Unit
) {
    val active = shiftMode != ShiftMode.OFF
    val shape = RoundedCornerShape(9.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                when {
                    active && !ghostMode -> palette.accentDim
                    else -> palette.keyModifierSurface
                }
            )
            .border(
                0.75.dp,
                if (active && !ghostMode) palette.accent.copy(alpha = 0.75f) else palette.keyBevelTop.copy(alpha = 0.4f),
                shape
            )
            .pointerInput(Unit) {
                detectTapGestures(onTap = { onTap() })
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (shiftMode == ShiftMode.LOCKED) Icons.Default.KeyboardCapslock else Icons.Outlined.ArrowUpward,
            contentDescription = "Shift",
            tint = if (active && !ghostMode) palette.accent else palette.textPrimary,
            modifier = Modifier.size(21.dp)
        )
        if (shiftMode == ShiftMode.LOCKED && !ghostMode) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 5.dp)
                    .size(width = 14.dp, height = 2.dp)
                    .background(palette.accent, RoundedCornerShape(2.dp))
            )
        }
    }
}

@Composable
private fun BackspaceKey(
    palette: KeyboardPalette,
    ultraMode: Boolean,
    ghostMode: Boolean,
    modifier: Modifier,
    onBackspace: () -> Unit,
    onDeleteWord: () -> Unit
) {
    val shape = RoundedCornerShape(9.dp)
    val scope = rememberCoroutineScope()
    var pressed by remember { mutableStateOf(false) }
    var dragAccum by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .clip(shape)
            .background(if (pressed && !ghostMode) palette.panicRed.copy(alpha = 0.22f) else palette.keyModifierSurface)
            .border(
                0.75.dp,
                if (pressed && !ghostMode) palette.panicRed.copy(alpha = 0.6f) else palette.keyBevelTop.copy(alpha = 0.4f),
                shape
            )
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        onBackspace()
                        val repeatJob = scope.launch {
                            delay(420L)
                            while (true) {
                                onBackspace()
                                delay(58L)
                            }
                        }
                        tryAwaitRelease()
                        repeatJob.cancel()
                        pressed = false
                    }
                )
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { dragAccum = 0f },
                    onHorizontalDrag = { _, dragAmount ->
                        dragAccum += dragAmount
                        if (dragAccum < -52f) {
                            onDeleteWord()
                            dragAccum = 0f
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.Backspace,
            contentDescription = "Backspace — swipe left to delete word",
            tint = if (pressed && !ghostMode) palette.panicRed else palette.textPrimary,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun SpacebarGlideKey(
    palette: KeyboardPalette,
    ultraMode: Boolean,
    ghostMode: Boolean,
    modifier: Modifier,
    onTap: () -> Unit,
    onGlide: (Int) -> Unit
) {
    val shape = RoundedCornerShape(9.dp)
    var glideAccum by remember { mutableFloatStateOf(0f) }
    var gliding by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .clip(shape)
            .background(
                when {
                    gliding && !ghostMode -> palette.accentDim
                    ultraMode -> Brush.verticalGradient(listOf(palette.keySurface, palette.keyModifierSurface)).let { palette.keySurface }
                    else -> palette.keySurface
                }
            )
            .border(
                0.75.dp,
                if (gliding && !ghostMode) palette.accent else palette.keyBevelTop.copy(alpha = 0.52f),
                shape
            )
            .pointerInput(Unit) {
                detectTapGestures(onTap = { onTap() })
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = {
                        glideAccum = 0f
                        gliding = true
                    },
                    onDragEnd = { gliding = false },
                    onDragCancel = { gliding = false },
                    onHorizontalDrag = { _, dragAmount ->
                        glideAccum += dragAmount
                        val stepPx = 24f
                        val steps = (glideAccum / stepPx).toInt()
                        if (steps != 0) {
                            onGlide(steps)
                            glideAccum -= steps * stepPx
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (ghostMode) {
                Text(
                    text = "GHOST • STEALTH",
                    color = palette.textSecondary.copy(alpha = 0.55f),
                    fontSize = 10.sp,
                    letterSpacing = 1.6.sp,
                    fontFamily = PhantomMonoFont
                )
            } else {
                Icon(
                    imageVector = Icons.Default.Language,
                    contentDescription = null,
                    tint = palette.textSecondary.copy(alpha = 0.6f),
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = if (gliding) "CURSOR GLIDE" else "PHANTOM  EN • UR",
                    color = if (gliding) palette.accent else palette.textSecondary.copy(alpha = 0.78f),
                    fontSize = 10.sp,
                    letterSpacing = 1.4.sp,
                    fontFamily = PhantomMonoFont
                )
            }
        }
    }
}

@Composable
private fun EnterActionKey(
    imeAction: Int,
    palette: KeyboardPalette,
    ultraMode: Boolean,
    ghostMode: Boolean,
    modifier: Modifier,
    onEnter: () -> Unit
) {
    val shape = RoundedCornerShape(9.dp)
    val icon = when (imeAction) {
        EditorInfo.IME_ACTION_SEARCH -> Icons.Default.Search
        EditorInfo.IME_ACTION_SEND -> Icons.Default.Send
        else -> Icons.AutoMirrored.Filled.KeyboardReturn
    }
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (ghostMode) palette.keyModifierSurface else palette.accent)
            .border(
                0.75.dp,
                if (ghostMode) palette.keyBevelTop.copy(alpha = 0.5f) else palette.accent,
                shape
            )
            .pointerInput(Unit) {
                detectTapGestures(onTap = { onEnter() })
            },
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

@Composable
private fun ModifierIconKey(
    palette: KeyboardPalette,
    ultraMode: Boolean,
    ghostMode: Boolean,
    modifier: Modifier,
    onTap: () -> Unit,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(9.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(palette.keyModifierSurface)
            .border(0.75.dp, palette.keyBevelTop.copy(alpha = 0.38f), shape)
            .pointerInput(Unit) {
                detectTapGestures(onTap = { onTap() })
            },
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}
