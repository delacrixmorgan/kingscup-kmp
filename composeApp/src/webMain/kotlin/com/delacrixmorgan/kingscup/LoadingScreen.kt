@file:OptIn(ExperimentalWasmJsInterop::class)

package com.delacrixmorgan.kingscup

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import com.delacrixmorgan.kingscup.data.preferences.model.ThemePreference
import kingscup.composeapp.generated.resources.Res
import kingscup.composeapp.generated.resources.ic_back
import kingscup.composeapp.generated.resources.ic_book
import kingscup.composeapp.generated.resources.ic_check
import kingscup.composeapp.generated.resources.ic_close
import kingscup.composeapp.generated.resources.ic_edit
import kingscup.composeapp.generated.resources.ic_external
import kingscup.composeapp.generated.resources.ic_forward
import kingscup.composeapp.generated.resources.ic_play
import kingscup.composeapp.generated.resources.ic_settings
import kingscup.composeapp.generated.resources.ic_undo
import kotlinx.coroutines.withTimeoutOrNull
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.awaitPendingResourceStateLoads
import org.jetbrains.compose.resources.preloadImageVector
import kotlin.js.ExperimentalWasmJsInterop
import kotlin.js.js

private val icons = with(Res.drawable) {
    listOf(ic_undo, ic_book, ic_edit, ic_settings, ic_close, ic_back, ic_forward, ic_external, ic_check, ic_play)
}

/**
 * The page shows a loading screen by itself, see index.html. This takes it away once the game is there with its icons, which
 * would otherwise appear a moment later. The icons of the sheets load along with them.
 */
@OptIn(ExperimentalResourceApi::class)
@Composable
internal fun LoadingScreenUntilReady() {
    icons.forEach { preloadImageVector(it) }
    LaunchedEffect(Unit) {
        withFrameNanos {}
        withTimeoutOrNull(MAX_WAIT_MILLIS) { awaitPendingResourceStateLoads() } // The game can do without an icon
        repeat(2) { withFrameNanos {} } // The first one draws the game
        hideLoadingScreen()
    }
}

private const val MAX_WAIT_MILLIS = 3_000L

/** A browser without it gets a message from Compose, which the loading screen would cover. */
internal fun canDrawTheGame(): Boolean = js("!!document.createElement('canvas').getContext('webgl2')")

internal fun hideLoadingScreen(): Unit = js("window.kingsCupIsReady()")

/** Colours the page around the game, and the loading screen of the next visit. */
internal fun describeTheme(theme: ThemePreference): Unit = setPageTheme(
    when (theme) {
        ThemePreference.System -> "system"
        ThemePreference.Light -> "light"
        ThemePreference.Dark -> "dark"
    }
)

private fun setPageTheme(theme: String): Unit = js("window.kingsCupTheme(theme)")
