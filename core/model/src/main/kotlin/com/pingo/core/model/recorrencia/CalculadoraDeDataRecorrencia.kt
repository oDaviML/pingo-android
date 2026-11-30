package com.pingo.core.model.recorrencia

import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

object CalculadoraDeDataRecorrencia {
    val ZONA_SAO_PAULO: ZoneId = ZoneId.of("America/Sao_Paulo")
    const val MIN_DIA_UTIL = 1
    const val MAX_DIA_UTIL = 23
    const val MIN_DIA_FIXO = 1
    const val MAX_DIA_FIXO = 31

    fun dataNoMes(mes: YearMonth, regra: RegraDiaRecorrencia, diaReferencia: Int?): LocalDate = when (regra) {
        RegraDiaRecorrencia.DIA_FIXO -> {
            val dia = (diaReferencia ?: MIN_DIA_FIXO).coerceIn(MIN_DIA_FIXO, MAX_DIA_FIXO)
            mes.atDay(minOf(dia, mes.lengthOfMonth()))
        }
        RegraDiaRecorrencia.DIA_UTIL -> {
            val diasUteis = FeriadosNacionaisBrasil.diasUteisNoMes(mes)
            val indice = ((diaReferencia ?: MIN_DIA_UTIL).coerceIn(MIN_DIA_UTIL, MAX_DIA_UTIL) - 1)
                .coerceAtMost(diasUteis.lastIndex)
            diasUteis[indice]
        }
        RegraDiaRecorrencia.ULTIMO_DIA_UTIL -> FeriadosNacionaisBrasil.diasUteisNoMes(mes).last()
    }

    fun proximasDatas(
        regra: RegraDiaRecorrencia,
        diaReferencia: Int?,
        aPartirDe: LocalDate,
        quantidade: Int = 3,
        dataFim: LocalDate? = null,
    ): List<LocalDate> {
        if (quantidade <= 0 || (dataFim != null && dataFim.isBefore(aPartirDe))) {
            return emptyList()
        }
        val resultado = mutableListOf<LocalDate>()
        var mes = YearMonth.from(aPartirDe)
        var iteracoes = 0
        while (resultado.size < quantidade && iteracoes < quantidade + 12) {
            val data = dataNoMes(mes, regra, diaReferencia)
            if (dataFim != null && data.isAfter(dataFim)) {
                break
            }
            if (!data.isBefore(aPartirDe)) {
                resultado.add(data)
            }
            mes = mes.plusMonths(1)
            iteracoes++
        }
        return resultado
    }

    fun gerarCompetenciasDevidas(
        recorrencia: Recorrencia,
        ateDataInclusiva: LocalDate,
        competenciasExistentes: Set<LocalDate>,
    ): List<Pair<LocalDate, LocalDate>> {
        if (!recorrencia.ativa || recorrencia.excluidoEm != null || ateDataInclusiva.isBefore(recorrencia.dataInicio)) {
            return emptyList()
        }
        val limite = recorrencia.dataFim?.let { minOf(it, ateDataInclusiva) } ?: ateDataInclusiva
        if (limite.isBefore(recorrencia.dataInicio)) {
            return emptyList()
        }
        val resultado = mutableListOf<Pair<LocalDate, LocalDate>>()
        var mes = YearMonth.from(recorrencia.dataInicio)
        val mesFinal = YearMonth.from(limite)
        while (!mes.isAfter(mesFinal)) {
            val competencia = mes.atDay(1)
            val dataPrevista = dataNoMes(mes, recorrencia.regraDia, recorrencia.diaReferencia)
            if (!dataPrevista.isBefore(recorrencia.dataInicio) &&
                !dataPrevista.isAfter(limite) &&
                competencia !in competenciasExistentes
            ) {
                resultado.add(competencia to dataPrevista)
            }
            mes = mes.plusMonths(1)
        }
        return resultado
    }
}
