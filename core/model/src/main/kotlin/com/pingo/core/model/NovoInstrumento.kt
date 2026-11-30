package com.pingo.core.model

import com.pingo.core.model.recorrencia.RegraDiaRecorrencia

data class NovoInstrumento(
    val tipo: TipoInstrumento,
    val apelido: String,
    val ultimosDigitos: String? = null,
    val fechamentoDia: Int? = null,
    val vencimentoDia: Int? = null,
    val beneficio: BeneficioVoucher? = null,
    val saldoCentavos: Long? = null,
    val diaRecarga: Int? = null,
    val regraDiaRecarga: RegraDiaRecorrencia? = null,
    val valorRecargaCentavos: Long? = null,
) {
    fun valido(): Boolean = apelidoValido(apelido) && configuracao().valida()

    fun configuracao(): ConfiguracaoDeInstrumento = ConfiguracaoDeInstrumento(
        tipo = tipo,
        ultimosDigitos = ultimosDigitos,
        fechamentoDia = fechamentoDia,
        vencimentoDia = vencimentoDia,
        beneficio = beneficio,
        saldoCentavos = saldoCentavos,
        diaRecarga = diaRecarga,
        regraDiaRecarga = regraDiaRecarga,
        valorRecargaCentavos = valorRecargaCentavos,
    )
}
