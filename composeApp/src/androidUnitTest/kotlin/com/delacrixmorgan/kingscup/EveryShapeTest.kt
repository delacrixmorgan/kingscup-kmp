package com.delacrixmorgan.kingscup

import android.app.Application
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.delacrixmorgan.kingscup.data.game.GameRepository
import kingscup.composeapp.generated.resources.Res
import kingscup.composeapp.generated.resources.deck_buttonClose
import kingscup.composeapp.generated.resources.deck_title
import kingscup.composeapp.generated.resources.settings_title
import kingscup.composeapp.generated.resources.table_buttonRandomCard
import kingscup.composeapp.generated.resources.table_card
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.runner.RunWith
import org.koin.mp.KoinPlatform
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** The sizes in FOLDABLE_AUDIT.md, tablets and split screen, also from right to left. */
@RunWith(ParameterizedRobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36])
class EveryShapeTest(private val shape: String) {
    @get:Rule(order = 0)
    val size = object : ExternalResource() {
        override fun before() = RuntimeEnvironment.setQualifiers(shape)
    }

    @get:Rule(order = 1)
    val appModules = AppModules()

    @get:Rule(order = 2)
    val app = createAndroidComposeRule<MainActivity>()

    private fun text(resource: StringResource, vararg arguments: Any): String = runBlocking { getString(resource, *arguments) }
    private fun tapButton(resource: StringResource) = app.onNodeWithContentDescription(text(resource)).performClick()
    private fun openCard() = assertNotNull(KoinPlatform.getKoin().get<GameRepository>().game.value).openCard

    private fun waitForTable() = app.waitUntil(TIMEOUT) {
        app.onAllNodes(hasContentDescription(text(Res.string.deck_title))).fetchSemanticsNodes().size == 1 && heading() == null
    }

    private fun heading(): String? = app
        .onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        .fetchSemanticsNodes()
        .firstNotNullOfOrNull { it.config.getOrNull(SemanticsProperties.Text)?.firstOrNull()?.text }

    @Test
    fun everyCardIsOnTheScreen() {
        waitForTable()
        app.waitForIdle()
        val screen = app.onRoot().getUnclippedBoundsInRoot()
        (1..56).forEach { number ->
            val card = app.onNodeWithContentDescription(text(Res.string.table_card, number.toString())).getUnclippedBoundsInRoot()
            assertTrue(card.left > -MARGIN && card.right < screen.width + MARGIN, "Card $number at $card")
            assertTrue(card.top > -MARGIN && card.bottom < screen.height + MARGIN, "Card $number at $card")
        }
    }

    @Test
    fun theSheetsOpenInsideTheScreenAndClose() {
        waitForTable()
        tapButton(Res.string.deck_title)
        app.waitUntil(TIMEOUT) { heading() == text(Res.string.deck_title) }
        assertIsOnScreen(Res.string.deck_title)
        tapButton(Res.string.settings_title)
        app.waitUntil(TIMEOUT) { heading() == text(Res.string.settings_title) }
        assertIsOnScreen(Res.string.settings_title)
        tapButton(Res.string.deck_buttonClose)
        waitForTable()
    }

    private fun assertIsOnScreen(heading: StringResource) {
        app.waitForIdle()
        val screen = app.onRoot().getUnclippedBoundsInRoot()
        val close = app.onNodeWithContentDescription(text(Res.string.deck_buttonClose)).getUnclippedBoundsInRoot()
        listOf(app.onNodeWithText(text(heading)).getUnclippedBoundsInRoot(), close).forEach {
            assertTrue(it.left >= 0.dp && it.right <= screen.width && it.top >= 0.dp && it.bottom <= screen.height, "$it on $screen")
        }
    }

    @Test
    fun aCardStaysOpenWhenTheScreenTurns() {
        waitForTable()
        tapButton(Res.string.table_buttonRandomCard)
        app.waitUntil(TIMEOUT) { openCard() != null }
        val card = openCard()
        val (width, height) = Regex("w(\\d+)dp-h(\\d+)dp").find(shape)!!.destructured
        RuntimeEnvironment.setQualifiers("+w${height}dp-h${width}dp-${if (height.toInt() > width.toInt()) "land" else "port"}")
        app.activityRule.scenario.recreate()
        app.waitForIdle()
        assertEquals(card, openCard())
        app.runOnUiThread { app.activity.onBackPressedDispatcher.onBackPressed() } // Only puts away a card that is showing
        app.waitUntil(TIMEOUT) { openCard() == null }
        waitForTable()
    }

    companion object {
        private const val TIMEOUT = 10_000L

        /** A tilted card reaches a little further than a straight one. */
        private val MARGIN = 24.dp

        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun shapes(): List<String> = listOf(
            "w344dp-h882dp-port", "w882dp-h344dp-land", "w673dp-h841dp-port", "w841dp-h701dp-land", "w820dp-h1180dp-port",
            "w1180dp-h820dp-land", "w411dp-h430dp-port", "w420dp-h701dp-port",
            "iw-ldrtl-w360dp-h740dp-port", "fa-ldrtl-w740dp-h360dp-land", "iw-ldrtl-w841dp-h701dp-land",
        )
    }
}
