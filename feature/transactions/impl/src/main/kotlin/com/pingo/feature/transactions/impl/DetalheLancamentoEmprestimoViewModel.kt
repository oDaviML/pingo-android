package com.pingo.feature.transactions.impl

import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pingo.core.data.DadosAntecipacaoCartao
import com.pingo.core.data.EmprestimoRepository
import com.pingo.core.data.FaturaRepository
import com.pingo.core.data.LancamentoRepository
import com.pingo.core.model.ClassificacaoFinanceiraLancamento
import com.pingo.core.model.Fatura
import com.pingo.core.model.Lancamento
import com.pingo.core.model.StatusFatura
import com.pingo.feature.transactions.api.TransactionsRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import javax.inject.Inject

@Immutable
data class DetalheFinanceiroExtraUiState(
    val lancamento: Lancamento? = null,
    val faturasAbertas: List<Fatura> = emptyList(),
    val podeAnteciparParcelasCartao: Boolean = false,
)

@HiltViewModel
class DetalheLancamentoEmprestimoViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val lancamentoRepository: LancamentoRepository,
    private val emprestimoRepository: EmprestimoRepository,
    faturaRepository: FaturaRepository,
    private val clock: Clock,
) : ViewModel() {
    private val publicId: String = savedStateHandle.get<String>(TransactionsRoute.ARG_PUBLIC_ID).orEmpty()

    val uiState: StateFlow<DetalheFinanceiroExtraUiState> = combine(
        lancamentoRepository.observeLancamentos(),
        faturaRepository.observeFaturas(),
    ) { lancamentos, faturas ->
        val atual = lancamentos.firstOrNull { it.publicId == publicId }
        val abertas = faturas.filter {
            it.excluidoEm == null &&
                it.status == StatusFatura.ABERTA &&
                (atual?.instrumentoPublicId == null || it.instrumentoPublicId == atual.instrumentoPublicId)
        }
        val podeAntecipar = atual != null && atual.totalParcelas > 1 && atual.instrumentoPublicId != null && abertas.isNotEmpty()
        DetalheFinanceiroExtraUiState(
            lancamento = atual,
            faturasAbertas = abertas,
            podeAnteciparParcelasCartao = podeAntecipar,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = DetalheFinanceiroExtraUiState(),
    )

    fun alterarClassificacao(classificacao: ClassificacaoFinanceiraLancamento?) {
        val atual = uiState.value.lancamento ?: return
        viewModelScope.launch {
            lancamentoRepository.salvar(atual.copy(classificacaoFinanceira = classificacao, atualizadoEm = clock.instant()))
        }
    }

    fun anteciparParcelasCartao(quantidadeUltimas: Int, valorPagoComDescontoCentavos: Long) {
        val atual = uiState.value.lancamento ?: return
        val faturaAberta = uiState.value.faturasAbertas.firstOrNull() ?: return
        if (quantidadeUltimas <= 0 || valorPagoComDescontoCentavos < 0L) {
            return
        }
        viewModelScope.launch {
            emprestimoRepository.anteciparParcelasCartao(
                DadosAntecipacaoCartao(
                    raizPublicId = atual.compraPaiPublicId ?: atual.publicId,
                    quantidadeUltimas = quantidadeUltimas,
                    valorPagoComDescontoCentavos = valorPagoComDescontoCentavos,
                    faturaAbertaDestinoPublicId = faturaAberta.publicId,
                ),
            )
        }
    }
}
