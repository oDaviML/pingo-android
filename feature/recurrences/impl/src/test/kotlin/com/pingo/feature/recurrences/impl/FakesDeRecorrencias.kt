package com.pingo.feature.recurrences.impl

import com.pingo.core.data.CadastroSalvo
import com.pingo.core.data.CategoriaRepository
import com.pingo.core.data.ContaRepository
import com.pingo.core.data.InstrumentoRepository
import com.pingo.core.data.LancamentoRepository
import com.pingo.core.data.RecorrenciaRepository
import com.pingo.core.data.ResultadoCategoria
import com.pingo.core.data.TransacaoLocal
import com.pingo.core.data.mapper.toEntity
import com.pingo.core.data.mapper.toModel
import com.pingo.core.data.projecao.RecorrenciasProjection
import com.pingo.core.data.recorrencia.MaterializarRecorrenciasUseCase
import com.pingo.core.database.dao.LancamentoDao
import com.pingo.core.database.dao.OcorrenciaRecorrenciaDao
import com.pingo.core.database.dao.RecorrenciaDao
import com.pingo.core.database.entity.LancamentoEntity
import com.pingo.core.database.entity.OcorrenciaRecorrenciaEntity
import com.pingo.core.database.entity.RecorrenciaEntity
import com.pingo.core.model.Categoria
import com.pingo.core.model.Conta
import com.pingo.core.model.ContaEditada
import com.pingo.core.model.InstituicaoFinanceira
import com.pingo.core.model.Instrumento
import com.pingo.core.model.Lancamento
import com.pingo.core.model.NovaConta
import com.pingo.core.model.OrigemLancamento
import com.pingo.core.model.TipoCategoria
import com.pingo.core.model.TipoLancamento
import com.pingo.core.model.recorrencia.CentralRecorrencias
import com.pingo.core.model.recorrencia.DetalheRecorrenciaCompleto
import com.pingo.core.model.recorrencia.OcorrenciaRecorrencia
import com.pingo.core.model.recorrencia.ProximaRecorrenciaInicio
import com.pingo.core.model.recorrencia.Recorrencia
import com.pingo.core.model.recorrencia.ResumoCentralRecorrencias
import com.pingo.core.model.recorrencia.StatusOcorrenciaRecorrencia
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.LocalDate

internal class FakeContaRepo(iniciais: List<Conta> = emptyList()) : ContaRepository {
    private val itens = linkedMapOf<String, Conta>().apply { iniciais.forEach { put(it.publicId, it) } }
    private val fluxo = MutableStateFlow(itens.values.toList())

    override fun observeContas(): Flow<List<Conta>> = fluxo

    override suspend fun buscar(publicId: String): Conta? = itens[publicId]

    override suspend fun criarComInstrumentos(contas: List<NovaConta>, agora: Instant, publicIds: List<String>): List<CadastroSalvo> =
        emptyList()

    override suspend fun salvarCadastro(edicao: ContaEditada, agora: Instant): CadastroSalvo = error("Não usado nos testes de recorrências")

    override suspend fun salvar(conta: Conta) {
        itens[conta.publicId] = conta
        fluxo.value = itens.values.toList()
    }

    override suspend fun salvarTodas(contas: List<Conta>) {
        contas.forEach { itens[it.publicId] = it }
        fluxo.value = itens.values.toList()
    }

    override suspend fun excluir(publicId: String, quando: Instant) {
        itens[publicId]?.let { salvar(it.copy(excluidoEm = quando, atualizadoEm = quando)) }
    }

    override suspend fun arquivar(publicId: String, quando: Instant) {
        itens[publicId]?.let { salvar(it.copy(arquivada = true, atualizadoEm = quando)) }
    }

    override suspend fun reativar(publicId: String, quando: Instant) {
        itens[publicId]?.let { salvar(it.copy(arquivada = false, atualizadoEm = quando)) }
    }
}

internal class FakeInstrumentoRepo(iniciais: List<Instrumento> = emptyList()) : InstrumentoRepository {
    private val itens = linkedMapOf<String, Instrumento>().apply { iniciais.forEach { put(it.publicId, it) } }
    private val fluxo = MutableStateFlow(itens.values.toList())

    override fun observeInstrumentos(): Flow<List<Instrumento>> = fluxo

    override fun observePorConta(contaPublicId: String): Flow<List<Instrumento>> =
        fluxo.map { lista -> lista.filter { it.contaPublicId == contaPublicId && it.excluidoEm == null } }

    override suspend fun buscar(publicId: String): Instrumento? = itens[publicId]

    override suspend fun ativosDaInstituicao(instituicao: InstituicaoFinanceira): List<Instrumento> = emptyList()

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

internal class FakeCategoriaRepo(iniciais: List<Categoria> = emptyList()) : CategoriaRepository {
    private val itens = linkedMapOf<String, Categoria>().apply { iniciais.forEach { put(it.publicId, it) } }
    private val fluxo = MutableStateFlow(itens.values.toList())

    override fun observeCategorias(): Flow<List<Categoria>> = fluxo

    override fun observeEscolhiveis(): Flow<List<Categoria>> =
        fluxo.map { lista -> lista.filter { !it.arquivada && it.excluidoEm == null } }

    override suspend fun buscar(publicId: String): Categoria? = itens[publicId]

    override suspend fun criar(nome: String, tipo: TipoCategoria, agora: Instant): ResultadoCategoria = ResultadoCategoria.NomeVazio

    override suspend fun renomear(publicId: String, novoNome: String, quando: Instant): ResultadoCategoria =
        ResultadoCategoria.NaoEncontrada

    override suspend fun arquivar(publicId: String, quando: Instant) = Unit

    override suspend fun salvar(categoria: Categoria) {
        itens[categoria.publicId] = categoria
        fluxo.value = itens.values.toList()
    }

    override suspend fun salvarTodas(categorias: List<Categoria>) {
        categorias.forEach { itens[it.publicId] = it }
        fluxo.value = itens.values.toList()
    }

    override suspend fun excluir(publicId: String, quando: Instant) = Unit
}

internal class FakeLancamentoRepo : LancamentoRepository {
    val itens = linkedMapOf<String, Lancamento>()
    private val fluxo = MutableStateFlow<List<Lancamento>>(emptyList())

    override fun observeLancamentos(): Flow<List<Lancamento>> = fluxo

    override fun observePorPeriodo(inicio: Instant, fim: Instant): Flow<List<Lancamento>> =
        fluxo.map { lista -> lista.filter { !it.dataHora.isBefore(inicio) && !it.dataHora.isAfter(fim) } }

    override suspend fun buscar(publicId: String): Lancamento? = itens[publicId]

    override suspend fun buscarPorHash(hash: String): Lancamento? = itens.values.firstOrNull { it.hashDuplicata == hash }

    override suspend fun ultimoInstrumentoUsado(instrumentos: List<String>): String? = null

    override suspend fun capturadosSemelhantes(
        instrumentoPublicId: String,
        valorCentavos: Long,
        inicio: Instant,
        fim: Instant,
    ): List<Lancamento> = emptyList()

    override suspend fun candidatosDeTransferencia(
        tipo: TipoLancamento,
        valorCentavos: Long,
        inicio: Instant,
        fim: Instant,
        contaPublicId: String,
        origem: OrigemLancamento,
    ): List<Lancamento> = emptyList()

    override suspend fun salvar(lancamento: Lancamento) {
        itens[lancamento.publicId] = lancamento
        fluxo.value = itens.values.toList()
    }

    override suspend fun salvarTodos(lancamentos: List<Lancamento>) {
        lancamentos.forEach { itens[it.publicId] = it }
        fluxo.value = itens.values.toList()
    }

    override suspend fun excluir(publicId: String, quando: Instant) {
        itens[publicId]?.let { salvar(it.copy(excluidoEm = quando, atualizadoEm = quando)) }
    }
}

internal class FakeRecorrenciaRepo(
    recorrenciasIniciais: List<Recorrencia> = emptyList(),
    ocorrenciasIniciais: List<OcorrenciaRecorrencia> = emptyList(),
) : RecorrenciaRepository {
    val recorrencias = linkedMapOf<String, Recorrencia>().apply { recorrenciasIniciais.forEach { put(it.publicId, it) } }
    val ocorrencias = linkedMapOf<String, OcorrenciaRecorrencia>().apply { ocorrenciasIniciais.forEach { put(it.publicId, it) } }
    private val fluxoRec = MutableStateFlow(recorrencias.values.toList())
    private val fluxoOc = MutableStateFlow(ocorrencias.values.toList())

    override fun observeRecorrencias(): Flow<List<Recorrencia>> = fluxoRec.map { lista -> lista.filter { it.excluidoEm == null } }

    override fun observeRecorrencia(publicId: String): Flow<Recorrencia?> =
        fluxoRec.map { lista -> lista.firstOrNull { it.publicId == publicId && it.excluidoEm == null } }

    override fun observeOcorrencias(): Flow<List<OcorrenciaRecorrencia>> = fluxoOc.map { lista -> lista.filter { it.excluidoEm == null } }

    override fun observeOcorrenciasDaRecorrencia(recorrenciaPublicId: String): Flow<List<OcorrenciaRecorrencia>> =
        fluxoOc.map { lista -> lista.filter { it.recorrenciaPublicId == recorrenciaPublicId && it.excluidoEm == null } }

    override suspend fun listarAtivas(): List<Recorrencia> = recorrencias.values.filter { it.excluidoEm == null && it.ativa }

    override suspend fun listarNaoExcluidas(): List<Recorrencia> = recorrencias.values.filter { it.excluidoEm == null }

    override suspend fun buscar(publicId: String): Recorrencia? = recorrencias[publicId]

    override suspend fun buscarOcorrencia(publicId: String): OcorrenciaRecorrencia? = ocorrencias[publicId]

    override suspend fun buscarOcorrenciaPorCompetencia(recorrenciaPublicId: String, competenciaMes: LocalDate): OcorrenciaRecorrencia? =
        ocorrencias.values.firstOrNull {
            it.recorrenciaPublicId == recorrenciaPublicId && it.competenciaMes == competenciaMes
        }

    override suspend fun listarOcorrenciasReconciliaveis(): List<OcorrenciaRecorrencia> = ocorrencias.values.filter {
        it.excluidoEm == null &&
            (it.status == StatusOcorrenciaRecorrencia.PENDENTE || it.status == StatusOcorrenciaRecorrencia.EFETIVADA)
    }

    override suspend fun buscarOcorrenciasPorLancamento(lancamentoPublicId: String): List<OcorrenciaRecorrencia> =
        ocorrencias.values.filter { it.lancamentoPublicId == lancamentoPublicId }

    override suspend fun salvar(recorrencia: Recorrencia) {
        recorrencias[recorrencia.publicId] = recorrencia
        fluxoRec.value = recorrencias.values.toList()
    }

    override suspend fun salvarOcorrencia(ocorrencia: OcorrenciaRecorrencia) {
        ocorrencias[ocorrencia.publicId] = ocorrencia
        fluxoOc.value = ocorrencias.values.toList()
    }

    override suspend fun excluir(publicId: String, quando: Instant) {
        recorrencias[publicId]?.let { salvar(it.copy(excluidoEm = quando, atualizadoEm = quando)) }
    }
}

internal class FakeRecorrenciasProjection(
    centralInicial: CentralRecorrencias = CentralRecorrencias(ResumoCentralRecorrencias(), emptyList(), emptyList()),
    detalheInicial: DetalheRecorrenciaCompleto? = null,
) : RecorrenciasProjection {
    val central = MutableStateFlow(centralInicial)
    val detalhe = MutableStateFlow(detalheInicial)
    val proximas = MutableStateFlow<List<ProximaRecorrenciaInicio>>(emptyList())

    override fun observeCentralRecorrencias(): Flow<CentralRecorrencias> = central

    override fun observeDetalheRecorrencia(publicId: String): Flow<DetalheRecorrenciaCompleto?> = detalhe

    override fun observeProximasInicio(limite: Int): Flow<List<ProximaRecorrenciaInicio>> = proximas.map { it.take(limite) }
}

internal fun criarMaterializadorParaTeste(
    recRepo: FakeRecorrenciaRepo,
    lancRepo: FakeLancamentoRepo,
    clock: java.time.Clock,
): MaterializarRecorrenciasUseCase = MaterializarRecorrenciasUseCase(
    transacaoLocal = TransacaoLocal.Direta,
    recorrenciaDao = RecorrenciaDaoStub(recRepo),
    ocorrenciaDao = OcorrenciaDaoStub(recRepo),
    lancamentoDao = LancamentoDaoStub(lancRepo),
    clock = clock,
)

private class RecorrenciaDaoStub(private val repo: FakeRecorrenciaRepo) : RecorrenciaDao {
    override fun observeNaoExcluidas(): Flow<List<RecorrenciaEntity>> = repo.observeRecorrencias().map { it.map(Recorrencia::toEntity) }

    override fun observePorPublicId(publicId: String): Flow<RecorrenciaEntity?> = repo.observeRecorrencia(publicId).map { it?.toEntity() }

    override suspend fun listarAtivas(): List<RecorrenciaEntity> = repo.listarAtivas().map(Recorrencia::toEntity)

    override suspend fun listarNaoExcluidas(): List<RecorrenciaEntity> = repo.listarNaoExcluidas().map(Recorrencia::toEntity)

    override suspend fun buscar(publicId: String): RecorrenciaEntity? = repo.buscar(publicId)?.toEntity()

    override suspend fun atualizadasDesde(desde: Instant): List<RecorrenciaEntity> = emptyList()

    override suspend fun upsert(recorrencia: RecorrenciaEntity) = repo.salvar(recorrencia.toModel())

    override suspend fun upsertAll(recorrencias: List<RecorrenciaEntity>) = recorrencias.forEach { repo.salvar(it.toModel()) }

    override suspend fun marcarExcluida(publicId: String, quando: Instant) = repo.excluir(publicId, quando)
}

private class OcorrenciaDaoStub(private val repo: FakeRecorrenciaRepo) : OcorrenciaRecorrenciaDao {
    override fun observeNaoExcluidas(): Flow<List<OcorrenciaRecorrenciaEntity>> =
        repo.observeOcorrencias().map { it.map(OcorrenciaRecorrencia::toEntity) }

    override fun observePorRecorrencia(recorrenciaPublicId: String): Flow<List<OcorrenciaRecorrenciaEntity>> =
        repo.observeOcorrenciasDaRecorrencia(recorrenciaPublicId).map { it.map(OcorrenciaRecorrencia::toEntity) }

    override suspend fun listarPorRecorrencia(recorrenciaPublicId: String): List<OcorrenciaRecorrenciaEntity> =
        repo.ocorrencias.values.filter {
            it.recorrenciaPublicId == recorrenciaPublicId && it.excluidoEm == null
        }.map(OcorrenciaRecorrencia::toEntity)

    override suspend fun listarPendentesAtivas(): List<OcorrenciaRecorrenciaEntity> = repo.ocorrencias.values.filter {
        it.excluidoEm == null && it.status == StatusOcorrenciaRecorrencia.PENDENTE
    }.map(OcorrenciaRecorrencia::toEntity)

    override suspend fun listarReconciliaveis(): List<OcorrenciaRecorrenciaEntity> =
        repo.listarOcorrenciasReconciliaveis().map(OcorrenciaRecorrencia::toEntity)

    override suspend fun buscarPorCompetencia(recorrenciaPublicId: String, competenciaMes: LocalDate): OcorrenciaRecorrenciaEntity? =
        repo.buscarOcorrenciaPorCompetencia(recorrenciaPublicId, competenciaMes)?.toEntity()

    override suspend fun buscarPorLancamento(lancamentoPublicId: String): List<OcorrenciaRecorrenciaEntity> =
        repo.buscarOcorrenciasPorLancamento(lancamentoPublicId).map(OcorrenciaRecorrencia::toEntity)

    override suspend fun buscar(publicId: String): OcorrenciaRecorrenciaEntity? = repo.buscarOcorrencia(publicId)?.toEntity()

    override suspend fun atualizadasDesde(desde: Instant): List<OcorrenciaRecorrenciaEntity> = emptyList()

    override suspend fun upsert(ocorrencia: OcorrenciaRecorrenciaEntity) = repo.salvarOcorrencia(ocorrencia.toModel())

    override suspend fun upsertAll(ocorrencias: List<OcorrenciaRecorrenciaEntity>) =
        ocorrencias.forEach { repo.salvarOcorrencia(it.toModel()) }

    override suspend fun repointarLancamento(de: String, para: String) = Unit

    override suspend fun marcarExcluida(publicId: String, quando: Instant) = Unit
}

@Suppress("TooManyFunctions")
private class LancamentoDaoStub(private val repo: FakeLancamentoRepo) : LancamentoDao() {
    override fun observeAtivos(): Flow<List<LancamentoEntity>> = repo.observeLancamentos().map { it.map(Lancamento::toEntity) }

    override fun observePorPeriodo(inicio: Instant, fim: Instant): Flow<List<LancamentoEntity>> =
        repo.observePorPeriodo(inicio, fim).map { it.map(Lancamento::toEntity) }

    override fun observeElegiveisParaRelatorioNoPeriodo(inicioInclusivo: Instant, fimExclusivo: Instant): Flow<List<LancamentoEntity>> =
        observeAtivos()

    override suspend fun listarElegiveisParaRelatorioNoPeriodo(inicioInclusivo: Instant, fimExclusivo: Instant): List<LancamentoEntity> =
        emptyList()

    override fun observeElegiveisParaDeteccao(): Flow<List<LancamentoEntity>> = observeAtivos()

    override suspend fun listarElegiveisParaDeteccao(): List<LancamentoEntity> = emptyList()

    override suspend fun listarParcelasDaCompra(raizPublicId: String): List<LancamentoEntity> = emptyList()

    override suspend fun listarPorFatura(faturaPublicId: String): List<LancamentoEntity> = emptyList()

    override suspend fun listarPorInstrumento(instrumentoPublicId: String): List<LancamentoEntity> = emptyList()

    override fun observePorAssinatura(assinaturaPublicId: String): Flow<List<LancamentoEntity>> = observeAtivos()

    override suspend fun listarPorAssinatura(assinaturaPublicId: String): List<LancamentoEntity> = emptyList()

    override suspend fun buscar(publicId: String): LancamentoEntity? = repo.buscar(publicId)?.toEntity()

    override suspend fun buscarPorHash(hash: String): LancamentoEntity? = repo.buscarPorHash(hash)?.toEntity()

    override suspend fun ultimoInstrumentoUsado(instrumentos: List<String>): String? = null

    override suspend fun ultimaContaUsada(contas: List<String>): String? = null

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

    override suspend fun atualizadosDesde(desde: Instant): List<LancamentoEntity> = emptyList()

    override suspend fun upsert(lancamento: LancamentoEntity) = repo.salvar(lancamento.toModel())

    override suspend fun upsertAll(lancamentos: List<LancamentoEntity>) = repo.salvarTodos(lancamentos.map(LancamentoEntity::toModel))

    override suspend fun marcarExcluido(publicId: String, quando: Instant) = repo.excluir(publicId, quando)

    override suspend fun marcarExcluidos(publicIds: List<String>, quando: Instant) = repo.excluirTodos(publicIds, quando)

    override suspend fun definirTextoBruto(publicId: String, textoBruto: String) = Unit

    override suspend fun repointarCompraPai(de: String, para: String) = Unit

    override suspend fun repointarEstorno(de: String, para: String) = Unit

    override suspend fun apagar(publicId: String) = Unit
}
