package com.delacrixmorgan.kingscup.ui.adaptive

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp

private var reportedFold: Fold? by mutableStateOf(null)

/** Called from ContentView.swift, because Kotlin doesn't know this part of iOS 27.1 yet. In points from the top of the window. */
fun reportFold(top: Double, bottom: Double) {
    reportedFold = Fold(top.dp, bottom.dp)
}

/** Called from ContentView.swift when nothing divides the screen. */
fun reportNoFold() {
    reportedFold = null
}

@Composable
actual fun currentFold(): Fold? = reportedFold
