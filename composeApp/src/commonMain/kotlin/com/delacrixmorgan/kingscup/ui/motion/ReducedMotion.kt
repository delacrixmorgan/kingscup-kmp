package com.delacrixmorgan.kingscup.ui.motion

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.runtime.Composable
import androidx.compose.ui.MotionDurationScale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

/** Asked for in the settings of the phone or computer: Reduce Motion on iOS and in browsers, no animations on Android. */
@Composable
internal expect fun isMotionReduced(): Boolean

/** Without animations everything is there at once. A short fade is the exception, as nothing moves and it is easier to follow. */
internal suspend fun <T> alsoWithReducedMotion(fade: suspend CoroutineScope.() -> T): T = withContext(FullDuration, fade)

/**
 * For everything that moves. On phones Compose already leaves out animations by itself with [isMotionReduced], but in a
 * browser it doesn't know about the setting.
 */
internal suspend fun <T> withMotion(isReduced: Boolean, move: suspend CoroutineScope.() -> T): T =
    if (isReduced) withContext(NoDuration, move) else coroutineScope(move)

/** The same as [withMotion], for animations that take a [spec]. */
@Composable
internal fun <T> motionSpec(spec: FiniteAnimationSpec<T>): FiniteAnimationSpec<T> = if (isMotionReduced()) snap() else spec

private object FullDuration : MotionDurationScale {
    override val scaleFactor: Float get() = 1F
}

private object NoDuration : MotionDurationScale {
    override val scaleFactor: Float get() = 0F
}
