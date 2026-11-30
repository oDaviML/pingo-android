package com.pingo.feature.recurrences.impl

sealed interface RecorrenciaDetalheEvent {
    data object AlternarAtiva : RecorrenciaDetalheEvent

    data object SolicitarExclusao : RecorrenciaDetalheEvent

    data object CancelarExclusao : RecorrenciaDetalheEvent

    data object ConfirmarExclusao : RecorrenciaDetalheEvent

    data class ConfirmarOcorrencia(val ocorrenciaPublicId: String) : RecorrenciaDetalheEvent

    data class PularOcorrencia(val ocorrenciaPublicId: String) : RecorrenciaDetalheEvent

    data object DispensarErro : RecorrenciaDetalheEvent
}
