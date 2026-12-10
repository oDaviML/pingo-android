package com.pingo.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pingo.core.designsystem.icon.PingoIcons
import com.pingo.core.designsystem.theme.PingoRadius
import com.pingo.core.designsystem.theme.PingoSpacing
import com.pingo.core.designsystem.theme.PingoTheme

@Composable
fun PingoDeficitAlertCard(title: String, subtitle: String, amountFormatted: String, modifier: Modifier = Modifier) {
    val colors = PingoTheme.colors
    val shape = RoundedCornerShape(18.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(color = colors.expenseContainer, shape = shape)
            .border(width = 1.dp, color = colors.expense, shape = shape)
            .padding(horizontal = PingoSpacing.md, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(PingoSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(38.dp)
                .background(color = colors.expense, shape = RoundedCornerShape(PingoRadius.full)),
        )
        Box(
            modifier = Modifier
                .size(38.dp)
                .background(color = colors.expense, shape = RoundedCornerShape(PingoRadius.md)),
            contentAlignment = Alignment.Center,
        ) {
            PingoIcon(
                imageVector = PingoIcons.TriangleAlert,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = colors.onPrimary,
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            PingoText(text = title, style = PingoTheme.typography.bodyStrong, color = colors.expense, maxLines = 1)
            PingoText(text = subtitle, style = PingoTheme.typography.caption, color = colors.onBackground, maxLines = 1)
        }
        PingoText(text = amountFormatted, style = PingoTheme.typography.title, color = colors.expense, maxLines = 1)
    }
}
