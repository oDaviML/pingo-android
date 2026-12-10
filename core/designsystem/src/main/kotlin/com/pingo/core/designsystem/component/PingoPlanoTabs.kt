package com.pingo.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pingo.core.designsystem.theme.PingoRadius
import com.pingo.core.designsystem.theme.PingoSpacing
import com.pingo.core.designsystem.theme.PingoTheme

@Composable
fun PingoPlanoTabs(tabs: List<String>, selectedIndex: Int, onSelectTab: (Int) -> Unit, modifier: Modifier = Modifier) {
    val colors = PingoTheme.colors
    val containerShape = RoundedCornerShape(14.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(color = colors.surfaceVariant, shape = containerShape)
            .padding(PingoSpacing.xs),
        horizontalArrangement = Arrangement.spacedBy(PingoSpacing.xs),
    ) {
        tabs.forEachIndexed { index, label ->
            val isSelected = index == selectedIndex
            val itemShape = RoundedCornerShape(10.dp)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 38.dp)
                    .then(if (isSelected) Modifier.pingoElevation(level = PingoElevationLevel.Level1, shape = itemShape) else Modifier)
                    .clip(itemShape)
                    .background(color = if (isSelected) colors.surface else Color.Transparent, shape = itemShape)
                    .semantics { selected = isSelected }
                    .clickable(role = Role.Tab, onClick = { onSelectTab(index) })
                    .padding(horizontal = PingoSpacing.sm, vertical = PingoSpacing.sm),
                contentAlignment = Alignment.Center,
            ) {
                PingoText(
                    text = label,
                    style = PingoTheme.typography.label,
                    color = if (isSelected) colors.primary else colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
