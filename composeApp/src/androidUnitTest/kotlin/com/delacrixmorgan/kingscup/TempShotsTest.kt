package com.delacrixmorgan.kingscup

import android.app.Application
import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.delacrixmorgan.kingscup.data.card.model.*
import com.delacrixmorgan.kingscup.data.deck.Deck
import com.delacrixmorgan.kingscup.data.game.*
import com.delacrixmorgan.kingscup.data.preferences.model.*
import com.delacrixmorgan.kingscup.theme.AppTheme
import com.delacrixmorgan.kingscup.ui.adaptive.Fold
import com.delacrixmorgan.kingscup.ui.decks.*
import com.delacrixmorgan.kingscup.ui.settings.*
import com.delacrixmorgan.kingscup.ui.table.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.random.Random

@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = Application::class, sdk = [36])
class TempShotsTest(private val shape: String, private val w: Int, private val h: Int, private val half: Boolean) {
    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun shapes(): List<Array<Any>> = listOf(
            arrayOf<Any>("tablet", 820, 1180, false), arrayOf<Any>("tabletwide", 1180, 820, false), arrayOf<Any>("closed", 344, 882, false),
            arrayOf<Any>("half", 841, 701, true), arrayOf<Any>("inner", 673, 841, false), arrayOf<Any>("open", 841, 701, false), arrayOf<Any>("sideways", 740, 360, false),
            arrayOf<Any>("coverwide", 882, 344, false), arrayOf<Any>("split", 411, 430, false), arrayOf<Any>("splitopen", 420, 701, false), arrayOf<Any>("phone", 360, 740, false),
        ).filter { val only = System.getenv("SHOT_SHAPES"); only.isNullOrEmpty() || it[0] in only.split(",") }
    }

    @get:Rule(order = 0)
    val setup = object : ExternalResource() {
        override fun before() {
            RuntimeEnvironment.setQualifiers((System.getenv("SHOT_LANG")?.let { "$it-" } ?: "") + "w${w}dp-h${h}dp-${if (w > h) "land" else "port"}-hdpi")
            shadowOf(RuntimeEnvironment.getApplication().packageManager).addOrUpdateActivity(ActivityInfo().apply {
                packageName = RuntimeEnvironment.getApplication().packageName
                name = ComponentActivity::class.java.name
                theme = android.R.style.Theme_Material_NoActionBar_Fullscreen
            })
        }
    }

    @get:Rule(order = 1)
    val app = createAndroidComposeRule<ComponentActivity>()

    private fun game(kings: Int, pulled: Int, jokers: Int, last: GameCard? = null): Game {
        val g = Game.deal(true, Random(3))
        val ids = g.cards.indices.toList()
        val k = ids.filter { g.cards[it].isKing && g.cards[it] != last }.take(kings)
        val j = ids.filter { g.cards[it].isJoker }.take(jokers)
        val rest = ids.shuffled(Random(1)).filter { !g.cards[it].isKing && !g.cards[it].isJoker && g.cards[it] != last }.take(pulled - kings - jokers)
        return g.copy(pulled = k + j + rest + listOfNotNull(last?.let { g.cards.indexOf(it) }))
    }

    @Test
    fun shots() {
        val out = System.getenv("SHOT_DIR")
        val scale = System.getenv("SHOT_FONT")?.toFloatOrNull() ?: 1F
        val rtl = System.getenv("SHOT_RTL") == "1"
        val theme = if (System.getenv("SHOT_LIGHT") == "1") ThemePreference.Light else ThemePreference.Dark
        val fold = if (half) Fold((h / 2).dp, (h / 2).dp) else null
        val names = (System.getenv("SHOT_SCREENS")?.takeIf { it.isNotEmpty() } ?: "table,card,side,joker,over,decks,edit,settings,languages").split(",")
        val current = androidx.compose.runtime.mutableStateOf(names.first())
        app.setContent {
            CompositionLocalProvider(
                LocalDensity provides Density(LocalDensity.current.density, scale),
                LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
            ) {
                AppTheme(theme) {
                    val screen = current.value; androidx.compose.runtime.key(screen) {
                        val mid = game(2, 25, 2)
                        val queen = GameCard(Card.SuitType.Diamond, Card.RankType.Queen)
                        fun open(c: GameCard, g: Game) = TableUiState.Playing(g, Deck.Classic, OpenCard(c, Deck.Classic.ruleFor(c), g.cards.indexOf(c), false))
                        val state = when (screen) {
                            "card" -> open(queen, game(1, 14, 0, queen))
                            "rhyme" -> { val g = game(1, 14, 0); val c = g.cards.first { !it.isKing && !it.isJoker && it !in g.pulled.map { p -> g.cards[p] } }; val r = builtInRules.first { it.id.contains("hyme", true) }; TableUiState.Playing(g, Deck.Classic, OpenCard(c, r, g.cards.indexOf(c), false)) }
                            "side" -> { val g = game(1, 14, 0); val i = g.cards.indices.first { it !in g.pulled && it in 18..23 && !g.cards[it].isJoker }; open(g.cards[i], g.copy(pulled = g.pulled + i)) }
                            "joker" -> { val g = game(1, 14, 1); open(g.cards[g.pulled[1]], g) }
                            "over" -> TableUiState.Playing(game(4, 34, 2), Deck.Classic)
                            "table4" -> TableUiState.Playing(game(3, 33, 4), Deck.Classic)
                            else -> TableUiState.Playing(mid, Deck.Classic)
                        }
                        Box {
                            TableScreen(state, {}, {}, {}, {}, { _, _ -> }, {}, {}, {}, fold = fold)
                            val sheet = when (screen) {
                                "decks", "decks2", "apply", "ask", "own" -> DecksSheet.DeckList()
                                "edit" -> DecksSheet.EditCard(GameCard(Card.SuitType.Spade, Card.RankType.Nine), false)
                                "settings" -> DecksSheet.Settings
                                "languages" -> DecksSheet.Languages
                                else -> null
                            }
                            DecksScreen(DecksUiState(sheet, decks = if (screen == "own") Deck.builtIn + Deck("mine", "My rules") else Deck.builtIn, selectedDeck = when (screen) { "apply" -> Deck.RingOfFire; "own" -> Deck("mine", "My rules"); else -> Deck.Classic }, deckInPlayId = if (screen == "own") "mine" else Deck.Classic.id, hasChanges = screen == "apply" || screen == "ask", isAskingAboutChanges = screen == "ask"), {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {},
                                settings = { Settings(SettingsUiState(theme, true), LocalePreference.English, false, it, {}, {}, {}, {}, {}, {}, {}, {}, {}) },
                                languages = { Languages(LocalePreference.English, it, {}, {}, {}, {}) },
                                fold = fold)
                        }
                    }
                }
            }
        }
        app.mainClock.autoAdvance = false
        names.forEach { name ->
            app.runOnUiThread { current.value = name; androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications() }
            repeat(4) { app.mainClock.advanceTimeBy(700); Thread.sleep(60) }
            if (out != null) {
                val bitmap = (if (name == "ask") app.onNode(isDialog()) else app.onRoot()).captureToImage().asAndroidBitmap()
                File(out, "$shape-$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 90, it) }
            }
        }
    }
}
