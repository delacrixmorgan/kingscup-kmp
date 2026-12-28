package com.delacrixmorgan.kingscup.data.game

import com.delacrixmorgan.kingscup.data.card.model.Card
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GameTest {
    private val game = Game.deal(jokers = true, random = Random(1))

    private fun Game.positions(matches: (GameCard) -> Boolean) = cards.indices.filter { matches(cards[it]) }
    private fun Game.pullAndPutAway(position: Int) = pull(position).putAway()
    private fun Game.pullKings(count: Int) = positions { it.isKing }.take(count).fold(this) { game, king -> game.pullAndPutAway(king) }

    @Test
    fun deckHas56CardsWithJokersAnd52Without() {
        val withJokers = Game.deal(jokers = true)
        assertEquals(56, withJokers.cards.size)
        assertEquals(4, withJokers.cards.count { it.isJoker })

        val without = Game.deal(jokers = false)
        assertEquals(52, without.cards.size)
        assertFalse(without.hasJokers)
    }

    @Test
    fun noCardIsInTheDeckTwice() {
        repeat(50) { seed ->
            val cards = Game.deal(jokers = true, random = Random(seed)).cards
            assertEquals(cards.size, cards.toSet().size)
        }
    }

    @Test
    fun deckIsShuffled() {
        assertNotEquals(Game.deal(jokers = true, random = Random(1)).cards, Game.deal(jokers = true, random = Random(2)).cards)
    }

    @Test
    fun shufflingKeepsTheSameCardsAndJokers() {
        val shuffled = game.shuffled(Random(2))
        assertNotEquals(game.cards, shuffled.cards)
        assertEquals(game.cards.toSet(), shuffled.cards.toSet())
        assertEquals(56, shuffled.cards.size)
        assertFalse(shuffled.isStarted)
    }

    @Test
    fun aGameThatHasStartedIsNotShuffled() {
        val started = game.pullAndPutAway(0)
        assertEquals(started, started.shuffled())
        assertEquals(game.pullKings(4), game.pullKings(4).shuffled())
    }

    @Test
    fun pullingOpensTheCardAndCountsItStraightAway() {
        val pulled = game.pull(7)
        assertEquals(game.cards[7], pulled.openCard)
        assertEquals(55, pulled.cardsLeft)
        assertTrue(pulled.isPulled(7))
        assertTrue(pulled.isStarted)

        val away = pulled.putAway()
        assertNull(away.openCard)
        assertEquals(55, away.cardsLeft)
        assertEquals(game.cards, away.cards) // The others stay where they are
    }

    @Test
    fun impossiblePullsChangeNothing() {
        val open = game.pull(7)
        assertEquals(open, open.pull(8)) // A quick second tap
        val away = open.putAway()
        assertEquals(away, away.pull(7)) // Already gone
        assertEquals(game, game.pull(-1))
        assertEquals(game, game.pull(56))
    }

    @Test
    fun randomPullsGetEveryCardUntilTheLastKing() {
        repeat(50) { seed ->
            val random = Random(seed)
            var current = game
            while (!current.isOver) {
                val next = current.pullRandom(random).putAway()
                assertEquals(current.cardsLeft - 1, next.cardsLeft)
                current = next
            }
            assertEquals(4, current.kingsPulled)
            assertEquals(current, current.pullRandom(random))
        }
    }

    @Test
    fun undoRestoresCountKingsAndJokers() {
        val king = game.positions { it.isKing }.first()
        val joker = game.positions { it.isJoker }.first()
        val other = game.positions { !it.isKing && !it.isJoker }.first()

        val afterKing = game.pullAndPutAway(king)
        val afterJoker = afterKing.pullAndPutAway(joker)
        val afterOther = afterJoker.pullAndPutAway(other)
        assertEquals(53, afterOther.cardsLeft)
        assertEquals(1, afterOther.kingsPulled)
        assertEquals(listOf(game.cards[joker]), afterOther.jokersInPlay)

        assertEquals(afterJoker, afterOther.undo())
        assertEquals(afterKing, afterJoker.undo())
        assertEquals(emptyList(), afterJoker.undo().jokersInPlay)
        assertEquals(game, afterKing.undo())
        assertEquals(0, game.kingsPulled)
    }

    @Test
    fun undoPutsBackACardThatIsStillOpen() {
        assertEquals(game, game.pull(7).undo())
    }

    @Test
    fun undoWithNothingPulledChangesNothing() {
        assertFalse(game.canUndo)
        assertEquals(game, game.undo())
    }

    @Test
    fun aGameIsInProgressFromTheFirstCardToTheLastKing() {
        assertFalse(game.isInProgress)
        assertTrue(game.pull(7).isInProgress)
        assertFalse(game.pull(7).undo().isInProgress)
        assertTrue(game.pullKings(3).isInProgress)
        assertFalse(game.pullKings(4).isInProgress)
    }

    @Test
    fun fourthKingEndsTheGame() {
        val threeKings = game.pullKings(3)
        assertFalse(threeKings.isOver)

        val lastKing = game.positions { it.isKing }.last()
        val over = threeKings.pull(lastKing)
        assertTrue(over.isOver) // Already while it is being read
        assertEquals(Card.RankType.King, over.openCard?.rank)
        assertTrue(over.putAway().isOver)

        val other = game.positions { !it.isKing }.first()
        assertEquals(over.putAway(), over.putAway().pull(other))
    }

    @Test
    fun undoWorksAfterTheLastKing() {
        val undone = game.pullKings(4).undo()
        assertFalse(undone.isOver)
        assertEquals(3, undone.kingsPulled)
        assertEquals(game.pullKings(3), undone)
    }

    @Test
    fun jokersSwitchWaitsForTheNextGame() {
        val started = game.pullAndPutAway(0)
        assertEquals(started, started.withJokers(false))
        assertEquals(game.pullKings(4), game.pullKings(4).withJokers(false))
    }

    @Test
    fun jokersSwitchDealsAgainBeforeTheFirstCard() {
        val without = game.withJokers(false)
        assertEquals(52, without.cards.size)
        assertEquals(56, without.withJokers(true).cards.size)
        assertEquals(game, game.withJokers(true))
        assertFalse(game.pull(0).undo().withJokers(false).hasJokers) // Undone back to the start
    }
}
