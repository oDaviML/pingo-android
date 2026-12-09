package com.pingo.feature.loans.impl

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.pingo.core.model.emprestimo.ItemChecklistConsignado
import com.pingo.core.model.emprestimo.ResumoEmprestimo
import com.pingo.core.ui.Valores

@Composable
fun LoansListScreen(
    onVoltar: () -> Unit,
    onNovo: () -> Unit,
    onSimulador: () -> Unit,
    onAbrirDetalhe: (String) -> Unit,
    viewModel: LoansListViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LoansListContent(
        state = state,
        onVoltar = onVoltar,
        onNovo = onNovo,
        onSimulador = onSimulador,
        onAbrirDetalhe = onAbrirDetalhe,
        onMarcarFolha = viewModel::marcarConferidoEmFolha,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoansListContent(
    state: LoansListUiState,
    onVoltar: () -> Unit,
    onNovo: () -> Unit,
    onSimulador: () -> Unit,
    onAbrirDetalhe: (String) -> Unit,
    onMarcarFolha: (String) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Empréstimos") },
                navigationIcon = {
                    IconButton(onClick = onVoltar) {
                        Icon(PingoIcons.ArrowLeft, contentDescription = "Voltar")
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onNovo) {
                Icon(PingoIcons.Plus, contentDescription = "Novo empréstimo")
            }
        },
    ) { padding ->
        LoansListBody(
            modifier = Modifier.fillMaxSize().padding(padding),
            state = state,
            onSimulador = onSimulador,
            onAbrirDetalhe = onAbrirDetalhe,
            onMarcarFolha = onMarcarFolha,
        )
    }
}

@Composable
private fun LoansListBody(
    modifier: Modifier,
    state: LoansListUiState,
    onSimulador: () -> Unit,
    onAbrirDetalhe: (String) -> Unit,
    onMarcarFolha: (String) -> Unit,
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { ResumoGeralEmprestimosCard(state = state, onSimulador = onSimulador) }
        if (state.checklistConsignado.isNotEmpty()) {
            item {
                Text(
                    text = "Conferência de Consignado CLT",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            items(state.checklistConsignado, key = { it.parcelaPublicId }) { item ->
                ChecklistConsignadoCard(item = item, onConferir = { onMarcarFolha(item.parcelaPublicId) })
            }
        }
        if (state.resumos.isEmpty() && !state.carregando) {
            item { LoansEmptyCard() }
        } else {
            items(state.resumos, key = { it.emprestimo.publicId }) { resumo ->
                EmprestimoResumoCard(resumo = resumo, onClick = { onAbrirDetalhe(resumo.emprestimo.publicId) })
            }
        }
    }
}

@Composable
private fun LoansEmptyCard() {
    PingoCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Nenhum empréstimo cadastrado", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                "Cadastre empréstimos pessoais ou Consignado CLT para acompanhar parcelas, " +
                    "antecipações com desconto e projeção de caixa.",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun ResumoGeralEmprestimosCard(state: LoansListUiState, onSimulador: () -> Unit) {
    PingoCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Visão consolidada", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Saldo restante", style = MaterialTheme.typography.bodyMedium)
                Text(Valores.formatar(state.saldoDevedorTotalCentavos), fontWeight = FontWeight.Bold)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Peso mensal", style = MaterialTheme.typography.bodyMedium)
                Text(Valores.formatar(state.pesoMensalTotalCentavos))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Economia com antecipações", style = MaterialTheme.typography.bodyMedium)
                Text(Valores.formatar(state.economiaAcumuladaTotalCentavos), color = MaterialTheme.colorScheme.primary)
            }
            OutlinedButton(onClick = onSimulador, modifier = Modifier.fillMaxWidth()) {
                Text("Simular antecipação ou troca")
            }
        }
    }
}

@Composable
private fun ChecklistConsignadoCard(item: ItemChecklistConsignado, onConferir: () -> Unit) {
    PingoCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("${item.apelido} · Parcela ${item.numeroParcela}", fontWeight = FontWeight.SemiBold)
            Text(
                "Vencimento ${item.dataVencimento} · ${Valores.formatar(item.valorNominalCentavos)} · ${item.statusConferenciaFolha.name}",
                style = MaterialTheme.typography.bodySmall,
            )
            Button(onClick = onConferir) {
                Text("Confirmar desconto em folha")
            }
        }
    }
}

@Composable
private fun EmprestimoResumoCard(resumo: ResumoEmprestimo, onClick: () -> Unit) {
    PingoCard(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(resumo.emprestimo.apelido, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(Valores.formatar(resumo.emprestimo.valorParcelaCentavos), fontWeight = FontWeight.Bold)
            }
            Text(
                "${resumo.parcelasRestantes} de ${resumo.emprestimo.totalParcelas} restantes · " +
                    "CET ${resumo.emprestimo.cetMensalPercentual}% a.m.",
                style = MaterialTheme.typography.bodySmall,
            )
            resumo.dataPrevistaQuitacao?.let { quitacao ->
                Text("Quitação prevista: $quitacao", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
