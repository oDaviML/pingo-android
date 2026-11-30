package com.pingo.core.data.recorrencia

import com.pingo.core.data.CadastroSalvo
import com.pingo.core.data.ContaRepository
import com.pingo.core.data.InstrumentoRepository
import com.pingo.core.data.LancamentoRepository
import com.pingo.core.data.RecorrenciaRepository
import com.pingo.core.data.TransacaoLocal
import com.pingo.core.data.captura.FakeContas
import com.pingo.core.data.captura.FakeInstrumentos
import com.pingo.core.data.mapper.toEntity
import com.pingo.core.data.mapper.toModel
import com.pingo.core.database.dao.LancamentoDao
import com.pingo.core.database.dao.OcorrenciaRecorrenciaDao
import com.pingo.core.database.dao.RecorrenciaDao
import com.pingo.core.database.entity.LancamentoEntity
import com.pingo.core.database.entity.OcorrenciaRecorrenciaEntity
import com.pingo.core.database.entity.RecorrenciaEntity
import com.pingo.core.model.Conta
import com.pingo.core.model.ContaEditada
import com.pingo.core.model.InstituicaoFinanceira
import com.pingo.core.model.Instrumento
import com.pingo.core.model.Lancamento
import com.pingo.core.model.NovaConta
import com.pingo.core.model.OrigemLancamento
import com.pingo.core.model.TipoLancamento
import com.pingo.core.model.recorrencia.OcorrenciaRecorrencia
import com.pingo.core.model.recorrencia.Recorrencia
import com.pingo.core.model.recorrencia.StatusOcorrenciaRecorrencia
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.LocalDate

internal class RecorrenciaDaoEmMemoria : RecorrenciaDao {
    private val itens = linkedMapOf<String, RecorrenciaEntity>()
    private val fluxo = MutableStateFlow<List<RecorrenciaEntity>>(emptyList())

    override fun observeNaoExcluidas(): Flow<List<RecorrenciaEntity>> = fluxo.map { lista -> lista.filter { it.excluidoEm == null } }

    override fun observePorPublicId(publicId: String): Flow<RecorrenciaEntity?> =
        fluxo.map { lista -> lista.firstOrNull { it.publicId == publicId && it.excluidoEm == null } }

    override suspend fun listarAtivas(): List<RecorrenciaEntity> = itens.values.filter { it.excluidoEm == null && it.ativa }

    override suspend fun listarNaoExcluidas(): List<RecorrenciaEntity> = itens.values.filter { it.excluidoEm == null }

    override suspend fun buscar(publicId: String): RecorrenciaEntity? = itens[publicId]

    override suspend fun atualizadasDesde(desde: Instant): List<RecorrenciaEntity> =
        itens.values.filter { !it.atualizadoEm.isBefore(desde) }

    override suspend fun upsert(recorrencia: RecorrenciaEntity) {
        itens[recorrencia.publicId] = recorrencia
        fluxo.value = itens.values.toList()
    }

    override suspend fun upsertAll(recorrencias: List<RecorrenciaEntity>) {
        recorrencias.forEach { itens[it.publicId] = it }
        fluxo.value = itens.values.toList()
    }

    override suspend fun marcarExcluida(publicId: String, quando: Instant) {
        itens[publicId]?.let { atual ->
            itens[publicId] = atual.copy(excluidoEm = quando, atualizadoEm = quando)
            fluxo.value = itens.values.toList()
        }
    }
}

internal class OcorrenciaRecorrenciaDaoEmMemoria : OcorrenciaRecorrenciaDao {
    private val itens = linkedMapOf<String, OcorrenciaRecorrenciaEntity>()
    private val fluxo = MutableStateFlow<List<OcorrenciaRecorrenciaEntity>>(emptyList())

    override fun observeNaoExcluidas(): Flow<List<OcorrenciaRecorrenciaEntity>> =
        fluxo.map { lista -> lista.filter { it.excluidoEm == null } }

    override fun observePorRecorrencia(recorrenciaPublicId: String): Flow<List<OcorrenciaRecorrenciaEntity>> = fluxo.map { lista ->
        lista.filter { it.recorrenciaPublicId == recorrenciaPublicId && it.excluidoEm == null }
    }

    override suspend fun listarPorRecorrencia(recorrenciaPublicId: String): List<OcorrenciaRecorrenciaEntity> =
        itens.values.filter { it.recorrenciaPublicId == recorrenciaPublicId && it.excluidoEm == null }

    override suspend fun listarPendentesAtivas(): List<OcorrenciaRecorrenciaEntity> =
        itens.values.filter { it.excluidoEm == null && it.status == StatusOcorrenciaRecorrencia.PENDENTE }

    override suspend fun listarReconciliaveis(): List<OcorrenciaRecorrenciaEntity> = itens.values.filter {
        it.excluidoEm == null &&
            (it.status == StatusOcorrenciaRecorrencia.PENDENTE || it.status == StatusOcorrenciaRecorrencia.EFETIVADA)
    }

    override suspend fun buscarPorCompetencia(recorrenciaPublicId: String, competenciaMes: LocalDate): OcorrenciaRecorrenciaEntity? =
        itens.values.firstOrNull {
            it.recorrenciaPublicId == recorrenciaPublicId &&
                it.competenciaMes == competenciaMes &&
                it.excluidoEm == null
        }

    override suspend fun buscarPorLancamento(lancamentoPublicId: String): List<OcorrenciaRecorrenciaEntity> =
        itens.values.filter { it.lancamentoPublicId == lancamentoPublicId && it.excluidoEm == null }

    override suspend fun buscar(publicId: String): OcorrenciaRecorrenciaEntity? = itens[publicId]

    override suspend fun atualizadasDesde(desde: Instant): List<OcorrenciaRecorrenciaEntity> =
        itens.values.filter { !it.atualizadoEm.isBefore(desde) }

    override suspend fun upsert(ocorrencia: OcorrenciaRecorrenciaEntity) {
        itens[ocorrencia.publicId] = ocorrencia
        fluxo.value = itens.values.toList()
    }

    override suspend fun upsertAll(ocorrencias: List<OcorrenciaRecorrenciaEntity>) {
        ocorrencias.forEach { itens[it.publicId] = it }
        fluxo.value = itens.values.toList()
    }

    override suspend fun repointarLancamento(de: String, para: String) {
        itens.replaceAll { _, entidade ->
            if (entidade.lancamentoPublicId == de) entidade.copy(lancamentoPublicId = para) else entidade
        }
        fluxo.value = itens.values.toList()
    }

    override suspend fun marcarExcluida(publicId: String, quando: Instant) {
        itens[publicId]?.let { atual ->
            itens[publicId] = atual.copy(excluidoEm = quando, atualizadoEm = quando)
            fluxo.value = itens.values.toList()
        }
    }
}

@Suppress("TooManyFunctions")
internal class LancamentoDaoEmMemoria : LancamentoDao() {
    val itens = linkedMapOf<String, LancamentoEntity>()
    private val fluxo = MutableStateFlow<List<LancamentoEntity>>(emptyList())

    override fun observeAtivos(): Flow<List<LancamentoEntity>> =
        fluxo.map { lista -> lista.filter { it.excluidoEm == null }.sortedByDescending { it.dataHora } }

    override fun observePorPeriodo(inicio: Instant, fim: Instant): Flow<List<LancamentoEntity>> =
        observeAtivos().map { lista -> lista.filter { !it.dataHora.isBefore(inicio) && !it.dataHora.isAfter(fim) } }

    override fun observeElegiveisParaRelatorioNoPeriodo(inicioInclusivo: Instant, fimExclusivo: Instant): Flow<List<LancamentoEntity>> =
        observeAtivos()

    override suspend fun listarElegiveisParaRelatorioNoPeriodo(inicioInclusivo: Instant, fimExclusivo: Instant): List<LancamentoEntity> =
        emptyList()

    override fun observeElegiveisParaDeteccao(): Flow<List<LancamentoEntity>> = observeAtivos()

    override suspend fun listarElegiveisParaDeteccao(): List<LancamentoEntity> = emptyList()

    override suspend fun listarParcelasDaCompra(raizPublicId: String): List<LancamentoEntity> =
        itens.values.filter { (it.publicId == raizPublicId || it.compraPaiPublicId == raizPublicId) && it.excluidoEm == null }

    override suspend fun listarPorFatura(faturaPublicId: String): List<LancamentoEntity> = emptyList()

    override suspend fun listarPorInstrumento(instrumentoPublicId: String): List<LancamentoEntity> =
        itens.values.filter { it.instrumentoPublicId == instrumentoPublicId && it.excluidoEm == null }

    override fun observePorAssinatura(assinaturaPublicId: String): Flow<List<LancamentoEntity>> = observeAtivos()

    override suspend fun listarPorAssinatura(assinaturaPublicId: String): List<LancamentoEntity> = emptyList()

    override suspend fun buscar(publicId: String): LancamentoEntity? = itens[publicId]

    override suspend fun buscarPorHash(hash: String): LancamentoEntity? =
        itens.values.firstOrNull { it.hashDuplicata == hash && it.excluidoEm == null }

    override suspend fun ultimoInstrumentoUsado(instrumentos: List<String>): String? =
        itens.values.filter { it.excluidoEm == null && it.instrumentoPublicId in instrumentos }
            .maxByOrNull { it.dataHora }?.instrumentoPublicId

    override suspend fun ultimaContaUsada(contas: List<String>): String? =
        itens.values.filter { it.excluidoEm == null && it.contaPublicId in contas }
            .maxByOrNull { it.dataHora }?.contaPublicId

    override suspend fun capturadosSemelhantes(
        instrumentoPublicId: String,
        valorCentavos: Long,
        inicio: Instant,
        fim: Instant,
        origem: OrigemLancamento,
    ): List<LancamentoEntity> = emptyList()

    override suspend fun capturadosSemelhantesNaConta(
        contaPublicId: String,
        valorCentavos: Long,
        inicio: Instant,
        fim: Instant,
        origem: OrigemLancamento,
    ): List<LancamentoEntity> = emptyList()

    override suspend fun candidatosDeTransferencia(
        tipo: TipoLancamento,
        valorCentavos: Long,
        inicio: Instant,
        fim: Instant,
        contaPublicId: String,
        origem: OrigemLancamento,
    ): List<LancamentoEntity> = emptyList()

    override suspend fun atualizadosDesde(desde: Instant): List<LancamentoEntity> = itens.values.filter { !it.atualizadoEm.isBefore(desde) }

    override suspend fun upsert(lancamento: LancamentoEntity) {
        itens[lancamento.publicId] = lancamento
        fluxo.value = itens.values.toList()
    }

    override suspend fun upsertAll(lancamentos: List<LancamentoEntity>) {
        lancamentos.forEach { itens[it.publicId] = it }
        fluxo.value = itens.values.toList()
    }

    override suspend fun marcarExcluido(publicId: String, quando: Instant) {
        itens[publicId]?.let { atual ->
            itens[publicId] = atual.copy(excluidoEm = quando, atualizadoEm = quando)
            fluxo.value = itens.values.toList()
        }
    }

    override suspend fun marcarExcluidos(publicIds: List<String>, quando: Instant) {
        publicIds.forEach { marcarExcluido(it, quando) }
    }

    override suspend fun definirTextoBruto(publicId: String, textoBruto: String) = Unit

    override suspend fun repointarCompraPai(de: String, para: String) = Unit

    override suspend fun repointarEstorno(de: String, para: String) = Unit

    override suspend fun apagar(publicId: String) {
        itens.remove(publicId)
        fluxo.value = itens.values.toList()
    }
}

internal class ContaRepoEmMemoria : ContaRepository {
    private val contas = linkedMapOf<String, Conta>()
    private val fluxo = MutableStateFlow<List<Conta>>(emptyList())

    override fun observeContas(): Flow<List<Conta>> = fluxo.map { lista -> lista.filter { it.excluidoEm == null } }

    override suspend fun buscar(publicId: String): Conta? = contas[publicId]

    override suspend fun criarComInstrumentos(contas: List<NovaConta>, agora: Instant, publicIds: List<String>): List<CadastroSalvo> =
        emptyList()

    override suspend fun salvarCadastro(edicao: ContaEditada, agora: Instant): CadastroSalvo = throw UnsupportedOperationException()

    override suspend fun salvar(conta: Conta) {
        contas[conta.publicId] = conta
        fluxo.value = contas.values.toList()
    }

    override suspend fun salvarTodas(contas: List<Conta>) {
        contas.forEach { this.contas[it.publicId] = it }
        fluxo.value = this.contas.values.toList()
    }

    override suspend fun excluir(publicId: String, quando: Instant) {
        contas[publicId]?.let { salvar(it.copy(excluidoEm = quando, atualizadoEm = quando)) }
    }

    override suspend fun arquivar(publicId: String, quando: Instant) {
        contas[publicId]?.let { salvar(it.copy(arquivada = true, atualizadoEm = quando)) }
    }

    override suspend fun reativar(publicId: String, quando: Instant) {
        contas[publicId]?.let { salvar(it.copy(arquivada = false, atualizadoEm = quando)) }
    }
}

internal class InstrumentoRepoEmMemoria(private val contas: ContaRepoEmMemoria) : InstrumentoRepository {
    private val itens = linkedMapOf<String, Instrumento>()
    private val fluxo = MutableStateFlow<List<Instrumento>>(emptyList())

    override fun observeInstrumentos(): Flow<List<Instrumento>> = fluxo.map { lista -> lista.filter { it.excluidoEm == null } }

    override fun observeInstrumentosAtivos(): Flow<List<Instrumento>> = fluxo.map { lista ->
        lista.filter { inst ->
            inst.excluidoEm == null && !inst.arquivado && contas.observeAtivaCheck(inst.contaPublicId)
        }
    }

    override fun observePorConta(contaPublicId: String): Flow<List<Instrumento>> =
        fluxo.map { lista -> lista.filter { it.contaPublicId == contaPublicId && it.excluidoEm == null } }

    override suspend fun buscar(publicId: String): Instrumento? = itens[publicId]

    override suspend fun buscarAtivo(publicId: String): Instrumento? =
        itens[publicId]?.takeIf { it.excluidoEm == null && !it.arquivado && contas.observeAtivaCheck(it.contaPublicId) }

    override suspend fun ativosDaInstituicao(instituicao: InstituicaoFinanceira): List<Instrumento> = itens.values.filter { inst ->
        inst.excluidoEm == null && !inst.arquivado && contas.buscarSync(inst.contaPublicId)?.let {
            it.instituicao == instituicao && !it.arquivada && it.excluidoEm == null
        } == true
    }

    override suspend fun salvar(instrumento: Instrumento) {
        itens[instrumento.publicId] = instrumento
        fluxo.value = itens.values.toList()
    }

    override suspend fun salvarTodos(instrumentos: List<Instrumento>) {
        instrumentos.forEach { itens[it.publicId] = it }
        fluxo.value = itens.values.toList()
    }

    override suspend fun excluir(publicId: String, quando: Instant) {
        itens[publicId]?.let { salvar(it.copy(excluidoEm = quando, atualizadoEm = quando)) }
    }

    override suspend fun arquivar(publicId: String, quando: Instant) {
        itens[publicId]?.let { salvar(it.copy(arquivado = true, atualizadoEm = quando)) }
    }

    override suspend fun reativar(publicId: String, quando: Instant) {
        itens[publicId]?.let { salvar(it.copy(arquivado = false, atualizadoEm = quando)) }
    }
}

private fun ContaRepoEmMemoria.buscarSync(id: String): Conta? = kotlinx.coroutines.runBlocking { buscar(id) }

private fun ContaRepoEmMemoria.observeAtivaCheck(id: String): Boolean =
    buscarSync(id)?.let { it.excluidoEm == null && !it.arquivada } == true

internal class LancamentoRepoEmMemoria(private val dao: LancamentoDaoEmMemoria) : LancamentoRepository {
    override fun observeLancamentos(): Flow<List<Lancamento>> = dao.observeAtivos().map { lista -> lista.map { it.toModel() } }

    override fun observePorPeriodo(inicio: Instant, fim: Instant): Flow<List<Lancamento>> =
        dao.observePorPeriodo(inicio, fim).map { lista -> lista.map { it.toModel() } }

    override suspend fun buscar(publicId: String): Lancamento? = dao.buscar(publicId)?.toModel()

    override suspend fun buscarPorHash(hash: String): Lancamento? = dao.buscarPorHash(hash)?.toModel()

    override suspend fun ultimoInstrumentoUsado(instrumentos: List<String>): String? = dao.ultimoInstrumentoUsado(instrumentos)

    override suspend fun ultimaContaUsada(contas: List<String>): String? = dao.ultimaContaUsada(contas)

    override suspend fun capturadosSemelhantes(
        instrumentoPublicId: String,
        valorCentavos: Long,
        inicio: Instant,
        fim: Instant,
    ): List<Lancamento> = dao.itens.values
        .filter {
            it.excluidoEm == null &&
                it.origem == OrigemLancamento.NOTIFICACAO &&
                it.instrumentoPublicId == instrumentoPublicId &&
                it.valorCentavos == valorCentavos &&
                !it.dataHora.isBefore(inicio) &&
                !it.dataHora.isAfter(fim)
        }
        .map { it.toModel() }

    override suspend fun capturadosSemelhantesNaConta(
        contaPublicId: String,
        valorCentavos: Long,
        inicio: Instant,
        fim: Instant,
    ): List<Lancamento> = dao.itens.values
        .filter {
            it.excluidoEm == null &&
                it.origem == OrigemLancamento.NOTIFICACAO &&
                it.contaPublicId == contaPublicId &&
                it.valorCentavos == valorCentavos &&
                !it.dataHora.isBefore(inicio) &&
                !it.dataHora.isAfter(fim)
        }
        .map { it.toModel() }

    override suspend fun candidatosDeTransferencia(
        tipo: TipoLancamento,
        valorCentavos: Long,
        inicio: Instant,
        fim: Instant,
        contaPublicId: String,
        origem: OrigemLancamento,
    ): List<Lancamento> = dao.itens.values
        .filter {
            it.excluidoEm == null &&
                it.transferenciaId == null &&
                it.origem == origem &&
                it.tipo == tipo &&
                it.valorCentavos == valorCentavos &&
                !it.dataHora.isBefore(inicio) &&
                !it.dataHora.isAfter(fim) &&
                it.contaPublicId != contaPublicId
        }
        .map { it.toModel() }

    override suspend fun salvar(lancamento: Lancamento) {
        dao.upsert(lancamento.toEntity())
    }

    override suspend fun salvarTodos(lancamentos: List<Lancamento>) {
        dao.upsertAll(lancamentos.map { it.toEntity() })
    }

    override suspend fun excluir(publicId: String, quando: Instant) {
        dao.marcarExcluido(publicId, quando)
    }
}
