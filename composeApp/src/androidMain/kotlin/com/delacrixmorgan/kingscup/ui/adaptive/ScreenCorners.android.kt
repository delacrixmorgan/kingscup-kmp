package com.delacrixmorgan.kingscup.ui.adaptive

import android.content.Context
import android.os.Build
import android.view.RoundedCorner
import android.view.WindowManager
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Before Android 12, apps can't know. A little rounding looks fine on both round and square screens. */
private val UnknownCornerRadius = 24.dp

@Composable
actual fun rememberScreenCornerRadius(): Dp {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return UnknownCornerRadius
    val context = LocalContext.current
    val configuration = LocalConfiguration.current // Changes when the window does, for example on another screen of a foldable
    val density = LocalDensity.current
    return remember(context, configuration, density) { with(density) { context.windowCornerRadius().toDp() } }
}

/** The largest corner, as split screen only has them on one side. */
@RequiresApi(Build.VERSION_CODES.S)
private fun Context.windowCornerRadius(): Int {
    val insets = getSystemService(WindowManager::class.java).currentWindowMetrics.windowInsets
    return listOf(
        RoundedCorner.POSITION_TOP_LEFT,
        RoundedCorner.POSITION_TOP_RIGHT,
        RoundedCorner.POSITION_BOTTOM_RIGHT,
        RoundedCorner.POSITION_BOTTOM_LEFT,
    ).maxOf { insets.getRoundedCorner(it)?.radius ?: 0 }
}
