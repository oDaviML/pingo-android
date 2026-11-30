package com.pingo.sync

import com.pingo.core.model.recorrencia.ModoRecorrencia
import com.pingo.core.model.recorrencia.RegraDiaRecorrencia
import com.pingo.core.model.recorrencia.StatusOcorrenciaRecorrencia

internal fun RegraDiaRecorrencia.toApiValue(): String = when (this) {
    RegraDiaRecorrencia.DIA_FIXO -> "DiaFixo"
    RegraDiaRecorrencia.DIA_UTIL -> "DiaUtil"
    RegraDiaRecorrencia.ULTIMO_DIA_UTIL -> "UltimoDiaUtil"
}

internal fun regraDiaRecorrenciaFromApi(value: String): RegraDiaRecorrencia = when (value) {
    "DiaUtil" -> RegraDiaRecorrencia.DIA_UTIL
    "UltimoDiaUtil" -> RegraDiaRecorrencia.ULTIMO_DIA_UTIL
    else -> RegraDiaRecorrencia.DIA_FIXO
}

internal fun ModoRecorrencia.toApiValue(): String = when (this) {
    ModoRecorrencia.AUTOMATICA -> "Automatica"
    ModoRecorrencia.LEMBRETE -> "Lembrete"
}

internal fun modoRecorrenciaFromApi(value: String): ModoRecorrencia = when (value) {
    "Lembrete" -> ModoRecorrencia.LEMBRETE
    else -> ModoRecorrencia.AUTOMATICA
}

internal fun StatusOcorrenciaRecorrencia.toApiValue(): String = when (this) {
    StatusOcorrenciaRecorrencia.PENDENTE -> "Pendente"
    StatusOcorrenciaRecorrencia.EFETIVADA -> "Efetivada"
    StatusOcorrenciaRecorrencia.CONCILIADA -> "Conciliada"
    StatusOcorrenciaRecorrencia.PULADA -> "Pulada"
}

internal fun statusOcorrenciaRecorrenciaFromApi(value: String): StatusOcorrenciaRecorrencia = when (value) {
    "Efetivada" -> StatusOcorrenciaRecorrencia.EFETIVADA
    "Conciliada" -> StatusOcorrenciaRecorrencia.CONCILIADA
    "Pulada" -> StatusOcorrenciaRecorrencia.PULADA
    else -> StatusOcorrenciaRecorrencia.PENDENTE
}
