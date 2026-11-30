package com.pingo.feature.transactions.impl

import androidx.compose.runtime.Immutable
import com.pingo.core.data.manual.CampoDeLancamentoManual
import com.pingo.core.model.TipoConta
import com.pingo.core.model.fatura.ModoParcelamento
import java.time.LocalDate

enum class TipoDoLancamentoManual(val rotulo: String) {
    DESPESA("Despesa"),
    RECEITA("Receita"),
    TRANSFERENCIA("Transferência"),
}

enum class PainelDoNovoLancamento {
    CONTA,
    CONTA_RECEITA,
    INSTRUMENTO,
    DESTINO,
    CATEGORIA,
    PARCELAS,
}

@Immutable
data class OpcaoDeInstrumento(val publicId: String, val rotulo: String, val ehCredito: Boolean = false)

@Immutable
data class OpcaoDeConta(val publicId: String, val rotulo: String, val tipo: TipoConta)

@Immutable
data class OpcaoFormaPagamento(val instrumentoPublicId: String?, val rotulo: String, val ehCredito: Boolean = false)

@Immutable
data class OpcaoReceita(val publicId: String, val contaPublicId: String, val instrumentoPublicId: String?, val rotulo: String)

@Immutable
data class NovoLancamentoUiState(
    val carregando: Boolean = true,
    val tipo: TipoDoLancamentoManual = TipoDoLancamentoManual.DESPESA,
    val valorCentavos: Long = 0,
    val conta: OpcaoDeConta? = null,
    val instrumento: OpcaoDeInstrumento? = null,
    val formaPagamento: OpcaoFormaPagamento? = null,
    val opcaoReceitaSelecionada: OpcaoReceita? = null,
    val destino: OpcaoDeInstrumento? = null,
    val destinoConta: OpcaoDeConta? = null,
    val categoria: OpcaoDeCategoria? = null,
    val categoriaSugerida: Boolean = false,
    val data: LocalDate = LocalDate.MIN,
    val hoje: LocalDate = LocalDate.MIN,
    val estabelecimento: String = "",
    val totalParcelas: Int = 1,
    val modoParcelamento: ModoParcelamento = ModoParcelamento.VALOR_TOTAL,
    val contas: List<OpcaoDeConta> = emptyList(),
    val formasPagamento: List<OpcaoFormaPagamento> = emptyList(),
    val opcoesReceita: List<OpcaoReceita> = emptyList(),
    val instrumentos: List<OpcaoDeInstrumento> = emptyList(),
    val categorias: List<OpcaoDeCategoria> = emptyList(),
    val painel: PainelDoNovoLancamento? = null,
    val calendarioVisivel: Boolean = false,
    val erros: Set<CampoDeLancamentoManual> = emptySet(),
    val salvando: Boolean = false,
    val salvo: Boolean = false,
) {
    val semInstrumentos: Boolean
        get() = !carregando && contas.isEmpty() && instrumentos.isEmpty()

    val semContas: Boolean
        get() = !carregando && contas.isEmpty()

    val podeParcelar: Boolean
        get() = tipo == TipoDoLancamentoManual.DESPESA &&
            (formaPagamento?.ehCredito ?: (instrumento?.ehCredito == true))

    val parcelado: Boolean
        get() = podeParcelar && totalParcelas > 1

    val valorTotalPreviewCentavos: Long?
        get() = if (!parcelado || valorCentavos <= 0L) {
            null
        } else {
            when (modoParcelamento) {
                ModoParcelamento.VALOR_TOTAL -> valorCentavos
                ModoParcelamento.VALOR_PARCELA -> valorCentavos * totalParcelas
            }
        }

    val valorParcelaPreviewCentavos: Long?
        get() = if (!parcelado || valorCentavos <= 0L) {
            null
        } else {
            when (modoParcelamento) {
                ModoParcelamento.VALOR_TOTAL -> valorCentavos.takeIf { it >= totalParcelas }?.div(totalParcelas)
                ModoParcelamento.VALOR_PARCELA -> valorCentavos
            }
        }

    val podeSalvar: Boolean
        get() = !carregando && !salvando && !salvo
}
