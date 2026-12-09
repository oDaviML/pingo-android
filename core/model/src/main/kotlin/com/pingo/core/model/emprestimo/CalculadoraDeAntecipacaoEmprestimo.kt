package com.pingo.core.model.emprestimo

import java.time.Instant
import java.time.LocalDate

object CalculadoraDeAntecipacaoEmprestimo {
    fun calcularPrevia(parcelas: List<ParcelaEmprestimo>, quantidadeUltimas: Int, valorPagoCentavos: Long): ResumoAntecipacao {
        require(quantidadeUltimas > 0) { "Quantidade deve ser positiva" }
        require(valorPagoCentavos >= 0L) { "Valor pago não pode ser negativo" }
        val abertas = parcelas
            .filter {
                it.excluidoEm == null &&
                    (it.status == StatusParcelaEmprestimo.PREVISTA || it.status == StatusParcelaEmprestimo.ATRASADA)
            }
            .sortedBy { it.numeroParcela }
        val selecionadas = abertas.takeLast(quantidadeUltimas.coerceAtMost(abertas.size))
        val totalNominal = selecionadas.sumOf { it.valorNominalCentavos }
        val desconto = (totalNominal - valorPagoCentavos).coerceAtLeast(0L)
        val restantes = abertas.dropLast(selecionadas.size)
        return ResumoAntecipacao(
            parcelasSelecionadas = selecionadas,
            totalNominalCentavos = totalNominal,
            valorPagoCentavos = valorPagoCentavos,
            descontoObtidoCentavos = desconto,
            saldoDevedorRestanteCentavos = restantes.sumOf { it.valorNominalCentavos },
            novaDataQuitacao = restantes.lastOrNull()?.dataVencimento,
        )
    }

    fun aplicarAntecipacao(
        parcelas: List<ParcelaEmprestimo>,
        quantidadeUltimas: Int,
        valorPagoCentavos: Long,
        dataPagamento: LocalDate,
        descontoEmFolha: Boolean,
        agora: Instant,
    ): List<ParcelaEmprestimo> {
        val previa = calcularPrevia(parcelas, quantidadeUltimas, valorPagoCentavos)
        if (previa.parcelasSelecionadas.isEmpty()) {
            return emptyList()
        }
        val pagosPorId = distribuirValorPago(previa.parcelasSelecionadas, valorPagoCentavos)
        val statusFolha = if (descontoEmFolha) {
            StatusConferenciaFolha.AGUARDANDO_REEMBOLSO
        } else {
            StatusConferenciaFolha.NAO_APLICAVEL
        }
        return previa.parcelasSelecionadas.map { parcela ->
            val pago = pagosPorId[parcela.publicId] ?: parcela.valorNominalCentavos
            val desconto = (parcela.valorNominalCentavos - pago).coerceAtLeast(0L)
            parcela.copy(
                valorPagoCentavos = pago,
                descontoObtidoCentavos = desconto,
                status = StatusParcelaEmprestimo.ANTECIPADA,
                dataPagamento = dataPagamento,
                statusConferenciaFolha = statusFolha,
                atualizadoEm = agora,
            )
        }
    }

    private fun distribuirValorPago(selecionadas: List<ParcelaEmprestimo>, valorPagoTotal: Long): Map<String, Long> {
        val totalNominal = selecionadas.sumOf { it.valorNominalCentavos }
        if (totalNominal <= 0L) {
            return selecionadas.associate { it.publicId to 0L }
        }
        var restante = valorPagoTotal
        val mapa = LinkedHashMap<String, Long>(selecionadas.size)
        selecionadas.forEachIndexed { indice, parcela ->
            val valor = if (indice == selecionadas.lastIndex) {
                restante.coerceAtLeast(0L)
            } else {
                val proporcional = (valorPagoTotal * parcela.valorNominalCentavos) / totalNominal
                restante -= proporcional
                proporcional
            }
            mapa[parcela.publicId] = valor
        }
        return mapa
    }
}
