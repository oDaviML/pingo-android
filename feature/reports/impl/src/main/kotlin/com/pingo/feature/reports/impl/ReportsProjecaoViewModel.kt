package com.pingo.feature.reports.impl

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pingo.core.data.projecao.EmprestimoProjecoes
import com.pingo.core.model.emprestimo.PainelDividasFinanceiras
import com.pingo.core.model.emprestimo.ProjecaoFluxoCaixa
import com.pingo.core.model.relatorio.AgregadorDeRelatorioMensal
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.time.Clock
import java.time.YearMonth
import javax.inject.Inject

@Immutable
data class ProjecaoParametros(
    val horizonteMeses: Int = 6,
    val salarioLiquidoJaDescontaConsignado: Boolean = true,
    val decimoTerceiroReais: String = "",
)

@Immutable
data class ReportsProjecaoUiState(
    val parametros: ProjecaoParametros = ProjecaoParametros(),
    val painelDividas: PainelDividasFinanceiras? = null,
    val projecao: ProjecaoFluxoCaixa? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ReportsProjecaoViewModel @Inject constructor(private val emprestimoProjecoes: EmprestimoProjecoes, private val clock: Clock) :
    ViewModel() {
    private val mesAtual = YearMonth.from(clock.instant().atZone(AgregadorDeRelatorioMensal.ZONA_SAO_PAULO))
    private val parametros = MutableStateFlow(ProjecaoParametros())

    val uiState: StateFlow<ReportsProjecaoUiState> = parametros
        .flatMapLatest { params ->
            val decimoTerceiro = params.decimoTerceiroReais
                .trim()
                .replace(".", "")
                .replace(",", ".")
                .toDoubleOrNull()
                ?.let { kotlin.math.round(it * 100.0).toLong() }
                ?: 0L
            combine(
                emprestimoProjecoes.observePainelDividas(mesAtual),
                emprestimoProjecoes.observeProjecaoFluxoCaixa(
                    mesInicial = mesAtual,
                    horizonteMeses = params.horizonteMeses,
                    salarioLiquidoJaDescontaConsignado = params.salarioLiquidoJaDescontaConsignado,
                    decimoTerceiroCentavos = decimoTerceiro,
                ),
            ) { painel, projecao ->
                ReportsProjecaoUiState(
                    parametros = params,
                    painelDividas = painel,
                    projecao = projecao,
                )
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = ReportsProjecaoUiState(),
        )

    fun selecionarHorizonte(meses: Int) {
        parametros.update { it.copy(horizonteMeses = meses.coerceIn(3, 12)) }
    }

    fun alternarSalarioLiquidoConsignado(jaDesconta: Boolean) {
        parametros.update { it.copy(salarioLiquidoJaDescontaConsignado = jaDesconta) }
    }

    fun atualizarDecimoTerceiro(texto: String) {
        parametros.update { it.copy(decimoTerceiroReais = texto) }
    }
}
