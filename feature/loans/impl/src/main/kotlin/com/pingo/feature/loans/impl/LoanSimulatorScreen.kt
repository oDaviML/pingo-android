package com.pingo.feature.loans.impl

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pingo.core.designsystem.component.PingoCard
import com.pingo.core.designsystem.icon.PingoIcons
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoanSimulatorContent(
    state: LoanSimulatorUiState,
    onVoltar: () -> Unit,
    onAtualizar: ((LoanSimulatorUiState) -> LoanSimulatorUiState) -> Unit,
    onSimularAntecipacao: () -> Unit,
    onSimularTroca: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Simulador de empréstimos") },
                navigationIcon = {
                    IconButton(onClick = onVoltar) {
                        Icon(PingoIcons.ArrowLeft, contentDescription = "Voltar")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            SimuladorAntecipacaoCard(state = state, onAtualizar = onAtualizar, onSimular = onSimularAntecipacao)
            SimuladorTrocaCard(state = state, onAtualizar = onAtualizar, onSimular = onSimularTroca)
        }
    }
}

@Composable
private fun SimuladorAntecipacaoCard(
    state: LoanSimulatorUiState,
    onAtualizar: ((LoanSimulatorUiState) -> LoanSimulatorUiState) -> Unit,
    onSimular: () -> Unit,
) {
    PingoCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Simular quitação / antecipação", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            OutlinedTextField(
                value = state.nominalAntecipacaoReais,
                onValueChange = { v -> onAtualizar { it.copy(nominalAntecipacaoReais = v) } },
                label = { Text("Total nominal das parcelas (R$)") },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = state.valorQuitacaoReais,
                onValueChange = { v -> onAtualizar { it.copy(valorQuitacaoReais = v) } },
                label = { Text("Valor cobrado para quitar (R$)") },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = state.mesesMedios,
                onValueChange = { v -> onAtualizar { it.copy(mesesMedios = v) } },
                label = { Text("Prazo médio restante (meses)") },
                modifier = Modifier.fillMaxWidth(),
            )
            Button(onClick = onSimular, modifier = Modifier.fillMaxWidth()) {
                Text("Calcular ganho")
            }
            state.resultadoAntecipacao?.let { res ->
                Text("Desconto: ${Valores.formatar(res.descontoCentavos)} (${"%.1f".format(res.percentualDesconto)}%)")
                Text(res.motivo, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun SimuladorTrocaCard(
    state: LoanSimulatorUiState,
    onAtualizar: ((LoanSimulatorUiState) -> LoanSimulatorUiState) -> Unit,
    onSimular: () -> Unit,
) {
    PingoCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Simular troca / portabilidade", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            OutlinedTextField(
                value = state.parcelasRestantesAtuais,
                onValueChange = { v -> onAtualizar { it.copy(parcelasRestantesAtuais = v) } },
                label = { Text("Parcelas atuais restantes") },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = state.parcelaAtualReais,
                onValueChange = { v -> onAtualizar { it.copy(parcelaAtualReais = v) } },
                label = { Text("Parcela atual (R$)") },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = state.novasParcelas,
                onValueChange = { v -> onAtualizar { it.copy(novasParcelas = v) } },
                label = { Text("Parcelas na nova proposta") },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = state.novaParcelaReais,
                onValueChange = { v -> onAtualizar { it.copy(novaParcelaReais = v) } },
                label = { Text("Nova parcela (R$)") },
                modifier = Modifier.fillMaxWidth(),
            )
            Button(onClick = onSimular, modifier = Modifier.fillMaxWidth()) {
                Text("Comparar propostas")
            }
            state.resultadoTroca?.let { res ->
                Text("Atual: ${Valores.formatar(res.saldoAtualNominalCentavos)} · Novo: ${Valores.formatar(res.custoNovoTotalCentavos)}")
                Text(res.recomendacao, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
