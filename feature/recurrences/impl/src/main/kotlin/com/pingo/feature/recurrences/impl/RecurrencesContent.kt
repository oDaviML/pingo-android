package com.pingo.feature.recurrences.impl

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pingo.core.designsystem.component.PingoAutoSizeText
import com.pingo.core.designsystem.component.PingoBanner
import com.pingo.core.designsystem.component.PingoBannerTone
import com.pingo.core.designsystem.component.PingoButton
import com.pingo.core.designsystem.component.PingoButtonSize
import com.pingo.core.designsystem.component.PingoButtonType
import com.pingo.core.designsystem.component.PingoCard
import com.pingo.core.designsystem.component.PingoChoiceChip
import com.pingo.core.designsystem.component.PingoDestructiveDialog
import com.pingo.core.designsystem.component.PingoIcon
import com.pingo.core.designsystem.component.PingoSkeletonList
import com.pingo.core.designsystem.component.PingoStatusTag
import com.pingo.core.designsystem.component.PingoText
import com.pingo.core.designsystem.component.PingoTopBar
import com.pingo.core.designsystem.component.SectionHeader
import com.pingo.core.designsystem.component.chart.PingoSubscriptionSuggestionCard
import com.pingo.core.designsystem.component.chart.PingoSubscriptionSuggestionUi
import com.pingo.core.designsystem.icon.PingoIcons
import com.pingo.core.designsystem.theme.PingoRadius
import com.pingo.core.designsystem.theme.PingoSpacing
import com.pingo.core.designsystem.theme.PingoTheme
import com.pingo.core.model.TipoLancamento
import com.pingo.core.model.assinatura.SugestaoDeAssinatura
import com.pingo.core.model.recorrencia.ItemCentralRecorrencia
import com.pingo.core.model.recorrencia.OcorrenciaPendenteUi
import com.pingo.core.model.recorrencia.ResumoCentralRecorrencias
import com.pingo.core.ui.EstadoVazioCard
import com.pingo.core.ui.Valores

@Suppress("LongParameterList")
@Composable
fun RecurrencesContent(
    state: RecurrencesUiState,
    onEvent: (RecurrencesEvent) -> Unit,
    onVoltar: () -> Unit,
    onNovaRecorrencia: () -> Unit,
    onAbrirDetalhe: (String) -> Unit,
    onAbrirConta: (String) -> Unit,
    modifier: Modifier = Modifier,
    mostrarTopBar: Boolean = true,
) {
    val rootModifier = modifier
        .fillMaxSize()
        .background(PingoTheme.colors.background)
        .then(if (mostrarTopBar) Modifier.systemBarsPadding() else Modifier)

    Column(modifier = rootModifier) {
        if (mostrarTopBar) {
            PingoTopBar(
                title = "Recorrências",
                onBack = onVoltar,
                actionIcon = PingoIcons.Plus,
                actionContentDescription = "Nova recorrência",
                onAction = onNovaRecorrencia,
            )
        }

        when {
            state.carregando -> PingoSkeletonList(count = SKELETON_COUNT, modifier = Modifier.padding(PingoSpacing.lg))
            state.vazio -> EstadoVazioRecorrencias(onNovaRecorrencia = onNovaRecorrencia)
            else -> ConteudoCentralRecorrencias(
                state = state,
                onEvent = onEvent,
                onNovaRecorrencia = onNovaRecorrencia,
                onAbrirDetalhe = onAbrirDetalhe,
                onAbrirConta = onAbrirConta,
            )
        }
    }

    state.confirmacaoCancelamento?.let { alvo ->
        PingoDestructiveDialog(
            title = "Cancelar assinatura?",
            description = "Você deixará de acompanhar ${alvo.titulo} como assinatura. Os lançamentos registrados continuam salvos.",
            confirmText = "Remover assinatura",
            onConfirm = { onEvent(RecurrencesEvent.ConfirmarCancelamentoAssinatura) },
            onDismissRequest = { onEvent(RecurrencesEvent.DispensarCancelamentoAssinatura) },
        )
    }
}

@Composable
private fun EstadoVazioRecorrencias(onNovaRecorrencia: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(PingoSpacing.lg),
        contentAlignment = Alignment.Center,
    ) {
        EstadoVazioCard(
            titulo = "Nenhuma recorrência cadastrada",
            descricao = "Cadastre seu salário, aluguel ou contas fixas para acompanhar e registrar automaticamente.",
            acaoTexto = "Criar primeira recorrência",
            onAcao = onNovaRecorrencia,
            acaoModifier = Modifier.testTag("cta-primeira-recorrencia"),
        )
    }
}

@Composable
private fun ConteudoCentralRecorrencias(
    state: RecurrencesUiState,
    onEvent: (RecurrencesEvent) -> Unit,
    onNovaRecorrencia: () -> Unit,
    onAbrirDetalhe: (String) -> Unit,
    onAbrirConta: (String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("lista-central-recorrencias"),
        contentPadding = PaddingValues(PingoSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(PingoSpacing.lg),
    ) {
        itemErroCentral(erroAcao = state.erroAcao, onDispensar = { onEvent(RecurrencesEvent.DispensarErro) })
        item(key = "resumo-central") { ResumoCentralCard(resumo = state.resumo, onNovaRecorrencia = onNovaRecorrencia) }
        itensPendentesCentral(
            pendentes = state.pendentes,
            processandoId = state.processandoOcorrenciaId,
            onEvent = onEvent,
            onAbrirDetalhe = onAbrirDetalhe,
        )
        itensSugestoesAssinatura(
            sugestoes = state.sugestoesAssinatura,
            onConfirmar = { onEvent(RecurrencesEvent.ConfirmarSugestaoAssinatura(it)) },
            onRecusar = { onEvent(RecurrencesEvent.RecusarSugestaoAssinatura(it)) },
        )
        item(key = "filtros-recorrencias") {
            FiltrosRecorrenciaRow(
                selecionado = state.filtroSelecionado,
                onSelecionar = { onEvent(RecurrencesEvent.SelecionarFiltro(it)) },
            )
        }
        itensListaCentral(
            itensFiltrados = state.itensFiltrados,
            onAbrirDetalhe = onAbrirDetalhe,
            onAbrirConta = onAbrirConta,
            onSolicitarCancelamentoAssinatura = { id, titulo ->
                onEvent(RecurrencesEvent.SolicitarCancelamentoAssinatura(id, titulo))
            },
        )
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.itemErroCentral(erroAcao: String?, onDispensar: () -> Unit) {
    erroAcao?.let { erro ->
        item(key = "erro-acao") {
            PingoBanner(title = erro, tone = PingoBannerTone.Error, onClick = onDispensar, showTrailingChevron = false)
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.itensPendentesCentral(
    pendentes: List<OcorrenciaPendenteUi>,
    processandoId: String?,
    onEvent: (RecurrencesEvent) -> Unit,
    onAbrirDetalhe: (String) -> Unit,
) {
    if (pendentes.isEmpty()) {
        return
    }
    item(key = "cabecalho-pendentes") {
        SectionHeader(title = "Aguardando confirmação (${pendentes.size})")
    }
    items(pendentes, key = { "pendente-${it.ocorrenciaPublicId}" }) { pendente ->
        OcorrenciaPendenteCard(
            item = pendente,
            processando = processandoId == pendente.ocorrenciaPublicId,
            onConfirmar = { onEvent(RecurrencesEvent.ConfirmarOcorrencia(pendente.ocorrenciaPublicId)) },
            onPular = { onEvent(RecurrencesEvent.PularOcorrencia(pendente.ocorrenciaPublicId)) },
            onAbrirDetalhe = { onAbrirDetalhe(pendente.recorrenciaPublicId) },
        )
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.itensSugestoesAssinatura(
    sugestoes: List<SugestaoDeAssinatura>,
    onConfirmar: (SugestaoDeAssinatura) -> Unit,
    onRecusar: (SugestaoDeAssinatura) -> Unit,
) {
    if (sugestoes.isEmpty()) {
        return
    }
    item(key = "cabecalho-sugestoes-assinatura") {
        SectionHeader(title = "Assinaturas detectadas (${sugestoes.size})")
    }
    items(sugestoes, key = { "sugestao-${it.chave.instrumentoPublicId}-${it.chave.estabelecimentoNormalizado}" }) { sugestao ->
        PingoSubscriptionSuggestionCard(
            state = PingoSubscriptionSuggestionUi(
                merchant = sugestao.estabelecimentoExibicao,
                instrumentName = "Cobrança recorrente",
                amountFormatted = Valores.formatar(sugestao.valorReferenciaCentavos),
                tagLabel = if (sugestao.porCategoria) "Assinatura · Mensal" else "Parece assinatura · Mensal",
                nextChargeLabel = "Próxima cobrança: ${formatarDataCurta(sugestao.proximaCobrancaEstimada)}",
            ),
            onConfirm = { onConfirmar(sugestao) },
            onDismiss = { onRecusar(sugestao) },
        )
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.itensListaCentral(
    itensFiltrados: List<ItemCentralRecorrencia>,
    onAbrirDetalhe: (String) -> Unit,
    onAbrirConta: (String) -> Unit,
    onSolicitarCancelamentoAssinatura: (String, String) -> Unit,
) {
    if (itensFiltrados.isEmpty()) {
        item(key = "filtro-vazio") {
            PingoCard {
                PingoText(
                    text = "Nenhuma recorrência neste filtro.",
                    style = PingoTheme.typography.bodySmall,
                    color = PingoTheme.colors.onSurfaceVariant,
                )
            }
        }
    } else {
        items(itensFiltrados, key = { it.id }) { item ->
            ItemCentralRecorrenciaCard(
                item = item,
                onAbrirDetalhe = onAbrirDetalhe,
                onAbrirConta = onAbrirConta,
                onSolicitarCancelamentoAssinatura = onSolicitarCancelamentoAssinatura,
            )
        }
    }
}

@Composable
private fun ResumoCentralCard(resumo: ResumoCentralRecorrencias, onNovaRecorrencia: () -> Unit) {
    val colors = PingoTheme.colors
    PingoCard {
        CabecalhoResumoCentral(ativasCount = resumo.ativasCount, onNovaRecorrencia = onNovaRecorrencia)
        MetricasResumoCentral(resumo = resumo)
        val proximaData = resumo.proximaData
        val proximaDesc = resumo.proximaDescricao
        if (proximaData != null && proximaDesc != null) {
            PingoText(
                text = "Próxima prevista: $proximaDesc em ${formatarDataCurta(proximaData)}",
                style = PingoTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun CabecalhoResumoCentral(ativasCount: Int, onNovaRecorrencia: () -> Unit) {
    val colors = PingoTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            PingoText(text = "Compromissos mensais", style = PingoTheme.typography.subtitle, color = colors.onBackground)
            PingoText(text = "$ativasCount recorrência(s) ativa(s)", style = PingoTheme.typography.caption, color = colors.onSurfaceVariant)
        }
        PingoButton(
            text = "+ Nova",
            onClick = onNovaRecorrencia,
            size = PingoButtonSize.Small,
            type = PingoButtonType.Tonal,
            modifier = Modifier.testTag("botao-nova-recorrencia"),
        )
    }
}

@Composable
private fun MetricasResumoCentral(resumo: ResumoCentralRecorrencias) {
    val colors = PingoTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(PingoSpacing.sm),
    ) {
        ResumoMetricBox(
            titulo = "Receitas",
            valor = Valores.formatar(resumo.receitasFixasCentavos),
            cor = colors.income,
            modifier = Modifier.weight(1f),
        )
        ResumoMetricBox(
            titulo = "Despesas",
            valor = Valores.formatar(resumo.despesasFixasCentavos),
            cor = colors.expense,
            modifier = Modifier.weight(1f),
        )
        ResumoMetricBox(
            titulo = "Benefícios",
            valor = Valores.formatar(resumo.beneficiosPrevistosCentavos),
            cor = colors.brand,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ResumoMetricBox(titulo: String, valor: String, cor: Color, modifier: Modifier = Modifier) {
    val colors = PingoTheme.colors
    Column(
        modifier = modifier
            .background(color = colors.surfaceVariant, shape = RoundedCornerShape(PingoRadius.md))
            .padding(PingoSpacing.sm),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        PingoText(
            text = titulo,
            style = PingoTheme.typography.caption,
            color = colors.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        PingoAutoSizeText(
            text = valor,
            style = PingoTheme.typography.label.copy(fontFeatureSettings = "tnum"),
            color = cor,
            minFontSize = 9.sp,
            maxFontSize = 14.sp,
        )
    }
}

@Composable
private fun OcorrenciaPendenteCard(
    item: OcorrenciaPendenteUi,
    processando: Boolean,
    onConfirmar: () -> Unit,
    onPular: () -> Unit,
    onAbrirDetalhe: () -> Unit,
) {
    PingoCard(
        modifier = Modifier
            .clip(RoundedCornerShape(PingoRadius.xl))
            .clickable(role = Role.Button, onClick = onAbrirDetalhe),
        gap = PingoSpacing.sm,
    ) {
        CabecalhoPendenteCard(item = item)
        BotoesAcaoOcorrencia(
            ocorrenciaPublicId = item.ocorrenciaPublicId,
            processando = processando,
            onConfirmar = onConfirmar,
            onPular = onPular,
        )
    }
}

@Composable
private fun CabecalhoPendenteCard(item: OcorrenciaPendenteUi) {
    val colors = PingoTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            PingoText(text = item.descricao, style = PingoTheme.typography.bodyStrong, color = colors.onBackground)
            PingoText(
                text = "${descreverApelidosVinculo(
                    item.contaApelido,
                    item.instrumentoApelido,
                )} · Prevista ${formatarDataCurta(item.dataPrevista)}",
                style = PingoTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }
        PingoText(
            text = Valores.assinado(item.valorPrevistoCentavos, item.tipo),
            style = PingoTheme.typography.amount,
            color = Valores.corDoTipo(item.tipo, colors),
        )
    }
}

@Composable
private fun BotoesAcaoOcorrencia(ocorrenciaPublicId: String, processando: Boolean, onConfirmar: () -> Unit, onPular: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(PingoSpacing.sm)) {
        PingoButton(
            text = "Confirmar",
            onClick = onConfirmar,
            type = PingoButtonType.Primary,
            size = PingoButtonSize.Small,
            enabled = !processando,
            loading = processando,
            modifier = Modifier.weight(1f).testTag("confirmar-ocorrencia-$ocorrenciaPublicId"),
        )
        PingoButton(
            text = "Pular",
            onClick = onPular,
            type = PingoButtonType.Outline,
            size = PingoButtonSize.Small,
            enabled = !processando,
            modifier = Modifier.weight(1f).testTag("pular-ocorrencia-$ocorrenciaPublicId"),
        )
    }
}

@Composable
private fun FiltrosRecorrenciaRow(selecionado: FiltroRecorrencia, onSelecionar: (FiltroRecorrencia) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(PingoSpacing.sm),
    ) {
        FiltroRecorrencia.entries.forEach { filtro ->
            PingoChoiceChip(
                text = filtro.rotulo,
                selected = filtro == selecionado,
                onClick = { onSelecionar(filtro) },
                modifier = Modifier.testTag("filtro-${filtro.name.lowercase()}"),
            )
        }
    }
}

@Composable
private fun ItemCentralRecorrenciaCard(
    item: ItemCentralRecorrencia,
    onAbrirDetalhe: (String) -> Unit,
    onAbrirConta: (String) -> Unit,
    onSolicitarCancelamentoAssinatura: (String, String) -> Unit,
) {
    when (item) {
        is ItemCentralRecorrencia.Manual -> ManualRecorrenciaRow(
            item = item,
            onClick = { onAbrirDetalhe(item.recorrencia.publicId) },
        )
        is ItemCentralRecorrencia.RecargaVoucher -> VoucherRecorrenciaRow(
            item = item,
            onClick = { onAbrirConta(item.instrumento.contaPublicId) },
        )
        is ItemCentralRecorrencia.AssinaturaConfirmada -> AssinaturaRecorrenciaRow(
            item = item,
            onClick = { onSolicitarCancelamentoAssinatura(item.assinatura.publicId, item.titulo) },
        )
    }
}

@Composable
private fun ManualRecorrenciaRow(item: ItemCentralRecorrencia.Manual, onClick: () -> Unit) {
    val colors = PingoTheme.colors
    val proxima = item.proximaData?.let { " · Próxima ${formatarDataCurta(it)}" }.orEmpty()
    val regra = "${descreverRegraDia(item.recorrencia.regraDia, item.recorrencia.diaReferencia)}$proxima"
    val subtitulo = "${descreverVinculo(item.conta, item.instrumento)} · $regra"

    PingoCard(
        modifier = Modifier
            .clip(RoundedCornerShape(PingoRadius.xl))
            .clickable(role = Role.Button, onClick = onClick)
            .testTag("item-recorrencia-${item.recorrencia.publicId}"),
        gap = PingoSpacing.sm,
    ) {
        CabecalhoItemRecorrencia(
            icone = if (item.tipo == TipoLancamento.RECEITA) PingoIcons.ArrowDownLeft else PingoIcons.Repeat,
            titulo = item.titulo,
            subtitulo = subtitulo,
            valorCentavos = item.valorCentavos,
            tipo = item.tipo,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(PingoSpacing.sm)) {
            PingoStatusTag(
                label = rotuloDoModo(item.recorrencia.modo),
                containerColor = colors.primaryContainer,
                contentColor = colors.onPrimaryContainer,
            )
            if (!item.ativa) {
                PingoStatusTag(label = "Pausada", containerColor = colors.surfaceVariant, contentColor = colors.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun VoucherRecorrenciaRow(item: ItemCentralRecorrencia.RecargaVoucher, onClick: () -> Unit) {
    val colors = PingoTheme.colors
    val proxima = item.proximaData?.let { " · Próxima ${formatarDataCurta(it)}" }.orEmpty()
    val regraDia = item.instrumento.regraDiaRecarga ?: com.pingo.core.model.recorrencia.RegraDiaRecorrencia.DIA_FIXO
    val subtitulo = "${descreverVinculo(
        item.conta,
        item.instrumento,
    )} · ${descreverRegraDia(regraDia, item.instrumento.diaRecarga)}$proxima"

    PingoCard(
        modifier = Modifier
            .clip(RoundedCornerShape(PingoRadius.xl))
            .clickable(role = Role.Button, onClick = onClick)
            .testTag("item-voucher-${item.instrumento.publicId}"),
        gap = PingoSpacing.sm,
    ) {
        CabecalhoItemRecorrencia(
            icone = PingoIcons.Wallet,
            titulo = item.titulo,
            subtitulo = subtitulo,
            valorCentavos = item.valorCentavos,
            tipo = TipoLancamento.RECEITA,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(PingoSpacing.sm)) {
            PingoStatusTag(label = "Recarga de benefício", containerColor = colors.incomeContainer, contentColor = colors.income)
            PingoStatusTag(label = "Editar na conta", containerColor = colors.surfaceVariant, contentColor = colors.onSurfaceVariant)
        }
    }
}

@Composable
private fun CabecalhoItemRecorrencia(
    icone: androidx.compose.ui.graphics.vector.ImageVector,
    titulo: String,
    subtitulo: String,
    valorCentavos: Long,
    tipo: TipoLancamento,
) {
    val colors = PingoTheme.colors
    val corTipo = Valores.corDoTipo(tipo, colors)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(PingoSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PingoIcon(imageVector = icone, contentDescription = null, modifier = Modifier.size(20.dp), tint = corTipo)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            PingoText(text = titulo, style = PingoTheme.typography.bodyStrong, color = colors.onBackground)
            PingoText(text = subtitulo, style = PingoTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
        PingoText(text = Valores.assinado(valorCentavos, tipo), style = PingoTheme.typography.amount, color = corTipo)
    }
}

@Composable
private fun AssinaturaRecorrenciaRow(item: ItemCentralRecorrencia.AssinaturaConfirmada, onClick: () -> Unit) {
    val colors = PingoTheme.colors
    val proxima = item.proximaData?.let { " · Próxima ${formatarDataCurta(it)}" }.orEmpty()
    val subtitulo = "${descreverVinculo(item.conta, item.instrumento)} · Mensal$proxima"

    PingoCard(
        modifier = Modifier
            .clip(RoundedCornerShape(PingoRadius.xl))
            .clickable(role = Role.Button, onClick = onClick)
            .testTag("item-assinatura-${item.assinatura.publicId}"),
        gap = PingoSpacing.sm,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(PingoSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PingoIcon(
                imageVector = PingoIcons.Sparkles,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = colors.brand,
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                PingoText(text = item.titulo, style = PingoTheme.typography.bodyStrong, color = colors.onBackground)
                PingoText(text = subtitulo, style = PingoTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }
            PingoText(
                text = Valores.assinado(item.valorCentavos, TipoLancamento.DESPESA),
                style = PingoTheme.typography.amount,
                color = colors.expense,
            )
        }
        PingoStatusTag(
            label = "Detectada automaticamente",
            containerColor = colors.surfaceVariant,
            contentColor = colors.onSurfaceVariant,
        )
    }
}

private const val SKELETON_COUNT = 4
