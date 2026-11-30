package com.pingo.feature.recurrences.impl

sealed interface RecurrencesEvent {
    data class SelecionarFiltro(val filtro: FiltroRecorrencia) : RecurrencesEvent

    data class ConfirmarOcorrencia(val ocorrenciaPublicId: String) : RecurrencesEvent

    data class PularOcorrencia(val ocorrenciaPublicId: String) : RecurrencesEvent

    data object DispensarErro : RecurrencesEvent
}
