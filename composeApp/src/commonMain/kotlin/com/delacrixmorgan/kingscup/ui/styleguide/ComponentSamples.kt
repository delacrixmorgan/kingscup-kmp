package com.delacrixmorgan.kingscup.ui.styleguide

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.delacrixmorgan.kingscup.data.card.model.Card
import com.delacrixmorgan.kingscup.theme.color.loudColors
import com.delacrixmorgan.kingscup.theme.loudType
import com.delacrixmorgan.kingscup.ui.component.loud.CardSymbol
import com.delacrixmorgan.kingscup.ui.component.loud.PanelButton
import com.delacrixmorgan.kingscup.ui.component.loud.PanelButtons
import com.delacrixmorgan.kingscup.ui.component.loud.RoundIconButton
import com.delacrixmorgan.kingscup.ui.component.loud.SheetButton
import com.delacrixmorgan.kingscup.ui.decks.JokersSwitch
import com.delacrixmorgan.kingscup.ui.settings.LinkRow
import com.delacrixmorgan.kingscup.ui.settings.RowGroup
import com.delacrixmorgan.kingscup.ui.table.NewGameButton
import kingscup.composeapp.generated.resources.Res
import kingscup.composeapp.generated.resources.deck_buttonDelete
import kingscup.composeapp.generated.resources.deck_buttonSaveName
import kingscup.composeapp.generated.resources.deck_title
import kingscup.composeapp.generated.resources.ic_back
import kingscup.composeapp.generated.resources.ic_book
import kingscup.composeapp.generated.resources.ic_check
import kingscup.composeapp.generated.resources.ic_close
import kingscup.composeapp.generated.resources.ic_edit
import kingscup.composeapp.generated.resources.ic_external
import kingscup.composeapp.generated.resources.ic_forward
import kingscup.composeapp.generated.resources.ic_play
import kingscup.composeapp.generated.resources.ic_settings
import kingscup.composeapp.generated.resources.ic_undo
import kingscup.composeapp.generated.resources.locale_selectTitle
import kingscup.composeapp.generated.resources.settings_title
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** Each style's name in the style itself, except for the two that are only for numbers, with its size and weight below. */
@Composable
internal fun TypeList() {
    val type = loudType
    SampleBox {
        TypeSample("cardNumber", type.cardNumber, text = "10")
        TypeSample("cardsLeft", type.cardsLeft, text = "56")
        TypeSample("gameOver", type.gameOver)
        TypeSample("ruleName", type.ruleName)
        TypeSample("ruleNameField", type.ruleNameField)
        TypeSample("sheetTitle", type.sheetTitle)
        TypeSample("taunt", type.taunt)
        TypeSample("deckRow", type.deckRow)
        TypeSample("button", type.button)
        TypeSample("ruleTextField", type.ruleTextField)
        TypeSample("ruleText", type.ruleText)
        TypeSample("settingsRow", type.settingsRow)
        TypeSample("small", type.small)
    }
}

@Composable
private fun TypeSample(name: String, style: TextStyle, text: String = name) {
    val color = MaterialTheme.loudColors.onTable
    val sizeAndWeight = "${style.fontSize.value.toInt()} · ${style.fontWeight?.weight}"
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(text, color = color, style = style)
        Text(if (text == name) sizeAndWeight else "$name · $sizeAndWeight", color = color.copy(alpha = 0.85F), style = loudType.small)
    }
}

/** The icons on the buttons, and the suits as they are drawn on the cards. */
@Composable
internal fun IconList() {
    val color = MaterialTheme.loudColors.onTable
    SampleBox {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            icons.forEach { Icon(painterResource(it), contentDescription = null, Modifier.size(24.dp), tint = color) }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            Card.SuitType.entries.forEach { CardSymbol(it, height = 24.dp, color = color) }
        }
    }
}

private val icons = listOf(
    Res.drawable.ic_back,
    Res.drawable.ic_forward,
    Res.drawable.ic_external,
    Res.drawable.ic_close,
    Res.drawable.ic_check,
    Res.drawable.ic_play,
    Res.drawable.ic_undo,
    Res.drawable.ic_edit,
    Res.drawable.ic_book,
    Res.drawable.ic_settings,
)

/** They show how a button looks and feels, and do nothing else. */
@Composable
internal fun ButtonList() {
    val colors = MaterialTheme.loudColors
    var isSwitchedOn by rememberSaveable { mutableStateOf(true) }
    NewGameButton(onClick = {})
    PanelButtons {
        PanelButton(stringResource(Res.string.deck_buttonDelete), colors.onTable, outline = colors.outline, onClick = {})
        PanelButton(stringResource(Res.string.deck_buttonSaveName), colors.onSelected, container = colors.selected, onClick = {})
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        RoundIconButton(Res.drawable.ic_book, stringResource(Res.string.deck_title), colors.tableButton, colors.onTable, onClick = {})
        SheetButton(Res.drawable.ic_settings, stringResource(Res.string.settings_title), onClick = {})
    }
    RowGroup {
        LinkRow(stringResource(Res.string.locale_selectTitle), onClick = {})
        JokersSwitch(isSwitchedOn, isWaitingForNextGame = false, onSetEnabled = { isSwitchedOn = it })
    }
}

@Composable
private fun SampleBox(content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(MaterialTheme.loudColors.sheetRow).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) { content() }
}
