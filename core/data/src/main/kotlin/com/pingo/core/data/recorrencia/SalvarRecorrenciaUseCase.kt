package com.pingo.core.data.recorrencia

import com.pingo.core.data.ContaRepository
import com.pingo.core.data.InstrumentoRepository
import com.pingo.core.data.RecorrenciaRepository
import com.pingo.core.data.TransacaoLocal
import com.pingo.core.model.TipoInstrumento
import com.pingo.core.model.TipoLancamento
import com.pingo.core.model.assinatura.NormalizadorDeAssinatura
import com.pingo.core.model.recorrencia.CalculadoraDeDataRecorrencia
import com.pingo.core.model.recorrencia.ModoRecorrencia
import com.pingo.core.model.recorrencia.Recorrencia
import com.pingo.core.model.recorrencia.RegraDiaRecorrencia
import java.time.Clock
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject

enum class CampoDeRecorrencia {
    DESCRICAO,
    TIPO,
    VALOR,
    CONTA,
    INSTRUMENTO,
    REGRA_DIA,
    DATA_FIM,
}

data class RecorrenciaFormularioDados(
    val publicId: String? = null,
    val descricao: String,
    val tipo: TipoLancamento,
    val valorPrevistoCentavos: Long,
    val contaPublicId: String?,
    val instrumentoPublicId: String? = null,
    val categoriaPublicId: String? = null,
    val regraDia: RegraDiaRecorrencia,
    val diaReferencia: Int? = null,
    val modo: ModoRecorrencia,
    val ativa: Boolean = true,
    val dataInicio: LocalDate,
    val dataFim: LocalDate? = null,
)

sealed interface ResultadoSalvarRecorrencia {
    data class Salvo(val recorrencia: Recorrencia) : ResultadoSalvarRecorrencia

    data class Invalido(val campos: Set<CampoDeRecorrencia>) : ResultadoSalvarRecorrencia
}

class SalvarRecorrenciaUseCase @Inject constructor(
    private val recorrenciaRepository: RecorrenciaRepository,
    private val contaRepository: ContaRepository,
    private val instrumentoRepository: InstrumentoRepository,
    private val materializarRecorrencias: MaterializarRecorrenciasUseCase,
    private val transacaoLocal: TransacaoLocal,
    private val clock: Clock,
) {
    suspend operator fun invoke(dados: RecorrenciaFormularioDados): ResultadoSalvarRecorrencia {
        val existente = dados.publicId?.let { recorrenciaRepository.buscar(it) }?.takeIf { it.excluidoEm == null }
        val invalidos = validar(dados, existente)
        if (invalidos.isNotEmpty()) {
            return ResultadoSalvarRecorrencia.Invalido(invalidos)
        }
        val agora = clock.instant()
        val descricaoTrim = dados.descricao.trim()
        val normalizada = NormalizadorDeAssinatura.normalizar(descricaoTrim)
            ?: descricaoTrim.uppercase().take(LIMITE_NORMALIZADO)
        val diaNormalizado = if (dados.regraDia == RegraDiaRecorrencia.ULTIMO_DIA_UTIL) null else dados.diaReferencia
        val entidade = Recorrencia(
            publicId = existente?.publicId ?: UUID.randomUUID().toString(),
            descricao = descricaoTrim,
            descricaoNormalizada = normalizada.take(LIMITE_NORMALIZADO),
            tipo = dados.tipo,
            valorPrevistoCentavos = dados.valorPrevistoCentavos,
            contaPublicId = requireNotNull(dados.contaPublicId),
            instrumentoPublicId = dados.instrumentoPublicId,
            categoriaPublicId = dados.categoriaPublicId,
            regraDia = dados.regraDia,
            diaReferencia = diaNormalizado,
            modo = dados.modo,
            ativa = dados.ativa,
            dataInicio = dados.dataInicio,
            dataFim = dados.dataFim,
            criadoEm = existente?.criadoEm ?: agora,
            atualizadoEm = agora,
            excluidoEm = null,
        )
        transacaoLocal.executar {
            recorrenciaRepository.salvar(entidade)
        }
        materializarRecorrencias()
        return ResultadoSalvarRecorrencia.Salvo(entidade)
    }

    private suspend fun validar(dados: RecorrenciaFormularioDados, existente: Recorrencia?): Set<CampoDeRecorrencia> = buildSet {
        validarCamposBasicos(dados)
        validarContaEInstrumento(dados, existente)
        validarRegraEPeriodo(dados)
    }

    private fun MutableSet<CampoDeRecorrencia>.validarCamposBasicos(dados: RecorrenciaFormularioDados) {
        if (dados.descricao.trim().isEmpty()) {
            add(CampoDeRecorrencia.DESCRICAO)
        }
        if (dados.tipo != TipoLancamento.DESPESA && dados.tipo != TipoLancamento.RECEITA) {
            add(CampoDeRecorrencia.TIPO)
        }
        if (dados.valorPrevistoCentavos <= 0L) {
            add(CampoDeRecorrencia.VALOR)
        }
    }

    private suspend fun MutableSet<CampoDeRecorrencia>.validarContaEInstrumento(
        dados: RecorrenciaFormularioDados,
        existente: Recorrencia?,
    ) {
        val contaId = dados.contaPublicId
        val conta = contaId?.let { contaRepository.buscarAtiva(it) }
            ?: contaId?.takeIf { it == existente?.contaPublicId }?.let { contaRepository.buscar(it) }
        if (conta == null || conta.excluidoEm != null) {
            add(CampoDeRecorrencia.CONTA)
        }
        val instId = dados.instrumentoPublicId ?: return
        val inst = instrumentoRepository.buscarAtivo(instId)
            ?: instId.takeIf { it == existente?.instrumentoPublicId }?.let { instrumentoRepository.buscar(it) }
        val valido = inst != null &&
            inst.excluidoEm == null &&
            inst.contaPublicId == contaId &&
            (dados.tipo != TipoLancamento.RECEITA || inst.tipo == TipoInstrumento.VOUCHER)
        if (!valido) {
            add(CampoDeRecorrencia.INSTRUMENTO)
        }
    }

    private fun MutableSet<CampoDeRecorrencia>.validarRegraEPeriodo(dados: RecorrenciaFormularioDados) {
        val diaValido = when (dados.regraDia) {
            RegraDiaRecorrencia.DIA_FIXO -> dados.diaReferencia in DIA_FIXO_MIN..DIA_FIXO_MAX
            RegraDiaRecorrencia.DIA_UTIL ->
                dados.diaReferencia in CalculadoraDeDataRecorrencia.MIN_DIA_UTIL..CalculadoraDeDataRecorrencia.MAX_DIA_UTIL
            RegraDiaRecorrencia.ULTIMO_DIA_UTIL -> true
        }
        if (!diaValido) {
            add(CampoDeRecorrencia.REGRA_DIA)
        }
        if (dados.dataFim != null && dados.dataFim.isBefore(dados.dataInicio)) {
            add(CampoDeRecorrencia.DATA_FIM)
        }
    }

    private companion object {
        const val DIA_FIXO_MIN = 1
        const val DIA_FIXO_MAX = 31
        const val LIMITE_NORMALIZADO = 200
    }
}
