package com.delacrixmorgan.kingscup.ui.table

import com.delacrixmorgan.kingscup.data.FakeDataStore
import com.delacrixmorgan.kingscup.data.analytics.AppEvent
import com.delacrixmorgan.kingscup.data.card.model.Normal
import com.delacrixmorgan.kingscup.data.deck.Deck
import com.delacrixmorgan.kingscup.data.deck.DeckRepository
import com.delacrixmorgan.kingscup.data.externalScope
import com.delacrixmorgan.kingscup.data.game.Game
import com.delacrixmorgan.kingscup.data.game.GameCard
import com.delacrixmorgan.kingscup.data.game.GameRepository
import com.delacrixmorgan.kingscup.data.preferences.PreferencesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class TableViewModelTest {
    private val gameStore = FakeDataStore()
    private val preferences = PreferencesRepository(FakeDataStore())
    private val events = mutableListOf<AppEvent>()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private inner class Table(private val scope: TestScope) {
        val games = GameRepository(gameStore, scope.externalScope)
        val decks = DeckRepository(gameStore, scope.externalScope, UnconfinedTestDispatcher(scope.testScheduler))
        val viewModel = TableViewModel(games, decks, preferences, events::add)

        init {
            scope.backgroundScope.launch(UnconfinedTestDispatcher(scope.testScheduler)) { viewModel.uiState.collect {} }
            scope.runCurrent()
        }

        val state: TableUiState.Playing
            get() {
                scope.runCurrent()
                return assertIs<TableUiState.Playing>(viewModel.uiState.value)
            }

        fun positionOf(isWanted: (GameCard) -> Boolean): Int =
            state.game.cards.indices.first { isWanted(state.game.cards[it]) && !state.game.isPulled(it) }

        fun pullAndPutAway(isWanted: (GameCard) -> Boolean) {
            viewModel.pull(positionOf(isWanted))
            viewModel.putAway()
        }
    }

    @Test
    fun opensOnAShuffledDeck() = runTest {
        val state = Table(this).state
        assertEquals(56, state.game.cardsLeft)
        assertEquals(Deck.Classic, state.deck)
        assertNull(state.openCard)
    }

    @Test
    fun jokersSwitchDecidesTheFirstDeck() = runTest {
        preferences.saveJokerEnabled(false)
        assertEquals(52, Table(this).state.game.cardsLeft)
    }

    @Test
    fun pulledCardOpensAndIsPutAway() = runTest {
        val table = Table(this)
        table.viewModel.pull(7)

        val card = assertNotNull(table.state.openCard)
        assertEquals(7, card.position)
        assertEquals(table.state.game.cards[7], card.card)
        assertEquals(card.card.classicRule, card.rule)

        table.viewModel.putAway()
        assertNull(table.state.openCard)
        assertEquals(55, table.state.game.cardsLeft)
    }

    @Test
    fun secondPullDoesNothingWhileACardIsOpen() = runTest {
        val table = Table(this)
        table.viewModel.pull(7)
        table.viewModel.pull(8)
        table.viewModel.pullRandom()
        assertEquals(listOf(7), table.state.game.pulled)
    }

    @Test
    fun undoWorksFromTheCardAndFromTheTable() = runTest {
        val table = Table(this)
        table.viewModel.pull(7)
        table.viewModel.undo()
        assertNull(table.state.openCard)
        assertEquals(56, table.state.game.cardsLeft)

        table.viewModel.pull(7)
        table.viewModel.putAway()
        table.viewModel.undo()
        assertEquals(56, table.state.game.cardsLeft)
        assertFalse(table.state.game.canUndo)
    }

    @Test
    fun cardUsesTheRuleOfTheChosenDeckAndFollowsAChange() = runTest {
        val table = Table(this)
        table.viewModel.pull(table.positionOf { !it.isJoker && !it.isKing })
        val card = table.state.openCard!!.card
        table.decks.saveDecks(listOf(Deck("mine", "Mine").withRule(card, Normal.Rhyme)), selectedId = "mine")
        assertEquals("Mine", table.state.deck.name)
        assertEquals(Normal.Rhyme, table.state.openCard?.rule)
    }

    @Test
    fun jokerCanBeReadAgainWithoutChangingTheGame() = runTest {
        val table = Table(this)
        table.pullAndPutAway { it.isJoker }
        val before = table.state.game

        table.viewModel.readJokerAgain(before.jokersInPlay.single(), isUpsideDown = true)
        val card = assertNotNull(table.state.openCard)
        assertNull(card.position)
        assertTrue(card.isUpsideDown)

        table.viewModel.putAway()
        assertNull(table.state.openCard)
        assertEquals(before, table.state.game)
    }

    @Test
    fun jokerThatIsNotInPlayCannotBeRead() = runTest {
        val table = Table(this)
        table.viewModel.readJokerAgain(table.state.game.cards.first { it.isJoker }, isUpsideDown = false)
        assertNull(table.state.openCard)
    }

    @Test
    fun fourthKingIsTheLastCardUntilItIsUndone() = runTest {
        val table = Table(this)
        repeat(3) { table.pullAndPutAway { it.isKing } }
        table.viewModel.pull(table.positionOf { it.isKing })
        assertEquals(true, table.state.openCard?.isLastKing)

        table.viewModel.putAway()
        table.viewModel.pullRandom()
        assertNull(table.state.openCard)
        assertTrue(table.state.game.isOver)

        table.viewModel.undo()
        assertEquals(3, table.state.game.kingsPulled)
        table.viewModel.pullRandom()
        assertNotNull(table.state.openCard)
    }

    @Test
    fun newGameDealsAnotherDeckWithTheCurrentJokersSwitch() = runTest {
        val table = Table(this)
        table.viewModel.pull(0)
        val before = table.state.game.cards
        preferences.saveJokerEnabled(false)
        table.viewModel.startNewGame()

        assertNotEquals(before, table.state.game.cards)
        assertEquals(52, table.state.game.cardsLeft)
        assertNull(table.state.openCard)
    }

    @Test
    fun gameIsStillThereAfterTheAppWasClosed() = runTest {
        val before = Table(this)
        before.pullAndPutAway { it.isKing }
        before.viewModel.pull(before.positionOf { it.isJoker })

        val after = Table(this)
        assertEquals(before.state, after.state)
        assertNotNull(after.state.openCard)
        assertEquals(Game.KINGS - 1, after.state.game.cards.indices.count { after.state.game.cards[it].isKing && !after.state.game.isPulled(it) })
    }

    @Test
    fun endedGameIsStillThereAfterTheAppWasClosedAndCanBeUndone() = runTest {
        val before = Table(this)
        repeat(Game.KINGS) { before.pullAndPutAway { it.isKing } }

        val after = Table(this)
        assertEquals(before.state, after.state)
        assertTrue(after.state.game.isOver)
        assertNull(after.state.openCard)

        after.viewModel.undo()
        assertEquals(Game.KINGS - 1, after.state.game.kingsPulled)
        assertFalse(after.state.game.isOver)
    }

    @Test
    fun jokersCannotBeReadOnceTheGameIsOver() = runTest {
        val table = Table(this)
        table.pullAndPutAway { it.isJoker }
        repeat(Game.KINGS) { table.pullAndPutAway { it.isKing } }
        table.viewModel.readJokerAgain(table.state.game.jokersInPlay.single(), isUpsideDown = false)
        assertNull(table.state.openCard)
    }

    @Test
    fun countsAGameWhenItStartsAndWhenItIsFinished() = runTest {
        val table = Table(this)
        assertEquals(emptyList(), table.events())

        table.pullAndPutAway { it.isJoker }
        table.pullAndPutAway { !it.isKing }
        assertEquals(listOf<AppEvent>(AppEvent.DeckUsed(Deck.Classic)), table.events())

        repeat(Game.KINGS) { table.pullAndPutAway { it.isKing } }
        assertEquals(listOf(AppEvent.DeckUsed(Deck.Classic), AppEvent.GameFinished), table.events())
    }

    @Test
    fun undoingDoesNotCountAGameTwice() = runTest {
        val table = Table(this)
        table.viewModel.pull(7)
        table.viewModel.undo()
        repeat(Game.KINGS) { table.pullAndPutAway { it.isKing } }
        table.viewModel.undo()
        table.pullAndPutAway { it.isKing }
        assertEquals(listOf(AppEvent.DeckUsed(Deck.Classic), AppEvent.GameFinished), table.events())
    }

    @Test
    fun theNextGameIsCountedWithItsOwnDeck() = runTest {
        val table = Table(this)
        table.viewModel.pull(0)
        runCurrent()
        table.decks.saveDecks(emptyList(), selectedId = Deck.RingOfFire.id)
        table.viewModel.startNewGame()
        table.viewModel.pull(0)
        assertEquals(listOf<AppEvent>(AppEvent.DeckUsed(Deck.Classic), AppEvent.DeckUsed(Deck.RingOfFire)), table.events())
    }

    @Test
    fun aGameThatIsPickedUpAgainIsNotCountedAgain() = runTest {
        Table(this).pullAndPutAway { it.isKing }
        runCurrent()
        events.clear()

        val halfway = Table(this)
        repeat(Game.KINGS - 1) { halfway.pullAndPutAway { it.isKing } }
        assertEquals(listOf<AppEvent>(AppEvent.GameFinished), halfway.events())
        events.clear()

        val ended = Table(this)
        ended.viewModel.undo()
        ended.pullAndPutAway { it.isKing }
        assertEquals(emptyList(), ended.events())
    }

    private fun Table.events(): List<AppEvent> {
        state // Lets everything finish first
        return events.toList()
    }
}
