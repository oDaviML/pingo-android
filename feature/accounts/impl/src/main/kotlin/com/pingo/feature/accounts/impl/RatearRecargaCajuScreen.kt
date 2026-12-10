package com.pingo.feature.accounts.impl

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pingo.core.designsystem.component.PingoBanner
import com.pingo.core.designsystem.component.PingoBannerTone
import com.pingo.core.designsystem.component.PingoButton
import com.pingo.core.designsystem.component.PingoButtonType
import com.pingo.core.designsystem.component.PingoCard
import com.pingo.core.designsystem.component.PingoCheckbox
import com.pingo.core.designsystem.component.PingoCurrencyField
import com.pingo.core.designsystem.component.PingoLinearProgress
import com.pingo.core.designsystem.component.PingoSkeletonList
import com.pingo.core.designsystem.component.PingoStatusTag
import com.pingo.core.designsystem.component.PingoText
import com.pingo.core.designsystem.component.PingoTopBar
import com.pingo.core.designsystem.component.PingoVoucherSplitRow
import com.pingo.core.designsystem.theme.PingoSpacing
import com.pingo.core.designsystem.theme.PingoTheme
import com.pingo.core.ui.EstadoVazioCard
import com.pingo.core.ui.Valores

@Composable
fun RatearRecargaCajuScreen(onVoltar: () -> Unit, viewModel: RatearRecargaCajuViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.concluido) {
        if (state.concluido) {
            onVoltar()
        }
    }

    RatearRecargaCajuContent(
        state = state,
        onVoltar = onVoltar,
        onAlterarTotal = viewModel::alterarTotal,
        onAlterarItem = viewModel::alterarValorItem,
        onAlternarSalvarPadrao = viewModel::alternarSalvarPadrao,
        onConfirmar = viewModel::confirmarRateio,
    )
}

@Suppress("LongParameterList")
@Composable
internal fun RatearRecargaCajuContent(
    state: RatearRecargaCajuUiState,
    onVoltar: () -> Unit,
    onAlterarTotal: (String) -> Unit,
    onAlterarItem: (String, String) -> Unit,
    onAlternarSalvarPadrao: (Boolean) -> Unit,
    onConfirmar: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PingoTheme.colors.background)
            .systemBarsPadding(),
    ) {
        PingoTopBar(
            title = "Ratear recarga",
            onBack = onVoltar,
            modifier = Modifier.testTag("ratear-recarga-top-bar"),
        )
        when {
            state.carregando -> PingoSkeletonList(count = 3, modifier = Modifier.padding(PingoSpacing.xl))
            state.itens.isEmpty() -> EstadoVazioCard(
                titulo = "Nenhum benefício ativo",
                descricao = "Cadastre seus saldos VR, VA ou VT na carteira para dividir recargas.",
                modifier = Modifier.padding(PingoSpacing.xl),
            )
            else -> FormularioRateioCaju(
                state = state,
                onAlterarTotal = onAlterarTotal,
                onAlterarItem = onAlterarItem,
                onAlternarSalvarPadrao = onAlternarSalvarPadrao,
                onConfirmar = onConfirmar,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun FormularioRateioCaju(
    state: RatearRecargaCajuUiState,
    onAlterarTotal: (String) -> Unit,
    onAlterarItem: (String, String) -> Unit,
    onAlternarSalvarPadrao: (Boolean) -> Unit,
    onConfirmar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = PingoSpacing.xl, vertical = PingoSpacing.md),
        verticalArrangement = Arrangement.spacedBy(PingoSpacing.lg),
    ) {
        CardTotalRecargaCaju(state = state, onAlterarTotal = onAlterarTotal)
        ListaItensRateioCaju(state = state, onAlterarItem = onAlterarItem)
        CardProgressoAlocacao(state = state)
        PingoCheckbox(
            checked = state.salvarComoPadrao,
            onCheckedChange = onAlternarSalvarPadrao,
            label = "Repetir esta divisão nas próximas recargas",
            modifier = Modifier.testTag("checkbox-rateio-padrao"),
        )
        state.erro?.let { mensagem ->
            PingoBanner(title = mensagem, tone = PingoBannerTone.Error, showTrailingChevron = false)
        }
        PingoButton(
            text = "Confirmar rateio",
            onClick = onConfirmar,
            type = PingoButtonType.Primary,
            enabled = state.podeConfirmar,
            loading = state.salvando,
            fillWidth = true,
            modifier = Modifier.testTag("botao-confirmar-rateio"),
        )
        Spacer(modifier = Modifier.height(PingoSpacing.lg))
    }
}

@Composable
private fun ListaItensRateioCaju(state: RatearRecargaCajuUiState, onAlterarItem: (String, String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(PingoSpacing.sm)) {
        state.itens.forEach { item ->
            val novoSaldo = item.saldoAtualCentavos + item.valorCentavos
            val hasAlloc = item.valorCentavos > 0L
            val textoApos = if (hasAlloc) {
                "Fica ${Valores.formatar(novoSaldo)} (${state.percentualDe(item.valorCentavos)}%)"
            } else {
                "Sem recarga"
            }
            PingoVoucherSplitRow(
                badge = item.sigla,
                title = item.nome,
                currentBalanceText = "Atual: ${Valores.formatar(item.saldoAtualCentavos)}",
                afterBalanceText = textoApos,
                hasAllocation = hasAlloc,
                valueReais = item.valorTexto,
                onValueChange = { onAlterarItem(item.instrumentoPublicId, it) },
                modifier = Modifier.testTag("rateio-item-${item.sigla}"),
            )
        }
    }
}

@Composable
private fun CardTotalRecargaCaju(state: RatearRecargaCajuUiState, onAlterarTotal: (String) -> Unit) {
    val colors = PingoTheme.colors
    PingoCard(gap = PingoSpacing.sm) {
        PingoText(
            text = if (state.totalFixadoPorNotificacao) "RECARGA RECEBIDA" else "VALOR TOTAL DA RECARGA",
            style = PingoTheme.typography.overline,
            color = colors.onSurfaceVariant,
        )
        if (state.totalFixadoPorNotificacao) {
            PingoText(
                text = Valores.formatar(state.totalCentavos),
                style = PingoTheme.typography.amountLarge,
                color = colors.brand,
            )
            PingoText(
                text = "Separe o saldo único entre seus benefícios.",
                style = PingoTheme.typography.caption,
                color = colors.onSurfaceVariant,
            )
        } else {
            PingoCurrencyField(
                value = state.totalTexto,
                onValueChange = onAlterarTotal,
                label = "Total recebido",
                modifier = Modifier.testTag("campo-total-rateio"),
            )
        }
    }
}

@Composable
private fun CardProgressoAlocacao(state: RatearRecargaCajuUiState) {
    val colors = PingoTheme.colors
    val fechado = state.totalCentavos > 0L && state.diferencaCentavos == 0L
    val excedeu = state.diferencaCentavos < 0L
    val (rotulo, container, textoCor) = statusAlocacaoCores(state, fechado, excedeu)

    PingoCard(gap = PingoSpacing.sm) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PingoText(text = "Alocado: ${Valores.formatar(state.totalAlocadoCentavos)}", style = PingoTheme.typography.bodyStrong)
            PingoStatusTag(
                label = rotulo,
                containerColor = container,
                contentColor = textoCor,
                modifier = Modifier.testTag("status-alocacao-rateio"),
            )
        }
        PingoLinearProgress(
            progress = state.progressoAlocacao,
            color = if (excedeu) {
                colors.expense
            } else if (fechado) {
                colors.income
            } else {
                colors.brand
            },
            height = 6.dp,
        )
    }
}

@Composable
private fun statusAlocacaoCores(
    state: RatearRecargaCajuUiState,
    fechado: Boolean,
    excedeu: Boolean,
): Triple<String, androidx.compose.ui.graphics.Color, androidx.compose.ui.graphics.Color> {
    val colors = PingoTheme.colors
    return when {
        fechado -> Triple("100% alocado", colors.incomeContainer, colors.income)
        excedeu -> Triple("Excede ${Valores.formatar(-state.diferencaCentavos)}", colors.expenseContainer, colors.expense)
        else -> Triple(
            "Faltam ${Valores.formatar(state.diferencaCentavos.coerceAtLeast(0L))}",
            colors.warningContainer,
            colors.onWarningContainer,
        )
    }
}
