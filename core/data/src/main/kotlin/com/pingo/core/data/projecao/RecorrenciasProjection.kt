package com.pingo.core.data.projecao

import com.pingo.core.model.recorrencia.CentralRecorrencias
import com.pingo.core.model.recorrencia.DetalheRecorrenciaCompleto
import com.pingo.core.model.recorrencia.ProximaRecorrenciaInicio
import kotlinx.coroutines.flow.Flow

interface RecorrenciasProjection {
    fun observeCentralRecorrencias(): Flow<CentralRecorrencias>

    fun observeDetalheRecorrencia(publicId: String): Flow<DetalheRecorrenciaCompleto?>

    fun observeProximasInicio(limite: Int = 3): Flow<List<ProximaRecorrenciaInicio>>
}
