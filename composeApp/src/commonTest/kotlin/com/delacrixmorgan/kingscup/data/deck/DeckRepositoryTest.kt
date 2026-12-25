package com.delacrixmorgan.kingscup.data.deck

import androidx.datastore.core.IOException
import androidx.datastore.preferences.core.edit
import com.delacrixmorgan.kingscup.data.FakeDataStore
import com.delacrixmorgan.kingscup.data.externalScope
import com.delacrixmorgan.kingscup.data.card.model.Card
import com.delacrixmorgan.kingscup.data.card.model.CustomRule
import com.delacrixmorgan.kingscup.data.card.model.Normal
import com.delacrixmorgan.kingscup.data.game.GameCard
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class DeckRepositoryTest {
    private val dataStore = FakeDataStore()
    private val nine = GameCard(Card.SuitType.Club, Card.RankType.Nine)
    private val mine = Deck(id = "mine", name = "Friday \"rules\" 🍻")
        .withRule(nine, Normal.Rhyme)
        .withRule(GameCard(Card.SuitType.Club, Card.RankType.King), CustomRule("✍️", "Toast", "Give a toast!\nThen drink"))
        .withRule(GameCard.jokers.first(), CustomRule("🎩", "Hat", "Wear the hat"))

    private fun TestScope.repository() =
        DeckRepository(dataStore, externalScope, StandardTestDispatcher(testScheduler))

    @Test
    fun startsWithClassicSelected() = runTest {
        assertEquals(Deck.builtIn, repository().decksFlow.first())
        assertEquals(Deck.Classic, repository().selectedDeckFlow.first())
    }

    @Test
    fun savedDecksLoadBackTheSame() = runTest {
        val other = Deck(id = "other", name = "Other")
        repository().saveDecks(listOf(mine, other), selectedId = "mine")

        assertEquals(Deck.builtIn + listOf(mine, other), repository().decksFlow.first())
        assertEquals(mine, repository().selectedDeckFlow.first())
    }

    @Test
    fun savingAgainReplacesTheDecks() = runTest {
        val changed = mine.withRule(nine, Normal.SwapCups)
        repository().saveDecks(listOf(mine, Deck(id = "other", name = "Other")), selectedId = "other")
        repository().saveDecks(listOf(changed), selectedId = Deck.RingOfFire.id)

        assertEquals(Deck.builtIn + changed, repository().decksFlow.first())
        assertEquals(Deck.RingOfFire, repository().selectedDeckFlow.first())
    }

    @Test
    fun classicCannotBeOverwritten() = runTest {
        assertFailsWith<IllegalArgumentException> {
            repository().saveDecks(listOf(Deck.Classic.withRule(nine, Normal.Rhyme)), selectedId = Deck.Classic.id)
        }
        assertEquals(Deck.builtIn, repository().decksFlow.first())
    }

    @Test
    fun damagedDecksAreSkipped() = runTest {
        listOf("", "not json", "{}", "null").forEach { save ->
            dataStore.edit { it[DeckRepository.KEY_DECKS] = save }
            assertEquals(Deck.builtIn, repository().decksFlow.first(), "Loaded from: $save")
        }

        dataStore.edit {
            it[DeckRepository.KEY_DECKS] = """[{"id":"mine"},{"id":"other","name":"Other"}]"""
            it[DeckRepository.KEY_SELECTED_DECK] = "mine"
        }
        assertEquals(Deck.builtIn + listOf(Deck(id = "other", name = "Other")), repository().decksFlow.first())
        assertEquals(Deck.Classic, repository().selectedDeckFlow.first())
    }

    @Test
    fun unknownCardsAndRulesFallBackToClassic() = runTest {
        dataStore.edit {
            it[DeckRepository.KEY_DECKS] =
                """[{"id":"mine","name":"Mine","ranks":{"Nine":{"id":"FromTheFuture"},"Eleven":{"id":"Rhyme"},"Ten":{"id":"Rhyme"}}}]"""
        }
        val deck = repository().decksFlow.first().last()
        assertEquals(Normal.SnakeEyes, deck.ruleFor(nine))
        assertEquals(mapOf(Card.RankType.Ten to Normal.Rhyme), deck.rankRules)
    }

    @Test
    fun aDeckThatCannotBeWrittenIsReported() = runTest {
        dataStore.isBroken = true
        assertEquals(Deck.builtIn, repository().decksFlow.first())
        assertFailsWith<IOException> { repository().saveDecks(listOf(mine), selectedId = "mine") }
    }
}
