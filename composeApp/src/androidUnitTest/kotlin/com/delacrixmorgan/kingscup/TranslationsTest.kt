package com.delacrixmorgan.kingscup

import com.delacrixmorgan.kingscup.data.preferences.model.LocalePreference
import com.delacrixmorgan.kingscup.ui.decks.MAX_DESCRIPTION_LENGTH
import com.delacrixmorgan.kingscup.ui.decks.MAX_NAME_LENGTH
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** A line that is missing in a language shows in English, and a wrong placeholder crashes or shows as it is. */
class TranslationsTest {
    private val english = textsIn("values")
    private val translations = LocalePreference.entries.filter { it != LocalePreference.English }.associateWith { textsIn(it.folder) }

    private val LocalePreference.folder get() = "values-" + code.replace("-", "-r")

    private fun textsIn(folder: String): Map<String, String> {
        val file = File("src/commonMain/composeResources/$folder/strings.xml")
        val strings = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).getElementsByTagName("string")
        val texts = (0 until strings.length).map { strings.item(it) as Element }.map { it.getAttribute("name") to it.textContent }
        assertEquals(texts.size, texts.toMap().size, "A line is in $folder twice")
        return texts.toMap()
    }

    @Test
    fun everyLanguageHasEveryLine() = translations.forEach { (language, texts) ->
        assertEquals(emptySet(), english.keys - texts.keys, "Missing in $language")
        assertEquals(emptySet(), texts.keys - english.keys, "Not in English, but in $language")
        assertEquals(emptySet(), texts.filterValues { it.isBlank() }.keys, "Empty in $language")
    }

    @Test
    fun everyLineHasThePlaceholdersOfTheEnglishOne() = translations.forEach { (language, texts) ->
        texts.forEach { (name, text) -> assertEquals(placeholdersIn(english.getValue(name)), placeholdersIn(text), "$name in $language") }
    }

    private fun placeholdersIn(text: String) = Regex("%\\S?\\S?\\S?").findAll(text).map { it.value.take(4) }.toList().sorted()

    /** People can write a rule or deck name up to these lengths. Some older translations are longer. */
    @Test
    fun theNewNamesAndRulesFitInTheirFields() = translations.forEach { (language, texts) ->
        listOf("rules_floorLabel", "rules_makeARuleLabel", "deck_defaultName").forEach {
            assertTrue(texts.getValue(it).length <= MAX_NAME_LENGTH, "$it in $language")
        }
        listOf("rules_floorDescription", "rules_makeARuleDescription").forEach {
            assertTrue(texts.getValue(it).length <= MAX_DESCRIPTION_LENGTH, "$it in $language")
        }
    }

    /** Links in git. Without them the app is in English on older Android versions, which use old codes for these languages. */
    @Test
    fun hebrewAndIndonesianAreAlsoThereUnderTheirOldCodes() {
        mapOf("iw" to LocalePreference.Hebrew, "in" to LocalePreference.Indonesian).forEach { (oldCode, language) ->
            assertEquals(textsIn(language.folder), textsIn("values-$oldCode"))
            assertEquals(language, LocalePreference.fromLanguageTag(oldCode))
        }
    }

    /** Android forgets a chosen language that isn't in this list each time the app is updated. */
    @Test
    fun androidKnowsEveryLanguage() {
        val file = File("src/androidMain/res/xml/locale_config.xml")
        val locales = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).getElementsByTagName("locale")
        val codes = (0 until locales.length).map { (locales.item(it) as Element).getAttribute("android:name") }
        assertEquals(LocalePreference.entries.map { it.code }, codes)
    }
}
