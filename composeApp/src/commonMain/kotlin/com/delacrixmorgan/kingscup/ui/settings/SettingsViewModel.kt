package com.delacrixmorgan.kingscup.ui.settings

import androidx.compose.runtime.Immutable
import androidx.datastore.core.IOException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.delacrixmorgan.kingscup.data.game.GameRepository
import com.delacrixmorgan.kingscup.data.preferences.PreferencesRepository
import com.delacrixmorgan.kingscup.data.preferences.model.ThemePreference
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** The language isn't part of this, because the system keeps it and the screen can already read it. */
class SettingsViewModel(
    gameRepository: GameRepository,
    private val preferencesRepository: PreferencesRepository,
    canCountVisits: Boolean,
) : ViewModel() {
    private val hasSaveFailed = MutableStateFlow(false)

    val uiState: StateFlow<SettingsUiState> =
        combine(
            preferencesRepository.themeFlow,
            gameRepository.game,
            preferencesRepository.countsVisitsFlow,
            hasSaveFailed,
        ) { theme, game, countsVisits, hasSaveFailed ->
            SettingsUiState(
                theme = theme,
                isGameInProgress = game?.isInProgress == true,
                isDeckNew = game?.isStarted == false,
                countsVisits = if (canCountVisits) countsVisits == true else null,
                hasSaveFailed = hasSaveFailed,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            // The game is known already, so its part of the settings doesn't appear a moment later than the rest
            initialValue = SettingsUiState(
                isGameInProgress = gameRepository.game.value?.isInProgress == true,
                isDeckNew = gameRepository.game.value?.isStarted == false,
            ),
        )

    fun setTheme(theme: ThemePreference) = save { preferencesRepository.saveTheme(theme) }

    fun setCountsVisits(countsVisits: Boolean) = save { preferencesRepository.saveCountsVisits(countsVisits) }

    private fun save(change: suspend () -> Unit) {
        viewModelScope.launch {
            hasSaveFailed.value = false
            try {
                change()
            } catch (_: IOException) {
                hasSaveFailed.value = true
            }
        }
    }
}

/**
 * @property theme Null until it has been read.
 * @property isGameInProgress There is something to start again.
 * @property isDeckNew No card is pulled yet, so the cards can still be shuffled. False as well after the last King.
 * @property countsVisits Null where there is nothing to choose, as on phones. False as well when nobody answered yet.
 * @property hasSaveFailed The last change couldn't be written, for example because the phone is full.
 */
@Immutable
data class SettingsUiState(
    val theme: ThemePreference? = null,
    val isGameInProgress: Boolean = false,
    val isDeckNew: Boolean = false,
    val countsVisits: Boolean? = null,
    val hasSaveFailed: Boolean = false,
)
