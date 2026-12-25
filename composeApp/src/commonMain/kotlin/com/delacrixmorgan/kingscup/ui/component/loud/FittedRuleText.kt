package com.delacrixmorgan.kingscup.ui.component.loud

import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Constraints
import kotlin.math.ceil

/** Text in a size and width that were found to fit. */
internal class FittedText(val text: String, val style: TextStyle, val width: Int)

internal class FittedRuleText(val label: FittedText, val description: FittedText)

/**
 * Finds the size at which a rule fits its half of the card. Most rules keep their full size. Longer ones, often in
 * translation, first lose their empty lines and then get a little smaller.
 */
internal fun TextMeasurer.fitRule(
    rule: RuleText,
    labelStyle: TextStyle,
    descriptionStyle: TextStyle,
    maxWidth: Int,
    maxHeight: Int,
): FittedRuleText {
    fun fits(description: String, scale: Float): Boolean {
        val constraints = Constraints(maxWidth = maxWidth)
        val labelLayout = measure(rule.label, labelStyle * scale, constraints = constraints)
        val descriptionLayout = measure(description, descriptionStyle * scale, constraints = constraints)
        return labelLayout.size.height + descriptionLayout.size.height <= maxHeight &&
            labelLayout.longestWord <= maxWidth && descriptionLayout.longestWord <= maxWidth
    }

    var description = rule.description
    var scale = 1F
    if (!fits(description, scale)) {
        description = description.replace("\n\n", "\n")
        while (scale > SMALLEST_SCALE && !fits(description, scale)) scale -= SCALE_STEP
    }
    return FittedRuleText(
        label = balance(rule.label, labelStyle * scale, maxWidth),
        description = balance(description, descriptionStyle * scale, maxWidth),
    )
}

/** Finds the size at which one text fits, in lines of about the same length. */
internal fun TextMeasurer.fitText(text: String, style: TextStyle, maxWidth: Int, maxHeight: Int): FittedText {
    fun fits(scale: Float): Boolean {
        val layout = measure(text, style * scale, constraints = Constraints(maxWidth = maxWidth))
        return layout.size.height <= maxHeight && layout.longestWord <= maxWidth
    }

    var scale = 1F
    while (scale > SMALLEST_SCALE && !fits(scale)) scale -= SCALE_STEP
    return balance(text, style * scale, maxWidth)
}

/** Makes the lines about equally long, by finding the narrowest width that doesn't need another line. */
private fun TextMeasurer.balance(text: String, style: TextStyle, maxWidth: Int): FittedText {
    val widest = measure(text, style, constraints = Constraints(maxWidth = maxWidth))
    if (widest.lineCount == 1) return FittedText(text, style, maxWidth)

    var low = widest.longestWord.coerceAtMost(maxWidth)
    var high = maxWidth
    val closeEnough = maxWidth / 50 // Nobody sees the difference, and every step costs a measurement
    while (high - low > closeEnough) {
        val middle = (low + high) / 2
        val lines = measure(text, style, constraints = Constraints(maxWidth = middle)).lineCount
        if (lines <= widest.lineCount) high = middle else low = middle + 1
    }
    return FittedText(text, style, high)
}

private val TextLayoutResult.longestWord: Int
    get() = ceil(multiParagraph.intrinsics.minIntrinsicWidth).toInt()

/** The line height and letter spacing are relative, so they follow. */
private operator fun TextStyle.times(scale: Float): TextStyle = copy(fontSize = fontSize * scale)

private const val SMALLEST_SCALE = 0.7F
private const val SCALE_STEP = 0.05F
