package com.delacrixmorgan.kingscup.ui.component.loud

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.delacrixmorgan.kingscup.theme.color.Tones
import com.delacrixmorgan.kingscup.theme.loudType
import com.delacrixmorgan.kingscup.ui.adaptive.Fold
import com.delacrixmorgan.kingscup.ui.adaptive.currentFold
import com.delacrixmorgan.kingscup.ui.component.AnimatedEmoji
import com.delacrixmorgan.kingscup.ui.keyboard.focusRing
import com.delacrixmorgan.kingscup.ui.motion.isMotionReduced
import com.delacrixmorgan.kingscup.ui.motion.withMotion

/**
 * @property content The text, and the main button.
 * @property onMainButton The text on the main button.
 * @property otherButton Behind the other button, which has the colour of the [content] as its text.
 */
@Immutable
internal data class CardDialogColors(val tones: Tones, val content: Color, val onMainButton: Color, val otherButton: Color)

/**
 * A question or a message, on a card that lands in the middle of the screen. A low screen has the emoji beside the text, and
 * a half-open phone the card on its flat half.
 *
 * @param onDismiss For going back and for a tap beside the card.
 * @param onOtherButton Leave it out when the other button has the safe choice as well.
 */
@Composable
internal fun CardDialog(
    emoji: String,
    title: String,
    description: String,
    mainButton: String,
    otherButton: String,
    colors: CardDialogColors,
    onMainButton: () -> Unit,
    onDismiss: () -> Unit,
    onOtherButton: () -> Unit = onDismiss,
    descriptionContainer: @Composable (text: @Composable () -> Unit) -> Unit = { it() },
    fold: Fold? = currentFold(),
) {
    val density = LocalDensity.current
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        CompositionLocalProvider(LocalDensity provides density) { // As large as the sheet, also on a tablet
            BoxWithConstraints(
                Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { currentOnDismiss() } },
                contentAlignment = Alignment.Center,
            ) {
                val top = if (fold != null && fold.dividesWindow(maxHeight)) fold.bottom else 0.dp
                val isLow = maxHeight - top < LowScreen
                val isWide = isLow && maxWidth >= WideCardWidth
                Box(Modifier.fillMaxSize().padding(top = top).padding(ScreenMargin), Alignment.Center) {
                    Column(
                        Modifier
                            .landing()
                            .widthIn(max = if (isWide) WideCardWidth else CardWidth)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(30.dp))
                            .loudBackground(colors.tones)
                            .pointerInput(Unit) { detectTapGestures {} } // Not beside the card
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(20.dp),
                    ) {
                        val text: @Composable ColumnScope.() -> Unit = {
                            Text(title, Modifier.semantics { heading() }, color = colors.content, style = loudType.sheetTitle)
                            descriptionContainer { Text(description, color = colors.content, style = loudType.settingsRow) }
                        }
                        // Only the text scrolls, so the buttons are there with large text as well
                        val textModifier = Modifier.weight(1F, fill = false).verticalScroll(rememberScrollState())
                        if (isWide) {
                            Row(textModifier, Arrangement.spacedBy(20.dp), Alignment.CenterVertically) {
                                DialogEmoji(emoji, size = 88.dp)
                                Column(Modifier.weight(1F), Arrangement.spacedBy(8.dp), content = text)
                            }
                            PanelButtons {
                                OtherButton(otherButton, colors, minHeight = MainButtonHeight, onOtherButton)
                                MainButton(mainButton, colors, onMainButton)
                            }
                        } else {
                            Column(textModifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                                DialogEmoji(
                                    emoji = emoji,
                                    size = if (isLow) 72.dp else 112.dp,
                                    modifier = Modifier.align(Alignment.CenterHorizontally).padding(vertical = if (isLow) 0.dp else 8.dp),
                                )
                                text()
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                MainButton(mainButton, colors, onMainButton)
                                OtherButton(otherButton, colors, minHeight = 48.dp, onOtherButton)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Put down on the table a little askew, and then straight. With reduced motion it is there at once. */
@Composable
private fun Modifier.landing(): Modifier {
    val isPreview = LocalInspectionMode.current
    val progress = remember { Animatable(if (isPreview) 1F else 0F) }
    val isMotionReduced = isMotionReduced()
    LaunchedEffect(progress) {
        withMotion(isMotionReduced) { progress.animateTo(1F, spring(dampingRatio = 0.62F, stiffness = Spring.StiffnessMediumLow)) }
    }
    return graphicsLayer {
        val scale = lerp(0.86F, 1F, progress.value)
        scaleX = scale
        scaleY = scale
        rotationZ = lerp(-5F, 0F, progress.value)
    }
}

@Composable
private fun DialogEmoji(emoji: String, size: Dp, modifier: Modifier = Modifier) {
    Box(modifier.clearAndSetSemantics {}) { AnimatedEmoji(emoji, size, iterations = 1) }
}

@Composable
private fun MainButton(text: String, colors: CardDialogColors, onClick: () -> Unit) =
    DialogButton(text, colors.onMainButton, container = colors.content, minHeight = MainButtonHeight, loudType.button, onClick)

@Composable
private fun OtherButton(text: String, colors: CardDialogColors, minHeight: Dp, onClick: () -> Unit) =
    DialogButton(text, colors.content, container = colors.otherButton, minHeight, loudType.settingsRow, onClick)

@Composable
private fun DialogButton(text: String, color: Color, container: Color, minHeight: Dp, style: TextStyle, onClick: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .focusRing(CircleShape)
            .clip(CircleShape)
            .background(container)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = minHeight)
            .padding(horizontal = 18.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = color, textAlign = TextAlign.Center, style = style)
    }
}

private val CardWidth = 320.dp
private val WideCardWidth = 560.dp
private val ScreenMargin = 20.dp
private val MainButtonHeight = 56.dp

/** Lower than this, there is little room for the emoji above the text. */
private val LowScreen = 460.dp
