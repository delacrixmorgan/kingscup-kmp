package com.delacrixmorgan.kingscup.ui.component.loud

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.delacrixmorgan.kingscup.data.game.GameCard
import com.delacrixmorgan.kingscup.theme.color.CardColors
import com.delacrixmorgan.kingscup.theme.loudType
import com.delacrixmorgan.kingscup.ui.adaptive.Fold

/** What a card says on a half-open phone: the number and the emoji on the standing half, and the rule on the flat half. */
@Composable
internal fun HalfOpenCardFace(
    card: GameCard,
    rule: RuleText,
    colors: CardColors,
    isLastKing: Boolean,
    screen: DpSize,
    insets: ScreenInsets,
    fold: Fold,
    onClose: (() -> Unit)?,
    onEdit: (() -> Unit)?,
) {
    val standing = DpSize(screen.width, fold.top - insets.top)
    val flat = DpSize(screen.width, screen.height - insets.bottom - fold.bottom)
    val smallest = min(standing.height, flat.height)
    val scale = minOf(screen.width / DesignHalf.width, smallest / DesignHalf.height, MAX_SCALE)
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density * scale, density.fontScale)) {
        Box(Modifier.absoluteOffset(y = insets.top / scale).size(standing / scale), contentAlignment = Alignment.Center) {
            Row(horizontalArrangement = Arrangement.spacedBy(90.dp), verticalAlignment = Alignment.CenterVertically) {
                CardRank(card, colors.content, loudType.cardNumber, size = 220.dp)
                CardEmoji(card, rule.emoji, size = 210.dp, isLastKing)
            }
        }
        Box(Modifier.absoluteOffset(y = fold.bottom / scale).size(flat / scale)) {
            HalfOpenRule(rule, colors, width = flat.width / scale, height = flat.height / scale)
            val touchSize = maxOf(48.dp, 48.dp / scale)
            if (onClose != null) CardCloseButton(colors, onClose, touchSize, Modifier.align(Alignment.BottomStart).padding(start = ButtonSide, bottom = ButtonBottom))
            if (onEdit != null) CardEditButton(colors, onEdit, touchSize, Modifier.align(Alignment.BottomEnd).padding(end = ButtonSide, bottom = ButtonBottom))
        }
    }
}

@Composable
private fun HalfOpenRule(rule: RuleText, colors: CardColors, width: Dp, height: Dp) {
    val type = loudType
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val fitted = remember(rule, type.ruleName, type.ruleText, width, height, density, measurer) {
        with(density) {
            measurer.fitRule(
                rule = rule,
                labelStyle = type.ruleName.copy(fontSize = 62.sp, textAlign = TextAlign.Center),
                descriptionStyle = type.ruleText.copy(fontSize = 27.sp, textAlign = TextAlign.Center),
                maxWidth = min(width - ButtonSide * 2, 648.dp).roundToPx(),
                // It is as far from the top as from the bottom, and a wide text has to end above the buttons
                maxHeight = (height + TextBottomMargin - (ButtonBottom + 48.dp) * 2 - TextGap).roundToPx(),
            )
        }
    }
    Box(Modifier.fillMaxSize().padding(bottom = TextBottomMargin), contentAlignment = Alignment.Center) {
        CardText(fitted, colors.content, alignment = Alignment.CenterHorizontally)
    }
}

/** One half of an unfolded phone, the smallest space it is made for. */
private val DesignHalf = DpSize(800.dp, 336.dp)
private const val MAX_SCALE = 1.7F
private val ButtonSide = 95.dp
private val ButtonBottom = 33.dp
private val TextBottomMargin = 30.dp
