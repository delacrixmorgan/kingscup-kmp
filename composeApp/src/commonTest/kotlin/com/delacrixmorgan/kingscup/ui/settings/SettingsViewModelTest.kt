package com.delacrixmorgan.kingscup.ui.settings

import com.delacrixmorgan.kingscup.data.FakeDataStore
import com.delacrixmorgan.kingscup.data.externalScope
import com.delacrixmorgan.kingscup.data.game.GameRepository
import com.delacrixmorgan.kingscup.data.preferences.PreferencesRepository
import com.delacrixmorgan.kingscup.data.preferences.model.ThemePreference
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
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {
    private val gameStore = FakeDataStore()
    private val preferencesStore = FakeDataStore()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private inner class Settings(private val scope: TestScope, canCountVisits: Boolean = false) {
        val games = GameRepository(gameStore, scope.externalScope)
        val viewModel = SettingsViewModel(games, PreferencesRepository(preferencesStore), canCountVisits)

        init {
            scope.backgroundScope.launch(UnconfinedTestDispatcher(scope.testScheduler)) { viewModel.uiState.collect {} }
            scope.runCurrent()
        }

        val state: SettingsUiState
            get() {
                scope.runCurrent()
                return viewModel.uiState.value
            }
    }

    @Test
    fun theChosenThemeIsStillThereAfterARestart() = runTest {
        val settings = Settings(this)
        assertEquals(ThemePreference.Default, settings.state.theme)
        settings.viewModel.setTheme(ThemePreference.Light)
        assertEquals(ThemePreference.Light, settings.state.theme)
        assertEquals(ThemePreference.Light, Settings(this).state.theme)
    }

    @Test
    fun startingAgainIsOnlyOfferedDuringAGame() = runTest {
        val settings = Settings(this)
        assertFalse(settings.state.isGameInProgress)

        settings.games.load(jokersEnabled = true)
        assertFalse(settings.state.isGameInProgress)
        settings.games.update { it.pull(0) }
        assertTrue(settings.state.isGameInProgress)
        settings.games.update { it.undo() }
        assertFalse(settings.state.isGameInProgress)
    }

    @Test
    fun shufflingIsOnlyOfferedBeforeTheFirstCard() = runTest {
        val settings = Settings(this)
        assertFalse(settings.state.isDeckNew) // Not loaded yet

        settings.games.load(jokersEnabled = true)
        assertTrue(settings.state.isDeckNew)
        settings.games.update { it.pull(0) }
        assertFalse(settings.state.isDeckNew)
        settings.games.update { it.undo() }
        assertTrue(settings.state.isDeckNew)

        settings.games.update { game -> game.copy(pulled = game.cards.indices.filter { game.cards[it].isKing }) }
        assertFalse(settings.state.isDeckNew)
        assertFalse(settings.state.isGameInProgress)
    }

    @Test
    fun theGameIsKnownFromTheStart() = runTest {
        val games = GameRepository(gameStore, externalScope)
        games.load(jokersEnabled = true)
        assertTrue(SettingsViewModel(games, PreferencesRepository(preferencesStore), canCountVisits = false).uiState.value.isDeckNew)
        games.update { it.pull(0) }
        runCurrent()
        assertTrue(SettingsViewModel(games, PreferencesRepository(preferencesStore), canCountVisits = false).uiState.value.isGameInProgress)
    }

    @Test
    fun visitsAreOnlyCountedAfterAYes() = runTest {
        val settings = Settings(this, canCountVisits = true)
        assertEquals(false, settings.state.countsVisits)
        settings.viewModel.setCountsVisits(true)
        assertEquals(true, settings.state.countsVisits)
        assertEquals(true, Settings(this, canCountVisits = true).state.countsVisits)
        settings.viewModel.setCountsVisits(false)
        assertEquals(false, settings.state.countsVisits)
    }

    @Test
    fun phonesHaveNoSwitchForVisits() = runTest {
        assertNull(Settings(this).state.countsVisits)
    }

    @Test
    fun aThemeThatCannotBeSavedIsReportedUntilTheNextTry() = runTest {
        val settings = Settings(this)
        preferencesStore.isFull = true
        settings.viewModel.setTheme(ThemePreference.Light)
        assertTrue(settings.state.hasSaveFailed)
        assertEquals(ThemePreference.Default, settings.state.theme)

        preferencesStore.isFull = false
        settings.viewModel.setTheme(ThemePreference.Light)
        assertFalse(settings.state.hasSaveFailed)
        assertEquals(ThemePreference.Light, settings.state.theme)
    }
}
