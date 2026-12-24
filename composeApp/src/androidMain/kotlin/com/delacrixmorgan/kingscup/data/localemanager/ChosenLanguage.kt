package com.delacrixmorgan.kingscup.data.localemanager

import android.app.Activity
import android.os.Build
import android.os.LocaleList
import android.text.TextUtils
import androidx.appcompat.app.AppCompatDelegate

/**
 * Before Android 13 AppCompat takes care of the language chosen in the app, with two gaps that these fill. From then on
 * Android does it itself.
 *
 * This one is for after each change of the phone, such as turning it or dark mode in the evening. AppCompat then goes back
 * to the language that the app was started in.
 */
fun Activity.keepChosenLanguage() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) return
    val chosen = AppCompatDelegate.getApplicationLocales()
    val language = chosen[0] ?: return
    LocaleList.setDefault(LocaleList.forLanguageTags(chosen.toLanguageTags()))
    window.decorView.layoutDirection = TextUtils.getLayoutDirectionFromLocale(language)
}

/** For when a language is chosen. AppCompat doesn't tell the views, so everything that isn't new would stay in the old one. */
fun Activity.showChosenLanguage() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) return
    keepChosenLanguage()
    window.decorView.dispatchConfigurationChanged(resources.configuration)
}
