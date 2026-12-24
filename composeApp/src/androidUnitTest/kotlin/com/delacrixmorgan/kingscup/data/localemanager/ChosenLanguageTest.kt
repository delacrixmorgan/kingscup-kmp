package com.delacrixmorgan.kingscup.data.localemanager

import android.app.Application
import android.content.res.Configuration
import android.os.Bundle
import android.os.LocaleList
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Happened on Android 12: after choosing French the table stayed in German, and after turning the phone everything was again. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [31])
class ChosenLanguageTest {
    private lateinit var original: LocaleList

    @Before
    fun setUp() {
        original = LocaleList.getDefault()
    }

    @After
    fun tearDown() {
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.getEmptyLocaleList())
        LocaleList.setDefault(original)
    }

    @Test
    fun theViewsHearAboutAChosenLanguage() {
        val activity = startActivity()

        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags("fr"))
        activity.showChosenLanguage()

        assertTrue(activity.view.changes > 0)
        assertEquals("fr", LocaleList.getDefault()[0].language)
    }

    @Test
    fun theChosenLanguageStaysAfterAChangeOfThePhone() {
        val activity = startActivity()
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags("he"))
        LocaleList.setDefault(LocaleList.forLanguageTags("de")) // What AppCompat does then

        activity.keepChosenLanguage()

        assertEquals("he", LocaleList.getDefault()[0].toLanguageTag())
        assertEquals(View.LAYOUT_DIRECTION_RTL, activity.window.decorView.layoutDirection)
    }

    @Test
    fun withoutAChosenLanguageItStaysTheOneOfThePhone() {
        val activity = startActivity()
        LocaleList.setDefault(LocaleList.forLanguageTags("th"))

        activity.keepChosenLanguage()

        assertEquals("th", LocaleList.getDefault()[0].language)
    }

    private fun startActivity() = Robolectric.buildActivity(TestActivity::class.java).setup().get()

    class TestActivity : AppCompatActivity() {
        lateinit var view: TestView

        override fun onCreate(savedInstanceState: Bundle?) {
            setTheme(androidx.appcompat.R.style.Theme_AppCompat)
            super.onCreate(savedInstanceState)
            view = TestView(this)
            setContentView(view)
        }
    }

    class TestView(activity: AppCompatActivity) : View(activity) {
        var changes = 0

        override fun onConfigurationChanged(newConfig: Configuration?) {
            super.onConfigurationChanged(newConfig)
            changes++
        }
    }
}
