package com.pingo.feature.loans.impl

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import com.pingo.core.model.emprestimo.ResultadoSimulacaoAntecipacao
import com.pingo.core.model.emprestimo.ResultadoSimulacaoTroca
import com.pingo.core.model.emprestimo.SimuladorEmprestimo
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject

@Immutable
data class LoanSimulatorUiState(
    val nominalAntecipacaoReais: String = "",
    val valorQuitacaoReais: String = "",
    val mesesMedios: String = "12",
    val cetAtual: String = "2,0",
    val resultadoAntecipacao: ResultadoSimulacaoAntecipacao? = null,
    val parcelasRestantesAtuais: String = "12",
    val parcelaAtualReais: String = "",
    val novasParcelas: String = "12",
    val novaParcelaReais: String = "",
    val resultadoTroca: ResultadoSimulacaoTroca? = null,
)

@HiltViewModel
class LoanSimulatorViewModel @Inject constructor() : ViewModel() {
    private val _uiState = MutableStateFlow(LoanSimulatorUiState())
    val uiState: StateFlow<LoanSimulatorUiState> = _uiState.asStateFlow()

    fun atualizar(transform: (LoanSimulatorUiState) -> LoanSimulatorUiState) {
        _uiState.update(transform)
    }

    fun simularAntecipacao() {
        val s = _uiState.value
        val nominal = parseCentavos(s.nominalAntecipacaoReais) ?: return
        val pago = parseCentavos(s.valorQuitacaoReais) ?: return
        val meses = s.mesesMedios.replace(",", ".").toDoubleOrNull() ?: return
        val cet = s.cetAtual.replace(",", ".").toDoubleOrNull() ?: 0.0
        val resultado = SimuladorEmprestimo.simularAntecipacao(nominal, pago, meses, cet)
        _uiState.update { it.copy(resultadoAntecipacao = resultado) }
    }

    fun simularTroca() {
        val s = _uiState.value
        val qtdAtual = s.parcelasRestantesAtuais.toIntOrNull()
        val valorAtual = parseCentavos(s.parcelaAtualReais)
        val qtdNova = s.novasParcelas.toIntOrNull()
        val valorNovo = parseCentavos(s.novaParcelaReais)
        val atualValido = qtdAtual != null && valorAtual != null
        val novoValido = qtdNova != null && valorNovo != null
        if (atualValido && novoValido) {
            val resultado = SimuladorEmprestimo.simularTrocaOuPortabilidade(
                requireNotNull(qtdAtual),
                requireNotNull(valorAtual),
                requireNotNull(qtdNova),
                requireNotNull(valorNovo),
            )
            _uiState.update { it.copy(resultadoTroca = resultado) }
        }
    }

    private fun parseCentavos(texto: String): Long? = texto
        .trim()
        .replace(".", "")
        .replace(",", ".")
        .toDoubleOrNull()
        ?.let { kotlin.math.round(it * 100.0).toLong() }
}
