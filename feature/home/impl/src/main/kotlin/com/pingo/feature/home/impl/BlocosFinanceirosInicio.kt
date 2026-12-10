package com.pingo.feature.home.impl

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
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
import com.pingo.core.designsystem.component.PingoBentoStatCard
import com.pingo.core.designsystem.component.PingoCard
import com.pingo.core.designsystem.component.PingoIcon
import com.pingo.core.designsystem.component.PingoInstitution
import com.pingo.core.designsystem.component.PingoStatusTag
import com.pingo.core.designsystem.component.PingoText
import com.pingo.core.designsystem.component.SectionHeader
import com.pingo.core.designsystem.component.finance.PingoInvoiceCard
import com.pingo.core.designsystem.component.finance.PingoInvoiceCardUi
import com.pingo.core.designsystem.component.finance.PingoInvoiceStatus
import com.pingo.core.designsystem.component.finance.PingoVoucherCard
import com.pingo.core.designsystem.component.finance.PingoVoucherCardUi
import com.pingo.core.designsystem.icon.PingoIcons
import com.pingo.core.designsystem.theme.PingoRadius
import com.pingo.core.designsystem.theme.PingoSpacing
import com.pingo.core.designsystem.theme.PingoTheme
import com.pingo.core.model.BeneficioVoucher
import com.pingo.core.model.InstituicaoFinanceira
import com.pingo.core.model.StatusFatura
import com.pingo.core.model.organizacao.EstadoBlocoFinanceiro
import com.pingo.core.model.organizacao.FaturaAbertaInicio
import com.pingo.core.model.organizacao.SaldoVoucherInicio
import com.pingo.core.model.recorrencia.ProximaRecorrenciaInicio
import com.pingo.core.ui.Valores
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val FORMATO_DIA_MES: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM")

@Composable
internal fun BentoResumoFinanceiroInicio(
    faturas: EstadoBlocoFinanceiro<List<FaturaAbertaInicio>>,
    vouchers: EstadoBlocoFinanceiro<List<SaldoVoucherInicio>>,
    onAbrirFatura: (String) -> Unit,
    onVerCarteira: () -> Unit,
) {
    val listaFaturas = (faturas as? EstadoBlocoFinanceiro.Sucesso)?.dados.orEmpty()
    val listaVouchers = (vouchers as? EstadoBlocoFinanceiro.Sucesso)?.dados.orEmpty()
    if (listaFaturas.isNotEmpty() || listaVouchers.isNotEmpty()) {
        Row(
            modifier = Modifier.fillMaxWidth().testTag("bento-resumo-inicio"),
            horizontalArrangement = Arrangement.spacedBy(PingoSpacing.md),
        ) {
            if (listaFaturas.isNotEmpty()) {
                BentoFaturasCard(
                    faturas = listaFaturas,
                    onClick = {
                        if (listaFaturas.size == 1) onAbrirFatura(listaFaturas.first().instrumentoPublicId) else onVerCarteira()
                    },
                    modifier = Modifier.weight(1f),
                )
            }
            if (listaVouchers.isNotEmpty()) {
                BentoVouchersCard(vouchers = listaVouchers, onClick = onVerCarteira, modifier = Modifier.weight(1f))
            }
        }
    }
    ErrosBlocosInicio(faturasErro = faturas is EstadoBlocoFinanceiro.Erro, vouchersErro = vouchers is EstadoBlocoFinanceiro.Erro)
}

@Composable
private fun ErrosBlocosInicio(faturasErro: Boolean, vouchersErro: Boolean) {
    if (faturasErro) {
        PingoBanner(
            title = "Não foi possível carregar as faturas",
            tone = PingoBannerTone.Error,
            modifier = Modifier.testTag("erro-faturas-inicio"),
        )
    }
    if (vouchersErro) {
        PingoBanner(
            title = "Não foi possível carregar os saldos de benefícios",
            tone = PingoBannerTone.Error,
            modifier = Modifier.testTag("erro-vouchers-inicio"),
        )
    }
}

@Composable
private fun BentoFaturasCard(faturas: List<FaturaAbertaInicio>, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = PingoTheme.colors
    val total = faturas.sumOf { it.valorCentavos }
    val proxima = faturas.minByOrNull { it.diasParaVencimento }
    val badge = proxima?.let { textoContagemVencimento(it.diasParaVencimento) } ?: "${faturas.size} aberta(s)"
    val subtitulo = when {
        faturas.size == 1 && proxima != null -> proxima.apelidoCartao
        else -> "${faturas.size} cartões"
    }
    PingoBentoStatCard(
        icon = PingoIcons.CreditCard,
        iconTint = colors.expense,
        iconContainer = colors.expenseContainer,
        badgeText = badge,
        badgeColor = colors.expense,
        title = "Faturas",
        value = Valores.formatar(total),
        subtitle = subtitulo,
        onClick = onClick,
        modifier = modifier.testTag("secao-faturas-credito"),
    )
}

@Composable
private fun BentoVouchersCard(vouchers: List<SaldoVoucherInicio>, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = PingoTheme.colors
    val total = vouchers.sumOf { it.saldoCentavos }
    val siglas = vouchers.map { it.beneficio.name }.distinct().joinToString(" · ")
    PingoBentoStatCard(
        icon = PingoIcons.Wallet,
        iconTint = colors.income,
        iconContainer = colors.incomeContainer,
        badgeText = "${vouchers.size} ativo(s)",
        badgeColor = colors.income,
        title = "Benefícios",
        value = Valores.formatar(total),
        subtitle = siglas.ifBlank { "${vouchers.size} ativos" },
        onClick = onClick,
        modifier = modifier.testTag("secao-saldos-beneficios"),
    )
}

@Composable
internal fun BlocoFaturasCredito(
    estado: EstadoBlocoFinanceiro<List<FaturaAbertaInicio>>,
    onVerContas: () -> Unit,
    onAbrirFatura: (String) -> Unit,
) {
    BlocoFinanceiroInicio(
        estado = estado,
        titulo = "Faturas de crédito",
        mensagemErro = "Não foi possível carregar as faturas",
        tagSecao = "secao-faturas-credito",
        tagCabecalho = "cabecalho-faturas-credito",
        tagErro = "erro-faturas-inicio",
        onVerContas = onVerContas,
    ) { faturas ->
        faturas.forEach { fatura ->
            PingoInvoiceCard(
                state = fatura.paraUi(),
                modifier = Modifier.testTag("fatura-inicio-${fatura.instrumentoPublicId}"),
                onClick = { onAbrirFatura(fatura.instrumentoPublicId) },
            )
        }
    }
}

@Composable
internal fun BlocoSaldosBeneficios(estado: EstadoBlocoFinanceiro<List<SaldoVoucherInicio>>, onVerContas: () -> Unit) {
    BlocoFinanceiroInicio(
        estado = estado,
        titulo = "Saldos de benefícios",
        mensagemErro = "Não foi possível carregar os saldos de benefícios",
        tagSecao = "secao-saldos-beneficios",
        tagCabecalho = "cabecalho-saldos-beneficios",
        tagErro = "erro-vouchers-inicio",
        onVerContas = onVerContas,
    ) { vouchers ->
        vouchers.forEach { voucher ->
            PingoVoucherCard(
                state = voucher.paraUi(),
                modifier = Modifier.testTag("voucher-inicio-${voucher.instrumentoPublicId}"),
                onClick = onVerContas,
            )
        }
    }
}

@Composable
internal fun BlocoProximasRecorrencias(
    itens: List<ProximaRecorrenciaInicio>,
    onVerTodas: () -> Unit,
    onAbrirRecorrencia: (String) -> Unit,
) {
    if (itens.isEmpty()) {
        return
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("secao-proximas-recorrencias"),
        verticalArrangement = Arrangement.spacedBy(PingoSpacing.md),
    ) {
        SectionHeader(
            title = "Próximas recorrências",
            actionLabel = "Ver todas",
            onAction = onVerTodas,
            modifier = Modifier.testTag("cabecalho-proximas-recorrencias"),
        )
        itens.forEach { item ->
            LinhaProximaRecorrencia(
                item = item,
                onClick = {
                    val recId = item.recorrenciaPublicId
                    if (recId != null) onAbrirRecorrencia(recId) else onVerTodas()
                },
            )
        }
    }
}

@Composable
private fun LinhaProximaRecorrencia(item: ProximaRecorrenciaInicio, onClick: () -> Unit) {
    val colors = PingoTheme.colors
    val dataFormatada = item.dataPrevista.format(FORMATO_DIA_MES)
    val detalheLinha = if (item.subtitulo.isNotBlank()) "$dataFormatada · ${item.subtitulo}" else dataFormatada

    PingoCard(
        modifier = Modifier
            .clip(RoundedCornerShape(PingoRadius.xl))
            .clickable(role = Role.Button, onClick = onClick)
            .testTag("proxima-recorrencia-${item.itemId}"),
        contentPadding = PingoSpacing.md,
        gap = PingoSpacing.xs,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(PingoSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PingoIcon(
                imageVector = PingoIcons.Repeat,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = Valores.corDoTipo(item.tipo, colors),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                PingoText(text = item.titulo, style = PingoTheme.typography.bodyStrong, color = colors.onBackground)
                PingoText(text = detalheLinha, style = PingoTheme.typography.caption, color = colors.onSurfaceVariant)
            }
            ValorProximaRecorrencia(item = item)
        }
    }
}

@Composable
private fun ValorProximaRecorrencia(item: ProximaRecorrenciaInicio) {
    val colors = PingoTheme.colors
    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        PingoText(
            text = Valores.assinado(item.valorCentavos, item.tipo),
            style = PingoTheme.typography.amount,
            color = Valores.corDoTipo(item.tipo, colors),
        )
        if (item.ehLembrete) {
            PingoStatusTag(
                label = "Lembrete",
                containerColor = colors.warningContainer,
                contentColor = colors.onWarningContainer,
            )
        } else if (item.ehBeneficio) {
            PingoStatusTag(
                label = "Benefício",
                containerColor = colors.incomeContainer,
                contentColor = colors.income,
            )
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun <T> BlocoFinanceiroInicio(
    estado: EstadoBlocoFinanceiro<List<T>>,
    titulo: String,
    mensagemErro: String,
    tagSecao: String,
    tagCabecalho: String,
    tagErro: String,
    onVerContas: () -> Unit,
    conteudoSucesso: @Composable ColumnScope.(List<T>) -> Unit,
) {
    val dados = when (estado) {
        EstadoBlocoFinanceiro.Carregando -> return
        EstadoBlocoFinanceiro.Erro -> null
        is EstadoBlocoFinanceiro.Sucesso -> estado.dados.ifEmpty { return }
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tagSecao),
        verticalArrangement = Arrangement.spacedBy(PingoSpacing.md),
    ) {
        SectionHeader(
            title = titulo,
            actionLabel = "Ver contas",
            onAction = onVerContas,
            modifier = Modifier.testTag(tagCabecalho),
        )
        if (dados == null) {
            PingoBanner(
                title = mensagemErro,
                tone = PingoBannerTone.Error,
                modifier = Modifier.testTag(tagErro),
            )
        } else {
            conteudoSucesso(dados)
        }
    }
}

private fun FaturaAbertaInicio.paraUi(): PingoInvoiceCardUi {
    val uiStatus = status.paraUi()
    val progresso = when (uiStatus) {
        PingoInvoiceStatus.Fechada -> 1f
        PingoInvoiceStatus.Aberta -> ((30f - diasParaVencimento.coerceIn(0L, 30L)) / 30f).coerceIn(0.08f, 1f)
        PingoInvoiceStatus.Proxima, PingoInvoiceStatus.Incompleta -> null
    }
    return PingoInvoiceCardUi(
        institution = instituicao.paraDesignSystem(),
        title = apelidoCartao,
        status = uiStatus,
        subtitle = ultimosDigitos?.takeIf { it.isNotBlank() }?.let { "final $it" },
        amountFormatted = Valores.formatar(valorCentavos),
        cycleProgress = progresso,
        isOverdue = diasParaVencimento < 0L,
        cyclePeriodText = textoPeriodoCiclo(uiStatus, dataFechamento, dataVencimento),
        dueCountdownText = textoContagemVencimento(diasParaVencimento),
    )
}

private fun SaldoVoucherInicio.paraUi(): PingoVoucherCardUi = PingoVoucherCardUi(
    title = "${beneficio.name} · ${beneficio.rotulo()}",
    subtitle = apelido,
    balanceFormatted = Valores.formatar(saldoCentavos),
    institution = instituicao.paraDesignSystem(),
    lastRechargeText = ultimaRecarga?.let { recarga ->
        "Última recarga ${recarga.data.format(FORMATO_DIA_MES)} · ${Valores.formatar(recarga.valorCentavos)}"
    },
)

private fun StatusFatura.paraUi(): PingoInvoiceStatus = when (this) {
    StatusFatura.ABERTA -> PingoInvoiceStatus.Aberta
    StatusFatura.FECHADA -> PingoInvoiceStatus.Fechada
    StatusFatura.PAGA -> PingoInvoiceStatus.Proxima
}

private fun textoPeriodoCiclo(status: PingoInvoiceStatus, fechamento: LocalDate, vencimento: LocalDate): String =
    if (status == PingoInvoiceStatus.Fechada) {
        "Fechou dia ${fechamento.dayOfMonth} · pagar até ${vencimento.format(FORMATO_DIA_MES)}"
    } else {
        "Fecha dia ${fechamento.dayOfMonth} · vence dia ${vencimento.dayOfMonth}"
    }

private fun textoContagemVencimento(dias: Long): String = when {
    dias < 0L -> {
        val atraso = -dias
        val unidade = if (atraso == 1L) "dia" else "dias"
        "Venceu há $atraso $unidade"
    }
    dias == 0L -> "Vence hoje"
    dias == 1L -> "Vence em 1 dia"
    else -> "Vence em $dias dias"
}

private fun BeneficioVoucher.rotulo(): String = when (this) {
    BeneficioVoucher.VR -> "Refeição"
    BeneficioVoucher.VA -> "Alimentação"
    BeneficioVoucher.VT -> "Transporte"
}

private fun InstituicaoFinanceira.paraDesignSystem(): PingoInstitution = when (this) {
    InstituicaoFinanceira.NUBANK -> PingoInstitution.Nubank
    InstituicaoFinanceira.INTER -> PingoInstitution.Inter
    InstituicaoFinanceira.ITAU -> PingoInstitution.Itau
    InstituicaoFinanceira.MERCADO_PAGO -> PingoInstitution.MercadoPago
    InstituicaoFinanceira.CAJU -> PingoInstitution.Caju
    InstituicaoFinanceira.OUTRA -> PingoInstitution.Outra
}
