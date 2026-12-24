package com.delacrixmorgan.kingscup

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.ComposeUiFlags
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.isDialogAnimationEnabled
import androidx.compose.ui.window.ComposeViewport
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.delacrixmorgan.kingscup.data.preferences.PreferencesRepository
import com.delacrixmorgan.kingscup.di.initKoin
import com.delacrixmorgan.kingscup.nav.BackClosesWhatIsOpen
import com.delacrixmorgan.kingscup.theme.AppTheme
import com.delacrixmorgan.kingscup.ui.App
import com.delacrixmorgan.kingscup.ui.motion.isMotionReduced
import com.delacrixmorgan.kingscup.visits.VisitCounter
import com.delacrixmorgan.kingscup.visits.WithVisitQuestion
import com.delacrixmorgan.kingscup.visits.firebaseWebApp
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    val preferencesRepository = initKoin().koin.get<PreferencesRepository>()
    val themeFlow = preferencesRepository.themeFlow
    firebaseWebApp?.let { MainScope().launch { VisitCounter(preferencesRepository, it).followTheAnswer() } }
    if (!canDrawTheGame()) hideLoadingScreen()
    ComposeViewport(
        viewportContainerId = "app",
        configure = {
            // Letters and emoji the app has no font for come from our own copy, see downloadFallbackFonts. By default they come from Google
            fontFallbackUrl = "fallback-fonts/"
            enableBrowserWindowInsets = true // For the notch and the keyboard of phones
        },
    ) {
        BackClosesWhatIsOpen()
        BrowserLanguageProvider {
            val savedTheme by themeFlow.collectAsStateWithLifecycle(null)
            savedTheme?.let { theme -> // Until then there is the loading screen, so the game never starts in the wrong colours
                LaunchedEffect(theme) { describeTheme(theme) }
                WithReducedMotion {
                    AppTheme(theme) {
                        Surface(color = MaterialTheme.colorScheme.background) { WithVisitQuestion { App() } }
                    }
                }
                LoadingScreenUntilReady()
            }
        }
    }
}

/** For the movements that Compose and Material make by themselves. */
@OptIn(ExperimentalComposeUiApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun WithReducedMotion(content: @Composable () -> Unit) {
    val isReduced = isMotionReduced()
    SideEffect { ComposeUiFlags.isDialogAnimationEnabled = !isReduced }
    MaterialTheme(motionScheme = if (isReduced) StillScheme else MotionScheme.standard(), content = content)
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private object StillScheme : MotionScheme {
    override fun <T> defaultSpatialSpec(): FiniteAnimationSpec<T> = snap()
    override fun <T> fastSpatialSpec(): FiniteAnimationSpec<T> = snap()
    override fun <T> slowSpatialSpec(): FiniteAnimationSpec<T> = snap()
    override fun <T> defaultEffectsSpec(): FiniteAnimationSpec<T> = snap()
    override fun <T> fastEffectsSpec(): FiniteAnimationSpec<T> = snap()
    override fun <T> slowEffectsSpec(): FiniteAnimationSpec<T> = snap()
}
