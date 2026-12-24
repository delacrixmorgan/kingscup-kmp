package com.delacrixmorgan.kingscup.ui.motion

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.browser.window

/** Follows the setting while the page is open, because people can change it at any time. */
internal object BrowserMotion {
    private val query = window.matchMedia("(prefers-reduced-motion: reduce)")

    var isReduced: Boolean by mutableStateOf(query.matches)
        private set

    init {
        query.addEventListener("change", { isReduced = query.matches })
    }
}

@Composable
internal actual fun isMotionReduced(): Boolean = BrowserMotion.isReduced
