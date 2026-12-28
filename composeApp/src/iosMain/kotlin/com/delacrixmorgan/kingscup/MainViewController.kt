package com.delacrixmorgan.kingscup

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.uikit.OnFocusBehavior
import androidx.compose.ui.window.ComposeUIViewController
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.delacrixmorgan.kingscup.data.preferences.PreferencesRepository
import com.delacrixmorgan.kingscup.data.preferences.model.ThemePreference
import com.delacrixmorgan.kingscup.theme.AppTheme
import com.delacrixmorgan.kingscup.ui.App
import org.koin.core.component.get

fun MainViewController() = ComposeUIViewController(
    configure = { onFocusBehavior = OnFocusBehavior.DoNothing } // The screens make room for the keyboard themselves
) {
    val preferencesRepository = KoinHelper.get<PreferencesRepository>()
    val theme = remember { mutableStateOf<ThemePreference?>(null) }

    // Not before the theme is known, so the game never starts in the wrong colours
    theme.value?.let {
        AppTheme(it) {
            // Each screen pads itself with WindowInsets.safeDrawing (system bars and display cutouts),
            // so backgrounds still draw edge to edge.
            Surface(color = MaterialTheme.colorScheme.background) { App() }
        }
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(LocalLifecycleOwner.current) {
        lifecycleOwner.repeatOnLifecycle(state = Lifecycle.State.STARTED) {
            preferencesRepository.themeFlow.collect { theme.value = it }
        }
    }
}