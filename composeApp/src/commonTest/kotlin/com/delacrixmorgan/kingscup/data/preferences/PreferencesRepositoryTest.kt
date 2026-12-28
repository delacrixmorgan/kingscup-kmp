package com.delacrixmorgan.kingscup.data.preferences

import com.delacrixmorgan.kingscup.data.FakeDataStore
import com.delacrixmorgan.kingscup.data.preferences.model.ThemePreference
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PreferencesRepositoryTest {
    private val repository = PreferencesRepository(FakeDataStore())

    @Test
    fun jokersAreOnForNewPlayers() = runTest {
        assertTrue(repository.jokerEnabledFlow.first())
    }

    @Test
    fun jokersStayOffForAnyoneWhoTurnedThemOff() = runTest {
        repository.saveJokerEnabled(false)
        assertFalse(repository.jokerEnabledFlow.first())
    }

    @Test
    fun theThemeIsDarkForNewPlayers() = runTest {
        assertEquals(ThemePreference.Dark, repository.themeFlow.first())
    }

    @Test
    fun followingThePhoneStaysForAnyoneWhoChoseIt() = runTest {
        repository.saveTheme(ThemePreference.System)
        assertEquals(ThemePreference.System, repository.themeFlow.first())
    }
}
