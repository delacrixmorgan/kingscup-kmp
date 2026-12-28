package com.delacrixmorgan.kingscup.ui.decks

import androidx.lifecycle.SavedStateHandle
import com.delacrixmorgan.kingscup.data.FakeDataStore
import com.delacrixmorgan.kingscup.data.card.model.Card
import com.delacrixmorgan.kingscup.data.card.model.CustomRule
import com.delacrixmorgan.kingscup.data.card.model.Normal
import com.delacrixmorgan.kingscup.data.deck.Deck
import com.delacrixmorgan.kingscup.data.deck.DeckRepository
import com.delacrixmorgan.kingscup.data.externalScope
import com.delacrixmorgan.kingscup.data.game.GameCard
import com.delacrixmorgan.kingscup.data.game.GameRepository
import com.delacrixmorgan.kingscup.data.preferences.PreferencesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class DecksViewModelTest {
    private val gameStore = FakeDataStore()
    private val preferences = PreferencesRepository(FakeDataStore())
    private val savedState = SavedStateHandle()

    private val nine = GameCard(Card.SuitType.Club, Card.RankType.Nine)
    private val toast = CustomRule("🍞", "Toast", "Give a toast")

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private inner class Sheets(private val scope: TestScope) {
        val games = GameRepository(gameStore, scope.externalScope)
        val decks = DeckRepository(gameStore, scope.externalScope, UnconfinedTestDispatcher(scope.testScheduler))
        val viewModel = DecksViewModel(savedState, decks, games, preferences)

        init {
            scope.backgroundScope.launch(UnconfinedTestDispatcher(scope.testScheduler)) { viewModel.uiState.collect {} }
            scope.runCurrent()
        }

        val state: DecksUiState
            get() {
                scope.runCurrent()
                return viewModel.uiState.value
            }

        val ownDecks: List<Deck> get() = state.decks - Deck.builtIn.toSet()
    }

    @Test
    fun startsWithoutASheet() = runTest {
        val state = Sheets(this).state
        assertNull(state.sheet)
        assertEquals(Deck.builtIn, state.decks)
        assertEquals(Deck.Classic, state.selectedDeck)
    }

    @Test
    fun closingGoesBackToWhereTheCardWasOpened() = runTest {
        val sheets = Sheets(this)
        sheets.viewModel.openDeckList()
        assertEquals(DecksSheet.DeckList(), sheets.state.sheet)

        sheets.viewModel.editCard(nine)
        assertEquals(DecksSheet.EditCard(nine, isOpenOnTable = false), sheets.state.sheet)
        sheets.viewModel.close()
        assertEquals(DecksSheet.DeckList(), sheets.state.sheet)
        sheets.viewModel.close()
        assertNull(sheets.state.sheet)

        sheets.viewModel.editOpenCard(nine)
        sheets.viewModel.close()
        assertNull(sheets.state.sheet)
    }

    @Test
    fun goingBackFromTheLanguagesPassesEverySheet() = runTest {
        val sheets = Sheets(this)
        sheets.viewModel.openDeckList()
        sheets.viewModel.openSettings()
        assertEquals(DecksSheet.Settings, sheets.state.sheet)
        sheets.viewModel.openLanguages()
        assertEquals(DecksSheet.Languages, sheets.state.sheet)

        sheets.viewModel.goBack()
        assertEquals(DecksSheet.Settings, sheets.state.sheet)
        sheets.viewModel.goBack()
        assertEquals(DecksSheet.DeckList(), sheets.state.sheet)
        sheets.viewModel.goBack()
        assertNull(sheets.state.sheet)
    }

    @Test
    fun closingTheSettingsOrLanguagesGoesToTheTable() = runTest {
        val sheets = Sheets(this)
        sheets.viewModel.openSettings()
        sheets.viewModel.close()
        assertNull(sheets.state.sheet)

        sheets.viewModel.openLanguages()
        sheets.viewModel.close()
        assertNull(sheets.state.sheet)
    }

    @Test
    fun theSheetIsStillOpenAfterTheSystemClosedTheApp() = runTest {
        Sheets(this).viewModel.editCard(nine)
        assertEquals(DecksSheet.EditCard(nine, isOpenOnTable = false), Sheets(this).state.sheet)
        Sheets(this).viewModel.openSettings()
        assertEquals(DecksSheet.Settings, Sheets(this).state.sheet)
        Sheets(this).viewModel.openLanguages()
        assertEquals(DecksSheet.Languages, Sheets(this).state.sheet)
    }

    @Test
    fun aSheetFromAnotherVersionOfTheAppIsSkipped() = runTest {
        savedState["sheet"] = """{"type":"FromTheFuture"}"""
        assertNull(Sheets(this).state.sheet)
    }

    @Test
    fun choosingADeckSelectsIt() = runTest {
        val sheets = Sheets(this)
        sheets.viewModel.selectDeck(Deck.RingOfFire.id)
        assertEquals(Deck.RingOfFire, sheets.state.selectedDeck)
    }

    @Test
    fun newDecksCopyTheSelectedOneAndGetTheirOwnNames() = runTest {
        val sheets = Sheets(this)
        sheets.viewModel.selectDeck(Deck.RingOfFire.id)
        runCurrent()
        repeat(3) {
            sheets.viewModel.addDeck("My rules")
            runCurrent()
        }

        assertEquals(listOf("My rules", "My rules 2", "My rules 3"), sheets.ownDecks.map { it.name })
        assertEquals(sheets.ownDecks.last(), sheets.state.selectedDeck)
        sheets.ownDecks.forEach { assertEquals(Deck.RingOfFire.rankRules, it.rankRules) }
    }

    @Test
    fun aSecondTapWhileSavingAddsNoSecondDeck() = runTest {
        val sheets = Sheets(this)
        gameStore.writeTimeInMs = 100
        sheets.viewModel.addDeck("My rules")
        sheets.viewModel.addDeck("My rules")
        advanceTimeBy(1_000)
        assertEquals(1, sheets.ownDecks.size)
    }

    @Test
    fun changingABuiltInDeckSavesToACopy() = runTest {
        val sheets = Sheets(this)
        sheets.viewModel.editCard(nine)
        sheets.viewModel.saveCard(toast, "My rules")

        val state = sheets.state
        assertEquals(DecksSheet.DeckList(), state.sheet)
        assertEquals("My rules", state.selectedDeck.name)
        assertEquals(toast, state.selectedDeck.ruleFor(nine))
        assertEquals(Deck.builtIn, state.decks.take(2))
        assertEquals(nine.classicRule, Deck.Classic.ruleFor(nine))
    }

    @Test
    fun changingAnOwnDeckAddsNoOther() = runTest {
        val sheets = Sheets(this)
        sheets.viewModel.addDeck("My rules")
        runCurrent()
        sheets.viewModel.editOpenCard(nine)
        sheets.viewModel.saveCard(Normal.Rhyme, "My rules")

        assertNull(sheets.state.sheet)
        assertEquals(Normal.Rhyme, sheets.ownDecks.single().ruleFor(nine))
        assertEquals(sheets.ownDecks.single(), sheets.state.selectedDeck)
    }

    @Test
    fun changedCardsAreStillThereAfterARestart() = runTest {
        val sheets = Sheets(this)
        sheets.viewModel.editCard(nine)
        sheets.viewModel.saveCard(toast, "My rules")
        assertEquals(toast, Sheets(this).state.selectedDeck.ruleFor(nine))
    }

    @Test
    fun savingWithoutAChangeOnlyCloses() = runTest {
        val sheets = Sheets(this)
        sheets.viewModel.editCard(nine)
        sheets.viewModel.saveCard(nine.classicRule, "My rules")
        assertEquals(DecksSheet.DeckList(), sheets.state.sheet)
        assertEquals(emptyList(), sheets.ownDecks)
    }

    @Test
    fun theSheetStaysOpenWhenTheCardCannotBeSaved() = runTest {
        val sheets = Sheets(this)
        sheets.viewModel.editCard(nine)
        gameStore.isFull = true
        sheets.viewModel.saveCard(toast, "My rules")
        assertTrue(sheets.state.hasSaveFailed)
        assertEquals(DecksSheet.EditCard(nine, isOpenOnTable = false), sheets.state.sheet)

        gameStore.isFull = false
        sheets.viewModel.saveCard(toast, "My rules")
        assertFalse(sheets.state.hasSaveFailed)
        assertEquals(toast, sheets.state.selectedDeck.ruleFor(nine))
        assertEquals(DecksSheet.DeckList(), sheets.state.sheet)
    }

    @Test
    fun theMessageAboutAFailedSaveGoesAwayWithTheSheet() = runTest {
        val sheets = Sheets(this)
        gameStore.isFull = true
        sheets.viewModel.openDeckList()
        sheets.viewModel.addDeck("My rules")
        assertTrue(sheets.state.hasSaveFailed)
        sheets.viewModel.close()
        assertFalse(sheets.state.hasSaveFailed)
    }

    @Test
    fun jokersJoinOrLeaveAFreshDeckAtOnce() = runTest {
        val sheets = Sheets(this)
        sheets.games.load(jokersEnabled = true)
        sheets.viewModel.setJokersEnabled(false)

        assertFalse(sheets.state.jokersEnabled)
        assertFalse(sheets.state.jokersWaitForNextGame)
        assertEquals(52, sheets.games.game.first()?.cardsLeft)
    }

    /** One card is pulled, so another deck or other Jokers need a new game. */
    private suspend fun TestScope.sheetsDuringAGame() = Sheets(this).apply {
        games.load(jokersEnabled = true)
        games.update { it.pull(0).putAway() }
        viewModel.openDeckList()
    }

    private suspend fun Sheets.savedDeck(): Deck = decks.selectedDeckFlow.first()

    @Test
    fun changesDuringAGameWaitToBeApplied() = runTest {
        val sheets = sheetsDuringAGame()
        val game = sheets.games.game.value
        sheets.viewModel.setJokersEnabled(false)
        sheets.viewModel.editCard(nine)
        sheets.viewModel.saveCard(toast, "My rules")

        assertTrue(sheets.state.hasChanges)
        assertTrue(sheets.state.jokersWaitForNextGame)
        assertFalse(sheets.state.isAskingAboutChanges)
        assertEquals(DecksSheet.DeckList(), sheets.state.sheet)
        assertFalse(sheets.state.jokersEnabled)
        assertEquals(toast, sheets.state.selectedDeck.ruleFor(nine))

        assertTrue(preferences.jokerEnabledFlow.first())
        assertEquals(Deck.Classic, sheets.savedDeck())
        assertEquals(game, sheets.games.game.value)
    }

    @Test
    fun applyingStartsANewGameWithTheChanges() = runTest {
        val sheets = sheetsDuringAGame()
        sheets.viewModel.setJokersEnabled(false)
        sheets.viewModel.selectDeck(Deck.RingOfFire.id)
        sheets.viewModel.askAboutChanges()
        assertTrue(sheets.state.isAskingAboutChanges)
        sheets.viewModel.startNewGame()

        assertNull(sheets.state.sheet)
        assertFalse(sheets.state.hasChanges)
        assertFalse(sheets.state.isAskingAboutChanges)
        assertFalse(sheets.state.jokersEnabled)
        assertEquals(Deck.RingOfFire, sheets.savedDeck())
        assertEquals(52, sheets.games.game.value?.cardsLeft)
    }

    @Test
    fun discardingGoesOnWithTheGameAsItWas() = runTest {
        val sheets = sheetsDuringAGame()
        val game = sheets.games.game.value
        sheets.viewModel.setJokersEnabled(false)
        sheets.viewModel.addDeck("My rules")
        sheets.viewModel.askAboutChanges()
        sheets.viewModel.discardChanges()

        assertNull(sheets.state.sheet)
        assertFalse(sheets.state.hasChanges)
        assertFalse(sheets.state.isAskingAboutChanges)
        assertTrue(sheets.state.jokersEnabled)
        assertEquals(emptyList(), sheets.ownDecks)
        assertEquals(Deck.Classic, sheets.state.selectedDeck)
        assertEquals(game, sheets.games.game.value)
    }

    @Test
    fun closingWithChangesAsksFirst() = runTest {
        val sheets = sheetsDuringAGame()
        sheets.viewModel.selectDeck(Deck.RingOfFire.id)
        listOf(sheets.viewModel::close, sheets.viewModel::goBack).forEach { leave ->
            leave()
            assertTrue(sheets.state.isAskingAboutChanges)
            assertEquals(DecksSheet.DeckList(), sheets.state.sheet)

            sheets.viewModel.keepChanging()
            assertFalse(sheets.state.isAskingAboutChanges)
            assertTrue(sheets.state.hasChanges)
        }

        sheets.viewModel.openSettings()
        sheets.viewModel.goBack()
        assertFalse(sheets.state.isAskingAboutChanges)
        sheets.viewModel.openSettings()
        sheets.viewModel.close()
        assertTrue(sheets.state.isAskingAboutChanges)
        assertEquals(DecksSheet.Settings, sheets.state.sheet)
    }

    @Test
    fun undoingAChangeByHandLeavesNothingToApply() = runTest {
        val sheets = sheetsDuringAGame()
        sheets.viewModel.setJokersEnabled(false)
        assertTrue(sheets.state.hasChanges)
        sheets.viewModel.setJokersEnabled(true)
        assertFalse(sheets.state.hasChanges)
        sheets.viewModel.selectDeck(Deck.RingOfFire.id)
        assertTrue(sheets.state.hasChanges)
        sheets.viewModel.selectDeck(Deck.Classic.id)
        assertFalse(sheets.state.hasChanges)
        sheets.viewModel.close()
        assertNull(sheets.state.sheet)
    }

    @Test
    fun changedCardsAreKeptWhileLookingAtAnotherDeck() = runTest {
        val sheets = sheetsDuringAGame()
        sheets.viewModel.editCard(nine)
        sheets.viewModel.saveCard(toast, "My rules")
        val mine = sheets.state.selectedDeck
        sheets.viewModel.selectDeck(Deck.RingOfFire.id)
        sheets.viewModel.selectDeck(mine.id)
        assertEquals(toast, sheets.state.selectedDeck.ruleFor(nine))
    }

    @Test
    fun aNewDeckDuringAGameWaitsToBeApplied() = runTest {
        val sheets = sheetsDuringAGame()
        sheets.viewModel.addDeck("My rules")
        assertTrue(sheets.state.hasChanges)
        assertEquals("My rules", sheets.state.selectedDeck.name)
        assertEquals(Deck.Classic.id, sheets.state.deckInPlayId)
        assertEquals(Deck.Classic, sheets.savedDeck())

        sheets.viewModel.startNewGame()
        assertFalse(sheets.state.hasChanges)
        assertEquals("My rules", sheets.savedDeck().name)
        assertEquals(sheets.savedDeck().id, sheets.state.deckInPlayId)
    }

    @Test
    fun anotherNameDuringAGameIsSavedAtOnce() = runTest {
        val sheets = sheetsWithOwnDeck()
        sheets.games.load(jokersEnabled = true)
        sheets.games.update { it.pull(0).putAway() }
        sheets.viewModel.renameSelectedDeck("Friday rules")
        assertFalse(sheets.state.hasChanges)
        assertEquals("Friday rules", sheets.savedDeck().name)
    }

    @Test
    fun aCardThatIsOpenOnTheTableChangesAtOnce() = runTest {
        val sheets = sheetsDuringAGame()
        sheets.viewModel.editOpenCard(nine)
        sheets.viewModel.saveCard(toast, "My rules")
        assertNull(sheets.state.sheet)
        assertFalse(sheets.state.hasChanges)
        assertEquals(toast, sheets.savedDeck().ruleFor(nine))
        assertEquals(55, sheets.games.game.value?.cardsLeft)
    }

    @Test
    fun theChangesAndTheQuestionAreStillThereAfterTheSystemClosedTheApp() = runTest {
        val before = sheetsDuringAGame()
        before.viewModel.selectDeck(Deck.RingOfFire.id)
        before.viewModel.askAboutChanges()

        val after = Sheets(this)
        assertEquals(Deck.RingOfFire, after.state.selectedDeck)
        assertTrue(after.state.hasChanges)
        assertTrue(after.state.isAskingAboutChanges)
    }

    @Test
    fun theGameGoesOnWhenTheChangesCannotBeSaved() = runTest {
        val sheets = sheetsDuringAGame()
        val game = sheets.games.game.value
        sheets.viewModel.selectDeck(Deck.RingOfFire.id)
        sheets.viewModel.openSettings()
        sheets.viewModel.close()
        gameStore.isFull = true
        sheets.viewModel.startNewGame()

        assertTrue(sheets.state.hasSaveFailed)
        assertTrue(sheets.state.hasChanges)
        assertFalse(sheets.state.isAskingAboutChanges)
        assertEquals(DecksSheet.DeckList(), sheets.state.sheet)
        assertEquals(game, sheets.games.game.value)

        gameStore.isFull = false
        sheets.viewModel.startNewGame()
        assertNull(sheets.state.sheet)
        assertEquals(Deck.RingOfFire, sheets.savedDeck())
        assertEquals(56, sheets.games.game.value?.cardsLeft)
    }

    @Test
    fun aNewGameWithoutChangesKeepsTheDeckAndJokers() = runTest {
        val sheets = sheetsDuringAGame()
        sheets.viewModel.openSettings()
        sheets.viewModel.startNewGame()
        assertNull(sheets.state.sheet)
        assertEquals(Deck.Classic, sheets.savedDeck())
        assertEquals(56, sheets.games.game.value?.cardsLeft)
    }

    @Test
    fun shufflingKeepsTheCardsAndGoesToTheTable() = runTest {
        val sheets = Sheets(this)
        sheets.games.load(jokersEnabled = true)
        val before = assertNotNull(sheets.games.game.value).cards
        sheets.viewModel.openSettings()
        sheets.viewModel.shuffleCards()
        assertNull(sheets.state.sheet)

        val after = assertNotNull(sheets.games.game.value).cards
        assertNotEquals(before, after)
        assertEquals(before.toSet(), after.toSet())
    }

    /** With a deck of their own, and its name open above the cards. */
    private fun TestScope.sheetsWithOwnDeck() = Sheets(this).apply {
        viewModel.openDeckList()
        viewModel.addDeck("My rules")
        runCurrent()
        viewModel.showDeckPanel(DeckPanel.Rename)
    }

    @Test
    fun goingBackClosesThePanelFirst() = runTest {
        val sheets = sheetsWithOwnDeck()
        assertEquals(DecksSheet.DeckList(DeckPanel.Rename), sheets.state.sheet)
        sheets.viewModel.goBack()
        assertEquals(DecksSheet.DeckList(), sheets.state.sheet)
        sheets.viewModel.goBack()
        assertNull(sheets.state.sheet)

        sheets.viewModel.showDeckPanel(DeckPanel.Rename)
        assertNull(sheets.state.sheet)
    }

    @Test
    fun choosingOrAddingADeckClosesThePanel() = runTest {
        val sheets = sheetsWithOwnDeck()
        sheets.viewModel.selectDeck(Deck.Classic.id)
        assertEquals(DecksSheet.DeckList(), sheets.state.sheet)

        sheets.viewModel.showDeckPanel(DeckPanel.Delete)
        sheets.viewModel.addDeck("My rules")
        assertEquals(DecksSheet.DeckList(), sheets.state.sheet)
    }

    @Test
    fun aRenamedDeckKeepsItsCardsAndStaysSelected() = runTest {
        val sheets = sheetsWithOwnDeck()
        sheets.viewModel.editCard(nine)
        sheets.viewModel.saveCard(toast, "My rules")
        runCurrent()
        sheets.viewModel.showDeckPanel(DeckPanel.Rename)
        sheets.viewModel.renameSelectedDeck("Friday rules")

        assertEquals(DecksSheet.DeckList(), sheets.state.sheet)
        assertEquals("Friday rules", sheets.ownDecks.single().name)
        assertEquals(sheets.ownDecks.single(), sheets.state.selectedDeck)
        assertEquals(toast, sheets.state.selectedDeck.ruleFor(nine))
        assertEquals("Friday rules", Sheets(this).state.selectedDeck.name)
    }

    @Test
    fun deletingADeckGoesBackToClassicAndLeavesTheOthers() = runTest {
        val sheets = sheetsWithOwnDeck()
        sheets.viewModel.addDeck("My rules")
        runCurrent()
        sheets.games.load(jokersEnabled = true)
        sheets.games.update { it.pull(0) }
        sheets.viewModel.showDeckPanel(DeckPanel.Delete)
        sheets.viewModel.deleteSelectedDeck()

        assertTrue(sheets.state.hasChanges)
        assertEquals(DecksSheet.DeckList(), sheets.state.sheet)
        assertEquals(Deck.Classic, sheets.state.selectedDeck)
        assertEquals(listOf("My rules"), sheets.ownDecks.map { it.name })
        assertEquals(55, sheets.games.game.first()?.cardsLeft)
    }

    @Test
    fun builtInDecksAreNeitherRenamedNorDeleted() = runTest {
        val sheets = Sheets(this)
        sheets.viewModel.openDeckList()
        sheets.viewModel.renameSelectedDeck("Friday rules")
        runCurrent()
        sheets.viewModel.deleteSelectedDeck()
        assertEquals(Deck.builtIn, sheets.state.decks)
        assertEquals(Deck.Classic, sheets.state.selectedDeck)
    }

    @Test
    fun thePanelStaysOpenWhenTheDeckCannotBeSaved() = runTest {
        val sheets = sheetsWithOwnDeck()
        gameStore.isFull = true
        sheets.viewModel.renameSelectedDeck("Friday rules")
        assertTrue(sheets.state.hasSaveFailed)
        assertEquals(DecksSheet.DeckList(DeckPanel.Rename), sheets.state.sheet)

        sheets.viewModel.showDeckPanel(DeckPanel.Delete)
        sheets.viewModel.deleteSelectedDeck()
        assertTrue(sheets.state.hasSaveFailed)
        assertEquals(DecksSheet.DeckList(DeckPanel.Delete), sheets.state.sheet)
        assertEquals(listOf("My rules"), sheets.ownDecks.map { it.name })
    }
}
