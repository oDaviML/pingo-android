package com.pingo.feature.recurrences.impl

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pingo.core.data.AssinaturaRepository
import com.pingo.core.data.projecao.RecorrenciasProjection
import com.pingo.core.data.recorrencia.ConfirmarOcorrenciaRecorrenciaUseCase
import com.pingo.core.data.recorrencia.PularOcorrenciaRecorrenciaUseCase
import com.pingo.core.data.recorrencia.ResultadoAcaoOcorrencia
import com.pingo.core.model.Assinatura
import com.pingo.core.model.TipoLancamento
import com.pingo.core.model.assinatura.SugestaoDeAssinatura
import com.pingo.core.model.recorrencia.CentralRecorrencias
import com.pingo.core.model.recorrencia.ItemCentralRecorrencia
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class RecurrencesViewModel @Inject constructor(
    recorrenciasProjection: RecorrenciasProjection,
    private val confirmarOcorrencia: ConfirmarOcorrenciaRecorrenciaUseCase,
    private val pularOcorrencia: PularOcorrenciaRecorrenciaUseCase,
    private val assinaturaRepository: AssinaturaRepository,
) : ViewModel() {
    constructor(
        recorrenciasProjection: RecorrenciasProjection,
        confirmarOcorrencia: ConfirmarOcorrenciaRecorrenciaUseCase,
        pularOcorrencia: PularOcorrenciaRecorrenciaUseCase,
    ) : this(
        recorrenciasProjection = recorrenciasProjection,
        confirmarOcorrencia = confirmarOcorrencia,
        pularOcorrencia = pularOcorrencia,
        assinaturaRepository = AssinaturaRepositoryVazio,
    )

    private val filtro = MutableStateFlow(FiltroRecorrencia.TODAS)
    private val acao = MutableStateFlow(EstadoAcaoCentral())
    private val confirmacaoCancelamento = MutableStateFlow<AssinaturaCancelamentoUi?>(null)
    private val mutableUiState = MutableStateFlow(RecurrencesUiState())

    val uiState: StateFlow<RecurrencesUiState> = mutableUiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                recorrenciasProjection.observeCentralRecorrencias(),
                assinaturaRepository.observeSugestoes(),
                filtro,
                acao,
                confirmacaoCancelamento,
            ) { central, sugestoes, filtroAtual, estadoAcao, confirmacao ->
                montarUiState(central, sugestoes, filtroAtual, estadoAcao, confirmacao)
            }.collect { novo ->
                mutableUiState.value = novo
            }
        }
    }

    fun onEvent(evento: RecurrencesEvent) {
        when (evento) {
            is RecurrencesEvent.SelecionarFiltro -> filtro.value = evento.filtro
            is RecurrencesEvent.ConfirmarOcorrencia -> executarAcao(evento.ocorrenciaPublicId) {
                confirmarOcorrencia(evento.ocorrenciaPublicId)
            }
            is RecurrencesEvent.PularOcorrencia -> executarAcao(evento.ocorrenciaPublicId) {
                pularOcorrencia(evento.ocorrenciaPublicId)
            }
            is RecurrencesEvent.ConfirmarSugestaoAssinatura -> executarAcaoAssinatura("Não foi possível confirmar a assinatura.") {
                assinaturaRepository.confirmarSugestao(evento.sugestao)
            }
            is RecurrencesEvent.RecusarSugestaoAssinatura -> executarAcaoAssinatura("Não foi possível recusar a sugestão.") {
                assinaturaRepository.recusarSugestao(evento.sugestao)
            }
            is RecurrencesEvent.SolicitarCancelamentoAssinatura ->
                confirmacaoCancelamento.value = AssinaturaCancelamentoUi(evento.publicId, evento.titulo)
            RecurrencesEvent.ConfirmarCancelamentoAssinatura -> confirmarCancelamento()
            RecurrencesEvent.DispensarCancelamentoAssinatura -> confirmacaoCancelamento.value = null
            RecurrencesEvent.DispensarErro -> acao.update { it.copy(erro = null) }
        }
    }

    private fun confirmarCancelamento() {
        val alvo = confirmacaoCancelamento.value ?: return
        confirmacaoCancelamento.value = null
        executarAcaoAssinatura("Não foi possível cancelar a assinatura.") {
            assinaturaRepository.cancelarAssinatura(alvo.publicId)
        }
    }

    private fun executarAcaoAssinatura(mensagemErro: String, bloco: suspend () -> Unit) {
        viewModelScope.launch {
            runCatching { bloco() }.onFailure {
                acao.update { it.copy(erro = mensagemErro) }
            }
        }
    }

    private fun executarAcao(ocorrenciaPublicId: String, bloco: suspend () -> ResultadoAcaoOcorrencia) {
        if (acao.value.processandoId != null) {
            return
        }
        acao.value = EstadoAcaoCentral(processandoId = ocorrenciaPublicId)
        viewModelScope.launch {
            val resultado = bloco()
            val erro = when (resultado) {
                is ResultadoAcaoOcorrencia.Sucesso -> null
                ResultadoAcaoOcorrencia.NaoEncontrada -> "Ocorrência não encontrada."
                ResultadoAcaoOcorrencia.EstadoInvalido -> "Não foi possível atualizar esta ocorrência."
            }
            acao.value = EstadoAcaoCentral(processandoId = null, erro = erro)
        }
    }

    private fun montarUiState(
        central: CentralRecorrencias,
        sugestoes: List<SugestaoDeAssinatura>,
        filtroAtual: FiltroRecorrencia,
        estadoAcao: EstadoAcaoCentral,
        confirmacao: AssinaturaCancelamentoUi?,
    ): RecurrencesUiState = RecurrencesUiState(
        carregando = false,
        filtroSelecionado = filtroAtual,
        resumo = central.resumo,
        pendentes = central.pendentes,
        sugestoesAssinatura = sugestoes,
        todosItens = central.itens,
        itensFiltrados = filtrarItens(central.itens, filtroAtual),
        processandoOcorrenciaId = estadoAcao.processandoId,
        confirmacaoCancelamento = confirmacao,
        erroAcao = estadoAcao.erro,
    )

    private fun filtrarItens(itens: List<ItemCentralRecorrencia>, filtroAtual: FiltroRecorrencia): List<ItemCentralRecorrencia> =
        when (filtroAtual) {
            FiltroRecorrencia.TODAS -> itens
            FiltroRecorrencia.RECEITAS -> itens.filter { it is ItemCentralRecorrencia.Manual && it.tipo == TipoLancamento.RECEITA }
            FiltroRecorrencia.DESPESAS -> itens.filter { it is ItemCentralRecorrencia.Manual && it.tipo == TipoLancamento.DESPESA }
            FiltroRecorrencia.BENEFICIOS -> itens.filterIsInstance<ItemCentralRecorrencia.RecargaVoucher>()
            FiltroRecorrencia.ASSINATURAS -> itens.filterIsInstance<ItemCentralRecorrencia.AssinaturaConfirmada>()
        }

    private data class EstadoAcaoCentral(val processandoId: String? = null, val erro: String? = null)

    private object AssinaturaRepositoryVazio : AssinaturaRepository {
        override fun observeAssinaturas(): Flow<List<Assinatura>> = flowOf(emptyList())

        override fun observeConfirmadas(): Flow<List<Assinatura>> = flowOf(emptyList())

        override fun observeSugestoes(): Flow<List<SugestaoDeAssinatura>> = flowOf(emptyList())

        override suspend fun buscar(publicId: String): Assinatura? = null

        override suspend fun salvar(assinatura: Assinatura) = Unit

        override suspend fun salvarTodas(assinaturas: List<Assinatura>) = Unit

        override suspend fun excluir(publicId: String, quando: java.time.Instant) = Unit

        override suspend fun confirmarSugestao(sugestao: SugestaoDeAssinatura): Assinatura = error("Não suportado")

        override suspend fun recusarSugestao(sugestao: SugestaoDeAssinatura): Assinatura = error("Não suportado")

        override suspend fun cancelarAssinatura(assinaturaPublicId: String) = Unit
    }
}
