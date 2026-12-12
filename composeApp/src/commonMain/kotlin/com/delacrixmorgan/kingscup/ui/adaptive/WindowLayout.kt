package com.delacrixmorgan.kingscup.ui.adaptive

import androidx.compose.material3.adaptive.HingeInfo
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import androidx.window.core.layout.WindowSizeClass

/**
 * Shared breakpoints and window facts, so every screen makes the same layout decisions.
 *
 * Breakpoints follow the Material window size classes:
 * - width ≥ 600dp is Medium (unfolded foldables in portrait, small tablets)
 * - height < 480dp is Compact height (phones and cover screens in landscape, split screen)
 */
@Immutable
data class WindowLayout(
    val isWidthAtLeastMedium: Boolean,
    val isHeightCompact: Boolean,
    val isLandscape: Boolean,
    /**
     * A fold that splits the window into two areas: a half-opened foldable or a physical hinge.
     * Horizontal (`!isVertical`) is tabletop posture; vertical is book posture.
     */
    val separatingHinge: HingeInfo?,
) {
    /** True when content laid out side by side fits better than stacked. */
    val prefersSideBySide: Boolean get() = isLandscape && (isWidthAtLeastMedium || isHeightCompact)
}

object AdaptiveDefaults {
    /** Maximum width for single-column content such as lists and settings, to keep lines readable. */
    val MaxContentWidth = 600.dp
}

@Composable
fun currentWindowLayout(): WindowLayout {
    val adaptiveInfo = currentWindowAdaptiveInfoV2()
    val sizeClass = adaptiveInfo.windowSizeClass
    val containerSize = LocalWindowInfo.current.containerSize
    val hinge = adaptiveInfo.windowPosture.hingeList.firstOrNull { it.isSeparating }
    return remember(sizeClass, containerSize, hinge) {
        WindowLayout(
            isWidthAtLeastMedium = sizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND),
            isHeightCompact = !sizeClass.isHeightAtLeastBreakpoint(WindowSizeClass.HEIGHT_DP_MEDIUM_LOWER_BOUND),
            isLandscape = containerSize.width > containerSize.height,
            separatingHinge = hinge,
        )
    }
}
