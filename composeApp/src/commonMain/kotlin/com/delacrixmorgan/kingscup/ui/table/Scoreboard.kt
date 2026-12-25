package com.delacrixmorgan.kingscup.ui.table

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.size
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.width
import com.delacrixmorgan.kingscup.data.deck.Deck
import com.delacrixmorgan.kingscup.data.game.Game
import com.delacrixmorgan.kingscup.data.game.GameCard
import com.delacrixmorgan.kingscup.theme.color.loudColors
import com.delacrixmorgan.kingscup.theme.loudType
import com.delacrixmorgan.kingscup.ui.component.loud.OneLineText
import com.delacrixmorgan.kingscup.ui.component.loud.drawCrown
import com.delacrixmorgan.kingscup.ui.component.loud.spokenKings
import com.delacrixmorgan.kingscup.ui.decks.displayName
import kingscup.composeapp.generated.resources.Res
import kingscup.composeapp.generated.resources.table_cardsLeft
import org.jetbrains.compose.resources.stringResource

/** The standing half of a half-open phone during a game. Everyone sees it the same way up, so it says everything once. */
@Composable
internal fun Scoreboard(
    bounds: DpRect,
    game: Game,
    deck: Deck,
    isSweeping: Boolean,
    onReadJokerAgain: (GameCard) -> Unit,
) {
    val color = MaterialTheme.loudColors.onTable
    StandingHalf(bounds) {
        Row(
            Modifier.fillMaxSize().fadedOut(isSweeping),
            horizontalArrangement = Arrangement.spacedBy(120.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CardsLeft(
                cardsLeft = game.cardsLeft,
                color = color,
                size = 250.dp,
                wordStyle = loudType.settingsRow.copy(fontSize = 30.sp),
                wordOffset = DpOffset(6.dp, 8.dp),
                wordWidth = 100.dp,
            )
            Column(Modifier.widthIn(max = 330.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Crowns(game.kingsPulled, Modifier.padding(bottom = 12.dp))
                OneLineText(
                    text = stringResource(game.taunt),
                    style = loudType.taunt.copy(fontSize = 46.sp),
                    color = color,
                    modifier = Modifier.heightIn(max = 60.dp),
                )
                OneLineText(
                    text = deck.displayName(),
                    style = loudType.settingsRow.copy(fontSize = 20.sp),
                    color = color.copy(alpha = 0.85F),
                    modifier = Modifier.heightIn(max = 32.dp),
                )
                Jokers(game, deck, JokerSize.Scoreboard, onReadJokerAgain, Modifier.padding(top = 8.dp))
            }
        }
    }
}

/** The standing half once the game is over. The button for another one is on the flat half. */
@Composable
internal fun EndingScoreboard(bounds: DpRect, cardsLeft: Int, modifier: Modifier = Modifier) {
    val color = MaterialTheme.loudColors.onTable
    StandingHalf(bounds) {
        Column(modifier.fillMaxSize(), Arrangement.spacedBy(14.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
            GameOverTitle(size = 112.dp, space = DpSize(560.dp, 210.dp))
            OneLineText(
                text = stringResource(Res.string.table_cardsLeft, cardsLeft.toString()),
                style = loudType.settingsRow.copy(fontSize = 26.sp),
                color = color,
                modifier = Modifier.widthIn(max = 560.dp).heightIn(max = 40.dp),
            )
        }
    }
}

@Composable
private fun StandingHalf(bounds: DpRect, content: @Composable () -> Unit) {
    val scale = minOf(bounds.width / DesignSize.width, bounds.height / DesignSize.height, MAX_SCALE)
    ScaledInside(bounds, scale, bounds.size / scale, content)
}

/** The crowns stand in a row here, instead of around the table. */
@Composable
private fun Crowns(kingsPulled: Int, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.loudColors
    val description = spokenKings(kingsPulled)
    Row(modifier.semantics { contentDescription = description }, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        repeat(Game.KINGS) { index ->
            val isPulled = index < kingsPulled
            Canvas(Modifier.size(44.dp, 38.dp)) {
                drawCrown(
                    center = center,
                    width = size.width,
                    degrees = 0F,
                    fill = if (isPulled) colors.crown else null,
                    outline = if (isPulled) colors.crown else colors.emptyCrown,
                )
            }
        }
    }
}

/** The smallest space it is made for. */
private val DesignSize = DpSize(800.dp, 340.dp)
private const val MAX_SCALE = 1.7F
