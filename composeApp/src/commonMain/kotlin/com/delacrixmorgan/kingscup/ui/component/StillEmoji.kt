package com.delacrixmorgan.kingscup.ui.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.TextUnit

/**
 * An emoji beside text. A phone that is too old to know it would show an empty box, so that gets a picture from the
 * animation instead.
 */
@Composable
fun StillEmoji(emoji: String, fontSize: TextUnit, modifier: Modifier = Modifier) {
    if (!emoji.hasAnimation || remember(emoji) { isEmojiOnPhone(emoji) }) {
        Text(emoji, modifier, fontSize = fontSize, maxLines = 1, softWrap = false)
    } else {
        key(emoji) {
            val painter = rememberStillPainter(emoji)
            Image(painter, contentDescription = emoji, modifier.size(with(LocalDensity.current) { fontSize.toDp() } * GLYPH_WIDTH))
        }
    }
}

/** Whether the phone can draw this emoji itself. */
internal expect fun isEmojiOnPhone(emoji: String): Boolean

/** How much wider an emoji is than its font size. */
private const val GLYPH_WIDTH = 1.2F
