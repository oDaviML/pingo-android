package com.pingo.core.data.emprestimo

import java.util.Optional
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AgendadorDeAvisosDeEmprestimoOpcional @Inject constructor(private val opcional: Optional<AgendadorDeAvisosDeEmprestimo>) {
    constructor() : this(Optional.empty())

    suspend fun reconciliarTodos() {
        if (opcional.isPresent) {
            opcional.get().reconciliarTodos()
        }
    }

    suspend fun cancelarParaEmprestimo(emprestimoPublicId: String) {
        if (opcional.isPresent) {
            opcional.get().cancelarParaEmprestimo(emprestimoPublicId)
        }
    }

    suspend fun cancelarTodos() {
        if (opcional.isPresent) {
            opcional.get().cancelarTodos()
        }
    }
}
