package com.pingo.core.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.vector.toPath
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pingo.core.designsystem.icon.PingoIcons
import com.pingo.core.designsystem.theme.PingoLayout
import com.pingo.core.designsystem.theme.PingoMotion
import com.pingo.core.designsystem.theme.PingoRadius
import com.pingo.core.designsystem.theme.PingoSpacing
import com.pingo.core.designsystem.theme.PingoTheme
import com.pingo.core.designsystem.theme.rememberReducedMotion

private const val DROP_FAB_PATH = "M26 0 C26 0 52 28 52 38 A26 26 0 1 1 0 38 C0 28 26 0 26 0 Z"

@Composable
fun PingoBottomBar(
    selecionada: AbaInferior,
    onSelecionar: (AbaInferior) -> Unit,
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") onNovo: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .pingoElevation(level = PingoElevationLevel.Level2, offsetY = (-4).dp)
            .background(PingoTheme.colors.surface),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(PingoTheme.colors.outlineVariant),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = PingoSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AbaInferior.entries.forEach { aba ->
                AbaItem(
                    aba = aba,
                    selecionada = aba == selecionada,
                    onClick = { onSelecionar(aba) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun AbaItem(aba: AbaInferior, selecionada: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val cores = PingoTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val hovered by interactionSource.collectIsHoveredAsState()

    Column(
        modifier = modifier
            .heightIn(min = PingoLayout.minTouchTarget)
            .testTag("aba-${aba.name}")
            .selectable(
                selected = selecionada,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            )
            .padding(top = 10.dp, bottom = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(PingoSpacing.xs),
    ) {
        AbaPill(aba = aba, selecionada = selecionada, highlighted = pressed || hovered)
        PingoText(
            text = aba.rotulo,
            style = if (selecionada) {
                PingoTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
            } else {
                PingoTheme.typography.labelSmall
            },
            color = if (selecionada) cores.primary else cores.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun AbaPill(aba: AbaInferior, selecionada: Boolean, highlighted: Boolean) {
    val cores = PingoTheme.colors
    val reducedMotion = rememberReducedMotion()
    val pillColor by animateColorAsState(
        targetValue = when {
            selecionada -> cores.primaryContainer
            highlighted -> cores.surfaceVariant.copy(alpha = 0.55f)
            else -> Color.Transparent
        },
        animationSpec = if (reducedMotion) {
            snap()
        } else {
            tween(durationMillis = PingoMotion.SHORT_MS, easing = PingoMotion.StandardEasing)
        },
        label = "aba-pill-color",
    )

    Box(
        modifier = Modifier
            .width(52.dp)
            .height(30.dp)
            .clip(RoundedCornerShape(PingoRadius.full))
            .background(color = pillColor, shape = RoundedCornerShape(PingoRadius.full)),
        contentAlignment = Alignment.Center,
    ) {
        PingoIcon(
            imageVector = iconeDaAba(aba),
            contentDescription = null,
            modifier = Modifier.size(21.dp),
            tint = if (selecionada) cores.onPrimaryContainer else cores.onSurfaceVariant,
        )
    }
}

@Composable
fun PingoDropFab(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String = "Novo lançamento",
    icon: ImageVector = PingoIcons.Plus,
) {
    val reducedMotion = rememberReducedMotion()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.93f else 1f,
        animationSpec = if (reducedMotion) snap() else PingoMotion.gentleSpring(),
        label = "drop-fab-scale",
    )
    val colors = PingoTheme.colors
    val gradient = remember(pressed) { dropFabGradient(pressed) }

    Box(
        modifier = modifier
            .size(width = 60.dp, height = 68.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .testTag("novo-lancamento")
            .clickable(interactionSource = interactionSource, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        DropFabVector(gradient = gradient)
        PingoIcon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier.offset(y = 6.dp).size(24.dp),
            tint = if (colors.isLight) colors.onPrimary else Color.White,
        )
    }
}

private fun dropFabGradient(pressed: Boolean): List<Color> = if (pressed) {
    listOf(Color(0xFF0A7F91), Color(0xFF075E6E), Color(0xFF053D4D))
} else {
    listOf(Color(0xFF17A2B8), Color(0xFF0A7F91), Color(0xFF074B5E))
}

@Composable
private fun DropFabVector(gradient: List<Color>) {
    val basePath = remember { PathParser().parsePathString(DROP_FAB_PATH).toNodes().toPath() }
    Canvas(modifier = Modifier.size(width = 54.dp, height = 64.dp)) {
        val scaled = Path().apply {
            addPath(basePath)
            val matrix = Matrix().apply { scale(size.width / 52f, size.height / 64f) }
            transform(matrix)
        }
        drawPath(path = scaled, brush = Brush.verticalGradient(colors = gradient))
    }
}

private fun iconeDaAba(aba: AbaInferior): ImageVector = when (aba) {
    AbaInferior.INICIO -> PingoIcons.House
    AbaInferior.EXTRATO -> PingoIcons.Receipt
    AbaInferior.PLANO -> PingoIcons.CalendarClock
    AbaInferior.CARTEIRA -> PingoIcons.Wallet
    AbaInferior.ANALISES -> PingoIcons.ChartPie
}
