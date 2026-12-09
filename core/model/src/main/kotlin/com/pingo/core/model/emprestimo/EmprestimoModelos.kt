package com.pingo.core.model.emprestimo

import androidx.compose.runtime.Immutable
import com.pingo.core.model.InstituicaoFinanceira
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth

enum class ModalidadeEmprestimo {
    CONSIGNADO_CLT,
    EMPRESTIMO_PESSOAL,
    FINANCIAMENTO,
    OUTRO,
}

enum class StatusEmprestimo {
    ATIVO,
    QUITADO,
    ATRASADO,
}

enum class StatusParcelaEmprestimo {
    PREVISTA,
    PAGA,
    ANTECIPADA,
    ATRASADA,
}

enum class StatusConferenciaFolha {
    NAO_APLICAVEL,
    PENDENTE_CONFERENCIA,
    DESCONTADA_EM_FOLHA,
    PAGA_MANUAL_NO_APP,
    AGUARDANDO_REEMBOLSO,
    REEMBOLSADA,
}

@Immutable
data class Emprestimo(
    val publicId: String,
    val instituicao: InstituicaoFinanceira,
    val instituicaoNomeLivre: String? = null,
    val apelido: String,
    val modalidade: ModalidadeEmprestimo,
    val contaPublicId: String? = null,
    val valorLiberadoLiquidoCentavos: Long,
    val iofCentavos: Long = 0L,
    val valorTotalFinanciadoCentavos: Long,
    val totalParcelas: Int,
    val valorParcelaCentavos: Long,
    val jurosMensalPercentual: Double,
    val cetMensalPercentual: Double,
    val dataContratacao: LocalDate,
    val dataPrimeiraParcela: LocalDate,
    val diaVencimento: Int,
    val descontoEmFolha: Boolean,
    val status: StatusEmprestimo = StatusEmprestimo.ATIVO,
    val observacao: String? = null,
    val criadoEm: Instant,
    val atualizadoEm: Instant,
    val excluidoEm: Instant? = null,
)

@Immutable
data class ParcelaEmprestimo(
    val publicId: String,
    val emprestimoPublicId: String,
    val numeroParcela: Int,
    val dataVencimento: LocalDate,
    val valorNominalCentavos: Long,
    val valorPagoCentavos: Long? = null,
    val descontoObtidoCentavos: Long? = null,
    val status: StatusParcelaEmprestimo,
    val dataPagamento: LocalDate? = null,
    val statusConferenciaFolha: StatusConferenciaFolha = StatusConferenciaFolha.NAO_APLICAVEL,
    val lancamentoPublicId: String? = null,
    val criadoEm: Instant,
    val atualizadoEm: Instant,
    val excluidoEm: Instant? = null,
)

@Immutable
data class ResumoEmprestimo(
    val emprestimo: Emprestimo,
    val parcelas: List<ParcelaEmprestimo>,
    val parcelasRestantes: Int,
    val parcelasPagasOuAntecipadas: Int,
    val saldoDevedorNominalCentavos: Long,
    val totalPagoCentavos: Long,
    val economiaAcumuladaCentavos: Long,
    val dataPrevistaQuitacao: LocalDate?,
    val proximoVencimento: LocalDate?,
    val pendenciasFolhaCount: Int,
)

@Immutable
data class ItemChecklistConsignado(
    val emprestimoPublicId: String,
    val apelido: String,
    val parcelaPublicId: String,
    val numeroParcela: Int,
    val dataVencimento: LocalDate,
    val valorNominalCentavos: Long,
    val statusConferenciaFolha: StatusConferenciaFolha,
)

@Immutable
data class ResumoAntecipacao(
    val parcelasSelecionadas: List<ParcelaEmprestimo>,
    val totalNominalCentavos: Long,
    val valorPagoCentavos: Long,
    val descontoObtidoCentavos: Long,
    val saldoDevedorRestanteCentavos: Long,
    val novaDataQuitacao: LocalDate?,
)

@Immutable
data class ResultadoSimulacaoAntecipacao(
    val descontoCentavos: Long,
    val percentualDesconto: Double,
    val taxaImplicitaMensalPercentual: Double,
    val cetContratoPercentual: Double,
    val valeAPena: Boolean,
    val motivo: String,
)

@Immutable
data class ResultadoSimulacaoTroca(
    val saldoAtualNominalCentavos: Long,
    val custoNovoTotalCentavos: Long,
    val diferencaTotalCentavos: Long,
    val diferencaParcelaMensalCentavos: Long,
    val alongouPrazo: Boolean,
    val recomendacao: String,
)

@Immutable
data class ResumoContratoImportado(
    val instituicao: InstituicaoFinanceira? = null,
    val instituicaoNomeLivre: String? = null,
    val modalidade: ModalidadeEmprestimo? = null,
    val valorLiberadoLiquidoCentavos: Long? = null,
    val iofCentavos: Long? = null,
    val valorTotalFinanciadoCentavos: Long? = null,
    val totalParcelas: Int? = null,
    val valorParcelaCentavos: Long? = null,
    val jurosMensalPercentual: Double? = null,
    val cetMensalPercentual: Double? = null,
    val dataContratacao: LocalDate? = null,
    val dataPrimeiraParcela: LocalDate? = null,
    val diaVencimento: Int? = null,
    val descontoEmFolha: Boolean? = null,
)

@Immutable
data class ItemDividaFinanceira(
    val id: String,
    val titulo: String,
    val origem: String,
    val custoMensalCentavos: Long,
    val totalRestanteCentavos: Long,
    val cetMensalPercentual: Double?,
    val parcelasRestantes: Int,
)

@Immutable
data class PainelDividasFinanceiras(
    val custoMensalDividasCentavos: Long,
    val custoMensalConsumoCentavos: Long,
    val totalNominalDividasCentavos: Long,
    val itensPriorizados: List<ItemDividaFinanceira>,
)

@Immutable
data class MesProjetadoFluxoCaixa(
    val mes: YearMonth,
    val receitasPrevistasCentavos: Long,
    val faturasLancadasCentavos: Long,
    val parcelasEmprestimoContaCentavos: Long,
    val parcelasConsignadoFolhaCentavos: Long,
    val recorrenciasFixasCentavos: Long,
    val assinaturasCentavos: Long,
    val gastosVariaveisEstimadosCentavos: Long,
    val saldoProjetadoCentavos: Long,
    val caixaAcumuladoCentavos: Long,
    val emDeficit: Boolean,
)

@Immutable
data class MarcoAlivioDivida(val mes: YearMonth, val valorLiberadoMensalCentavos: Long, val descricoesEncerradas: List<String>)

@Immutable
data class ProjecaoFluxoCaixa(
    val meses: List<MesProjetadoFluxoCaixa>,
    val marcosAlivio: List<MarcoAlivioDivida>,
    val mediaVariavelBaseCentavos: Long,
    val primeiroMesDeficit: YearMonth?,
)
