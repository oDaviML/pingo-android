package com.pingo.core.data.captura

import com.pingo.core.model.Conta
import com.pingo.core.model.Instrumento
import com.pingo.core.model.MotivoPendencia
import com.pingo.core.model.TipoInstrumento

internal sealed interface ResolucaoDeVinculo {
    val contaPublicId: String?
    val instrumento: Instrumento?
    val motivo: MotivoPendencia?

    data class Resolvido(override val contaPublicId: String, override val instrumento: Instrumento?) : ResolucaoDeVinculo {
        override val motivo: MotivoPendencia? = null
    }

    data class Pendente(override val motivo: MotivoPendencia) : ResolucaoDeVinculo {
        override val contaPublicId: String? = null
        override val instrumento: Instrumento? = null
    }

    companion object {
        fun de(
            digitos: String?,
            contas: List<Conta>,
            instrumentos: List<Instrumento>,
            tipoEsperado: TipoInstrumento? = null,
            suportaContasDiretas: Boolean = true,
        ): ResolucaoDeVinculo {
            if (tipoEsperado != null || digitos != null || !suportaContasDiretas) {
                return quandoInstrumento(ResolucaoDeInstrumento.de(digitos, instrumentos, tipoEsperado))
            }
            return when {
                contas.size == 1 -> Resolvido(contaPublicId = contas.single().publicId, instrumento = null)
                contas.size > 1 -> Pendente(MotivoPendencia.CONTA_AMBIGUA)
                else -> Pendente(MotivoPendencia.CONTA_NAO_ENCONTRADA)
            }
        }

        private fun quandoInstrumento(resolucao: ResolucaoDeInstrumento): ResolucaoDeVinculo = when (resolucao) {
            is ResolucaoDeInstrumento.Resolvido -> Resolvido(
                contaPublicId = resolucao.instrumento.contaPublicId,
                instrumento = resolucao.instrumento,
            )
            ResolucaoDeInstrumento.Ambiguo -> Pendente(MotivoPendencia.INSTRUMENTO_AMBIGUO)
            ResolucaoDeInstrumento.NaoEncontrado -> Pendente(MotivoPendencia.INSTRUMENTO_NAO_ENCONTRADO)
        }
    }
}
