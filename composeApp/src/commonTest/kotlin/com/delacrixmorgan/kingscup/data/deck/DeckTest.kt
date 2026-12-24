package com.delacrixmorgan.kingscup.data.deck

import com.delacrixmorgan.kingscup.data.card.model.Card
import com.delacrixmorgan.kingscup.data.card.model.CustomRule
import com.delacrixmorgan.kingscup.data.card.model.Joker
import com.delacrixmorgan.kingscup.data.card.model.Normal
import com.delacrixmorgan.kingscup.data.card.model.builtInRules
import com.delacrixmorgan.kingscup.data.game.Game
import com.delacrixmorgan.kingscup.data.game.GameCard
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class DeckTest {
    private val typed = CustomRule(emoji = "✍️", label = "Toast", description = "Give a toast!")
    private val king = GameCard(Card.SuitType.Heart, Card.RankType.King)

    @Test
    fun everyCardHasARuleInClassic() {
        assertEquals(Normal.King, Deck.Classic.ruleFor(king))
        val rules = (GameCard.suited + GameCard.jokers).map { Deck.Classic.ruleFor(it) }
        assertEquals(13 + 12, rules.toSet().size)
    }

    @Test
    fun changedCardChangesInAllSuitsAndLeavesClassicAlone() {
        val deck = Deck(id = "mine", name = "Mine").withRule(king, typed)
        Card.SuitType.entries.filterNot { it == Card.SuitType.Joker }.forEach { suit ->
            assertEquals(typed, deck.ruleFor(GameCard(suit, Card.RankType.King)))
        }
        assertEquals(Normal.QuestionMaster, deck.ruleFor(GameCard(Card.SuitType.Heart, Card.RankType.Queen)))
        assertEquals(Normal.King, Deck.Classic.ruleFor(king))
    }

    @Test
    fun jokersChangeOneAtATime() {
        val (first, second) = GameCard.jokers
        val deck = Deck(id = "mine", name = "Mine").withRule(first, typed)
        assertEquals(typed, deck.ruleFor(first))
        assertEquals(Joker.NoFirstNames, deck.ruleFor(second))
    }

    @Test
    fun ringOfFireChangesThreeCards() {
        val changed = GameCard.suited.filter { Deck.RingOfFire.ruleFor(it) != it.classicRule }.map { it.rank }.toSet()
        assertEquals(setOf(Card.RankType.Jack, Card.RankType.Nine, Card.RankType.Four), changed)
    }

    @Test
    fun aCopyHasTheSameRulesAndCanBeChanged() {
        val copy = Deck.RingOfFire.copyNamed("Mine")
        assertEquals("Mine", copy.name)
        assertEquals(Deck.RingOfFire.rankRules, copy.rankRules)
        assertFalse(copy.isBuiltIn)
        assertNotEquals(copy.id, Deck.RingOfFire.copyNamed("Mine").id)
    }

    @Test
    fun backToTheClassicRuleLeavesNothingBehind() {
        val nine = GameCard(Card.SuitType.Club, Card.RankType.Nine)
        val joker = GameCard.jokers.first()
        val deck = Deck(id = "mine", name = "Mine")
        assertEquals(deck, deck.withRule(nine, typed).withRule(nine, Normal.SnakeEyes))
        assertEquals(deck, deck.withRule(joker, typed).withRule(joker, Joker.Viking))
        assertEquals(Normal.SnakeEyes, Deck.RingOfFire.copyNamed("Mine").withRule(nine, Normal.SnakeEyes).ruleFor(nine))
    }

    @Test
    fun editedKingStillCounts() {
        val deck = Deck(id = "mine", name = "Mine").withRule(king, typed)
        var game = Game.deal(jokers = true)
        game.cards.indices.filter { game.cards[it].isKing }.forEach { position ->
            game = game.pull(position)
            assertEquals(typed, deck.ruleFor(game.openCard!!))
            game = game.putAway()
        }
        assertTrue(game.isOver)
    }

    /** These are in people's saved decks. Renaming one would lose their changes. */
    @Test
    fun ruleIdsStayTheSame() {
        assertEquals(
            setOf(
                "King", "QuestionMaster", "NeverHaveIEver", "Categories", "SnakeEyes", "Mate", "Heaven", "Chicks", "Dudes",
                "ThumbMaster", "Me", "You", "Waterfall", "Countdown", "Rhyme", "SwapCups", "TellAJoke",
                "Floor", "MakeARule",
                "Viking", "NoFirstNames", "NoPointing", "TRexArms", "BeLikeBilly", "IWillTellYouWhat", "NoPhones",
                "NoSwearing", "Photographer", "LastOneLaughing", "LeftHand", "Toilet",
            ),
            builtInRules.map { it.id }.toSet()
        )
        assertEquals(31, builtInRules.size)
    }
}
