@file:OptIn(ExperimentalWasmJsInterop::class)

package com.delacrixmorgan.kingscup.data.localemanager

import com.delacrixmorgan.kingscup.data.preferences.model.LocalePreference
import kotlinx.browser.document
import kotlinx.browser.localStorage
import kotlinx.browser.window
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.w3c.dom.events.Event
import kotlin.js.ExperimentalWasmJsInterop
import kotlin.js.js

/** The language someone picked in the app. A phone keeps it for the app, but a browser only knows its own language. */
internal object BrowserLanguage {
    private const val KEY = "kingscup.language"

    private val _chosen = MutableStateFlow(saved())

    /** Null when nobody picked one, so the app follows the browser. */
    val chosen: StateFlow<LocalePreference?> = _chosen.asStateFlow()

    fun choose(language: LocalePreference) {
        try {
            localStorage.setItem(KEY, language.code)
        } catch (_: Throwable) {
            // The browser can't save, so it is only for this visit
        }
        _chosen.value = language
    }

    private fun saved(): LocalePreference? = try {
        localStorage.getItem(KEY)?.let(LocalePreference::fromLanguageTag)
    } catch (_: Throwable) {
        null
    }

    /**
     * Makes everything that asks the browser for its languages get [language] instead, as Compose does to choose the texts. It
     * can't be told in another way. What asks for a single language, such as [LocaleHelper.getDeviceLanguageTag], still gets the
     * browser's own.
     *
     * Texts that are already there need to be drawn again after this.
     */
    fun use(language: LocalePreference) {
        overrideLanguages(language.code)
        window.dispatchEvent(Event("languagechange")) // Compose only asks again after this
    }

    /** For screen readers and translation tools. */
    fun describePage(language: LocalePreference) {
        document.documentElement?.setAttribute("lang", language.code)
    }
}

private fun overrideLanguages(code: String): Unit =
    js("Object.defineProperty(window.navigator, 'languages', { get: function() { return [code]; }, configurable: true })")
