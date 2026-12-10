package com.pingo.feature.accounts.impl

import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pingo.core.data.InstrumentoRepository
import com.pingo.core.data.LancamentoRepository
import com.pingo.core.data.voucher.DividirRecargaVoucherUseCase
import com.pingo.core.data.voucher.ParcelaRateioVoucher
import com.pingo.core.data.voucher.ResultadoRateioVoucher
import com.pingo.core.model.BeneficioVoucher
import com.pingo.core.model.Instrumento
import com.pingo.core.model.TipoInstrumento
import com.pingo.feature.accounts.api.AccountsRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.roundToInt

@Immutable
data class ItemRateioVoucherUi(
    val instrumentoPublicId: String,
    val sigla: String,
    val nome: String,
    val saldoAtualCentavos: Long,
    val valorTexto: String,
    val valorCentavos: Long,
)

@Immutable
data class RatearRecargaCajuUiState(
    val carregando: Boolean = true,
    val lancamentoOrigemPublicId: String? = null,
    val totalFixadoPorNotificacao: Boolean = false,
    val totalTexto: String = "",
    val totalCentavos: Long = 0L,
    val itens: List<ItemRateioVoucherUi> = emptyList(),
    val salvarComoPadrao: Boolean = true,
    val salvando: Boolean = false,
    val concluido: Boolean = false,
    val erro: String? = null,
) {
    val totalAlocadoCentavos: Long
        get() = itens.sumOf { it.valorCentavos }

    val diferencaCentavos: Long
        get() = totalCentavos - totalAlocadoCentavos

    val progressoAlocacao: Float
        get() = if (totalCentavos <= 0L) 0f else (totalAlocadoCentavos.toFloat() / totalCentavos.toFloat()).coerceIn(0f, 1f)

    val podeConfirmar: Boolean
        get() = !carregando && !salvando && totalCentavos > 0L && diferencaCentavos == 0L && itens.any { it.valorCentavos > 0L }

    fun percentualDe(centavos: Long): Int =
        if (totalCentavos <= 0L) 0 else ((centavos * 100.0) / totalCentavos).roundToInt().coerceIn(0, 100)
}

@HiltViewModel
class RatearRecargaCajuViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val instrumentoRepository: InstrumentoRepository,
    private val lancamentoRepository: LancamentoRepository,
    private val dividirRecargaVoucherUseCase: DividirRecargaVoucherUseCase,
) : ViewModel() {
    private val lancamentoOrigemId: String? = savedStateHandle.get<String>(AccountsRoute.ARG_LANCAMENTO_ID)?.takeIf { it.isNotBlank() }
    private val mutableUiState = MutableStateFlow(RatearRecargaCajuUiState(lancamentoOrigemPublicId = lancamentoOrigemId))
    val uiState: StateFlow<RatearRecargaCajuUiState> = mutableUiState.asStateFlow()

    init {
        carregarInicial()
    }

    fun alterarTotal(texto: String) {
        if (mutableUiState.value.totalFixadoPorNotificacao) {
            return
        }
        val centavos = parsearCentavosMoeda(texto)?.coerceAtLeast(0L) ?: 0L
        mutableUiState.update { it.copy(totalTexto = texto, totalCentavos = centavos, erro = null) }
    }

    fun alterarValorItem(instrumentoPublicId: String, texto: String) {
        val centavos = parsearCentavosMoeda(texto)?.coerceAtLeast(0L) ?: 0L
        mutableUiState.update { atual ->
            atual.copy(
                itens = atual.itens.map { item ->
                    if (item.instrumentoPublicId == instrumentoPublicId) {
                        item.copy(valorTexto = texto, valorCentavos = centavos)
                    } else {
                        item
                    }
                },
                erro = null,
            )
        }
    }

    fun alternarSalvarPadrao(salvar: Boolean) {
        mutableUiState.update { it.copy(salvarComoPadrao = salvar) }
    }

    fun confirmarRateio() {
        val atual = mutableUiState.value
        if (!atual.podeConfirmar) {
            return
        }
        viewModelScope.launch {
            mutableUiState.update { it.copy(salvando = true, erro = null) }
            val parcelas = atual.itens.map { ParcelaRateioVoucher(it.instrumentoPublicId, it.valorCentavos) }
            val resultado = runCatching {
                dividirRecargaVoucherUseCase(
                    totalCentavos = atual.totalCentavos,
                    parcelas = parcelas,
                    lancamentoOrigemPublicId = atual.lancamentoOrigemPublicId,
                    salvarComoPadrao = atual.salvarComoPadrao,
                )
            }
            when (resultado.getOrNull()) {
                is ResultadoRateioVoucher.Aplicado -> mutableUiState.update { it.copy(salvando = false, concluido = true) }
                ResultadoRateioVoucher.SomaInvalida ->
                    mutableUiState.update { it.copy(salvando = false, erro = "A soma dos benefícios precisa fechar 100% do total.") }
                ResultadoRateioVoucher.InstrumentoInvalido ->
                    mutableUiState.update { it.copy(salvando = false, erro = "Um dos benefícios selecionados não está ativo.") }
                ResultadoRateioVoucher.NaoEncontrado ->
                    mutableUiState.update { it.copy(salvando = false, erro = "Recarga original não encontrada.") }
                null ->
                    mutableUiState.update { it.copy(salvando = false, erro = "Não foi possível salvar o rateio. Tente de novo.") }
            }
        }
    }

    private fun carregarInicial() {
        viewModelScope.launch {
            val vouchers = instrumentoRepository.observeInstrumentos().first()
                .filter { it.excluidoEm == null && !it.arquivado && it.tipo == TipoInstrumento.VOUCHER }
                .sortedBy { ordemBeneficio(it.beneficio) }
            val origem = lancamentoOrigemId?.let { lancamentoRepository.buscar(it) }
            val rateioSalvo = dividirRecargaVoucherUseCase.observeRateioPadrao().first()
            val totalInicial = origem?.valorCentavos ?: rateioSalvo.values.sum()
            val itens = montarItensIniciais(vouchers, rateioSalvo, totalInicial)
            mutableUiState.value = RatearRecargaCajuUiState(
                carregando = false,
                lancamentoOrigemPublicId = origem?.publicId,
                totalFixadoPorNotificacao = origem != null,
                totalTexto = if (totalInicial > 0L) formatarCentavosParaCampo(totalInicial) else "",
                totalCentavos = totalInicial,
                itens = itens,
            )
        }
    }

    private fun montarItensIniciais(
        vouchers: List<Instrumento>,
        rateioSalvo: Map<String, Long>,
        totalInicial: Long,
    ): List<ItemRateioVoucherUi> {
        val somaSalva = vouchers.sumOf { rateioSalvo[it.publicId] ?: 0L }
        val usarSalvo = somaSalva > 0L && (totalInicial == 0L || somaSalva == totalInicial)
        return vouchers.map { voucher ->
            val valorInicial = if (usarSalvo) rateioSalvo[voucher.publicId] ?: 0L else 0L
            ItemRateioVoucherUi(
                instrumentoPublicId = voucher.publicId,
                sigla = voucher.beneficio?.name ?: "VR",
                nome = nomeBeneficio(voucher),
                saldoAtualCentavos = voucher.saldoCentavos ?: 0L,
                valorTexto = if (valorInicial > 0L) formatarCentavosParaCampo(valorInicial) else "",
                valorCentavos = valorInicial,
            )
        }
    }

    private fun ordemBeneficio(beneficio: BeneficioVoucher?): Int = when (beneficio) {
        BeneficioVoucher.VA -> 0
        BeneficioVoucher.VT -> 1
        BeneficioVoucher.VR -> 2
        null -> 3
    }

    private fun nomeBeneficio(voucher: Instrumento): String = when (voucher.beneficio) {
        BeneficioVoucher.VA -> "Alimentação"
        BeneficioVoucher.VT -> "Transporte"
        BeneficioVoucher.VR -> "Refeição"
        null -> voucher.apelido.ifBlank { "Benefício" }
    }
}
