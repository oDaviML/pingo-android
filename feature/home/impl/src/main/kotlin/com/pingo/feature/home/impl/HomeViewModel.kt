package com.pingo.feature.home.impl

import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pingo.core.data.CategoriaRepository
import com.pingo.core.data.ContaRepository
import com.pingo.core.data.InstrumentoRepository
import com.pingo.core.data.LancamentoRepository
import com.pingo.core.data.projecao.InicioFinanceiroProjection
import com.pingo.core.data.projecao.RecorrenciasProjection
import com.pingo.core.datastore.MotivoParada
import com.pingo.core.model.Categoria
import com.pingo.core.model.Conta
import com.pingo.core.model.Instrumento
import com.pingo.core.model.Lancamento
import com.pingo.core.model.organizacao.EstadoBlocoFinanceiro
import com.pingo.core.model.organizacao.FaturaAbertaInicio
import com.pingo.core.model.organizacao.SaldoVoucherInicio
import com.pingo.core.model.recorrencia.CentralRecorrencias
import com.pingo.core.model.recorrencia.DetalheRecorrenciaCompleto
import com.pingo.core.model.recorrencia.ProximaRecorrenciaInicio
import com.pingo.core.model.recorrencia.ResumoCentralRecorrencias
import com.pingo.core.network.update.AtualizacaoDisponivel
import com.pingo.core.network.update.ControladorDeAtualizacaoApp
import com.pingo.core.network.update.EstadoAtualizacaoDoApp
import com.pingo.core.notifications.AcessoNotificacoes
import com.pingo.core.notifications.DiagnosticoDaCaptura
import com.pingo.core.notifications.SaudeDaCaptura
import com.pingo.core.notifications.SituacaoDaCaptura
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import java.io.File
import java.time.Clock
import java.time.YearMonth
import javax.inject.Inject

@Suppress("LongParameterList", "TooManyFunctions")
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val acessoNotificacoes: AcessoNotificacoes,
    private val saudeDaCaptura: SaudeDaCaptura,
    lancamentoRepository: LancamentoRepository,
    contaRepository: ContaRepository,
    instrumentoRepository: InstrumentoRepository,
    categoriaRepository: CategoriaRepository,
    private val inicioFinanceiroProjection: InicioFinanceiroProjection,
    private val recorrenciasProjection: RecorrenciasProjection,
    private val controladorDeAtualizacao: ControladorDeAtualizacaoApp,
    private val clock: Clock,
) : ViewModel() {
    @Suppress("LongParameterList")
    constructor(
        acessoNotificacoes: AcessoNotificacoes,
        saudeDaCaptura: SaudeDaCaptura,
        lancamentoRepository: LancamentoRepository,
        contaRepository: ContaRepository,
        instrumentoRepository: InstrumentoRepository,
        categoriaRepository: CategoriaRepository,
        inicioFinanceiroProjection: InicioFinanceiroProjection,
        clock: Clock,
    ) : this(
        acessoNotificacoes = acessoNotificacoes,
        saudeDaCaptura = saudeDaCaptura,
        lancamentoRepository = lancamentoRepository,
        contaRepository = contaRepository,
        instrumentoRepository = instrumentoRepository,
        categoriaRepository = categoriaRepository,
        inicioFinanceiroProjection = inicioFinanceiroProjection,
        recorrenciasProjection = RecorrenciasProjectionVazia,
        controladorDeAtualizacao = ControladorDeAtualizacaoSemOperacao,
        clock = clock,
    )

    @Suppress("LongParameterList")
    constructor(
        acessoNotificacoes: AcessoNotificacoes,
        saudeDaCaptura: SaudeDaCaptura,
        lancamentoRepository: LancamentoRepository,
        contaRepository: ContaRepository,
        instrumentoRepository: InstrumentoRepository,
        categoriaRepository: CategoriaRepository,
        inicioFinanceiroProjection: InicioFinanceiroProjection,
        controladorDeAtualizacao: ControladorDeAtualizacaoApp,
        clock: Clock,
    ) : this(
        acessoNotificacoes = acessoNotificacoes,
        saudeDaCaptura = saudeDaCaptura,
        lancamentoRepository = lancamentoRepository,
        contaRepository = contaRepository,
        instrumentoRepository = instrumentoRepository,
        categoriaRepository = categoriaRepository,
        inicioFinanceiroProjection = inicioFinanceiroProjection,
        recorrenciasProjection = RecorrenciasProjectionVazia,
        controladorDeAtualizacao = controladorDeAtualizacao,
        clock = clock,
    )

    @Suppress("LongParameterList")
    constructor(
        acessoNotificacoes: AcessoNotificacoes,
        saudeDaCaptura: SaudeDaCaptura,
        lancamentoRepository: LancamentoRepository,
        contaRepository: ContaRepository,
        instrumentoRepository: InstrumentoRepository,
        categoriaRepository: CategoriaRepository,
        clock: Clock,
    ) : this(
        acessoNotificacoes = acessoNotificacoes,
        saudeDaCaptura = saudeDaCaptura,
        lancamentoRepository = lancamentoRepository,
        contaRepository = contaRepository,
        instrumentoRepository = instrumentoRepository,
        categoriaRepository = categoriaRepository,
        inicioFinanceiroProjection = InicioFinanceiroProjectionVazia,
        recorrenciasProjection = RecorrenciasProjectionVazia,
        controladorDeAtualizacao = ControladorDeAtualizacaoSemOperacao,
        clock = clock,
    )

    private val dados = MutableStateFlow(BaseDoInicio())
    private val mes = MutableStateFlow(mesAtual())
    private val faturasAbertas = MutableStateFlow<EstadoBlocoFinanceiro<List<FaturaAbertaInicio>>>(EstadoBlocoFinanceiro.Carregando)
    private val saldosVoucher = MutableStateFlow<EstadoBlocoFinanceiro<List<SaldoVoucherInicio>>>(EstadoBlocoFinanceiro.Carregando)
    private val proximasRecorrencias = MutableStateFlow<List<ProximaRecorrenciaInicio>>(emptyList())
    private var mostrarSheetAtualizacao = false
    private var versaoAutoAberta: String? = null
    private var estadoAtualizacao: EstadoAtualizacaoDoApp = controladorDeAtualizacao.estado.value
    private var capturaAutomatica = acessoNotificacoes.concedido()
    private var situacao = if (capturaAutomatica) SituacaoDaCaptura.ATIVA else SituacaoDaCaptura.PARADA
    private var motivo = if (capturaAutomatica) null else MotivoParada.PERMISSAO_REVOGADA
    private var semLeituraHa48h = false
    private val mutableUiState = MutableStateFlow(
        HomeUiState(
            capturaAutomatica = capturaAutomatica,
            situacao = situacao,
            motivo = motivo,
        ),
    )

    val uiState: StateFlow<HomeUiState> = mutableUiState.asStateFlow()

    init {
        recompor()
        viewModelScope.launch {
            combine(
                lancamentoRepository.observeLancamentos(),
                contaRepository.observeContas(),
                instrumentoRepository.observeInstrumentos(),
                categoriaRepository.observeCategorias(),
            ) { lancamentos, contas, instrumentos, categorias ->
                BaseDoInicio(
                    carregado = true,
                    lancamentos = lancamentos,
                    contas = contas,
                    instrumentos = instrumentos,
                    categorias = categorias,
                )
            }.collect { base ->
                dados.value = base
                recompor()
            }
        }
        viewModelScope.launch {
            saudeDaCaptura.observar().collect(::aplicarDiagnostico)
        }
        viewModelScope.launch {
            inicioFinanceiroProjection.observeFaturasAbertas()
                .catch { emit(EstadoBlocoFinanceiro.Erro) }
                .collect { estado ->
                    faturasAbertas.value = estado
                    recompor()
                }
        }
        viewModelScope.launch {
            inicioFinanceiroProjection.observeSaldosVoucher()
                .catch { emit(EstadoBlocoFinanceiro.Erro) }
                .collect { estado ->
                    saldosVoucher.value = estado
                    recompor()
                }
        }
        viewModelScope.launch {
            recorrenciasProjection.observeProximasInicio(LIMITE_PROXIMAS_RECORRENCIAS)
                .catch { emit(emptyList()) }
                .collect { lista ->
                    proximasRecorrencias.value = lista
                    recompor()
                }
        }
        viewModelScope.launch {
            controladorDeAtualizacao.estado.collect { estado ->
                estadoAtualizacao = estado
                abrirModalAtualizacaoSeNovaVersao(estado)
                recompor()
            }
        }
        viewModelScope.launch {
            controladorDeAtualizacao.verificarEmSegundoPlano()
        }
    }

    fun atualizarCaptura() {
        capturaAutomatica = acessoNotificacoes.concedido()
        controladorDeAtualizacao.atualizarPermissaoInstalacao()
        viewModelScope.launch { aplicarDiagnostico(saudeDaCaptura.atual()) }
        viewModelScope.launch { controladorDeAtualizacao.verificarEmSegundoPlano() }
        recompor()
    }

    fun abrirAtualizacao() {
        mostrarSheetAtualizacao = true
        recompor()
        val atual = estadoAtualizacao
        if (atual is EstadoAtualizacaoDoApp.Ocioso || (atual is EstadoAtualizacaoDoApp.Falha && atual.info == null)) {
            verificarAtualizacao()
        }
    }

    fun fecharAtualizacao() {
        mostrarSheetAtualizacao = false
        recompor()
    }

    private fun abrirModalAtualizacaoSeNovaVersao(estado: EstadoAtualizacaoDoApp) {
        val versaoDisponivel = when (estado) {
            is EstadoAtualizacaoDoApp.Disponivel -> estado.info.versao
            is EstadoAtualizacaoDoApp.ProntoParaInstalar -> estado.info.versao
            else -> null
        }
        if (versaoDisponivel != null && versaoDisponivel != versaoAutoAberta) {
            versaoAutoAberta = versaoDisponivel
            mostrarSheetAtualizacao = true
        }
    }

    fun verificarAtualizacao() {
        viewModelScope.launch { controladorDeAtualizacao.verificarManualmente() }
    }

    fun baixarAtualizacao(info: AtualizacaoDisponivel) {
        viewModelScope.launch { controladorDeAtualizacao.baixar(info) }
    }

    fun intentPermissaoFontesDesconhecidas(): Intent = controladorDeAtualizacao.intentPermissaoFontesDesconhecidas()

    fun intentInstalacaoApk(arquivoApk: File): Intent = controladorDeAtualizacao.intentInstalacaoApk(arquivoApk)

    fun mesAnterior() {
        moverMes(-1)
    }

    fun mesProximo() {
        moverMes(1)
    }

    private fun moverMes(delta: Long) {
        val alvo = mes.value.plusMonths(delta)
        val limites = limites()

        if (alvo < limites.first || alvo > limites.second) {
            return
        }

        mes.value = alvo
        recompor()
    }

    private fun aplicarDiagnostico(diagnostico: DiagnosticoDaCaptura) {
        semLeituraHa48h = diagnostico.semLeituraDesde != null
        situacao = if (capturaAutomatica) diagnostico.situacao else SituacaoDaCaptura.PARADA
        motivo = when {
            situacao != SituacaoDaCaptura.PARADA -> null
            capturaAutomatica -> diagnostico.motivo
            else -> MotivoParada.PERMISSAO_REVOGADA
        }
        recompor()
    }

    private fun recompor() {
        val base = dados.value
        val mesEscolhido = mes.value
        val ativos = base.lancamentos.filter { it.excluidoEm == null }
        val limites = limites(base.lancamentos)
        mutableUiState.value = construirHomeUiState(
            base = base,
            mesEscolhido = mesEscolhido,
            ativos = ativos,
            resumo = resumoDoMes(ativos, mesEscolhido, clock.zone),
            limites = limites,
        )
    }

    private fun construirHomeUiState(
        base: BaseDoInicio,
        mesEscolhido: YearMonth,
        ativos: List<Lancamento>,
        resumo: ResumoDoMes,
        limites: Pair<YearMonth, YearMonth>,
    ): HomeUiState {
        val estadoFaturas = faturasAbertas.value
        val estadoVouchers = saldosVoucher.value
        val listaRecorrencias = proximasRecorrencias.value
        val categoriasPorId = base.categorias.associateBy { it.publicId }
        val temBloco = estadoFaturas.temConteudoOuErro() || estadoVouchers.temConteudoOuErro() || listaRecorrencias.isNotEmpty()
        return HomeUiState(
            carregando = !base.carregado,
            saudacao = saudacaoAtual(),
            capturaAutomatica = capturaAutomatica,
            situacao = situacao,
            motivo = motivo,
            semLeituraHa48h = semLeituraHa48h,
            mes = mesEscolhido,
            podeVoltarMes = mesEscolhido > limites.first,
            podeAvancarMes = mesEscolhido < limites.second,
            saldoCentavos = resumo.saldoCentavos,
            receitasCentavos = resumo.receitasCentavos,
            despesasCentavos = resumo.despesasCentavos,
            pendentes = contarPendentes(ativos),
            topCategorias = categoriasDoTopo(ativos, mesEscolhido, clock.zone, categoriasPorId),
            ultimos = ultimosLancamentos(
                ativos,
                categoriasPorId,
                base.instrumentos.associateBy { it.publicId },
                base.contas.associateBy { it.publicId },
            ),
            faturasAbertas = estadoFaturas,
            saldosVoucher = estadoVouchers,
            proximasRecorrencias = listaRecorrencias,
            vazia = base.carregado && ativos.isEmpty() && !temBloco,
            versaoApp = controladorDeAtualizacao.versaoInstalada,
            estadoAtualizacao = estadoAtualizacao,
            mostrarSheetAtualizacao = mostrarSheetAtualizacao,
        )
    }

    private fun limites(lancamentos: List<Lancamento> = dados.value.lancamentos): Pair<YearMonth, YearMonth> {
        val atual = mesAtual()
        val meses = mesesDosLancamentos(lancamentos, clock.zone)
        val minimo = listOfNotNull(meses.firstOrNull(), atual).min()
        val maximo = listOfNotNull(meses.lastOrNull(), atual).max()

        return minimo to maximo
    }

    private fun mesAtual(): YearMonth = YearMonth.from(clock.instant().atZone(clock.zone))

    private fun saudacaoAtual(): String = when (clock.instant().atZone(clock.zone).hour) {
        in HORA_INICIO_DIA..HORA_FIM_DIA -> "Bom dia,"
        in HORA_INICIO_TARDE..HORA_FIM_TARDE -> "Boa tarde,"
        else -> "Boa noite,"
    }

    private fun <T> EstadoBlocoFinanceiro<List<T>>.temConteudoOuErro(): Boolean = when (this) {
        is EstadoBlocoFinanceiro.Sucesso -> dados.isNotEmpty()
        EstadoBlocoFinanceiro.Erro -> true
        EstadoBlocoFinanceiro.Carregando -> false
    }

    private object InicioFinanceiroProjectionVazia : InicioFinanceiroProjection {
        override fun observeFaturasAbertas(): Flow<EstadoBlocoFinanceiro<List<FaturaAbertaInicio>>> =
            flowOf(EstadoBlocoFinanceiro.Sucesso(emptyList()))

        override fun observeSaldosVoucher(): Flow<EstadoBlocoFinanceiro<List<SaldoVoucherInicio>>> =
            flowOf(EstadoBlocoFinanceiro.Sucesso(emptyList()))
    }

    private object RecorrenciasProjectionVazia : RecorrenciasProjection {
        override fun observeCentralRecorrencias(): Flow<CentralRecorrencias> =
            flowOf(CentralRecorrencias(ResumoCentralRecorrencias(), emptyList(), emptyList()))

        override fun observeDetalheRecorrencia(publicId: String): Flow<DetalheRecorrenciaCompleto?> = flowOf(null)

        override fun observeProximasInicio(limite: Int): Flow<List<ProximaRecorrenciaInicio>> = flowOf(emptyList())
    }

    private object ControladorDeAtualizacaoSemOperacao : ControladorDeAtualizacaoApp {
        override val versaoInstalada: String = ""
        override val codigoVersaoInstalado: Long = 1L
        override val estado: StateFlow<EstadoAtualizacaoDoApp> = MutableStateFlow(EstadoAtualizacaoDoApp.Ocioso)

        override suspend fun verificarEmSegundoPlano() = Unit

        override suspend fun verificarManualmente() = Unit

        override suspend fun baixar(info: AtualizacaoDisponivel) = Unit

        override fun atualizarPermissaoInstalacao() = Unit

        override fun intentPermissaoFontesDesconhecidas(): Intent = Intent()

        override fun intentInstalacaoApk(arquivoApk: File): Intent = Intent()
    }

    private companion object {
        const val HORA_INICIO_DIA = 5
        const val HORA_FIM_DIA = 11
        const val HORA_INICIO_TARDE = 12
        const val HORA_FIM_TARDE = 17
        const val LIMITE_PROXIMAS_RECORRENCIAS = 3
    }

    private data class BaseDoInicio(
        val carregado: Boolean = false,
        val lancamentos: List<Lancamento> = emptyList(),
        val contas: List<Conta> = emptyList(),
        val instrumentos: List<Instrumento> = emptyList(),
        val categorias: List<Categoria> = emptyList(),
    )
}
