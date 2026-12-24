package com.delacrixmorgan.kingscup.data.deck

import com.delacrixmorgan.kingscup.data.card.model.Card
import com.delacrixmorgan.kingscup.data.card.model.CustomRule
import com.delacrixmorgan.kingscup.data.card.model.Normal
import com.delacrixmorgan.kingscup.data.game.Game
import com.delacrixmorgan.kingscup.data.game.GameCard
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DeckSetupTest {
    private val nine = GameCard(Card.SuitType.Club, Card.RankType.Nine)
    private val mine = Deck(id = "mine", name = "Mine").withRule(nine, Normal.Rhyme)
    private val other = Deck(id = "other", name = "Other")
    private val started = Game.deal(jokers = true).pull(0).putAway()

    @Test
    fun aNewDeckComesLastAndIsSelected() {
        val setup = DeckSetup(listOf(other)).withSelected(mine)
        assertEquals(Deck.builtIn + listOf(other, mine), setup.decks)
        assertEquals(mine, setup.selectedDeck)
    }

    @Test
    fun aChangedDeckKeepsItsPlace() {
        val changed = mine.withRule(nine, Normal.SwapCups)
        assertEquals(listOf(changed, other), DeckSetup(listOf(mine, other)).withSelected(changed).ownDecks)
    }

    @Test
    fun aDeletedDeckIsGoneAndClassicTakesOver() {
        val setup = DeckSetup(listOf(other, mine), selectedId = "mine").without(mine)
        assertEquals(listOf(other), setup.ownDecks)
        assertEquals(Deck.Classic, setup.selectedDeck)
    }

    @Test
    fun deletingAnotherDeckKeepsTheSelectedOne() {
        assertEquals(mine, DeckSetup(listOf(other, mine), selectedId = "mine").without(other).selectedDeck)
    }

    @Test
    fun classicCannotBeChanged() {
        assertFailsWith<IllegalArgumentException> { DeckSetup().withSelected(Deck.Classic.withRule(nine, Normal.Rhyme)) }
    }

    @Test
    fun otherRulesOrJokersChangeAGameInProgress() {
        val current = DeckSetup(listOf(mine))
        assertTrue(current.copy(selectedId = "mine").changesGame(started, current))
        assertTrue(current.copy(jokersEnabled = false).changesGame(started, current))
    }

    @Test
    fun aCopyChangesTheGameEvenWithTheSameRules() {
        val current = DeckSetup(listOf(mine), selectedId = "mine")
        assertTrue(current.withSelected(mine.copyNamed("Copy")).changesGame(started, current))
    }

    @Test
    fun anotherNameDoesNotChangeTheGame() {
        val current = DeckSetup(listOf(mine), selectedId = "mine")
        assertFalse(current.withSelected(mine.copy(name = "Friday rules")).changesGame(started, current))
    }

    @Test
    fun aGameThatHasNotStartedOrIsOverIsNotChanged() {
        val current = DeckSetup()
        val changed = DeckSetup(selectedId = Deck.RingOfFire.id, jokersEnabled = false)
        assertFalse(changed.changesGame(Game.deal(jokers = true), current))
        val kings = started.cards.indices.filter { started.cards[it].isKing }
        assertFalse(changed.changesGame(started.copy(pulled = kings), current))
    }

    @Test
    fun theSwitchCanGoBackToWhatTheGameHas() {
        val withoutJokers = Game.deal(jokers = false).pull(0)
        assertFalse(DeckSetup(jokersEnabled = false).changesGame(withoutJokers, current = DeckSetup(jokersEnabled = true)))
    }

    @Test
    fun loadsBackTheSame() {
        val setup = DeckSetup(listOf(mine.withRule(GameCard.jokers.first(), CustomRule("🎩", "Hat", "Wear the hat"))), "mine", false)
        assertEquals(setup, setup.toSavedDeckSetup().toDeckSetup())
    }
}
