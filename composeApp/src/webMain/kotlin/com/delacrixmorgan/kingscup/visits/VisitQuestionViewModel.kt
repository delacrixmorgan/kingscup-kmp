package com.delacrixmorgan.kingscup.visits

import androidx.datastore.core.IOException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.delacrixmorgan.kingscup.data.preferences.PreferencesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Asks once whether visits may be counted. The answer can be changed in the settings. */
class VisitQuestionViewModel(private val preferencesRepository: PreferencesRepository, canCountVisits: Boolean) : ViewModel() {
    private val isAnswered = MutableStateFlow(false)

    val isAsking: StateFlow<Boolean> =
        combine(preferencesRepository.countsVisitsFlow, isAnswered) { savedAnswer, isAnswered ->
            canCountVisits && savedAnswer == null && !isAnswered
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initialValue = false)

    fun answer(countsVisits: Boolean) {
        isAnswered.value = true
        viewModelScope.launch {
            try {
                preferencesRepository.saveCountsVisits(countsVisits)
            } catch (_: IOException) {
                // Counts as a no, and the next visit asks again
            }
        }
    }
}
