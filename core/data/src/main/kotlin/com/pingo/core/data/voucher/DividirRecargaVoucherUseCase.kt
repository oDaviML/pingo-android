package com.pingo.core.data.voucher

import com.pingo.core.data.TransacaoLocal
import com.pingo.core.data.mapper.toModel
import com.pingo.core.data.reconciliacao.ReconciliadorFinanceiro
import com.pingo.core.database.dao.CategoriaDao
import com.pingo.core.database.dao.InstrumentoDao
import com.pingo.core.database.dao.LancamentoDao
import com.pingo.core.database.entity.InstrumentoEntity
import com.pingo.core.database.entity.LancamentoEntity
import com.pingo.core.datastore.UserPreferencesDataSource
import com.pingo.core.model.InstituicaoFinanceira
import com.pingo.core.model.Lancamento
import com.pingo.core.model.OrigemLancamento
import com.pingo.core.model.StatusLancamento
import com.pingo.core.model.TipoCategoria
import com.pingo.core.model.TipoInstrumento
import com.pingo.core.model.TipoLancamento
import kotlinx.coroutines.flow.Flow
import java.time.Clock
import java.time.Instant
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

data class ParcelaRateioVoucher(val instrumentoPublicId: String, val valorCentavos: Long)

sealed interface ResultadoRateioVoucher {
    data class Aplicado(val lancamentos: List<Lancamento>) : ResultadoRateioVoucher

    data object SomaInvalida : ResultadoRateioVoucher

    data object InstrumentoInvalido : ResultadoRateioVoucher

    data object NaoEncontrado : ResultadoRateioVoucher
}

@Singleton
class DividirRecargaVoucherUseCase @Inject constructor(
    private val transacaoLocal: TransacaoLocal,
    private val lancamentoDao: LancamentoDao,
    private val instrumentoDao: InstrumentoDao,
    private val categoriaDao: CategoriaDao,
    private val reconciliador: ReconciliadorFinanceiro,
    private val preferences: UserPreferencesDataSource,
    private val clock: Clock,
) {
    fun observeRateioPadrao(): Flow<Map<String, Long>> = preferences.cajuRateioPadrao

    suspend operator fun invoke(
        totalCentavos: Long,
        parcelas: List<ParcelaRateioVoucher>,
        lancamentoOrigemPublicId: String? = null,
        salvarComoPadrao: Boolean = false,
    ): ResultadoRateioVoucher {
        val ativas = parcelas.filter { it.valorCentavos > 0L }
        if (!validarParcelas(totalCentavos, parcelas, ativas)) {
            return ResultadoRateioVoucher.SomaInvalida
        }
        val resultado = transacaoLocal.executar {
            executarRateio(ativas, lancamentoOrigemPublicId)
        }
        if (resultado is ResultadoRateioVoucher.Aplicado && salvarComoPadrao) {
            preferences.setCajuRateioPadrao(ativas.associate { it.instrumentoPublicId to it.valorCentavos })
        }
        return resultado
    }

    private fun validarParcelas(totalCentavos: Long, todas: List<ParcelaRateioVoucher>, ativas: List<ParcelaRateioVoucher>): Boolean {
        val idsUnicos = ativas.map { it.instrumentoPublicId }.distinct().size == ativas.size
        val semNegativos = todas.all { it.valorCentavos >= 0L }
        return totalCentavos > 0L &&
            ativas.isNotEmpty() &&
            semNegativos &&
            idsUnicos &&
            ativas.sumOf { it.valorCentavos } == totalCentavos
    }

    private suspend fun executarRateio(ativas: List<ParcelaRateioVoucher>, lancamentoOrigemPublicId: String?): ResultadoRateioVoucher {
        val instrumentos = carregarVouchers(ativas) ?: return ResultadoRateioVoucher.InstrumentoInvalido
        val origem = if (lancamentoOrigemPublicId != null) {
            lancamentoDao.buscar(lancamentoOrigemPublicId)?.takeIf { it.excluidoEm == null }
                ?: return ResultadoRateioVoucher.NaoEncontrado
        } else {
            null
        }
        val agora = clock.instant()
        val categoriaId = resolverCategoriaBeneficio()
        val pares = mutableListOf<Pair<Lancamento?, Lancamento>>()
        val resultados = mutableListOf<Lancamento>()
        ativas.forEachIndexed { index, parcela ->
            val instrumento = instrumentos.getValue(parcela.instrumentoPublicId)
            val anterior = if (index == 0) origem else null
            val entidade = construirEntidade(anterior, origem, instrumento, parcela.valorCentavos, categoriaId, agora)
            lancamentoDao.upsert(entidade)
            val modelo = entidade.toModel()
            pares += (anterior?.toModel() to modelo)
            resultados += modelo
        }
        reconciliador.aoAlterarLancamentos(pares)
        return ResultadoRateioVoucher.Aplicado(resultados)
    }

    private suspend fun carregarVouchers(ativas: List<ParcelaRateioVoucher>): Map<String, InstrumentoEntity>? {
        val mapa = linkedMapOf<String, InstrumentoEntity>()
        for (parcela in ativas) {
            val entidade = instrumentoDao.buscarAtivo(parcela.instrumentoPublicId)
                ?.takeIf { it.tipo == TipoInstrumento.VOUCHER }
                ?: return null
            mapa[parcela.instrumentoPublicId] = entidade
        }
        return mapa
    }

    private fun construirEntidade(
        anterior: LancamentoEntity?,
        origem: LancamentoEntity?,
        instrumento: InstrumentoEntity,
        valorCentavos: Long,
        categoriaId: String?,
        agora: Instant,
    ): LancamentoEntity {
        val descricao = origem?.estabelecimento?.takeIf { it.isNotBlank() } ?: "Recarga ${instrumento.apelido}"
        if (anterior != null) {
            return anterior.copy(
                contaPublicId = instrumento.contaPublicId,
                instrumentoPublicId = instrumento.publicId,
                beneficio = instrumento.beneficio ?: anterior.beneficio,
                categoriaPublicId = categoriaId ?: anterior.categoriaPublicId,
                valorCentavos = valorCentavos,
                saldoObservadoCentavos = null,
                status = StatusLancamento.CONFIRMADO,
                motivoPendencia = null,
                atualizadoEm = agora,
            )
        }
        return novaEntidadeRecarga(origem, instrumento, descricao, valorCentavos, categoriaId, agora)
    }

    private fun novaEntidadeRecarga(
        origem: LancamentoEntity?,
        instrumento: InstrumentoEntity,
        descricao: String,
        valorCentavos: Long,
        categoriaId: String?,
        agora: Instant,
    ): LancamentoEntity = LancamentoEntity(
        publicId = UUID.randomUUID().toString(),
        contaPublicId = instrumento.contaPublicId,
        instrumentoPublicId = instrumento.publicId,
        categoriaPublicId = categoriaId ?: origem?.categoriaPublicId,
        faturaPublicId = null,
        assinaturaPublicId = null,
        compraPaiPublicId = null,
        estornoDePublicId = null,
        transferenciaId = null,
        valorCentavos = valorCentavos,
        dataHora = origem?.dataHora ?: agora,
        tipo = TipoLancamento.RECEITA,
        tipoSemTransferencia = null,
        estabelecimento = descricao,
        estabelecimentoNormalizado = descricao.uppercase(),
        beneficio = instrumento.beneficio,
        saldoObservadoCentavos = null,
        status = StatusLancamento.CONFIRMADO,
        origem = origem?.origem ?: OrigemLancamento.MANUAL,
        instituicaoOrigem = origem?.instituicaoOrigem ?: InstituicaoFinanceira.CAJU,
        confianca = 1.0,
        motivoPendencia = null,
        hashDuplicata = null,
        observacao = origem?.observacao,
        parcelaNumero = 1,
        totalParcelas = 1,
        valorTotalCompraCentavos = null,
        criadoEm = agora,
        atualizadoEm = agora,
        excluidoEm = null,
        textoBruto = origem?.textoBruto,
    )

    private suspend fun resolverCategoriaBeneficio(): String? {
        val receitas = categoriaDao.listarAtivas().filter { it.tipo == TipoCategoria.RECEITA && !it.arquivada }
        return receitas.firstOrNull { it.nome.equals(NOME_CATEGORIA_BENEFICIO, ignoreCase = true) }?.publicId
    }

    private companion object {
        const val NOME_CATEGORIA_BENEFICIO = "Benefício"
    }
}
