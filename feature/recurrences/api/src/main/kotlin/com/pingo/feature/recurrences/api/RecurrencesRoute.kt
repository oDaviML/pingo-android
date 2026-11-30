package com.pingo.feature.recurrences.api

object RecurrencesRoute {
    const val ROUTE = "recurrences"

    const val ARG_RECORRENCIA_ID = "recorrenciaId"

    const val NOVA_ROUTE = "recurrences/nova"

    const val EDITAR_ROUTE = "recurrences/editar/{$ARG_RECORRENCIA_ID}"

    const val DETALHE_ROUTE = "recurrences/detalhe/{$ARG_RECORRENCIA_ID}"

    fun editar(publicId: String): String = "recurrences/editar/$publicId"

    fun detalhe(publicId: String): String = "recurrences/detalhe/$publicId"
}
