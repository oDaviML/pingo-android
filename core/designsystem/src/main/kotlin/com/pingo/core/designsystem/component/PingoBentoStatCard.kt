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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pingo.core.designsystem.theme.PingoRadius
import com.pingo.core.designsystem.theme.PingoSpacing
import com.pingo.core.designsystem.theme.PingoTheme

@Suppress("LongParameterList")
@Composable
fun PingoBentoStatCard(
    icon: ImageVector,
    iconTint: Color,
    iconContainer: Color,
    badgeText: String,
    badgeColor: Color,
    title: String,
    value: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    valueColor: Color = PingoTheme.colors.onBackground,
    progress: Float? = null,
    progressColor: Color = PingoTheme.colors.primary,
) {
    val colors = PingoTheme.colors
    val shape = RoundedCornerShape(PingoRadius.xl)

    Column(
        modifier = modifier
            .pingoElevation(level = PingoElevationLevel.Level1, shape = shape)
            .clip(shape)
            .background(color = colors.surface, shape = shape)
            .border(width = 1.dp, color = colors.outlineVariant, shape = shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(PingoSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        BentoCardHeader(
            icon = icon,
            iconTint = iconTint,
            iconContainer = iconContainer,
            badgeText = badgeText,
            badgeColor = badgeColor,
        )
        BentoCardValueBlock(title = title, value = value, valueColor = valueColor)
        if (progress != null) {
            PingoLinearProgress(progress = progress, color = progressColor, height = 5.dp)
        }
        PingoText(
            text = subtitle,
            style = PingoTheme.typography.caption,
            color = colors.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun BentoCardValueBlock(title: String, value: String, valueColor: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        PingoText(text = title, style = PingoTheme.typography.caption, color = PingoTheme.colors.onSurfaceVariant, maxLines = 1)
        PingoAutoSizeText(
            text = value,
            style = PingoTheme.typography.title.copy(fontFeatureSettings = "tnum"),
            color = valueColor,
            minFontSize = 14.sp,
            maxFontSize = 20.sp,
        )
    }
}

@Composable
private fun BentoCardHeader(icon: ImageVector, iconTint: Color, iconContainer: Color, badgeText: String, badgeColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .background(color = iconContainer, shape = RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
        ) {
            PingoIcon(imageVector = icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = iconTint)
        }
        PingoText(text = badgeText, style = PingoTheme.typography.labelSmall, color = badgeColor, maxLines = 1)
    }
}
