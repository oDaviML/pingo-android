package com.pingo.feature.loans.impl

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pingo.core.data.EmprestimoRepository
import com.pingo.core.data.projecao.EmprestimoProjecoes
import com.pingo.core.model.emprestimo.ItemChecklistConsignado
import com.pingo.core.model.emprestimo.ResumoEmprestimo
import com.pingo.core.model.emprestimo.StatusConferenciaFolha
import com.pingo.core.model.emprestimo.StatusEmprestimo
import com.pingo.core.model.emprestimo.StatusParcelaEmprestimo
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

@Immutable
data class LoansListUiState(
    val carregando: Boolean = true,
    val resumos: List<ResumoEmprestimo> = emptyList(),
    val checklistConsignado: List<ItemChecklistConsignado> = emptyList(),
    val saldoDevedorTotalCentavos: Long = 0L,
    val pesoMensalTotalCentavos: Long = 0L,
    val economiaAcumuladaTotalCentavos: Long = 0L,
)

@HiltViewModel
class LoansListViewModel @Inject constructor(
    private val repository: EmprestimoRepository,
    projecoes: EmprestimoProjecoes,
    private val clock: Clock,
) : ViewModel() {
    val uiState: StateFlow<LoansListUiState> = combine(
        repository.observeResumos(),
        projecoes.observeChecklistConsignado(LocalDate.now(clock)),
    ) { resumos, checklist ->
        val ativos = resumos.filter { it.emprestimo.status != StatusEmprestimo.QUITADO }
        LoansListUiState(
            carregando = false,
            resumos = resumos,
            checklistConsignado = checklist,
            saldoDevedorTotalCentavos = resumos.sumOf { it.saldoDevedorNominalCentavos },
            pesoMensalTotalCentavos = ativos.sumOf { it.emprestimo.valorParcelaCentavos },
            economiaAcumuladaTotalCentavos = resumos.sumOf { it.economiaAcumuladaCentavos },
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = LoansListUiState(),
    )

    fun marcarConferidoEmFolha(parcelaPublicId: String) {
        viewModelScope.launch {
            repository.atualizarParcela(
                parcelaPublicId = parcelaPublicId,
                status = StatusParcelaEmprestimo.PAGA,
                statusConferenciaFolha = StatusConferenciaFolha.DESCONTADA_EM_FOLHA,
                dataPagamento = LocalDate.now(clock),
            )
        }
    }
}
