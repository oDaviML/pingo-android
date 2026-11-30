package com.pingo.core.data.recorrencia

import com.pingo.core.data.LancamentoRepository
import com.pingo.core.data.RecorrenciaRepository
import com.pingo.core.model.Lancamento
import com.pingo.core.model.OrigemLancamento
import com.pingo.core.model.StatusLancamento
import com.pingo.core.model.TipoLancamento
import com.pingo.core.model.recorrencia.OcorrenciaRecorrencia
import com.pingo.core.model.recorrencia.Recorrencia
import com.pingo.core.model.recorrencia.StatusOcorrenciaRecorrencia
import java.time.Instant
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs

@Singleton
class ReconciliadorDeRecorrenciaCapturaImpl @Inject constructor(
    private val recorrenciaRepository: RecorrenciaRepository,
    private val lancamentoRepository: LancamentoRepository,
) : ReconciliadorDeRecorrenciaCaptura {
    override suspend fun reconciliarAposCaptura(lancamento: Lancamento, agora: Instant) {
        if (!elegivel(lancamento)) {
            return
        }
        val recorrenciasPorId = recorrenciaRepository.listarAtivas().associateBy { it.publicId }
        if (recorrenciasPorId.isEmpty()) {
            return
        }
        val dataLancamento = ZonedDateTime.ofInstant(lancamento.dataHora, MaterializarRecorrenciasUseCase.ZONA_SAO_PAULO).toLocalDate()
        val candidatas = recorrenciaRepository.listarOcorrenciasReconciliaveis().filter { ocorrencia ->
            val recorrencia = recorrenciasPorId[ocorrencia.recorrenciaPublicId] ?: return@filter false
            combina(lancamento, dataLancamento, recorrencia, ocorrencia)
        }
        if (candidatas.size != 1) {
            return
        }
        val ocorrencia = candidatas.single()
        val sinteticaAnterior = ocorrencia.lancamentoPublicId
        if (ocorrencia.status == StatusOcorrenciaRecorrencia.EFETIVADA &&
            sinteticaAnterior != null &&
            sinteticaAnterior != lancamento.publicId
        ) {
            lancamentoRepository.excluir(sinteticaAnterior, agora)
        }
        recorrenciaRepository.salvarOcorrencia(
            ocorrencia.copy(
                status = StatusOcorrenciaRecorrencia.CONCILIADA,
                lancamentoPublicId = lancamento.publicId,
                atualizadoEm = agora,
            ),
        )
    }

    private fun elegivel(lancamento: Lancamento): Boolean = lancamento.excluidoEm == null &&
        lancamento.origem == OrigemLancamento.NOTIFICACAO &&
        lancamento.status == StatusLancamento.CONFIRMADO &&
        (lancamento.tipo == TipoLancamento.DESPESA || lancamento.tipo == TipoLancamento.RECEITA) &&
        lancamento.contaPublicId != null &&
        lancamento.valorCentavos > 0L

    private fun combina(
        lancamento: Lancamento,
        dataLancamento: LocalDate,
        recorrencia: Recorrencia,
        ocorrencia: OcorrenciaRecorrencia,
    ): Boolean {
        val prevista = ocorrencia.valorPrevistoCentavos
        val contaMatch = recorrencia.ativa &&
            recorrencia.excluidoEm == null &&
            recorrencia.tipo == lancamento.tipo &&
            recorrencia.contaPublicId == lancamento.contaPublicId
        val instrumentoMatch = recorrencia.instrumentoPublicId == null ||
            recorrencia.instrumentoPublicId == lancamento.instrumentoPublicId
        val periodoMatch = abs(ChronoUnit.DAYS.between(ocorrencia.dataPrevista, dataLancamento)) <= TOLERANCIA_DIAS
        val valorMatch = prevista > 0L && abs(lancamento.valorCentavos - prevista) * CEM <= prevista * TOLERANCIA_PERCENTUAL
        return contaMatch && instrumentoMatch && periodoMatch && valorMatch
    }

    private companion object {
        const val TOLERANCIA_DIAS = 3L
        const val TOLERANCIA_PERCENTUAL = 10L
        const val CEM = 100L
    }
}
