package com.delacrixmorgan.kingscup.ui.settings

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.UriHandler
import kotlinx.browser.window

/** Never calls [onFailed], because a browser doesn't tell whether there is a mail app. */
internal actual fun UriHandler.open(uri: String, onFailed: () -> Unit) {
    // A new tab would stay behind empty after the mail app opens
    if (SettingsLinks.isMail(uri)) window.location.href = uri else openUri(uri)
}

@OptIn(ExperimentalComposeUiApi::class)
internal actual fun textClipEntry(text: String): ClipEntry = ClipEntry.withPlainText(text)
