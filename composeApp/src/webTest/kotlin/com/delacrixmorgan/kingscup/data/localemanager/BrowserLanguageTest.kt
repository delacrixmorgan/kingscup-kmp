package com.delacrixmorgan.kingscup.data.localemanager

import androidx.compose.ui.text.intl.Locale
import com.delacrixmorgan.kingscup.data.preferences.model.LocalePreference
import kotlinx.browser.document
import kotlinx.browser.localStorage
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** With the browser's own list of languages, because this is about whether Compose follows it. */
class BrowserLanguageTest {
    private val helper = LocaleHelper()

    @AfterTest
    fun tearDown() {
        localStorage.clear()
        BrowserLanguage.use(LocalePreference.English)
    }

    @Test
    fun aChosenLanguageIsSaved() {
        helper.setLanguage("pt-BR")
        assertEquals(LocalePreference.BrazilianPortuguese, BrowserLanguage.chosen.value)
        assertEquals("pt-BR", localStorage.getItem("kingscup.language"))
    }

    @Test
    fun theTextsFollowEveryLanguage() = LocalePreference.entries.forEach { language ->
        BrowserLanguage.use(language)
        assertEquals(language.code, Locale.current.toLanguageTag())
        assertEquals(language, helper.getSystemLanguage())
    }

    /** It is counted apart from the language of the app. */
    @Test
    fun theBrowserKeepsItsOwnLanguage() {
        val before = helper.getDeviceLanguageTag()
        BrowserLanguage.use(LocalePreference.Lao)
        assertEquals(before, helper.getDeviceLanguageTag())
    }

    @Test
    fun screenReadersHearWhichLanguageItIs() {
        BrowserLanguage.describePage(LocalePreference.Persian)
        assertEquals("fa", document.documentElement?.getAttribute("lang"))
    }
}
