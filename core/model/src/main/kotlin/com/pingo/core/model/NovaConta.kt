package com.pingo.core.model

data class NovaConta(
    val instituicao: InstituicaoFinanceira,
    val apelido: String,
    val tipo: TipoConta,
    val instrumentos: List<NovoInstrumento>,
) {
    fun valida(): Boolean {
        val quantidadeValida = tipo == TipoConta.CORRENTE || instrumentos.isNotEmpty()
        return apelidoValido(apelido) && quantidadeValida && instrumentos.all { it.valido() }
    }
}
