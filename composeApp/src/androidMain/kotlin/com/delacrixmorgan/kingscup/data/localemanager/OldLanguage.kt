package com.delacrixmorgan.kingscup.data.localemanager

import android.app.LocaleManager
import android.content.Context
import android.os.Build
import android.os.LocaleList
import com.delacrixmorgan.kingscup.data.preferences.PreferencesRepository
import java.io.IOException

/**
 * Puts back the language someone chose in 2026.6 or older. Android forgets it when one of those is updated, because it only
 * knew two of their languages. They never noticed, as they set the language again each time they started.
 *
 * Before Android 13 choosing a language did nothing in those versions, so there is nothing to put back.
 */
suspend fun restoreOldLanguage(context: Context, preferencesRepository: PreferencesRepository) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val oldLanguage = preferencesRepository.oldLanguage() ?: return
    val localeManager = context.getSystemService(LocaleManager::class.java) ?: return
    val current = localeManager.applicationLocales
    // Android takes a moment after the update, and the app can be open before that. So this keeps the old one for next time.
    if (!current.isEmpty && current[0].toLanguageTag() == oldLanguage.code) return

    if (current.isEmpty && oldLanguage != LocaleHelper(context).getSystemLanguage()) {
        localeManager.applicationLocales = LocaleList.forLanguageTags(oldLanguage.code)
    }
    try {
        preferencesRepository.forgetOldLanguage()
    } catch (_: IOException) {
        // The phone is full. The language is back, and next time there is nothing left to do but this.
    }
}
