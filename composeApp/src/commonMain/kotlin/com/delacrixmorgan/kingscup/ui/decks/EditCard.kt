package com.delacrixmorgan.kingscup.ui.decks

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.delacrixmorgan.kingscup.data.card.model.BuiltInRule
import com.delacrixmorgan.kingscup.data.card.model.Card
import com.delacrixmorgan.kingscup.data.card.model.Rule
import com.delacrixmorgan.kingscup.data.card.model.builtInRules
import com.delacrixmorgan.kingscup.data.deck.Deck
import com.delacrixmorgan.kingscup.data.game.GameCard
import com.delacrixmorgan.kingscup.theme.AppTheme
import com.delacrixmorgan.kingscup.theme.color.CardColors
import com.delacrixmorgan.kingscup.theme.color.loudColors
import com.delacrixmorgan.kingscup.theme.loudType
import com.delacrixmorgan.kingscup.ui.adaptive.FoldablePreviews
import com.delacrixmorgan.kingscup.ui.component.StillEmoji
import com.delacrixmorgan.kingscup.ui.component.loud.CardSymbol
import com.delacrixmorgan.kingscup.ui.component.loud.LoudNumber
import com.delacrixmorgan.kingscup.ui.component.loud.OneLineText
import com.delacrixmorgan.kingscup.ui.component.loud.RoundIconButton
import com.delacrixmorgan.kingscup.ui.component.loud.SaveFailedMessage
import com.delacrixmorgan.kingscup.ui.component.loud.SheetLayout
import com.delacrixmorgan.kingscup.ui.component.loud.forCard
import com.delacrixmorgan.kingscup.ui.component.loud.hiddenFromScreenReader
import com.delacrixmorgan.kingscup.ui.component.loud.loudBackground
import com.delacrixmorgan.kingscup.ui.component.loud.padding
import com.delacrixmorgan.kingscup.ui.component.loud.spokenName
import com.delacrixmorgan.kingscup.ui.component.loud.text
import com.delacrixmorgan.kingscup.ui.keyboard.focusRing
import kingscup.composeapp.generated.resources.Res
import kingscup.composeapp.generated.resources.deck_buttonClose
import kingscup.composeapp.generated.resources.editCard_builtInStays
import kingscup.composeapp.generated.resources.editCard_buttonSave
import kingscup.composeapp.generated.resources.editCard_copyOf
import kingscup.composeapp.generated.resources.editCard_descriptionLabel
import kingscup.composeapp.generated.resources.editCard_nameLabel
import kingscup.composeapp.generated.resources.ic_close
import org.jetbrains.compose.resources.stringResource

/**
 * Changes what a card says, in all four suits.
 *
 * @param selectedDeck The deck it belongs to. A built-in one is copied when the card is saved.
 */
@Composable
internal fun EditCard(
    card: GameCard,
    selectedDeck: Deck,
    hasSaveFailed: Boolean,
    layout: SheetLayout,
    onClose: () -> Unit,
    onSave: (Rule) -> Unit,
) {
    val colors = MaterialTheme.loudColors.forCard(card)
    val deck = remember { selectedDeck } // Saving can select a copy, which shouldn't show while the sheet goes away
    val original = remember { deck.ruleFor(card) }
    var swappedInId by rememberSaveable { mutableStateOf<String?>(null) }
    val startedFrom = builtInRules.firstOrNull { it.id == swappedInId } ?: original
    val text = startedFrom.text()
    var pickedEmoji by rememberSaveable { mutableStateOf<String?>(null) }
    var isPickingEmoji by rememberSaveable { mutableStateOf(false) }
    val name = rememberTextFieldState(text.label)
    val description = rememberTextFieldState(text.description)

    val emoji by remember(startedFrom, text) {
        derivedStateOf { editedEmoji(startedFrom, text, pickedEmoji, name.text.trim().toString()) }
    }

    val nameFocus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    fun save() {
        val newName = name.text.trim().toString()
        if (newName.isEmpty()) {
            nameFocus.requestFocus()
        } else {
            focusManager.clearFocus()
            onSave(editedRule(startedFrom, text, pickedEmoji, newName, description.text.trim().toString()))
        }
    }

    val fields: @Composable () -> Unit = {
        Row(
            if (layout.isTwoColumns) Modifier.fillMaxWidth() else Modifier.padding(top = 4.dp, bottom = 8.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val numberSize = if (layout.isTwoColumns) 76.dp else 130.dp
            val rankName = card.rank.spokenName()
            Box(Modifier.clearAndSetSemantics { contentDescription = rankName }) {
                if (card.isJoker) {
                    CardSymbol(card.suit, height = numberSize * 0.74F, color = colors.content)
                } else {
                    LoudNumber(card.rank.toString(), numberSize, colors.content, loudType.cardNumber)
                }
            }
            EmojiButton(emoji, colors, size = if (layout.isTwoColumns) 64.dp else 92.dp) {
                isPickingEmoji = !isPickingEmoji
                focusManager.clearFocus() // The keyboard would cover the emoji
            }
        }
        EditCardField(
            state = name,
            label = stringResource(Res.string.editCard_nameLabel),
            style = loudType.ruleNameField,
            colors = colors,
            maxLength = MAX_NAME_LENGTH,
            startText = text.label,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
            lineLimits = TextFieldLineLimits.SingleLine,
            modifier = Modifier.focusRequester(nameFocus),
        )
        EditCardField(
            state = description,
            label = stringResource(Res.string.editCard_descriptionLabel),
            style = loudType.ruleTextField,
            colors = colors,
            maxLength = MAX_DESCRIPTION_LENGTH,
            startText = text.description,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            lineLimits = TextFieldLineLimits.MultiLine(minHeightInLines = 3),
        )
    }
    val choices: @Composable () -> Unit = {
        if (isPickingEmoji) {
            EmojiGrid(emoji, colors) {
                pickedEmoji = it
                isPickingEmoji = false
            }
        } else {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                rulesToSwapIn(card, original, startedFrom).forEach { rule ->
                    SwapInButton(rule, colors) { newName, newDescription ->
                        swappedInId = rule.id
                        pickedEmoji = null
                        name.setTextAndPlaceCursorAtEnd(newName)
                        description.setTextAndPlaceCursorAtEnd(newDescription)
                    }
                }
            }
        }
        if (deck.isBuiltIn && !isPickingEmoji) {
            Text(
                text = stringResource(Res.string.editCard_builtInStays, deck.displayName()),
                color = colors.content,
                style = loudType.settingsRow.copy(fontSize = 14.sp),
            )
        }
    }
    val saveButton: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (hasSaveFailed) SaveFailedMessage(containerColor = colors.content, contentColor = colors.tones.upper)
            SaveButton(colors, onClick = ::save)
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize().loudBackground(colors.tones).padding(start = layout.start, end = layout.end)) {
        // Fills the space above the keyboard, and scrolls when that isn't enough
        val height = (maxHeight - layout.bottom).coerceAtLeast(0.dp)
        Column(
            Modifier
                .padding(bottom = layout.bottom)
                .verticalScroll(rememberScrollState())
                .heightIn(min = height)
                .padding(start = 26.dp, top = layout.top, end = 26.dp, bottom = if (layout.isTwoColumns) 14.dp else 6.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            if (layout.isTwoColumns) {
                EditCardHeader(deck, colors, onClose)
                // As high as the taller column, or as the sheet when there is space left
                val columnsHeight = height - layout.top - HeaderHeight - 14.dp
                Row(
                    Modifier.heightIn(min = columnsHeight.coerceAtLeast(0.dp)).height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    Column(Modifier.weight(1F), Arrangement.spacedBy(12.dp)) { fields() }
                    Column(Modifier.weight(1F).fillMaxHeight(), Arrangement.SpaceBetween) {
                        Column(Modifier.padding(bottom = 12.dp), Arrangement.spacedBy(12.dp)) { choices() }
                        saveButton()
                    }
                }
            } else {
                Column(Modifier.padding(bottom = 12.dp), Arrangement.spacedBy(12.dp)) {
                    EditCardHeader(deck, colors, onClose)
                    fields()
                    choices()
                }
                saveButton()
            }
        }
    }
}

@Composable
private fun EditCardHeader(deck: Deck, colors: CardColors, onClose: () -> Unit) {
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        val name = deck.displayName()
        Text(
            text = if (deck.isBuiltIn) stringResource(Res.string.editCard_copyOf, name) else name,
            modifier = Modifier.weight(1F),
            color = colors.content,
            style = loudType.settingsRow.copy(fontSize = 16.sp),
        )
        RoundIconButton(
            icon = Res.drawable.ic_close,
            contentDescription = stringResource(Res.string.deck_buttonClose),
            containerColor = colors.button,
            contentColor = colors.content,
            onClick = onClose,
        )
    }
}

@Composable
private fun EditCardField(
    state: TextFieldState,
    label: String,
    style: TextStyle,
    colors: CardColors,
    maxLength: Int,
    startText: String,
    keyboardOptions: KeyboardOptions,
    lineLimits: TextFieldLineLimits,
    modifier: Modifier = Modifier,
) {
    val selectionColors = TextSelectionColors(handleColor = colors.content, backgroundColor = colors.content.copy(alpha = 0.35F))
    CompositionLocalProvider(LocalTextSelectionColors provides selectionColors) {
        BasicTextField(
            state = state,
            modifier = modifier.fillMaxWidth().semantics { contentDescription = label },
            inputTransformation = remember(maxLength, startText) { limitedTo(maxLength, startText) },
            textStyle = style.copy(color = colors.content),
            keyboardOptions = keyboardOptions,
            lineLimits = lineLimits,
            cursorBrush = SolidColor(colors.content),
            decorator = { field ->
                Box(Modifier.background(colors.field, RoundedCornerShape(18.dp)).padding(14.dp)) { field() }
            },
        )
    }
}

@Composable
private fun SwapInButton(rule: BuiltInRule, colors: CardColors, onClick: (name: String, description: String) -> Unit) {
    val text = rule.text()
    Row(
        Modifier
            .focusRing(CircleShape)
            .clip(CircleShape)
            .clickable(role = Role.Button) { onClick(text.label, text.description) }
            .semantics { contentDescription = text.label }
            .heightIn(min = 48.dp)
            .padding(vertical = 2.dp)
            .background(colors.field, CircleShape)
            .heightIn(min = 44.dp)
            .padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StillEmoji(text.emoji, fontSize = 15.sp, Modifier.hiddenFromScreenReader())
        Text(text.label, Modifier.hiddenFromScreenReader(), color = colors.content, style = loudType.settingsRow.copy(fontSize = 15.sp))
    }
}

@Composable
private fun SaveButton(colors: CardColors, onClick: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .focusRing(CircleShape)
            .clip(CircleShape)
            .background(colors.content)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 60.dp)
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        OneLineText(stringResource(Res.string.editCard_buttonSave), loudType.button, colors.tones.upper)
    }
}

/** Of the round button in it. */
private val HeaderHeight = 48.dp

@FoldablePreviews
@Composable
private fun Preview() {
    AppTheme {
        DecksScreen(
            uiState = DecksUiState(
                sheet = DecksSheet.EditCard(GameCard(Card.SuitType.Spade, Card.RankType.Nine), isOpenOnTable = false),
            ),
            onClose = {},
            onBack = {},
            onOpenSettings = {},
            onSelectDeck = {},
            onAddDeck = {},
            onSetJokersEnabled = {},
            onEditCard = {},
            onSaveCard = {},
            onShowDeckPanel = {},
            onRenameDeck = {},
            onDeleteDeck = {},
            onApplyChanges = {},
            onKeepChanging = {},
            onDiscardChanges = {},
            onStartNewGame = {},
            settings = {},
            languages = {},
        )
    }
}
