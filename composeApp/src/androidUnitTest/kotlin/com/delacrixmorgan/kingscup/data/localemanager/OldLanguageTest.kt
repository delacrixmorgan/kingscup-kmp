package com.delacrixmorgan.kingscup.data.localemanager

import android.app.Application
import android.app.LocaleManager
import android.os.LocaleList
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.delacrixmorgan.kingscup.data.FakeDataStore
import com.delacrixmorgan.kingscup.data.preferences.PreferencesRepository
import com.delacrixmorgan.kingscup.data.preferences.model.LocalePreference
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertNull

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36])
class OldLanguageTest {
    private val dataStore = FakeDataStore()
    private val repository = PreferencesRepository(dataStore)
    private val context = RuntimeEnvironment.getApplication()
    private val localeManager = context.getSystemService(LocaleManager::class.java)

    private suspend fun save(code: String) = dataStore.edit { it[stringPreferencesKey("GoqLZdFnasfFBnsgfQfm")] = code }
    private suspend fun restore() = restoreOldLanguage(context, repository)
    private val current get() = localeManager.applicationLocales.toLanguageTags()

    @Test
    fun theLanguageComesBackOnce() = runTest {
        save("pt-BR")
        restore()
        assertEquals("pt-BR", current)
        assertNull(repository.oldLanguage())

        localeManager.applicationLocales = LocaleList.getEmptyLocaleList() // Chosen in the settings of the phone
        restore()
        assertEquals("", current)
    }

    @Test
    fun koreanHadAnotherCode() = runTest {
        save("kr")
        restore()
        assertEquals("ko", current)
    }

    @Test
    fun itWaitsAsLongAsAndroidStillKnowsTheLanguage() = runTest {
        save("pt-BR")
        localeManager.applicationLocales = LocaleList.forLanguageTags("pt-BR")
        restore()
        assertEquals(LocalePreference.BrazilianPortuguese, repository.oldLanguage())
        localeManager.applicationLocales = LocaleList.getEmptyLocaleList()
        restore()
        assertEquals("pt-BR", current)
    }

    @Test
    fun aNewChoiceStays() = runTest {
        save("pt-BR")
        localeManager.applicationLocales = LocaleList.forLanguageTags("de")
        restore()
        assertEquals("de", current)
        assertNull(repository.oldLanguage())
    }

    @Test
    fun theLanguageOfThePhoneIsNotFixed() = runTest {
        save("en")
        restore()
        assertEquals("", current, "The app keeps following the phone")
        assertNull(repository.oldLanguage())
    }

    @Test
    fun aFullPhoneDoesNotCrashTheApp() = runTest {
        save("pt-BR")
        dataStore.isFull = true
        restore()
        assertEquals("pt-BR", current)
    }
}
