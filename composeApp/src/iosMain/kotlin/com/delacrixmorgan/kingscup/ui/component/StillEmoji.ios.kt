package com.delacrixmorgan.kingscup.ui.component

/** iOS 15.4 has every emoji in the app, and only 15.3 before it can run the app at all. */
internal actual fun isEmojiOnPhone(emoji: String): Boolean = true
