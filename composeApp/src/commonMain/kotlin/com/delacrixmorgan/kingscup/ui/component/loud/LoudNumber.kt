package com.delacrixmorgan.kingscup.ui.component.loud

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit

/**
 * A big number, as on the cards. It takes up less height than the font asks for, which a line height alone can't do:
 * Android adds that space back above the first line. So this places the text by its baseline instead.
 *
 * It is as big as it gets already, so it doesn't follow the text size of the phone.
 */
@Composable
fun LoudNumber(text: String, size: Dp, color: Color, style: TextStyle, modifier: Modifier = Modifier) {
    Text(
        text = loudNumberText(text, style),
        modifier = modifier.layout { measurable, constraints ->
            val placeable = measurable.measure(constraints.copy(minHeight = 0))
            layout(placeable.width, (size * LoudNumberDefaults.LINE_HEIGHT).roundToPx()) {
                placeable.place(0, (size * LoudNumberDefaults.BASELINE).roundToPx() - placeable[FirstBaseline])
            }
        },
        color = color,
        style = style.loudNumber(size, LocalDensity.current),
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Visible,
    )
}

/** The text and style that a [LoudNumber] of this size is drawn in, to measure it beforehand. */
internal fun TextStyle.loudNumber(size: Dp, density: Density): TextStyle =
    with(density) { copy(fontSize = size.toSp(), letterSpacing = TextUnit.Unspecified) }

/** Without letter spacing after the last digit, because only iOS counts that in the width. */
internal fun loudNumberText(text: String, style: TextStyle): AnnotatedString = buildAnnotatedString {
    withStyle(SpanStyle(letterSpacing = style.letterSpacing)) { append(text.dropLast(1)) }
    append(text.takeLast(1))
}

/** Relative to the size of the number. */
object LoudNumberDefaults {
    const val LINE_HEIGHT = 0.74F
    const val BASELINE = 0.61F

    /** The middle of the digits, which sits a little above the middle of the line. */
    const val MIDDLE = 0.28F
}
