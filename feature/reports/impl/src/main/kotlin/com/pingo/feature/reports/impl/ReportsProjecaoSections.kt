package com.pingo.feature.reports.impl

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pingo.core.designsystem.component.PingoBanner
import com.pingo.core.designsystem.component.PingoBannerTone
import com.pingo.core.designsystem.component.PingoCard
import com.pingo.core.designsystem.theme.PingoSpacing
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
    PingoCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Dívidas financeiras vs consumo", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Dívidas financeiras (mês)")
                Text(Valores.formatar(painel.custoMensalDividasCentavos), fontWeight = FontWeight.Bold)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Consumo do mês")
                Text(Valores.formatar(painel.custoMensalConsumoCentavos))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Total nominal restante")
                Text(Valores.formatar(painel.totalNominalDividasCentavos))
            }
            painel.itensPriorizados.take(4).forEach { item ->
                val cet = item.cetMensalPercentual?.let { " · CET $it%" } ?: ""
                Text(
                    "${item.titulo} (${item.origem}) · ${Valores.formatar(item.custoMensalCentavos)}/mês$cet",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            OutlinedButton(onClick = onAbrirEmprestimos, modifier = Modifier.fillMaxWidth()) {
                Text("Gerenciar empréstimos")
            }
        }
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
    PingoCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Projeção dos próximos meses", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            projecao.primeiroMesDeficit?.let { mes ->
                PingoBanner(
                    title = "Atenção: déficit projetado em $mes",
                    description = "O mês já nasce negativo antes de novos gastos.",
                    tone = PingoBannerTone.Warning,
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
                Spacer(modifier = Modifier.height(4.dp))
                Text("Quando meu mês folga?", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                projecao.marcosAlivio.forEach { marco ->
                    Text(
                        "${marco.mes} libera +${Valores.formatar(marco.valorLiberadoMensalCentavos)}/mês " +
                            "(${marco.descricoesEncerradas.joinToString()})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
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
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(3, 6, 12).forEach { meses ->
            FilterChip(
                selected = parametros.horizonteMeses == meses,
                onClick = { onSelecionarHorizonte(meses) },
                label = { Text("${meses}m") },
            )
        }
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Salário já vem com consignado descontado", style = MaterialTheme.typography.bodySmall)
        Switch(
            checked = parametros.salarioLiquidoJaDescontaConsignado,
            onCheckedChange = onAlternarSalarioConsignado,
        )
    }
    OutlinedTextField(
        value = parametros.decimoTerceiroReais,
        onValueChange = onAtualizarDecimoTerceiro,
        label = { Text("13º previsto em dez (R$, opcional)") },
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun LinhaMesProjetado(mes: MesProjetadoFluxoCaixa) {
    val cor = if (mes.emDeficit) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text("${mes.mes}", fontWeight = FontWeight.Medium)
        Text(
            "Saldo ${Valores.formatar(mes.saldoProjetadoCentavos)} · Acum. ${Valores.formatar(mes.caixaAcumuladoCentavos)}",
            color = cor,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}
