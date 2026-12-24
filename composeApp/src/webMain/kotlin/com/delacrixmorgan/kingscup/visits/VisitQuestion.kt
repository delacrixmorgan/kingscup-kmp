package com.delacrixmorgan.kingscup.visits

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.delacrixmorgan.kingscup.theme.color.loudColors
import com.delacrixmorgan.kingscup.theme.loudType
import com.delacrixmorgan.kingscup.ui.component.loud.isKeyboardOpen
import com.delacrixmorgan.kingscup.ui.keyboard.focusRing
import com.delacrixmorgan.kingscup.ui.settings.SettingsLinks
import kingscup.composeapp.generated.resources.Res
import kingscup.composeapp.generated.resources.settings_privacyPolicyLabel
import kingscup.composeapp.generated.resources.visits_buttonNo
import kingscup.composeapp.generated.resources.visits_buttonYes
import kingscup.composeapp.generated.resources.visits_description
import kingscup.composeapp.generated.resources.visits_title
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** Puts the question below the [game], which gets a bit lower until someone answers. So it never covers a card. */
@Composable
internal fun WithVisitQuestion(viewModel: VisitQuestionViewModel = koinViewModel(), game: @Composable () -> Unit) {
    val isAsking by viewModel.isAsking.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1F)) { game() }
        if (isAsking && !isKeyboardOpen()) VisitQuestion(onAnswer = viewModel::answer)
    }
}

@Composable
private fun VisitQuestion(onAnswer: (countsVisits: Boolean) -> Unit) {
    val colors = MaterialTheme.loudColors
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .background(colors.sheet)
            .drawBehind { drawRect(colors.sheetRow, size = Size(size.width, 1.5.dp.toPx())) }
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)),
        contentAlignment = Alignment.Center,
    ) {
        if (maxWidth >= 720.dp) {
            Row(
                Modifier.widthIn(max = 1_200.dp).fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp),
                Arrangement.spacedBy(24.dp),
                Alignment.CenterVertically,
            ) {
                QuestionText(Modifier.weight(1F))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Answers(onAnswer, Modifier.widthIn(min = 120.dp)) }
            }
        } else {
            Column(Modifier.padding(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 16.dp), Arrangement.spacedBy(12.dp)) {
                QuestionText()
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Answers(onAnswer, Modifier.weight(1F)) }
            }
        }
    }
}

@Composable
private fun QuestionText(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.loudColors
    val linkStyle = SpanStyle(fontWeight = FontWeight.Bold, textDecoration = TextDecoration.Underline)
    val description = stringResource(Res.string.visits_description)
    val privacyPolicy = stringResource(Res.string.settings_privacyPolicyLabel)
    Column(modifier, Arrangement.spacedBy(2.dp)) {
        Text(stringResource(Res.string.visits_title), Modifier.semantics { heading() }, colors.onTable, style = loudType.settingsRow)
        Text(
            text = buildAnnotatedString {
                append("$description ")
                withLink(LinkAnnotation.Url(SettingsLinks.PRIVACY_POLICY, TextLinkStyles(linkStyle))) { append(privacyPolicy) }
            },
            color = colors.onTable,
            style = loudType.small,
        )
    }
}

/** Both look the same, so neither is easier to choose. */
@Composable
private fun Answers(onAnswer: (countsVisits: Boolean) -> Unit, buttonModifier: Modifier) {
    AnswerButton(stringResource(Res.string.visits_buttonNo), onClick = { onAnswer(false) }, buttonModifier)
    AnswerButton(stringResource(Res.string.visits_buttonYes), onClick = { onAnswer(true) }, buttonModifier)
}

@Composable
private fun AnswerButton(text: String, onClick: () -> Unit, modifier: Modifier) {
    val colors = MaterialTheme.loudColors
    Box(
        modifier
            .focusRing(CircleShape)
            .clip(CircleShape)
            .background(colors.sheetRow)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 18.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = colors.onTable, textAlign = TextAlign.Center, style = loudType.button.copy(fontSize = 19.sp))
    }
}
