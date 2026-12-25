package com.delacrixmorgan.kingscup.ui.component.loud

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.delacrixmorgan.kingscup.theme.loudType
import com.delacrixmorgan.kingscup.ui.keyboard.focusRing

/** Scrolls when large text and the keyboard leave too little space, so the field is never squashed. */
@Composable
internal fun Panel(color: Color, padding: Dp, modifier: Modifier, content: @Composable () -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(color)
            .verticalScroll(rememberScrollState())
            .padding(padding),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) { content() }
}

/**
 * Next to each other, or on top of each other when a text doesn't fit on one line, as with large text or in some languages.
 *
 * @param buttons The one people are most likely to choose comes last. It is on top when there is no room next to each other.
 */
@Composable
internal fun PanelButtons(buttons: @Composable () -> Unit) {
    Layout(buttons, Modifier.fillMaxWidth()) { measurables, constraints ->
        val gap = 8.dp.roundToPx()
        val share = (constraints.maxWidth - gap * (measurables.size - 1)) / measurables.size
        if (measurables.all { it.maxIntrinsicWidth(Constraints.Infinity) <= share }) {
            val placeables = measurables.map { it.measure(Constraints.fixedWidth(share)) }
            val height = placeables.maxOf { it.height }
            layout(constraints.maxWidth, height) {
                placeables.forEachIndexed { index, button -> button.placeRelative(index * (share + gap), (height - button.height) / 2) }
            }
        } else {
            val placeables = measurables.reversed().map { it.measure(Constraints.fixedWidth(constraints.maxWidth)) }
            layout(constraints.maxWidth, placeables.sumOf { it.height } + gap * (placeables.size - 1)) {
                var top = 0
                placeables.forEach { button ->
                    button.placeRelative(0, top)
                    top += button.height + gap
                }
            }
        }
    }
}

@Composable
internal fun PanelButton(
    text: String,
    color: Color,
    container: Color = Color.Transparent,
    outline: Color = Color.Transparent,
    onClick: () -> Unit,
) {
    Box(
        Modifier
            .focusRing(CircleShape)
            .clip(CircleShape)
            .background(container)
            .border(2.dp, outline, CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = color, textAlign = TextAlign.Center, style = loudType.settingsRow.copy(fontSize = 16.sp))
    }
}
