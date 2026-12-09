package com.pingo.core.model.emprestimo

import com.pingo.core.model.ClassificacaoFinanceiraLancamento
import com.pingo.core.model.Lancamento
import com.pingo.core.model.StatusLancamento
import com.pingo.core.model.TipoLancamento
import com.pingo.core.model.relatorio.AgregadorDeRelatorioMensal
import java.time.YearMonth

object ClassificadorDividaFinanceira {
    private val TERMOS_DIVIDA = listOf(
        "parcelamento de fatura",
        "parcelamento fatura",
        "saldo total",
        "pix no credito",
        "pix parcelado",
        "limite convertido",
        "emprestimo",
        "consignado",
        "financiamento",
        "rotativo",
    )

    fun ehDividaFinanceira(lancamento: Lancamento): Boolean {
        if (lancamento.classificacaoFinanceira == ClassificacaoFinanceiraLancamento.DIVIDA_FINANCEIRA) {
            return true
        }
        val texto = listOfNotNull(lancamento.estabelecimentoNormalizado, lancamento.estabelecimento, lancamento.observacao)
            .joinToString(" ")
            .lowercase()
        return TERMOS_DIVIDA.any { termo -> termo in texto }
    }

    fun montarPainel(mes: YearMonth, lancamentos: List<Lancamento>, resumosEmprestimo: List<ResumoEmprestimo>): PainelDividasFinanceiras {
        val despesasMes = lancamentos.filter {
            it.excluidoEm == null &&
                it.status == StatusLancamento.CONFIRMADO &&
                it.tipo == TipoLancamento.DESPESA &&
                AgregadorDeRelatorioMensal.pertenceAoMes(it.dataHora, mes)
        }
        val (despesasDivida, despesasConsumo) = despesasMes.partition(::ehDividaFinanceira)
        val parcelasMesEmprestimos = resumosEmprestimo
            .filter { it.emprestimo.status != StatusEmprestimo.QUITADO }
            .sumOf { resumo ->
                resumo.parcelas
                    .filter {
                        it.excluidoEm == null &&
                            YearMonth.from(it.dataVencimento) == mes &&
                            it.status != StatusParcelaEmprestimo.ANTECIPADA
                    }
                    .sumOf { it.valorNominalCentavos }
            }
        val itensEmprestimo = mapearItensEmprestimo(resumosEmprestimo)
        val itensCartao = agruparParcelamentosCartao(lancamentos, mes)
        val itensOrdenados = (itensEmprestimo + itensCartao)
            .sortedWith(
                compareByDescending<ItemDividaFinanceira> { it.cetMensalPercentual ?: 0.0 }
                    .thenByDescending { it.custoMensalCentavos },
            )
        return PainelDividasFinanceiras(
            custoMensalDividasCentavos = despesasDivida.sumOf { it.valorCentavos } + parcelasMesEmprestimos,
            custoMensalConsumoCentavos = despesasConsumo.sumOf { it.valorCentavos },
            totalNominalDividasCentavos = itensOrdenados.sumOf { it.totalRestanteCentavos },
            itensPriorizados = itensOrdenados,
        )
    }

    private fun mapearItensEmprestimo(resumosEmprestimo: List<ResumoEmprestimo>): List<ItemDividaFinanceira> = resumosEmprestimo
        .filter { it.saldoDevedorNominalCentavos > 0L }
        .map { resumo ->
            ItemDividaFinanceira(
                id = "emp-${resumo.emprestimo.publicId}",
                titulo = resumo.emprestimo.apelido,
                origem = if (resumo.emprestimo.descontoEmFolha) "Consignado CLT" else "Empréstimo",
                custoMensalCentavos = resumo.emprestimo.valorParcelaCentavos,
                totalRestanteCentavos = resumo.saldoDevedorNominalCentavos,
                cetMensalPercentual = resumo.emprestimo.cetMensalPercentual,
                parcelasRestantes = resumo.parcelasRestantes,
            )
        }

    private fun agruparParcelamentosCartao(lancamentos: List<Lancamento>, mesReferencia: YearMonth): List<ItemDividaFinanceira> {
        val futuros = lancamentos.filter {
            it.excluidoEm == null &&
                it.tipo == TipoLancamento.DESPESA &&
                ehDividaFinanceira(it) &&
                it.emprestimoPublicId == null &&
                !YearMonth.from(it.dataHora.atZone(AgregadorDeRelatorioMensal.ZONA_SAO_PAULO)).isBefore(mesReferencia)
        }
        return futuros
            .groupBy { it.compraPaiPublicId ?: it.publicId }
            .map { (grupoId, itens) ->
                val titulo = itens.firstNotNullOfOrNull { it.estabelecimento } ?: "Parcelamento no cartão"
                ItemDividaFinanceira(
                    id = "card-$grupoId",
                    titulo = titulo,
                    origem = "Cartão",
                    custoMensalCentavos = itens.first().valorCentavos,
                    totalRestanteCentavos = itens.sumOf { it.valorCentavos },
                    cetMensalPercentual = null,
                    parcelasRestantes = itens.size,
                )
            }
    }
}
