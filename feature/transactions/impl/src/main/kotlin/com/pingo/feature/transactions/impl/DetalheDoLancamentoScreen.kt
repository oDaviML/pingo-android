package com.pingo.feature.transactions.impl

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pingo.core.designsystem.component.PingoBottomSheet
import com.pingo.core.designsystem.component.PingoButton
import com.pingo.core.designsystem.component.PingoButtonType
import com.pingo.core.designsystem.component.PingoCard
import com.pingo.core.designsystem.component.PingoChoiceChip
import com.pingo.core.designsystem.component.PingoCurrencyField
import com.pingo.core.designsystem.component.PingoElevationLevel
import com.pingo.core.designsystem.component.PingoText
import com.pingo.core.designsystem.component.PingoTextField
import com.pingo.core.designsystem.component.pingoElevation
import com.pingo.core.designsystem.theme.PingoRadius
import com.pingo.core.designsystem.theme.PingoSpacing
import com.pingo.core.designsystem.theme.PingoTheme
import com.pingo.core.model.ClassificacaoFinanceiraLancamento
import com.pingo.core.model.TipoLancamento

@Composable
fun DetalheDoLancamentoScreen(
    publicId: String,
    onBack: () -> Unit,
    viewModel: DetalheDoLancamentoViewModel = hiltViewModel(),
    extraViewModel: DetalheLancamentoEmprestimoViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val extraState by extraViewModel.uiState.collectAsStateWithLifecycle()
    var mostrarAntecipacao by remember { mutableStateOf(false) }

    LaunchedEffect(state.salvo, state.excluido) {
        if (state.salvo || state.excluido) {
            onBack()
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(PingoTheme.colors.background).testTag("detalhe-$publicId")) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.weight(1f)) {
                DetalheDoLancamentoContent(state = state, onEvent = viewModel::onEvent, onVoltar = onBack)
            }
            BarraClassificacaoEAntecipacao(
                extraState = extraState,
                onAlterarClassificacao = extraViewModel::alterarClassificacao,
                onAbrirAntecipacao = { mostrarAntecipacao = true },
            )
        }
        if (mostrarAntecipacao) {
            AnteciparParcelasCartaoSheet(
                onDismiss = { mostrarAntecipacao = false },
                onConfirmar = { qtd, valor ->
                    extraViewModel.anteciparParcelasCartao(qtd, valor)
                    mostrarAntecipacao = false
                },
            )
        }
    }
}

@Composable
private fun BarraClassificacaoEAntecipacao(
    extraState: DetalheFinanceiroExtraUiState,
    onAlterarClassificacao: (ClassificacaoFinanceiraLancamento?) -> Unit,
    onAbrirAntecipacao: () -> Unit,
) {
    val lancamento = extraState.lancamento ?: return
    val shape = RoundedCornerShape(PingoRadius.xl)
    PingoCard(
        modifier = Modifier
            .padding(horizontal = PingoSpacing.xl, vertical = PingoSpacing.sm)
            .pingoElevation(level = PingoElevationLevel.Level1, shape = shape),
        contentPadding = PingoSpacing.md,
        gap = PingoSpacing.sm,
    ) {
        PingoText(text = "Classificação financeira", style = PingoTheme.typography.caption, color = PingoTheme.colors.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(PingoSpacing.sm)) {
            PingoChoiceChip(text = "Normal", selected = lancamento.classificacaoFinanceira == null, onClick = {
                onAlterarClassificacao(null)
            })
            if (lancamento.tipo == TipoLancamento.RECEITA) {
                PingoChoiceChip(
                    text = "Crédito empréstimo",
                    selected = lancamento.classificacaoFinanceira == ClassificacaoFinanceiraLancamento.CREDITO_EMPRESTIMO,
                    onClick = { onAlterarClassificacao(ClassificacaoFinanceiraLancamento.CREDITO_EMPRESTIMO) },
                )
            } else if (lancamento.tipo == TipoLancamento.DESPESA) {
                PingoChoiceChip(
                    text = "Dívida financeira",
                    selected = lancamento.classificacaoFinanceira == ClassificacaoFinanceiraLancamento.DIVIDA_FINANCEIRA,
                    onClick = { onAlterarClassificacao(ClassificacaoFinanceiraLancamento.DIVIDA_FINANCEIRA) },
                )
            }
        }
        if (extraState.podeAnteciparParcelasCartao) {
            PingoButton(
                text = "Antecipar parcelas no cartão (com desconto)",
                onClick = onAbrirAntecipacao,
                type = PingoButtonType.Tonal,
                fillWidth = true,
            )
        }
    }
}

@Composable
private fun AnteciparParcelasCartaoSheet(onDismiss: () -> Unit, onConfirmar: (Int, Long) -> Unit) {
    var quantidade by remember { mutableStateOf("1") }
    var valorPago by remember { mutableStateOf("") }
    PingoBottomSheet(
        onDismissRequest = onDismiss,
        title = "Antecipar parcelas do cartão",
        subtitle = "Transfira as últimas parcelas para a fatura atual com desconto.",
    ) {
        PingoTextField(
            value = quantidade,
            onValueChange = { quantidade = it },
            label = "Parcelas finais",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )
        PingoCurrencyField(
            value = valorPago,
            onValueChange = { valorPago = it },
            label = "Valor com desconto (R$)",
        )
        PingoButton(
            text = "Antecipar na fatura atual",
            onClick = {
                val qtd = quantidade.toIntOrNull() ?: 0
                val centavos = valorPago.replace(".", "").replace(",", ".").toDoubleOrNull()?.let {
                    kotlin.math.round(it * 100.0).toLong()
                } ?: 0L
                if (qtd > 0 && centavos > 0L) {
                    onConfirmar(qtd, centavos)
                }
            },
            type = PingoButtonType.Primary,
            fillWidth = true,
        )
        PingoButton(text = "Cancelar", onClick = onDismiss, type = PingoButtonType.Text, fillWidth = true)
    }
}
