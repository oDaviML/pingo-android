package com.pingo.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.pingo.core.designsystem.icon.PingoIcons
import com.pingo.core.designsystem.theme.PingoRadius
import com.pingo.core.designsystem.theme.PingoSpacing
import com.pingo.core.designsystem.theme.PingoTheme

@Suppress("LongParameterList")
@Composable
fun PingoUpdateModal(
    title: String,
    versionSubtitle: String,
    changelogItems: List<String>,
    primaryLabel: String,
    secondaryLabel: String,
    onPrimaryClick: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    primaryLoading: Boolean = false,
    progressFraction: Float? = null,
    statusMessage: String? = null,
) {
    val colors = PingoTheme.colors
    val interactionSource = remember { MutableInteractionSource() }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.scrim)
                .clickable(interactionSource = interactionSource, indication = null, onClick = onDismiss)
                .padding(PingoSpacing.xxl),
            contentAlignment = Alignment.Center,
        ) {
            UpdateModalCard(
                title = title,
                versionSubtitle = versionSubtitle,
                changelogItems = changelogItems,
                primaryLabel = primaryLabel,
                secondaryLabel = secondaryLabel,
                primaryLoading = primaryLoading,
                progressFraction = progressFraction,
                statusMessage = statusMessage,
                onPrimaryClick = onPrimaryClick,
                onDismiss = onDismiss,
                modifier = modifier,
            )
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun UpdateModalCard(
    title: String,
    versionSubtitle: String,
    changelogItems: List<String>,
    primaryLabel: String,
    secondaryLabel: String,
    primaryLoading: Boolean,
    progressFraction: Float?,
    statusMessage: String?,
    onPrimaryClick: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PingoTheme.colors
    val cardShape = RoundedCornerShape(PingoRadius.xxl)
    val interactionSource = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .pingoElevation(level = PingoElevationLevel.Level3, shape = cardShape)
            .background(color = colors.surfaceElevated, shape = cardShape)
            .clickable(interactionSource = interactionSource, indication = null, onClick = {})
            .padding(PingoSpacing.xxl),
        verticalArrangement = Arrangement.spacedBy(PingoSpacing.lg),
    ) {
        UpdateModalHeader(title = title, versionSubtitle = versionSubtitle)
        if (changelogItems.isNotEmpty()) UpdateChangelogBox(items = changelogItems)
        if (progressFraction != null) PingoLinearProgress(progress = progressFraction)
        if (!statusMessage.isNullOrBlank()) {
            PingoText(text = statusMessage, style = PingoTheme.typography.caption, color = colors.onSurfaceVariant)
        }
        UpdateModalActions(secondaryLabel, primaryLabel, primaryLoading, onDismiss, onPrimaryClick)
    }
}

@Composable
private fun UpdateModalHeader(title: String, versionSubtitle: String) {
    val colors = PingoTheme.colors
    Row(horizontalArrangement = Arrangement.spacedBy(PingoSpacing.md), verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .background(color = colors.primaryContainer, shape = RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center,
        ) {
            PingoIcon(
                imageVector = PingoIcons.Sparkles,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
                tint = colors.onPrimaryContainer,
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            PingoText(text = title, style = PingoTheme.typography.title, color = colors.onBackground)
            PingoText(text = versionSubtitle, style = PingoTheme.typography.caption, color = colors.primary)
        }
    }
}

@Composable
private fun UpdateChangelogBox(items: List<String>) {
    val colors = PingoTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(color = colors.surfaceVariant, shape = RoundedCornerShape(14.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(PingoSpacing.sm),
    ) {
        PingoText(text = "O que mudou:", style = PingoTheme.typography.labelSmall, color = colors.onSurfaceVariant)
        items.forEach { item ->
            PingoText(text = "• $item", style = PingoTheme.typography.bodySmall, color = colors.onBackground)
        }
    }
}

@Composable
private fun UpdateModalActions(
    secondaryLabel: String,
    primaryLabel: String,
    primaryLoading: Boolean,
    onDismiss: () -> Unit,
    onPrimaryClick: () -> Unit,
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(PingoSpacing.sm)) {
        PingoButton(
            text = secondaryLabel,
            onClick = onDismiss,
            type = PingoButtonType.Outline,
            modifier = Modifier.weight(1f),
        )
        PingoButton(
            text = primaryLabel,
            onClick = onPrimaryClick,
            type = PingoButtonType.Primary,
            loading = primaryLoading,
            enabled = !primaryLoading,
            modifier = Modifier.weight(1f),
        )
    }
}
