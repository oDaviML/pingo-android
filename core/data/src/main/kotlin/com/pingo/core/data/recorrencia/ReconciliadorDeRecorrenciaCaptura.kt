package com.pingo.core.data.recorrencia

import com.pingo.core.model.Lancamento
import java.time.Instant

interface ReconciliadorDeRecorrenciaCaptura {
    suspend fun reconciliarAposCaptura(lancamento: Lancamento, agora: Instant)

    object NoOp : ReconciliadorDeRecorrenciaCaptura {
        override suspend fun reconciliarAposCaptura(lancamento: Lancamento, agora: Instant) = Unit
    }
}
