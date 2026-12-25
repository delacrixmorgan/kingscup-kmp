package com.delacrixmorgan.kingscup.ui.styleguide

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.delacrixmorgan.kingscup.data.card.model.Card
import com.delacrixmorgan.kingscup.data.card.model.Joker
import com.delacrixmorgan.kingscup.data.game.GameCard
import com.delacrixmorgan.kingscup.theme.color.loudColors
import com.delacrixmorgan.kingscup.theme.loudType
import com.delacrixmorgan.kingscup.ui.component.loud.CardFacing
import com.delacrixmorgan.kingscup.ui.component.loud.LoudCard
import com.delacrixmorgan.kingscup.ui.component.loud.cardBackBackground
import com.delacrixmorgan.kingscup.ui.component.loud.gameOverText
import com.delacrixmorgan.kingscup.ui.component.loud.text

/** The cards from docs/redesign/pictures, with the same number of cards and Kings pulled. */
internal enum class SampleCard(
    val title: String,
    val card: GameCard,
    val kingsPulled: Int = 1,
    val isLastKing: Boolean = false,
) {
    Spade("Spade", GameCard(Card.SuitType.Spade, Card.RankType.Four)),
    Heart("Heart", GameCard(Card.SuitType.Heart, Card.RankType.Nine)),
    Club("Club", GameCard(Card.SuitType.Club, Card.RankType.Six)),
    Diamond("Diamond", GameCard(Card.SuitType.Diamond, Card.RankType.Ten)),
    King("King", GameCard(Card.SuitType.Heart, Card.RankType.King), kingsPulled = 2),
    JokerCard("Joker", GameCard(Card.SuitType.Joker, Card.RankType.Joker, jokerId = Joker.TRexArms.id)),
    RedQuestionMark("Red question mark", GameCard(Card.SuitType.Diamond, Card.RankType.Queen)),
    LongText("Long text", GameCard(Card.SuitType.Joker, Card.RankType.Joker, jokerId = Joker.Viking.id)),
    LastKing("Last King", GameCard(Card.SuitType.Heart, Card.RankType.King), kingsPulled = 4, isLastKing = true),
}

private const val DECK_SIZE = 56
private val samplePulled = List(17) { (5 + 17 * it) % DECK_SIZE }

@Composable
internal fun FacingChips(facing: CardFacing, onSelect: (CardFacing) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        CardFacing.entries.forEach {
            FilterChip(selected = facing == it, onClick = { onSelect(it) }, label = { Text(it.name) })
        }
    }
}

@Composable
internal fun SampleCardTile(sample: SampleCard, facing: CardFacing, onOpen: () -> Unit) {
    Titled(sample.title) {
        PhoneSized(Modifier.clickable(onClickLabel = "Open full screen", onClick = onOpen)) { SampleLoudCard(sample, facing, onClose = {}) }
    }
}

@Composable
internal fun CardBackTile() {
    Titled("Back") {
        PhoneSized {
            Box(Modifier.fillMaxSize().clip(RoundedCornerShape(44.dp)).cardBackBackground(MaterialTheme.loudColors.cardBack))
        }
    }
}

@Composable
internal fun SampleCardDialog(sample: SampleCard, facing: CardFacing, onClose: () -> Unit) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        SampleLoudCard(sample, facing, onClose, Modifier.fillMaxSize().clickable(onClickLabel = "Close", onClick = onClose))
    }
}

@Composable
private fun SampleLoudCard(sample: SampleCard, facing: CardFacing, onClose: () -> Unit, modifier: Modifier = Modifier) {
    val rule = sample.card.classicRule
    LoudCard(
        card = sample.card,
        rule = if (sample.isLastKing) rule.gameOverText() else rule.text(),
        deckSize = DECK_SIZE,
        pulled = samplePulled,
        kingsPulled = sample.kingsPulled,
        modifier = modifier,
        facing = facing,
        isLastKing = sample.isLastKing,
        onClose = onClose,
        onEdit = if (sample.isLastKing) null else ({}),
    )
}

@Composable
private fun Titled(title: String, content: @Composable () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        content()
        Text(title, color = MaterialTheme.loudColors.onTable, style = loudType.small)
    }
}

/** Lays out its content on the 360 × 740 screen of the pictures, then shows it smaller. */
@Composable
private fun PhoneSized(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    BoxWithConstraints(modifier.fillMaxWidth().aspectRatio(360F / 740F)) {
        val density = LocalDensity.current
        val scale = maxWidth / 360.dp
        CompositionLocalProvider(LocalDensity provides Density(density.density * scale, density.fontScale)) {
            Box(Modifier.size(360.dp, 740.dp)) { content() }
        }
    }
}
