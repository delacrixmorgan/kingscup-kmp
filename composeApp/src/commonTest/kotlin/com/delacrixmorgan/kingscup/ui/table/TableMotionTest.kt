package com.delacrixmorgan.kingscup.ui.table

import androidx.compose.runtime.BroadcastFrameClock
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.delacrixmorgan.kingscup.data.deck.Deck
import com.delacrixmorgan.kingscup.data.game.Game
import com.delacrixmorgan.kingscup.ui.component.loud.ConfettiShow
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.math.abs
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotSame
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class TableMotionTest {
    private val geometry = DpSize(360.dp, 740.dp).let { screen ->
        TableGeometry(screen, 44.dp, TableLayout.of(DpRect(0.dp, 40.dp, screen.width, screen.height), 56))
    }
    private val motion = TableMotion()
    private var game = Game.deal(jokers = true, Random(1))

    /** Changes the game and shows it, as the screen does. */
    private fun play(change: (Game) -> Game) {
        game = change(game)
        motion.show(playing(game))
    }

    private fun playing(game: Game) = TableUiState.Playing(
        game = game,
        deck = Deck.Classic,
        openCard = game.openCard?.let { OpenCard(it, it.classicRule, position = game.pulled.last(), isLastKing = game.isOver) },
    )

    /** Moves the cards for this long, as the frames of the screen would. */
    private fun TestScope.fly(millis: Int) {
        val clock = BroadcastFrameClock()
        val moves = motion.flying.map { card ->
            val move = card.move
            backgroundScope.launch(clock + UnconfinedTestDispatcher(testScheduler)) {
                move.run()
                motion.onArrived(card, move)
            }
        }
        for (frame in 0..millis step 10) clock.sendFrame(frame * 1_000_000L)
        moves.forEach { it.cancel() }
    }

    private fun assertDidNotJump(before: CardPlacement, after: CardPlacement) {
        assertTrue(abs((before.center.x - after.center.x).value) < 0.5F && abs((before.center.y - after.center.y).value) < 0.5F, "$before → $after")
        assertEquals(before.scaleX, after.scaleX, absoluteTolerance = 0.005F)
        assertEquals(before.degrees, after.degrees, absoluteTolerance = 0.5F)
    }

    @Test
    fun newDeckIsDealtAndAStartedGameIsNot() {
        play { it }
        assertEquals(1, motion.deals)
        assertTrue(motion.flying.isEmpty())

        val resumed = TableMotion().apply { show(playing(game.pull(3).putAway())) }
        assertEquals(0, resumed.deals)
        assertEquals(setOf(3), resumed.gaps)
    }

    @Test
    fun cardThatWasStillOpenIsThereRightAway() {
        play { it.pull(3) }
        val card = motion.flying.single()
        assertFalse(card.move.isMoving)
        assertEquals(1F, card.placement(geometry).scaleX)
        assertEquals(0F, card.turn)
    }

    @Test
    fun cardOpensFromItsPlaceAndFillsTheScreen() = runTest {
        play { it }
        play { it.pull(3) }
        val card = motion.flying.single()
        val slot = geometry.layout.slots[3]
        assertEquals(slot.center, card.placement(geometry).center)
        assertEquals(geometry.layout.cardSize.width / 360.dp, card.placement(geometry).scaleX, absoluteTolerance = 0.001F)
        assertEquals(1F, card.turn)
        assertEquals(setOf(3), motion.gaps)

        fly(600)
        assertEquals(CardPlacement(geometry.screen.let { DpOffset(it.width / 2, it.height / 2) }, 0F, 1F, 1F, 44.dp), card.placement(geometry))
        assertEquals(0F, card.turn)
        assertSame(card, motion.flying.single(), "It stays until someone puts it away")
    }

    @Test
    fun cardIsPutAwayInTheCup() = runTest {
        play { it }
        play { it.pull(3) }
        fly(600)
        play { it.putAway() }
        fly(300)
        assertEquals(0, motion.drops)
        fly(400)
        assertEquals(1, motion.drops)
        assertTrue(motion.flying.isEmpty())
        assertEquals(setOf(3), motion.gaps)
    }

    @Test
    fun undoneCardLandsInItsOwnGap() = runTest {
        play { it }
        play { it.pull(3) }
        fly(600)
        play { it.undo() }
        assertEquals(setOf(3), motion.gaps, "The gap stays open until the card is there")
        fly(450)
        assertTrue(motion.flying.isEmpty())
        assertTrue(motion.gaps.isEmpty())
        assertEquals(0, motion.drops)
    }

    @Test
    fun undoOnTheTableBringsTheCardBackOutOfTheCup() = runTest {
        play { it }
        play { it.pull(3).putAway() }
        play { it.undo() }
        val card = motion.flying.single()
        assertEquals(geometry.layout.center, card.placement(geometry).center)
        assertEquals(1F, card.turn)
        fly(400)
        assertTrue(motion.gaps.isEmpty())
    }

    @Test
    fun quickTapsNeverMakeACardJump() = runTest {
        play { it }
        val changes = listOf<(Game) -> Game>({ it.pull(3) }, { it.putAway() }, { it.undo() }, { it.pull(3) }, { it.undo() }, { it.pull(3) }, { it.putAway() })
        play(changes.first())
        val card = motion.flying.single()
        changes.drop(1).forEach { change ->
            fly(120)
            val before = card.placement(geometry)
            val turn = card.turn
            play(change)
            assertSame(card, motion.flying.single())
            assertTrue(card.move.isMoving)
            assertDidNotJump(before, card.placement(geometry))
            assertEquals(turn, card.turn, absoluteTolerance = 0.01F)
        }
        fly(700)
        assertTrue(motion.flying.isEmpty())
    }

    @Test
    fun nextCardOpensOverTheOneThatIsStillLeaving() = runTest {
        play { it }
        play { it.pull(3) }
        fly(600)
        play { it.putAway() }
        val leaving = motion.flying.single()
        fly(100)
        play { it.pull(9) }

        assertEquals(2, motion.flying.size)
        assertSame(leaving, motion.flying.first())
        assertNotSame(leaving, motion.flying.last())
        fly(700)
        assertEquals(9, motion.flying.single().position)
    }

    @Test
    fun turningTheScreenKeepsTheCardOpen() = runTest {
        play { it }
        play { it.pull(3) }
        fly(600)
        val sideways = DpSize(740.dp, 360.dp)
        val turned = TableGeometry(sideways, 44.dp, TableLayout.of(DpRect(40.dp, 0.dp, sideways.width, sideways.height), 56))
        assertEquals(370.dp, motion.flying.single().placement(turned).center.x)
    }

    @Test
    fun newGameClearsTheTable() {
        play { it }
        play { it.pull(3) }
        play { Game.deal(jokers = false, Random(2)) }
        assertTrue(motion.flying.isEmpty())
        assertTrue(motion.gaps.isEmpty())
        assertEquals(2, motion.deals)
    }

    private fun Game.pullKing(): Game = pull(cards.indices.first { cards[it].isKing && !isPulled(it) })

    /** Up to the point where the last King is open. */
    private fun TestScope.playToTheLastKing() {
        play { it }
        play { it.pullKing().putAway().pullKing().putAway().pullKing().putAway() }
        play { it.pullKing() }
        fly(600)
    }

    @Test
    fun lastKingBringsConfettiAndThenTheTableIsSweptIntoTheEnding() = runTest {
        playToTheLastKing()
        assertEquals(ConfettiShow.LastKing, motion.confetti)

        play { it.putAway() }
        assertNull(motion.confetti)
        assertEquals(TableStage.Playing, motion.stage, "The King goes into the cup first")
        val drops = motion.drops
        fly(400)
        assertEquals(TableStage.Sweeping, motion.stage)
        assertEquals(drops, motion.drops, "The cup swells instead")

        motion.onSwept()
        assertEquals(TableStage.Over, motion.stage)
        assertEquals(ConfettiShow.GameOver, motion.confetti)
        motion.onConfettiLanded()
        assertNull(motion.confetti)
        assertEquals(TableStage.Over, motion.stage)
    }

    @Test
    fun lastKingThatWasNeverSeenStillEndsTheGame() = runTest {
        play { it }
        play { it.pullKing().putAway().pullKing().putAway().pullKing().putAway() }
        play { it.pullKing().putAway() }
        assertEquals(TableStage.Sweeping, motion.stage)
    }

    @Test
    fun undoOfTheOpenLastKingStopsTheConfettiAndGoesOn() = runTest {
        playToTheLastKing()
        play { it.undo() }
        assertNull(motion.confetti)
        fly(450)
        assertEquals(TableStage.Playing, motion.stage)
        assertEquals(3, motion.gaps.size)
    }

    @Test
    fun undoWhileTheLastKingIsOnItsWayToTheCupStopsTheEnding() = runTest {
        playToTheLastKing()
        play { it.putAway() }
        fly(150)
        play { it.undo() }
        fly(450)
        assertEquals(TableStage.Playing, motion.stage)
        assertTrue(motion.flying.isEmpty())
        assertEquals(3, motion.gaps.size)
    }

    @Test
    fun undoFromTheEndingDealsTheCardsBackOut() = runTest {
        playToTheLastKing()
        play { it.putAway() }
        fly(400)
        motion.onSwept()
        val deals = motion.deals

        play { it.undo() }
        assertEquals(TableStage.Playing, motion.stage)
        assertNull(motion.confetti)
        assertEquals(deals + 1, motion.deals)
        assertTrue(motion.flying.isEmpty(), "The King comes back with the others")
        assertEquals(3, motion.gaps.size)

        play { it.pullKing() }
        fly(600)
        assertEquals(ConfettiShow.LastKing, motion.confetti)
        play { it.putAway() }
        fly(400)
        assertEquals(TableStage.Sweeping, motion.stage)
    }

    @Test
    fun endedGameOpensOnTheEndingWithoutConfetti() = runTest {
        playToTheLastKing()
        val reopenedOnTheCard = TableMotion().apply { show(playing(game)) }
        assertEquals(TableStage.Playing, reopenedOnTheCard.stage)
        assertNull(reopenedOnTheCard.confetti)

        val reopened = TableMotion().apply { show(playing(game.putAway())) }
        assertEquals(TableStage.Over, reopened.stage)
        assertNull(reopened.confetti)
        assertTrue(reopened.flying.isEmpty())
    }

    @Test
    fun newGameAfterTheEndingIsDealt() = runTest {
        playToTheLastKing()
        play { it.putAway() }
        fly(400)
        motion.onSwept()
        val deals = motion.deals
        play { Game.deal(jokers = true, Random(2)) }
        assertEquals(TableStage.Playing, motion.stage)
        assertNull(motion.confetti)
        assertEquals(deals + 1, motion.deals)
        assertTrue(motion.gaps.isEmpty())
    }

    @Test
    fun withReducedMotionACardFadesWhereItIsRead() = runTest {
        motion.isReduced = true
        play { it }
        play { it.pull(3) }
        val card = motion.flying.single()
        assertEquals(1F, card.placement(geometry).scaleX, "It is as large as the screen from the start")
        assertEquals(0F, card.turn)
        assertEquals(0F, card.alpha)
        assertFalse(card.isReadable, "A double tap doesn't put it away")
        fly(200)
        assertEquals(1F, card.alpha)
        assertTrue(card.isReadable)

        play { it.putAway() }
        fly(70)
        assertEquals(1F, card.placement(geometry).scaleX, "It doesn't fly to the cup")
        assertTrue(card.alpha in 0.3F..0.7F, "${card.alpha}")
        fly(200)
        assertTrue(motion.flying.isEmpty())
        assertEquals(setOf(3), motion.gaps)
    }

    @Test
    fun withReducedMotionACardThatIsFadingOutCanComeBack() = runTest {
        motion.isReduced = true
        play { it }
        play { it.pull(3) }
        fly(200)
        play { it.undo() }
        fly(70)
        val alpha = motion.flying.single().alpha
        play { it.pull(3) }
        assertEquals(alpha, motion.flying.single().alpha, absoluteTolerance = 0.01F)
        fly(200)
        assertEquals(1F, motion.flying.single().alpha)
    }

    @Test
    fun withReducedMotionUndoOnTheTableIsThereAtOnce() {
        motion.isReduced = true
        play { it }
        play { it.pull(3).putAway() }
        play { it.undo() }
        assertTrue(motion.flying.isEmpty())
        assertTrue(motion.gaps.isEmpty())
    }

    @Test
    fun withReducedMotionTheGameEndsWithoutConfetti() = runTest {
        motion.isReduced = true
        playToTheLastKing()
        assertNull(motion.confetti)
        play { it.putAway() }
        fly(200)
        assertEquals(TableStage.Sweeping, motion.stage)
        motion.onSwept()
        assertEquals(TableStage.Over, motion.stage)
        assertNull(motion.confetti)
        assertFalse(motion.isEndingNew)
    }
}
