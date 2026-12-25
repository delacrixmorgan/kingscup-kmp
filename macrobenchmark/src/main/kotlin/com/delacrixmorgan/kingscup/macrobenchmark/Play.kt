package com.delacrixmorgan.kingscup.macrobenchmark

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until

internal const val PACKAGE = "com.delacrixmorgan.kingscup"
internal const val RANDOM_CARD = "Pull a random card"
private const val CLOSE = "Close"
private const val UNDO = "Put the last card back"
private const val TIMEOUT_MILLIS = 3_000L
private const val ANIMATION_MILLIS = 700L // A little longer than the longest movement

internal fun MacrobenchmarkScope.pullRandomCard() {
    find(RANDOM_CARD).click()
    find(CLOSE)
    Thread.sleep(ANIMATION_MILLIS)
}

internal fun MacrobenchmarkScope.putAway() {
    device.pressBack()
    waitForTable()
}

internal fun MacrobenchmarkScope.undo() {
    find(UNDO).click()
    Thread.sleep(ANIMATION_MILLIS)
}

/** So that a round never runs into the fourth King: takes back every card that was pulled. */
internal fun MacrobenchmarkScope.backToANewTable() {
    if (device.hasObject(By.desc(CLOSE))) putAway()
    while (true) {
        val undo = device.findObject(By.desc(UNDO).enabled(true)) ?: return
        if (device.hasObject(By.desc("56 cards left")) || device.hasObject(By.desc("52 cards left"))) return
        undo.click()
        device.waitForIdle()
    }
}

internal fun MacrobenchmarkScope.find(description: String): UiObject2 =
    checkNotNull(device.wait(Until.findObject(By.desc(description)), TIMEOUT_MILLIS)) { "Can't see: $description" }

private fun MacrobenchmarkScope.waitForTable() {
    device.wait(Until.gone(By.desc(CLOSE)), TIMEOUT_MILLIS)
    Thread.sleep(ANIMATION_MILLIS)
}
