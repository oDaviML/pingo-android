package com.pingo.feature.loans.impl

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pingo.core.designsystem.component.PingoCard
import com.pingo.core.designsystem.icon.PingoIcons
import com.pingo.core.model.emprestimo.ParcelaEmprestimo
import com.pingo.core.model.emprestimo.ResumoEmprestimo
import com.pingo.core.model.emprestimo.StatusConferenciaFolha
import com.pingo.core.model.emprestimo.StatusParcelaEmprestimo
import com.pingo.core.ui.Valores

@Composable
fun LoanDetailScreen(
    onVoltar: () -> Unit,
    onEditar: (String) -> Unit,
    onSimulador: () -> Unit,
    viewModel: LoanDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LoanDetailContent(
        state = state,
        onVoltar = onVoltar,
        onEditar = onEditar,
        onSimulador = onSimulador,
        onPagar = viewModel::marcarParcelaPaga,
        onReembolso = viewModel::marcarReembolsoRecebido,
        onAntecipar = viewModel::antecipar,
        onExcluir = { viewModel.excluir(onVoltar) },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
@Suppress("LongParameterList")
fun LoanDetailContent(
    state: LoanDetailUiState,
    onVoltar: () -> Unit,
    onEditar: (String) -> Unit,
    onSimulador: () -> Unit,
    onPagar: (String, Boolean) -> Unit,
    onReembolso: (String) -> Unit,
    onAntecipar: (Int, Long) -> Unit,
    onExcluir: () -> Unit,
) {
    var mostrarAntecipacao by remember { mutableStateOf(false) }
    val resumo = state.resumo
    Scaffold(
        topBar = {
            LoanDetailTopBar(resumo = resumo, onVoltar = onVoltar, onEditar = onEditar, onExcluir = onExcluir)
        },
    ) { padding ->
        resumo?.let {
            LoanDetailLista(
                modifier = Modifier.fillMaxSize().padding(padding),
                resumo = it,
                onAntecipar = { mostrarAntecipacao = true },
                onSimulador = onSimulador,
                onPagar = onPagar,
                onReembolso = onReembolso,
            )
        }
    }
    if (mostrarAntecipacao) {
        AntecipacaoReversaDialog(
            onDismiss = { mostrarAntecipacao = false },
            onConfirmar = { qtd, pagoCentavos ->
                onAntecipar(qtd, pagoCentavos)
                mostrarAntecipacao = false
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LoanDetailTopBar(resumo: ResumoEmprestimo?, onVoltar: () -> Unit, onEditar: (String) -> Unit, onExcluir: () -> Unit) {
    TopAppBar(
        title = { Text(resumo?.emprestimo?.apelido ?: "Empréstimo") },
        navigationIcon = {
            IconButton(onClick = onVoltar) {
                Icon(PingoIcons.ArrowLeft, contentDescription = "Voltar")
            }
        },
        actions = {
            resumo?.let {
                IconButton(onClick = { onEditar(it.emprestimo.publicId) }) {
                    Icon(PingoIcons.Pencil, contentDescription = "Editar")
                }
                IconButton(onClick = onExcluir) {
                    Icon(PingoIcons.Trash2, contentDescription = "Excluir")
                }
            }
        },
    )
}

@Composable
private fun LoanDetailLista(
    modifier: Modifier,
    resumo: ResumoEmprestimo,
    onAntecipar: () -> Unit,
    onSimulador: () -> Unit,
    onPagar: (String, Boolean) -> Unit,
    onReembolso: (String) -> Unit,
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            DetalheResumoCard(resumo = resumo, onAntecipar = onAntecipar, onSimulador = onSimulador)
        }
        items(resumo.parcelas, key = { it.publicId }) { parcela ->
            ParcelaItemCard(
                parcela = parcela,
                descontoEmFolha = resumo.emprestimo.descontoEmFolha,
                onPagar = { onPagar(parcela.publicId, resumo.emprestimo.descontoEmFolha) },
                onReembolso = { onReembolso(parcela.publicId) },
            )
        }
    }
}

@Composable
private fun DetalheResumoCard(resumo: ResumoEmprestimo, onAntecipar: () -> Unit, onSimulador: () -> Unit) {
    PingoCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                "Saldo restante: ${Valores.formatar(resumo.saldoDevedorNominalCentavos)}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text("Economia acumulada: ${Valores.formatar(resumo.economiaAcumuladaCentavos)}")
            Text("Parcelas restantes: ${resumo.parcelasRestantes} · CET: ${resumo.emprestimo.cetMensalPercentual}% a.m.")
            if (resumo.parcelasRestantes > 0) {
                Button(onClick = onAntecipar, modifier = Modifier.fillMaxWidth()) {
                    Text("Antecipar parcelas (de trás para frente)")
                }
            }
            OutlinedButton(onClick = onSimulador, modifier = Modifier.fillMaxWidth()) {
                Text("Simular troca ou quitação")
            }
        }
    }
}

@Composable
private fun ParcelaItemCard(parcela: ParcelaEmprestimo, descontoEmFolha: Boolean, onPagar: () -> Unit, onReembolso: () -> Unit) {
    PingoCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Parcela ${parcela.numeroParcela} · ${parcela.dataVencimento}", fontWeight = FontWeight.SemiBold)
                Text(Valores.formatar(parcela.valorNominalCentavos))
            }
            Text(
                "Status: ${parcela.status.name} · Folha: ${parcela.statusConferenciaFolha.name}",
                style = MaterialTheme.typography.bodySmall,
            )
            if (parcela.status == StatusParcelaEmprestimo.PREVISTA || parcela.status == StatusParcelaEmprestimo.ATRASADA) {
                OutlinedButton(onClick = onPagar) {
                    Text(if (descontoEmFolha) "Confirmar desconto em folha" else "Marcar como paga")
                }
            } else if (parcela.statusConferenciaFolha == StatusConferenciaFolha.AGUARDANDO_REEMBOLSO) {
                OutlinedButton(onClick = onReembolso) {
                    Text("Confirmar reembolso recebido")
                }
            }
        }
    }
}

@Composable
private fun AntecipacaoReversaDialog(onDismiss: () -> Unit, onConfirmar: (Int, Long) -> Unit) {
    var quantidade by remember { mutableStateOf("1") }
    var valorPago by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Antecipar últimas parcelas") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = quantidade,
                    onValueChange = { quantidade = it },
                    label = { Text("Quantidade de parcelas (de trás para frente)") },
                )
                OutlinedTextField(
                    value = valorPago,
                    onValueChange = { valorPago = it },
                    label = { Text("Valor efetivamente pago (R$)") },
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
            ) { Text("Confirmar antecipação") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}
