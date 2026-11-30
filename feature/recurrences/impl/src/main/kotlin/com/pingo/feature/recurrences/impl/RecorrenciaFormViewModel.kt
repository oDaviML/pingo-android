package com.pingo.feature.recurrences.impl

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pingo.core.data.CategoriaRepository
import com.pingo.core.data.ContaRepository
import com.pingo.core.data.InstrumentoRepository
import com.pingo.core.data.RecorrenciaRepository
import com.pingo.core.data.recorrencia.CampoDeRecorrencia
import com.pingo.core.data.recorrencia.RecorrenciaFormularioDados
import com.pingo.core.data.recorrencia.ResultadoSalvarRecorrencia
import com.pingo.core.data.recorrencia.SalvarRecorrenciaUseCase
import com.pingo.core.model.Categoria
import com.pingo.core.model.Conta
import com.pingo.core.model.Instrumento
import com.pingo.core.model.TipoConta
import com.pingo.core.model.TipoInstrumento
import com.pingo.core.model.TipoLancamento
import com.pingo.core.model.reaisParaCentavos
import com.pingo.core.model.recorrencia.CalculadoraDeDataRecorrencia
import com.pingo.core.model.recorrencia.ModoRecorrencia
import com.pingo.core.model.recorrencia.RegraDiaRecorrencia
import com.pingo.feature.recurrences.api.RecurrencesRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

@HiltViewModel
class RecorrenciaFormViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    contaRepository: ContaRepository,
    instrumentoRepository: InstrumentoRepository,
    categoriaRepository: CategoriaRepository,
    recorrenciaRepository: RecorrenciaRepository,
    salvarRecorrencia: SalvarRecorrenciaUseCase,
    clock: Clock,
) : ViewModel() {
    private val recorrenciaId: String? = savedStateHandle.get<String>(RecurrencesRoute.ARG_RECORRENCIA_ID)
    private val repoRecorrencia = recorrenciaRepository
    private val salvarUseCase = salvarRecorrencia
    private val relogio = clock
    private val hojeInicial = LocalDate.now(clock.withZone(CalculadoraDeDataRecorrencia.ZONA_SAO_PAULO))

    private val base = MutableStateFlow(BaseFormulario())
    private val entrada = MutableStateFlow(
        EntradaFormulario(
            dataInicio = hojeInicial,
            editando = recorrenciaId != null,
        ),
    )
    private val mutableUiState = MutableStateFlow(
        RecorrenciaFormUiState(
            editando = recorrenciaId != null,
            dataInicio = hojeInicial,
            hoje = hojeInicial,
        ),
    )

    val uiState: StateFlow<RecorrenciaFormUiState> = mutableUiState.asStateFlow()

    init {
        carregarExistente()
        viewModelScope.launch {
            combine(
                contaRepository.observeContasAtivas(),
                instrumentoRepository.observeInstrumentosAtivos(),
                categoriaRepository.observeEscolhiveis(),
            ) { contas, instrumentos, categorias ->
                BaseFormulario(
                    carregado = true,
                    contas = contas,
                    instrumentos = instrumentos,
                    categorias = categorias,
                )
            }.collect { novoBase ->
                base.value = novoBase
                garantirSelecaoInicial(novoBase)
                recompor()
            }
        }
        viewModelScope.launch {
            entrada.collect { recompor() }
        }
    }

    private fun carregarExistente() {
        val id = recorrenciaId ?: return
        viewModelScope.launch {
            val existente = repoRecorrencia.buscar(id) ?: return@launch
            entrada.update { atual ->
                atual.copy(
                    preenchida = true,
                    descricao = existente.descricao,
                    valorTexto = centavosParaTextoEditavel(existente.valorPrevistoCentavos),
                    tipo = existente.tipo,
                    contaSelecionadaId = existente.contaPublicId,
                    instrumentoSelecionadoId = existente.instrumentoPublicId,
                    categoriaSelecionadaId = existente.categoriaPublicId,
                    regraDia = existente.regraDia,
                    diaTexto = existente.diaReferencia?.toString().orEmpty(),
                    modo = existente.modo,
                    ativa = existente.ativa,
                    dataInicio = existente.dataInicio,
                )
            }
        }
    }

    fun onEvent(evento: RecorrenciaFormEvent) {
        when (evento) {
            is RecorrenciaFormEvent.AlterarDescricao -> entrada.update {
                it.copy(descricao = evento.valor, erros = it.erros - CampoDeRecorrencia.DESCRICAO)
            }
            is RecorrenciaFormEvent.AlterarValor -> entrada.update {
                it.copy(valorTexto = evento.valor, erros = it.erros - CampoDeRecorrencia.VALOR)
            }
            is RecorrenciaFormEvent.SelecionarTipo -> alterarTipo(evento.tipo)
            is RecorrenciaFormEvent.SelecionarContaDespesa -> selecionarContaDespesa(evento.contaPublicId)
            is RecorrenciaFormEvent.SelecionarFormaPagamentoDespesa -> entrada.update {
                it.copy(instrumentoSelecionadoId = evento.instrumentoPublicId, erros = it.erros - CampoDeRecorrencia.INSTRUMENTO)
            }
            is RecorrenciaFormEvent.SelecionarDestinoReceita -> entrada.update {
                it.copy(
                    contaSelecionadaId = evento.contaPublicId,
                    instrumentoSelecionadoId = evento.instrumentoPublicId,
                    erros = it.erros - CampoDeRecorrencia.CONTA - CampoDeRecorrencia.INSTRUMENTO,
                )
            }
            is RecorrenciaFormEvent.SelecionarCategoria -> entrada.update {
                it.copy(categoriaSelecionadaId = evento.categoriaPublicId)
            }
            is RecorrenciaFormEvent.SelecionarRegraDia -> alterarRegraDia(evento.regra)
            is RecorrenciaFormEvent.AlterarDia -> entrada.update {
                val filtrado = evento.valor.filter(Char::isDigit).take(MAX_DIGITOS_DIA)
                it.copy(diaTexto = filtrado, erros = it.erros - CampoDeRecorrencia.REGRA_DIA)
            }
            is RecorrenciaFormEvent.SelecionarModo -> entrada.update { it.copy(modo = evento.modo) }
            is RecorrenciaFormEvent.SelecionarDataInicio -> entrada.update {
                it.copy(dataInicio = evento.data, erros = it.erros - CampoDeRecorrencia.DATA_FIM)
            }
            RecorrenciaFormEvent.Salvar -> salvar()
        }
    }

    private fun alterarTipo(novoTipo: TipoLancamento) {
        if (novoTipo != TipoLancamento.DESPESA && novoTipo != TipoLancamento.RECEITA) {
            return
        }
        val dadosBase = base.value
        entrada.update { atual ->
            if (atual.tipo == novoTipo) {
                return@update atual
            }
            val (contaId, instId) = when (novoTipo) {
                TipoLancamento.RECEITA -> {
                    val corrente = dadosBase.contas.firstOrNull { it.tipo == TipoConta.CORRENTE }
                    if (corrente != null) {
                        corrente.publicId to null
                    } else {
                        val voucher = dadosBase.instrumentos.firstOrNull { it.tipo == TipoInstrumento.VOUCHER }
                        voucher?.contaPublicId to voucher?.publicId
                    }
                }
                else -> vinculoPadraoDespesa(dadosBase, atual.contaSelecionadaId)
            }
            atual.copy(
                tipo = novoTipo,
                contaSelecionadaId = contaId,
                instrumentoSelecionadoId = instId,
                categoriaSelecionadaId = null,
                erros = itErrorsSemVinculo(atual.erros),
            )
        }
    }

    private fun vinculoPadraoDespesa(dadosBase: BaseFormulario, contaAtualId: String?): Pair<String?, String?> {
        val conta = dadosBase.contas.firstOrNull { it.publicId == contaAtualId }
            ?: dadosBase.contas.firstOrNull { it.tipo == TipoConta.CORRENTE }
            ?: dadosBase.contas.firstOrNull()
        val inst = if (conta?.tipo == TipoConta.BENEFICIO) {
            dadosBase.instrumentos.firstOrNull { it.contaPublicId == conta.publicId }?.publicId
        } else {
            null
        }
        return conta?.publicId to inst
    }

    private fun selecionarContaDespesa(contaPublicId: String) {
        val dadosBase = base.value
        val conta = dadosBase.contas.firstOrNull { it.publicId == contaPublicId } ?: return
        val instrumentoPadrao = if (conta.tipo == TipoConta.BENEFICIO) {
            dadosBase.instrumentos.firstOrNull { it.contaPublicId == conta.publicId }?.publicId
        } else {
            null
        }
        entrada.update { atual ->
            atual.copy(
                contaSelecionadaId = conta.publicId,
                instrumentoSelecionadoId = instrumentoPadrao,
                erros = itErrorsSemVinculo(atual.erros),
            )
        }
    }

    private fun alterarRegraDia(novaRegra: RegraDiaRecorrencia) {
        entrada.update { atual ->
            val novoDia = when (novaRegra) {
                RegraDiaRecorrencia.ULTIMO_DIA_UTIL -> ""
                RegraDiaRecorrencia.DIA_UTIL -> if (atual.diaTexto.toIntOrNull() in
                    CalculadoraDeDataRecorrencia.MIN_DIA_UTIL..CalculadoraDeDataRecorrencia.MAX_DIA_UTIL
                ) {
                    atual.diaTexto
                } else {
                    "5"
                }
                RegraDiaRecorrencia.DIA_FIXO -> atual.diaTexto.ifBlank { "5" }
            }
            atual.copy(regraDia = novaRegra, diaTexto = novoDia, erros = atual.erros - CampoDeRecorrencia.REGRA_DIA)
        }
    }

    private fun garantirSelecaoInicial(dadosBase: BaseFormulario) {
        if (!dadosBase.carregado) {
            return
        }
        entrada.update { atual ->
            if (atual.editando || atual.contaSelecionadaId != null) {
                return@update atual
            }
            val conta = dadosBase.contas.firstOrNull { it.tipo == TipoConta.CORRENTE }
                ?: dadosBase.contas.firstOrNull()
            val instrumento = if (conta?.tipo == TipoConta.BENEFICIO) {
                dadosBase.instrumentos.firstOrNull { it.contaPublicId == conta.publicId }?.publicId
            } else {
                null
            }
            atual.copy(contaSelecionadaId = conta?.publicId, instrumentoSelecionadoId = instrumento)
        }
    }

    private fun salvar() {
        val atual = entrada.value
        if (atual.salvando) {
            return
        }
        val valorCentavos = reaisParaCentavos(atual.valorTexto) ?: 0L
        val diaReferencia = if (atual.regraDia == RegraDiaRecorrencia.ULTIMO_DIA_UTIL) {
            null
        } else {
            atual.diaTexto.toIntOrNull()
        }
        entrada.update { it.copy(salvando = true, erros = emptySet()) }
        viewModelScope.launch {
            val resultado = salvarUseCase(
                RecorrenciaFormularioDados(
                    publicId = recorrenciaId,
                    descricao = atual.descricao,
                    tipo = atual.tipo,
                    valorPrevistoCentavos = valorCentavos,
                    contaPublicId = atual.contaSelecionadaId,
                    instrumentoPublicId = atual.instrumentoSelecionadoId,
                    categoriaPublicId = atual.categoriaSelecionadaId,
                    regraDia = atual.regraDia,
                    diaReferencia = diaReferencia,
                    modo = atual.modo,
                    ativa = atual.ativa,
                    dataInicio = atual.dataInicio,
                ),
            )
            when (resultado) {
                is ResultadoSalvarRecorrencia.Salvo -> entrada.update { it.copy(salvando = false, salvo = true) }
                is ResultadoSalvarRecorrencia.Invalido -> entrada.update { it.copy(salvando = false, erros = resultado.campos) }
            }
        }
    }

    private fun recompor() {
        val dadosBase = base.value
        val atual = entrada.value
        val hoje = LocalDate.now(relogio.withZone(CalculadoraDeDataRecorrencia.ZONA_SAO_PAULO))
        val preview = calcularPreview(atual, hoje)
        mutableUiState.value = RecorrenciaFormUiState(
            editando = atual.editando,
            carregando = !dadosBase.carregado || (atual.editando && !atual.preenchida),
            descricao = atual.descricao,
            valorTexto = atual.valorTexto,
            tipo = atual.tipo,
            contas = dadosBase.contas,
            instrumentos = dadosBase.instrumentos,
            categorias = dadosBase.categorias,
            contaSelecionadaId = atual.contaSelecionadaId,
            instrumentoSelecionadoId = atual.instrumentoSelecionadoId,
            categoriaSelecionadaId = atual.categoriaSelecionadaId,
            regraDia = atual.regraDia,
            diaTexto = atual.diaTexto,
            modo = atual.modo,
            ativa = atual.ativa,
            dataInicio = atual.dataInicio,
            hoje = hoje,
            proximasDatasPreview = preview,
            erros = atual.erros,
            salvando = atual.salvando,
            salvo = atual.salvo,
        )
    }

    private fun calcularPreview(atual: EntradaFormulario, hoje: LocalDate): List<LocalDate> {
        val dia = atual.diaTexto.toIntOrNull()
        val valido = when (atual.regraDia) {
            RegraDiaRecorrencia.ULTIMO_DIA_UTIL -> true
            RegraDiaRecorrencia.DIA_FIXO -> dia in CalculadoraDeDataRecorrencia.MIN_DIA_FIXO..CalculadoraDeDataRecorrencia.MAX_DIA_FIXO
            RegraDiaRecorrencia.DIA_UTIL -> dia in CalculadoraDeDataRecorrencia.MIN_DIA_UTIL..CalculadoraDeDataRecorrencia.MAX_DIA_UTIL
        }
        if (!valido) {
            return emptyList()
        }
        val referencia = maxOf(atual.dataInicio, hoje)
        return CalculadoraDeDataRecorrencia.proximasDatas(
            regra = atual.regraDia,
            diaReferencia = dia,
            aPartirDe = referencia,
            quantidade = PREVIEW_OCORRENCIAS,
        )
    }

    private fun itErrorsSemVinculo(erros: Set<CampoDeRecorrencia>): Set<CampoDeRecorrencia> =
        erros - CampoDeRecorrencia.CONTA - CampoDeRecorrencia.INSTRUMENTO

    private data class BaseFormulario(
        val carregado: Boolean = false,
        val contas: List<Conta> = emptyList(),
        val instrumentos: List<Instrumento> = emptyList(),
        val categorias: List<Categoria> = emptyList(),
    )

    private data class EntradaFormulario(
        val editando: Boolean = false,
        val preenchida: Boolean = false,
        val descricao: String = "",
        val valorTexto: String = "",
        val tipo: TipoLancamento = TipoLancamento.DESPESA,
        val contaSelecionadaId: String? = null,
        val instrumentoSelecionadoId: String? = null,
        val categoriaSelecionadaId: String? = null,
        val regraDia: RegraDiaRecorrencia = RegraDiaRecorrencia.DIA_FIXO,
        val diaTexto: String = "5",
        val modo: ModoRecorrencia = ModoRecorrencia.LEMBRETE,
        val ativa: Boolean = true,
        val dataInicio: LocalDate = LocalDate.MIN,
        val erros: Set<CampoDeRecorrencia> = emptySet(),
        val salvando: Boolean = false,
        val salvo: Boolean = false,
    )

    private companion object {
        const val MAX_DIGITOS_DIA = 2
        const val PREVIEW_OCORRENCIAS = 2
    }
}
