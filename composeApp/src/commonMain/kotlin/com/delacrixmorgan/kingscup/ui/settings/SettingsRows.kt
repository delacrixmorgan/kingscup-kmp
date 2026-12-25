package com.delacrixmorgan.kingscup.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.delacrixmorgan.kingscup.data.preferences.model.LocalePreference
import com.delacrixmorgan.kingscup.theme.color.loudColors
import com.delacrixmorgan.kingscup.theme.loudType
import com.delacrixmorgan.kingscup.ui.component.loud.mirroredInRtl
import com.delacrixmorgan.kingscup.ui.keyboard.focusRing
import kingscup.composeapp.generated.resources.Res
import kingscup.composeapp.generated.resources.ic_external
import kingscup.composeapp.generated.resources.ic_forward
import kingscup.composeapp.generated.resources.settings_translatedBy
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** Rows that belong together, with a thin line of the sheet between them. */
@Composable
internal fun RowGroup(modifier: Modifier = Modifier, rows: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)), Arrangement.spacedBy(RowGap), content = rows)
}

/** A row that opens something. @param isExternal Outside the app, which its arrow shows. */
@Composable
internal fun LinkRow(
    title: String,
    onClick: () -> Unit,
    description: String? = null,
    emoji: String? = null,
    isExternal: Boolean = false,
) {
    val colors = MaterialTheme.loudColors
    SettingsRow(
        title = title,
        description = description,
        emoji = emoji,
        color = colors.onTable,
        modifier = Modifier.focusRing(RectangleShape).background(colors.sheetRow).clickable(role = Role.Button, onClick = onClick),
    ) {
        Icon(
            painter = painterResource(if (isExternal) Res.drawable.ic_external else Res.drawable.ic_forward),
            contentDescription = null,
            modifier = Modifier.size(20.dp).mirroredInRtl(),
            tint = colors.onTable.copy(alpha = 0.6F),
        )
    }
}

@Composable
internal fun SettingsRow(
    title: String,
    description: String?,
    emoji: String?,
    color: Color,
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit = {},
) {
    Row(
        modifier.fillMaxWidth().heightIn(min = 54.dp).padding(start = 18.dp, top = 8.dp, end = 14.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (emoji != null) Text(emoji, Modifier.clearAndSetSemantics {}, fontSize = 28.sp, maxLines = 1)
        Column(Modifier.weight(1F)) {
            Text(title, color = color, style = loudType.settingsRow)
            if (description != null) {
                Text(description, color = color.copy(alpha = 0.85F), style = loudType.small.copy(fontSize = 14.5.sp))
            }
        }
        trailing()
    }
}

/** Null for a translation that nobody has put their name to. */
@Composable
internal fun LocalePreference.credit(): String? = contributorName?.let { stringResource(Res.string.settings_translatedBy, it) }

internal val RowGap = 1.5.dp
