package com.pingo.feature.reports.impl

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.pingo.core.designsystem.component.PingoBanner
import com.pingo.core.designsystem.component.PingoBannerTone
import com.pingo.core.designsystem.component.PingoButton
import com.pingo.core.designsystem.component.PingoButtonType
import com.pingo.core.designsystem.component.PingoCard
import com.pingo.core.designsystem.component.PingoCheckbox
import com.pingo.core.designsystem.component.PingoChoiceChip
import com.pingo.core.designsystem.component.PingoCurrencyField
import com.pingo.core.designsystem.component.PingoElevationLevel
import com.pingo.core.designsystem.component.PingoText
import com.pingo.core.designsystem.component.pingoElevation
import com.pingo.core.designsystem.theme.PingoRadius
import com.pingo.core.designsystem.theme.PingoSpacing
import com.pingo.core.designsystem.theme.PingoTheme
import com.pingo.core.model.emprestimo.MesProjetadoFluxoCaixa
import com.pingo.core.model.emprestimo.PainelDividasFinanceiras
import com.pingo.core.model.emprestimo.ProjecaoFluxoCaixa
import com.pingo.core.ui.Valores

@Composable
fun SecaoDividasEProjecao(
    state: ReportsProjecaoUiState,
    onSelecionarHorizonte: (Int) -> Unit,
    onAlternarSalarioConsignado: (Boolean) -> Unit,
    onAtualizarDecimoTerceiro: (String) -> Unit,
    onAbrirEmprestimos: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(PingoSpacing.md)) {
        state.painelDividas?.let { painel ->
            PainelDividasCard(painel = painel, onAbrirEmprestimos = onAbrirEmprestimos)
        }
        state.projecao?.let { projecao ->
            ProjecaoFluxoCaixaCard(
                parametros = state.parametros,
                projecao = projecao,
                onSelecionarHorizonte = onSelecionarHorizonte,
                onAlternarSalarioConsignado = onAlternarSalarioConsignado,
                onAtualizarDecimoTerceiro = onAtualizarDecimoTerceiro,
            )
        }
    }
}

@Composable
private fun PainelDividasCard(painel: PainelDividasFinanceiras, onAbrirEmprestimos: () -> Unit) {
    val colors = PingoTheme.colors
    val shape = RoundedCornerShape(PingoRadius.xl)
    PingoCard(
        modifier = Modifier.pingoElevation(level = PingoElevationLevel.Level1, shape = shape),
        contentPadding = PingoSpacing.lg,
        gap = PingoSpacing.sm,
    ) {
        PingoText(text = "Dívidas financeiras vs consumo", style = PingoTheme.typography.subtitle)
        LinhaValorRelatorio("Dívidas financeiras (mês)", Valores.formatar(painel.custoMensalDividasCentavos), colors.expense)
        LinhaValorRelatorio("Consumo do mês", Valores.formatar(painel.custoMensalConsumoCentavos), colors.onBackground)
        LinhaValorRelatorio("Total nominal restante", Valores.formatar(painel.totalNominalDividasCentavos), colors.onBackground)
        painel.itensPriorizados.take(4).forEach { item ->
            val cet = item.cetMensalPercentual?.let { " · CET $it%" } ?: ""
            PingoText(
                text = "${item.titulo} (${item.origem}) · ${Valores.formatar(item.custoMensalCentavos)}/mês$cet",
                style = PingoTheme.typography.caption,
                color = colors.onSurfaceVariant,
            )
        }
        PingoButton(text = "Gerenciar empréstimos", onClick = onAbrirEmprestimos, type = PingoButtonType.Tonal, fillWidth = true)
    }
}

@Composable
private fun LinhaValorRelatorio(rotulo: String, valor: String, cor: androidx.compose.ui.graphics.Color) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        PingoText(text = rotulo, style = PingoTheme.typography.bodySmall, color = PingoTheme.colors.onSurfaceVariant)
        PingoText(text = valor, style = PingoTheme.typography.amount, color = cor)
    }
}

@Composable
private fun ProjecaoFluxoCaixaCard(
    parametros: ProjecaoParametros,
    projecao: ProjecaoFluxoCaixa,
    onSelecionarHorizonte: (Int) -> Unit,
    onAlternarSalarioConsignado: (Boolean) -> Unit,
    onAtualizarDecimoTerceiro: (String) -> Unit,
) {
    val shape = RoundedCornerShape(PingoRadius.xl)
    PingoCard(
        modifier = Modifier.pingoElevation(level = PingoElevationLevel.Level1, shape = shape),
        contentPadding = PingoSpacing.lg,
        gap = PingoSpacing.md,
    ) {
        PingoText(text = "Projeção dos próximos meses", style = PingoTheme.typography.subtitle)
        projecao.primeiroMesDeficit?.let { mes ->
            PingoBanner(
                title = "Atenção: déficit projetado em $mes",
                description = "O mês já nasce negativo antes de novos gastos.",
                tone = PingoBannerTone.Warning,
                showTrailingChevron = false,
            )
        }
        ControlesProjecao(
            parametros = parametros,
            onSelecionarHorizonte = onSelecionarHorizonte,
            onAlternarSalarioConsignado = onAlternarSalarioConsignado,
            onAtualizarDecimoTerceiro = onAtualizarDecimoTerceiro,
        )
        projecao.meses.forEach { mes -> LinhaMesProjetado(mes) }
        if (projecao.marcosAlivio.isNotEmpty()) {
            BlocoMarcosAlivio(projecao)
        }
    }
}

@Composable
private fun BlocoMarcosAlivio(projecao: ProjecaoFluxoCaixa) {
    val colors = PingoTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(color = colors.incomeContainer, shape = RoundedCornerShape(PingoRadius.md))
            .padding(PingoSpacing.md),
        verticalArrangement = Arrangement.spacedBy(PingoSpacing.xs),
    ) {
        PingoText(text = "Quando meu mês folga?", style = PingoTheme.typography.label, color = colors.income)
        projecao.marcosAlivio.forEach { marco ->
            PingoText(
                text = "${marco.mes} libera +${Valores.formatar(
                    marco.valorLiberadoMensalCentavos,
                )}/mês (${marco.descricoesEncerradas.joinToString()})",
                style = PingoTheme.typography.caption,
                color = colors.income,
            )
        }
    }
}

@Composable
private fun ControlesProjecao(
    parametros: ProjecaoParametros,
    onSelecionarHorizonte: (Int) -> Unit,
    onAlternarSalarioConsignado: (Boolean) -> Unit,
    onAtualizarDecimoTerceiro: (String) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(PingoSpacing.sm)) {
        listOf(3, 6, 12).forEach { meses ->
            PingoChoiceChip(text = "${meses}m", selected = parametros.horizonteMeses == meses, onClick = { onSelecionarHorizonte(meses) })
        }
    }
    PingoCheckbox(
        checked = parametros.salarioLiquidoJaDescontaConsignado,
        onCheckedChange = onAlternarSalarioConsignado,
        label = "Salário já vem com consignado descontado",
    )
    PingoCurrencyField(
        value = parametros.decimoTerceiroReais,
        onValueChange = onAtualizarDecimoTerceiro,
        label = "13º previsto em dez (opcional)",
    )
}

@Composable
private fun LinhaMesProjetado(mes: MesProjetadoFluxoCaixa) {
    val colors = PingoTheme.colors
    val cor = if (mes.emDeficit) colors.expense else colors.income
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        PingoText(text = "${mes.mes}", style = PingoTheme.typography.bodySmall)
        PingoText(
            text = "Saldo ${Valores.formatar(mes.saldoProjetadoCentavos)} · Acum. ${Valores.formatar(mes.caixaAcumuladoCentavos)}",
            color = cor,
            style = PingoTheme.typography.bodySmall,
        )
    }
}
