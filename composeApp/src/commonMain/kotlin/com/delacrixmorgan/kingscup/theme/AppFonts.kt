package com.delacrixmorgan.kingscup.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import kingscup.composeapp.generated.resources.Res
import kingscup.composeapp.generated.resources.lato_bold
import kingscup.composeapp.generated.resources.lato_regular
import kingscup.composeapp.generated.resources.league_spartan_black
import org.jetbrains.compose.resources.Font

/**
 * @property numbers For the big numbers, which are the same in every language.
 * @property headings Only in [FontWeight.Black].
 * @property body In [FontWeight.Normal] and [FontWeight.Bold].
 * @property minLineHeight For texts that are cut off when they are higher than their line height, as a part of their size.
 */
@Immutable
data class AppFonts(val numbers: FontFamily, val headings: FontFamily, val body: FontFamily, val minLineHeight: Float = 0F)

/**
 * Other fonts for the language the app is in. Null on phones, which find the letters that the app's fonts don't have in their
 * own ones. A browser doesn't do that.
 */
val LocalAppFonts = staticCompositionLocalOf<AppFonts?> { null }

internal val appFonts: AppFonts
    @Composable get() = LocalAppFonts.current ?: run {
        val leagueSpartan = FontFamily(Font(Res.font.league_spartan_black, weight = FontWeight.Black))
        val lato = FontFamily(
            Font(Res.font.lato_bold, weight = FontWeight.Bold),
            Font(Res.font.lato_regular, weight = FontWeight.Normal),
        )
        AppFonts(numbers = leagueSpartan, headings = leagueSpartan, body = lato)
    }
