package com.delacrixmorgan.kingscup.data.game

import androidx.datastore.preferences.core.edit
import com.delacrixmorgan.kingscup.data.FakeDataStore
import com.delacrixmorgan.kingscup.data.externalScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class GameRepositoryTest {
    private val dataStore = FakeDataStore()

    private fun TestScope.repository() = GameRepository(dataStore, externalScope)

    private suspend fun TestScope.loadedGame(jokersEnabled: Boolean = true): Game {
        return repository().also { it.load(jokersEnabled) }.game.value!!
    }

    @Test
    fun dealsANewGameWhenNothingIsSaved() = runTest {
        val repository = repository()
        assertNull(repository.game.value)
        repository.load(jokersEnabled = true)
        assertEquals(56, repository.game.value?.cardsLeft)
    }

    @Test
    fun savedGameLoadsBackTheSame() = runTest {
        val before = repository()
        before.load(jokersEnabled = true)
        repeat(20) { before.update { it.pullRandom().putAway() } }
        assertEquals(before.game.value, loadedGame())
    }

    @Test
    fun openCardAndUndoAreSavedToo() = runTest {
        val before = repository()
        before.load(jokersEnabled = true)
        before.update { it.pull(5).putAway() }
        before.update { it.pull(9) }
        assertEquals(before.game.value, loadedGame())
        assertNotNull(loadedGame().openCard)

        before.update { it.undo() }
        assertEquals(listOf(5), loadedGame().pulled)
    }

    @Test
    fun untouchedGameIsTheSameAfterARestart() = runTest {
        assertEquals(loadedGame(), loadedGame())
    }

    @Test
    fun jokersSwitchChangesASavedGameOnlyIfItHasNotStarted() = runTest {
        loadedGame(jokersEnabled = true)
        assertFalse(loadedGame(jokersEnabled = false).hasJokers)

        val started = repository()
        started.load(jokersEnabled = false)
        started.update { it.pull(0) }
        assertEquals(started.game.value, loadedGame(jokersEnabled = true))
    }

    @Test
    fun damagedSaveStartsAFreshGame() = runTest {
        val card = """{"suit":"Spade","rank":"King"}"""
        val damaged = listOf(
            "", "null", "not json", "[]", "{}", """{"cards":[""",
            """{"cards":[]}""",
            """{"cards":[$card,$card]}""",
            """{"cards":[{"suit":"Spade","rank":"Eleven"}]}""",
        ) + listOf(
            Game.deal(jokers = true).copy(pulled = listOf(99)),
            Game.deal(jokers = true).copy(pulled = listOf(3, 3)),
            Game.deal(jokers = true).copy(isCardOpen = true),
            Game.deal(jokers = false).let { it.copy(cards = it.cards + it.cards.take(4)) },
        ).map { Json.encodeToString(it) }

        damaged.forEach { save ->
            dataStore.edit { it[GameRepository.KEY_GAME] = save }
            val game = loadedGame()
            assertEquals(56, game.cardsLeft, "Loaded from: $save")
            assertNull(game.openCard)
        }
    }

    @Test
    fun gameGoesOnWhenTheDeviceCannotSave() = runTest {
        dataStore.isBroken = true
        val repository = repository()
        repository.load(jokersEnabled = true)
        repository.update { it.pull(3) }
        assertEquals(55, repository.game.value?.cardsLeft)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun saveFinishesAfterTheScreenIsGone() = runTest {
        val repository = repository()
        repository.load(jokersEnabled = true)
        dataStore.writeTimeInMs = 100

        val screen = launch { repository.update { it.pull(3) } }
        runCurrent()
        screen.cancel()
        delay(200)

        assertEquals(listOf(3), loadedGame().pulled)
    }

    @Test
    fun changesBeforeLoadingAreIgnored() = runTest {
        val repository = repository()
        repository.update { it.pull(3) }
        assertNull(repository.game.value)
    }
}
