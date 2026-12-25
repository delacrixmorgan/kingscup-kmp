package com.delacrixmorgan.kingscup.ui.styleguide.theme

import androidx.datastore.core.IOException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.delacrixmorgan.kingscup.data.preferences.PreferencesRepository
import com.delacrixmorgan.kingscup.data.preferences.model.ThemePreference
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ThemeViewModel(
    private val preferencesRepository: PreferencesRepository,
) : ViewModel() {
    /** Null until it has been read. */
    val uiState: StateFlow<ThemePreference?> = preferencesRepository.themeFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null,
        )

    fun setTheme(theme: ThemePreference) {
        viewModelScope.launch {
            try {
                preferencesRepository.saveTheme(theme)
            } catch (_: IOException) {
                // For example a full disk. The theme stays as it is, which is plain to see here
            }
        }
    }
}
