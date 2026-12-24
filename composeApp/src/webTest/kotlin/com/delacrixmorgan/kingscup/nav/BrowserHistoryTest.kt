package com.delacrixmorgan.kingscup.nav

import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.NavigationEventHandler
import kotlinx.browser.window
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** With the browser's own history, because it only tells about a step back some time later. */
class BrowserHistoryTest {
    private val scope = CoroutineScope(Dispatchers.Default + Job())
    private val dispatcher = NavigationEventDispatcher()
    private val history = BrowserHistory(scope)

    /** What is open, as the sheets of the app tell it. */
    private val sheets = object : NavigationEventHandler<OpenLayer>(OpenLayer(0), isBackEnabled = false) {
        var layers = 0
            private set

        fun show(layers: Int) {
            this.layers = layers
            isBackEnabled = layers > 0
            setInfo(OpenLayer(layers), backInfo = List(layers) { OpenLayer(it) }, forwardInfo = emptyList())
        }

        override fun onBackCompleted() = show(layers - 1)
    }

    init {
        dispatcher.addHandler(sheets)
        dispatcher.addInput(history)
    }

    @AfterTest
    fun tearDown() {
        dispatcher.removeInput(history)
        dispatcher.dispose()
        scope.cancel()
    }

    @Test
    fun backClosesOneThingAtATime() = inBrowser {
        val start = window.history.length
        sheets.show(1)
        settle()
        sheets.show(3)
        settle()
        assertEquals(start + 3, window.history.length)

        window.history.back()
        settle()
        assertEquals(2, sheets.layers)
        window.history.back()
        settle()
        assertEquals(1, sheets.layers)
        window.history.back()
        settle()
        assertEquals(0, sheets.layers)
        assertEquals("0", step())
    }

    @Test
    fun holdingBackClosesSeveralThings() = inBrowser {
        sheets.show(3)
        settle()
        window.history.go(-2)
        settle()
        assertEquals(1, sheets.layers)
        assertEquals("1", step())
    }

    /** Otherwise people have to press Back once more for everything they closed. */
    @Test
    fun closingWithAButtonTakesItsStepsAway() = inBrowser {
        sheets.show(2)
        settle()
        assertEquals("2", step())
        sheets.show(0)
        settle()
        assertEquals("0", step())
        assertEquals(0, sheets.layers)
    }

    /** There is nothing to open again, so the steps have to match what is open. */
    @Test
    fun forwardOpensNothing() = inBrowser {
        sheets.show(1)
        settle()
        window.history.back()
        settle()
        window.history.forward()
        settle()
        assertEquals(0, sheets.layers)
        assertEquals("0", step())
    }

    private fun step() = window.history.state.toString()

    /** The browser goes back a moment later. A test may take 2 seconds in all. */
    private suspend fun settle() = delay(250)

    /** With the real clock, as the browser has no other. */
    private fun inBrowser(test: suspend () -> Unit) = runTest { withContext(Dispatchers.Default) { test() } }
}
