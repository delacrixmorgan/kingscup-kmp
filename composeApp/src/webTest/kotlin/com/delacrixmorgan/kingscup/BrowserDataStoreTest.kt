package com.delacrixmorgan.kingscup

import androidx.datastore.core.IOException
import com.delacrixmorgan.kingscup.data.preferences.PreferencesRepository
import com.delacrixmorgan.kingscup.data.preferences.model.ThemePreference
import kotlinx.browser.localStorage
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** With the browser's own storage, because this is about how the app opens it. */
class BrowserDataStoreTest {
    private val name = "test.preferences_pb"

    @AfterTest
    fun tearDown() = localStorage.clear()

    @Test
    fun savesWhereItStaysAfterTheTabIsClosed() = runTest {
        PreferencesRepository(createDataStore(name)).saveTheme(ThemePreference.Light)
        assertNotNull(localStorage.getItem(name))
        assertEquals(ThemePreference.Light, PreferencesRepository(createDataStore(name)).themeFlow.first())
    }

    @Test
    fun damagedStorageStartsAgainInsteadOfCrashing() = runTest {
        localStorage.setItem(name, "This is not a preferences file")
        val repository = PreferencesRepository(createDataStore(name))
        assertTrue(repository.jokerEnabledFlow.first())
        repository.saveTheme(ThemePreference.Light)
        assertEquals(ThemePreference.Light, repository.themeFlow.first())
    }

    /** The app expects an [IOException], and the browser throws something of its own. */
    @Test
    fun fullStorageCountsAsASaveThatFailed() = runTest {
        val repository = PreferencesRepository(createDataStore(name))
        fillLocalStorage()
        assertFailsWith<IOException> { repository.saveTheme(ThemePreference.Light) }
        assertEquals(ThemePreference.Default, repository.themeFlow.first())
    }

    private fun fillLocalStorage() {
        var size = 1 shl 22
        while (size > 0) {
            try {
                localStorage.setItem("filler$size", "x".repeat(size))
            } catch (_: Throwable) {
                // Too big, so half of it is next
            }
            size /= 2
        }
    }
}
