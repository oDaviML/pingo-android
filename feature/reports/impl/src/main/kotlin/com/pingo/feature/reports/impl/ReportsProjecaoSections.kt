package com.pingo.feature.reports.impl

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pingo.core.designsystem.component.PingoButton
import com.pingo.core.designsystem.component.PingoButtonType
import com.pingo.core.designsystem.component.PingoCard
import com.pingo.core.designsystem.component.PingoChoiceChip
import com.pingo.core.designsystem.component.PingoDeficitAlertCard
import com.pingo.core.designsystem.component.PingoElevationLevel
import com.pingo.core.designsystem.component.PingoLinearProgress
import com.pingo.core.designsystem.component.PingoStatusTag
import com.pingo.core.designsystem.component.PingoText
import com.pingo.core.designsystem.component.SectionHeader
import com.pingo.core.designsystem.component.chart.PingoChartSummaryMetric
import com.pingo.core.designsystem.component.chart.PingoDonutChart
import com.pingo.core.designsystem.component.chart.PingoDonutSlice
import com.pingo.core.designsystem.component.chart.PingoIncomeExpenseBars
import com.pingo.core.designsystem.component.chart.PingoIncomeExpensePoint
import com.pingo.core.designsystem.component.pingoElevation
import com.pingo.core.designsystem.theme.PingoRadius
import com.pingo.core.designsystem.theme.PingoSpacing
import com.pingo.core.designsystem.theme.PingoTheme
import com.pingo.core.model.emprestimo.ItemDividaFinanceira
import com.pingo.core.model.emprestimo.MarcoAlivioDivida
import com.pingo.core.model.emprestimo.MesProjetadoFluxoCaixa
import com.pingo.core.model.emprestimo.PainelDividasFinanceiras
import com.pingo.core.model.emprestimo.ProjecaoFluxoCaixa
import com.pingo.core.ui.EstadoVazioCard
import com.pingo.core.ui.Valores
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private val LOCALE_PT = Locale.forLanguageTag("pt-BR")
private val MES_CURTO_FORMAT = DateTimeFormatter.ofPattern("MMM", LOCALE_PT)
private val MES_LONGO_FORMAT = DateTimeFormatter.ofPattern("MMMM yyyy", LOCALE_PT)

@Composable
fun FluxoDeCaixaPlanoScreen(
    onAbrirEmprestimos: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ReportsProjecaoViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = PingoSpacing.xl, vertical = PingoSpacing.md)
            .testTag("plano-fluxo-conteudo"),
        verticalArrangement = Arrangement.spacedBy(PingoSpacing.lg),
    ) {
        SecaoDividasEProjecao(
            state = state,
            onSelecionarHorizonte = viewModel::selecionarHorizonte,
            onAbrirEmprestimos = onAbrirEmprestimos,
        )
        Spacer(modifier = Modifier.height(72.dp))
    }
}

@Composable
fun SecaoDividasEProjecao(state: ReportsProjecaoUiState, onSelecionarHorizonte: (Int) -> Unit, onAbrirEmprestimos: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(PingoSpacing.lg)) {
        state.projecao?.let { projecao ->
            SecaoFuturoDoOrcamento(
                parametros = state.parametros,
                projecao = projecao,
                onSelecionarHorizonte = onSelecionarHorizonte,
            )
            if (projecao.marcosAlivio.isNotEmpty()) {
                SecaoMarcosAlivio(marcos = projecao.marcosAlivio)
            }
        }
        state.painelDividas?.let { painel ->
            SecaoComprometimentoDoMes(painel = painel, onAbrirEmprestimos = onAbrirEmprestimos)
        }
    }
}

@Composable
private fun SecaoComprometimentoDoMes(painel: PainelDividasFinanceiras, onAbrirEmprestimos: () -> Unit) {
    SectionHeader(title = "Comprometimento do mês")
    val dividas = painel.custoMensalDividasCentavos.coerceAtLeast(0L)
    val consumo = painel.custoMensalConsumoCentavos.coerceAtLeast(0L)
    if (dividas == 0L && consumo == 0L && painel.itensPriorizados.isEmpty()) {
        EstadoVazioCard(
            titulo = "Sem dívidas ou gastos neste mês",
            descricao = "Cadastre empréstimos ou registre lançamentos para comparar dívidas e consumo.",
            acaoTexto = "Ver empréstimos",
            onAcao = onAbrirEmprestimos,
        )
        return
    }
    if (dividas > 0L || consumo > 0L) {
        DonutDividasVsConsumoCard(dividas = dividas, consumo = consumo, totalRestante = painel.totalNominalDividasCentavos)
    }
    if (painel.itensPriorizados.isNotEmpty()) {
        CardDividasPriorizadas(painel = painel, onAbrirEmprestimos = onAbrirEmprestimos)
    }
}

@Composable
private fun DonutDividasVsConsumoCard(dividas: Long, consumo: Long, totalRestante: Long) {
    val colors = PingoTheme.colors
    val shape = RoundedCornerShape(PingoRadius.xl)
    val total = (dividas + consumo).coerceAtLeast(1L)
    val pctDividas = ((dividas.toDouble() / total) * 100.0).roundToInt().coerceIn(0, 100)
    val pctConsumo = (100 - pctDividas).coerceIn(0, 100)
    val slices = buildList {
        if (dividas > 0L) add(PingoDonutSlice("dividas", "Dívidas", dividas / 100.0, pctDividas, colors.expense))
        if (consumo > 0L) add(PingoDonutSlice("consumo", "Consumo", consumo / 100.0, pctConsumo, colors.primary))
    }

    PingoCard(
        modifier = Modifier.pingoElevation(level = PingoElevationLevel.Level1, shape = shape),
        gap = PingoSpacing.md,
    ) {
        PingoDonutChart(slices = slices, totalFormatted = Valores.formatar(total), centerCaption = "no mês")
        if (totalRestante > 0L) {
            PingoStatusTag(
                label = "Total nominal restante: ${Valores.formatar(totalRestante)}",
                containerColor = colors.surfaceVariant,
                contentColor = colors.onPrimaryContainer,
            )
        }
    }
}

@Composable
private fun CardDividasPriorizadas(painel: PainelDividasFinanceiras, onAbrirEmprestimos: () -> Unit) {
    val shape = RoundedCornerShape(PingoRadius.xl)
    val itens = painel.itensPriorizados.take(6)
    val maiorSaldo = itens.maxOf { it.totalRestanteCentavos.coerceAtLeast(0L) }.coerceAtLeast(1L)

    PingoCard(
        modifier = Modifier.pingoElevation(level = PingoElevationLevel.Level1, shape = shape),
        contentPadding = PingoSpacing.lg,
        gap = PingoSpacing.md,
    ) {
        itens.forEachIndexed { indice, item ->
            ItemDividaPriorizadaRow(item = item, maiorSaldo = maiorSaldo)
            if (indice < itens.lastIndex) {
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(PingoTheme.colors.outlineVariant))
            }
        }
        PingoButton(text = "Ver empréstimos", onClick = onAbrirEmprestimos, type = PingoButtonType.Tonal, fillWidth = true)
    }
}

@Composable
private fun ItemDividaPriorizadaRow(item: ItemDividaFinanceira, maiorSaldo: Long) {
    val colors = PingoTheme.colors
    val cetAlto = (item.cetMensalPercentual ?: 0.0) > 2.5
    val progresso = (item.totalRestanteCentavos.toFloat() / maiorSaldo.toFloat()).coerceIn(0.08f, 1f)

    Column(verticalArrangement = Arrangement.spacedBy(PingoSpacing.xs)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            PingoText(text = item.titulo, style = PingoTheme.typography.bodyStrong, modifier = Modifier.weight(1f))
            PingoText(text = "${Valores.formatar(item.custoMensalCentavos)}/mês", style = PingoTheme.typography.amount)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PingoText(
                text = "${item.parcelasRestantes} restantes · ${Valores.formatar(item.totalRestanteCentavos)}",
                style = PingoTheme.typography.caption,
                color = colors.onSurfaceVariant,
            )
            item.cetMensalPercentual?.let { cet ->
                PingoStatusTag(
                    label = "CET $cet%",
                    containerColor = if (cetAlto) colors.expenseContainer else colors.warningContainer,
                    contentColor = if (cetAlto) colors.expense else colors.onWarningContainer,
                )
            }
        }
        PingoLinearProgress(progress = progresso, height = 6.dp)
    }
}

@Composable
private fun SecaoFuturoDoOrcamento(parametros: ProjecaoParametros, projecao: ProjecaoFluxoCaixa, onSelecionarHorizonte: (Int) -> Unit) {
    SectionHeader(title = "Projeção do orçamento")
    ChipsHorizonteProjecao(horizonteAtual = parametros.horizonteMeses, onSelecionarHorizonte = onSelecionarHorizonte)
    val mesDeficit = projecao.meses.firstOrNull { it.emDeficit }
    if (mesDeficit != null) {
        val saldoTexto = if (mesDeficit.saldoProjetadoCentavos < 0L) {
            "-${Valores.formatar(-mesDeficit.saldoProjetadoCentavos)}"
        } else {
            Valores.formatar(mesDeficit.saldoProjetadoCentavos)
        }
        PingoDeficitAlertCard(
            title = "Déficit em ${formatarMesLongo(mesDeficit.mes)}",
            subtitle = "Compromissos superam entradas previstas",
            amountFormatted = saldoTexto,
            modifier = Modifier.testTag("alerta-deficit-projecao"),
        )
    }
    CardGraficoProjecao(projecao = projecao)
}

@Composable
private fun ChipsHorizonteProjecao(horizonteAtual: Int, onSelecionarHorizonte: (Int) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(PingoSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        listOf(3, 6, 12).forEach { meses ->
            PingoChoiceChip(text = "${meses}m", selected = horizonteAtual == meses, onClick = { onSelecionarHorizonte(meses) })
        }
    }
}

@Composable
private fun CardGraficoProjecao(projecao: ProjecaoFluxoCaixa) {
    if (projecao.meses.isEmpty()) return
    val inicial = projecao.meses.indexOfFirst { it.emDeficit }.takeIf { it >= 0 } ?: 0
    var indiceSelecionado by remember(projecao.meses) { mutableIntStateOf(inicial) }
    val indiceSeguro = indiceSelecionado.coerceIn(0, projecao.meses.lastIndex)
    val mesAtivo = projecao.meses[indiceSeguro]
    val points = mapearPontosProjecao(projecao.meses, indiceSeguro)
    val resumo = resumoMesProjecao(mesAtivo)
    val shape = RoundedCornerShape(PingoRadius.xl)
    PingoCard(
        modifier = Modifier.pingoElevation(level = PingoElevationLevel.Level1, shape = shape),
        contentPadding = PingoSpacing.lg,
        gap = PingoSpacing.md,
    ) {
        PingoIncomeExpenseBars(
            points = points,
            incomeLabel = "Entradas",
            expenseLabel = "Compromissos",
            barChartHeight = 148.dp,
            headerBadgeText = formatarMesLongo(mesAtivo.mes),
            headerBadgePositive = !mesAtivo.emDeficit,
            summaryMetrics = resumo,
            onSelectMonth = { indiceSelecionado = it },
        )
        DetalheMesSelecionadoBox(mes = mesAtivo)
    }
}

private fun mapearPontosProjecao(meses: List<MesProjetadoFluxoCaixa>, indiceSeguro: Int): List<PingoIncomeExpensePoint> =
    meses.mapIndexed { idx, mes ->
        val saidas = (mes.receitasPrevistasCentavos - mes.saldoProjetadoCentavos).coerceAtLeast(0L)
        PingoIncomeExpensePoint(
            monthLabel = formatarMesCurto(mes.mes),
            income = mes.receitasPrevistasCentavos.coerceAtLeast(0L) / 100.0,
            expense = saidas / 100.0,
            incomeFormatted = Valores.formatar(mes.receitasPrevistasCentavos),
            expenseFormatted = Valores.formatar(saidas),
            isHighlighted = idx == indiceSeguro,
            netLabel = formatarDeltaCompacto(mes.saldoProjetadoCentavos),
            isDeficit = mes.emDeficit,
        )
    }

@Composable
private fun resumoMesProjecao(mesAtivo: MesProjetadoFluxoCaixa): List<PingoChartSummaryMetric> {
    val colors = PingoTheme.colors
    val saidasAtivo = (mesAtivo.receitasPrevistasCentavos - mesAtivo.saldoProjetadoCentavos).coerceAtLeast(0L)
    return listOf(
        PingoChartSummaryMetric("Entradas", Valores.formatar(mesAtivo.receitasPrevistasCentavos), colors.income),
        PingoChartSummaryMetric("Compromissos", Valores.formatar(saidasAtivo), colors.expense),
        PingoChartSummaryMetric(
            "Saldo",
            formatarSaldoAssinado(mesAtivo.saldoProjetadoCentavos),
            if (mesAtivo.emDeficit) colors.expense else colors.income,
        ),
    )
}

@Composable
private fun DetalheMesSelecionadoBox(mes: MesProjetadoFluxoCaixa) {
    val colors = PingoTheme.colors
    val parcelas = mes.parcelasEmprestimoContaCentavos + mes.parcelasConsignadoFolhaCentavos
    val outros = mes.recorrenciasFixasCentavos + mes.faturasLancadasCentavos + mes.assinaturasCentavos +
        mes.gastosVariaveisEstimadosCentavos

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(color = colors.surfaceVariant, shape = RoundedCornerShape(PingoRadius.md))
            .padding(PingoSpacing.md),
        verticalArrangement = Arrangement.spacedBy(PingoSpacing.xs),
    ) {
        PingoText(
            text = "Parcelas ${Valores.formatar(parcelas)} · Fixos e faturas ${Valores.formatar(outros)}",
            style = PingoTheme.typography.caption,
            color = colors.onSurfaceVariant,
        )
        PingoText(
            text = "Caixa acumulado: ${formatarSaldoAssinado(mes.caixaAcumuladoCentavos)}",
            style = PingoTheme.typography.caption,
            color = colors.onSurfaceVariant,
        )
    }
}

@Composable
private fun SecaoMarcosAlivio(marcos: List<MarcoAlivioDivida>) {
    val shape = RoundedCornerShape(PingoRadius.xl)
    SectionHeader(title = "Quando seu mês folga")
    PingoCard(
        modifier = Modifier.pingoElevation(level = PingoElevationLevel.Level1, shape = shape),
        contentPadding = PingoSpacing.lg,
        gap = PingoSpacing.md,
    ) {
        marcos.forEachIndexed { indice, marco ->
            MarcoAlivioRow(marco = marco)
            if (indice < marcos.lastIndex) {
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(PingoTheme.colors.outlineVariant))
            }
        }
    }
}

@Composable
private fun MarcoAlivioRow(marco: MarcoAlivioDivida) {
    val colors = PingoTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(PingoSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(colors.income))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            PingoText(text = formatarMesLongo(marco.mes), style = PingoTheme.typography.bodyStrong)
            PingoText(
                text = "Encerra ${marco.descricoesEncerradas.joinToString()}",
                style = PingoTheme.typography.caption,
                color = colors.onSurfaceVariant,
            )
        }
        PingoStatusTag(
            label = "+${Valores.formatar(marco.valorLiberadoMensalCentavos)}/mês",
            containerColor = colors.incomeContainer,
            contentColor = colors.income,
        )
    }
}

internal fun formatarDeltaCompacto(saldoCentavos: Long): String {
    val sinal = if (saldoCentavos < 0L) "-" else "+"
    val reais = abs(saldoCentavos) / 100.0
    return when {
        reais >= 1_000.0 -> {
            val k = reais / 1_000.0
            val texto = if (k % 1.0 < 0.05) "${k.toInt()}k" else String.format(LOCALE_PT, "%.1fk", k)
            "$sinal$texto"
        }
        else -> "$sinal${reais.roundToInt()}"
    }
}

internal fun formatarSaldoAssinado(centavos: Long): String = if (centavos < 0L) {
    "-${Valores.formatar(-centavos)}"
} else {
    Valores.formatar(centavos)
}

private fun formatarMesCurto(mes: YearMonth): String = mes.format(MES_CURTO_FORMAT).removeSuffix(".").lowercase(LOCALE_PT)

private fun formatarMesLongo(mes: YearMonth): String =
    mes.format(MES_LONGO_FORMAT).replaceFirstChar { if (it.isLowerCase()) it.titlecase(LOCALE_PT) else it.toString() }
