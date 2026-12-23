package com.delacrixmorgan.kingscup.data.localemanager

import androidx.compose.runtime.Composable
import com.delacrixmorgan.kingscup.data.preferences.model.LocalePreference

/**
 * https://medium.com/@mohaberabi98/localization-in-compose-multiplatform-a53dccf49327
 */
@Suppress("EXPECT_ACTUAL_CLASSIFIERS_ARE_IN_BETA_WARNING")
expect class LocaleHelper {
    /** The translation the app is showing: the one picked for the app if there is one, otherwise the device's. */
    fun getSystemLanguage(): LocalePreference

    /** The device's first language as a BCP 47 tag, e.g. "ms-MY", whether or not the app is translated to it. */
    fun getDeviceLanguageTag(): String
    fun setLanguage(languageCode: String)
    fun openAppSettings()
}

@Composable
expect fun rememberLocaleHelper(): LocaleHelper

