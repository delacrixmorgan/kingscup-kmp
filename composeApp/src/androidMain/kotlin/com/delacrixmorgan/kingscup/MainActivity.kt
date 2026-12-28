package com.delacrixmorgan.kingscup

import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.delacrixmorgan.kingscup.data.localemanager.keepChosenLanguage
import com.delacrixmorgan.kingscup.data.localemanager.restoreOldLanguage
import com.delacrixmorgan.kingscup.data.localemanager.showChosenLanguage
import com.delacrixmorgan.kingscup.data.preferences.PreferencesRepository
import com.delacrixmorgan.kingscup.data.preferences.model.ThemePreference
import com.delacrixmorgan.kingscup.theme.AppTheme
import com.delacrixmorgan.kingscup.ui.App
import com.delacrixmorgan.kingscup.ui.component.hideStatusBar
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import org.koin.core.component.KoinComponent

/** An AppCompatActivity, because that can change the language of the app before Android 13. */
class MainActivity : AppCompatActivity(), KoinComponent {

    private val preferencesRepository: PreferencesRepository by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.hideStatusBar() // The clock and the battery would lie over the crowns in the corners
        lifecycleScope.launch { restoreOldLanguage(this@MainActivity, preferencesRepository) }
        setContent {
            val theme = remember { mutableStateOf<ThemePreference?>(null) }

            // Not before the theme is known, so the game never starts in the wrong colours
            theme.value?.let {
                AppTheme(it) {
                    // Each screen pads itself with WindowInsets.safeDrawing (system bars and display cutouts),
                    // so backgrounds still draw edge to edge.
                    Surface(color = MaterialTheme.colorScheme.background) { App() }
                }
            }
            val isDark = when (theme.value) {
                null, ThemePreference.System -> isSystemInDarkTheme()
                ThemePreference.Light -> false
                ThemePreference.Dark -> true
            }
            // Without this the bars follow the phone, also when another theme is chosen in the app
            LaunchedEffect(isDark) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { isDark },
                    navigationBarStyle = SystemBarStyle.auto(LightNavigationBar, DarkNavigationBar) { isDark },
                )
            }
            val lifecycleOwner = LocalLifecycleOwner.current
            LaunchedEffect(LocalLifecycleOwner.current) {
                lifecycleOwner.repeatOnLifecycle(state = Lifecycle.State.STARTED) {
                    preferencesRepository.themeFlow.collect { theme.value = it }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        keepChosenLanguage() // The phone may have changed while the app wasn't on screen
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        keepChosenLanguage()
    }

    override fun onLocalesChanged(locales: LocaleListCompat) {
        super.onLocalesChanged(locales)
        showChosenLanguage()
    }

    private companion object {
        // Behind the three buttons, where a phone has those. The same as Android's own.
        val LightNavigationBar = Color.argb(0xE6, 0xFF, 0xFF, 0xFF)
        val DarkNavigationBar = Color.argb(0x80, 0x1B, 0x1B, 0x1B)
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}