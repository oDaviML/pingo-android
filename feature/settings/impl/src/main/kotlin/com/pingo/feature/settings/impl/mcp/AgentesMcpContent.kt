package com.pingo.feature.settings.impl.mcp

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.pingo.core.designsystem.component.PingoBanner
import com.pingo.core.designsystem.component.PingoBannerTone
import com.pingo.core.designsystem.component.PingoButton
import com.pingo.core.designsystem.component.PingoButtonType
import com.pingo.core.designsystem.component.PingoCard
import com.pingo.core.designsystem.component.PingoChoiceChip
import com.pingo.core.designsystem.component.PingoElevationLevel
import com.pingo.core.designsystem.component.PingoIconButton
import com.pingo.core.designsystem.component.PingoIconButtonStyle
import com.pingo.core.designsystem.component.PingoSkeletonList
import com.pingo.core.designsystem.component.PingoStatusTag
import com.pingo.core.designsystem.component.PingoText
import com.pingo.core.designsystem.component.SectionHeader
import com.pingo.core.designsystem.component.pingoElevation
import com.pingo.core.designsystem.icon.PingoIcons
import com.pingo.core.designsystem.theme.PingoRadius
import com.pingo.core.designsystem.theme.PingoSpacing
import com.pingo.core.designsystem.theme.PingoTheme
import com.pingo.core.network.ApiTokenSummaryDto
import com.pingo.core.ui.EstadoVazioCard

@Suppress("LongParameterList")
@Composable
internal fun AgentesMcpContent(
    state: AgentesMcpUiState,
    onSelecionarCliente: (ClienteMcpSuportado) -> Unit,
    onCopiar: (String, String) -> Unit,
    onNovoToken: () -> Unit,
    onRevogar: (ApiTokenSummaryDto) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state.carregando && state.tokens.isEmpty()) {
        PingoSkeletonList(count = 3, modifier = modifier.padding(PingoSpacing.xl))
        return
    }
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = PingoSpacing.xl, vertical = PingoSpacing.md),
        verticalArrangement = Arrangement.spacedBy(PingoSpacing.lg),
    ) {
        item { McpConfigCard(state = state, onSelecionarCliente = onSelecionarCliente, onCopiar = onCopiar) }
        state.erro?.let { erro ->
            item { PingoBanner(title = erro, tone = PingoBannerTone.Warning, showTrailingChevron = false) }
        }
        item { SectionHeader(title = "Tokens pessoais") }
        if (state.tokens.isEmpty()) {
            item {
                EstadoVazioCard(
                    titulo = "Nenhum token MCP criado",
                    descricao = "Gere um token pessoal para conectar agentes como Antigravity, Claude Code, Codex ou Cursor.",
                    acaoTexto = "Gerar novo token",
                    onAcao = onNovoToken,
                )
            }
        } else {
            items(state.tokens, key = { it.publicId }) { token ->
                ApiTokenItemCard(token = token, onRevogar = { onRevogar(token) })
            }
            item {
                PingoButton(text = "Gerar novo token", onClick = onNovoToken, type = PingoButtonType.Primary, fillWidth = true)
            }
        }
    }
}

@Composable
private fun McpConfigCard(
    state: AgentesMcpUiState,
    onSelecionarCliente: (ClienteMcpSuportado) -> Unit,
    onCopiar: (String, String) -> Unit,
) {
    val colors = PingoTheme.colors
    val shape = RoundedCornerShape(PingoRadius.xl)
    PingoCard(
        modifier = Modifier.pingoElevation(level = PingoElevationLevel.Level1, shape = shape),
        contentPadding = PingoSpacing.lg,
        gap = PingoSpacing.md,
    ) {
        PingoText(text = "Conexão Streamable HTTP", style = PingoTheme.typography.bodyStrong)
        PingoText(
            text = state.urlMcp,
            style = PingoTheme.typography.caption.copy(fontFamily = FontFamily.Monospace),
            color = colors.onPrimaryContainer,
            modifier = Modifier
                .fillMaxWidth()
                .background(color = colors.surfaceVariant, shape = RoundedCornerShape(PingoRadius.sm))
                .padding(horizontal = PingoSpacing.md, vertical = PingoSpacing.sm),
        )
        McpClientesChips(selecionado = state.clienteSelecionado, onSelecionar = onSelecionarCliente)
        PingoText(
            text = state.snippetAtual,
            style = PingoTheme.typography.caption.copy(fontFamily = FontFamily.Monospace),
            color = colors.onBackground,
            modifier = Modifier
                .fillMaxWidth()
                .background(color = colors.surfaceVariant, shape = RoundedCornerShape(PingoRadius.md))
                .padding(PingoSpacing.md),
        )
        PingoButton(
            text = "Copiar configuração",
            onClick = { onCopiar("Configuração ${state.clienteSelecionado.rotulo}", state.snippetAtual) },
            type = PingoButtonType.Tonal,
            fillWidth = true,
        )
    }
}

@Composable
private fun McpClientesChips(selecionado: ClienteMcpSuportado, onSelecionar: (ClienteMcpSuportado) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(PingoSpacing.sm),
    ) {
        ClienteMcpSuportado.entries.forEach { cliente ->
            PingoChoiceChip(text = cliente.rotulo, selected = cliente == selecionado, onClick = { onSelecionar(cliente) })
        }
    }
}

@Composable
private fun ApiTokenItemCard(token: ApiTokenSummaryDto, onRevogar: () -> Unit) {
    val colors = PingoTheme.colors
    val shape = RoundedCornerShape(PingoRadius.xl)
    val escopos = token.escopos.joinToString(", ")
    PingoCard(
        modifier = Modifier.pingoElevation(level = PingoElevationLevel.Level1, shape = shape),
        contentPadding = PingoSpacing.lg,
        gap = PingoSpacing.sm,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(PingoSpacing.xs)) {
                PingoText(text = token.nome, style = PingoTheme.typography.bodyStrong)
                PingoText(
                    text = "${token.tokenPrefixo} · $escopos",
                    style = PingoTheme.typography.caption.copy(fontFamily = FontFamily.Monospace),
                    color = colors.onSurfaceVariant,
                )
                PingoStatusTag(
                    label = if (token.ativo) "Ativo" else "Revogado / Expirado",
                    containerColor = if (token.ativo) colors.incomeContainer else colors.expenseContainer,
                    contentColor = if (token.ativo) colors.income else colors.expense,
                )
            }
            if (token.ativo) {
                PingoIconButton(
                    icon = PingoIcons.Trash2,
                    contentDescription = "Revogar token",
                    style = PingoIconButtonStyle.Standard,
                    onClick = onRevogar,
                )
            }
        }
    }
}
