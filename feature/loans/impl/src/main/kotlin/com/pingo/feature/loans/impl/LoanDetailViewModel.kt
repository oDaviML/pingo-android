package com.pingo.feature.loans.impl

import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pingo.core.data.EmprestimoRepository
import com.pingo.core.model.emprestimo.CalculadoraDeAntecipacaoEmprestimo
import com.pingo.core.model.emprestimo.ResumoAntecipacao
import com.pingo.core.model.emprestimo.ResumoEmprestimo
import com.pingo.core.model.emprestimo.StatusConferenciaFolha
import com.pingo.core.model.emprestimo.StatusParcelaEmprestimo
import com.pingo.feature.loans.api.LoansRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

@Immutable
data class LoanDetailUiState(val carregando: Boolean = true, val resumo: ResumoEmprestimo? = null)

@HiltViewModel
class LoanDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: EmprestimoRepository,
    private val clock: Clock,
) : ViewModel() {
    private val emprestimoId: String = checkNotNull(savedStateHandle[LoansRoute.ARG_EMPRESTIMO_ID])

    val uiState: StateFlow<LoanDetailUiState> = repository.observeDetalhe(emprestimoId)
        .map { resumo -> LoanDetailUiState(carregando = false, resumo = resumo) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = LoanDetailUiState(),
        )

    fun marcarParcelaPaga(parcelaPublicId: String, emFolha: Boolean) {
        viewModelScope.launch {
            repository.atualizarParcela(
                parcelaPublicId = parcelaPublicId,
                status = StatusParcelaEmprestimo.PAGA,
                statusConferenciaFolha = if (emFolha) {
                    StatusConferenciaFolha.DESCONTADA_EM_FOLHA
                } else {
                    StatusConferenciaFolha.NAO_APLICAVEL
                },
                dataPagamento = LocalDate.now(clock),
                registrarSaidaEmConta = !emFolha,
            )
        }
    }

    fun marcarReembolsoRecebido(parcelaPublicId: String) {
        viewModelScope.launch {
            repository.atualizarParcela(
                parcelaPublicId = parcelaPublicId,
                status = StatusParcelaEmprestimo.ANTECIPADA,
                statusConferenciaFolha = StatusConferenciaFolha.REEMBOLSADA,
                dataPagamento = LocalDate.now(clock),
            )
        }
    }

    fun calcularPreviaAntecipacao(quantidadeUltimas: Int, valorPagoCentavos: Long): ResumoAntecipacao? {
        val parcelas = uiState.value.resumo?.parcelas ?: return null
        if (quantidadeUltimas <= 0 || valorPagoCentavos < 0L) {
            return null
        }
        return CalculadoraDeAntecipacaoEmprestimo.calcularPrevia(parcelas, quantidadeUltimas, valorPagoCentavos)
    }

    fun antecipar(quantidadeUltimas: Int, valorPagoCentavos: Long) {
        if (quantidadeUltimas <= 0 || valorPagoCentavos < 0L) {
            return
        }
        viewModelScope.launch {
            repository.anteciparParcelas(
                emprestimoPublicId = emprestimoId,
                quantidadeUltimas = quantidadeUltimas,
                valorPagoCentavos = valorPagoCentavos,
                dataPagamento = LocalDate.now(clock),
            )
        }
    }

    fun excluir(aoConcluir: () -> Unit) {
        viewModelScope.launch {
            repository.excluir(emprestimoId)
            aoConcluir()
        }
    }
}
