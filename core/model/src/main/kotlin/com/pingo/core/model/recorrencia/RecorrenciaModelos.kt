package com.pingo.core.model.recorrencia

import androidx.compose.runtime.Immutable
import com.pingo.core.model.Assinatura
import com.pingo.core.model.BeneficioVoucher
import com.pingo.core.model.Categoria
import com.pingo.core.model.Conta
import com.pingo.core.model.Instrumento
import com.pingo.core.model.TipoLancamento
import java.time.Instant
import java.time.LocalDate

enum class RegraDiaRecorrencia {
    DIA_FIXO,
    DIA_UTIL,
    ULTIMO_DIA_UTIL,
}

enum class ModoRecorrencia {
    AUTOMATICA,
    LEMBRETE,
}

enum class StatusOcorrenciaRecorrencia {
    PENDENTE,
    EFETIVADA,
    CONCILIADA,
    PULADA,
}

@Immutable
data class Recorrencia(
    val publicId: String,
    val descricao: String,
    val descricaoNormalizada: String,
    val tipo: TipoLancamento,
    val valorPrevistoCentavos: Long,
    val contaPublicId: String,
    val instrumentoPublicId: String? = null,
    val categoriaPublicId: String? = null,
    val regraDia: RegraDiaRecorrencia,
    val diaReferencia: Int? = null,
    val modo: ModoRecorrencia,
    val ativa: Boolean = true,
    val dataInicio: LocalDate,
    val dataFim: LocalDate? = null,
    val criadoEm: Instant,
    val atualizadoEm: Instant,
    val excluidoEm: Instant? = null,
)

@Immutable
data class OcorrenciaRecorrencia(
    val publicId: String,
    val recorrenciaPublicId: String,
    val competenciaMes: LocalDate,
    val dataPrevista: LocalDate,
    val valorPrevistoCentavos: Long,
    val status: StatusOcorrenciaRecorrencia,
    val lancamentoPublicId: String? = null,
    val criadoEm: Instant,
    val atualizadoEm: Instant,
    val excluidoEm: Instant? = null,
)

@Immutable
data class OcorrenciaPendenteUi(
    val ocorrenciaPublicId: String,
    val recorrenciaPublicId: String,
    val descricao: String,
    val tipo: TipoLancamento,
    val valorPrevistoCentavos: Long,
    val dataPrevista: LocalDate,
    val regraDia: RegraDiaRecorrencia,
    val diaReferencia: Int?,
    val contaApelido: String,
    val instrumentoApelido: String?,
    val categoriaNome: String?,
)

@Immutable
data class ResumoCentralRecorrencias(
    val receitasFixasCentavos: Long = 0L,
    val despesasFixasCentavos: Long = 0L,
    val beneficiosPrevistosCentavos: Long = 0L,
    val ativasCount: Int = 0,
    val proximaData: LocalDate? = null,
    val proximaDescricao: String? = null,
)

sealed interface ItemCentralRecorrencia {
    val id: String
    val titulo: String
    val valorCentavos: Long
    val tipo: TipoLancamento
    val proximaData: LocalDate?
    val ativa: Boolean

    @Immutable
    data class Manual(
        val recorrencia: Recorrencia,
        val conta: Conta?,
        val instrumento: Instrumento?,
        val categoria: Categoria?,
        override val proximaData: LocalDate?,
    ) : ItemCentralRecorrencia {
        override val id: String = "rec-${recorrencia.publicId}"
        override val titulo: String = recorrencia.descricao
        override val valorCentavos: Long = recorrencia.valorPrevistoCentavos
        override val tipo: TipoLancamento = recorrencia.tipo
        override val ativa: Boolean = recorrencia.ativa
    }

    @Immutable
    data class RecargaVoucher(
        val instrumento: Instrumento,
        val conta: Conta?,
        val beneficio: BeneficioVoucher,
        override val valorCentavos: Long,
        override val proximaData: LocalDate?,
    ) : ItemCentralRecorrencia {
        override val id: String = "voucher-${instrumento.publicId}"
        override val titulo: String = "Recarga ${beneficio.name}"
        override val tipo: TipoLancamento = TipoLancamento.RECEITA
        override val ativa: Boolean = !instrumento.arquivado
    }

    @Immutable
    data class AssinaturaConfirmada(val assinatura: Assinatura, val conta: Conta?, val instrumento: Instrumento?) :
        ItemCentralRecorrencia {
        override val id: String = "assinatura-${assinatura.publicId}"
        override val titulo: String = assinatura.estabelecimento
        override val valorCentavos: Long = assinatura.valorReferenciaCentavos
        override val tipo: TipoLancamento = TipoLancamento.DESPESA
        override val proximaData: LocalDate? = assinatura.proximaCobrancaEstimada
        override val ativa: Boolean = true
    }
}

@Immutable
data class CentralRecorrencias(
    val resumo: ResumoCentralRecorrencias,
    val pendentes: List<OcorrenciaPendenteUi>,
    val itens: List<ItemCentralRecorrencia>,
)

@Immutable
data class DetalheRecorrenciaCompleto(
    val recorrencia: Recorrencia,
    val conta: Conta?,
    val instrumento: Instrumento?,
    val categoria: Categoria?,
    val proximaData: LocalDate?,
    val ocorrencias: List<OcorrenciaRecorrencia>,
)

@Immutable
data class ProximaRecorrenciaInicio(
    val itemId: String,
    val recorrenciaPublicId: String?,
    val titulo: String,
    val subtitulo: String,
    val valorCentavos: Long,
    val tipo: TipoLancamento,
    val ehBeneficio: Boolean,
    val ehLembrete: Boolean,
    val dataPrevista: LocalDate,
    val categoriaNome: String?,
)
