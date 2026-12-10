package com.pingo.feature.recurrences.impl

import com.pingo.core.model.assinatura.SugestaoDeAssinatura

sealed interface RecurrencesEvent {
    data class SelecionarFiltro(val filtro: FiltroRecorrencia) : RecurrencesEvent

    data class ConfirmarOcorrencia(val ocorrenciaPublicId: String) : RecurrencesEvent

    data class PularOcorrencia(val ocorrenciaPublicId: String) : RecurrencesEvent

    data class ConfirmarSugestaoAssinatura(val sugestao: SugestaoDeAssinatura) : RecurrencesEvent

    data class RecusarSugestaoAssinatura(val sugestao: SugestaoDeAssinatura) : RecurrencesEvent

    data class SolicitarCancelamentoAssinatura(val publicId: String, val titulo: String) : RecurrencesEvent

    data object ConfirmarCancelamentoAssinatura : RecurrencesEvent

    data object DispensarCancelamentoAssinatura : RecurrencesEvent

    data object DispensarErro : RecurrencesEvent
}
