package com.pingo.core.data.recorrencia

import com.pingo.core.data.TransacaoLocal
import com.pingo.core.data.mapper.toEntity
import com.pingo.core.data.mapper.toModel
import com.pingo.core.data.reconciliacao.ReconciliadorFinanceiro
import com.pingo.core.database.dao.LancamentoDao
import com.pingo.core.database.dao.OcorrenciaRecorrenciaDao
import com.pingo.core.database.dao.RecorrenciaDao
import com.pingo.core.database.entity.LancamentoEntity
import com.pingo.core.database.entity.OcorrenciaRecorrenciaEntity
import com.pingo.core.model.OrigemLancamento
import com.pingo.core.model.StatusLancamento
import com.pingo.core.model.assinatura.NormalizadorDeAssinatura
import com.pingo.core.model.recorrencia.CalculadoraDeDataRecorrencia
import com.pingo.core.model.recorrencia.ModoRecorrencia
import com.pingo.core.model.recorrencia.Recorrencia
import com.pingo.core.model.recorrencia.StatusOcorrenciaRecorrencia
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MaterializarRecorrenciasUseCase @Inject constructor(
    private val transacaoLocal: TransacaoLocal,
    private val recorrenciaDao: RecorrenciaDao,
    private val ocorrenciaDao: OcorrenciaRecorrenciaDao,
    private val lancamentoDao: LancamentoDao,
    private val reconciliadorFinanceiro: ReconciliadorFinanceiro,
    private val clock: Clock,
) {
    constructor(
        transacaoLocal: TransacaoLocal,
        recorrenciaDao: RecorrenciaDao,
        ocorrenciaDao: OcorrenciaRecorrenciaDao,
        lancamentoDao: LancamentoDao,
        clock: Clock,
    ) : this(
        transacaoLocal = transacaoLocal,
        recorrenciaDao = recorrenciaDao,
        ocorrenciaDao = ocorrenciaDao,
        lancamentoDao = lancamentoDao,
        reconciliadorFinanceiro = ReconciliadorFinanceiro.NoOp,
        clock = clock,
    )

    private val mutex = Mutex()

    suspend operator fun invoke(): Int = mutex.withLock {
        transacaoLocal.executar {
            val agora = clock.instant()
            val hoje = ZonedDateTime.ofInstant(agora, ZONA_SAO_PAULO).toLocalDate()
            val recorrencias = recorrenciaDao.listarAtivas().map { it.toModel() }
            if (recorrencias.isEmpty()) {
                return@executar 0
            }
            var total = 0
            for (recorrencia in recorrencias) {
                total += materializarDaRecorrencia(recorrencia, hoje, agora)
            }
            total
        }
    }

    private suspend fun materializarDaRecorrencia(recorrencia: Recorrencia, hoje: LocalDate, agora: Instant): Int {
        val limiteLembrete = hoje.plusDays(DIAS_ANTECEDENCIA_LEMBRETE)
        val dataLimiteModo = if (recorrencia.modo == ModoRecorrencia.LEMBRETE) limiteLembrete else hoje
        val dataTeto = recorrencia.dataFim?.let { minOf(it, dataLimiteModo) } ?: dataLimiteModo
        if (dataTeto.isBefore(recorrencia.dataInicio)) {
            return 0
        }
        val mesJanela = YearMonth.from(hoje).minusMonths(1).atDay(1)
        val inicioEfetivo = maxOf(recorrencia.dataInicio, mesJanela)
        var mesAtual = YearMonth.from(inicioEfetivo)
        val mesFim = YearMonth.from(dataTeto)
        var contagem = 0
        while (!mesAtual.isAfter(mesFim)) {
            val dataPrevista = CalculadoraDeDataRecorrencia.dataNoMes(
                mes = mesAtual,
                regra = recorrencia.regraDia,
                diaReferencia = recorrencia.diaReferencia,
            )
            val dentroVigencia = !dataPrevista.isBefore(recorrencia.dataInicio) &&
                (recorrencia.dataFim == null || !dataPrevista.isAfter(recorrencia.dataFim))
            if (dentroVigencia) {
                contagem += processarCompetencia(recorrencia, mesAtual.atDay(1), dataPrevista, hoje, limiteLembrete, agora)
            }
            mesAtual = mesAtual.plusMonths(1)
        }
        return contagem
    }

    @Suppress("LongParameterList")
    private suspend fun processarCompetencia(
        recorrencia: Recorrencia,
        competenciaMes: LocalDate,
        dataPrevista: LocalDate,
        hoje: LocalDate,
        limiteLembrete: LocalDate,
        agora: Instant,
    ): Int {
        val existente = ocorrenciaDao.buscarPorCompetencia(recorrencia.publicId, competenciaMes)
        return when (recorrencia.modo) {
            ModoRecorrencia.AUTOMATICA -> processarAutomatica(recorrencia, competenciaMes, dataPrevista, hoje, existente, agora)
            ModoRecorrencia.LEMBRETE -> processarLembrete(recorrencia, competenciaMes, dataPrevista, limiteLembrete, existente, agora)
        }
    }

    @Suppress("LongParameterList")
    private suspend fun processarAutomatica(
        recorrencia: Recorrencia,
        competenciaMes: LocalDate,
        dataPrevista: LocalDate,
        hoje: LocalDate,
        existente: OcorrenciaRecorrenciaEntity?,
        agora: Instant,
    ): Int {
        if (dataPrevista.isAfter(hoje)) {
            return 0
        }
        return when {
            existente == null -> {
                val lancamento = criarLancamento(recorrencia, dataPrevista, agora)
                ocorrenciaDao.upsert(
                    OcorrenciaRecorrenciaEntity(
                        publicId = UUID.randomUUID().toString(),
                        recorrenciaPublicId = recorrencia.publicId,
                        competenciaMes = competenciaMes,
                        dataPrevista = dataPrevista,
                        valorPrevistoCentavos = recorrencia.valorPrevistoCentavos,
                        status = StatusOcorrenciaRecorrencia.EFETIVADA,
                        lancamentoPublicId = lancamento.publicId,
                        criadoEm = agora,
                        atualizadoEm = agora,
                        excluidoEm = null,
                    ),
                )
                1
            }
            existente.status == StatusOcorrenciaRecorrencia.PENDENTE && existente.lancamentoPublicId == null -> {
                val lancamento = criarLancamento(recorrencia, existente.dataPrevista, agora)
                ocorrenciaDao.upsert(
                    existente.copy(
                        status = StatusOcorrenciaRecorrencia.EFETIVADA,
                        lancamentoPublicId = lancamento.publicId,
                        atualizadoEm = agora,
                    ),
                )
                1
            }
            else -> 0
        }
    }

    @Suppress("LongParameterList")
    private suspend fun processarLembrete(
        recorrencia: Recorrencia,
        competenciaMes: LocalDate,
        dataPrevista: LocalDate,
        limiteLembrete: LocalDate,
        existente: OcorrenciaRecorrenciaEntity?,
        agora: Instant,
    ): Int {
        if (dataPrevista.isAfter(limiteLembrete) || existente != null) {
            return 0
        }
        ocorrenciaDao.upsert(
            OcorrenciaRecorrenciaEntity(
                publicId = UUID.randomUUID().toString(),
                recorrenciaPublicId = recorrencia.publicId,
                competenciaMes = competenciaMes,
                dataPrevista = dataPrevista,
                valorPrevistoCentavos = recorrencia.valorPrevistoCentavos,
                status = StatusOcorrenciaRecorrencia.PENDENTE,
                lancamentoPublicId = null,
                criadoEm = agora,
                atualizadoEm = agora,
                excluidoEm = null,
            ),
        )
        return 1
    }

    private suspend fun criarLancamento(recorrencia: Recorrencia, dataPrevista: LocalDate, agora: Instant): LancamentoEntity {
        val dataBase = dataPrevista.atTime(HORA_PADRAO_LANCAMENTO, 0).atZone(ZONA_SAO_PAULO).toInstant()
        val dataHora = maxOf(dataBase, recorrencia.criadoEm.plusSeconds(1))
        val entidade = com.pingo.core.model.Lancamento(
            publicId = UUID.randomUUID().toString(),
            contaPublicId = recorrencia.contaPublicId,
            instrumentoPublicId = recorrencia.instrumentoPublicId,
            categoriaPublicId = recorrencia.categoriaPublicId,
            valorCentavos = recorrencia.valorPrevistoCentavos,
            dataHora = dataHora,
            tipo = recorrencia.tipo,
            estabelecimento = recorrencia.descricao,
            status = StatusLancamento.CONFIRMADO,
            origem = OrigemLancamento.MANUAL,
            confianca = 1.0,
            criadoEm = agora,
            atualizadoEm = agora,
            estabelecimentoNormalizado = NormalizadorDeAssinatura.normalizar(recorrencia.descricao)?.take(LIMITE_NORMALIZADO),
        ).toEntity()
        lancamentoDao.upsert(entidade)
        reconciliadorFinanceiro.aoAlterarLancamentos(listOf(null to entidade.toModel()))
        return lancamentoDao.buscar(entidade.publicId) ?: entidade
    }

    companion object {
        val ZONA_SAO_PAULO: ZoneId = ZoneId.of("America/Sao_Paulo")
        const val DIAS_ANTECEDENCIA_LEMBRETE = 7L
        private const val HORA_PADRAO_LANCAMENTO = 9
        private const val LIMITE_NORMALIZADO = 200
    }
}
