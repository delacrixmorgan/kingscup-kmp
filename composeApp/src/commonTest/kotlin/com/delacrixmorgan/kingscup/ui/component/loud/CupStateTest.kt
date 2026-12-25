package com.delacrixmorgan.kingscup.ui.component.loud

import androidx.compose.runtime.BroadcastFrameClock
import com.delacrixmorgan.kingscup.data.game.Game
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class CupStateTest {
    private val clock = BroadcastFrameClock()
    private var now = 0L

    /** Runs a movement for this long, as the frames of the screen would, and then interrupts it. */
    private fun TestScope.move(millis: Int, movement: suspend () -> Unit) {
        val job = backgroundScope.launch(clock + UnconfinedTestDispatcher(testScheduler)) { movement() }
        for (frame in 0..millis step 10) clock.sendFrame((now + frame) * 1_000_000L)
        now += millis
        job.cancel()
    }

    @Test
    fun aSpillEndsWhereAGameThatWasOverAlreadyStarts() = runTest {
        val cup = CupState(Game.KINGS, isOverflowing = false)
        assertFalse(cup.isOverflowing)

        move(CupOverflow.DURATION_MILLIS + 100) { cup.overflow() }

        val overAlready = CupState(Game.KINGS, isOverflowing = true)
        assertTrue(overAlready.isOverflowing)
        assertEquals(overAlready.spillMillis, cup.spillMillis)
        assertEquals(overAlready.level, cup.level)
    }

    @Test
    fun theSpillRunsBackIntoTheCup() = runTest {
        val cup = CupState(Game.KINGS, isOverflowing = true)

        move(400) { cup.fillTo(3) }

        assertFalse(cup.isOverflowing)
        assertEquals(3F, cup.level)
    }

    @Test
    fun undoInTheMiddleOfASpillCarriesOnFromThere() = runTest {
        val cup = CupState(Game.KINGS, isOverflowing = false)
        move(700) { cup.overflow() }
        val spilt = cup.spillMillis
        assertTrue(spilt > 0F && spilt < CupOverflow.DURATION_MILLIS)

        move(100) { cup.fillTo(3) }

        assertTrue(cup.spillMillis > 0F && cup.spillMillis < spilt)
    }
}
