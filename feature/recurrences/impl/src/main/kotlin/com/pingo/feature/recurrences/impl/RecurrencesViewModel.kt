package com.pingo.feature.recurrences.impl

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pingo.core.data.projecao.RecorrenciasProjection
import com.pingo.core.data.recorrencia.ConfirmarOcorrenciaRecorrenciaUseCase
import com.pingo.core.data.recorrencia.PularOcorrenciaRecorrenciaUseCase
import com.pingo.core.data.recorrencia.ResultadoAcaoOcorrencia
import com.pingo.core.model.TipoLancamento
import com.pingo.core.model.recorrencia.CentralRecorrencias
import com.pingo.core.model.recorrencia.ItemCentralRecorrencia
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class RecurrencesViewModel @Inject constructor(
    recorrenciasProjection: RecorrenciasProjection,
    private val confirmarOcorrencia: ConfirmarOcorrenciaRecorrenciaUseCase,
    private val pularOcorrencia: PularOcorrenciaRecorrenciaUseCase,
) : ViewModel() {
    private val filtro = MutableStateFlow(FiltroRecorrencia.TODAS)
    private val acao = MutableStateFlow(EstadoAcaoCentral())
    private val mutableUiState = MutableStateFlow(RecurrencesUiState())

    val uiState: StateFlow<RecurrencesUiState> = mutableUiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                recorrenciasProjection.observeCentralRecorrencias(),
                filtro,
                acao,
            ) { central, filtroAtual, estadoAcao ->
                montarUiState(central, filtroAtual, estadoAcao)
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
            RecurrencesEvent.DispensarErro -> acao.update { it.copy(erro = null) }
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
        filtroAtual: FiltroRecorrencia,
        estadoAcao: EstadoAcaoCentral,
    ): RecurrencesUiState = RecurrencesUiState(
        carregando = false,
        filtroSelecionado = filtroAtual,
        resumo = central.resumo,
        pendentes = central.pendentes,
        todosItens = central.itens,
        itensFiltrados = filtrarItens(central.itens, filtroAtual),
        processandoOcorrenciaId = estadoAcao.processandoId,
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
}
