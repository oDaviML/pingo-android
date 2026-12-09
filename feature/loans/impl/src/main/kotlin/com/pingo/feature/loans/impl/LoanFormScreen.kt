package com.pingo.feature.loans.impl

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pingo.core.designsystem.icon.PingoIcons

@Composable
fun LoanFormScreen(onVoltar: () -> Unit, viewModel: LoanFormViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.salvo) {
        if (state.salvo) {
            onVoltar()
        }
    }
    LoanFormContent(
        state = state,
        onVoltar = onVoltar,
        onImportar = viewModel::importarTextoContrato,
        onAtualizar = viewModel::atualizarCampos,
        onSalvar = viewModel::salvar,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoanFormContent(
    state: LoanFormUiState,
    onVoltar: () -> Unit,
    onImportar: (String) -> Unit,
    onAtualizar: ((LoanFormUiState) -> LoanFormUiState) -> Unit,
    onSalvar: () -> Unit,
) {
    var mostrarImportacao by remember { mutableStateOf(false) }
    var textoContrato by remember { mutableStateOf("") }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (state.edicaoId == null) "Novo empréstimo" else "Editar empréstimo") },
                navigationIcon = {
                    IconButton(onClick = onVoltar) {
                        Icon(PingoIcons.ArrowLeft, contentDescription = "Voltar")
                    }
                },
            )
        },
    ) { padding ->
        LoanFormBody(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            state = state,
            onAbrirImportacao = { mostrarImportacao = true },
            onAtualizar = onAtualizar,
            onSalvar = onSalvar,
        )
    }
    if (mostrarImportacao) {
        ImportarResumoContratoDialog(
            texto = textoContrato,
            onTextoChange = { textoContrato = it },
            onDismiss = { mostrarImportacao = false },
            onConfirmar = {
                onImportar(textoContrato)
                mostrarImportacao = false
            },
        )
    }
}

@Composable
private fun LoanFormBody(
    modifier: Modifier,
    state: LoanFormUiState,
    onAbrirImportacao: () -> Unit,
    onAtualizar: ((LoanFormUiState) -> LoanFormUiState) -> Unit,
    onSalvar: () -> Unit,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedButton(onClick = onAbrirImportacao, modifier = Modifier.fillMaxWidth()) {
            Text("Importar resumo de contrato (colar texto)")
        }
        OutlinedTextField(
            value = state.apelido,
            onValueChange = { v -> onAtualizar { it.copy(apelido = v) } },
            label = { Text("Apelido (ex.: Consignado CLT Itaú)") },
            modifier = Modifier.fillMaxWidth(),
        )
        LoanFormCamposValores(state = state, onAtualizar = onAtualizar)
        LoanFormCamposDatasESwitches(state = state, onAtualizar = onAtualizar)
        state.erro?.let { erro ->
            Text(erro, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
        Button(onClick = onSalvar, modifier = Modifier.fillMaxWidth()) {
            Text("Salvar empréstimo")
        }
    }
}

@Composable
private fun LoanFormCamposValores(state: LoanFormUiState, onAtualizar: ((LoanFormUiState) -> LoanFormUiState) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = state.valorLiberadoReais,
            onValueChange = { v -> onAtualizar { it.copy(valorLiberadoReais = v) } },
            label = { Text("Valor liberado líquido (R$)") },
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = state.iofReais,
            onValueChange = { v -> onAtualizar { it.copy(iofReais = v) } },
            label = { Text("IOF (R$)") },
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = state.valorTotalFinanciadoReais,
            onValueChange = { v -> onAtualizar { it.copy(valorTotalFinanciadoReais = v) } },
            label = { Text("Total financiado (R$)") },
            modifier = Modifier.fillMaxWidth(),
        )
        LoanFormLinhaParcelasETaxas(state = state, onAtualizar = onAtualizar)
    }
}

@Composable
private fun LoanFormLinhaParcelasETaxas(state: LoanFormUiState, onAtualizar: ((LoanFormUiState) -> LoanFormUiState) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = state.totalParcelas,
            onValueChange = { v -> onAtualizar { it.copy(totalParcelas = v) } },
            label = { Text("Parcelas") },
            modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
            value = state.valorParcelaReais,
            onValueChange = { v -> onAtualizar { it.copy(valorParcelaReais = v) } },
            label = { Text("Valor parcela (R$)") },
            modifier = Modifier.weight(1f),
        )
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = state.jurosMensal,
            onValueChange = { v -> onAtualizar { it.copy(jurosMensal = v) } },
            label = { Text("Juros a.m. (%)") },
            modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
            value = state.cetMensal,
            onValueChange = { v -> onAtualizar { it.copy(cetMensal = v) } },
            label = { Text("CET a.m. (%)") },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun LoanFormCamposDatasESwitches(state: LoanFormUiState, onAtualizar: ((LoanFormUiState) -> LoanFormUiState) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = state.dataContratacao,
            onValueChange = { v -> onAtualizar { it.copy(dataContratacao = v) } },
            label = { Text("Contratação (AAAA-MM-DD)") },
            modifier = Modifier.fillMaxWidth(),
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = state.dataPrimeiraParcela,
                onValueChange = { v -> onAtualizar { it.copy(dataPrimeiraParcela = v) } },
                label = { Text("1ª parcela (AAAA-MM-DD)") },
                modifier = Modifier.weight(1.5f),
            )
            OutlinedTextField(
                value = state.diaVencimento,
                onValueChange = { v -> onAtualizar { it.copy(diaVencimento = v) } },
                label = { Text("Dia") },
                modifier = Modifier.weight(1f),
            )
        }
        LoanFormSwitches(state = state, onAtualizar = onAtualizar)
    }
}

@Composable
private fun LoanFormSwitches(state: LoanFormUiState, onAtualizar: ((LoanFormUiState) -> LoanFormUiState) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Desconto em folha (Consignado CLT)")
        Switch(checked = state.descontoEmFolha, onCheckedChange = { v -> onAtualizar { it.copy(descontoEmFolha = v) } })
    }
    if (state.edicaoId == null) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Registrar depósito como crédito (sem inflar salário)")
            Switch(
                checked = state.registrarDepositoCredito,
                onCheckedChange = { v -> onAtualizar { it.copy(registrarDepositoCredito = v) } },
            )
        }
    }
}

@Composable
private fun ImportarResumoContratoDialog(texto: String, onTextoChange: (String) -> Unit, onDismiss: () -> Unit, onConfirmar: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Colar resumo do contrato") },
        text = {
            OutlinedTextField(
                value = texto,
                onValueChange = onTextoChange,
                label = { Text("Cole aqui o texto do contrato do banco") },
                minLines = 4,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            Button(onClick = onConfirmar) {
                Text("Preencher campos")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        },
    )
}
