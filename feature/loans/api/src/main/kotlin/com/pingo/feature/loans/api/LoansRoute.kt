package com.pingo.feature.loans.api

object LoansRoute {
    const val ROUTE = "loans"

    const val ARG_EMPRESTIMO_ID = "emprestimoId"

    const val NOVO_ROUTE = "loans/novo"

    const val SIMULADOR_ROUTE = "loans/simulador"

    const val EDITAR_ROUTE = "loans/editar/{$ARG_EMPRESTIMO_ID}"

    const val DETALHE_ROUTE = "loans/detalhe/{$ARG_EMPRESTIMO_ID}"

    fun editar(publicId: String): String = "loans/editar/$publicId"

    fun detalhe(publicId: String): String = "loans/detalhe/$publicId"
}
