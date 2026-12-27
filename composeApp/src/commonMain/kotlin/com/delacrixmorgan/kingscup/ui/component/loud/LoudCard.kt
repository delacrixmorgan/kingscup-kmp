package com.delacrixmorgan.kingscup.ui.component.loud

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.delacrixmorgan.kingscup.data.card.model.Card
import com.delacrixmorgan.kingscup.data.game.Game
import com.delacrixmorgan.kingscup.data.game.GameCard
import com.delacrixmorgan.kingscup.theme.color.CardColors
import com.delacrixmorgan.kingscup.theme.color.LoudColors
import com.delacrixmorgan.kingscup.theme.color.loudColors
import com.delacrixmorgan.kingscup.theme.loudType
import com.delacrixmorgan.kingscup.ui.adaptive.Fold
import com.delacrixmorgan.kingscup.ui.component.AnimatedEmoji
import kingscup.composeapp.generated.resources.Res
import kingscup.composeapp.generated.resources.card_buttonEdit
import kingscup.composeapp.generated.resources.deck_buttonClose
import kingscup.composeapp.generated.resources.ic_close
import kingscup.composeapp.generated.resources.ic_edit
import kingscup.composeapp.generated.resources.table_cardsLeft
import org.jetbrains.compose.resources.stringResource
import kotlin.math.max

/**
 * A pulled card, as large as the screen. It says the same thing twice, for whoever pulled it and for the person
 * opposite.
 *
 * @param pulled Positions of the pulled cards, this one included. The edge has a dash for every card still on the table.
 * @param kingsPulled Filled crowns, this card included.
 * @param isLastKing Shows the full cup in the middle, instead of the emoji.
 * @param cornerRadius Of the screen, so the dashes follow its corners.
 * @param insets The parts of the screen with a camera, which the buttons stay clear of.
 * @param fold On a half-open phone, the number goes above it and the rule below. Everyone sees those the same way up, so
 * they are there once, and [facing] makes no difference.
 * @param onClose Puts the card away. It stays pulled, because only the table has undo. Null when there is nothing to close.
 * @param onEdit Null when the rule can't be changed.
 */
@Composable
fun LoudCard(
    card: GameCard,
    rule: RuleText,
    deckSize: Int,
    pulled: Collection<Int>,
    kingsPulled: Int,
    modifier: Modifier = Modifier,
    facing: CardFacing = CardFacing.Bottom,
    isLastKing: Boolean = false,
    cornerRadius: Dp = 44.dp,
    insets: ScreenInsets = ScreenInsets.None,
    fold: Fold? = null,
    onClose: (() -> Unit)? = null,
    onEdit: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.loudColors.forCard(card)
    BoxWithConstraints(
        modifier
            .clip(RoundedCornerShape(cornerRadius))
            .loudBackground(colors.tones, fold)
    ) {
        val screen = DpSize(maxWidth, maxHeight)
        val layout = remember(screen, facing) { LoudCardLayout.of(screen, facing) }

        CardEdge(colors, deckSize, pulled, kingsPulled, layout.edgeScale, cornerRadius)
        if (fold == null) {
            CardFace(layout, facing) {
                CardHalves(card, rule, colors, layout)
                val emojiSize = when {
                    isLastKing -> if (layout.isWide) 136.dp else 164.dp
                    else -> if (layout.isWide) 104.dp else 130.dp
                }
                CardEmoji(card, rule.emoji, emojiSize, isLastKing, Modifier.align(Alignment.Center))
                CardButtons(colors, layout, facing, insets, onClose, onEdit)
            }
        } else {
            HalfOpenCardFace(card, rule, colors, isLastKing, screen, insets, fold, onClose, onEdit)
        }
        SpokenEdge(cardsLeft = deckSize - pulled.size, kingsPulled)
    }
}

internal fun LoudColors.forCard(card: GameCard): CardColors = when {
    card.isKing -> king
    else -> when (card.suit) {
        Card.SuitType.Spade -> spade
        Card.SuitType.Heart -> heart
        Card.SuitType.Club -> club
        Card.SuitType.Diamond -> diamond
        Card.SuitType.Joker -> joker
    }
}

/** Everything inside uses the sizes of the design. The density does the scaling, so text stays sharp. */
@Composable
private fun BoxScope.CardFace(layout: LoudCardLayout, facing: CardFacing, content: @Composable BoxScope.() -> Unit) {
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density * layout.scale, density.fontScale)) {
        Box(
            Modifier.align(Alignment.Center).requiredSize(layout.size).rotate(facing.degrees),
            content = content,
        )
    }
}

@Composable
private fun BoxScope.CardHalves(card: GameCard, rule: RuleText, colors: CardColors, layout: LoudCardLayout) {
    val type = loudType
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val numberSize = if (layout.isWide) 112.dp else 104.dp
    val sideMargin = if (layout.isWide) 84.dp else 34.dp

    val fitted = remember(rule, type.ruleName, type.ruleText, layout, density, measurer) {
        with(density) {
            val rankWidth = when {
                !layout.isWide -> 0
                card.isJoker -> (numberSize * STAR_WIDTH + WideGap).roundToPx()
                else -> measurer.measure(
                    text = loudNumberText(card.rank.toString(), type.cardNumber),
                    style = type.cardNumber.loudNumber(numberSize, density),
                ).size.width + (SuitGap + numberSize * SUIT_HEIGHT + WideGap).roundToPx()
            }
            val textHeight = when {
                layout.isWide -> WideTextHeight
                else -> layout.size.height / 2 - TallBottomMargin - TallEmojiClearance - TallGap -
                    numberSize * (LoudNumberDefaults.LINE_HEIGHT + if (card.isJoker) STAR_RISE else 0F)
            }
            measurer.fitRule(
                rule = rule,
                labelStyle = type.ruleName,
                descriptionStyle = type.ruleText,
                maxWidth = (layout.size.width - sideMargin * 2).roundToPx() - rankWidth,
                maxHeight = (textHeight - TextGap).roundToPx(),
            )
        }
    }

    val half: @Composable (Modifier) -> Unit = { modifier ->
        if (layout.isWide) {
            // In the middle of its half, but never so low that it touches the dashes
            val bottom = maxOf(32.dp, (layout.size.height / 2 - 144.dp) / 2)
            Row(
                modifier.padding(horizontal = sideMargin).padding(bottom = bottom).height(92.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(WideGap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CardRank(card, colors.content, type.cardNumber, numberSize)
                CardText(fitted, colors.content, Modifier.wrapContentHeight(unbounded = true))
            }
        } else {
            Column(
                modifier.padding(horizontal = sideMargin).padding(bottom = TallBottomMargin).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(TallGap),
            ) {
                CardRank(card, colors.content, type.cardNumber, numberSize)
                CardText(fitted, colors.content)
            }
        }
    }
    // The person opposite reads the same card, so a screen reader only needs one of them.
    Box(Modifier.fillMaxSize().rotate(180F).clearAndSetSemantics {}) { half(Modifier.align(Alignment.BottomStart)) }
    half(Modifier.align(Alignment.BottomStart))
}

/** The number with its suit, or the star of a Joker. */
@Composable
internal fun CardRank(card: GameCard, color: Color, style: TextStyle, size: Dp) {
    val lineHeight = size * LoudNumberDefaults.LINE_HEIGHT
    val name = card.spokenName()
    val spoken = Modifier.clearAndSetSemantics { contentDescription = name }
    if (card.isJoker) {
        // A little taller than its line, and higher up, as a number would be.
        Box(spoken.size(width = size * STAR_WIDTH, height = lineHeight), contentAlignment = Alignment.Center) {
            CardSymbol(
                suit = card.suit,
                height = size * STAR_HEIGHT,
                color = color,
                modifier = Modifier.wrapContentHeight(unbounded = true).offset(y = size * -STAR_RISE),
            )
        }
    } else {
        Row(
            spoken.height(lineHeight),
            horizontalArrangement = Arrangement.spacedBy(SuitGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LoudNumber(card.rank.toString(), size, color, style)
            CardSymbol(
                suit = card.suit,
                height = size * SUIT_HEIGHT,
                color = color,
                modifier = Modifier.offset(y = size * (LoudNumberDefaults.MIDDLE - LoudNumberDefaults.LINE_HEIGHT / 2)),
            )
        }
    }
}

@Composable
internal fun CardText(
    fitted: FittedRuleText,
    color: Color,
    modifier: Modifier = Modifier,
    alignment: Alignment.Horizontal = Alignment.Start,
) {
    val density = LocalDensity.current
    Column(modifier, verticalArrangement = Arrangement.spacedBy(TextGap), horizontalAlignment = alignment) {
        listOf(fitted.label, fitted.description).forEach {
            Text(
                text = it.text,
                modifier = Modifier.width(with(density) { it.width.toDp() }).readWithDescriptions(it.text),
                color = color,
                style = it.style,
                overflow = TextOverflow.Visible,
            )
        }
    }
}

@Composable
internal fun CardEmoji(card: GameCard, emoji: String, size: Dp, isLastKing: Boolean, modifier: Modifier = Modifier) {
    val onDisc = needsDisc(card, emoji)
    Box(
        modifier
            .size(if (onDisc) size * 0.98F else size)
            .then(if (onDisc) Modifier.background(MaterialTheme.loudColors.emojiDisc, CircleShape) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        when {
            isLastKing -> Cup(rememberCupState(Game.KINGS), Modifier.height(size * 0.7F))
            else -> Box(Modifier.clearAndSetSemantics {}) { AnimatedEmoji(emoji, if (onDisc) size * 0.72F else size) }
        }
    }
}

/** Yellow emoji disappear on gold, and the red question mark on red. */
private fun needsDisc(card: GameCard, emoji: String): Boolean = when {
    card.isKing -> true
    else -> emoji == "❓" && (card.suit == Card.SuitType.Diamond || card.suit == Card.SuitType.Heart)
}

@Composable
private fun BoxScope.CardButtons(
    colors: CardColors,
    layout: LoudCardLayout,
    facing: CardFacing,
    insets: ScreenInsets,
    onClose: (() -> Unit)?,
    onEdit: (() -> Unit)?,
) {
    // Small screens scale the card down, but fingers stay the same size.
    val touchSize = maxOf(48.dp, 48.dp / layout.scale)
    fun margin(inset: Dp) = (maxOf(43.dp, inset / layout.scale + 28.dp) - touchSize / 2).coerceAtLeast(0.dp)
    if (onClose != null) {
        CardCloseButton(colors, onClose, touchSize, Modifier.align(Alignment.CenterStart).padding(start = margin(insets.leftOf(facing))))
    }
    if (onEdit != null) {
        CardEditButton(colors, onEdit, touchSize, Modifier.align(Alignment.CenterEnd).padding(end = margin(insets.rightOf(facing))))
    }
}

@Composable
internal fun CardCloseButton(colors: CardColors, onClick: () -> Unit, touchSize: Dp, modifier: Modifier = Modifier) {
    RoundIconButton(
        icon = Res.drawable.ic_close,
        contentDescription = stringResource(Res.string.deck_buttonClose),
        containerColor = colors.button,
        contentColor = colors.content,
        onClick = onClick,
        modifier = modifier,
        touchSize = touchSize,
    )
}

@Composable
internal fun CardEditButton(colors: CardColors, onClick: () -> Unit, touchSize: Dp, modifier: Modifier = Modifier) {
    RoundIconButton(
        icon = Res.drawable.ic_edit,
        contentDescription = stringResource(Res.string.card_buttonEdit),
        containerColor = colors.button,
        contentColor = colors.content,
        onClick = onClick,
        modifier = modifier,
        touchSize = touchSize,
    )
}

/** What the [CardEdge] shows, for a screen reader. It is a thing of its own, so that it is said after the rule and not before. */
@Composable
private fun SpokenEdge(cardsLeft: Int, kingsPulled: Int) {
    val description = stringResource(Res.string.table_cardsLeft, cardsLeft.toString()) + ", " + spokenKings(kingsPulled)
    Spacer(Modifier.size(1.dp).semantics { contentDescription = description })
}

/** A dash for every card still on the table, with gaps where cards were pulled, and a crown in each corner. */
@Composable
private fun CardEdge(
    colors: CardColors,
    deckSize: Int,
    pulled: Collection<Int>,
    kingsPulled: Int,
    scale: Float,
    cornerRadius: Dp,
) {
    Spacer(
        Modifier
            .fillMaxSize()
            .drawWithCache {
                val inset = 9.dp.toPx() * scale
                val radius = max(8.dp.toPx(), (cornerRadius + 1.dp).toPx() - inset)
                val dashes = dashes(Rect(Offset.Zero, size).deflate(inset), radius, deckSize, pulled.toSet())
                val stroke = Stroke(width = 7.dp.toPx() * scale)

                val crownWidth = 27.dp.toPx() * scale
                val crownInset = 37.5F.dp.toPx() * scale
                val corners = listOf(
                    Offset(crownInset, crownInset) to -45F,
                    Offset(size.width - crownInset, crownInset) to 45F,
                    Offset(size.width - crownInset, size.height - crownInset) to 135F,
                    Offset(crownInset, size.height - crownInset) to -135F,
                )
                onDrawBehind {
                    drawPath(dashes, colors.content, style = stroke)
                    corners.forEachIndexed { index, (center, degrees) ->
                        val isPulled = index < kingsPulled
                        drawCrown(
                            center = center,
                            width = crownWidth,
                            degrees = degrees,
                            fill = if (isPulled) colors.crown else null,
                            outline = if (isPulled) colors.crownOutline else colors.emptyCrown,
                        )
                    }
                }
            }
    )
}

/** Clockwise from the top left, like the cards on the table. Each card gets an equal share, of which 70% is dash. */
private fun dashes(edge: Rect, radius: Float, deckSize: Int, pulled: Set<Int>): Path {
    val outline = Path().apply {
        val corner = radius * 2
        moveTo(edge.left + radius, edge.top)
        lineTo(edge.right - radius, edge.top)
        arcTo(Rect(edge.right - corner, edge.top, edge.right, edge.top + corner), -90F, 90F, false)
        lineTo(edge.right, edge.bottom - radius)
        arcTo(Rect(edge.right - corner, edge.bottom - corner, edge.right, edge.bottom), 0F, 90F, false)
        lineTo(edge.left + radius, edge.bottom)
        arcTo(Rect(edge.left, edge.bottom - corner, edge.left + corner, edge.bottom), 90F, 90F, false)
        lineTo(edge.left, edge.top + radius)
        arcTo(Rect(edge.left, edge.top, edge.left + corner, edge.top + corner), 180F, 90F, false)
    }
    val measure = PathMeasure().apply { setPath(outline, forceClosed = false) }
    val share = measure.length / deckSize
    return Path().also { dashes ->
        for (position in 0 until deckSize) {
            if (position in pulled) continue
            val segment = Path()
            measure.getSegment(position * share, (position + 0.7F) * share, segment, startWithMoveTo = true)
            dashes.addPath(segment)
        }
    }
}

// All relative to the size of the number
private const val SUIT_HEIGHT = 0.29F
private const val STAR_WIDTH = 1F
private const val STAR_HEIGHT = 0.94F
private const val STAR_RISE = 0.15F

private val SuitGap = 4.dp
internal val TextGap = 7.dp
private val TallGap = 12.dp
private val TallBottomMargin = 76.dp
private val TallEmojiClearance = 60.dp
private val WideGap = 31.dp
private val WideTextHeight = 104.dp
