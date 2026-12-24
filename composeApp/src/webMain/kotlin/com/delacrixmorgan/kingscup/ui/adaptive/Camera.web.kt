package com.delacrixmorgan.kingscup.ui.adaptive

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.runtime.Composable

/** Around the page as well when a phone is on its side, as index.html lets the page go under the notch. */
@Composable
actual fun cameraInsets(): WindowInsets = WindowInsets.displayCutout
