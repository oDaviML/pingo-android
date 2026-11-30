package com.pingo.core.data.manual

import com.pingo.core.data.CadastroSalvo
import com.pingo.core.data.CategoriaRepository
import com.pingo.core.data.ConfiguracaoCartaoRepository
import com.pingo.core.data.ContaRepository
import com.pingo.core.data.InstrumentoRepository
import com.pingo.core.data.LancamentoRepository
import com.pingo.core.data.ResultadoCategoria
import com.pingo.core.data.TransacaoLocal
import com.pingo.core.data.assinatura.ConfirmadorDeAssinatura
import com.pingo.core.model.Categoria
import com.pingo.core.model.Conta
import com.pingo.core.model.ContaEditada
import com.pingo.core.model.Instrumento
import com.pingo.core.model.Lancamento
import com.pingo.core.model.MotivoPendencia
import com.pingo.core.model.NovaConta
import com.pingo.core.model.OrigemLancamento
import com.pingo.core.model.StatusLancamento
import com.pingo.core.model.TipoCategoria
import com.pingo.core.model.TipoInstrumento
import com.pingo.core.model.TipoLancamento
import com.pingo.core.model.assinatura.NormalizadorDeAssinatura
import com.pingo.core.model.fatura.GeradorDeParcelas
import com.pingo.core.model.fatura.ModoParcelamento
import com.pingo.core.model.fatura.ParcelaPlanejada
import com.pingo.core.model.fatura.VigenciaDeCartao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.util.UUID
import javax.inject.Inject

@Suppress("LongParameterList")
class RegistrarLancamentoManual @Inject constructor(
    private val lancamentoRepository: LancamentoRepository,
    private val contaRepository: ContaRepository,
    private val instrumentoRepository: InstrumentoRepository,
    private val configuracaoCartaoRepository: ConfiguracaoCartaoRepository,
    private val categoriaRepository: CategoriaRepository,
    private val confirmadorDeAssinatura: ConfirmadorDeAssinatura,
    private val transacaoLocal: TransacaoLocal,
    private val clock: Clock,
) {
    constructor(
        lancamentoRepository: LancamentoRepository,
        instrumentoRepository: InstrumentoRepository,
        configuracaoCartaoRepository: ConfiguracaoCartaoRepository,
        categoriaRepository: CategoriaRepository,
        confirmadorDeAssinatura: ConfirmadorDeAssinatura,
        transacaoLocal: TransacaoLocal,
        clock: Clock,
    ) : this(
        lancamentoRepository = lancamentoRepository,
        contaRepository = SemContasManual,
        instrumentoRepository = instrumentoRepository,
        configuracaoCartaoRepository = configuracaoCartaoRepository,
        categoriaRepository = categoriaRepository,
        confirmadorDeAssinatura = confirmadorDeAssinatura,
        transacaoLocal = transacaoLocal,
        clock = clock,
    )

    constructor(
        lancamentoRepository: LancamentoRepository,
        instrumentoRepository: InstrumentoRepository,
        configuracaoCartaoRepository: ConfiguracaoCartaoRepository,
        transacaoLocal: TransacaoLocal,
        clock: Clock,
    ) : this(
        lancamentoRepository = lancamentoRepository,
        contaRepository = SemContasManual,
        instrumentoRepository = instrumentoRepository,
        configuracaoCartaoRepository = configuracaoCartaoRepository,
        categoriaRepository = SemCategorias,
        confirmadorDeAssinatura = ConfirmadorDeAssinatura.NoOp,
        transacaoLocal = transacaoLocal,
        clock = clock,
    )

    constructor(
        lancamentoRepository: LancamentoRepository,
        instrumentoRepository: InstrumentoRepository,
        transacaoLocal: TransacaoLocal,
        clock: Clock,
    ) : this(
        lancamentoRepository = lancamentoRepository,
        contaRepository = SemContasManual,
        instrumentoRepository = instrumentoRepository,
        configuracaoCartaoRepository = SemConfiguracaoCartao,
        categoriaRepository = SemCategorias,
        confirmadorDeAssinatura = ConfirmadorDeAssinatura.NoOp,
        transacaoLocal = transacaoLocal,
        clock = clock,
    )

    suspend fun ultimaContaUsada(): String? {
        val ativas = contaRepository.observeContasAtivas().first()
        if (ativas.isEmpty()) {
            return null
        }

        return lancamentoRepository.ultimaContaUsada(ativas.map { it.publicId })
            ?: ativas.singleOrNull()?.publicId
    }

    suspend fun ultimoInstrumentoUsado(): String? {
        val ativos = instrumentosAtivos()
        if (ativos.isEmpty()) {
            return null
        }

        return lancamentoRepository.ultimoInstrumentoUsado(ativos.map { it.publicId })
            ?: ativos.singleOrNull()?.publicId
    }

    suspend fun registrar(novo: NovoLancamentoManual): ResultadoLancamentoManual = transacaoLocal.executar {
        val invalidos = validar(novo)
        if (invalidos.isNotEmpty()) {
            return@executar ResultadoLancamentoManual.Invalido(invalidos)
        }

        when (novo.tipo) {
            TipoLancamento.TRANSFERENCIA -> registrarTransferencia(novo)
            TipoLancamento.DESPESA, TipoLancamento.RECEITA -> registrarLancamento(novo)
            TipoLancamento.AJUSTE -> ResultadoLancamentoManual.Invalido(setOf(CampoDeLancamentoManual.TIPO))
        }
    }

    private suspend fun instrumentosAtivos(): List<Instrumento> = instrumentoRepository.observeInstrumentosAtivos().first()

    private suspend fun validar(novo: NovoLancamentoManual): Set<CampoDeLancamentoManual> = buildSet {
        if (novo.valorCentavos <= 0) {
            add(CampoDeLancamentoManual.VALOR)
        }
        if (novo.totalParcelas !in GeradorDeParcelas.MIN_PARCELAS..GeradorDeParcelas.MAX_PARCELAS) {
            add(CampoDeLancamentoManual.PARCELAS)
        }
        val instrumento = validarTipoEInstrumento(novo)
        validarParcelamento(novo, instrumento)
    }

    private suspend fun MutableSet<CampoDeLancamentoManual>.validarTipoEInstrumento(novo: NovoLancamentoManual): Instrumento? =
        when (novo.tipo) {
            TipoLancamento.AJUSTE -> {
                add(CampoDeLancamentoManual.TIPO)
                null
            }
            TipoLancamento.TRANSFERENCIA -> {
                adicionarErrosDeTransferencia(novo)
                null
            }
            TipoLancamento.DESPESA, TipoLancamento.RECEITA -> validarDespesaOuReceitaManual(novo)
        }

    private suspend fun MutableSet<CampoDeLancamentoManual>.validarDespesaOuReceitaManual(novo: NovoLancamentoManual): Instrumento? {
        val instrumento = novo.instrumentoPublicId?.let { instrumentoRepository.buscarAtivo(it) }
        val instInvalido = (novo.instrumentoPublicId != null && instrumento == null) ||
            (instrumento != null && novo.contaPublicId != null && instrumento.contaPublicId != novo.contaPublicId) ||
            (novo.tipo == TipoLancamento.RECEITA && instrumento != null && instrumento.tipo != TipoInstrumento.VOUCHER)
        if (instInvalido) {
            add(CampoDeLancamentoManual.INSTRUMENTO)
        }
        val contaInvalida = if (novo.contaPublicId != null) {
            contaRepository.buscarAtiva(novo.contaPublicId) == null
        } else {
            instrumento == null && novo.instrumentoPublicId == null
        }
        if (contaInvalida) {
            add(CampoDeLancamentoManual.CONTA)
        }
        return instrumento
    }

    private fun MutableSet<CampoDeLancamentoManual>.validarParcelamento(novo: NovoLancamentoManual, instrumento: Instrumento?) {
        if (novo.totalParcelas <= 1) return
        val permite = novo.tipo == TipoLancamento.DESPESA && instrumento?.tipo == TipoInstrumento.CREDITO
        if (!permite) {
            add(CampoDeLancamentoManual.PARCELAS)
        } else if (
            novo.modoParcelamento == ModoParcelamento.VALOR_TOTAL &&
            novo.valorCentavos in 1 until novo.totalParcelas
        ) {
            add(CampoDeLancamentoManual.VALOR)
        }
    }

    private suspend fun MutableSet<CampoDeLancamentoManual>.adicionarErrosDeTransferencia(novo: NovoLancamentoManual) {
        if (novo.contaPublicId != null && novo.instrumentoPublicId == null) {
            val origemConta = contaAtiva(novo.contaPublicId)
            val destinoConta = contaAtiva(novo.destinoPublicId)
            if (origemConta == null) {
                add(CampoDeLancamentoManual.ORIGEM)
            }
            if (destinoConta == null || destinoConta.publicId == origemConta?.publicId) {
                add(CampoDeLancamentoManual.DESTINO)
            }
            return
        }

        val origem = novo.instrumentoPublicId
        val destino = novo.destinoPublicId

        if (!instrumentoAtivo(origem)) {
            add(CampoDeLancamentoManual.ORIGEM)
        }
        if (destino == null || destino == origem || !instrumentoAtivo(destino)) {
            add(CampoDeLancamentoManual.DESTINO)
        }
    }

    private suspend fun contaAtiva(publicId: String?): Conta? = publicId?.let { contaRepository.buscarAtiva(it) }

    private suspend fun instrumentoAtivo(publicId: String?): Boolean =
        publicId != null && instrumentoRepository.buscarAtivo(publicId) != null

    private suspend fun registrarLancamento(novo: NovoLancamentoManual): ResultadoLancamentoManual {
        val instrumento = novo.instrumentoPublicId?.let { instrumentoRepository.buscarAtivo(it) }
        val contaPublicId = requireNotNull(novo.contaPublicId ?: instrumento?.contaPublicId)
        if (novo.totalParcelas <= 1) {
            val duplicata = temCapturadoSemelhante(contaPublicId, instrumento?.publicId, novo.valorCentavos, novo.dataHora)
            val base = montar(novo, contaPublicId, instrumento?.publicId, duplicata = duplicata, transferenciaId = null)
            val categoria = novo.categoriaPublicId?.let { categoriaRepository.buscar(it) }
            val lancamento = confirmadorDeAssinatura.prepararAoSalvarManual(base, categoria)
            lancamentoRepository.salvar(lancamento)

            return ResultadoLancamentoManual.Salvo(listOf(lancamento))
        }

        return registrarParcelado(novo, contaPublicId, requireNotNull(instrumento?.publicId))
    }

    private suspend fun registrarParcelado(
        novo: NovoLancamentoManual,
        contaPublicId: String,
        instrumentoId: String,
    ): ResultadoLancamentoManual {
        val instrumento = requireNotNull(instrumentoRepository.buscarAtivo(instrumentoId))
        val vigencias = configuracaoCartaoRepository.listarPorInstrumento(instrumentoId)
        val parcelas = GeradorDeParcelas.planejar(
            valorBaseCentavos = novo.valorCentavos,
            totalParcelas = novo.totalParcelas,
            modo = novo.modoParcelamento,
            dataHoraInicial = novo.dataHora,
            instrumento = instrumento,
            vigencias = vigencias,
        )
        val primeiraDuplicata = temCapturadoSemelhante(
            contaPublicId = contaPublicId,
            instrumentoPublicId = instrumentoId,
            valorCentavos = parcelas.first().valorCentavos,
            dataHora = novo.dataHora,
        )
        val paiPublicId = UUID.randomUUID().toString()
        val lancamentos = parcelas.map { parcela ->
            montarParcela(
                novo = novo,
                contaPublicId = contaPublicId,
                instrumentoPublicId = instrumentoId,
                parcela = parcela,
                paiPublicId = paiPublicId,
                duplicata = parcela.numero == 1 && primeiraDuplicata,
            )
        }
        lancamentoRepository.salvarTodos(lancamentos)

        return ResultadoLancamentoManual.Salvo(lancamentos)
    }

    private suspend fun registrarTransferencia(novo: NovoLancamentoManual): ResultadoLancamentoManual {
        val transferenciaId = UUID.randomUUID().toString()
        val vinculos = resolverVinculosTransferencia(novo)
        val saida = montar(
            novo = novo,
            contaPublicId = vinculos.origemContaId,
            instrumentoPublicId = vinculos.origemInstId,
            duplicata = temCapturadoSemelhante(vinculos.origemContaId, vinculos.origemInstId, novo.valorCentavos, novo.dataHora),
            transferenciaId = transferenciaId,
        )
        val entrada = saida
            .copy(
                publicId = UUID.randomUUID().toString(),
                contaPublicId = vinculos.destinoContaId,
                instrumentoPublicId = vinculos.destinoInstId,
                tipoSemTransferencia = TipoLancamento.RECEITA,
            )
            .comDuplicata(temCapturadoSemelhante(vinculos.destinoContaId, vinculos.destinoInstId, novo.valorCentavos, novo.dataHora))
        lancamentoRepository.salvar(saida)
        lancamentoRepository.salvar(entrada)
        return ResultadoLancamentoManual.Salvo(listOf(saida, entrada))
    }

    private suspend fun resolverVinculosTransferencia(novo: NovoLancamentoManual): VinculosTransferencia =
        if (novo.contaPublicId != null && novo.instrumentoPublicId == null) {
            VinculosTransferencia(
                origemContaId = requireNotNull(novo.contaPublicId),
                origemInstId = null,
                destinoContaId = requireNotNull(novo.destinoPublicId),
                destinoInstId = null,
            )
        } else {
            val origemInst = requireNotNull(novo.instrumentoPublicId?.let { instrumentoRepository.buscarAtivo(it) })
            val destinoInst = requireNotNull(novo.destinoPublicId?.let { instrumentoRepository.buscarAtivo(it) })
            VinculosTransferencia(
                origemContaId = origemInst.contaPublicId,
                origemInstId = origemInst.publicId,
                destinoContaId = destinoInst.contaPublicId,
                destinoInstId = destinoInst.publicId,
            )
        }

    private data class VinculosTransferencia(
        val origemContaId: String,
        val origemInstId: String?,
        val destinoContaId: String,
        val destinoInstId: String?,
    )

    private suspend fun temCapturadoSemelhante(
        contaPublicId: String,
        instrumentoPublicId: String?,
        valorCentavos: Long,
        dataHora: Instant,
    ): Boolean {
        val inicio = dataHora.minus(JANELA_DE_DUPLICATA)
        val fim = dataHora.plus(JANELA_DE_DUPLICATA)
        return if (instrumentoPublicId != null) {
            lancamentoRepository.capturadosSemelhantes(
                instrumentoPublicId = instrumentoPublicId,
                valorCentavos = valorCentavos,
                inicio = inicio,
                fim = fim,
            ).isNotEmpty()
        } else {
            lancamentoRepository.capturadosSemelhantesNaConta(
                contaPublicId = contaPublicId,
                valorCentavos = valorCentavos,
                inicio = inicio,
                fim = fim,
            ).isNotEmpty()
        }
    }

    private fun montarParcela(
        novo: NovoLancamentoManual,
        contaPublicId: String,
        instrumentoPublicId: String,
        parcela: ParcelaPlanejada,
        paiPublicId: String,
        duplicata: Boolean,
    ): Lancamento = montar(
        novo = novo.copy(valorCentavos = parcela.valorCentavos, dataHora = parcela.dataHora),
        contaPublicId = contaPublicId,
        instrumentoPublicId = instrumentoPublicId,
        duplicata = duplicata,
        transferenciaId = null,
    ).copy(
        publicId = if (parcela.numero == 1) paiPublicId else UUID.randomUUID().toString(),
        compraPaiPublicId = if (parcela.numero == 1) null else paiPublicId,
        parcelaNumero = parcela.numero,
        totalParcelas = parcela.totalParcelas,
        valorTotalCompraCentavos = parcela.valorTotalCompraCentavos,
    )

    private fun montar(
        novo: NovoLancamentoManual,
        contaPublicId: String,
        instrumentoPublicId: String?,
        duplicata: Boolean,
        transferenciaId: String?,
    ): Lancamento {
        val agora = clock.instant()
        val transferencia = novo.tipo == TipoLancamento.TRANSFERENCIA
        val estabelecimento = novo.estabelecimento?.trim()?.takeIf { it.isNotEmpty() }

        return Lancamento(
            publicId = UUID.randomUUID().toString(),
            contaPublicId = contaPublicId,
            instrumentoPublicId = instrumentoPublicId,
            categoriaPublicId = novo.categoriaPublicId.takeUnless { transferencia },
            transferenciaId = transferenciaId,
            valorCentavos = novo.valorCentavos,
            dataHora = novo.dataHora,
            tipo = novo.tipo,
            tipoSemTransferencia = TipoLancamento.DESPESA.takeIf { transferencia },
            estabelecimento = estabelecimento,
            status = statusDaDuplicata(duplicata),
            origem = OrigemLancamento.MANUAL,
            confianca = 1.0,
            motivoPendencia = motivoDaDuplicata(duplicata),
            criadoEm = agora,
            atualizadoEm = agora,
            estabelecimentoNormalizado = NormalizadorDeAssinatura.normalizar(estabelecimento)?.take(LIMITE_NORMALIZADO),
        )
    }

    private companion object {
        val JANELA_DE_DUPLICATA: Duration = Duration.ofHours(24)
        const val LIMITE_NORMALIZADO = 200
    }

    private fun Lancamento.comDuplicata(duplicata: Boolean): Lancamento = copy(
        status = statusDaDuplicata(duplicata),
        motivoPendencia = motivoDaDuplicata(duplicata),
    )

    private fun statusDaDuplicata(duplicata: Boolean): StatusLancamento =
        if (duplicata) StatusLancamento.PENDENTE else StatusLancamento.CONFIRMADO

    private fun motivoDaDuplicata(duplicata: Boolean): String? = if (duplicata) MotivoPendencia.POSSIVEL_DUPLICATA.name else null
}

private object SemContasManual : ContaRepository {
    override fun observeContas(): Flow<List<Conta>> = flowOf(emptyList())

    override suspend fun buscar(publicId: String): Conta? = null

    override suspend fun criarComInstrumentos(contas: List<NovaConta>, agora: Instant, publicIds: List<String>): List<CadastroSalvo> =
        emptyList()

    override suspend fun salvarCadastro(edicao: ContaEditada, agora: Instant): CadastroSalvo = throw UnsupportedOperationException()

    override suspend fun salvar(conta: Conta) = Unit

    override suspend fun salvarTodas(contas: List<Conta>) = Unit

    override suspend fun excluir(publicId: String, quando: Instant) = Unit

    override suspend fun arquivar(publicId: String, quando: Instant) = Unit

    override suspend fun reativar(publicId: String, quando: Instant) = Unit
}

private object SemConfiguracaoCartao : ConfiguracaoCartaoRepository {
    override fun observePorInstrumento(instrumentoPublicId: String): Flow<List<VigenciaDeCartao>> = emptyFlow()

    override suspend fun listarPorInstrumento(instrumentoPublicId: String): List<VigenciaDeCartao> = emptyList()

    override suspend fun listarAtivas(): List<VigenciaDeCartao> = emptyList()
}

private object SemCategorias : CategoriaRepository {
    override fun observeCategorias(): Flow<List<Categoria>> = emptyFlow()

    override fun observeEscolhiveis(): Flow<List<Categoria>> = emptyFlow()

    override suspend fun buscar(publicId: String): Categoria? = null

    override suspend fun criar(nome: String, tipo: TipoCategoria, agora: Instant): ResultadoCategoria = ResultadoCategoria.NomeVazio

    override suspend fun renomear(publicId: String, novoNome: String, quando: Instant): ResultadoCategoria =
        ResultadoCategoria.NaoEncontrada

    override suspend fun arquivar(publicId: String, quando: Instant) = Unit

    override suspend fun salvar(categoria: Categoria) = Unit

    override suspend fun salvarTodas(categorias: List<Categoria>) = Unit

    override suspend fun excluir(publicId: String, quando: Instant) = Unit
}
