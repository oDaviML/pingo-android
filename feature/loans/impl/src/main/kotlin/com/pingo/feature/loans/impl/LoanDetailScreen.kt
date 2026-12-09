package com.pingo.feature.loans.impl

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pingo.core.designsystem.component.PingoBottomSheet
import com.pingo.core.designsystem.component.PingoButton
import com.pingo.core.designsystem.component.PingoButtonSize
import com.pingo.core.designsystem.component.PingoButtonType
import com.pingo.core.designsystem.component.PingoCard
import com.pingo.core.designsystem.component.PingoCurrencyField
import com.pingo.core.designsystem.component.PingoDestructiveDialog
import com.pingo.core.designsystem.component.PingoElevationLevel
import com.pingo.core.designsystem.component.PingoLinearProgress
import com.pingo.core.designsystem.component.PingoSkeletonList
import com.pingo.core.designsystem.component.PingoStatusTag
import com.pingo.core.designsystem.component.PingoTag
import com.pingo.core.designsystem.component.PingoText
import com.pingo.core.designsystem.component.PingoTextField
import com.pingo.core.designsystem.component.PingoTopBar
import com.pingo.core.designsystem.component.SectionHeader
import com.pingo.core.designsystem.component.pingoElevation
import com.pingo.core.designsystem.icon.PingoIcons
import com.pingo.core.designsystem.theme.PingoRadius
import com.pingo.core.designsystem.theme.PingoSpacing
import com.pingo.core.designsystem.theme.PingoTheme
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
    var mostrarConfirmacaoExclusao by remember { mutableStateOf(false) }
    val resumo = state.resumo

    Box(modifier = Modifier.fillMaxSize().background(PingoTheme.colors.background).systemBarsPadding()) {
        LoanDetailScaffoldColumn(
            state = state,
            resumo = resumo,
            onVoltar = onVoltar,
            onEditar = onEditar,
            onAbrirAntecipacao = { mostrarAntecipacao = true },
            onSolicitarExclusao = { mostrarConfirmacaoExclusao = true },
            onSimulador = onSimulador,
            onPagar = onPagar,
            onReembolso = onReembolso,
        )
        if (mostrarAntecipacao) {
            AntecipacaoReversaSheet(
                onDismiss = { mostrarAntecipacao = false },
                onConfirmar = { qtd, pagoCentavos ->
                    onAntecipar(qtd, pagoCentavos)
                    mostrarAntecipacao = false
                },
            )
        }
        if (mostrarConfirmacaoExclusao && resumo != null) {
            PingoDestructiveDialog(
                title = "Excluir contrato",
                description = "O empréstimo \"${resumo.emprestimo.apelido}\" e suas parcelas serão removidos da sua conta.",
                confirmText = "Excluir",
                onConfirm = {
                    mostrarConfirmacaoExclusao = false
                    onExcluir()
                },
                onDismissRequest = { mostrarConfirmacaoExclusao = false },
            )
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun LoanDetailScaffoldColumn(
    state: LoanDetailUiState,
    resumo: ResumoEmprestimo?,
    onVoltar: () -> Unit,
    onEditar: (String) -> Unit,
    onAbrirAntecipacao: () -> Unit,
    onSolicitarExclusao: () -> Unit,
    onSimulador: () -> Unit,
    onPagar: (String, Boolean) -> Unit,
    onReembolso: (String) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        PingoTopBar(
            title = resumo?.emprestimo?.apelido ?: "Empréstimo",
            onBack = onVoltar,
            actionIcon = if (resumo != null) PingoIcons.Pencil else null,
            actionContentDescription = "Editar",
            onAction = resumo?.let { r -> { onEditar(r.emprestimo.publicId) } },
        )
        when {
            state.carregando -> PingoSkeletonList(count = 4, modifier = Modifier.padding(PingoSpacing.xl))
            resumo != null -> LoanDetailLista(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                resumo = resumo,
                onAntecipar = onAbrirAntecipacao,
                onSimulador = onSimulador,
                onSolicitarExclusao = onSolicitarExclusao,
                onPagar = onPagar,
                onReembolso = onReembolso,
            )
        }
    }
}

@Composable
private fun LoanDetailLista(
    modifier: Modifier,
    resumo: ResumoEmprestimo,
    onAntecipar: () -> Unit,
    onSimulador: () -> Unit,
    onSolicitarExclusao: () -> Unit,
    onPagar: (String, Boolean) -> Unit,
    onReembolso: (String) -> Unit,
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = PingoSpacing.xl, vertical = PingoSpacing.md),
        verticalArrangement = Arrangement.spacedBy(PingoSpacing.md),
    ) {
        item {
            DetalheResumoCard(
                resumo = resumo,
                onAntecipar = onAntecipar,
                onSimulador = onSimulador,
                onSolicitarExclusao = onSolicitarExclusao,
            )
        }
        item { SectionHeader(title = "Parcelas (${resumo.parcelas.size})") }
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
private fun DetalheResumoCard(
    resumo: ResumoEmprestimo,
    onAntecipar: () -> Unit,
    onSimulador: () -> Unit,
    onSolicitarExclusao: () -> Unit,
) {
    val colors = PingoTheme.colors
    val shape = RoundedCornerShape(PingoRadius.xl)
    val pagas = (resumo.emprestimo.totalParcelas - resumo.parcelasRestantes).coerceAtLeast(0)
    val progresso = if (resumo.emprestimo.totalParcelas > 0) pagas.toFloat() / resumo.emprestimo.totalParcelas else 0f

    PingoCard(
        modifier = Modifier.pingoElevation(level = PingoElevationLevel.Level1, shape = shape),
        contentPadding = PingoSpacing.lg,
        gap = PingoSpacing.sm,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(PingoSpacing.sm)) {
            PingoTag(
                label = rotuloModalidade(resumo.emprestimo.modalidade),
                containerColor = colors.primaryContainer,
                contentColor = colors.onPrimaryContainer,
            )
            PingoStatusTag(
                label = "Economia: ${Valores.formatar(resumo.economiaAcumuladaCentavos)}",
                containerColor = colors.incomeContainer,
                contentColor = colors.income,
            )
        }
        PingoText(text = "Saldo restante: ${Valores.formatar(resumo.saldoDevedorNominalCentavos)}", style = PingoTheme.typography.title)
        PingoLinearProgress(progress = progresso)
        PingoText(
            text = "${resumo.parcelasRestantes} de ${resumo.emprestimo.totalParcelas} restantes · " +
                "CET ${resumo.emprestimo.cetMensalPercentual}% a.m.",
            style = PingoTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
        )
        DetalheAcoes(
            mostrarAntecipacao = resumo.parcelasRestantes > 0,
            onAntecipar = onAntecipar,
            onSimulador = onSimulador,
            onSolicitarExclusao = onSolicitarExclusao,
        )
    }
}

@Composable
private fun DetalheAcoes(mostrarAntecipacao: Boolean, onAntecipar: () -> Unit, onSimulador: () -> Unit, onSolicitarExclusao: () -> Unit) {
    if (mostrarAntecipacao) {
        PingoButton(
            text = "Antecipar parcelas (de trás para frente)",
            onClick = onAntecipar,
            type = PingoButtonType.Primary,
            fillWidth = true,
        )
    }
    PingoButton(text = "Simular troca ou quitação", onClick = onSimulador, type = PingoButtonType.Tonal, fillWidth = true)
    PingoButton(text = "Excluir contrato", onClick = onSolicitarExclusao, type = PingoButtonType.Text, fillWidth = true)
}

@Composable
private fun ParcelaItemCard(parcela: ParcelaEmprestimo, descontoEmFolha: Boolean, onPagar: () -> Unit, onReembolso: () -> Unit) {
    val colors = PingoTheme.colors
    val shape = RoundedCornerShape(PingoRadius.xl)
    val (tagBg, tagFg) = when (parcela.status) {
        StatusParcelaEmprestimo.PAGA -> colors.incomeContainer to colors.income
        StatusParcelaEmprestimo.ANTECIPADA -> colors.primaryContainer to colors.onPrimaryContainer
        StatusParcelaEmprestimo.ATRASADA -> colors.expenseContainer to colors.expense
        else -> colors.warningContainer to colors.onWarningContainer
    }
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
            PingoText(text = "Parcela ${parcela.numeroParcela} · ${parcela.dataVencimento}", style = PingoTheme.typography.bodyStrong)
            PingoText(text = Valores.formatar(parcela.valorNominalCentavos), style = PingoTheme.typography.amount)
        }
        PingoStatusTag(
            label = "${parcela.status.name} · ${parcela.statusConferenciaFolha.name}",
            containerColor = tagBg,
            contentColor = tagFg,
        )
        ParcelaAcaoBotao(parcela = parcela, descontoEmFolha = descontoEmFolha, onPagar = onPagar, onReembolso = onReembolso)
    }
}

@Composable
private fun ParcelaAcaoBotao(parcela: ParcelaEmprestimo, descontoEmFolha: Boolean, onPagar: () -> Unit, onReembolso: () -> Unit) {
    if (parcela.status == StatusParcelaEmprestimo.PREVISTA || parcela.status == StatusParcelaEmprestimo.ATRASADA) {
        PingoButton(
            text = if (descontoEmFolha) "Confirmar desconto em folha" else "Marcar como paga",
            onClick = onPagar,
            type = PingoButtonType.Outline,
            size = PingoButtonSize.Small,
            fillWidth = true,
        )
    } else if (parcela.statusConferenciaFolha == StatusConferenciaFolha.AGUARDANDO_REEMBOLSO) {
        PingoButton(
            text = "Confirmar reembolso recebido",
            onClick = onReembolso,
            type = PingoButtonType.Tonal,
            size = PingoButtonSize.Small,
            fillWidth = true,
        )
    }
}

@Composable
private fun AntecipacaoReversaSheet(onDismiss: () -> Unit, onConfirmar: (Int, Long) -> Unit) {
    var quantidade by remember { mutableStateOf("1") }
    var valorPago by remember { mutableStateOf("") }
    PingoBottomSheet(
        onDismissRequest = onDismiss,
        title = "Antecipar últimas parcelas",
        subtitle = "Quite parcelas de trás para frente registrando o desconto real obtido.",
    ) {
        PingoTextField(
            value = quantidade,
            onValueChange = { quantidade = it },
            label = "Quantidade de parcelas",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )
        PingoCurrencyField(
            value = valorPago,
            onValueChange = { valorPago = it },
            label = "Valor efetivamente pago (R$)",
        )
        PingoButton(
            text = "Confirmar antecipação",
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
