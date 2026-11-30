package com.pingo.core.data.recorrencia

import com.pingo.core.data.LancamentoRepository
import com.pingo.core.data.RecorrenciaRepository
import com.pingo.core.data.TransacaoLocal
import com.pingo.core.model.Lancamento
import com.pingo.core.model.OrigemLancamento
import com.pingo.core.model.StatusLancamento
import com.pingo.core.model.assinatura.NormalizadorDeAssinatura
import com.pingo.core.model.recorrencia.OcorrenciaRecorrencia
import com.pingo.core.model.recorrencia.StatusOcorrenciaRecorrencia
import java.time.Clock
import java.time.Instant
import java.util.UUID
import javax.inject.Inject

sealed interface ResultadoAcaoOcorrencia {
    data class Sucesso(val ocorrencia: OcorrenciaRecorrencia, val lancamento: Lancamento? = null) : ResultadoAcaoOcorrencia

    data object NaoEncontrada : ResultadoAcaoOcorrencia

    data object EstadoInvalido : ResultadoAcaoOcorrencia
}

class ConfirmarOcorrenciaRecorrenciaUseCase @Inject constructor(
    private val recorrenciaRepository: RecorrenciaRepository,
    private val lancamentoRepository: LancamentoRepository,
    private val transacaoLocal: TransacaoLocal,
    private val clock: Clock,
) {
    suspend operator fun invoke(
        ocorrenciaPublicId: String,
        valorCentavos: Long? = null,
        dataHora: Instant? = null,
    ): ResultadoAcaoOcorrencia = transacaoLocal.executar {
        val ocorrencia = recorrenciaRepository.buscarOcorrencia(ocorrenciaPublicId)?.takeIf { it.excluidoEm == null }
            ?: return@executar ResultadoAcaoOcorrencia.NaoEncontrada
        if (ocorrencia.status != StatusOcorrenciaRecorrencia.PENDENTE) {
            return@executar ResultadoAcaoOcorrencia.EstadoInvalido
        }
        val recorrencia = recorrenciaRepository.buscar(ocorrencia.recorrenciaPublicId)?.takeIf { it.excluidoEm == null }
            ?: return@executar ResultadoAcaoOcorrencia.NaoEncontrada
        val valorFinal = valorCentavos ?: ocorrencia.valorPrevistoCentavos
        if (valorFinal <= 0L) {
            return@executar ResultadoAcaoOcorrencia.EstadoInvalido
        }
        val agora = clock.instant()
        val lancamento = construirLancamentoConfirmacao(recorrencia, ocorrencia, valorFinal, dataHora, agora)
        lancamentoRepository.salvar(lancamento)
        val atualizada = ocorrencia.copy(
            status = StatusOcorrenciaRecorrencia.EFETIVADA,
            lancamentoPublicId = lancamento.publicId,
            atualizadoEm = agora,
        )
        recorrenciaRepository.salvarOcorrencia(atualizada)
        ResultadoAcaoOcorrencia.Sucesso(ocorrencia = atualizada, lancamento = lancamento)
    }

    private fun construirLancamentoConfirmacao(
        recorrencia: com.pingo.core.model.recorrencia.Recorrencia,
        ocorrencia: OcorrenciaRecorrencia,
        valorFinal: Long,
        dataHora: Instant?,
        agora: Instant,
    ): Lancamento {
        val dataBase = dataHora ?: ocorrencia.dataPrevista
            .atTime(HORA_CONFIRMACAO, 0)
            .atZone(MaterializarRecorrenciasUseCase.ZONA_SAO_PAULO)
            .toInstant()
        return Lancamento(
            publicId = UUID.randomUUID().toString(),
            contaPublicId = recorrencia.contaPublicId,
            instrumentoPublicId = recorrencia.instrumentoPublicId,
            categoriaPublicId = recorrencia.categoriaPublicId,
            valorCentavos = valorFinal,
            dataHora = maxOf(dataBase, recorrencia.criadoEm.plusSeconds(1)),
            tipo = recorrencia.tipo,
            estabelecimento = recorrencia.descricao,
            status = StatusLancamento.CONFIRMADO,
            origem = OrigemLancamento.MANUAL,
            confianca = 1.0,
            criadoEm = agora,
            atualizadoEm = agora,
            estabelecimentoNormalizado = NormalizadorDeAssinatura.normalizar(recorrencia.descricao)?.take(LIMITE_NORMALIZADO),
        )
    }

    private companion object {
        const val HORA_CONFIRMACAO = 9
        const val LIMITE_NORMALIZADO = 200
    }
}

class PularOcorrenciaRecorrenciaUseCase @Inject constructor(
    private val recorrenciaRepository: RecorrenciaRepository,
    private val transacaoLocal: TransacaoLocal,
    private val clock: Clock,
) {
    suspend operator fun invoke(ocorrenciaPublicId: String): ResultadoAcaoOcorrencia = transacaoLocal.executar {
        val ocorrencia = recorrenciaRepository.buscarOcorrencia(ocorrenciaPublicId)?.takeIf { it.excluidoEm == null }
            ?: return@executar ResultadoAcaoOcorrencia.NaoEncontrada
        if (ocorrencia.status != StatusOcorrenciaRecorrencia.PENDENTE) {
            return@executar ResultadoAcaoOcorrencia.EstadoInvalido
        }
        val agora = clock.instant()
        val atualizada = ocorrencia.copy(
            status = StatusOcorrenciaRecorrencia.PULADA,
            atualizadoEm = agora,
        )
        recorrenciaRepository.salvarOcorrencia(atualizada)
        ResultadoAcaoOcorrencia.Sucesso(ocorrencia = atualizada)
    }
}

class GerenciarRecorrenciaUseCase @Inject constructor(
    private val recorrenciaRepository: RecorrenciaRepository,
    private val materializarRecorrencias: MaterializarRecorrenciasUseCase,
    private val transacaoLocal: TransacaoLocal,
    private val clock: Clock,
) {
    suspend fun alternarAtiva(publicId: String, ativa: Boolean): Boolean {
        val alterou = transacaoLocal.executar {
            val atual = recorrenciaRepository.buscar(publicId)?.takeIf { it.excluidoEm == null }
                ?: return@executar false
            if (atual.ativa == ativa) {
                return@executar true
            }
            recorrenciaRepository.salvar(atual.copy(ativa = ativa, atualizadoEm = clock.instant()))
            true
        }
        if (alterou && ativa) {
            materializarRecorrencias()
        }
        return alterou
    }

    suspend fun excluir(publicId: String): Boolean = transacaoLocal.executar {
        val atual = recorrenciaRepository.buscar(publicId)?.takeIf { it.excluidoEm == null }
            ?: return@executar false
        recorrenciaRepository.excluir(atual.publicId, clock.instant())
        true
    }
}
