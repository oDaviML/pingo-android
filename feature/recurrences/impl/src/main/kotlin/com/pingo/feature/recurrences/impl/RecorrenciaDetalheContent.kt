package com.pingo.feature.recurrences.impl

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.pingo.core.designsystem.component.PingoBanner
import com.pingo.core.designsystem.component.PingoBannerTone
import com.pingo.core.designsystem.component.PingoButton
import com.pingo.core.designsystem.component.PingoButtonSize
import com.pingo.core.designsystem.component.PingoButtonType
import com.pingo.core.designsystem.component.PingoCard
import com.pingo.core.designsystem.component.PingoDestructiveDialog
import com.pingo.core.designsystem.component.PingoSkeletonList
import com.pingo.core.designsystem.component.PingoStatusTag
import com.pingo.core.designsystem.component.PingoText
import com.pingo.core.designsystem.component.PingoTopBar
import com.pingo.core.designsystem.component.SectionHeader
import com.pingo.core.designsystem.icon.PingoIcons
import com.pingo.core.designsystem.theme.PingoRadius
import com.pingo.core.designsystem.theme.PingoSpacing
import com.pingo.core.designsystem.theme.PingoTheme
import com.pingo.core.model.recorrencia.DetalheRecorrenciaCompleto
import com.pingo.core.model.recorrencia.OcorrenciaRecorrencia
import com.pingo.core.model.recorrencia.StatusOcorrenciaRecorrencia
import com.pingo.core.ui.EstadoVazioCard
import com.pingo.core.ui.Valores

@Composable
fun RecorrenciaDetalheContent(
    state: RecorrenciaDetalheUiState,
    onEvent: (RecorrenciaDetalheEvent) -> Unit,
    onVoltar: () -> Unit,
    onEditar: (String) -> Unit,
    onAbrirLancamento: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val detalhe = state.detalhe

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PingoTheme.colors.background)
            .systemBarsPadding(),
    ) {
        PingoTopBar(
            title = detalhe?.recorrencia?.descricao ?: "Recorrência",
            onBack = onVoltar,
            actionIcon = if (detalhe != null) PingoIcons.Pencil else null,
            actionContentDescription = "Editar recorrência",
            onAction = if (detalhe != null) ({ onEditar(detalhe.recorrencia.publicId) }) else null,
        )

        when {
            state.carregando -> PingoSkeletonList(count = SKELETON_DETALHE, modifier = Modifier.padding(PingoSpacing.lg))
            state.naoEncontrada || detalhe == null -> RecorrenciaNaoEncontradaCard(onVoltar = onVoltar)
            else -> ListaDetalheRecorrencia(
                state = state,
                detalhe = detalhe,
                onEvent = onEvent,
                onEditar = { onEditar(detalhe.recorrencia.publicId) },
                onAbrirLancamento = onAbrirLancamento,
            )
        }
    }

    if (state.confirmarExclusaoVisivel && detalhe != null) {
        PingoDestructiveDialog(
            title = "Excluir recorrência?",
            description = "A recorrência \"${detalhe.recorrencia.descricao}\" deixará de gerar ocorrências futuras.",
            confirmText = "Excluir",
            onConfirm = { onEvent(RecorrenciaDetalheEvent.ConfirmarExclusao) },
            onDismissRequest = { onEvent(RecorrenciaDetalheEvent.CancelarExclusao) },
            confirmLoading = state.processando,
        )
    }
}

@Composable
private fun RecorrenciaNaoEncontradaCard(onVoltar: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(PingoSpacing.lg),
        contentAlignment = Alignment.Center,
    ) {
        EstadoVazioCard(
            titulo = "Recorrência não encontrada",
            descricao = "Ela pode ter sido removida ou sincronizada em outro dispositivo.",
            acaoTexto = "Voltar",
            onAcao = onVoltar,
        )
    }
}

@Composable
private fun ListaDetalheRecorrencia(
    state: RecorrenciaDetalheUiState,
    detalhe: DetalheRecorrenciaCompleto,
    onEvent: (RecorrenciaDetalheEvent) -> Unit,
    onEditar: () -> Unit,
    onAbrirLancamento: (String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("detalhe-recorrencia"),
        contentPadding = PaddingValues(PingoSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(PingoSpacing.lg),
    ) {
        state.erro?.let { erro ->
            item(key = "erro") {
                PingoBanner(
                    title = erro,
                    tone = PingoBannerTone.Error,
                    onClick = { onEvent(RecorrenciaDetalheEvent.DispensarErro) },
                    showTrailingChevron = false,
                )
            }
        }
        item(key = "cabecalho-detalhe") { ResumoDetalheCard(detalhe = detalhe) }
        item(key = "acoes-detalhe") {
            AcoesDetalheRow(
                ativa = detalhe.recorrencia.ativa,
                processando = state.processando,
                onEditar = onEditar,
                onAlternarAtiva = { onEvent(RecorrenciaDetalheEvent.AlternarAtiva) },
                onSolicitarExclusao = { onEvent(RecorrenciaDetalheEvent.SolicitarExclusao) },
            )
        }
        item(key = "titulo-historico") { SectionHeader(title = "Histórico de ocorrências") }
        itensHistoricoDetalhe(state, detalhe.ocorrencias, onEvent, onAbrirLancamento)
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.itensHistoricoDetalhe(
    state: RecorrenciaDetalheUiState,
    ocorrencias: List<OcorrenciaRecorrencia>,
    onEvent: (RecorrenciaDetalheEvent) -> Unit,
    onAbrirLancamento: (String) -> Unit,
) {
    if (ocorrencias.isEmpty()) {
        item(key = "historico-vazio") {
            PingoCard {
                PingoText(
                    text = "Nenhuma ocorrência gerada ainda para esta recorrência.",
                    style = PingoTheme.typography.bodySmall,
                    color = PingoTheme.colors.onSurfaceVariant,
                )
            }
        }
    } else {
        items(ocorrencias, key = { it.publicId }) { ocorrencia ->
            OcorrenciaHistoricoCard(
                ocorrencia = ocorrencia,
                processando = state.processandoOcorrenciaId == ocorrencia.publicId,
                onConfirmar = { onEvent(RecorrenciaDetalheEvent.ConfirmarOcorrencia(ocorrencia.publicId)) },
                onPular = { onEvent(RecorrenciaDetalheEvent.PularOcorrencia(ocorrencia.publicId)) },
                onAbrirLancamento = onAbrirLancamento,
            )
        }
    }
}

@Composable
private fun ResumoDetalheCard(detalhe: DetalheRecorrenciaCompleto) {
    val colors = PingoTheme.colors
    val rec = detalhe.recorrencia
    PingoCard(gap = PingoSpacing.sm) {
        CabecalhoResumoDetalhe(detalhe = detalhe)
        PingoText(
            text = descreverVinculo(detalhe.conta, detalhe.instrumento),
            style = PingoTheme.typography.body,
            color = colors.onBackground,
        )
        PingoText(
            text = "${descreverRegraDia(rec.regraDia, rec.diaReferencia)} · ${rotuloDoModo(rec.modo)}",
            style = PingoTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
        )
        detalhe.categoria?.let { categoria ->
            PingoText(text = "Categoria: ${categoria.nome}", style = PingoTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
        detalhe.proximaData?.let { proxima ->
            PingoText(
                text = "Próxima prevista: ${formatarDataCompleta(proxima)}",
                style = PingoTheme.typography.bodySmall,
                color = colors.brand,
            )
        }
    }
}

@Composable
private fun CabecalhoResumoDetalhe(detalhe: DetalheRecorrenciaCompleto) {
    val colors = PingoTheme.colors
    val rec = detalhe.recorrencia
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PingoText(
            text = Valores.assinado(rec.valorPrevistoCentavos, rec.tipo),
            style = PingoTheme.typography.display,
            color = Valores.corDoTipo(rec.tipo, colors),
        )
        PingoStatusTag(
            label = if (rec.ativa) "Ativa" else "Pausada",
            containerColor = if (rec.ativa) colors.incomeContainer else colors.surfaceVariant,
            contentColor = if (rec.ativa) colors.income else colors.onSurfaceVariant,
        )
    }
}

@Composable
private fun AcoesDetalheRow(
    ativa: Boolean,
    processando: Boolean,
    onEditar: () -> Unit,
    onAlternarAtiva: () -> Unit,
    onSolicitarExclusao: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(PingoSpacing.sm),
    ) {
        PingoButton(
            text = "Editar",
            onClick = onEditar,
            type = PingoButtonType.Tonal,
            size = PingoButtonSize.Small,
            enabled = !processando,
            modifier = Modifier
                .weight(1f)
                .testTag("botao-editar-recorrencia"),
        )
        PingoButton(
            text = if (ativa) "Pausar" else "Reativar",
            onClick = onAlternarAtiva,
            type = PingoButtonType.Outline,
            size = PingoButtonSize.Small,
            enabled = !processando,
            modifier = Modifier
                .weight(1f)
                .testTag("botao-pausar-recorrencia"),
        )
        PingoButton(
            text = "Excluir",
            onClick = onSolicitarExclusao,
            type = PingoButtonType.Danger,
            size = PingoButtonSize.Small,
            enabled = !processando,
            modifier = Modifier
                .weight(1f)
                .testTag("botao-excluir-recorrencia"),
        )
    }
}

@Composable
private fun OcorrenciaHistoricoCard(
    ocorrencia: OcorrenciaRecorrencia,
    processando: Boolean,
    onConfirmar: () -> Unit,
    onPular: () -> Unit,
    onAbrirLancamento: (String) -> Unit,
) {
    val lancamentoId = ocorrencia.lancamentoPublicId
    val cardModifier = if (lancamentoId != null) {
        Modifier.clip(RoundedCornerShape(PingoRadius.xl)).clickable(role = Role.Button, onClick = { onAbrirLancamento(lancamentoId) })
    } else {
        Modifier
    }

    PingoCard(modifier = cardModifier.testTag("ocorrencia-${ocorrencia.publicId}"), gap = PingoSpacing.sm) {
        CorpoOcorrenciaHistorico(ocorrencia = ocorrencia)
        if (ocorrencia.status == StatusOcorrenciaRecorrencia.PENDENTE) {
            AcoesOcorrenciaPendenteHistorico(processando = processando, onConfirmar = onConfirmar, onPular = onPular)
        }
    }
}

@Composable
private fun CorpoOcorrenciaHistorico(ocorrencia: OcorrenciaRecorrencia) {
    val colors = PingoTheme.colors
    val (bgStatus, fgStatus) = when (ocorrencia.status) {
        StatusOcorrenciaRecorrencia.PENDENTE -> colors.warningContainer to colors.onWarningContainer
        StatusOcorrenciaRecorrencia.EFETIVADA, StatusOcorrenciaRecorrencia.CONCILIADA -> colors.incomeContainer to colors.income
        StatusOcorrenciaRecorrencia.PULADA -> colors.surfaceVariant to colors.onSurfaceVariant
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            PingoText(
                text = formatarCompetencia(ocorrencia.competenciaMes),
                style = PingoTheme.typography.bodyStrong,
                color = colors.onBackground,
            )
            PingoText(
                text = "Prevista para ${formatarDataCompleta(ocorrencia.dataPrevista)}",
                style = PingoTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            PingoText(
                text = Valores.formatar(ocorrencia.valorPrevistoCentavos),
                style = PingoTheme.typography.amount,
                color = colors.onBackground,
            )
            PingoStatusTag(label = rotuloStatusOcorrencia(ocorrencia.status), containerColor = bgStatus, contentColor = fgStatus)
        }
    }
}

@Composable
private fun AcoesOcorrenciaPendenteHistorico(processando: Boolean, onConfirmar: () -> Unit, onPular: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(PingoSpacing.sm)) {
        PingoButton(
            text = "Confirmar",
            onClick = onConfirmar,
            type = PingoButtonType.Primary,
            size = PingoButtonSize.Small,
            enabled = !processando,
            loading = processando,
            modifier = Modifier.weight(1f),
        )
        PingoButton(
            text = "Pular",
            onClick = onPular,
            type = PingoButtonType.Outline,
            size = PingoButtonSize.Small,
            enabled = !processando,
            modifier = Modifier.weight(1f),
        )
    }
}

private const val SKELETON_DETALHE = 4
