package com.delacrixmorgan.kingscup.data.localemanager

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.intl.Locale
import com.delacrixmorgan.kingscup.data.preferences.model.LocalePreference
import kotlinx.browser.window

@Suppress("EXPECT_ACTUAL_CLASSIFIERS_ARE_IN_BETA_WARNING")
actual class LocaleHelper {
    actual val canSetLanguage: Boolean = true

    actual fun setLanguage(languageCode: String) {
        LocalePreference.fromLanguageTag(languageCode)?.let(BrowserLanguage::choose)
    }

    // The same place the texts get their language from
    actual fun getSystemLanguage(): LocalePreference {
        return LocalePreference.fromLanguageTag(Locale.current.toLanguageTag()) ?: LocalePreference.Default
    }

    actual fun getDeviceLanguageTag(): String = window.navigator.language

    // A page can't open the settings of the browser
    actual fun openAppSettings() = Unit
}

@Composable
actual fun rememberLocaleHelper(): LocaleHelper {
    return remember { LocaleHelper() }
}
