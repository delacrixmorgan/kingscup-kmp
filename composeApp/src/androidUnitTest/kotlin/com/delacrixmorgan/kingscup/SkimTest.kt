package com.delacrixmorgan.kingscup

import android.app.Application
import android.content.pm.ActivityInfo
import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import com.delacrixmorgan.kingscup.data.deck.Deck
import com.delacrixmorgan.kingscup.data.game.Game
import com.delacrixmorgan.kingscup.theme.AppTheme
import com.delacrixmorgan.kingscup.ui.table.TableLayout
import com.delacrixmorgan.kingscup.ui.table.TableScreen
import com.delacrixmorgan.kingscup.ui.table.TableUiState
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.random.Random
import kotlin.test.assertEquals

/** After a long press on the table, the card under the finger lifts up, and letting go pulls it. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = Application::class, sdk = [36], qualifiers = "w360dp-h740dp-mdpi") // One pixel is one dp
class SkimTest {
    @get:Rule(order = 0)
    val activity = object : ExternalResource() {
        override fun before() {
            val context = RuntimeEnvironment.getApplication()
            shadowOf(context.packageManager).addOrUpdateActivity(ActivityInfo().apply {
                packageName = context.packageName
                name = ComponentActivity::class.java.name
                theme = android.R.style.Theme_Material_NoActionBar_Fullscreen
            })
        }
    }

    @get:Rule(order = 1)
    val app = createAndroidComposeRule<ComponentActivity>()

    private val pulled = mutableListOf<Int>()
    private lateinit var layout: TableLayout

    @Before
    fun showTable() {
        app.setContent {
            AppTheme {
                TableScreen(
                    uiState = TableUiState.Playing(Game.deal(jokers = true, Random(1)), Deck.Classic),
                    onPull = { pulled += it },
                    onPullRandom = {},
                    onPutAway = {},
                    onUndo = {},
                    onReadJokerAgain = { _, _ -> },
                    onStartNewGame = {},
                    onOpenDecks = {},
                    onEditCard = {},
                    fold = null,
                )
            }
        }
        app.waitForIdle()
        val root = app.onRoot().fetchSemanticsNode().size
        layout = TableLayout.of(DpRect(0.dp, 0.dp, root.width.dp, root.height.dp), 56)
    }

    private fun touch(block: TouchInjectionScope.() -> Unit) {
        app.onRoot().performTouchInput(block)
        app.waitForIdle()
    }

    private fun centerOf(card: Int) = layout.slots[card].center.let { Offset(it.x.value, it.y.value) }
    private val middle get() = Offset(layout.center.x.value, layout.center.y.value)

    /** Cards at the bottom lift upwards, so there the colour just above a card changes. */
    private fun liftedCards(): List<Int> {
        val picture = app.onRoot().captureToImage().asAndroidBitmap()
        fun colorAbove(card: Int): Int {
            val top = centerOf(card).y - layout.cardSize.height.value / 2
            return picture.getPixel(centerOf(card).x.toInt(), (top - 5).toInt())
        }
        val colors = BOTTOM_CARDS.associateWith(::colorAbove)
        val table = colors.values.groupingBy { it }.eachCount().maxBy { it.value }.key
        return colors.filterValues { it != table }.keys.toList()
    }

    @Test
    fun theCardUnderTheFingerLiftsAndLettingGoPullsIt() {
        assertEquals(emptyList(), liftedCards())
        touch {
            down(centerOf(FIRST))
            advanceEventTime(LONG_PRESS)
            move()
        }
        assertEquals(listOf(FIRST), liftedCards())

        (FIRST + 1..FIRST + 3).forEach { card ->
            touch { moveTo(centerOf(card)) }
            assertEquals(listOf(card), liftedCards())
        }
        assertEquals(emptyList(), pulled)

        touch { up() }
        assertEquals(listOf(FIRST + 3), pulled)
        assertEquals(emptyList(), liftedCards())
    }

    @Test
    fun lettingGoInTheMiddlePullsNone() {
        touch {
            down(centerOf(FIRST))
            advanceEventTime(LONG_PRESS)
            moveTo(centerOf(FIRST + 1))
            moveTo(middle)
        }
        assertEquals(emptyList(), liftedCards())
        touch { up() }
        assertEquals(emptyList(), pulled)
    }

    @Test
    fun aTouchThatTheSystemTakesOverPullsNone() {
        touch {
            down(centerOf(FIRST))
            advanceEventTime(LONG_PRESS)
            moveTo(centerOf(FIRST + 1))
            cancel()
        }
        assertEquals(emptyList(), pulled)
        assertEquals(emptyList(), liftedCards())
    }

    @Test
    fun aTapAndALongPressPullTheirCardOnce() {
        touch {
            down(centerOf(FIRST))
            up()
        }
        assertEquals(listOf(FIRST), pulled)
        touch {
            down(centerOf(FIRST + 2))
            advanceEventTime(LONG_PRESS)
            up()
        }
        assertEquals(listOf(FIRST, FIRST + 2), pulled)
    }

    private companion object {
        const val LONG_PRESS = 1_000L

        /** All in the straight part at the bottom, from right to left. */
        val BOTTOM_CARDS = 29..33
        const val FIRST = 29
    }
}
