package com.pingo.core.model.emprestimo

import com.pingo.core.model.Assinatura
import com.pingo.core.model.Fatura
import com.pingo.core.model.Lancamento
import com.pingo.core.model.StatusAssinatura
import com.pingo.core.model.StatusFatura
import com.pingo.core.model.StatusLancamento
import com.pingo.core.model.TipoLancamento
import com.pingo.core.model.recorrencia.Recorrencia
import com.pingo.core.model.relatorio.AgregadorDeRelatorioMensal
import java.time.YearMonth

object CalculadoraDeProjecaoFluxoCaixa {
    @Suppress("LongParameterList")
    fun projetar(
        mesInicial: YearMonth,
        horizonteMeses: Int,
        recorrencias: List<Recorrencia>,
        faturas: List<Fatura>,
        assinaturas: List<Assinatura>,
        resumosEmprestimos: List<ResumoEmprestimo>,
        lancamentos: List<Lancamento>,
        salarioLiquidoJaDescontaConsignado: Boolean = true,
        decimoTerceiroCentavos: Long = 0L,
        mesDecimoTerceiro: Int = 12,
        gastosVariaveisOverrideCentavos: Long? = null,
    ): ProjecaoFluxoCaixa {
        val mediaVariaveis = gastosVariaveisOverrideCentavos ?: estimarMediaGastosVariaveis(mesInicial, lancamentos)
        val meses = (0 until horizonteMeses.coerceIn(1, 12)).map { deslocamento ->
            mesInicial.plusMonths(deslocamento.toLong())
        }
        var caixaAcumulado = 0L
        val resultadoMeses = meses.map { mes ->
            val receitas = calcularReceitasMes(mes, recorrencias, decimoTerceiroCentavos, mesDecimoTerceiro)
            val totalFaturas = calcularFaturasMes(mes, faturas)
            val (emConta, emFolha) = calcularEmprestimosMes(mes, resumosEmprestimos)
            val saidasRecorrencias = calcularRecorrenciasDespesaMes(mes, recorrencias)
            val totalAssinaturas = calcularAssinaturasMes(assinaturas)
            val impactoEmprestimoCaixa = if (salarioLiquidoJaDescontaConsignado) emConta else emConta + emFolha
            val saldo = receitas - totalFaturas - impactoEmprestimoCaixa - saidasRecorrencias - totalAssinaturas - mediaVariaveis
            caixaAcumulado += saldo
            MesProjetadoFluxoCaixa(
                mes = mes,
                receitasPrevistasCentavos = receitas,
                faturasLancadasCentavos = totalFaturas,
                parcelasEmprestimoContaCentavos = emConta,
                parcelasConsignadoFolhaCentavos = emFolha,
                recorrenciasFixasCentavos = saidasRecorrencias,
                assinaturasCentavos = totalAssinaturas,
                gastosVariaveisEstimadosCentavos = mediaVariaveis,
                saldoProjetadoCentavos = saldo,
                caixaAcumuladoCentavos = caixaAcumulado,
                emDeficit = saldo < 0L,
            )
        }
        val marcos = calcularMarcosAlivio(mesInicial, horizonteMeses, resumosEmprestimos, lancamentos)
        return ProjecaoFluxoCaixa(
            meses = resultadoMeses,
            marcosAlivio = marcos,
            mediaVariavelBaseCentavos = mediaVariaveis,
            primeiroMesDeficit = resultadoMeses.firstOrNull { it.emDeficit }?.mes,
        )
    }

    fun estimarMediaGastosVariaveis(mesReferencia: YearMonth, lancamentos: List<Lancamento>): Long {
        val mesesBase = listOf(mesReferencia.minusMonths(1), mesReferencia.minusMonths(2), mesReferencia.minusMonths(3))
        val totais = mesesBase.map { mes ->
            lancamentos
                .filter {
                    it.excluidoEm == null &&
                        it.status == StatusLancamento.CONFIRMADO &&
                        it.tipo == TipoLancamento.DESPESA &&
                        it.assinaturaPublicId == null &&
                        it.totalParcelas <= 1 &&
                        !ClassificadorDividaFinanceira.ehDividaFinanceira(it) &&
                        AgregadorDeRelatorioMensal.pertenceAoMes(it.dataHora, mes)
                }
                .sumOf { it.valorCentavos }
        }.filter { it > 0L }
        return if (totais.isEmpty()) 0L else totais.sum() / totais.size
    }

    private fun calcularReceitasMes(
        mes: YearMonth,
        recorrencias: List<Recorrencia>,
        decimoTerceiroCentavos: Long,
        mesDecimoTerceiro: Int,
    ): Long {
        val base = recorrencias
            .filter { it.ativa && it.excluidoEm == null && it.tipo == TipoLancamento.RECEITA && recorrenciaAtivaNoMes(it, mes) }
            .sumOf { it.valorPrevistoCentavos }
        val extra = if (mes.monthValue == mesDecimoTerceiro) decimoTerceiroCentavos.coerceAtLeast(0L) else 0L
        return base + extra
    }

    private fun calcularRecorrenciasDespesaMes(mes: YearMonth, recorrencias: List<Recorrencia>): Long = recorrencias
        .filter { it.ativa && it.excluidoEm == null && it.tipo == TipoLancamento.DESPESA && recorrenciaAtivaNoMes(it, mes) }
        .sumOf { it.valorPrevistoCentavos }

    private fun recorrenciaAtivaNoMes(recorrencia: Recorrencia, mes: YearMonth): Boolean {
        val inicio = YearMonth.from(recorrencia.dataInicio)
        val fim = recorrencia.dataFim?.let { YearMonth.from(it) }
        return !mes.isBefore(inicio) && (fim == null || !mes.isAfter(fim))
    }

    private fun calcularFaturasMes(mes: YearMonth, faturas: List<Fatura>): Long = faturas
        .filter {
            it.excluidoEm == null &&
                it.status != StatusFatura.PAGA &&
                YearMonth.from(it.dataVencimento) == mes
        }
        .sumOf { (it.totalCentavos - it.totalPagoCentavos).coerceAtLeast(0L) }

    private fun calcularAssinaturasMes(assinaturas: List<Assinatura>): Long = assinaturas
        .filter { it.excluidoEm == null && it.status == StatusAssinatura.CONFIRMADA }
        .sumOf { it.valorReferenciaCentavos }

    private fun calcularEmprestimosMes(mes: YearMonth, resumos: List<ResumoEmprestimo>): Pair<Long, Long> {
        var emConta = 0L
        var emFolha = 0L
        for (resumo in resumos) {
            val valorMes = resumo.parcelas
                .filter {
                    it.excluidoEm == null &&
                        YearMonth.from(it.dataVencimento) == mes &&
                        (it.status == StatusParcelaEmprestimo.PREVISTA || it.status == StatusParcelaEmprestimo.ATRASADA)
                }
                .sumOf { it.valorNominalCentavos }
            if (resumo.emprestimo.descontoEmFolha) {
                emFolha += valorMes
            } else {
                emConta += valorMes
            }
        }
        return emConta to emFolha
    }

    private fun calcularMarcosAlivio(
        mesInicial: YearMonth,
        horizonteMeses: Int,
        resumos: List<ResumoEmprestimo>,
        lancamentos: List<Lancamento>,
    ): List<MarcoAlivioDivida> {
        val fimHorizonte = mesInicial.plusMonths(horizonteMeses.toLong())
        val marcosEmprestimo = resumos.mapNotNull { resumo ->
            val quitacao = resumo.dataPrevistaQuitacao ?: return@mapNotNull null
            Triple(YearMonth.from(quitacao).plusMonths(1), resumo.emprestimo.valorParcelaCentavos, resumo.emprestimo.apelido)
        }
        val marcosCartao = lancamentos
            .filter {
                it.excluidoEm == null &&
                    it.tipo == TipoLancamento.DESPESA &&
                    it.totalParcelas > 1 &&
                    it.emprestimoPublicId == null
            }
            .groupBy { it.compraPaiPublicId ?: it.publicId }
            .mapNotNull { (_, parcelas) ->
                val ultima = parcelas.maxByOrNull { it.dataHora } ?: return@mapNotNull null
                val mesAlivio = YearMonth.from(ultima.dataHora.atZone(AgregadorDeRelatorioMensal.ZONA_SAO_PAULO)).plusMonths(1)
                val titulo = ultima.estabelecimento ?: "Parcelamento no cartão"
                Triple(mesAlivio, ultima.valorCentavos, titulo)
            }
        return (marcosEmprestimo + marcosCartao)
            .filter { (mesAlivio, _, _) -> !mesAlivio.isBefore(mesInicial) && !mesAlivio.isAfter(fimHorizonte) }
            .groupBy { it.first }
            .toSortedMap()
            .map { (mes, itens) ->
                MarcoAlivioDivida(
                    mes = mes,
                    valorLiberadoMensalCentavos = itens.sumOf { it.second },
                    descricoesEncerradas = itens.map { it.third }.distinct(),
                )
            }
    }
}
