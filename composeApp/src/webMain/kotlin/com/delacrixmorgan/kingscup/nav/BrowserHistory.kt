@file:OptIn(ExperimentalWasmJsInterop::class)

package com.delacrixmorgan.kingscup.nav

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.navigation3.scene.SceneInfo
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.NavigationEventHistory
import androidx.navigationevent.NavigationEventInput
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import kotlinx.browser.window
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.w3c.dom.events.Event
import org.w3c.dom.events.KeyboardEvent
import kotlin.js.ExperimentalWasmJsInterop
import kotlin.js.js

/** Makes the Back button of the browser close what is open, before it leaves the game. */
@Composable
internal fun BackClosesWhatIsOpen() {
    val dispatcher = LocalNavigationEventDispatcherOwner.current?.navigationEventDispatcher ?: return
    val scope = rememberCoroutineScope()
    DisposableEffect(dispatcher) {
        val history = BrowserHistory(scope)
        dispatcher.addInput(history)
        onDispose { dispatcher.removeInput(history) }
    }
}

/**
 * Keeps as many steps in the history of the browser as there are things open, each with its number as the state.
 *
 * They have to be there before someone goes back. Browsers skip steps that a page adds without a tap or a key, so adding the
 * next one after each step back would leave the game too early.
 */
internal class BrowserHistory(private val scope: CoroutineScope) : NavigationEventInput() {
    /** The step the browser is at. Not 0 after a reload with something open. */
    private var step = 0

    private var openLayers = 0

    /** The browser goes back a moment later, and tells it in the same way as when someone presses Back. */
    private var isGoingByItself = false

    private var update: Job? = null

    private val onStep: (Event) -> Unit = { onStepTo(historyStep()) }

    /** Compose only gets this key when the game has the focus, which it doesn't right after the page opened. */
    private val onKey: (Event) -> Unit = { event ->
        if (event is KeyboardEvent && event.key == "Escape" && !event.defaultPrevented && openLayers > 0) {
            event.preventDefault()
            dispatchOnBackCompleted()
        }
    }

    override fun onAdded(dispatcher: NavigationEventDispatcher) {
        step = historyStep()
        if (step < 0) {
            step = 0
            replaceHistoryStep(0)
        }
        window.addEventListener("popstate", onStep)
        window.addEventListener("keydown", onKey)
        updateSoon()
    }

    override fun onRemoved() {
        window.removeEventListener("popstate", onStep)
        window.removeEventListener("keydown", onKey)
        update?.cancel()
    }

    override fun onHistoryChanged(history: NavigationEventHistory) {
        openLayers = history.openLayers
        updateSoon()
    }

    private fun onStepTo(newStep: Int) {
        if (newStep < 0) return // Not one of ours, such as a link within the page
        val stepsBack = step - newStep
        step = newStep
        if (isGoingByItself) {
            isGoingByItself = false
            updateSoon()
        } else {
            repeat(stepsBack) { dispatchOnBackCompleted() }
            // Usually that closes something, which updates the history as well. This is for when it doesn't, and for Forward
            updateSoon(delayMillis = if (stepsBack > 0) CLOSING_MILLIS else 0)
        }
    }

    /** Not at once, because going from one sheet to another is more than one change. */
    private fun updateSoon(delayMillis: Long = 0) {
        update?.cancel()
        update = scope.launch {
            delay(delayMillis)
            when {
                isGoingByItself -> Unit // Comes back here when it is there
                openLayers > step -> while (step < openLayers) pushHistoryStep(++step)
                openLayers < step -> {
                    isGoingByItself = true
                    window.history.go(openLayers - step)
                }
            }
        }
    }

    private companion object {
        const val CLOSING_MILLIS = 500L
    }
}

/** Dialogs don't say what is underneath them, but they are always one more than that. */
private val NavigationEventHistory.openLayers: Int
    get() = when (mergedHistory.getOrNull(currentIndex)) {
        null -> 0
        is OpenLayer, is SceneInfo<*> -> currentIndex
        else -> currentIndex + 1
    }

/** Less than 0 when the page didn't set it. */
private fun historyStep(): Int = js("(typeof window.history.state === 'number' ? window.history.state : -1)")

private fun pushHistoryStep(step: Int): Unit = js("window.history.pushState(step, '')")

private fun replaceHistoryStep(step: Int): Unit = js("window.history.replaceState(step, '')")
