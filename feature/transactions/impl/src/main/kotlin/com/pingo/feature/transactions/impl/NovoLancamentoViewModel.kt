package com.pingo.feature.transactions.impl

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pingo.core.data.CategoriaRepository
import com.pingo.core.data.ContaRepository
import com.pingo.core.data.InstrumentoRepository
import com.pingo.core.data.RegraCategoriaRepository
import com.pingo.core.data.categoria.CategorizadorAutomatico
import com.pingo.core.data.manual.CampoDeLancamentoManual
import com.pingo.core.data.manual.NovoLancamentoManual
import com.pingo.core.data.manual.RegistrarLancamentoManual
import com.pingo.core.data.manual.ResultadoLancamentoManual
import com.pingo.core.model.Categoria
import com.pingo.core.model.Conta
import com.pingo.core.model.EstabelecimentoNormalizado
import com.pingo.core.model.Instrumento
import com.pingo.core.model.TipoCategoria
import com.pingo.core.model.TipoConta
import com.pingo.core.model.TipoInstrumento
import com.pingo.core.model.TipoLancamento
import com.pingo.core.model.fatura.GeradorDeParcelas
import com.pingo.core.model.fatura.ModoParcelamento
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject

@Suppress("LongParameterList", "TooManyFunctions")
@HiltViewModel
class NovoLancamentoViewModel @Inject constructor(
    contaRepository: ContaRepository,
    instrumentoRepository: InstrumentoRepository,
    categoriaRepository: CategoriaRepository,
    regraCategoriaRepository: RegraCategoriaRepository,
    private val registrarLancamentoManual: RegistrarLancamentoManual,
    private val clock: Clock,
) : ViewModel() {
    private val consultas = ConsultasDeNovoLancamento(categoriaRepository, regraCategoriaRepository)
    private val controle = MutableStateFlow(ControleDoNovoLancamento())
    private val dados = MutableStateFlow(BaseDoNovoLancamento())
    private val mutableUiState = MutableStateFlow(NovoLancamentoUiState())

    val uiState: StateFlow<NovoLancamentoUiState> = mutableUiState.asStateFlow()

    private var inicializado = false
    private var sugestaoEmAndamento: Job? = null

    init {
        viewModelScope.launch {
            combine(
                contaRepository.observeContasAtivas(),
                instrumentoRepository.observeInstrumentosAtivos(),
                categoriaRepository.observeEscolhiveis(),
            ) { contas, instrumentos, categorias ->
                BaseDoNovoLancamento(carregado = true, contas = contas, instrumentos = instrumentos, categorias = categorias)
            }.collect(::aplicarBase)
        }
        viewModelScope.launch {
            controle.collect { recompor() }
        }
    }

    fun onEvent(evento: NovoLancamentoEvent) {
        if (!tratarValores(evento) && !tratarSelecoes(evento)) {
            tratarNavegacaoESalvamento(evento)
        }
    }

    private fun tratarValores(evento: NovoLancamentoEvent): Boolean {
        var tratado = true
        when (evento) {
            is NovoLancamentoEvent.TipoSelecionado -> selecionarTipo(evento.tipo)
            is NovoLancamentoEvent.DigitoPressionado -> digitar(evento.digito)
            NovoLancamentoEvent.ApagarPressionado -> apagar()
            is NovoLancamentoEvent.EstabelecimentoAlterado -> alterarEstabelecimento(evento.texto)
            else -> tratado = false
        }
        return tratado
    }

    private fun tratarSelecoes(evento: NovoLancamentoEvent): Boolean {
        var tratado = true
        when (evento) {
            is NovoLancamentoEvent.SelecionarConta -> selecionarConta(evento.publicId)
            is NovoLancamentoEvent.SelecionarFormaPagamento -> selecionarFormaPagamento(evento.instrumentoPublicId)
            is NovoLancamentoEvent.SelecionarContaReceita -> selecionarContaReceita(evento.opcaoId)
            is NovoLancamentoEvent.SelecionarInstrumento -> selecionarInstrumento(evento.publicId)
            is NovoLancamentoEvent.SelecionarCategoria -> selecionarCategoria(evento.publicId)
            is NovoLancamentoEvent.SelecionarParcelas -> selecionarParcelas(evento.totalParcelas)
            is NovoLancamentoEvent.SelecionarModoParcelamento -> selecionarModoParcelamento(evento.modo)
            else -> tratado = false
        }
        return tratado
    }

    private fun tratarNavegacaoESalvamento(evento: NovoLancamentoEvent) {
        when (evento) {
            is NovoLancamentoEvent.AbrirPainel -> controle.update { it.copy(painel = evento.painel, erros = emptySet()) }
            NovoLancamentoEvent.FecharPainel -> controle.update { it.copy(painel = null) }
            NovoLancamentoEvent.AbrirCalendario -> controle.update { it.copy(calendarioVisivel = true) }
            NovoLancamentoEvent.FecharCalendario -> controle.update { it.copy(calendarioVisivel = false) }
            is NovoLancamentoEvent.SelecionarData -> selecionarData(evento.data)
            NovoLancamentoEvent.Salvar -> salvar()
            else -> Unit
        }
    }

    private suspend fun aplicarBase(base: BaseDoNovoLancamento) {
        dados.value = base

        if (!inicializado) {
            inicializado = true
            val instrumentoId = registrarLancamentoManual.ultimoInstrumentoUsado()
            val contaDoInst = instrumentoId?.let { id -> base.instrumentos.firstOrNull { it.publicId == id }?.contaPublicId }
            val contaId = registrarLancamentoManual.ultimaContaUsada() ?: contaDoInst
            val instParaConta = instrumentoId?.takeIf { id ->
                base.instrumentos.firstOrNull { it.publicId == id }?.contaPublicId == contaId
            }
            controle.update {
                it.copy(
                    data = LocalDate.now(clock),
                    contaPublicId = contaId,
                    instrumentoPublicId = instParaConta,
                )
            }
        }

        recompor()
    }

    private fun recompor() {
        mutableUiState.value = construirUiStateDoNovoLancamento(
            base = dados.value,
            atual = controle.value,
            hoje = LocalDate.now(clock),
        )
    }

    private fun selecionarTipo(tipo: TipoDoLancamentoManual) {
        if (controle.value.tipo == tipo) {
            return
        }

        val manterParcelas = tipo == TipoDoLancamentoManual.DESPESA
        controle.update { atual ->
            val instAtual = dados.value.instrumentosAtivos().firstOrNull { it.publicId == atual.instrumentoPublicId }
            val novoInstId = when (tipo) {
                TipoDoLancamentoManual.TRANSFERENCIA -> null
                TipoDoLancamentoManual.RECEITA -> instAtual?.takeIf { it.tipo == TipoInstrumento.VOUCHER }?.publicId
                TipoDoLancamentoManual.DESPESA -> atual.instrumentoPublicId
            }
            val contaResolvida = atual.contaPublicId ?: instAtual?.contaPublicId
            atual.copy(
                tipo = tipo,
                contaPublicId = contaResolvida,
                instrumentoPublicId = novoInstId,
                categoriaPublicId = null,
                categoriaSugerida = false,
                categoriaEscolhidaManualmente = false,
                totalParcelas = if (manterParcelas) atual.totalParcelas else 1,
                modoParcelamento = if (manterParcelas) atual.modoParcelamento else ModoParcelamento.VALOR_TOTAL,
                painel = null,
                erros = emptySet(),
            )
        }
        atualizarSugestao()
    }

    private fun digitar(digito: Int) {
        val atual = controle.value
        if (atual.salvando || atual.salvo || digito !in 0..9) {
            return
        }

        val valor = atual.valorCentavos * 10 + digito
        if (valor > VALOR_MAXIMO_CENTAVOS) {
            return
        }

        controle.update { it.copy(valorCentavos = valor, erros = emptySet()) }
    }

    private fun apagar() {
        if (controle.value.salvando || controle.value.salvo) {
            return
        }

        controle.update { it.copy(valorCentavos = it.valorCentavos / 10, erros = emptySet()) }
    }

    private fun alterarEstabelecimento(texto: String) {
        if (controle.value.salvando || controle.value.salvo) {
            return
        }

        controle.update { it.copy(estabelecimento = texto, erros = emptySet()) }
        atualizarSugestao()
    }

    private fun atualizarSugestao() {
        sugestaoEmAndamento?.cancel()
        val atual = controle.value
        val tipoCategoria = tipoDaCategoria(atual.tipo)

        if (tipoCategoria == null || atual.categoriaEscolhidaManualmente || atual.estabelecimento.isBlank()) {
            limparSugestao()
            return
        }

        val estabelecimento = atual.estabelecimento
        sugestaoEmAndamento = viewModelScope.launch {
            val categoria = consultas.sugerir(estabelecimento, tipoCategoria)
            val depois = controle.value
            if (depois.estabelecimento != estabelecimento || depois.tipo != atual.tipo || depois.categoriaEscolhidaManualmente) {
                return@launch
            }

            if (categoria != null) {
                controle.update { it.copy(categoriaPublicId = categoria.publicId, categoriaSugerida = true) }
            } else {
                limparSugestao()
            }
        }
    }

    private fun limparSugestao() {
        controle.update { estado ->
            if (estado.categoriaSugerida) {
                estado.copy(categoriaPublicId = null, categoriaSugerida = false)
            } else {
                estado.copy(categoriaSugerida = false)
            }
        }
    }

    private fun selecionarConta(publicId: String) {
        if (controle.value.painel == PainelDoNovoLancamento.DESTINO) {
            controle.update { it.copy(destinoPublicId = publicId, painel = null, erros = emptySet()) }
            return
        }
        val conta = dados.value.contasAtivas().firstOrNull { it.publicId == publicId }
        val instDoBanco = dados.value.instrumentosAtivos().filter { it.contaPublicId == publicId }
        val novoInstrumentoId = if (conta?.tipo == TipoConta.BENEFICIO) {
            instDoBanco.firstOrNull()?.publicId
        } else {
            null
        }
        controle.update {
            it.copy(
                contaPublicId = publicId,
                instrumentoPublicId = novoInstrumentoId,
                totalParcelas = 1,
                modoParcelamento = ModoParcelamento.VALOR_TOTAL,
                painel = null,
                erros = emptySet(),
            )
        }
    }

    private fun selecionarFormaPagamento(instrumentoPublicId: String?) {
        val selecionado = instrumentoPublicId?.let { id ->
            dados.value.instrumentosAtivos().firstOrNull { it.publicId == id }
        }
        val ehCredito = selecionado?.tipo == TipoInstrumento.CREDITO
        controle.update {
            it.copy(
                contaPublicId = selecionado?.contaPublicId ?: it.contaPublicId,
                instrumentoPublicId = instrumentoPublicId,
                totalParcelas = if (ehCredito) it.totalParcelas else 1,
                modoParcelamento = if (ehCredito) it.modoParcelamento else ModoParcelamento.VALOR_TOTAL,
                erros = emptySet(),
            )
        }
    }

    private fun selecionarContaReceita(opcaoId: String) {
        val opcoes = opcoesDeReceitaPara(dados.value.contasAtivas(), dados.value.instrumentosAtivos())
        val escolhida = opcoes.firstOrNull { it.publicId == opcaoId } ?: return
        controle.update {
            it.copy(
                contaPublicId = escolhida.contaPublicId,
                instrumentoPublicId = escolhida.instrumentoPublicId,
                painel = null,
                erros = emptySet(),
            )
        }
    }

    private fun selecionarInstrumento(publicId: String) {
        if (controle.value.painel == PainelDoNovoLancamento.DESTINO) {
            controle.update { it.copy(destinoPublicId = publicId, painel = null, erros = emptySet()) }
        } else {
            val selecionado = dados.value.instrumentosAtivos().firstOrNull { it.publicId == publicId }
            val ehCredito = selecionado?.tipo == TipoInstrumento.CREDITO
            controle.update {
                it.copy(
                    contaPublicId = selecionado?.contaPublicId ?: it.contaPublicId,
                    instrumentoPublicId = publicId,
                    totalParcelas = if (ehCredito) it.totalParcelas else 1,
                    modoParcelamento = if (ehCredito) it.modoParcelamento else ModoParcelamento.VALOR_TOTAL,
                    painel = null,
                    erros = emptySet(),
                )
            }
        }
    }

    private fun selecionarParcelas(totalParcelas: Int) {
        val validado = totalParcelas.coerceIn(GeradorDeParcelas.MIN_PARCELAS, GeradorDeParcelas.MAX_PARCELAS)
        controle.update { it.copy(totalParcelas = validado, erros = emptySet()) }
    }

    private fun selecionarModoParcelamento(modo: ModoParcelamento) {
        controle.update { it.copy(modoParcelamento = modo, erros = emptySet()) }
    }

    private fun selecionarCategoria(publicId: String) {
        sugestaoEmAndamento?.cancel()
        controle.update {
            it.copy(
                categoriaPublicId = publicId,
                categoriaSugerida = false,
                categoriaEscolhidaManualmente = true,
                painel = null,
                erros = emptySet(),
            )
        }
    }

    private fun selecionarData(data: LocalDate) {
        controle.update { it.copy(data = data, calendarioVisivel = false, erros = emptySet()) }
    }

    private fun salvar() {
        val atual = controle.value
        if (atual.salvando || atual.salvo || !dados.value.carregado) {
            return
        }

        controle.update { it.copy(salvando = true, erros = emptySet()) }
        viewModelScope.launch {
            when (val resultado = registrarLancamentoManual.registrar(entradaDe(atual))) {
                is ResultadoLancamentoManual.Invalido -> controle.update { it.copy(salvando = false, erros = resultado.campos) }
                is ResultadoLancamentoManual.Salvo -> controle.update { it.copy(salvando = false, salvo = true) }
            }
        }
    }

    private fun entradaDe(atual: ControleDoNovoLancamento): NovoLancamentoManual {
        val instrumento = atual.instrumentoPublicId?.let { id ->
            dados.value.instrumentosAtivos().firstOrNull { it.publicId == id }
        }
        val contaId = atual.contaPublicId ?: instrumento?.contaPublicId
        val ehTransferencia = atual.tipo == TipoDoLancamentoManual.TRANSFERENCIA
        val instrumentoIdEfetivo = if (ehTransferencia) null else atual.instrumentoPublicId
        val podeParcelar = atual.tipo == TipoDoLancamentoManual.DESPESA && instrumento?.tipo == TipoInstrumento.CREDITO

        return NovoLancamentoManual(
            tipo = tipoLancamento(atual.tipo),
            valorCentavos = atual.valorCentavos,
            contaPublicId = contaId,
            instrumentoPublicId = instrumentoIdEfetivo,
            destinoPublicId = atual.destinoPublicId,
            categoriaPublicId = atual.categoriaPublicId,
            dataHora = dataHoraDe(atual.data),
            estabelecimento = atual.estabelecimento,
            totalParcelas = if (podeParcelar) atual.totalParcelas else 1,
            modoParcelamento = atual.modoParcelamento,
        )
    }

    private fun dataHoraDe(data: LocalDate): Instant {
        val agora = clock.instant().atZone(clock.zone)

        return data.atTime(agora.toLocalTime()).atZone(clock.zone).toInstant()
    }

    private fun tipoLancamento(tipo: TipoDoLancamentoManual): TipoLancamento = when (tipo) {
        TipoDoLancamentoManual.DESPESA -> TipoLancamento.DESPESA
        TipoDoLancamentoManual.RECEITA -> TipoLancamento.RECEITA
        TipoDoLancamentoManual.TRANSFERENCIA -> TipoLancamento.TRANSFERENCIA
    }

    private companion object {
        const val VALOR_MAXIMO_CENTAVOS = 999_999_999_999L
    }
}

private fun opcoesDeCategoria(categorias: List<Categoria>, tipo: TipoDoLancamentoManual): List<OpcaoDeCategoria> {
    val desejado = tipoDaCategoria(tipo) ?: return emptyList()

    return categorias.filter { it.tipo == desejado }.map { OpcaoDeCategoria(it.publicId, it.nome) }
}

private fun tipoDaCategoria(tipo: TipoDoLancamentoManual): TipoCategoria? = when (tipo) {
    TipoDoLancamentoManual.DESPESA -> TipoCategoria.DESPESA
    TipoDoLancamentoManual.RECEITA -> TipoCategoria.RECEITA
    TipoDoLancamentoManual.TRANSFERENCIA -> null
}

private data class ControleDoNovoLancamento(
    val tipo: TipoDoLancamentoManual = TipoDoLancamentoManual.DESPESA,
    val valorCentavos: Long = 0,
    val contaPublicId: String? = null,
    val instrumentoPublicId: String? = null,
    val destinoPublicId: String? = null,
    val categoriaPublicId: String? = null,
    val categoriaSugerida: Boolean = false,
    val categoriaEscolhidaManualmente: Boolean = false,
    val data: LocalDate = LocalDate.MIN,
    val estabelecimento: String = "",
    val totalParcelas: Int = 1,
    val modoParcelamento: ModoParcelamento = ModoParcelamento.VALOR_TOTAL,
    val painel: PainelDoNovoLancamento? = null,
    val calendarioVisivel: Boolean = false,
    val erros: Set<CampoDeLancamentoManual> = emptySet(),
    val salvando: Boolean = false,
    val salvo: Boolean = false,
)

private data class BaseDoNovoLancamento(
    val carregado: Boolean = false,
    val contas: List<Conta> = emptyList(),
    val instrumentos: List<Instrumento> = emptyList(),
    val categorias: List<Categoria> = emptyList(),
) {
    fun contasAtivas(): List<Conta> = contas.filter { conta -> conta.excluidoEm == null && !conta.arquivada }

    fun instrumentosAtivos(): List<Instrumento> {
        val contasAtivasIds = contasAtivas().map { it.publicId }.toSet()

        return instrumentos.filter { instrumento ->
            instrumento.excluidoEm == null && !instrumento.arquivado && instrumento.contaPublicId in contasAtivasIds
        }
    }
}

private fun construirUiStateDoNovoLancamento(
    base: BaseDoNovoLancamento,
    atual: ControleDoNovoLancamento,
    hoje: LocalDate,
): NovoLancamentoUiState = construirUiStateVinculosNovo(base, atual, hoje).copy(
    data = atual.data,
    hoje = hoje,
    estabelecimento = atual.estabelecimento,
    painel = atual.painel,
    calendarioVisivel = atual.calendarioVisivel,
    erros = atual.erros,
    salvando = atual.salvando,
    salvo = atual.salvo,
)

private fun construirUiStateVinculosNovo(
    base: BaseDoNovoLancamento,
    atual: ControleDoNovoLancamento,
    hoje: LocalDate,
): NovoLancamentoUiState {
    val contasAtivas = base.contasAtivas()
    val instrumentosAtivos = base.instrumentosAtivos()
    val opcoes = montarOpcoesNovoLancamento(base, atual, contasAtivas, instrumentosAtivos)
    val instrumento = opcoes.instrumentos.firstOrNull { it.publicId == atual.instrumentoPublicId }
    val podeParcelar =
        atual.tipo == TipoDoLancamentoManual.DESPESA && (opcoes.formaSelecionada?.ehCredito ?: (instrumento?.ehCredito == true))
    val categoria = opcoes.categorias.firstOrNull { it.publicId == atual.categoriaPublicId }
    return NovoLancamentoUiState(
        carregando = !base.carregado,
        tipo = atual.tipo,
        valorCentavos = atual.valorCentavos,
        conta = opcoes.contas.firstOrNull { it.publicId == atual.contaPublicId },
        instrumento = instrumento,
        formaPagamento = opcoes.formaSelecionada,
        opcaoReceitaSelecionada = selecaoReceita(atual, opcoes.opcoesReceita),
        destino = opcoes.instrumentos.firstOrNull { it.publicId == atual.destinoPublicId },
        destinoConta = opcoes.contas.firstOrNull { it.publicId == atual.destinoPublicId },
        categoria = categoria,
        categoriaSugerida = atual.categoriaSugerida && categoria != null,
        hoje = hoje,
        totalParcelas = if (podeParcelar) atual.totalParcelas else 1,
        modoParcelamento = atual.modoParcelamento,
        contas = opcoes.contas,
        formasPagamento = opcoes.formasPagamento,
        opcoesReceita = opcoes.opcoesReceita,
        instrumentos = opcoes.instrumentos,
        categorias = opcoes.categorias,
    )
}

private data class OpcoesMontadasNovoLancamento(
    val contas: List<OpcaoDeConta>,
    val instrumentos: List<OpcaoDeInstrumento>,
    val formasPagamento: List<OpcaoFormaPagamento>,
    val formaSelecionada: OpcaoFormaPagamento?,
    val opcoesReceita: List<OpcaoReceita>,
    val categorias: List<OpcaoDeCategoria>,
)

private fun montarOpcoesNovoLancamento(
    base: BaseDoNovoLancamento,
    atual: ControleDoNovoLancamento,
    contasAtivas: List<Conta>,
    instrumentosAtivos: List<Instrumento>,
): OpcoesMontadasNovoLancamento {
    val instrumentos = instrumentosAtivos.map {
        OpcaoDeInstrumento(it.publicId, rotuloDoInstrumentoDoLancamento(base.contas, it), it.tipo == TipoInstrumento.CREDITO)
    }
    val formas = formasPagamentoParaConta(contasAtivas.firstOrNull { it.publicId == atual.contaPublicId }, instrumentosAtivos)
    val formaSelecionada = if (atual.tipo == TipoDoLancamentoManual.DESPESA) {
        formas.firstOrNull { it.instrumentoPublicId == atual.instrumentoPublicId } ?: formas.firstOrNull()
    } else {
        null
    }
    return OpcoesMontadasNovoLancamento(
        contas = opcoesDeContaAtivas(contasAtivas),
        instrumentos = instrumentos,
        formasPagamento = formas,
        formaSelecionada = formaSelecionada,
        opcoesReceita = opcoesDeReceitaPara(contasAtivas, instrumentosAtivos),
        categorias = opcoesDeCategoria(base.categorias, atual.tipo),
    )
}

private fun selecaoReceita(atual: ControleDoNovoLancamento, opcoesReceita: List<OpcaoReceita>): OpcaoReceita? =
    if (atual.tipo == TipoDoLancamentoManual.RECEITA) {
        opcoesReceita.firstOrNull {
            it.contaPublicId == atual.contaPublicId && it.instrumentoPublicId == atual.instrumentoPublicId
        } ?: opcoesReceita.firstOrNull { it.contaPublicId == atual.contaPublicId }
    } else {
        null
    }

internal fun rotuloDoInstrumentoDoLancamento(contas: List<Conta>, instrumento: Instrumento): String {
    val conta = contas.firstOrNull { it.publicId == instrumento.contaPublicId }
    val tipo = when (instrumento.tipo) {
        TipoInstrumento.CREDITO -> "crédito"
        TipoInstrumento.DEBITO -> "débito"
        TipoInstrumento.VOUCHER -> instrumento.beneficio?.name ?: "voucher"
    }
    val digitos = instrumento.ultimosDigitos?.let { " $it" }.orEmpty()

    return "${conta?.apelido ?: instrumento.apelido} · $tipo$digitos"
}

internal class ConsultasDeNovoLancamento(
    private val categoriaRepository: CategoriaRepository,
    private val regraCategoriaRepository: RegraCategoriaRepository,
) {
    private val categorizador = CategorizadorAutomatico(categoriaRepository)

    suspend fun sugerir(estabelecimentoBruto: String, tipo: TipoCategoria): Categoria? {
        val estabelecimento = EstabelecimentoNormalizado.de(estabelecimentoBruto) ?: return null
        val regra = regraCategoriaRepository.buscarPorEstabelecimento(estabelecimento)
        val aprendida = regra?.let { encontrada ->
            categoriaRepository.buscar(encontrada.categoriaPublicId)?.takeIf { it.podeSerEscolhida && it.tipo == tipo }
        }

        return aprendida ?: categorizador.sugerir(estabelecimentoBruto, tipo)
    }
}
