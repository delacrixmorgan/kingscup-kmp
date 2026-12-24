package com.delacrixmorgan.kingscup.ui.settings

import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.UriHandler
import com.delacrixmorgan.kingscup.rateUsStoreLink

/** Everything the settings open outside the app. */
internal object SettingsLinks {
    const val MAIL_ADDRESS = "kingscup@dontsaybojio.com"
    private const val MAIL_SCHEME = "mailto:"
    private const val MAIL = "$MAIL_SCHEME$MAIL_ADDRESS?subject=King's%20Cup%20-%20"

    const val WEB_VERSION = "https://delacrixmorgan.github.io/kingscup-kmp/"
    const val GOOGLE_PLAY = "https://play.google.com/store/apps/details?id=com.delacrixmorgan.kingscup"
    const val FEEDBACK = MAIL + "App%20Feedback"
    const val TRANSLATION_REQUEST = MAIL + "Translation%20Request"
    const val PRIVACY_POLICY = "https://github.com/delacrixmorgan/kingscup-kmp/blob/main/PRIVACY_POLICY.md"
    const val DEVELOPER = "https://github.com/delacrixmorgan"
    const val SOURCE_CODE = "https://github.com/delacrixmorgan/kingscup-kmp"

    /** Null when the app isn't in the store of this platform yet. */
    val RATE_US: String? get() = rateUsStoreLink

    fun isMail(uri: String): Boolean = uri.startsWith(MAIL_SCHEME)
}

/** @param onFailed There is no app for it, for example no mail app. */
internal expect fun UriHandler.open(uri: String, onFailed: () -> Unit)

/** To copy [text]. */
internal expect fun textClipEntry(text: String): ClipEntry
