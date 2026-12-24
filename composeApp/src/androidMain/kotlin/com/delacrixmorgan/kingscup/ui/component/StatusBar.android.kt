package com.delacrixmorgan.kingscup.ui.component

import android.view.View
import android.view.Window
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

@Composable
internal actual fun KeepStatusBarHidden() {
    val view = LocalView.current
    DisposableEffect(view) {
        view.dialogWindow()?.hideStatusBar()
        onDispose {}
    }
}

private fun View.dialogWindow(): Window? =
    generateSequence(this as Any?) { (it as? View)?.parent }.filterIsInstance<DialogWindowProvider>().firstOrNull()?.window

/** A swipe down still shows it for a moment. */
internal fun Window.hideStatusBar() {
    WindowCompat.getInsetsController(this, decorView).apply {
        systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        hide(WindowInsetsCompat.Type.statusBars())
    }
}
