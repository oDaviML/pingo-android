@file:Suppress("MatchingDeclarationName")

package com.pingo.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pingo.core.designsystem.icon.PingoIcons
import com.pingo.core.designsystem.theme.PingoSpacing
import com.pingo.core.designsystem.theme.PingoTheme

@Immutable
data class PingoPaymentMethodOption(
    val id: String?,
    val label: String,
    val subtitle: String,
    val icon: ImageVector,
    val testTag: String? = null,
)

@Composable
fun PingoPaymentMethodSelector(
    options: List<PingoPaymentMethodOption>,
    selectedId: String?,
    onSelect: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(PingoSpacing.sm),
    ) {
        options.forEach { option ->
            val isSelected = option.id == selectedId
            PaymentMethodTile(
                option = option,
                selected = isSelected,
                onClick = { onSelect(option.id) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun PaymentMethodTile(option: PingoPaymentMethodOption, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = PingoTheme.colors
    val shape = RoundedCornerShape(14.dp)
    val bg = if (selected) colors.primaryContainer else colors.surface
    val borderColor = if (selected) colors.primary else colors.outlineVariant
    val borderWidth = if (selected) 1.5.dp else 1.dp
    val titleColor = if (selected) colors.onPrimaryContainer else colors.onBackground
    val subColor = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant
    val iconTint = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant
    val tagMod = option.testTag?.let { Modifier.testTag(it) } ?: Modifier

    Column(
        modifier = modifier
            .then(tagMod)
            .clip(shape)
            .background(color = bg, shape = shape)
            .border(width = borderWidth, color = borderColor, shape = shape)
            .semantics { this.selected = selected }
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        PaymentMethodTileTop(icon = option.icon, iconTint = iconTint, selected = selected)
        PingoText(
            text = option.label,
            style = PingoTheme.typography.label,
            color = titleColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        PingoText(
            text = option.subtitle,
            style = PingoTheme.typography.caption,
            color = subColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun PaymentMethodTileTop(icon: ImageVector, iconTint: androidx.compose.ui.graphics.Color, selected: Boolean) {
    val colors = PingoTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PingoIcon(imageVector = icon, contentDescription = null, modifier = Modifier.size(20.dp), tint = iconTint)
        if (selected) {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .background(color = colors.primary, shape = CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                PingoIcon(
                    imageVector = PingoIcons.Check,
                    contentDescription = null,
                    modifier = Modifier.size(12.dp),
                    tint = colors.onPrimary,
                )
            }
        }
    }
}
