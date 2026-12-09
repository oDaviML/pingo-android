package com.pingo.sync

import com.pingo.core.data.assinatura.AgendadorDeAvisosOpcional
import com.pingo.core.data.emprestimo.AgendadorDeAvisosDeEmprestimoOpcional
import com.pingo.core.data.recorrencia.MaterializarRecorrenciasUseCase
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SyncEngineExtras private constructor(
    val clock: Clock,
    val agendadorDeAvisos: AgendadorDeAvisosOpcional,
    val agendadorDeAvisosDeEmprestimo: AgendadorDeAvisosDeEmprestimoOpcional,
    val materializadorRecorrencias: (suspend () -> Int)?,
) {
    @Inject
    constructor(
        clock: Clock,
        agendadorDeAvisos: AgendadorDeAvisosOpcional,
        agendadorDeAvisosDeEmprestimo: AgendadorDeAvisosDeEmprestimoOpcional,
        materializarRecorrencias: MaterializarRecorrenciasUseCase,
    ) : this(
        clock = clock,
        agendadorDeAvisos = agendadorDeAvisos,
        agendadorDeAvisosDeEmprestimo = agendadorDeAvisosDeEmprestimo,
        materializadorRecorrencias = materializarRecorrencias::invoke,
    )

    constructor(clock: Clock = Clock.systemDefaultZone()) : this(
        clock = clock,
        agendadorDeAvisos = AgendadorDeAvisosOpcional(),
        agendadorDeAvisosDeEmprestimo = AgendadorDeAvisosDeEmprestimoOpcional(),
        materializadorRecorrencias = null,
    )
}
