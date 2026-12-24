package com.delacrixmorgan.kingscup.ui.decks

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.delacrixmorgan.kingscup.theme.color.loudColors
import com.delacrixmorgan.kingscup.theme.loudType
import com.delacrixmorgan.kingscup.ui.component.loud.Panel
import com.delacrixmorgan.kingscup.ui.component.loud.PanelButton
import com.delacrixmorgan.kingscup.ui.component.loud.PanelButtons
import kingscup.composeapp.generated.resources.Res
import kingscup.composeapp.generated.resources.deck_buttonDelete
import kingscup.composeapp.generated.resources.deck_buttonSaveName
import kingscup.composeapp.generated.resources.deck_deleteCancel
import kingscup.composeapp.generated.resources.deck_deleteConfirm
import kingscup.composeapp.generated.resources.deck_deleteDescription
import kingscup.composeapp.generated.resources.deck_deleteTitle
import kingscup.composeapp.generated.resources.deck_nameLabel
import org.jetbrains.compose.resources.stringResource

/**
 * Renames a deck, or goes on to deleting it.
 *
 * @param takenNames The names of the other decks as they are shown, the built-in ones included.
 */
@Composable
internal fun RenameDeck(
    name: String,
    takenNames: List<String>,
    onDelete: () -> Unit,
    onSave: (name: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.loudColors
    val state = rememberTextFieldState(name)
    val focus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    fun save() {
        val newName = state.text.trim().toString()
        if (newName.isEmpty() || newName in takenNames) {
            focus.requestFocus()
        } else {
            focusManager.clearFocus()
            onSave(newName)
        }
    }

    Panel(colors.sheetRow, padding = 12.dp, modifier) {
        val label = stringResource(Res.string.deck_nameLabel)
        val selectionColors = TextSelectionColors(handleColor = colors.selected, backgroundColor = colors.selected.copy(alpha = 0.35F))
        CompositionLocalProvider(LocalTextSelectionColors provides selectionColors) {
            BasicTextField(
                state = state,
                modifier = Modifier.fillMaxWidth().focusRequester(focus).semantics { contentDescription = label },
                inputTransformation = remember(name) { limitedTo(MAX_NAME_LENGTH, name) },
                textStyle = loudType.deckRow.copy(color = colors.onTable, fontSize = 24.sp),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                onKeyboardAction = { save() },
                lineLimits = TextFieldLineLimits.SingleLine,
                cursorBrush = SolidColor(colors.onTable),
                decorator = { field ->
                    Box(
                        Modifier
                            .background(colors.sheet, RoundedCornerShape(14.dp))
                            .heightIn(min = 52.dp)
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) { field() }
                },
            )
        }
        PanelButtons {
            PanelButton(stringResource(Res.string.deck_buttonDelete), colors.onTable, outline = colors.outline, onClick = onDelete)
            PanelButton(stringResource(Res.string.deck_buttonSaveName), colors.onSelected, container = colors.selected, onClick = ::save)
        }
    }
}

/** Asks once more, because the cards can't come back. */
@Composable
internal fun DeleteDeck(name: String, onKeep: () -> Unit, onDelete: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.loudColors
    Panel(colors.delete, padding = 16.dp, modifier) {
        Column(Modifier.semantics { liveRegion = LiveRegionMode.Polite }, Arrangement.spacedBy(10.dp)) {
            Text(
                text = stringResource(Res.string.deck_deleteTitle, name),
                color = colors.onDelete,
                style = loudType.deckRow.copy(fontSize = 24.sp),
            )
            Text(
                text = stringResource(Res.string.deck_deleteDescription),
                color = colors.onDelete,
                style = loudType.settingsRow.copy(fontSize = 15.sp),
            )
        }
        PanelButtons {
            PanelButton(stringResource(Res.string.deck_deleteCancel), colors.onDelete, outline = colors.onDelete, onClick = onKeep)
            PanelButton(stringResource(Res.string.deck_deleteConfirm), colors.deleteButtonText, container = colors.onDelete, onClick = onDelete)
        }
    }
}
