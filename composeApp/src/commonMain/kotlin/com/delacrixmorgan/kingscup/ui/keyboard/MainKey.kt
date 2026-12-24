package com.delacrixmorgan.kingscup.ui.keyboard

import androidx.compose.runtime.Composable

/**
 * Space or Enter anywhere on the page, as long as no button has the focus. Those keys press the button then.
 *
 * Only in a browser. A phone has no keyboard, or one that starts by moving the focus.
 */
@Composable
internal expect fun OnMainKey(isEnabled: Boolean, onPress: () -> Unit)
