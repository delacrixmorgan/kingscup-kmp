package com.delacrixmorgan.kingscup

import com.delacrixmorgan.kingscup.data.preferences.PreferencesRepository
import com.delacrixmorgan.kingscup.data.preferences.model.ThemePreference
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import okio.FileSystem
import okio.SYSTEM
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

class PhoneDataStoreTest {
    /** With a real file, because this is about how the app opens it. */
    @OptIn(ExperimentalUuidApi::class)
    @Test
    fun damagedFileStartsAgainInsteadOfCrashing() = runTest {
        val path = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "${Uuid.random()}.preferences_pb"
        FileSystem.SYSTEM.write(path) { writeUtf8("This is not a preferences file") }
        try {
            val repository = PreferencesRepository(createDataStore { path.toString() })
            assertTrue(repository.jokerEnabledFlow.first())
            repository.saveTheme(ThemePreference.Light)
            assertEquals(ThemePreference.Light, repository.themeFlow.first())
        } finally {
            FileSystem.SYSTEM.delete(path)
        }
    }
}
