package com.pingo.feature.home.impl

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pingo.core.data.EmprestimoRepository
import com.pingo.core.data.projecao.EmprestimoProjecoes
import com.pingo.core.model.emprestimo.ItemChecklistConsignado
import com.pingo.core.model.emprestimo.StatusConferenciaFolha
import com.pingo.core.model.emprestimo.StatusParcelaEmprestimo
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

@HiltViewModel
class HomeEmprestimosViewModel @Inject constructor(
    projecoes: EmprestimoProjecoes,
    private val repository: EmprestimoRepository,
    private val clock: Clock,
) : ViewModel() {
    val checklist: StateFlow<List<ItemChecklistConsignado>> =
        projecoes.observeChecklistConsignado(LocalDate.now(clock))
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000L),
                initialValue = emptyList(),
            )

    fun confirmarDescontoEmFolha(parcelaPublicId: String) {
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
