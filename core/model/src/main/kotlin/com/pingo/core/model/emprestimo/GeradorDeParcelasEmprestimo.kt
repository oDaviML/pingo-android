package com.pingo.core.model.emprestimo

import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID

object GeradorDeParcelasEmprestimo {
    fun gerar(emprestimo: Emprestimo, agora: Instant, gerarId: () -> String = { UUID.randomUUID().toString() }): List<ParcelaEmprestimo> {
        require(emprestimo.totalParcelas in 1..480) { "Total de parcelas inválido: ${emprestimo.totalParcelas}" }
        require(emprestimo.valorParcelaCentavos > 0L) { "Valor da parcela deve ser positivo" }
        val competenciaInicial = YearMonth.from(emprestimo.dataPrimeiraParcela)
        val statusFolhaInicial = if (emprestimo.descontoEmFolha) {
            StatusConferenciaFolha.PENDENTE_CONFERENCIA
        } else {
            StatusConferenciaFolha.NAO_APLICAVEL
        }
        return (1..emprestimo.totalParcelas).map { numero ->
            val vencimento = if (numero == 1) {
                emprestimo.dataPrimeiraParcela
            } else {
                val mes = competenciaInicial.plusMonths((numero - 1).toLong())
                mes.atDay(emprestimo.diaVencimento.coerceIn(1, mes.lengthOfMonth()))
            }
            ParcelaEmprestimo(
                publicId = gerarId(),
                emprestimoPublicId = emprestimo.publicId,
                numeroParcela = numero,
                dataVencimento = vencimento,
                valorNominalCentavos = emprestimo.valorParcelaCentavos,
                status = StatusParcelaEmprestimo.PREVISTA,
                statusConferenciaFolha = statusFolhaInicial,
                criadoEm = agora,
                atualizadoEm = agora,
            )
        }
    }

    fun resumir(emprestimo: Emprestimo, parcelas: List<ParcelaEmprestimo>): ResumoEmprestimo {
        val ativas = parcelas.filter { it.excluidoEm == null }.sortedBy { it.numeroParcela }
        val abertas = ativas.filter {
            it.status == StatusParcelaEmprestimo.PREVISTA || it.status == StatusParcelaEmprestimo.ATRASADA
        }
        val quitadas = ativas.filter {
            it.status == StatusParcelaEmprestimo.PAGA || it.status == StatusParcelaEmprestimo.ANTECIPADA
        }
        val pendenciasFolha = if (emprestimo.descontoEmFolha) {
            ativas.count {
                it.statusConferenciaFolha == StatusConferenciaFolha.PENDENTE_CONFERENCIA ||
                    it.statusConferenciaFolha == StatusConferenciaFolha.AGUARDANDO_REEMBOLSO
            }
        } else {
            0
        }
        return ResumoEmprestimo(
            emprestimo = emprestimo,
            parcelas = ativas,
            parcelasRestantes = abertas.size,
            parcelasPagasOuAntecipadas = quitadas.size,
            saldoDevedorNominalCentavos = abertas.sumOf { it.valorNominalCentavos },
            totalPagoCentavos = quitadas.sumOf { it.valorPagoCentavos ?: it.valorNominalCentavos },
            economiaAcumuladaCentavos = quitadas.sumOf { it.descontoObtidoCentavos ?: 0L },
            dataPrevistaQuitacao = abertas.lastOrNull()?.dataVencimento,
            proximoVencimento = abertas.firstOrNull()?.dataVencimento,
            pendenciasFolhaCount = pendenciasFolha,
        )
    }
}
