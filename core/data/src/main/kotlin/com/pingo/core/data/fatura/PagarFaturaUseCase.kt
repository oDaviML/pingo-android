package com.pingo.core.data.fatura

import com.pingo.core.data.TransacaoLocal
import com.pingo.core.data.mapper.toModel
import com.pingo.core.database.dao.ContaDao
import com.pingo.core.database.dao.FaturaDao
import com.pingo.core.database.dao.InstrumentoDao
import com.pingo.core.database.dao.LancamentoDao
import com.pingo.core.database.entity.FaturaEntity
import com.pingo.core.database.entity.InstrumentoEntity
import com.pingo.core.database.entity.LancamentoEntity
import com.pingo.core.model.Fatura
import com.pingo.core.model.InstituicaoFinanceira
import com.pingo.core.model.OrigemLancamento
import com.pingo.core.model.StatusFatura
import com.pingo.core.model.StatusLancamento
import com.pingo.core.model.TipoLancamento
import com.pingo.core.model.fatura.CalendarioDeFatura
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZonedDateTime
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

sealed interface ResultadoPagamentoFatura {
    data class Paga(val fatura: Fatura, val pagamentoLancamentoPublicId: String?) : ResultadoPagamentoFatura

    data object NaoEncontrada : ResultadoPagamentoFatura

    data object ValorInvalido : ResultadoPagamentoFatura
}

@Singleton
class PagarFaturaUseCase @Inject constructor(
    private val transacaoLocal: TransacaoLocal,
    private val faturaDao: FaturaDao,
    private val instrumentoDao: InstrumentoDao,
    private val contaDao: ContaDao,
    private val lancamentoDao: LancamentoDao,
    private val clock: Clock,
) {
    suspend operator fun invoke(
        faturaPublicId: String,
        valorCentavos: Long,
        registrarNoExtrato: Boolean = true,
        dataPagamento: LocalDate? = null,
    ): ResultadoPagamentoFatura {
        if (valorCentavos <= 0L) {
            return ResultadoPagamentoFatura.ValorInvalido
        }
        return transacaoLocal.executar {
            executarPagamento(faturaPublicId, valorCentavos, registrarNoExtrato, dataPagamento)
        }
    }

    private suspend fun executarPagamento(
        faturaPublicId: String,
        valorCentavos: Long,
        registrarNoExtrato: Boolean,
        dataPagamento: LocalDate?,
    ): ResultadoPagamentoFatura {
        val fatura = faturaDao.buscar(faturaPublicId)?.takeIf { it.excluidoEm == null }
        val instrumento = fatura?.let { instrumentoDao.buscar(it.instrumentoPublicId)?.takeIf { inst -> inst.excluidoEm == null } }
        if (fatura == null || instrumento == null) {
            return ResultadoPagamentoFatura.NaoEncontrada
        }
        val agora = clock.instant()
        val dataEfetiva = dataPagamento ?: ZonedDateTime.ofInstant(agora, CalendarioDeFatura.ZONA_SAO_PAULO).toLocalDate()
        val lancamentoId = if (registrarNoExtrato) {
            registrarLancamentoPagamento(instrumento, valorCentavos, agora)
        } else {
            null
        }
        val atualizada = atualizarFatura(fatura, valorCentavos, dataEfetiva, lancamentoId, agora)
        faturaDao.upsert(atualizada)
        return ResultadoPagamentoFatura.Paga(
            fatura = atualizada.toModel(),
            pagamentoLancamentoPublicId = lancamentoId,
        )
    }

    private suspend fun registrarLancamentoPagamento(instrumento: InstrumentoEntity, valorCentavos: Long, agora: Instant): String {
        val conta = contaDao.buscar(instrumento.contaPublicId)
        val lancamentoId = UUID.randomUUID().toString()
        val descricao = "Pagamento fatura ${instrumento.apelido}"
        lancamentoDao.upsert(
            criarEntidadePagamento(
                lancamentoId = lancamentoId,
                contaPublicId = instrumento.contaPublicId,
                instituicao = conta?.instituicao,
                descricao = descricao,
                valorCentavos = valorCentavos,
                agora = agora,
            ),
        )
        return lancamentoId
    }

    private fun atualizarFatura(
        fatura: FaturaEntity,
        valorCentavos: Long,
        dataEfetiva: LocalDate,
        lancamentoId: String?,
        agora: Instant,
    ): FaturaEntity {
        val novoTotalPago = fatura.totalPagoCentavos + valorCentavos
        val novoStatus = if (novoTotalPago >= fatura.totalCentavos) StatusFatura.PAGA else fatura.status
        return fatura.copy(
            totalPagoCentavos = novoTotalPago,
            status = novoStatus,
            dataPagamento = dataEfetiva,
            pagamentoLancamentoPublicId = lancamentoId ?: fatura.pagamentoLancamentoPublicId,
            atualizadoEm = agora,
        )
    }

    private fun criarEntidadePagamento(
        lancamentoId: String,
        contaPublicId: String,
        instituicao: InstituicaoFinanceira?,
        descricao: String,
        valorCentavos: Long,
        agora: Instant,
    ): LancamentoEntity = LancamentoEntity(
        publicId = lancamentoId,
        instrumentoPublicId = null,
        categoriaPublicId = null,
        faturaPublicId = null,
        assinaturaPublicId = null,
        compraPaiPublicId = null,
        estornoDePublicId = null,
        transferenciaId = null,
        valorCentavos = valorCentavos,
        dataHora = agora,
        tipo = TipoLancamento.TRANSFERENCIA,
        tipoSemTransferencia = null,
        estabelecimento = descricao,
        estabelecimentoNormalizado = descricao.uppercase(),
        beneficio = null,
        saldoObservadoCentavos = null,
        contaPublicId = contaPublicId,
        status = StatusLancamento.CONFIRMADO,
        origem = OrigemLancamento.MANUAL,
        instituicaoOrigem = instituicao,
        confianca = 1.0,
        motivoPendencia = null,
        hashDuplicata = null,
        observacao = null,
        parcelaNumero = 1,
        totalParcelas = 1,
        valorTotalCompraCentavos = null,
        criadoEm = agora,
        atualizadoEm = agora,
        excluidoEm = null,
        textoBruto = null,
    )
}
