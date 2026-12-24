package com.delacrixmorgan.kingscup.ui.styleguide

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.delacrixmorgan.kingscup.theme.color.CardColors
import com.delacrixmorgan.kingscup.theme.color.LoudColors
import com.delacrixmorgan.kingscup.theme.color.Tones
import com.delacrixmorgan.kingscup.theme.color.loudColors
import com.delacrixmorgan.kingscup.theme.loudType
import com.delacrixmorgan.kingscup.ui.component.loud.loudBackground
import com.delacrixmorgan.kingscup.ui.settings.RowGroup
import kotlin.math.roundToInt

internal val LoudColors.cards: List<Pair<String, CardColors>>
    get() = listOf("spade" to spade, "heart" to heart, "club" to club, "diamond" to diamond, "king" to king, "joker" to joker)

internal val LoudColors.changingWithTheme: List<Pair<String, Tones>>
    get() = listOf(
        "table" to table,
        "onTable" to onTable.asTones(),
        "tableButton" to tableButton.asTones(),
        "emptyCrown" to emptyCrown.asTones(),
        "sheet" to sheet.asTones(),
        "sheetRow" to sheetRow.asTones(),
        "outline" to outline.asTones(),
    )

internal val LoudColors.sameInBothThemes: List<Pair<String, Tones>>
    get() = listOf(
        "mainButton" to mainButton.asTones(),
        "onMainButton" to onMainButton.asTones(),
        "selected" to selected.asTones(),
        "onSelected" to onSelected.asTones(),
        "crown" to crown.asTones(),
        "cardBack" to cardBack,
        "newGame" to newGame,
        "onNewGame" to onNewGame.asTones(),
        "newGameButtonText" to newGameButtonText.asTones(),
        "delete" to delete.asTones(),
        "onDelete" to onDelete.asTones(),
        "deleteButtonText" to deleteButtonText.asTones(),
        "saveFailed" to saveFailed.asTones(),
        "onSaveFailed" to onSaveFailed.asTones(),
        "switchOn" to switchOn.asTones(),
        "emojiDisc" to emojiDisc.asTones(),
    )

private fun Color.asTones() = Tones(this, this)

@Composable
internal fun CardColorTile(name: String, colors: CardColors) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).loudBackground(colors.tones).padding(16.dp)) {
        Text(name, color = colors.content, style = loudType.deckRow)
        listOf(colors.tones.upper, colors.tones.lower, colors.content).forEach {
            Text(it.hex(), color = colors.content, style = loudType.small)
        }
    }
}

@Composable
internal fun ColorList(colors: List<Pair<String, Tones>>) {
    RowGroup { colors.forEach { (name, tones) -> ColorRow(name, tones) } }
}

@Composable
private fun ColorRow(name: String, tones: Tones) {
    val colors = MaterialTheme.loudColors
    Row(
        Modifier.fillMaxWidth().background(colors.sheetRow).heightIn(min = 54.dp).padding(horizontal = 18.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(30.dp)
                .clip(CircleShape)
                // Two layers of the same see-through colour would look like two tones
                .then(if (tones.upper == tones.lower) Modifier.background(tones.upper) else Modifier.loudBackground(tones))
                .border(1.dp, colors.outline, CircleShape)
        )
        Text(name, Modifier.weight(1F), color = colors.onTable, style = loudType.settingsRow)
        Text(tones.hex(), color = colors.onTable.copy(alpha = 0.85F), style = loudType.small)
    }
}

/** Both tones, or one colour when they are the same. */
private fun Tones.hex(): String = if (upper == lower) upper.hex() else "${upper.hex()} ${lower.hex()}"

/** "#FFC928", with how much of it shows when what is behind shines through. */
private fun Color.hex(): String {
    val hex = "#" + (toArgb() and 0xFFFFFF).toString(16).uppercase().padStart(6, '0')
    return if (alpha < 1F) "$hex ${(alpha * 100).roundToInt()}%" else hex
}
