package com.delacrixmorgan.kingscup.ui.settings

import android.content.ClipData
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.UriHandler

internal actual fun UriHandler.open(uri: String, onFailed: () -> Unit) {
    try {
        openUri(uri)
    } catch (_: IllegalArgumentException) {
        onFailed()
    }
}

internal actual fun textClipEntry(text: String): ClipEntry = ClipEntry(ClipData.newPlainText(text, text))
