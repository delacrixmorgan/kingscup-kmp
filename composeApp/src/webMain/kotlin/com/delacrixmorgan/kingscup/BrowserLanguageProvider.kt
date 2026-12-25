package com.delacrixmorgan.kingscup

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.delacrixmorgan.kingscup.data.localemanager.BrowserLanguage
import com.delacrixmorgan.kingscup.data.localemanager.LocaleHelper
import com.delacrixmorgan.kingscup.data.preferences.model.LocalePreference
import com.delacrixmorgan.kingscup.theme.AppFonts
import com.delacrixmorgan.kingscup.theme.LocalAppFonts
import com.delacrixmorgan.kingscup.theme.WebFonts

private val rightToLeftLanguages = setOf(LocalePreference.Hebrew, LocalePreference.Persian)

private class ShownLanguage(val language: LocalePreference, val fonts: AppFonts?)

/** Draws everything below it again when it changes. Without this, texts would stay in the old language. */
private val LocalShownLanguage = staticCompositionLocalOf<ShownLanguage?> { null }

/** Shows the app once the fonts for its language are there, and again in another language when someone picks one. */
@Composable
internal fun BrowserLanguageProvider(content: @Composable () -> Unit) {
    val resolver = LocalFontFamilyResolver.current
    val webFonts = remember(resolver) { WebFonts(resolver) }
    val chosen by BrowserLanguage.chosen.collectAsStateWithLifecycle()
    var shown by remember { mutableStateOf<ShownLanguage?>(null) }
    LaunchedEffect(webFonts, chosen) {
        val language = chosen ?: LocaleHelper().getSystemLanguage()
        val fonts = webFonts.load(language)
        chosen?.let(BrowserLanguage::use) // Only now, because the old language stays until its fonts are there
        BrowserLanguage.describePage(language)
        shown = ShownLanguage(language, fonts)
    }
    shown?.let {
        CompositionLocalProvider(
            LocalShownLanguage provides it,
            LocalAppFonts provides it.fonts,
            LocalLayoutDirection provides if (it.language in rightToLeftLanguages) LayoutDirection.Rtl else LayoutDirection.Ltr,
            content = content,
        )
    }
}
