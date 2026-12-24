package com.delacrixmorgan.kingscup.visits

import com.delacrixmorgan.kingscup.data.FakeDataStore
import com.delacrixmorgan.kingscup.data.preferences.PreferencesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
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
class VisitQuestionViewModelTest {
    private val store = FakeDataStore()
    private val preferences = PreferencesRepository(store)

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.open(canCountVisits: Boolean = true) = VisitQuestionViewModel(preferences, canCountVisits).also {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { it.isAsking.collect {} }
        runCurrent()
    }

    @Test
    fun asksUntilThereIsAnAnswer() = runTest {
        listOf(false, true).forEach { answer ->
            store.updateData { it.toMutablePreferences().apply { clear() } }
            assertTrue(open().isAsking.value)
            val question = open() // Another visit without an answer
            assertTrue(question.isAsking.value)
            question.answer(answer)
            runCurrent()
            assertFalse(question.isAsking.value)
            assertEquals(answer, preferences.countsVisitsFlow.first())
            assertFalse(open().isAsking.value)
        }
    }

    @Test
    fun theSwitchInTheSettingsIsAnAnswerAsWell() = runTest {
        val question = open()
        preferences.saveCountsVisits(true)
        runCurrent()
        assertFalse(question.isAsking.value)
    }

    @Test
    fun anAnswerThatCannotBeSavedCountsAsANo() = runTest {
        val question = open()
        store.isFull = true
        question.answer(true)
        runCurrent()
        assertFalse(question.isAsking.value)
        assertNull(preferences.countsVisitsFlow.first())
    }

    @Test
    fun neverAsksWhereVisitsAreNotCounted() = runTest {
        assertFalse(open(canCountVisits = false).isAsking.value)
    }
}
