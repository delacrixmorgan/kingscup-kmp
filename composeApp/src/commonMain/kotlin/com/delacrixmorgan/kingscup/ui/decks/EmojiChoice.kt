package com.delacrixmorgan.kingscup.ui.decks

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.delacrixmorgan.kingscup.theme.color.CardColors
import com.delacrixmorgan.kingscup.ui.component.StillEmoji
import com.delacrixmorgan.kingscup.ui.component.animatedEmoji
import com.delacrixmorgan.kingscup.ui.component.loud.choice
import com.delacrixmorgan.kingscup.ui.component.loud.describe
import com.delacrixmorgan.kingscup.ui.component.loud.hiddenFromScreenReader
import com.delacrixmorgan.kingscup.ui.keyboard.focusRing
import kingscup.composeapp.generated.resources.Res
import kingscup.composeapp.generated.resources.editCard_buttonEmoji
import kingscup.composeapp.generated.resources.ic_edit
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** The emoji a card has now. It opens and closes the [EmojiGrid]. */
@Composable
internal fun EmojiButton(emoji: String, colors: CardColors, size: Dp, onClick: () -> Unit) {
    val label = stringResource(Res.string.editCard_buttonEmoji)
    Box {
        Box(
            Modifier
                .size(size)
                .focusRing(CircleShape)
                .clip(CircleShape)
                .background(colors.field)
                .clickable(role = Role.Button, onClick = onClick)
                .semantics { describe(label, state = emoji) },
            contentAlignment = Alignment.Center,
        ) {
            Emoji(emoji, size = size * 0.54F, Modifier.hiddenFromScreenReader())
        }
        Box(
            Modifier.align(Alignment.BottomEnd).offset(3.dp, 3.dp).size(32.dp).background(colors.content, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(Res.drawable.ic_edit), contentDescription = null, Modifier.size(18.dp), tint = colors.tones.upper)
        }
    }
}

/** Every emoji that moves on a card. */
@Composable
internal fun EmojiGrid(selected: String, colors: CardColors, onPick: (String) -> Unit) {
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        animatedEmoji.chunked(COLUMNS).forEach { row ->
            Row(Modifier.fillMaxWidth()) {
                row.forEach { emoji ->
                    val isSelected = emoji == selected
                    Box(Modifier.weight(1F), contentAlignment = Alignment.Center) {
                        Box(
                            Modifier
                                .size(48.dp)
                                .focusRing(CircleShape)
                                .clip(CircleShape)
                                .then(if (isSelected) Modifier.background(colors.content) else Modifier)
                                .selectable(isSelected, role = Role.RadioButton) { onPick(emoji) }
                                .choice(isSelected),
                            contentAlignment = Alignment.Center,
                        ) {
                            Emoji(emoji, size = 29.dp)
                        }
                    }
                }
            }
        }
    }
}

/** Stays the same size when the phone has larger text, as its circle does too. */
@Composable
private fun Emoji(emoji: String, size: Dp, modifier: Modifier = Modifier) {
    StillEmoji(emoji, fontSize = with(LocalDensity.current) { size.toSp() }, modifier)
}

private const val COLUMNS = 6
