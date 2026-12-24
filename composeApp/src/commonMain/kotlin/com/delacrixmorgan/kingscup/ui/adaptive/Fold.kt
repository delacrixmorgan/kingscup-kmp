package com.delacrixmorgan.kingscup.ui.adaptive

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The fold of a phone that stands half open, with one half up and the other flat on the table. Nothing may lie across it.
 *
 * @property top From the top of the window, and so is [bottom]. The same place, unless the fold hides a part of the screen.
 */
@Immutable
data class Fold(val top: Dp, val bottom: Dp) {
    /** False when only a sliver of the window is on one side, for example in split screen. */
    fun dividesWindow(height: Dp): Boolean = top >= SmallestHalf && height - bottom >= SmallestHalf

    private companion object {
        val SmallestHalf = 200.dp
    }
}

/** Null when the screen is flat, and when the fold runs from top to bottom, as in a book. */
@Composable
expect fun currentFold(): Fold?
