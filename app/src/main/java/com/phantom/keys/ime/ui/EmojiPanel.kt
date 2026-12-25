package com.phantom.keys.ime.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.phantom.keys.ime.KeyboardPalette
import com.phantom.keys.ime.PhantomMonoFont

private data class EmojiCategory(val label: String, val emojis: List<String>)

private val OFFLINE_EMOJI_CATEGORIES = listOf(
    EmojiCategory(
        "FACES",
        listOf(
            "😀", "😃", "😄", "😁", "😆", "😅", "🤣", "😂", "🙂", "😉",
            "😊", "😇", "🥰", "😍", "🤩", "😘", "😎", "🤓", "🧐", "🤔",
            "🤫", "🤭", "😏", "😌", "😴", "🤯", "🥺", "😢", "😭", "😤",
            "😡", "😱", "🤗", "🫡", "🫠", "🤝", "👏", "🙌", "🙏", "👍"
        )
    ),
    EmojiCategory(
        "CYBER",
        listOf(
            "🔒", "🔓", "🔐", "🛡️", "🗝️", "🔑", "⚡", "🔥", "💎", "💀",
            "👻", "🤖", "🧠", "👁️", "🕶️", "💻", "📱", "⚙️", "🧩", "🛰️",
            "🚀", "🎯", "⏳", "📡", "🔋", "💡", "🚨", "⚠️", "✅", "❌",
            "📌", "📎", "📝", "📦", "🗂️", "🖤", "🩶", "🤍", "💠", "✨"
        )
    ),
    EmojiCategory(
        "LIFE",
        listOf(
            "❤️", "💔", "💯", "🎉", "🎊", "🏆", "☕", "🍵", "🍕", "🍔",
            "🌙", "☀️", "⭐", "🌧️", "🌊", "🌍", "✈️", "🚗", "🏠", "💼",
            "💰", "💳", "📊", "📈", "🎧", "🎮", "📸", "🎵", "🕊️", "🤲"
        )
    )
)

@Composable
fun EmojiPanel(
    palette: KeyboardPalette,
    onEmojiTap: (String) -> Unit,
    onBackspace: () -> Unit,
    onBackToKeys: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val shape = RoundedCornerShape(9.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(8),
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(palette.deckSurface),
            contentPadding = PaddingValues(6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            items(OFFLINE_EMOJI_CATEGORIES[selectedTab].emojis) { emoji ->
                Box(
                    modifier = Modifier
                        .height(40.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onEmojiTap(emoji) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = emoji, fontSize = 22.sp)
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .height(42.dp)
                    .clip(shape)
                    .background(palette.keyModifierSurface)
                    .border(0.75.dp, palette.keyBevelTop.copy(alpha = 0.4f), shape)
                    .clickable(onClick = onBackToKeys)
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Keyboard,
                    contentDescription = "Back to keys",
                    tint = palette.textPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }

            OFFLINE_EMOJI_CATEGORIES.forEachIndexed { index, category ->
                val active = selectedTab == index
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .clip(shape)
                        .background(if (active) palette.accentDim else palette.keySurface)
                        .border(0.75.dp, if (active) palette.accent else palette.divider, shape)
                        .clickable { selectedTab = index },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = category.label,
                        color = if (active) palette.accent else palette.textSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = PhantomMonoFont
                    )
                }
            }

            Box(
                modifier = Modifier
                    .height(42.dp)
                    .clip(shape)
                    .background(palette.keyModifierSurface)
                    .border(0.75.dp, palette.keyBevelTop.copy(alpha = 0.4f), shape)
                    .clickable(onClick = onBackspace)
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Backspace,
                    contentDescription = "Backspace",
                    tint = palette.textPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
