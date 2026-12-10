package com.pingo.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pingo.core.designsystem.theme.PingoRadius
import com.pingo.core.designsystem.theme.PingoSpacing
import com.pingo.core.designsystem.theme.PingoTheme

@Suppress("LongParameterList")
@Composable
fun PingoVoucherSplitRow(
    badge: String,
    title: String,
    currentBalanceText: String,
    afterBalanceText: String,
    hasAllocation: Boolean,
    valueReais: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PingoTheme.colors
    val shape = RoundedCornerShape(PingoRadius.lg)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(color = colors.surface, shape = shape)
            .border(width = 1.dp, color = if (hasAllocation) colors.primary else colors.outlineVariant, shape = shape)
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(PingoSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        VoucherBadgeBox(badge = badge, hasAllocation = hasAllocation)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            PingoText(text = title, style = PingoTheme.typography.bodyStrong, color = colors.onBackground)
            PingoText(text = currentBalanceText, style = PingoTheme.typography.caption, color = colors.onSurfaceVariant)
            PingoText(
                text = afterBalanceText,
                style = PingoTheme.typography.labelSmall,
                color = if (hasAllocation) colors.income else colors.onSurfaceVariant,
            )
        }
        PingoCurrencyField(
            value = valueReais,
            onValueChange = onValueChange,
            label = "Valor",
            modifier = Modifier.width(124.dp),
        )
    }
}

@Composable
private fun VoucherBadgeBox(badge: String, hasAllocation: Boolean) {
    val colors = PingoTheme.colors
    Box(
        modifier = Modifier
            .size(40.dp)
            .background(
                color = if (hasAllocation) colors.primaryContainer else colors.surfaceVariant,
                shape = RoundedCornerShape(PingoRadius.md),
            ),
        contentAlignment = Alignment.Center,
    ) {
        PingoText(
            text = badge,
            style = PingoTheme.typography.label,
            color = if (hasAllocation) colors.onPrimaryContainer else colors.onSurfaceVariant,
        )
    }
}
