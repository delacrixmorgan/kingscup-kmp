package com.delacrixmorgan.kingscup.macrobenchmark

import androidx.benchmark.macro.BaselineProfileMode
import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.StartupTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Measures the table on a phone. It plays in the app that is installed there, and takes back every card that was pulled in
 * the game on the table.
 *
 * Install both apps and start it with adb. Gradle's own connected test task would remove the app afterwards, and with it
 * the settings and decks on the phone:
 *
 * ```
 * ./gradlew :composeApp:assembleBenchmark :macrobenchmark:assembleBenchmark
 * adb install -r composeApp/build/outputs/apk/benchmark/composeApp-benchmark.apk
 * adb install -r macrobenchmark/build/outputs/apk/benchmark/macrobenchmark-benchmark.apk
 * adb shell am instrument -w -e class com.delacrixmorgan.kingscup.macrobenchmark.TableBenchmark \
 *     com.delacrixmorgan.kingscup.macrobenchmark/androidx.test.runner.AndroidJUnitRunner
 * ```
 */
@RunWith(AndroidJUnit4::class)
class TableBenchmark {
    @get:Rule
    val rule = MacrobenchmarkRule()

    @Test
    fun openingCards() = measureFrames {
        repeat(TURNS) {
            pullRandomCard()
            putAway()
        }
    }

    @Test
    fun undoingCards() = measureFrames {
        repeat(TURNS) {
            pullRandomCard()
            putAway()
            undo()
        }
    }

    @Test
    fun startup() = rule.measureRepeated(
        packageName = PACKAGE,
        metrics = listOf(StartupTimingMetric()),
        compilationMode = CompilationMode.Partial(baselineProfileMode = BaselineProfileMode.UseIfAvailable),
        startupMode = StartupMode.COLD,
        iterations = ITERATIONS,
    ) {
        startActivityAndWait()
        find(RANDOM_CARD)
    }

    private fun measureFrames(play: MacrobenchmarkScope.() -> Unit) = rule.measureRepeated(
        packageName = PACKAGE,
        metrics = listOf(FrameTimingMetric()),
        compilationMode = CompilationMode.Partial(baselineProfileMode = BaselineProfileMode.UseIfAvailable),
        iterations = ITERATIONS,
        setupBlock = {
            startActivityAndWait()
            backToANewTable()
        },
        measureBlock = play,
    )

    private companion object {
        const val TURNS = 3 // One less than the number of Kings
        const val ITERATIONS = 5
    }
}
