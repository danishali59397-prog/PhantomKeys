package com.phantom.keys.ime.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.phantom.keys.ime.KeyboardPalette
import com.phantom.keys.ime.PhantomMonoFont

@Composable
fun TrackpadPanel(
    palette: KeyboardPalette,
    ultraMode: Boolean,
    ghostMode: Boolean,
    shiftSelectActive: Boolean,
    onMoveHorizontal: (Int) -> Unit,
    onMoveVertical: (Int) -> Unit,
    onToggleShiftSelect: () -> Unit,
    onSelectAll: () -> Unit,
    onCopy: () -> Unit,
    onCut: () -> Unit,
    onPaste: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onHome: () -> Unit,
    onEnd: () -> Unit,
    onBackToKeys: () -> Unit,
    modifier: Modifier = Modifier
) {
    var fingerPos by remember { mutableStateOf<Offset?>(null) }
    var accumX by remember { mutableFloatStateOf(0f) }
    var accumY by remember { mutableFloatStateOf(0f) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Top PC Editing Deck
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            DeckActionButton(
                label = if (shiftSelectActive) "SEL • ON" else "SHIFT-SEL",
                icon = null,
                palette = palette,
                highlighted = shiftSelectActive,
                modifier = Modifier.weight(1.45f),
                onClick = onToggleShiftSelect
            )
            DeckActionButton(
                label = "ALL",
                icon = Icons.Default.SelectAll,
                palette = palette,
                modifier = Modifier.weight(1f),
                onClick = onSelectAll
            )
            DeckActionButton(
                label = "COPY",
                icon = Icons.Default.ContentCopy,
                palette = palette,
                modifier = Modifier.weight(1f),
                onClick = onCopy
            )
            DeckActionButton(
                label = "CUT",
                icon = Icons.Default.ContentCut,
                palette = palette,
                modifier = Modifier.weight(1f),
                onClick = onCut
            )
            DeckActionButton(
                label = "PASTE",
                icon = Icons.Default.ContentPaste,
                palette = palette,
                modifier = Modifier.weight(1f),
                onClick = onPaste
            )
        }

        // Full-Surface 2D Laptop Touchpad
        val padShape = RoundedCornerShape(14.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(146.dp)
                .clip(padShape)
                .background(
                    Brush.verticalGradient(
                        listOf(palette.deckSurface, palette.chassisBottom)
                    )
                )
                .border(
                    width = 1.dp,
                    color = if (shiftSelectActive) palette.accent else palette.keyBevelTop.copy(alpha = 0.55f),
                    shape = padShape
                )
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { start ->
                            fingerPos = start
                            accumX = 0f
                            accumY = 0f
                        },
                        onDragEnd = { fingerPos = null },
                        onDragCancel = { fingerPos = null },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            fingerPos = change.position
                            accumX += dragAmount.x
                            accumY += dragAmount.y
                            val xStep = 22f
                            val yStep = 34f
                            val dx = (accumX / xStep).toInt()
                            val dy = (accumY / yStep).toInt()
                            if (dx != 0) {
                                onMoveHorizontal(dx)
                                accumX -= dx * xStep
                            }
                            if (dy != 0) {
                                onMoveVertical(dy)
                                accumY -= dy * yStep
                            }
                        }
                    )
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val dotColor = palette.textSecondary.copy(alpha = 0.16f)
                val spacing = 22.dp.toPx()
                var x = spacing
                while (x < size.width) {
                    var y = spacing
                    while (y < size.height) {
                        drawCircle(dotColor, radius = 1.2.dp.toPx(), center = Offset(x, y))
                        y += spacing
                    }
                    x += spacing
                }

                // Subtle crosshair lines
                val cx = size.width / 2f
                val cy = size.height / 2f
                drawLine(
                    color = palette.divider.copy(alpha = 0.7f),
                    start = Offset(cx - 28.dp.toPx(), cy),
                    end = Offset(cx + 28.dp.toPx(), cy),
                    strokeWidth = 1.dp.toPx()
                )
                drawLine(
                    color = palette.divider.copy(alpha = 0.7f),
                    start = Offset(cx, cy - 22.dp.toPx()),
                    end = Offset(cx, cy + 22.dp.toPx()),
                    strokeWidth = 1.dp.toPx()
                )

                // Live tactile reticle (suppressed in Ghost Mode)
                val fp = fingerPos
                if (fp != null && !ghostMode) {
                    if (ultraMode) {
                        drawCircle(
                            color = palette.accent.copy(alpha = 0.18f),
                            radius = 30.dp.toPx(),
                            center = fp
                        )
                    }
                    drawCircle(
                        color = palette.accent,
                        radius = 5.dp.toPx(),
                        center = fp
                    )
                }
            }

            Text(
                text = if (shiftSelectActive) "DRAG TO SELECT TEXT" else "2D PRECISION TRACKPAD • DRAG ANYWHERE",
                color = if (shiftSelectActive) palette.accent else palette.textSecondary.copy(alpha = 0.6f),
                fontSize = 10.sp,
                letterSpacing = 1.4.sp,
                fontFamily = PhantomMonoFont,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 10.dp)
            )
        }

        // Bottom PC Navigation & History Deck
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            DeckActionButton(
                label = "KEYS",
                icon = Icons.Default.Keyboard,
                palette = palette,
                highlighted = false,
                modifier = Modifier.weight(1.25f),
                onClick = onBackToKeys
            )
            DeckActionButton(
                label = "UNDO",
                icon = Icons.AutoMirrored.Filled.Undo,
                palette = palette,
                modifier = Modifier.weight(1f),
                onClick = onUndo
            )
            DeckActionButton(
                label = "REDO",
                icon = Icons.AutoMirrored.Filled.Redo,
                palette = palette,
                modifier = Modifier.weight(1f),
                onClick = onRedo
            )
            DeckActionButton(
                label = "HOME",
                icon = null,
                palette = palette,
                modifier = Modifier.weight(0.95f),
                onClick = onHome
            )
            DeckActionButton(
                label = "END",
                icon = null,
                palette = palette,
                modifier = Modifier.weight(0.95f),
                onClick = onEnd
            )
        }
    }
}

@Composable
private fun DeckActionButton(
    label: String,
    icon: ImageVector?,
    palette: KeyboardPalette,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(9.dp)
    Box(
        modifier = modifier
            .height(44.dp)
            .clip(shape)
            .background(if (highlighted) palette.accentDim else palette.keySurface)
            .border(
                0.75.dp,
                if (highlighted) palette.accent else palette.keyBevelTop.copy(alpha = 0.45f),
                shape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (highlighted) palette.accent else palette.textPrimary,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = label,
                color = if (highlighted) palette.accent else palette.textPrimary,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = PhantomMonoFont,
                maxLines = 1
            )
        }
    }
}
