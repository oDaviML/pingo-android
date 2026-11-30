package com.pingo.feature.recurrences.impl

import com.pingo.core.model.TipoLancamento
import com.pingo.core.model.recorrencia.ModoRecorrencia
import com.pingo.core.model.recorrencia.RegraDiaRecorrencia
import java.time.LocalDate

sealed interface RecorrenciaFormEvent {
    data class AlterarDescricao(val valor: String) : RecorrenciaFormEvent

    data class AlterarValor(val valor: String) : RecorrenciaFormEvent

    data class SelecionarTipo(val tipo: TipoLancamento) : RecorrenciaFormEvent

    data class SelecionarContaDespesa(val contaPublicId: String) : RecorrenciaFormEvent

    data class SelecionarFormaPagamentoDespesa(val instrumentoPublicId: String?) : RecorrenciaFormEvent

    data class SelecionarDestinoReceita(val contaPublicId: String, val instrumentoPublicId: String?) : RecorrenciaFormEvent

    data class SelecionarCategoria(val categoriaPublicId: String?) : RecorrenciaFormEvent

    data class SelecionarRegraDia(val regra: RegraDiaRecorrencia) : RecorrenciaFormEvent

    data class AlterarDia(val valor: String) : RecorrenciaFormEvent

    data class SelecionarModo(val modo: ModoRecorrencia) : RecorrenciaFormEvent

    data class SelecionarDataInicio(val data: LocalDate) : RecorrenciaFormEvent

    data object Salvar : RecorrenciaFormEvent
}
