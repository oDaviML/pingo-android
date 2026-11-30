package com.pingo.sync

import com.pingo.core.data.assinatura.AgendadorDeAvisosOpcional
import com.pingo.core.data.recorrencia.MaterializarRecorrenciasUseCase
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SyncEngineExtras private constructor(
    val clock: Clock,
    val agendadorDeAvisos: AgendadorDeAvisosOpcional,
    val materializadorRecorrencias: (suspend () -> Int)?,
) {
    @Inject
    constructor(
        clock: Clock,
        agendadorDeAvisos: AgendadorDeAvisosOpcional,
        materializarRecorrencias: MaterializarRecorrenciasUseCase,
    ) : this(
        clock = clock,
        agendadorDeAvisos = agendadorDeAvisos,
        materializadorRecorrencias = materializarRecorrencias::invoke,
    )

    constructor(clock: Clock = Clock.systemDefaultZone()) : this(clock, AgendadorDeAvisosOpcional(), null)
}
