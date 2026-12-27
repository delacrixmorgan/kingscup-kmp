package com.delacrixmorgan.kingscup

import android.app.Application
import android.content.pm.ActivityInfo
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.delacrixmorgan.kingscup.data.deck.Deck
import com.delacrixmorgan.kingscup.data.game.Game
import com.delacrixmorgan.kingscup.theme.AppTheme
import com.delacrixmorgan.kingscup.ui.table.OpenCard
import com.delacrixmorgan.kingscup.ui.table.TableScreen
import com.delacrixmorgan.kingscup.ui.table.TableUiState
import kingscup.composeapp.generated.resources.Res
import kingscup.composeapp.generated.resources.table_card
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.getString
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

/** Android can measure a window before it has a size, and make it tiny later. The table then has to wait for its space. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE) // The real paths, which don't accept every number
@Config(application = Application::class, sdk = [36], qualifiers = "w360dp-h740dp-mdpi")
class NoSpaceTest {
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

    private val phone = DpSize(360.dp, 740.dp)
    private val pulled = mutableListOf<Int>()
    private var size by mutableStateOf(DpSize.Zero)

    private fun show(state: TableUiState.Playing) {
        app.setContent {
            AppTheme {
                Box(Modifier.requiredSize(size)) {
                    TableScreen(
                        uiState = state,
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
        }
    }

    private fun resizeTo(newSize: DpSize) {
        app.runOnUiThread { size = newSize }
        app.waitForIdle()
        if (newSize.width > 0.dp && newSize.height > 0.dp) app.onRoot().captureToImage() // Draws it as well
    }

    /** Starts without any space, then tries a phone in split screen and ever smaller windows, down to nothing again. */
    private fun resizeAround(state: TableUiState.Playing) {
        show(state)
        app.waitForIdle()
        resizeTo(phone)
        listOf(360 to 350, 220 to 220, 40 to 40, 12 to 12, 1 to 1, 0 to 740, 360 to 0, 0 to 0).forEach { (width, height) ->
            resizeTo(DpSize(width.dp, height.dp))
        }
        resizeTo(phone)
    }

    @Test
    fun theTableWaitsForItsSpace() {
        resizeAround(TableUiState.Playing(Game.deal(jokers = true, Random(1)), Deck.Classic))
        app.onNodeWithContentDescription(runBlocking { getString(Res.string.table_card, "21") }).performClick()
        app.waitForIdle()
        assertEquals(listOf(20), pulled)
    }

    @Test
    fun anOpenCardWaitsForItsSpace() {
        val game = Game.deal(jokers = true, Random(1))
        val position = game.cards.indices.first { !game.cards[it].isKing && !game.cards[it].isJoker }
        val card = game.cards[position]
        val openCard = OpenCard(card, Deck.Classic.ruleFor(card), position, false)
        resizeAround(TableUiState.Playing(game.copy(pulled = listOf(position)), Deck.Classic, openCard))
    }

    @Test
    fun theEndingWaitsForItsSpace() {
        val game = Game.deal(jokers = true, Random(1))
        resizeAround(TableUiState.Playing(game.copy(pulled = game.cards.indices.filter { game.cards[it].isKing }), Deck.Classic))
    }
}
