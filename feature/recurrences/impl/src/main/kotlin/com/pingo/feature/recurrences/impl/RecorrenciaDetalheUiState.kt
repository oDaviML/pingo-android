package com.pingo.feature.recurrences.impl

import androidx.compose.runtime.Immutable
import com.pingo.core.model.recorrencia.DetalheRecorrenciaCompleto

@Immutable
data class RecorrenciaDetalheUiState(
    val carregando: Boolean = true,
    val detalhe: DetalheRecorrenciaCompleto? = null,
    val processando: Boolean = false,
    val processandoOcorrenciaId: String? = null,
    val confirmarExclusaoVisivel: Boolean = false,
    val erro: String? = null,
    val excluido: Boolean = false,
) {
    val naoEncontrada: Boolean
        get() = !carregando && detalhe == null && !excluido
}
