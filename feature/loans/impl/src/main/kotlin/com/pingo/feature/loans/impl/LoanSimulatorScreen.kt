package com.pingo.feature.loans.impl

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pingo.core.designsystem.component.PingoButton
import com.pingo.core.designsystem.component.PingoButtonType
import com.pingo.core.designsystem.component.PingoCard
import com.pingo.core.designsystem.component.PingoCurrencyField
import com.pingo.core.designsystem.component.PingoElevationLevel
import com.pingo.core.designsystem.component.PingoStatusTag
import com.pingo.core.designsystem.component.PingoText
import com.pingo.core.designsystem.component.PingoTextField
import com.pingo.core.designsystem.component.PingoTopBar
import com.pingo.core.designsystem.component.finance.PingoTabs
import com.pingo.core.designsystem.component.pingoElevation
import com.pingo.core.designsystem.theme.PingoRadius
import com.pingo.core.designsystem.theme.PingoSpacing
import com.pingo.core.designsystem.theme.PingoTheme
import com.pingo.core.ui.Valores

@Composable
fun LoanSimulatorScreen(onVoltar: () -> Unit, viewModel: LoanSimulatorViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LoanSimulatorContent(
        state = state,
        onVoltar = onVoltar,
        onAtualizar = viewModel::atualizar,
        onSimularAntecipacao = viewModel::simularAntecipacao,
        onSimularTroca = viewModel::simularTroca,
    )
}

@Composable
fun LoanSimulatorContent(
    state: LoanSimulatorUiState,
    onVoltar: () -> Unit,
    onAtualizar: ((LoanSimulatorUiState) -> LoanSimulatorUiState) -> Unit,
    onSimularAntecipacao: () -> Unit,
    onSimularTroca: () -> Unit,
) {
    var abaSelecionada by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PingoTheme.colors.background)
            .systemBarsPadding(),
    ) {
        PingoTopBar(title = "Simulador de empréstimos", onBack = onVoltar)
        PingoTabs(
            tabs = listOf("Antecipação", "Troca / Portabilidade"),
            selectedIndex = abaSelecionada,
            onSelectTab = { abaSelecionada = it },
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = PingoSpacing.xl, vertical = PingoSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(PingoSpacing.lg),
        ) {
            if (abaSelecionada == 0) {
                SimuladorAntecipacaoSecao(state = state, onAtualizar = onAtualizar, onSimular = onSimularAntecipacao)
            } else {
                SimuladorTrocaSecao(state = state, onAtualizar = onAtualizar, onSimular = onSimularTroca)
            }
        }
    }
}

@Composable
private fun SimuladorAntecipacaoSecao(
    state: LoanSimulatorUiState,
    onAtualizar: ((LoanSimulatorUiState) -> LoanSimulatorUiState) -> Unit,
    onSimular: () -> Unit,
) {
    val shape = RoundedCornerShape(PingoRadius.xl)
    PingoCard(
        modifier = Modifier.pingoElevation(level = PingoElevationLevel.Level1, shape = shape),
        contentPadding = PingoSpacing.lg,
        gap = PingoSpacing.md,
    ) {
        PingoCurrencyField(
            value = state.nominalAntecipacaoReais,
            onValueChange = { v -> onAtualizar { it.copy(nominalAntecipacaoReais = v) } },
            label = "Total nominal das parcelas (R$)",
        )
        PingoCurrencyField(
            value = state.valorQuitacaoReais,
            onValueChange = { v -> onAtualizar { it.copy(valorQuitacaoReais = v) } },
            label = "Valor cobrado para quitar (R$)",
        )
        PingoTextField(
            value = state.mesesMedios,
            onValueChange = { v -> onAtualizar { it.copy(mesesMedios = v) } },
            label = "Prazo médio restante (meses)",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )
        PingoButton(text = "Calcular ganho", onClick = onSimular, type = PingoButtonType.Primary, fillWidth = true)
    }
    state.resultadoAntecipacao?.let { res ->
        ResultadoSimuladorCard(
            positivo = res.valeAPena,
            tag = if (res.valeAPena) "Vale a pena antecipar" else "Avaliar com cautela",
            destaque = "Desconto de ${Valores.formatar(res.descontoCentavos)} (${"%.1f".format(res.percentualDesconto)}%)",
            detalhe = res.motivo,
        )
    }
}

@Composable
private fun SimuladorTrocaSecao(
    state: LoanSimulatorUiState,
    onAtualizar: ((LoanSimulatorUiState) -> LoanSimulatorUiState) -> Unit,
    onSimular: () -> Unit,
) {
    val shape = RoundedCornerShape(PingoRadius.xl)
    PingoCard(
        modifier = Modifier.pingoElevation(level = PingoElevationLevel.Level1, shape = shape),
        contentPadding = PingoSpacing.lg,
        gap = PingoSpacing.md,
    ) {
        PingoTextField(
            value = state.parcelasRestantesAtuais,
            onValueChange = { v -> onAtualizar { it.copy(parcelasRestantesAtuais = v) } },
            label = "Parcelas atuais restantes",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )
        PingoCurrencyField(
            value = state.parcelaAtualReais,
            onValueChange = { v -> onAtualizar { it.copy(parcelaAtualReais = v) } },
            label = "Parcela atual (R$)",
        )
        PingoTextField(
            value = state.novasParcelas,
            onValueChange = { v -> onAtualizar { it.copy(novasParcelas = v) } },
            label = "Parcelas na nova proposta",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )
        PingoCurrencyField(
            value = state.novaParcelaReais,
            onValueChange = { v -> onAtualizar { it.copy(novaParcelaReais = v) } },
            label = "Nova parcela (R$)",
        )
        PingoButton(text = "Comparar propostas", onClick = onSimular, type = PingoButtonType.Primary, fillWidth = true)
    }
    state.resultadoTroca?.let { TrocaResultadoCard(it) }
}

@Composable
private fun TrocaResultadoCard(res: com.pingo.core.model.emprestimo.ResultadoSimulacaoTroca) {
    val vantajosa = res.diferencaTotalCentavos < 0L
    ResultadoSimuladorCard(
        positivo = vantajosa,
        tag = if (vantajosa) "Troca vantajosa" else "Custo total maior",
        destaque = "Atual: ${Valores.formatar(res.saldoAtualNominalCentavos)} · Novo: ${Valores.formatar(res.custoNovoTotalCentavos)}",
        detalhe = res.recomendacao,
    )
}

@Composable
private fun ResultadoSimuladorCard(positivo: Boolean, tag: String, destaque: String, detalhe: String) {
    val colors = PingoTheme.colors
    val container = if (positivo) colors.incomeContainer else colors.warningContainer
    val accent = if (positivo) colors.income else colors.onWarningContainer
    val shape = RoundedCornerShape(PingoRadius.xl)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(color = container, shape = shape)
            .border(width = 1.dp, color = accent, shape = shape)
            .padding(PingoSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(PingoSpacing.sm),
    ) {
        PingoStatusTag(label = tag, containerColor = colors.surface, contentColor = accent)
        PingoText(text = destaque, style = PingoTheme.typography.title, color = accent)
        PingoText(text = detalhe, style = PingoTheme.typography.bodySmall, color = colors.onBackground)
    }
}
