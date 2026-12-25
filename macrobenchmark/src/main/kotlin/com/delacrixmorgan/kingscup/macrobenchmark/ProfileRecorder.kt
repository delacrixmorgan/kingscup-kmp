package com.delacrixmorgan.kingscup.macrobenchmark

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Records which code the app needs to start and to play, so that Android can prepare that when the app is installed. Do this
 * again after big changes. It needs the build that still has its own names, on an emulator with Android 13 or later. It plays
 * in the app that is installed there, so don't use a phone with a game on it.
 *
 * ```
 * ./gradlew :composeApp:assembleProfile :macrobenchmark:assembleProfile
 * adb install -r composeApp/build/outputs/apk/profile/composeApp-profile.apk
 * adb install -r macrobenchmark/build/outputs/apk/profile/macrobenchmark-profile.apk
 * adb shell am instrument -w -e class com.delacrixmorgan.kingscup.macrobenchmark.ProfileRecorder \
 *     com.delacrixmorgan.kingscup.macrobenchmark/androidx.test.runner.AndroidJUnitRunner
 * adb pull /sdcard/Android/media/com.delacrixmorgan.kingscup.macrobenchmark
 * ```
 *
 * Two files go into composeApp/src/androidMain/baselineProfiles: startup-prof.txt is the one from [startup], and
 * baseline-prof.txt has the lines of both. Each needs a line break at the end, because the build joins them.
 */
@RunWith(AndroidJUnit4::class)
class ProfileRecorder {
    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun startup() = rule.collect(PACKAGE, maxIterations = 5, includeInStartupProfile = true) {
        startActivityAndWait()
        find(RANDOM_CARD)
    }

    @Test
    fun playing() = rule.collect(PACKAGE, maxIterations = 5) {
        startActivityAndWait()
        backToANewTable()
        repeat(2) {
            pullRandomCard()
            putAway()
        }
        pullRandomCard()
        putAway()
        undo()
        openAndCloseDecks()
    }

    private fun MacrobenchmarkScope.openAndCloseDecks() {
        find("Your decks").click()
        find("Settings").click()
        find("Back").click()
        find("Settings")
        device.pressBack()
        find(RANDOM_CARD)
    }
}
