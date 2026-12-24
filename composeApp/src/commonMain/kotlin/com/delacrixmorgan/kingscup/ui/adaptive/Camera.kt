package com.delacrixmorgan.kingscup.ui.adaptive

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.runtime.Composable

/** Keeps things clear of the camera, also where the system leaves that to the app. */
@Composable
expect fun cameraInsets(): WindowInsets
