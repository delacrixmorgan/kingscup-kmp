package com.delacrixmorgan.kingscup.ui.adaptive

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.adaptive.HingeInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp

/**
 * Splits [first] and [second] at the fold, so neither straddles it.
 *
 * - Horizontal fold (tabletop): [first] sits above the fold, [second] below it.
 * - Vertical fold (book): [first] sits before the fold, [second] after it.
 *
 * The fold's window coordinates are converted to this layout's own coordinates, so app bars and
 * padding around it are accounted for. Until the first layout pass, or if the fold falls outside
 * this layout, the two panes share the space equally.
 */
@Composable
fun HingeSplitLayout(
    hinge: HingeInfo,
    modifier: Modifier = Modifier,
    first: @Composable BoxScope.() -> Unit,
    second: @Composable BoxScope.() -> Unit,
) {
    val density = LocalDensity.current
    var split by remember(hinge) { mutableStateOf<HingeSplit?>(null) }

    val measureHinge = Modifier.onGloballyPositioned { coordinates ->
        val start = coordinates.windowToLocal(Offset(hinge.bounds.left, hinge.bounds.top))
        val end = coordinates.windowToLocal(Offset(hinge.bounds.right, hinge.bounds.bottom))
        val (hingeStart, hingeEnd, total) = if (hinge.isVertical) {
            Triple(start.x, end.x, coordinates.size.width.toFloat())
        } else {
            Triple(start.y, end.y, coordinates.size.height.toFloat())
        }
        val newSplit = if (hingeStart <= 0F || hingeEnd >= total) {
            null
        } else {
            with(density) { HingeSplit(firstSize = hingeStart.toDp(), hingeSize = (hingeEnd - hingeStart).coerceAtLeast(0F).toDp()) }
        }
        if (newSplit != split) split = newSplit
    }

    val current = split
    if (hinge.isVertical) {
        Row(modifier.then(measureHinge)) {
            Box(
                modifier = if (current != null) Modifier.fillMaxHeight().width(current.firstSize) else Modifier.fillMaxHeight().weight(1F),
                contentAlignment = Alignment.Center,
                content = first
            )
            if (current != null) Spacer(Modifier.width(current.hingeSize))
            Box(Modifier.fillMaxHeight().weight(1F), contentAlignment = Alignment.Center, content = second)
        }
    } else {
        Column(modifier.then(measureHinge)) {
            Box(
                modifier = if (current != null) Modifier.fillMaxWidth().height(current.firstSize) else Modifier.fillMaxWidth().weight(1F),
                contentAlignment = Alignment.Center,
                content = first
            )
            if (current != null) Spacer(Modifier.height(current.hingeSize))
            Box(Modifier.fillMaxWidth().weight(1F), contentAlignment = Alignment.Center, content = second)
        }
    }
}

private data class HingeSplit(val firstSize: Dp, val hingeSize: Dp)
