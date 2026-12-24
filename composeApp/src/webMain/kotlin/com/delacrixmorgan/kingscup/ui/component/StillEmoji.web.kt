package com.delacrixmorgan.kingscup.ui.component

/** Compose downloads a font with every emoji, so they don't depend on the device. They can appear a moment later than the text. */
internal actual fun isEmojiOnPhone(emoji: String): Boolean = true
