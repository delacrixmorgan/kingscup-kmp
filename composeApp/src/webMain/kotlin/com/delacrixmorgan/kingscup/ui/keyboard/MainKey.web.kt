package com.delacrixmorgan.kingscup.ui.keyboard

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.browser.window
import org.w3c.dom.events.Event
import org.w3c.dom.events.KeyboardEvent

/** On the window, as Compose only passes on keys to what has the focus. After a click with a mouse that is often nothing. */
@Composable
internal actual fun OnMainKey(isEnabled: Boolean, onPress: () -> Unit) {
    val currentOnPress by rememberUpdatedState(onPress)
    DisposableEffect(isEnabled) {
        val listener: (Event) -> Unit = { event ->
            if (isEnabled && event is KeyboardEvent && event.isMainKey) {
                event.preventDefault()
                currentOnPress()
            }
        }
        window.addEventListener("keydown", listener)
        onDispose { window.removeEventListener("keydown", listener) }
    }
}

/** A button that has the focus used the key already, which is why that prevents the default. Holding the key down counts once. */
private val KeyboardEvent.isMainKey: Boolean
    get() = (key == " " || key == "Enter") && !defaultPrevented && !repeat && !altKey && !ctrlKey && !metaKey
