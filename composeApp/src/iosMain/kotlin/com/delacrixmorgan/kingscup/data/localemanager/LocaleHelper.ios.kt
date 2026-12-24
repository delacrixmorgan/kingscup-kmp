package com.delacrixmorgan.kingscup.data.localemanager

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.delacrixmorgan.kingscup.data.preferences.model.LocalePreference
import platform.Foundation.NSLocale
import platform.Foundation.NSURL
import platform.Foundation.preferredLanguages
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenSettingsURLString

@Suppress("EXPECT_ACTUAL_CLASSIFIERS_ARE_IN_BETA_WARNING")
actual class LocaleHelper {
    actual val canSetLanguage: Boolean = false

    // Not available
    actual fun setLanguage(languageCode: String) = Unit

    actual fun getSystemLanguage(): LocalePreference {
        val preferred = NSLocale.preferredLanguages.firstOrNull() as? String ?: return LocalePreference.Default
        return LocalePreference.fromLanguageTag(preferred) ?: LocalePreference.Default
    }

    // A language picked for this app in Settings comes first here, iOS doesn't tell apps the device's own one.
    actual fun getDeviceLanguageTag(): String {
        return NSLocale.preferredLanguages.firstOrNull() as? String ?: ""
    }

    actual fun openAppSettings() {
        val url = NSURL(string = UIApplicationOpenSettingsURLString)
        if (UIApplication.sharedApplication.canOpenURL(url)) {
            UIApplication.sharedApplication.openURL(url, options = emptyMap<Any?, Any>(), completionHandler = null)
        }
    }
}

@Composable
actual fun rememberLocaleHelper(): LocaleHelper {
    return remember { LocaleHelper() }
}