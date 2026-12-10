package com.pingo.feature.accounts.api

object AccountsRoute {
    const val ROUTE = "accounts"

    const val ARG_CONTA_ID = "contaId"

    const val ARG_INSTRUMENTO_ID = "instrumentoId"

    const val ARG_LANCAMENTO_ID = "lancamentoId"

    const val NOVA_ROUTE = "accounts/nova"

    const val EDITAR_ROUTE = "accounts/editar/{$ARG_CONTA_ID}"

    const val FATURAS_ROUTE = "accounts/faturas/{$ARG_INSTRUMENTO_ID}"

    const val RATEAR_RECARGA_ROUTE = "accounts/ratear-recarga?$ARG_LANCAMENTO_ID={$ARG_LANCAMENTO_ID}"

    fun editar(publicId: String): String = "accounts/editar/$publicId"

    fun faturas(instrumentoPublicId: String): String = "accounts/faturas/$instrumentoPublicId"

    fun ratearRecarga(lancamentoPublicId: String? = null): String = if (lancamentoPublicId.isNullOrBlank()) {
        "accounts/ratear-recarga"
    } else {
        "accounts/ratear-recarga?$ARG_LANCAMENTO_ID=$lancamentoPublicId"
    }
}
