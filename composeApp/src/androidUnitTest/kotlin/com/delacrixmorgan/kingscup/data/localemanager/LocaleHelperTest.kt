package com.delacrixmorgan.kingscup.data.localemanager

import android.app.Application
import android.content.res.Configuration
import android.os.LocaleList
import com.delacrixmorgan.kingscup.data.preferences.model.LocalePreference
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36])
class LocaleHelperTest {
    private lateinit var original: LocaleList

    @Before
    fun setUp() {
        original = LocaleList.getDefault()
    }

    @After
    fun tearDown() = LocaleList.setDefault(original)

    /** Happened on a Pixel 8a with Android 17: everything was in Thai, but the settings said English. */
    @Test
    fun theLanguageIsTheOneOfTheTextsWhenAndroidPutsAnotherFirstInTheResources() {
        LocaleList.setDefault(LocaleList.forLanguageTags("th,en-US"))
        val configuration = Configuration().apply { setLocales(LocaleList.forLanguageTags("en-US,th")) }
        val context = RuntimeEnvironment.getApplication().createConfigurationContext(configuration)
        assertEquals("en", context.resources.configuration.locales[0].language)

        assertEquals(LocalePreference.Thai, LocaleHelper(context).getSystemLanguage())
    }
}
