package com.pingo.feature.loans.impl

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pingo.core.designsystem.component.PingoButton
import com.pingo.core.designsystem.component.PingoButtonSize
import com.pingo.core.designsystem.component.PingoButtonType
import com.pingo.core.designsystem.component.PingoCard
import com.pingo.core.designsystem.component.PingoElevationLevel
import com.pingo.core.designsystem.component.PingoLinearProgress
import com.pingo.core.designsystem.component.PingoSkeletonList
import com.pingo.core.designsystem.component.PingoStatusTag
import com.pingo.core.designsystem.component.PingoTag
import com.pingo.core.designsystem.component.PingoText
import com.pingo.core.designsystem.component.PingoTopBar
import com.pingo.core.designsystem.component.SectionHeader
import com.pingo.core.designsystem.component.pingoElevation
import com.pingo.core.designsystem.icon.PingoIcons
import com.pingo.core.designsystem.theme.PingoRadius
import com.pingo.core.designsystem.theme.PingoSpacing
import com.pingo.core.designsystem.theme.PingoTheme
import com.pingo.core.model.emprestimo.ItemChecklistConsignado
import com.pingo.core.model.emprestimo.ModalidadeEmprestimo
import com.pingo.core.model.emprestimo.ResumoEmprestimo
import com.pingo.core.ui.EstadoVazioCard
import com.pingo.core.ui.Valores

@Composable
fun LoansListScreen(
    onVoltar: () -> Unit,
    onNovo: () -> Unit,
    onSimulador: () -> Unit,
    onAbrirDetalhe: (String) -> Unit,
    mostrarTopBar: Boolean = true,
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
        mostrarTopBar = mostrarTopBar,
    )
}

@Suppress("LongParameterList")
@Composable
fun LoansListContent(
    state: LoansListUiState,
    onVoltar: () -> Unit,
    onNovo: () -> Unit,
    onSimulador: () -> Unit,
    onAbrirDetalhe: (String) -> Unit,
    onMarcarFolha: (String) -> Unit,
    mostrarTopBar: Boolean = true,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PingoTheme.colors.background)
            .then(if (mostrarTopBar) Modifier.systemBarsPadding() else Modifier),
    ) {
        if (mostrarTopBar) {
            PingoTopBar(
                title = "Empréstimos",
                onBack = onVoltar,
                actionIcon = PingoIcons.Plus,
                actionContentDescription = "Novo empréstimo",
                onAction = onNovo,
            )
        }
        if (state.carregando) {
            PingoSkeletonList(count = 4, modifier = Modifier.padding(PingoSpacing.xl))
        } else {
            LoansListBody(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                state = state,
                onNovo = onNovo,
                onSimulador = onSimulador,
                onAbrirDetalhe = onAbrirDetalhe,
                onMarcarFolha = onMarcarFolha,
            )
        }
    }
}

@Composable
private fun LoansListBody(
    modifier: Modifier,
    state: LoansListUiState,
    onNovo: () -> Unit,
    onSimulador: () -> Unit,
    onAbrirDetalhe: (String) -> Unit,
    onMarcarFolha: (String) -> Unit,
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = PingoSpacing.xl, vertical = PingoSpacing.md),
        verticalArrangement = Arrangement.spacedBy(PingoSpacing.lg),
    ) {
        item { ResumoGeralEmprestimosCard(state = state, onSimulador = onSimulador) }
        if (state.checklistConsignado.isNotEmpty()) {
            item { SectionHeader(title = "Conferência em folha CLT") }
            items(state.checklistConsignado, key = { it.parcelaPublicId }) { item ->
                ChecklistConsignadoCard(item = item, onConferir = { onMarcarFolha(item.parcelaPublicId) })
            }
        }
        item { SectionHeader(title = "Contratos ativos") }
        if (state.resumos.isEmpty()) {
            item {
                EstadoVazioCard(
                    titulo = "Nenhum empréstimo cadastrado",
                    descricao = "Cadastre empréstimos pessoais ou Consignado CLT para acompanhar parcelas, " +
                        "antecipações com desconto e projeção de caixa.",
                    acaoTexto = "Cadastrar empréstimo",
                    onAcao = onNovo,
                )
            }
        } else {
            items(state.resumos, key = { it.emprestimo.publicId }) { resumo ->
                EmprestimoResumoCard(resumo = resumo, onClick = { onAbrirDetalhe(resumo.emprestimo.publicId) })
            }
        }
    }
}

@Composable
private fun ResumoGeralEmprestimosCard(state: LoansListUiState, onSimulador: () -> Unit) {
    val colors = PingoTheme.colors
    val shape = RoundedCornerShape(PingoRadius.xl)
    val progresso = calcularProgressoTotal(state.resumos)

    PingoCard(
        modifier = Modifier.pingoElevation(level = PingoElevationLevel.Level1, shape = shape),
        contentPadding = PingoSpacing.lg,
        gap = PingoSpacing.md,
    ) {
        PingoText(text = "SALDO DEVEDOR RESTANTE", style = PingoTheme.typography.overline, color = colors.onSurfaceVariant)
        PingoText(
            text = Valores.formatar(state.saldoDevedorTotalCentavos),
            style = PingoTheme.typography.display,
            color = colors.onBackground,
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            KpiColuna(rotulo = "Peso mensal", valor = Valores.formatar(state.pesoMensalTotalCentavos), cor = colors.onBackground)
            KpiColuna(
                rotulo = "Economia antecipada",
                valor = "+${Valores.formatar(state.economiaAcumuladaTotalCentavos)}",
                cor = colors.income,
            )
        }
        PingoLinearProgress(progress = progresso)
        PingoButton(text = "Simular antecipação ou troca", onClick = onSimulador, type = PingoButtonType.Tonal, fillWidth = true)
    }
}

@Composable
private fun KpiColuna(rotulo: String, valor: String, cor: androidx.compose.ui.graphics.Color) {
    Column(verticalArrangement = Arrangement.spacedBy(PingoSpacing.xs)) {
        PingoText(text = rotulo, style = PingoTheme.typography.caption, color = PingoTheme.colors.onSurfaceVariant)
        PingoText(text = valor, style = PingoTheme.typography.amount, color = cor)
    }
}

@Composable
private fun ChecklistConsignadoCard(item: ItemChecklistConsignado, onConferir: () -> Unit) {
    val colors = PingoTheme.colors
    val shape = RoundedCornerShape(PingoRadius.xl)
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
            PingoText(
                text = "${item.apelido} · Parcela ${item.numeroParcela}",
                style = PingoTheme.typography.bodyStrong,
                modifier = Modifier.weight(1f),
            )
            PingoStatusTag(label = "Pendente", containerColor = colors.warningContainer, contentColor = colors.onWarningContainer)
        }
        PingoText(
            text = "Vencimento ${item.dataVencimento} · ${Valores.formatar(item.valorNominalCentavos)}",
            style = PingoTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
        )
        PingoButton(
            text = "Confirmar desconto em folha",
            onClick = onConferir,
            type = PingoButtonType.Primary,
            size = PingoButtonSize.Small,
            fillWidth = true,
        )
    }
}

@Composable
private fun EmprestimoResumoCard(resumo: ResumoEmprestimo, onClick: () -> Unit) {
    val colors = PingoTheme.colors
    val shape = RoundedCornerShape(PingoRadius.xl)
    val pagas = (resumo.emprestimo.totalParcelas - resumo.parcelasRestantes).coerceAtLeast(0)
    val progresso = if (resumo.emprestimo.totalParcelas > 0) pagas.toFloat() / resumo.emprestimo.totalParcelas else 0f

    PingoCard(
        modifier = Modifier.pingoElevation(level = PingoElevationLevel.Level1, shape = shape).clickable(onClick = onClick),
        contentPadding = PingoSpacing.lg,
        gap = PingoSpacing.sm,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PingoTag(
                label = rotuloModalidade(resumo.emprestimo.modalidade),
                containerColor = colors.primaryContainer,
                contentColor = colors.onPrimaryContainer,
            )
            PingoText(text = "${Valores.formatar(resumo.emprestimo.valorParcelaCentavos)}/mês", style = PingoTheme.typography.amount)
        }
        PingoText(text = resumo.emprestimo.apelido, style = PingoTheme.typography.bodyStrong)
        PingoLinearProgress(progress = progresso)
        PingoText(
            text = "${resumo.parcelasRestantes} de ${resumo.emprestimo.totalParcelas} restantes · " +
                "CET ${resumo.emprestimo.cetMensalPercentual}% a.m." +
                (resumo.dataPrevistaQuitacao?.let { " · Quitação $it" } ?: ""),
            style = PingoTheme.typography.caption,
            color = colors.onSurfaceVariant,
        )
    }
}

private fun calcularProgressoTotal(resumos: List<ResumoEmprestimo>): Float {
    val totalParcelas = resumos.sumOf { it.emprestimo.totalParcelas }
    if (totalParcelas <= 0) return 0f
    val pagas = resumos.sumOf { (it.emprestimo.totalParcelas - it.parcelasRestantes).coerceAtLeast(0) }
    return pagas.toFloat() / totalParcelas
}

internal fun rotuloModalidade(modalidade: ModalidadeEmprestimo): String = when (modalidade) {
    ModalidadeEmprestimo.CONSIGNADO_CLT -> "Consignado CLT"
    ModalidadeEmprestimo.EMPRESTIMO_PESSOAL -> "Pessoal"
    ModalidadeEmprestimo.FINANCIAMENTO -> "Financiamento"
    ModalidadeEmprestimo.OUTRO -> "Outro"
}
