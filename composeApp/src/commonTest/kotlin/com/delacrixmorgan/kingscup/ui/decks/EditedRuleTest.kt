package com.delacrixmorgan.kingscup.ui.decks

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.InputTransformation
import com.delacrixmorgan.kingscup.data.card.model.Card
import com.delacrixmorgan.kingscup.data.card.model.CustomRule
import com.delacrixmorgan.kingscup.data.card.model.Normal
import com.delacrixmorgan.kingscup.data.card.model.spareRules
import com.delacrixmorgan.kingscup.data.game.GameCard
import com.delacrixmorgan.kingscup.ui.component.animatedEmoji
import com.delacrixmorgan.kingscup.ui.component.loud.RuleText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class EditedRuleTest {
    private val nine = GameCard(Card.SuitType.Club, Card.RankType.Nine)
    private val text = RuleText("🐍", "Snake Eyes", "Don't look")

    @Test
    fun aBuiltInRuleWithoutChangesStaysTranslated() {
        assertEquals(Normal.SnakeEyes, editedRule(Normal.SnakeEyes, text, null, "Snake Eyes", "Don't look"))
    }

    @Test
    fun aRuleWithTheSameNameKeepsItsEmoji() {
        assertEquals(
            CustomRule("🐍", "Snake Eyes", "Look away"),
            editedRule(Normal.SnakeEyes, text, null, "Snake Eyes", "Look away"),
        )
    }

    @Test
    fun aNewNameGetsAPenAndKeepsItAfterwards() {
        val hat = editedRule(Normal.SnakeEyes, text, null, "Hat", "Wear the hat") as CustomRule
        assertEquals("✍️", hat.emoji)

        val top = CustomRule("🎩", "Hat", "Wear the hat")
        val topText = RuleText(top.emoji, top.label, top.description)
        assertEquals(CustomRule("🎩", "Top hat", "Wear it"), editedRule(top, topText, null, "Top hat", "Wear it"))
    }

    @Test
    fun aPickedEmojiStaysWhateverTheNameBecomes() {
        assertEquals(CustomRule("🤠", "Snake Eyes", "Don't look"), editedRule(Normal.SnakeEyes, text, "🤠", "Snake Eyes", "Don't look"))
        assertEquals(CustomRule("🤠", "Moo", "Don't look"), editedRule(Normal.SnakeEyes, text, "🤠", "Moo", "Don't look"))
    }

    @Test
    fun pickingTheSameEmojiChangesNothing() {
        assertEquals(Normal.SnakeEyes, editedRule(Normal.SnakeEyes, text, "🐍", "Snake Eyes", "Don't look"))
    }

    @Test
    fun thirtyEmojiCanBePicked() {
        assertEquals(30, animatedEmoji.size)
        assertTrue(text.emoji in animatedEmoji)
    }

    @Test
    fun theRuleThatIsAlreadyThereIsNotOffered() {
        val snakeEyes = nine.classicRule
        assertEquals(spareRules, rulesToSwapIn(nine, original = snakeEyes, current = snakeEyes))
        assertEquals(
            listOf(snakeEyes) + (spareRules - Normal.Rhyme),
            rulesToSwapIn(nine, original = snakeEyes, current = Normal.Rhyme),
        )
    }

    @Test
    fun aChangedCardCanGoBack() {
        val hat = CustomRule("🎩", "Hat", "Wear the hat")
        assertEquals(listOf(nine.classicRule) + spareRules, rulesToSwapIn(nine, original = hat, current = hat))
        assertTrue(Normal.Rhyme in rulesToSwapIn(nine, original = Normal.Rhyme, current = hat))
    }

    @Test
    fun jokersOnlyOfferTheirOwnRule() {
        val joker = GameCard.jokers.first()
        val hat = CustomRule("🎩", "Hat", "Wear the hat")
        assertEquals(emptyList(), rulesToSwapIn(joker, joker.classicRule, joker.classicRule))
        assertEquals(listOf(joker.classicRule), rulesToSwapIn(joker, hat, hat))
    }

    private fun InputTransformation.typed(start: String, typed: String): String {
        val state = TextFieldState(start)
        state.edit {
            append(typed)
            with(this@typed) { transformInput() }
        }
        return state.text.toString()
    }

    @Test
    fun whatDoesNotFitIsLeftOut() {
        assertEquals("12345", limitedTo(5, "").typed("", "12345678"))
        assertEquals("12345", limitedTo(5, "").typed("1234", "5678"))
    }

    @Test
    fun aLongTranslationStaysWholeButCannotGrow() {
        val long = "x".repeat(8)
        assertEquals(long, limitedTo(5, long).typed(long, ""))
        assertEquals(long, limitedTo(5, long).typed(long, "y"))
    }

    @Test
    fun emojiAreNeverCutInHalf() {
        assertEquals("1234", limitedTo(5, "").typed("1234", "🍻"))
        assertEquals("123🍻", limitedTo(5, "").typed("123", "🍻"))
        assertFalse(limitedTo(5, "").typed("1234", "🍻🍻").any { it.isSurrogate() })
    }
}
