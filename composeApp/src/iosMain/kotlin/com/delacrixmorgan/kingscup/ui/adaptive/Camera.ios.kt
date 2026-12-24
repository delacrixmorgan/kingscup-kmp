package com.delacrixmorgan.kingscup.ui.adaptive

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.union
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp

private var reportedCamera: WindowInsets by mutableStateOf(WindowInsets())

/**
 * Called from ContentView.swift with the space a camera takes up that isn't part of the safe area. That is the case on a
 * closed iPhone Duo, because the app hides the status bar. In points from the top and bottom of the window.
 */
fun reportCamera(top: Double, bottom: Double) {
    reportedCamera = WindowInsets(top = top.dp, bottom = bottom.dp)
}

@Composable
actual fun cameraInsets(): WindowInsets = WindowInsets.displayCutout.union(reportedCamera)
