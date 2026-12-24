package com.delacrixmorgan.kingscup.ui.component

import android.graphics.Paint

/** Three of the emoji in the app came with Android 13, for example. */
internal actual fun isEmojiOnPhone(emoji: String): Boolean = Paint().hasGlyph(emoji)
