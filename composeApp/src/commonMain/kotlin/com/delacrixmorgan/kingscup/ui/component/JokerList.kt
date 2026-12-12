package com.delacrixmorgan.kingscup.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.delacrixmorgan.kingscup.data.card.model.Card
import com.delacrixmorgan.kingscup.data.card.model.Joker
import com.delacrixmorgan.kingscup.theme.AppTheme
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.tooling.preview.Preview
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/**
 * Two columns of joker tabs at the start and end of the board.
 *
 * A column that is attached ([attachedStart], [attachedEnd]) sits flush against the screen edge with
 * one flat side. A detached column, for example when the board is narrower than the screen or ends
 * at a fold, floats inside the board and is rounded on every side instead.
 */
@Composable
fun JokerList(
    jokers: List<Card>,
    onJokerClicked: (Card) -> Unit,
    attachedStart: Boolean = true,
    attachedEnd: Boolean = true,
) {
    Box(Modifier.fillMaxWidth()) {
        Column(
            Modifier.align(Alignment.CenterStart).padding(vertical = 32.dp),
            verticalArrangement = Arrangement.spacedBy(32.dp)
        ) {
            JokerItem(Modifier.weight(1F), JokerSide.Start, attachedStart, jokers.getOrNull(0), onJokerClicked)
            JokerItem(Modifier.weight(1F), JokerSide.Start, attachedStart, jokers.getOrNull(1), onJokerClicked)
        }
        Column(
            Modifier.align(Alignment.CenterEnd).padding(vertical = 32.dp),
            verticalArrangement = Arrangement.spacedBy(32.dp)
        ) {
            JokerItem(Modifier.weight(1F), JokerSide.End, attachedEnd, jokers.getOrNull(2), onJokerClicked)
            JokerItem(Modifier.weight(1F), JokerSide.End, attachedEnd, jokers.getOrNull(3), onJokerClicked)
        }
    }
}

private enum class JokerSide { Start, End }

@Composable
private fun JokerItem(
    modifier: Modifier,
    side: JokerSide,
    attached: Boolean,
    joker: Card?,
    onJokerClicked: (Card) -> Unit,
    haptic: HapticFeedback = LocalHapticFeedback.current
) {
    val shape = when {
        !attached -> RoundedCornerShape(12.dp)
        side == JokerSide.Start -> RoundedCornerShape(topStart = 0.dp, bottomStart = 0.dp, topEnd = 12.dp, bottomEnd = 12.dp)
        else -> RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp, topEnd = 0.dp, bottomEnd = 0.dp)
    }
    // Push the flat dashed edge just past the screen edge so only the rounded side shows.
    val emptyOffset = when {
        !attached -> 0.dp
        side == JokerSide.Start -> (-2).dp
        else -> 2.dp
    }
    Box(
        modifier
            .width(52.dp)
            .then(
                if (joker != null) {
                    Modifier
                        .bounceClickEffect()
                        .background(MaterialTheme.colorScheme.secondaryContainer, shape)
                        .clip(shape)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                            onJokerClicked(joker)
                        }
                } else {
                    Modifier
                        .offset(emptyOffset)
                        .dashedBorder(MaterialTheme.colorScheme.secondaryContainer, shape)
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        if (joker != null) {
            Text(
                text = stringResource(joker.rule.emoji),
                style = MaterialTheme.typography.displaySmall,
                textAlign = TextAlign.Center
            )
        }
    }
}

@OptIn(ExperimentalUuidApi::class)
@Preview
@Composable
private fun Preview() {
    AppTheme {
        JokerList(
            jokers = listOf(
                Joker.IWillTellYouWhat,
                Joker.Toilet,
            ).map {
                Card(uuid = Uuid.random().toString(), suit = Card.SuitType.Joker, rank = Card.RankType.Joker, rule = it)
            },
            onJokerClicked = {}
        )
    }
}