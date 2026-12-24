package com.delacrixmorgan.kingscup.ui.adaptive

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.uikit.LocalUIView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import platform.Foundation.NSProcessInfo
import platform.UIKit.UICornerConfiguration
import platform.UIKit.UICornerRadius
import platform.UIKit.UIRectCornerTopLeft
import platform.UIKit.UIView
import platform.UIKit.UIWindow

/** iPhones from before iOS 26 that can still run this app have corners between 39 and 55 points, if they are round. */
private val TypicalCornerRadius = 47.dp

@Composable
actual fun rememberScreenCornerRadius(): Dp {
    val window = LocalUIView.current.window
    val size = LocalWindowInfo.current.containerSize // Asks again when the window changes
    return remember(window, size) { window?.cornerRadius() ?: TypicalCornerRadius }
}

/** iOS doesn't tell the radius itself, but it does tell which corners would fit a view that fills the window. */
@OptIn(ExperimentalForeignApi::class)
private fun UIWindow.cornerRadius(): Dp {
    val isRound = safeAreaInsets.useContents { bottom > 0.0 }
    if (NSProcessInfo.processInfo.operatingSystemVersion.useContents { majorVersion } < 26) {
        return if (isRound) TypicalCornerRadius else 0.dp
    }
    val probe = UIView(frame = bounds)
    probe.hidden = true
    probe.setCornerConfiguration(UICornerConfiguration.configurationWithUniformRadius(UICornerRadius.containerConcentricRadius()))
    addSubview(probe)
    probe.layoutIfNeeded()
    val radius = probe.effectiveRadiusForCorner(UIRectCornerTopLeft)
    probe.removeFromSuperview()
    return radius.dp
}
