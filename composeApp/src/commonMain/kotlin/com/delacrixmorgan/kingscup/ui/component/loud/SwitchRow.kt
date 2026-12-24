package com.delacrixmorgan.kingscup.ui.component.loud

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.delacrixmorgan.kingscup.theme.color.loudColors
import com.delacrixmorgan.kingscup.theme.loudType
import com.delacrixmorgan.kingscup.ui.keyboard.focusRing

/** A row on a sheet that turns something on or off. */
@Composable
internal fun SwitchRow(
    title: String,
    description: String,
    isOn: Boolean,
    onSwitch: (Boolean) -> Unit,
    titleStyle: TextStyle = loudType.settingsRow,
) {
    val colors = MaterialTheme.loudColors
    Row(
        Modifier
            .fillMaxWidth()
            .focusRing(RectangleShape)
            .background(colors.sheetRow)
            .toggleable(isOn, role = Role.Switch, onValueChange = onSwitch)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1F), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = colors.onTable, style = titleStyle)
            Text(description, color = colors.onTable, style = loudType.small)
        }
        val trackColor by animateColorAsState(if (isOn) colors.switchOn else colors.outline)
        val thumbOffset by animateDpAsState(if (isOn) 28.dp else 4.dp)
        Box(Modifier.size(58.dp, 34.dp).clip(CircleShape).background(trackColor), contentAlignment = Alignment.CenterStart) {
            Box(Modifier.offset { IntOffset(thumbOffset.roundToPx(), 0) }.size(26.dp).background(Color.White, CircleShape))
        }
    }
}
