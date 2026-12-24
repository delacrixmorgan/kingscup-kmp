package com.delacrixmorgan.kingscup.nav

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState

/** Something that is open, and closes with Back. */
internal data class OpenLayer(val level: Int) : NavigationEventInfo()

/**
 * Takes the back gesture, for as long as something is open.
 *
 * @param layers How often people can go back before everything is closed. A browser needs to know this in advance, because
 * each of them is a step in its history.
 */
@Composable
internal fun CloseOnBack(layers: Int, onBack: () -> Unit) {
    val open = remember(layers) { List(layers) { OpenLayer(it) } }
    val currentOnBack by rememberUpdatedState(onBack)
    NavigationBackHandler(
        state = rememberNavigationEventState(currentInfo = OpenLayer(layers), backInfo = open),
        isBackEnabled = layers > 0,
        // A new one for each number of layers. The handler only passes on the layers when one of its own parameters changes
        onBackCompleted = remember(layers) { { currentOnBack() } },
    )
}
