package com.delacrixmorgan.kingscup.ui.table

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.delacrixmorgan.kingscup.data.game.GameCard
import com.delacrixmorgan.kingscup.theme.color.loudColors
import com.delacrixmorgan.kingscup.ui.component.loud.CardFacing
import com.delacrixmorgan.kingscup.ui.component.loud.LoudCard
import com.delacrixmorgan.kingscup.ui.component.loud.ScreenInsets
import com.delacrixmorgan.kingscup.ui.component.loud.cardBackBackground
import com.delacrixmorgan.kingscup.ui.component.loud.coveredBySomething
import com.delacrixmorgan.kingscup.ui.component.loud.gameOverText
import com.delacrixmorgan.kingscup.ui.component.loud.text
import com.delacrixmorgan.kingscup.ui.keyboard.focusRing
import kingscup.composeapp.generated.resources.Res
import kingscup.composeapp.generated.resources.table_buttonPutAway
import org.jetbrains.compose.resources.stringResource

/**
 * A card that opens, closes or lies open. It always has the size of the screen, and is only drawn smaller: that way its
 * text is laid out once, and no frame of the movement has to do it again.
 */
@Composable
internal fun FlyingLoudCard(
    card: FlyingCard,
    geometry: TableGeometry,
    insets: ScreenInsets,
    onArrived: (FlyingCard, CardMove) -> Unit,
    onPutAway: () -> Unit,
    onEditCard: (GameCard) -> Unit,
    modifier: Modifier = Modifier,
) {
    val move = card.move
    // Starts once the card is composed, so the work for that doesn't take a bite out of the movement.
    LaunchedEffect(move) {
        move.run()
        onArrived(card, move)
    }

    val facing = card.facing(geometry.layout)
    Box(
        modifier
            .fillMaxSize()
            .graphicsLayer {
                val placement = card.placement(geometry)
                translationX = placement.center.x.toPx() - size.width / 2
                translationY = placement.center.y.toPx() - size.height / 2
                rotationZ = placement.degrees
                scaleX = placement.scaleX
                scaleY = placement.scaleY
                alpha = card.alpha
            }
            .then(
                if (card.isOpen) {
                    Modifier.focusRing(RoundedCornerShape(geometry.screenCornerRadius)).clickable(
                        interactionSource = null,
                        indication = null,
                        onClickLabel = stringResource(Res.string.table_buttonPutAway),
                        onClick = { if (card.isReadable) onPutAway() },
                    )
                } else {
                    Modifier.coveredBySomething() // And lets taps through to the table
                }
            )
            .graphicsLayer {
                val degrees = card.turn * 180F
                if (facing.isSideways) rotationX = degrees else rotationY = degrees
                cameraDistance = cameraDistance()
                shape = RoundedCornerShape(card.placement(geometry).cornerRadius)
                clip = true
            }
    ) {
        card.face?.let { face ->
            Face(
                face = face,
                facing = facing,
                geometry = geometry,
                insets = insets,
                // Not while it flies away
                onClose = { if (card.isOpen && card.isReadable) onPutAway() },
                onEditCard = { if (card.isOpen && card.isReadable) onEditCard(it) },
                modifier = Modifier.graphicsLayer { alpha = if (card.turn < 0.5F) 1F else 0F },
            )
        }
        Back(facing, geometry.screen, Modifier.graphicsLayer { alpha = if (card.turn < 0.5F) 0F else 1F })
    }
}

@Composable
private fun Face(
    face: FlyingFace,
    facing: CardFacing,
    geometry: TableGeometry,
    insets: ScreenInsets,
    onClose: () -> Unit,
    onEditCard: (GameCard) -> Unit,
    modifier: Modifier = Modifier,
) {
    val card = face.card
    LoudCard(
        card = card.card,
        rule = if (card.isLastKing) card.rule.gameOverText() else card.rule.text(),
        deckSize = face.deckSize,
        pulled = face.pulled,
        kingsPulled = face.kingsPulled,
        modifier = modifier.fillMaxSize(),
        // Half open, the card stands up, so everyone reads it from the same side
        facing = if (geometry.fold == null) facing else CardFacing.Bottom,
        isLastKing = card.isLastKing,
        cornerRadius = geometry.screenCornerRadius,
        insets = insets,
        fold = geometry.fold,
        onClose = onClose,
        onEdit = if (card.position != null && !card.isLastKing) ({ onEditCard(card.card) }) else null,
    )
}

/** Drawn like the small card it came from, so the one can take over from the other. */
@Composable
private fun Back(facing: CardFacing, screen: DpSize, modifier: Modifier = Modifier) {
    Box(
        modifier.fillMaxSize().graphicsLayer { if (facing.isSideways) scaleY = -1F else scaleX = -1F },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .requiredSize(if (facing.isSideways) DpSize(screen.height, screen.width) else screen)
                .rotate(facing.degrees)
                .cardBackBackground(MaterialTheme.loudColors.cardBack)
        )
    }
}

private fun FlyingCard.facing(layout: TableLayout): CardFacing = when {
    position != null -> layout.slots[position].facing
    face?.card?.isUpsideDown == true -> CardFacing.Top
    else -> CardFacing.Bottom
}

/** 1600 dp away, as in the prototype. Android and iOS both count in units of 72 pixels, whatever the screen's density. */
private fun Density.cameraDistance(): Float = 1600.dp.toPx() / 72F
