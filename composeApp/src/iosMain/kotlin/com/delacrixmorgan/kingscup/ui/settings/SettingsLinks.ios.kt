package com.delacrixmorgan.kingscup.ui.settings

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.UriHandler
import platform.Foundation.NSURL
import platform.UIKit.UIApplication

/** Asks iOS itself, because the [UriHandler] doesn't tell whether it worked. */
internal actual fun UriHandler.open(uri: String, onFailed: () -> Unit) {
    val url = NSURL.URLWithString(uri) ?: return onFailed()
    UIApplication.sharedApplication.openURL(url, options = emptyMap<Any?, Any>()) { isOpened -> if (!isOpened) onFailed() }
}

@OptIn(ExperimentalComposeUiApi::class)
internal actual fun textClipEntry(text: String): ClipEntry = ClipEntry.withPlainText(text)
