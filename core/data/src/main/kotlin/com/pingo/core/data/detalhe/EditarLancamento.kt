package com.pingo.core.data.detalhe

import com.pingo.core.data.CadastroSalvo
import com.pingo.core.data.CategoriaRepository
import com.pingo.core.data.ConfiguracaoCartaoRepository
import com.pingo.core.data.ContaRepository
import com.pingo.core.data.InstrumentoRepository
import com.pingo.core.data.LancamentoRepository
import com.pingo.core.data.TransacaoLocal
import com.pingo.core.data.assinatura.ConfirmadorDeAssinatura
import com.pingo.core.data.captura.ConfiancaDaLeitura
import com.pingo.core.data.categoria.CategoriaAprendida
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
import com.pingo.core.model.direcaoDaTransferencia
import com.pingo.core.model.direcaoOposta
import com.pingo.core.model.fatura.GeradorDeParcelas
import com.pingo.core.model.fatura.ModoParcelamento
import com.pingo.core.model.fatura.ParcelaPlanejada
import com.pingo.core.model.fatura.VigenciaDeCartao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import java.time.Clock
import java.time.Instant
import java.util.UUID
import javax.inject.Inject

@Suppress("LongParameterList", "TooManyFunctions")
class EditarLancamento @Inject constructor(
    private val lancamentoRepository: LancamentoRepository,
    private val contaRepository: ContaRepository,
    private val instrumentoRepository: InstrumentoRepository,
    private val categoriaRepository: CategoriaRepository,
    private val categoriaAprendida: CategoriaAprendida,
    private val confirmadorDeAssinatura: ConfirmadorDeAssinatura,
    private val configuracaoCartaoRepository: ConfiguracaoCartaoRepository,
    private val transacaoLocal: TransacaoLocal,
    private val clock: Clock,
) {
    constructor(
        lancamentoRepository: LancamentoRepository,
        instrumentoRepository: InstrumentoRepository,
        categoriaRepository: CategoriaRepository,
        categoriaAprendida: CategoriaAprendida,
        confirmadorDeAssinatura: ConfirmadorDeAssinatura,
        configuracaoCartaoRepository: ConfiguracaoCartaoRepository,
        transacaoLocal: TransacaoLocal,
        clock: Clock,
    ) : this(
        lancamentoRepository = lancamentoRepository,
        contaRepository = SemContasEdicao,
        instrumentoRepository = instrumentoRepository,
        categoriaRepository = categoriaRepository,
        categoriaAprendida = categoriaAprendida,
        confirmadorDeAssinatura = confirmadorDeAssinatura,
        configuracaoCartaoRepository = configuracaoCartaoRepository,
        transacaoLocal = transacaoLocal,
        clock = clock,
    )

    constructor(
        lancamentoRepository: LancamentoRepository,
        instrumentoRepository: InstrumentoRepository,
        categoriaRepository: CategoriaRepository,
        categoriaAprendida: CategoriaAprendida,
        confirmadorDeAssinatura: ConfirmadorDeAssinatura,
        transacaoLocal: TransacaoLocal,
        clock: Clock,
    ) : this(
        lancamentoRepository = lancamentoRepository,
        contaRepository = SemContasEdicao,
        instrumentoRepository = instrumentoRepository,
        categoriaRepository = categoriaRepository,
        categoriaAprendida = categoriaAprendida,
        confirmadorDeAssinatura = confirmadorDeAssinatura,
        configuracaoCartaoRepository = SemConfiguracaoCartaoNaEdicao,
        transacaoLocal = transacaoLocal,
        clock = clock,
    )

    constructor(
        lancamentoRepository: LancamentoRepository,
        instrumentoRepository: InstrumentoRepository,
        categoriaRepository: CategoriaRepository,
        categoriaAprendida: CategoriaAprendida,
        transacaoLocal: TransacaoLocal,
        clock: Clock,
    ) : this(
        lancamentoRepository = lancamentoRepository,
        contaRepository = SemContasEdicao,
        instrumentoRepository = instrumentoRepository,
        categoriaRepository = categoriaRepository,
        categoriaAprendida = categoriaAprendida,
        confirmadorDeAssinatura = ConfirmadorDeAssinatura.NoOp,
        configuracaoCartaoRepository = SemConfiguracaoCartaoNaEdicao,
        transacaoLocal = transacaoLocal,
        clock = clock,
    )
    suspend fun editar(edicao: EdicaoDoLancamento): ResultadoDaEdicao = transacaoLocal.executar {
        editarNaTransacao(edicao)
    }

    private suspend fun editarNaTransacao(edicao: EdicaoDoLancamento): ResultadoDaEdicao {
        val original = lancamentoRepository.buscar(edicao.publicId)?.takeIf { it.excluidoEm == null }
            ?: return ResultadoDaEdicao.NaoEncontrado
        val dadosValidacao = carregarDadosValidacao(edicao, original)
        val invalidos = ValidadorEdicaoLancamento.validar(dadosValidacao)
        return despachoEdicao(edicao, original, dadosValidacao, invalidos)
    }

    private suspend fun carregarDadosValidacao(edicao: EdicaoDoLancamento, original: Lancamento): ValidacaoDaEdicao {
        val instrumento = resolverInstrumento(edicao.instrumentoPublicId)
        val contaIdSolicitada = edicao.contaPublicId ?: instrumento?.contaPublicId
        val alvos = carregarAlvosDestino(edicao)
        val paiGrupo = carregarGrupoParcelado(original).firstOrNull { it.parcelaNumero == 1 && it.compraPaiPublicId == null }
        return ValidacaoDaEdicao(
            edicao = edicao,
            original = original,
            conta = resolverConta(edicao.contaPublicId) ?: instrumento?.contaPublicId?.let { resolverConta(it) },
            contaAtiva = contaIdSolicitada?.let { contaRepository.buscarAtiva(it) },
            instrumento = instrumento,
            instrumentoAtivo = edicao.instrumentoPublicId?.let { instrumentoRepository.buscarAtivo(it) },
            destino = alvos.destino,
            destinoAtivo = alvos.destinoAtivo,
            destinoConta = alvos.destinoConta,
            destinoContaAtiva = alvos.destinoContaAtiva,
            destinoOriginal = destinoOriginalDe(original, edicao.destinoPublicId),
            categoria = resolverCategoria(edicao.categoriaPublicId),
            paiGrupo = paiGrupo,
        )
    }

    private suspend fun carregarAlvosDestino(edicao: EdicaoDoLancamento): AlvosDestinoEdicao {
        val porConta = edicao.tipo == TipoLancamento.TRANSFERENCIA &&
            edicao.contaPublicId != null &&
            edicao.instrumentoPublicId == null
        return if (porConta) {
            AlvosDestinoEdicao(
                destino = null,
                destinoAtivo = null,
                destinoConta = resolverConta(edicao.destinoPublicId),
                destinoContaAtiva = edicao.destinoPublicId?.let { contaRepository.buscarAtiva(it) },
            )
        } else {
            AlvosDestinoEdicao(
                destino = resolverInstrumento(edicao.destinoPublicId),
                destinoAtivo = edicao.destinoPublicId?.let { instrumentoRepository.buscarAtivo(it) },
                destinoConta = null,
                destinoContaAtiva = null,
            )
        }
    }

    private data class AlvosDestinoEdicao(
        val destino: Instrumento?,
        val destinoAtivo: Instrumento?,
        val destinoConta: Conta?,
        val destinoContaAtiva: Conta?,
    )

    private suspend fun despachoEdicao(
        edicao: EdicaoDoLancamento,
        original: Lancamento,
        dados: ValidacaoDaEdicao,
        invalidos: Set<CampoDoDetalhe>,
    ): ResultadoDaEdicao {
        val grupoAtivo = carregarGrupoParcelado(original)
        val paiGrupo = dados.paiGrupo
        return when {
            invalidos.isNotEmpty() -> ResultadoDaEdicao.Invalido(invalidos)
            edicao.tipo == TipoLancamento.TRANSFERENCIA -> editarTransferencia(
                original = original,
                edicao = edicao,
                contaPublicId = dados.conta?.publicId ?: edicao.contaPublicId ?: dados.instrumento?.contaPublicId,
                instrumento = dados.instrumento,
                destinoContaPublicId = dados.destinoConta?.publicId ?: dados.destino?.contaPublicId,
                destino = dados.destino,
            )
            grupoAtivo.isNotEmpty() && paiGrupo != null ->
                editarGrupoParcelado(original, paiGrupo, grupoAtivo, edicao, dados.conta, dados.instrumento, dados.categoria)
            edicao.totalParcelas > 1 -> aplicarEdicaoParcelada(original, edicao, requireNotNull(dados.instrumento), dados.categoria)
            else -> aplicarEdicao(original, edicao, dados.conta, dados.instrumento, dados.categoria)
        }
    }

    private suspend fun carregarGrupoParcelado(original: Lancamento): List<Lancamento> {
        if (original.totalParcelas <= 1 && original.compraPaiPublicId == null) {
            return emptyList()
        }
        val raizPublicId = original.compraPaiPublicId ?: original.publicId
        return lancamentoRepository.listarParcelasDaCompra(raizPublicId)
            .filter { it.excluidoEm == null }
            .sortedBy { it.parcelaNumero }
    }

    private suspend fun resolverConta(publicId: String?): Conta? = publicId
        ?.let { contaRepository.buscar(it) }
        ?.takeIf { it.excluidoEm == null }

    private suspend fun resolverInstrumento(publicId: String?): Instrumento? = publicId
        ?.let { instrumentoRepository.buscar(it) }
        ?.takeIf { it.excluidoEm == null }

    private suspend fun destinoOriginalDe(original: Lancamento, destinoPublicId: String?): String? {
        if (destinoPublicId == null) {
            return null
        }

        val transferenciaId = original.transferenciaId ?: return null

        return lancamentoRepository.observeLancamentos().first()
            .firstOrNull { it.transferenciaId == transferenciaId && it.publicId != original.publicId }
            ?.let { it.instrumentoPublicId ?: it.contaPublicId }
    }

    private suspend fun resolverCategoria(publicId: String?): Categoria? = publicId
        ?.let { categoriaRepository.buscar(it) }
        ?.takeIf { it.podeSerEscolhida }

    @Suppress("LongParameterList")
    private suspend fun aplicarEdicao(
        original: Lancamento,
        edicao: EdicaoDoLancamento,
        conta: Conta?,
        instrumento: Instrumento?,
        categoria: Categoria?,
    ): ResultadoDaEdicao {
        val agora = clock.instant()
        val estabelecimento = edicao.estabelecimento?.trim()?.takeIf { it.isNotEmpty() }
        val baseAtualizada = construirBaseAtualizada(original, edicao, conta, instrumento, categoria, agora)
        val lancamento = confirmadorDeAssinatura.aoEditarLancamento(original, baseAtualizada, categoria)

        lancamentoRepository.salvar(lancamento)
        aprender(edicao, estabelecimento, categoria, agora)

        return ResultadoDaEdicao.Salvo(lancamento)
    }

    private suspend fun aplicarEdicaoParcelada(
        original: Lancamento,
        edicao: EdicaoDoLancamento,
        instrumento: Instrumento,
        categoria: Categoria?,
    ): ResultadoDaEdicao {
        val agora = clock.instant()
        val estabelecimento = edicao.estabelecimento?.trim()?.takeIf { it.isNotEmpty() }
        val vigencias = configuracaoCartaoRepository.listarPorInstrumento(instrumento.publicId)
        val parcelas = GeradorDeParcelas.planejar(
            valorBaseCentavos = edicao.valorCentavos,
            totalParcelas = edicao.totalParcelas,
            modo = edicao.modoParcelamento,
            dataHoraInicial = edicao.dataHora,
            instrumento = instrumento,
            vigencias = vigencias,
        )
        val primeiraPlanejada = parcelas.first()
        val edicaoPrimeira = edicao.copy(valorCentavos = primeiraPlanejada.valorCentavos, dataHora = primeiraPlanejada.dataHora)
        val primeiraBase = construirBaseAtualizada(original, edicaoPrimeira, null, instrumento, categoria, agora).copy(
            tipo = TipoLancamento.DESPESA,
            compraPaiPublicId = null,
            parcelaNumero = primeiraPlanejada.numero,
            totalParcelas = primeiraPlanejada.totalParcelas,
            valorTotalCompraCentavos = primeiraPlanejada.valorTotalCompraCentavos,
        )
        val primeiraSalva = confirmadorDeAssinatura.aoEditarLancamento(original, primeiraBase, categoria)
        val restantes = parcelas.drop(1).map { parcela -> montarParcelaFilha(original, primeiraSalva, parcela, agora) }

        lancamentoRepository.salvarTodos(listOf(primeiraSalva) + restantes)
        aprender(edicao, estabelecimento, categoria, agora)

        return ResultadoDaEdicao.Salvo(primeiraSalva)
    }

    @Suppress("LongParameterList")
    private suspend fun editarGrupoParcelado(
        original: Lancamento,
        pai: Lancamento,
        grupoAtivo: List<Lancamento>,
        edicao: EdicaoDoLancamento,
        conta: Conta?,
        instrumento: Instrumento?,
        categoria: Categoria?,
    ): ResultadoDaEdicao {
        val precisaReplanejar = edicao.totalParcelas != original.totalParcelas ||
            edicao.valorCentavos != original.valorCentavos ||
            edicao.instrumentoPublicId != original.instrumentoPublicId ||
            edicao.recalcularParcelas ||
            (original.publicId == pai.publicId && edicao.dataHora != pai.dataHora)

        return when {
            !precisaReplanejar -> atualizarMetadadosGrupoParcelado(original, pai, grupoAtivo, edicao, conta, instrumento, categoria)
            edicao.totalParcelas == 1 -> converterGrupoParaAVista(original, pai, grupoAtivo, edicao, conta, instrumento, categoria)
            else -> replanejarGrupoParcelado(original, pai, grupoAtivo, edicao, requireNotNull(instrumento), categoria)
        }
    }

    @Suppress("LongParameterList")
    private suspend fun atualizarMetadadosGrupoParcelado(
        original: Lancamento,
        pai: Lancamento,
        grupoAtivo: List<Lancamento>,
        edicao: EdicaoDoLancamento,
        conta: Conta?,
        instrumento: Instrumento?,
        categoria: Categoria?,
    ): ResultadoDaEdicao {
        val agora = clock.instant()
        val estabelecimento = edicao.estabelecimento?.trim()?.takeIf { it.isNotEmpty() }
        val atualizados = grupoAtivo.map { item ->
            val dataItem = if (item.publicId == original.publicId) edicao.dataHora else item.dataHora
            val edicaoItem = edicao.copy(valorCentavos = item.valorCentavos, dataHora = dataItem)
            val base = construirBaseAtualizada(item, edicaoItem, conta, instrumento, categoria, agora).copy(
                compraPaiPublicId = item.compraPaiPublicId,
                parcelaNumero = item.parcelaNumero,
                totalParcelas = item.totalParcelas,
                valorTotalCompraCentavos = item.valorTotalCompraCentavos,
            )
            if (item.publicId == pai.publicId) confirmadorDeAssinatura.aoEditarLancamento(pai, base, categoria) else base
        }
        lancamentoRepository.salvarTodos(atualizados)
        aprender(edicao, estabelecimento, categoria, agora)
        return ResultadoDaEdicao.Salvo(atualizados.firstOrNull { it.publicId == original.publicId } ?: atualizados.first())
    }

    @Suppress("LongParameterList")
    private suspend fun converterGrupoParaAVista(
        original: Lancamento,
        pai: Lancamento,
        grupoAtivo: List<Lancamento>,
        edicao: EdicaoDoLancamento,
        conta: Conta?,
        instrumento: Instrumento?,
        categoria: Categoria?,
    ): ResultadoDaEdicao {
        val agora = clock.instant()
        val estabelecimento = edicao.estabelecimento?.trim()?.takeIf { it.isNotEmpty() }
        val dataUnica = if (original.publicId == pai.publicId) edicao.dataHora else pai.dataHora
        val base = construirBaseAtualizada(pai, edicao.copy(dataHora = dataUnica), conta, instrumento, categoria, agora).copy(
            compraPaiPublicId = null,
            parcelaNumero = 1,
            totalParcelas = 1,
            valorTotalCompraCentavos = null,
        )
        val salvo = confirmadorDeAssinatura.aoEditarLancamento(pai, base, categoria)
        lancamentoRepository.salvar(salvo)
        val filhasIds = grupoAtivo.filter { it.publicId != pai.publicId }.map { it.publicId }
        if (filhasIds.isNotEmpty()) {
            lancamentoRepository.excluirTodos(filhasIds, agora)
        }
        aprender(edicao, estabelecimento, categoria, agora)
        return ResultadoDaEdicao.Salvo(salvo)
    }

    @Suppress("LongParameterList")
    private suspend fun replanejarGrupoParcelado(
        original: Lancamento,
        pai: Lancamento,
        grupoAtivo: List<Lancamento>,
        edicao: EdicaoDoLancamento,
        cartao: Instrumento,
        categoria: Categoria?,
    ): ResultadoDaEdicao {
        val agora = clock.instant()
        val estabelecimento = edicao.estabelecimento?.trim()?.takeIf { it.isNotEmpty() }
        val vigencias = configuracaoCartaoRepository.listarPorInstrumento(cartao.publicId)
        val dataHoraBase = if (original.publicId == pai.publicId) edicao.dataHora else pai.dataHora
        val planejadas = GeradorDeParcelas.planejar(
            valorBaseCentavos = edicao.valorCentavos,
            totalParcelas = edicao.totalParcelas,
            modo = edicao.modoParcelamento,
            dataHoraInicial = dataHoraBase,
            instrumento = cartao,
            vigencias = vigencias,
        )
        val primeiraSalva = atualizarParcelaPai(pai, planejadas.first(), edicao, cartao, categoria, agora)
        val porNumero = grupoAtivo.associateBy { it.parcelaNumero }
        val restantes = planejadas.drop(1).map { parcela ->
            atualizarOuCriarParcelaFilha(pai, primeiraSalva, porNumero[parcela.numero], parcela, agora)
        }
        val novasParcelas = listOf(primeiraSalva) + restantes
        lancamentoRepository.salvarTodos(novasParcelas)
        val excedentesIds = grupoAtivo
            .filter { it.publicId != pai.publicId && it.parcelaNumero > edicao.totalParcelas }
            .map { it.publicId }
        if (excedentesIds.isNotEmpty()) {
            lancamentoRepository.excluirTodos(excedentesIds, agora)
        }
        aprender(edicao, estabelecimento, categoria, agora)
        return ResultadoDaEdicao.Salvo(novasParcelas.firstOrNull { it.publicId == original.publicId } ?: primeiraSalva)
    }

    @Suppress("LongParameterList")
    private suspend fun atualizarParcelaPai(
        pai: Lancamento,
        primeiraPlanejada: ParcelaPlanejada,
        edicao: EdicaoDoLancamento,
        cartao: Instrumento,
        categoria: Categoria?,
        agora: Instant,
    ): Lancamento {
        val primeiraBase = construirBaseAtualizada(
            pai,
            edicao.copy(valorCentavos = primeiraPlanejada.valorCentavos, dataHora = primeiraPlanejada.dataHora),
            null,
            cartao,
            categoria,
            agora,
        ).copy(
            tipo = TipoLancamento.DESPESA,
            compraPaiPublicId = null,
            parcelaNumero = primeiraPlanejada.numero,
            totalParcelas = primeiraPlanejada.totalParcelas,
            valorTotalCompraCentavos = primeiraPlanejada.valorTotalCompraCentavos,
        )
        return confirmadorDeAssinatura.aoEditarLancamento(pai, primeiraBase, categoria)
    }

    private fun atualizarOuCriarParcelaFilha(
        pai: Lancamento,
        primeiraSalva: Lancamento,
        candidata: Lancamento?,
        parcela: ParcelaPlanejada,
        agora: Instant,
    ): Lancamento {
        val existente = candidata?.takeIf { it.publicId != pai.publicId }
            ?: return montarParcelaFilha(pai, primeiraSalva, parcela, agora)
        return existente.copy(
            contaPublicId = primeiraSalva.contaPublicId,
            instrumentoPublicId = primeiraSalva.instrumentoPublicId,
            categoriaPublicId = primeiraSalva.categoriaPublicId,
            compraPaiPublicId = pai.publicId,
            valorCentavos = parcela.valorCentavos,
            dataHora = parcela.dataHora,
            tipo = TipoLancamento.DESPESA,
            estabelecimento = primeiraSalva.estabelecimento,
            status = StatusLancamento.CONFIRMADO,
            confianca = 1.0,
            motivoPendencia = null,
            parcelaNumero = parcela.numero,
            totalParcelas = parcela.totalParcelas,
            valorTotalCompraCentavos = null,
            atualizadoEm = agora,
            estabelecimentoNormalizado = primeiraSalva.estabelecimentoNormalizado,
        )
    }

    @Suppress("LongParameterList")
    private fun construirBaseAtualizada(
        original: Lancamento,
        edicao: EdicaoDoLancamento,
        conta: Conta?,
        instrumento: Instrumento?,
        categoria: Categoria?,
        agora: Instant,
    ): Lancamento {
        val estabelecimento = edicao.estabelecimento?.trim()?.takeIf { it.isNotEmpty() }
        val contaPublicId = edicao.contaPublicId ?: conta?.publicId ?: instrumento?.contaPublicId
        val motivo = motivoReavaliado(original, contaPublicId, instrumento, categoria, estabelecimento)
        val beneficio = if (instrumento?.tipo == TipoInstrumento.VOUCHER && original.beneficio == null) {
            instrumento.beneficio
        } else {
            original.beneficio
        }
        return original.copy(
            tipo = edicao.tipo,
            valorCentavos = edicao.valorCentavos,
            contaPublicId = contaPublicId,
            instrumentoPublicId = instrumento?.publicId,
            categoriaPublicId = categoria?.publicId,
            dataHora = edicao.dataHora,
            estabelecimento = estabelecimento,
            status = statusDe(original.status, motivo),
            motivoPendencia = motivo?.name,
            confianca = confiancaDe(original, edicao.valorCentavos, estabelecimento, categoria),
            transferenciaId = null,
            tipoSemTransferencia = null,
            atualizadoEm = agora,
            estabelecimentoNormalizado = NormalizadorDeAssinatura.normalizar(estabelecimento)?.take(LIMITE_NORMALIZADO),
            beneficio = beneficio,
        )
    }

    private fun montarParcelaFilha(original: Lancamento, primeira: Lancamento, parcela: ParcelaPlanejada, agora: Instant): Lancamento =
        Lancamento(
            publicId = UUID.randomUUID().toString(),
            contaPublicId = primeira.contaPublicId,
            instrumentoPublicId = primeira.instrumentoPublicId,
            categoriaPublicId = primeira.categoriaPublicId,
            compraPaiPublicId = original.publicId,
            valorCentavos = parcela.valorCentavos,
            dataHora = parcela.dataHora,
            tipo = TipoLancamento.DESPESA,
            estabelecimento = primeira.estabelecimento,
            status = StatusLancamento.CONFIRMADO,
            origem = OrigemLancamento.MANUAL,
            instituicaoOrigem = original.instituicaoOrigem,
            confianca = 1.0,
            parcelaNumero = parcela.numero,
            totalParcelas = parcela.totalParcelas,
            valorTotalCompraCentavos = null,
            criadoEm = agora,
            atualizadoEm = agora,
            estabelecimentoNormalizado = primeira.estabelecimentoNormalizado,
        )

    @Suppress("LongParameterList")
    private suspend fun editarTransferencia(
        original: Lancamento,
        edicao: EdicaoDoLancamento,
        contaPublicId: String?,
        instrumento: Instrumento?,
        destinoContaPublicId: String?,
        destino: Instrumento?,
    ): ResultadoDaEdicao {
        val agora = clock.instant()
        val transferenciaId = original.transferenciaId ?: UUID.randomUUID().toString()
        val parceiro = lancamentoRepository.observeLancamentos().first()
            .firstOrNull { it.transferenciaId == transferenciaId && it.publicId != original.publicId }
        val lancamento = original.atualizarParaTransferencia(edicao, contaPublicId, instrumento, transferenciaId, agora)
        val par = parceiro?.atualizarParaTransferencia(edicao, destinoContaPublicId, destino, transferenciaId, agora)
            ?: novoPar(
                edicao = edicao,
                destinoContaPublicId = destinoContaPublicId,
                destino = destino,
                transferenciaId = transferenciaId,
                direcao = original.direcaoDaTransferencia()?.direcaoOposta,
                agora = agora,
            )
        lancamentoRepository.salvar(lancamento)
        lancamentoRepository.salvar(par)
        return ResultadoDaEdicao.Salvo(lancamento = lancamento, par = par)
    }

    private fun Lancamento.atualizarParaTransferencia(
        edicao: EdicaoDoLancamento,
        novaContaPublicId: String?,
        novoInstrumento: Instrumento?,
        transferenciaId: String,
        agora: Instant,
    ): Lancamento = copy(
        tipo = TipoLancamento.TRANSFERENCIA,
        tipoSemTransferencia = direcaoDaTransferencia(),
        valorCentavos = edicao.valorCentavos,
        dataHora = edicao.dataHora,
        contaPublicId = novaContaPublicId ?: contaPublicId,
        instrumentoPublicId = novoInstrumento?.publicId,
        transferenciaId = transferenciaId,
        status = transferenciaResolvida(status, motivoPendencia),
        motivoPendencia = motivoDaTransferencia(status, motivoPendencia),
        atualizadoEm = agora,
    )

    @Suppress("LongParameterList")
    private fun novoPar(
        edicao: EdicaoDoLancamento,
        destinoContaPublicId: String?,
        destino: Instrumento?,
        transferenciaId: String,
        direcao: TipoLancamento?,
        agora: Instant,
    ): Lancamento = Lancamento(
        publicId = UUID.randomUUID().toString(),
        contaPublicId = destinoContaPublicId ?: destino?.contaPublicId,
        instrumentoPublicId = destino?.publicId,
        transferenciaId = transferenciaId,
        valorCentavos = edicao.valorCentavos,
        dataHora = edicao.dataHora,
        tipo = TipoLancamento.TRANSFERENCIA,
        tipoSemTransferencia = direcao,
        status = StatusLancamento.CONFIRMADO,
        origem = OrigemLancamento.MANUAL,
        confianca = 1.0,
        criadoEm = agora,
        atualizadoEm = agora,
    )

    private fun Lancamento.direcaoDaTransferencia(): TipoLancamento? = tipoSemTransferencia ?: tipo.direcaoDaTransferencia

    private fun transferenciaResolvida(status: StatusLancamento, motivo: String?): StatusLancamento =
        if (status == StatusLancamento.PENDENTE && motivo == MotivoPendencia.TRANSFERENCIA_AMBIGUA.name) {
            StatusLancamento.CONFIRMADO
        } else {
            status
        }

    private fun motivoDaTransferencia(status: StatusLancamento, motivo: String?): String? =
        if (status == StatusLancamento.PENDENTE && motivo == MotivoPendencia.TRANSFERENCIA_AMBIGUA.name) null else motivo

    private fun motivoReavaliado(
        original: Lancamento,
        contaPublicId: String?,
        instrumento: Instrumento?,
        categoria: Categoria?,
        estabelecimento: String?,
    ): MotivoPendencia? = when {
        original.status == StatusLancamento.CONFIRMADO -> null
        original.motivoPendencia == MotivoPendencia.DIVERGENCIA_RECARGA.name -> MotivoPendencia.DIVERGENCIA_RECARGA
        contaPublicId == null && instrumento == null -> motivoDeVinculo(original.motivoPendencia)
        instrumento == null && original.motivoPendencia == MotivoPendencia.BENEFICIO_AMBIGUO.name -> MotivoPendencia.BENEFICIO_AMBIGUO
        original.motivoPendencia == MotivoPendencia.MOEDA_ESTRANGEIRA.name -> MotivoPendencia.MOEDA_ESTRANGEIRA
        original.motivoPendencia == MotivoPendencia.POSSIVEL_DUPLICATA.name -> MotivoPendencia.POSSIVEL_DUPLICATA
        estabelecimento.isNullOrBlank() -> MotivoPendencia.CAMPOS_INCOMPLETOS
        categoria == null -> MotivoPendencia.CATEGORIA_DESCONHECIDA
        else -> null
    }

    private fun motivoDeVinculo(motivo: String?): MotivoPendencia = when (motivo) {
        MotivoPendencia.CONTA_NAO_ENCONTRADA.name -> MotivoPendencia.CONTA_NAO_ENCONTRADA
        MotivoPendencia.CONTA_AMBIGUA.name -> MotivoPendencia.CONTA_AMBIGUA
        MotivoPendencia.INSTRUMENTO_AMBIGUO.name -> MotivoPendencia.INSTRUMENTO_AMBIGUO
        MotivoPendencia.BENEFICIO_AMBIGUO.name -> MotivoPendencia.BENEFICIO_AMBIGUO
        else -> MotivoPendencia.INSTRUMENTO_NAO_ENCONTRADO
    }

    private fun statusDe(original: StatusLancamento, motivo: MotivoPendencia?): StatusLancamento =
        if (original == StatusLancamento.CONFIRMADO || motivo == null) StatusLancamento.CONFIRMADO else StatusLancamento.PENDENTE

    private fun confiancaDe(original: Lancamento, valorCentavos: Long, estabelecimento: String?, categoria: Categoria?): Double =
        if (original.origem == OrigemLancamento.NOTIFICACAO) {
            ConfiancaDaLeitura.calcular(valorCentavos, estabelecimento, categoria)
        } else {
            original.confianca
        }

    private suspend fun aprender(edicao: EdicaoDoLancamento, estabelecimento: String?, categoria: Categoria?, agora: Instant) {
        if (!edicao.aplicarCategoriaATodos || estabelecimento == null || categoria == null) {
            return
        }

        categoriaAprendida.aprender(estabelecimento, categoria.publicId, agora)
    }

    private companion object {
        const val LIMITE_NORMALIZADO = 200
    }
}

private object SemContasEdicao : ContaRepository {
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

private object SemConfiguracaoCartaoNaEdicao : ConfiguracaoCartaoRepository {
    override fun observePorInstrumento(instrumentoPublicId: String): Flow<List<VigenciaDeCartao>> = emptyFlow()

    override suspend fun listarPorInstrumento(instrumentoPublicId: String): List<VigenciaDeCartao> = emptyList()

    override suspend fun listarAtivas(): List<VigenciaDeCartao> = emptyList()
}
