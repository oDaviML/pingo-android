package com.pingo.feature.recurrences.impl

import com.pingo.core.model.Conta
import com.pingo.core.model.Instrumento
import com.pingo.core.model.TipoInstrumento
import com.pingo.core.model.recorrencia.ModoRecorrencia
import com.pingo.core.model.recorrencia.RegraDiaRecorrencia
import com.pingo.core.model.recorrencia.StatusOcorrenciaRecorrencia
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val FORMATADOR_DATA_CURTA: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM", Locale("pt", "BR"))
private val FORMATADOR_DATA_COMPLETA: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale("pt", "BR"))
private val FORMATADOR_COMPETENCIA: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM/yyyy", Locale("pt", "BR"))

internal fun formatarDataCurta(data: LocalDate): String = FORMATADOR_DATA_CURTA.format(data)

internal fun formatarDataCompleta(data: LocalDate): String = FORMATADOR_DATA_COMPLETA.format(data)

internal fun formatarCompetencia(competencia: LocalDate): String =
    FORMATADOR_COMPETENCIA.format(competencia).replaceFirstChar { it.uppercase() }

internal fun descreverRegraDia(regra: RegraDiaRecorrencia, diaReferencia: Int?): String = when (regra) {
    RegraDiaRecorrencia.DIA_FIXO -> "Todo dia ${diaReferencia ?: 1}"
    RegraDiaRecorrencia.DIA_UTIL -> "Todo ${diaReferencia ?: 1}º dia útil"
    RegraDiaRecorrencia.ULTIMO_DIA_UTIL -> "Último dia útil do mês"
}

internal fun rotuloDoModo(modo: ModoRecorrencia): String = when (modo) {
    ModoRecorrencia.AUTOMATICA -> "Automática"
    ModoRecorrencia.LEMBRETE -> "Lembrete"
}

internal fun rotuloStatusOcorrencia(status: StatusOcorrenciaRecorrencia): String = when (status) {
    StatusOcorrenciaRecorrencia.PENDENTE -> "Pendente"
    StatusOcorrenciaRecorrencia.EFETIVADA -> "Registrada"
    StatusOcorrenciaRecorrencia.CONCILIADA -> "Conciliada"
    StatusOcorrenciaRecorrencia.PULADA -> "Pulada"
}

internal fun descreverVinculo(conta: Conta?, instrumento: Instrumento?): String = when {
    instrumento != null && conta != null -> when (instrumento.tipo) {
        TipoInstrumento.VOUCHER -> "${conta.apelido} · ${instrumento.beneficio?.name ?: instrumento.apelido}"
        TipoInstrumento.CREDITO, TipoInstrumento.DEBITO -> {
            val digitos = instrumento.ultimosDigitos?.let { " ••••$it" }.orEmpty()
            "${conta.apelido} · ${instrumento.apelido}$digitos"
        }
    }
    conta != null -> "${conta.apelido} · Conta"
    else -> "Conta não informada"
}

internal fun descreverApelidosVinculo(contaApelido: String, instrumentoApelido: String?): String =
    if (instrumentoApelido != null) "$contaApelido · $instrumentoApelido" else "$contaApelido · Conta"

internal fun centavosParaTextoEditavel(centavos: Long): String {
    if (centavos <= 0L) {
        return ""
    }
    val reais = centavos / CENTAVOS_POR_REAL
    val resto = (centavos % CENTAVOS_POR_REAL).toString().padStart(DIGITOS_CENTAVOS, '0')
    return "$reais,$resto"
}

private const val CENTAVOS_POR_REAL = 100L
private const val DIGITOS_CENTAVOS = 2
