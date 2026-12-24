package com.delacrixmorgan.kingscup.ui.component.loud

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.width
import com.delacrixmorgan.kingscup.theme.color.loudColors
import com.delacrixmorgan.kingscup.theme.loudType
import com.delacrixmorgan.kingscup.ui.adaptive.Fold
import com.delacrixmorgan.kingscup.ui.adaptive.cameraInsets
import kingscup.composeapp.generated.resources.Res
import kingscup.composeapp.generated.resources.deck_buttonClose
import kingscup.composeapp.generated.resources.ic_back
import kingscup.composeapp.generated.resources.ic_close
import kingscup.composeapp.generated.resources.settings_buttonBack
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.stringResource

/**
 * Where the sheets are: the whole screen on phones, the flat half of a half-open one, and a panel over the table on
 * anything bigger.
 *
 * @property scale From the sizes of the design to those on the screen.
 * @property isTwoColumns A low sheet uses its width instead.
 */
@Immutable
internal data class SheetPlacement(val bounds: DpRect, val scale: Float, val kind: SheetKind) {
    val isTwoColumns: Boolean = bounds.height / scale < 600.dp && bounds.width / scale >= 560.dp

    companion object {
        /** @param isTyping The keyboard covers the flat half, so on a half-open phone the sheet moves to the standing one. */
        fun of(screen: DpSize, fold: Fold?, isTyping: Boolean): SheetPlacement {
            val whole = DpRect(DpOffset.Zero, screen)
            return when {
                fold != null && fold.dividesWindow(screen.height) -> {
                    val half = if (isTyping) whole.copy(bottom = fold.top) else whole.copy(top = fold.bottom + 14.dp)
                    // A little bigger than on a phone, as long as changing a card still fits without scrolling
                    val scale = (half.height / EditCardHeight).coerceIn(1F, 1.05F)
                    SheetPlacement(half, minOf(screen.width / 360.dp, scale), SheetKind.Half)
                }
                min(screen.width, screen.height) > 560.dp -> panel(screen)
                // Drawn for a phone that is 360 wide. Narrower ones, such as a closed foldable, show it a little smaller.
                else -> SheetPlacement(whole, scale = minOf(screen.width / 360.dp, 1F), SheetKind.WholeScreen)
            }
        }

        /** In two columns, with a description of up to three lines. */
        private val EditCardHeight = 332.dp

        private fun panel(screen: DpSize): SheetPlacement {
            val scale = if (max(screen.width, screen.height) > 1_000.dp) 1.4F else 1.1F
            val height = min(screen.height - 70.dp, 740.dp * scale)
            val width = min(screen.width - 70.dp, (if (height / scale < 600.dp) 720.dp else 440.dp) * scale)
            val topLeft = DpOffset((screen.width - width) / 2, (screen.height - height) / 2)
            return SheetPlacement(DpRect(topLeft, DpSize(width, height)), scale, SheetKind.Panel)
        }
    }
}

internal enum class SheetKind { WholeScreen, Half, Panel }

/**
 * Lies over the table, and keeps taps away from it.
 *
 * @param onTapOutside For a tap on the table beside it, except when that only hides the keyboard.
 * @param content Gets the space to stay clear of the camera, the system bars and the keyboard.
 */
@Composable
internal fun Sheet(placement: SheetPlacement, onTapOutside: () -> Unit, content: @Composable (SheetLayout) -> Unit) {
    val focusManager = LocalFocusManager.current
    val isTyping by rememberUpdatedState(isKeyboardOpen())
    val currentOnTapOutside by rememberUpdatedState(onTapOutside)
    BoxWithConstraints(
        Modifier.fillMaxSize().pointerInput(Unit) {
            detectTapGestures { if (isTyping) focusManager.clearFocus() else currentOnTapOutside() }
        },
        contentAlignment = AbsoluteAlignment.TopLeft,
    ) {
        val (bounds, scale) = placement
        val layout = sheetLayout(placement, screen = DpSize(maxWidth, maxHeight))
        val density = LocalDensity.current
        Box(
            Modifier
                .absoluteOffset(bounds.left, bounds.top)
                .size(bounds.width, bounds.height)
                .then(if (placement.kind == SheetKind.Panel) Modifier.clip(RoundedCornerShape(30.dp * scale)) else Modifier)
                .pointerInput(Unit) { detectTapGestures { focusManager.clearFocus() } } // Hides the keyboard
        ) {
            CompositionLocalProvider(LocalDensity provides Density(density.density * scale, density.fontScale)) { content(layout) }
        }
    }
}

/** A sheet without the table underneath. */
@Composable
internal fun SheetPreview(content: @Composable (SheetLayout) -> Unit) {
    BoxWithConstraints { Sheet(SheetPlacement.of(DpSize(maxWidth, maxHeight), fold = null, isTyping = false), {}, content) }
}

@Composable
internal fun isKeyboardOpen(): Boolean {
    val keyboard = WindowInsets.ime
    val density = LocalDensity.current
    return remember(keyboard, density) { derivedStateOf { keyboard.getBottom(density) > 0 } }.value
}

/** Only the part of the insets that reaches into the sheet, in the sizes of the design. */
@Composable
private fun sheetLayout(placement: SheetPlacement, screen: DpSize): SheetLayout {
    val (bounds, scale) = placement
    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    val insets = WindowInsets.safeDrawing.union(cameraInsets())
    return with(density) {
        fun inside(inset: Int, distance: Dp): Dp = (inset.toDp() - distance).coerceAtLeast(0.dp) / scale
        val left = inside(insets.getLeft(density, direction), bounds.left)
        val right = inside(insets.getRight(density, direction), screen.width - bounds.right)
        SheetLayout(
            start = if (direction == LayoutDirection.Ltr) left else right,
            top = (inside(insets.getTop(density), bounds.top) + 8.dp).coerceAtLeast(if (placement.isTwoColumns) 16.dp else 24.dp),
            end = if (direction == LayoutDirection.Ltr) right else left,
            // In two columns the lists run off the edge, which shows that there is more
            bottom = inside(insets.getBottom(density), screen.height - bounds.bottom).coerceAtLeast(if (placement.isTwoColumns) 0.dp else 18.dp),
            isTwoColumns = placement.isTwoColumns,
        )
    }
}

/**
 * How to arrange what is on a sheet.
 *
 * @property start What to stay clear of, as are [top], [end] and [bottom].
 */
@Immutable
internal data class SheetLayout(val start: Dp, val top: Dp, val end: Dp, val bottom: Dp, val isTwoColumns: Boolean) {
    /** Between the edge of the sheet and what is on it. */
    val margin: Dp get() = if (isTwoColumns) 24.dp else SheetMargin

    /** Between the parts of the sheet. */
    val gap: Dp get() = if (isTwoColumns) 10.dp else 12.dp
}

internal fun Modifier.padding(layout: SheetLayout): Modifier =
    padding(start = layout.start, top = layout.top, end = layout.end, bottom = layout.bottom)

/** Between the edge of a sheet and what is on it. */
internal val SheetMargin = 18.dp

/** For a sheet that was opened from another one. @param onClose Goes to the table. Leave it out when there is no table underneath. */
@Composable
internal fun SheetHeader(title: String, onBack: () -> Unit, modifier: Modifier = Modifier, onClose: (() -> Unit)? = null) {
    Row(modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        SheetButton(Res.drawable.ic_back, stringResource(Res.string.settings_buttonBack), onBack, Modifier.mirroredInRtl())
        OneLineText(
            text = title,
            style = loudType.sheetTitle.copy(textAlign = TextAlign.Center),
            color = MaterialTheme.loudColors.onTable,
            modifier = Modifier.weight(1F).semantics { heading() },
        )
        if (onClose != null) {
            SheetButton(Res.drawable.ic_close, stringResource(Res.string.deck_buttonClose), onClose)
        } else {
            Spacer(Modifier.size(48.dp)) // Keeps the title in the middle
        }
    }
}

@Composable
internal fun SheetButton(icon: DrawableResource, contentDescription: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    RoundIconButton(
        icon = icon,
        contentDescription = contentDescription,
        containerColor = MaterialTheme.loudColors.sheetRow,
        contentColor = MaterialTheme.loudColors.onTable,
        onClick = onClick,
        modifier = modifier,
    )
}

/** For arrows, which point the other way in Hebrew and Persian. */
@Composable
internal fun Modifier.mirroredInRtl(): Modifier =
    if (LocalLayoutDirection.current == LayoutDirection.Rtl) scale(scaleX = -1F, scaleY = 1F) else this
