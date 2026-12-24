package com.delacrixmorgan.kingscup.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/**
 * The type of the app, with sizes for a 360-wide phone. See docs/redesign/REFERENCE.md.
 */
@Immutable
data class LoudType(
    val cardNumber: TextStyle,
    val cardsLeft: TextStyle,
    val gameOver: TextStyle,
    val ruleName: TextStyle,
    val sheetTitle: TextStyle,
    val taunt: TextStyle,
    val ruleText: TextStyle,
    val settingsRow: TextStyle,
    val deckRow: TextStyle,
    val small: TextStyle,
    val ruleNameField: TextStyle,
    val ruleTextField: TextStyle,
    val button: TextStyle,
)

val loudType: LoudType
    @Composable get() {
        val (numbers, display, body, minLineHeight) = appFonts
        return LoudType(
            cardNumber = loudStyle(numbers, FontWeight.Black, size = 104.sp, lineHeight = 0.74F, letterSpacing = -0.06F),
            cardsLeft = loudStyle(numbers, FontWeight.Black, size = 96.sp, lineHeight = 0.74F, letterSpacing = -0.06F),
            gameOver = loudStyle(display, FontWeight.Black, size = 58.sp, lineHeight = 0.88F, letterSpacing = -0.04F),
            ruleName = loudStyle(display, FontWeight.Black, size = 37.sp, lineHeight = 0.94F, letterSpacing = -0.03F),
            sheetTitle = loudStyle(display, FontWeight.Black, size = 30.sp, lineHeight = maxOf(1F, minLineHeight), letterSpacing = -0.03F),
            taunt = loudStyle(display, FontWeight.Black, size = 25.sp, lineHeight = maxOf(1F, minLineHeight), letterSpacing = -0.02F),
            ruleText = loudStyle(body, FontWeight.Bold, size = 18.sp, lineHeight = 1.25F),
            settingsRow = loudStyle(body, FontWeight.Bold, size = 17.sp, lineHeight = 1.25F),
            deckRow = loudStyle(display, FontWeight.Black, size = 22.sp, lineHeight = 1.05F, letterSpacing = -0.02F),
            small = loudStyle(body, FontWeight.Normal, size = 15.sp, lineHeight = 1.3F),
            ruleNameField = loudStyle(display, FontWeight.Black, size = 34.sp, lineHeight = maxOf(1F, minLineHeight), letterSpacing = -0.03F),
            ruleTextField = loudStyle(body, FontWeight.Bold, size = 19.sp, lineHeight = maxOf(1.3F, minLineHeight)),
            button = loudStyle(display, FontWeight.Black, size = 21.sp, lineHeight = maxOf(1F, minLineHeight), letterSpacing = -0.02F),
        )
    }

/** Line height and letter spacing are relative to the size, so they stay right when the size changes. */
private fun loudStyle(
    fontFamily: FontFamily,
    fontWeight: FontWeight,
    size: TextUnit,
    lineHeight: Float,
    letterSpacing: Float = 0F,
) = TextStyle(
    fontFamily = fontFamily,
    fontWeight = fontWeight,
    fontSize = size,
    lineHeight = lineHeight.em,
    letterSpacing = letterSpacing.em,
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
)
