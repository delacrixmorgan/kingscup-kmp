package com.delacrixmorgan.kingscup.ui.component.loud

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalDensity
import com.delacrixmorgan.kingscup.theme.color.Tones
import com.delacrixmorgan.kingscup.ui.adaptive.Fold
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * The background of the table, the sheets and the cards: two tones, split from 58% down the left to 42% down the right.
 *
 * @param left Where the split starts, as a part of the height, and [right] where it ends.
 */
fun Modifier.loudBackground(tones: Tones, left: Float = 0.58F, right: Float = 0.42F): Modifier = drawWithCache {
    val lower = Path().apply {
        moveTo(0F, size.height * left)
        lineTo(size.width, size.height * right)
        lineTo(size.width, size.height)
        lineTo(0F, size.height)
        close()
    }
    onDrawBehind {
        drawRect(tones.upper)
        drawPath(lower, tones.lower)
    }
}

/** On a half-open phone the split is at the [fold], so each half has a tone of its own. */
@Composable
fun Modifier.loudBackground(tones: Tones, fold: Fold?): Modifier {
    if (fold == null) return loudBackground(tones)
    val middle = with(LocalDensity.current) { ((fold.top + fold.bottom) / 2).toPx() }
    return drawBehind {
        drawRect(tones.upper)
        drawRect(tones.lower, topLeft = Offset(0F, middle))
    }
}

/** The back of a card that is as large as the screen. Clip it first. */
fun Modifier.cardBackBackground(tones: Tones): Modifier = drawWithCache {
    val lower = cardBackSplit(size)
    onDrawBehind {
        drawRect(tones.upper)
        drawPath(lower, tones.lower)
    }
}

/** The lower tone on the back of a card, for both the small cards on the table and one that is turning over. */
internal fun cardBackSplit(size: Size): Path {
    // The split runs through the middle, square to a direction of 155° clockwise from the top.
    val angle = 155F / 180F * PI.toFloat()
    val across = size.width / 2
    val drop = across * sin(angle) / cos(angle) // Negative, so the left end is the lower one
    return Path().apply {
        moveTo(0F, size.height / 2 - drop)
        lineTo(size.width, size.height / 2 + drop)
        lineTo(size.width, size.height)
        lineTo(0F, size.height)
        close()
    }
}
