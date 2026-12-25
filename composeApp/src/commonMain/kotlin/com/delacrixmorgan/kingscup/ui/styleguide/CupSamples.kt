package com.delacrixmorgan.kingscup.ui.styleguide

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.delacrixmorgan.kingscup.data.game.Game
import com.delacrixmorgan.kingscup.theme.color.loudColors
import com.delacrixmorgan.kingscup.ui.component.loud.Cup
import com.delacrixmorgan.kingscup.ui.component.loud.loudBackground
import com.delacrixmorgan.kingscup.ui.component.loud.rememberCupState

private const val OVERFLOW = Game.KINGS + 1

@Composable
internal fun CupSamples() {
    var step by rememberSaveable { mutableStateOf(0) }
    val cup = rememberCupState(kings = step.coerceAtMost(Game.KINGS), isOverflowing = step == OVERFLOW)
    LaunchedEffect(step) {
        if (step == OVERFLOW) cup.overflow() else cup.fillTo(step)
    }

    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (kings in 0..Game.KINGS) {
            FilterChip(selected = step == kings, onClick = { step = kings }, label = { Text(kings.toString()) })
        }
        FilterChip(selected = step == OVERFLOW, onClick = { step = OVERFLOW }, label = { Text("Overflow") })
    }
    TableBox { Cup(cup, Modifier.height(320.dp)) }
    TableBox {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            for (kings in 0..Game.KINGS) Cup(rememberCupState(kings), Modifier.weight(1F))
        }
    }
}

@Composable
private fun TableBox(content: @Composable () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .loudBackground(MaterialTheme.loudColors.table)
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}
