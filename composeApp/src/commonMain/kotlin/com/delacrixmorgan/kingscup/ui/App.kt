package com.delacrixmorgan.kingscup.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import com.delacrixmorgan.kingscup.data.localemanager.rememberLocaleHelper
import com.delacrixmorgan.kingscup.logLocale
import com.delacrixmorgan.kingscup.nav.AppNavDisplay

@Composable
fun App(modifier: Modifier = Modifier) {
    val localeHelper = rememberLocaleHelper()
    val appLocale = localeHelper.getSystemLanguage()

    AppNavDisplay(modifier = modifier)

    LaunchedEffect(appLocale) {
        logLocale(appLocale = appLocale.code, deviceLocale = localeHelper.getDeviceLanguageTag())
    }
}
