package com.delacrixmorgan.kingscup.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.LinearGradientShader
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.delacrixmorgan.kingscup.data.preferences.model.ThemePreference
import com.delacrixmorgan.kingscup.theme.color.LoudColors
import com.delacrixmorgan.kingscup.theme.color.Tones
import com.delacrixmorgan.kingscup.theme.color.loudColors
import com.delacrixmorgan.kingscup.theme.loudType
import com.delacrixmorgan.kingscup.ui.component.loud.OneLineText
import com.delacrixmorgan.kingscup.ui.component.loud.choice
import com.delacrixmorgan.kingscup.ui.keyboard.focusRing
import kingscup.composeapp.generated.resources.Res
import kingscup.composeapp.generated.resources.ic_check
import kingscup.composeapp.generated.resources.settings_themeDark
import kingscup.composeapp.generated.resources.settings_themeLight
import kingscup.composeapp.generated.resources.settings_themeSystem
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** A small picture of each theme to choose from. @param selected Null as long as it isn't known. */
@Composable
internal fun ThemeTiles(selected: ThemePreference?, onSelect: (ThemePreference) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ThemePreference.entries.forEach { theme ->
            ThemeTile(theme, isSelected = theme == selected, onClick = { onSelect(theme) })
        }
    }
}

@Composable
private fun RowScope.ThemeTile(theme: ThemePreference, isSelected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.loudColors
    val radius = 20.dp
    val outline = if (isSelected) 4.dp else 1.5.dp
    val name = when (theme) {
        ThemePreference.System -> Res.string.settings_themeSystem
        ThemePreference.Light -> Res.string.settings_themeLight
        ThemePreference.Dark -> Res.string.settings_themeDark
    }
    Box(
        Modifier
            .weight(1F)
            .height(78.dp)
            .focusRing(RoundedCornerShape(radius))
            .clip(RoundedCornerShape(radius))
            .selectable(isSelected, role = Role.RadioButton, onClick = onClick)
            .choice(isSelected)
            .background(if (isSelected) colors.selected else colors.outline)
            // The picture lies inside its outline, as its dark corners would show around a border on top of it
            .padding(outline)
            .clip(RoundedCornerShape(radius - outline))
            .background(theme.picture)
            .padding(start = 14.dp - outline, end = 10.dp - outline, bottom = 12.dp - outline),
        contentAlignment = Alignment.BottomStart,
    ) {
        OneLineText(stringResource(name), loudType.button.copy(fontSize = 19.sp), theme.pictureText)
        if (isSelected) {
            Icon(
                painter = painterResource(Res.drawable.ic_check),
                contentDescription = null, // A screen reader already says that it is selected
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 6.dp)
                    .size(22.dp)
                    .background(colors.selected, CircleShape)
                    .padding(4.dp),
                tint = colors.onSelected,
            )
        }
    }
}

/** The same in both themes, as they show what a theme looks like. */
private val ThemePreference.picture: SplitBrush
    get() = when (this) {
        ThemePreference.System -> SplitBrush(Tones(LoudColors.Light.table.upper, LoudColors.Dark.table.upper), degrees = 168F, at = 0.44F)
        ThemePreference.Light -> SplitBrush(Tones(LoudColors.Light.table.upper, LoudColors.Light.tableButton), degrees = 155F, at = 0.5F)
        ThemePreference.Dark -> SplitBrush(Tones(LoudColors.Dark.table.upper, LoudColors.Dark.club.tones.upper), degrees = 155F, at = 0.5F)
    }

private val ThemePreference.pictureText: Color
    get() = if (this == ThemePreference.Light) LoudColors.Light.onTable else LoudColors.Dark.onTable

/** @property degrees Square to the split, clockwise from the top. @property at How far along that direction the second tone starts. */
private data class SplitBrush(val tones: Tones, val degrees: Float, val at: Float) : ShaderBrush() {
    override fun createShader(size: Size): Shader {
        val angle = degrees / 180F * PI.toFloat()
        val direction = Offset(sin(angle), -cos(angle))
        val reach = direction * ((size.width * abs(direction.x) + size.height * abs(direction.y)) / 2)
        val center = Offset(size.width / 2, size.height / 2)
        return LinearGradientShader(
            from = center - reach,
            to = center + reach,
            colors = listOf(tones.upper, tones.upper, tones.lower, tones.lower),
            colorStops = listOf(0F, at, at + 0.005F, 1F), // Not at the same place, which would leave a jagged edge
        )
    }
}
