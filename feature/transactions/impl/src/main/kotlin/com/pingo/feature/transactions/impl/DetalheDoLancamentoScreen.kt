package com.pingo.feature.transactions.impl

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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

    Column(modifier = Modifier.fillMaxSize().testTag("detalhe-$publicId")) {
        Box(modifier = Modifier.weight(1f)) {
            DetalheDoLancamentoContent(
                state = state,
                onEvent = viewModel::onEvent,
                onVoltar = onBack,
            )
        }
        BarraClassificacaoEAntecipacao(
            extraState = extraState,
            onAlterarClassificacao = extraViewModel::alterarClassificacao,
            onAbrirAntecipacao = { mostrarAntecipacao = true },
        )
    }

    if (mostrarAntecipacao) {
        AnteciparParcelasCartaoDialog(
            onDismiss = { mostrarAntecipacao = false },
            onConfirmar = { qtd, valor ->
                extraViewModel.anteciparParcelasCartao(qtd, valor)
                mostrarAntecipacao = false
            },
        )
    }
}

@Composable
private fun BarraClassificacaoEAntecipacao(
    extraState: DetalheFinanceiroExtraUiState,
    onAlterarClassificacao: (ClassificacaoFinanceiraLancamento?) -> Unit,
    onAbrirAntecipacao: () -> Unit,
) {
    val lancamento = extraState.lancamento ?: return
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = lancamento.classificacaoFinanceira == null,
                onClick = { onAlterarClassificacao(null) },
                label = { Text("Normal") },
            )
            if (lancamento.tipo == TipoLancamento.RECEITA) {
                FilterChip(
                    selected = lancamento.classificacaoFinanceira == ClassificacaoFinanceiraLancamento.CREDITO_EMPRESTIMO,
                    onClick = { onAlterarClassificacao(ClassificacaoFinanceiraLancamento.CREDITO_EMPRESTIMO) },
                    label = { Text("Crédito empréstimo") },
                )
            } else if (lancamento.tipo == TipoLancamento.DESPESA) {
                FilterChip(
                    selected = lancamento.classificacaoFinanceira == ClassificacaoFinanceiraLancamento.DIVIDA_FINANCEIRA,
                    onClick = { onAlterarClassificacao(ClassificacaoFinanceiraLancamento.DIVIDA_FINANCEIRA) },
                    label = { Text("Dívida financeira") },
                )
            }
        }
        if (extraState.podeAnteciparParcelasCartao) {
            OutlinedButton(onClick = onAbrirAntecipacao, modifier = Modifier.fillMaxWidth()) {
                Text("Antecipar parcelas no cartão (com desconto)")
            }
        }
    }
}

@Composable
private fun AnteciparParcelasCartaoDialog(onDismiss: () -> Unit, onConfirmar: (Int, Long) -> Unit) {
    var quantidade by remember { mutableStateOf("1") }
    var valorPago by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Antecipar últimas parcelas do cartão") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = quantidade,
                    onValueChange = { quantidade = it },
                    label = { Text("Parcelas finais") },
                )
                OutlinedTextField(
                    value = valorPago,
                    onValueChange = { valorPago = it },
                    label = { Text("Valor com desconto (R$)") },
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val qtd = quantidade.toIntOrNull()
                    val centavos = valorPago.replace(".", "").replace(",", ".").toDoubleOrNull()?.let {
                        kotlin.math.round(it * 100.0).toLong()
                    }
                    if (qtd != null && centavos != null) {
                        onConfirmar(qtd, centavos)
                    }
                },
            ) { Text("Antecipar na fatura atual") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}
