package com.pingo.core.data.emprestimo

interface AgendadorDeAvisosDeEmprestimo {
    suspend fun reconciliarTodos()

    suspend fun cancelarParaEmprestimo(emprestimoPublicId: String)

    suspend fun cancelarTodos()
}
