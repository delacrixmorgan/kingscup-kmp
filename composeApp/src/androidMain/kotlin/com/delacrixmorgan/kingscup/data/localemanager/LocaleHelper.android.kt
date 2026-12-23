package com.delacrixmorgan.kingscup.data.localemanager

import android.app.LocaleManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.LocaleList
import android.provider.Settings
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.LocaleManagerCompat
import androidx.core.os.ConfigurationCompat
import androidx.core.os.LocaleListCompat
import com.delacrixmorgan.kingscup.data.preferences.model.LocalePreference

@Suppress("EXPECT_ACTUAL_CLASSIFIERS_ARE_IN_BETA_WARNING")
actual class LocaleHelper(private val context: Context) {

    actual fun getSystemLanguage(): LocalePreference {
        val locale = ConfigurationCompat.getLocales(context.resources.configuration)[0]
        // Not toLanguageTag(): older Android versions report Indonesian as "in" and Hebrew as "iw", which Compose
        // resources don't find either, so the app is in English there.
        return locale?.let { LocalePreference.fromLanguageTag("${it.language}-${it.country}") } ?: LocalePreference.Default
    }

    // The app's own configuration reports the language picked in the app, so this asks the system instead.
    actual fun getDeviceLanguageTag(): String {
        return LocaleManagerCompat.getSystemLocales(context)[0]?.toLanguageTag().orEmpty()
    }

    actual fun setLanguage(languageCode: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.getSystemService(LocaleManager::class.java).applicationLocales = LocaleList.forLanguageTags(languageCode)
        } else {
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(languageCode))
        }
    }

    actual fun openAppSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
            }
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}

@Composable
actual fun rememberLocaleHelper(): LocaleHelper {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current // Changes with the language, as the activity isn't recreated
    return remember(context, configuration) { LocaleHelper(context) }
}