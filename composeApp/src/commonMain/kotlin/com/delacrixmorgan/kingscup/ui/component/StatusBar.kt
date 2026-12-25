package com.delacrixmorgan.kingscup.ui.component

import androidx.compose.runtime.Composable

/** For inside a Material sheet. On Android that is a window of its own, which would bring back the clock and the battery. */
@Composable
internal expect fun KeepStatusBarHidden()
