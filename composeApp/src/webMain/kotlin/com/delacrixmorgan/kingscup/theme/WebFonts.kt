package com.delacrixmorgan.kingscup.theme

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.platform.Font
import com.delacrixmorgan.kingscup.data.preferences.model.LocalePreference
import kingscup.composeapp.generated.resources.Res
import kingscup.composeapp.generated.resources.league_spartan_black
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import org.jetbrains.compose.resources.getFontResourceBytes
import org.jetbrains.compose.resources.getSystemResourceEnvironment

/**
 * Loads the fonts from webFonts/subset.mjs, only those for the language the app is in.
 *
 * When the font of a text doesn't have a letter, Compose takes it from the first font that was loaded with that letter, whatever its
 * weight. So the order matters, and each language has its own fonts instead of leaving this to Compose.
 */
internal class WebFonts(private val resolver: FontFamily.Resolver) {
    private val fonts = mutableMapOf<String, Font>()

    /** Null when they can't be loaded. The app then tries the fonts it has on phones. */
    suspend fun load(language: LocalePreference): AppFonts? {
        val code = language.code
        val headings = if (language in HeadingHeights) "${code}_black" else null
        val (regular, bold) = if (language in BodyWithOwnFont) "${code}_regular" to "${code}_bold" else "lato_regular" to "lato_bold"
        loadAll(
            buildMap {
                // Letters of language names that the fonts for other alphabets don't have. League Spartan has some, but is too heavy
                put("names_lato", FontWeight.Bold)
                // The Latin letters of headings that have their own font
                put(LEAGUE_SPARTAN, FontWeight.Black)
                headings?.let { put(it, FontWeight.Black) }
                put(regular, FontWeight.Normal)
                put(bold, FontWeight.Bold)
                // For the list of languages, which has all of them at once
                BodyWithOwnFont.forEach { put("names_${it.code}", FontWeight.Bold) }
                put("emoji", FontWeight.Normal)
            }
        )
        val leagueSpartan = familyOf(LEAGUE_SPARTAN) ?: return null
        val ownHeadings = headings?.let { familyOf(it) }
        return AppFonts(
            numbers = leagueSpartan,
            headings = ownHeadings ?: leagueSpartan,
            body = familyOf(regular, bold) ?: return null,
            minLineHeight = if (ownHeadings != null) HeadingHeights.getValue(language) else 0F,
        )
    }

    private fun familyOf(vararg names: String): FontFamily? {
        return names.mapNotNull { fonts[it] }.takeIf { it.size == names.size }?.let { FontFamily(it) }
    }

    /** Downloads them next to each other, but hands them to Compose in this order. */
    private suspend fun loadAll(weights: Map<String, FontWeight>) = coroutineScope {
        weights.filterKeys { it !in fonts }
            .map { (name, weight) -> async { bytesOf(name)?.let { name to Font(name, it, weight) } } }
            .awaitAll()
            .filterNotNull()
            .forEach { (name, font) ->
                resolver.preload(FontFamily(font))
                fonts[name] = font
            }
    }

    private suspend fun bytesOf(name: String): ByteArray? = try {
        if (name == LEAGUE_SPARTAN) {
            getFontResourceBytes(getSystemResourceEnvironment(), Res.font.league_spartan_black)
        } else {
            Res.readBytes("files/fonts/$name.woff2")
        }
    } catch (e: CancellationException) {
        throw e
    } catch (_: Throwable) {
        null // For example no connection. The next language or visit tries again
    }

    private companion object {
        const val LEAGUE_SPARTAN = "league_spartan"

        /** Lato doesn't have their letters. */
        val BodyWithOwnFont = setOf(
            LocalePreference.Chinese,
            LocalePreference.Hebrew,
            LocalePreference.Japanese,
            LocalePreference.Korean,
            LocalePreference.Lao,
            LocalePreference.Persian,
            LocalePreference.Thai,
        )

        /**
         * League Spartan doesn't have their letters, and the fonts that do are taller. With less line height than this, as a part of
         * the size, the marks above and below the letters are cut off.
         */
        val HeadingHeights = mapOf(
            LocalePreference.Chinese to 1.35F,
            LocalePreference.Greek to 1.3F,
            LocalePreference.Hebrew to 1.3F,
            LocalePreference.Japanese to 1.35F,
            LocalePreference.Korean to 1.35F,
            LocalePreference.Lao to 1.65F,
            LocalePreference.Persian to 1.55F,
            LocalePreference.Russian to 1.3F,
            LocalePreference.Thai to 1.55F,
            LocalePreference.Ukrainian to 1.3F,
        )
    }
}
