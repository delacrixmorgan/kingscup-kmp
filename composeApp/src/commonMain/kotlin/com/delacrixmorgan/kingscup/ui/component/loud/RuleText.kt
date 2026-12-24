package com.delacrixmorgan.kingscup.ui.component.loud

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import com.delacrixmorgan.kingscup.data.card.model.BuiltInRule
import com.delacrixmorgan.kingscup.data.card.model.CustomRule
import com.delacrixmorgan.kingscup.data.card.model.Rule
import kingscup.composeapp.generated.resources.Res
import kingscup.composeapp.generated.resources.card_buttonGameOver
import kingscup.composeapp.generated.resources.rules_kingGameOverDescription
import org.jetbrains.compose.resources.stringResource

/** A rule in the words that appear on the card. */
@Immutable
data class RuleText(val emoji: String, val label: String, val description: String)

/** Built-in rules follow the app's language, and typed ones stay as typed. */
@Composable
fun Rule.text(): RuleText = when (this) {
    is BuiltInRule -> RuleText(
        emoji = stringResource(emoji),
        label = stringResource(label).trim(),
        description = stringResource(description).trim(),
    )
    is CustomRule -> RuleText(emoji = emoji, label = label, description = description)
}

/** What the last King says, whatever its rule is. */
@Composable
fun Rule.gameOverText(): RuleText = text().copy(
    label = stringResource(Res.string.card_buttonGameOver),
    description = stringResource(Res.string.rules_kingGameOverDescription),
)
