package com.pingo.feature.recurrences.impl

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pingo.core.data.projecao.RecorrenciasProjection
import com.pingo.core.data.recorrencia.ConfirmarOcorrenciaRecorrenciaUseCase
import com.pingo.core.data.recorrencia.GerenciarRecorrenciaUseCase
import com.pingo.core.data.recorrencia.PularOcorrenciaRecorrenciaUseCase
import com.pingo.core.data.recorrencia.ResultadoAcaoOcorrencia
import com.pingo.core.model.recorrencia.DetalheRecorrenciaCompleto
import com.pingo.feature.recurrences.api.RecurrencesRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class RecorrenciaDetalheViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    recorrenciasProjection: RecorrenciasProjection,
    private val gerenciarRecorrencia: GerenciarRecorrenciaUseCase,
    private val confirmarOcorrencia: ConfirmarOcorrenciaRecorrenciaUseCase,
    private val pularOcorrencia: PularOcorrenciaRecorrenciaUseCase,
) : ViewModel() {
    private val recorrenciaId: String = requireNotNull(savedStateHandle.get<String>(RecurrencesRoute.ARG_RECORRENCIA_ID))
    private val controle = MutableStateFlow(ControleDetalhe())
    private val mutableUiState = MutableStateFlow(RecorrenciaDetalheUiState())

    val uiState: StateFlow<RecorrenciaDetalheUiState> = mutableUiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                recorrenciasProjection.observeDetalheRecorrencia(recorrenciaId),
                controle,
            ) { detalhe, estadoControle ->
                montarState(detalhe, estadoControle)
            }.collect { novo ->
                mutableUiState.value = novo
            }
        }
    }

    fun onEvent(evento: RecorrenciaDetalheEvent) {
        when (evento) {
            RecorrenciaDetalheEvent.AlternarAtiva -> alternarAtiva()
            RecorrenciaDetalheEvent.SolicitarExclusao -> controle.update { it.copy(confirmarExclusao = true) }
            RecorrenciaDetalheEvent.CancelarExclusao -> controle.update { it.copy(confirmarExclusao = false) }
            RecorrenciaDetalheEvent.ConfirmarExclusao -> excluir()
            is RecorrenciaDetalheEvent.ConfirmarOcorrencia -> acionarOcorrencia(evento.ocorrenciaPublicId) {
                confirmarOcorrencia(evento.ocorrenciaPublicId)
            }
            is RecorrenciaDetalheEvent.PularOcorrencia -> acionarOcorrencia(evento.ocorrenciaPublicId) {
                pularOcorrencia(evento.ocorrenciaPublicId)
            }
            RecorrenciaDetalheEvent.DispensarErro -> controle.update { it.copy(erro = null) }
        }
    }

    private fun alternarAtiva() {
        val detalheAtual = mutableUiState.value.detalhe ?: return
        if (controle.value.processando) {
            return
        }
        controle.update { it.copy(processando = true, erro = null) }
        viewModelScope.launch {
            val ok = gerenciarRecorrencia.alternarAtiva(recorrenciaId, !detalheAtual.recorrencia.ativa)
            controle.update {
                it.copy(
                    processando = false,
                    erro = if (ok) null else "Não foi possível atualizar o status.",
                )
            }
        }
    }

    private fun excluir() {
        if (controle.value.processando) {
            return
        }
        controle.update { it.copy(processando = true, confirmarExclusao = false, erro = null) }
        viewModelScope.launch {
            val ok = gerenciarRecorrencia.excluir(recorrenciaId)
            controle.update {
                it.copy(
                    processando = false,
                    excluido = ok,
                    erro = if (ok) null else "Não foi possível excluir esta recorrência.",
                )
            }
        }
    }

    private fun acionarOcorrencia(ocorrenciaPublicId: String, acao: suspend () -> ResultadoAcaoOcorrencia) {
        if (controle.value.processandoOcorrenciaId != null) {
            return
        }
        controle.update { it.copy(processandoOcorrenciaId = ocorrenciaPublicId, erro = null) }
        viewModelScope.launch {
            val resultado = acao()
            val msgErro = when (resultado) {
                is ResultadoAcaoOcorrencia.Sucesso -> null
                ResultadoAcaoOcorrencia.NaoEncontrada -> "Ocorrência não encontrada."
                ResultadoAcaoOcorrencia.EstadoInvalido -> "Não foi possível atualizar esta ocorrência."
            }
            controle.update { it.copy(processandoOcorrenciaId = null, erro = msgErro) }
        }
    }

    private fun montarState(detalhe: DetalheRecorrenciaCompleto?, estadoControle: ControleDetalhe): RecorrenciaDetalheUiState =
        RecorrenciaDetalheUiState(
            carregando = false,
            detalhe = detalhe,
            processando = estadoControle.processando,
            processandoOcorrenciaId = estadoControle.processandoOcorrenciaId,
            confirmarExclusaoVisivel = estadoControle.confirmarExclusao,
            erro = estadoControle.erro,
            excluido = estadoControle.excluido,
        )

    private data class ControleDetalhe(
        val processando: Boolean = false,
        val processandoOcorrenciaId: String? = null,
        val confirmarExclusao: Boolean = false,
        val erro: String? = null,
        val excluido: Boolean = false,
    )
}
