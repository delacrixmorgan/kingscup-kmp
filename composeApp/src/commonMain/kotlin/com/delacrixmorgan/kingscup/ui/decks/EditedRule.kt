package com.delacrixmorgan.kingscup.ui.decks

import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.maxLengthTrim
import androidx.compose.foundation.text.input.then
import com.delacrixmorgan.kingscup.data.card.model.BuiltInRule
import com.delacrixmorgan.kingscup.data.card.model.CustomRule
import com.delacrixmorgan.kingscup.data.card.model.Rule
import com.delacrixmorgan.kingscup.data.card.model.spareRules
import com.delacrixmorgan.kingscup.data.game.GameCard
import com.delacrixmorgan.kingscup.ui.component.loud.RuleText

/**
 * What a card says after someone changed [startedFrom].
 *
 * Without changes it stays the rule it was, so a built-in one keeps following the app's language.
 *
 * @param text The words of [startedFrom] before they were changed.
 */
internal fun editedRule(startedFrom: Rule, text: RuleText, pickedEmoji: String?, name: String, description: String): Rule {
    val edited = RuleText(editedEmoji(startedFrom, text, pickedEmoji, name), name, description)
    return if (edited == text) startedFrom else CustomRule(edited.emoji, edited.label, edited.description)
}

/** A rule with the same name keeps its emoji, and a new one gets a pen until someone picks something better. */
internal fun editedEmoji(startedFrom: Rule, text: RuleText, pickedEmoji: String?, name: String): String = when {
    pickedEmoji != null -> pickedEmoji
    name == text.label || startedFrom is CustomRule -> text.emoji
    else -> NEW_RULE_EMOJI
}

/**
 * The ready-made rules someone can choose instead of [current].
 *
 * @param original What the card said when it was opened. Together with the card's own rule from Classic, this is a way back.
 */
internal fun rulesToSwapIn(card: GameCard, original: Rule, current: Rule): List<BuiltInRule> {
    val waysBack = listOfNotNull(original as? BuiltInRule, card.classicRule)
    return (waysBack + if (card.isJoker) emptyList() else spareRules).distinct().filter { it != current }
}

/**
 * Leaves out what doesn't fit anymore. Some translations are longer than what people may type, and those can still be
 * made shorter bit by bit.
 */
internal fun limitedTo(maxLength: Int, startText: String): InputTransformation =
    InputTransformation.maxLengthTrim(maxOf(maxLength, startText.length)).then(NoHalfEmoji)

/** Most emoji count as two characters, and cutting one in half leaves something that can't be shown or saved. */
private object NoHalfEmoji : InputTransformation {
    override fun TextFieldBuffer.transformInput() {
        val text = asCharSequence()
        for (index in length - 1 downTo 0) {
            val isHalf = when {
                text[index].isHighSurrogate() -> index + 1 >= length || !text[index + 1].isLowSurrogate()
                text[index].isLowSurrogate() -> index == 0 || !text[index - 1].isHighSurrogate()
                else -> false
            }
            if (isHalf) replace(index, index + 1, "")
        }
    }
}

private const val NEW_RULE_EMOJI = "✍\uFE0F"
internal const val MAX_NAME_LENGTH = 30
internal const val MAX_DESCRIPTION_LENGTH = 140
