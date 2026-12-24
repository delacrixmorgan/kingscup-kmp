package com.delacrixmorgan.kingscup.ui.adaptive

import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity

@Composable
actual fun currentFold(): Fold? {
    val hinge = currentWindowAdaptiveInfoV2().windowPosture.hingeList.firstOrNull { it.isSeparating && !it.isVertical } ?: return null
    return with(LocalDensity.current) { Fold(hinge.bounds.top.toDp(), hinge.bounds.bottom.toDp()) }
}
