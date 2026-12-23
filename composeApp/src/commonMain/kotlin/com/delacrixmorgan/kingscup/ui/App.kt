package com.delacrixmorgan.kingscup.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import com.delacrixmorgan.kingscup.data.localemanager.rememberLocaleHelper
import com.delacrixmorgan.kingscup.data.preferences.PreferencesRepository
import com.delacrixmorgan.kingscup.logLocale
import com.delacrixmorgan.kingscup.nav.AppNavHost
import org.koin.compose.koinInject

@Composable
fun App(modifier: Modifier = Modifier) {
    val preferencesRepository = koinInject<PreferencesRepository>()
    val localeHelper = rememberLocaleHelper()
    val appLocale = localeHelper.getSystemLanguage()
    preferencesRepository.systemLocale = appLocale // Set before any screen collects localeFlow, which falls back to it

    AppNavHost(modifier = modifier)

    // Logs the language on screen rather than the saved one, which isn't applied on iOS or below Android 13.
    LaunchedEffect(appLocale) {
        logLocale(appLocale = appLocale.code, deviceLocale = localeHelper.getDeviceLanguageTag())
    }
}
