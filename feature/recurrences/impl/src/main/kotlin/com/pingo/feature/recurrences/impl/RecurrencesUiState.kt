package com.pingo.feature.recurrences.impl

import androidx.compose.runtime.Immutable
import com.pingo.core.model.assinatura.SugestaoDeAssinatura
import com.pingo.core.model.recorrencia.ItemCentralRecorrencia
import com.pingo.core.model.recorrencia.OcorrenciaPendenteUi
import com.pingo.core.model.recorrencia.ResumoCentralRecorrencias

enum class FiltroRecorrencia(val rotulo: String) {
    TODAS("Todas"),
    RECEITAS("Receitas"),
    DESPESAS("Despesas"),
    BENEFICIOS("Benefícios"),
    ASSINATURAS("Assinaturas"),
}

@Immutable
data class AssinaturaCancelamentoUi(val publicId: String, val titulo: String)

@Immutable
data class RecurrencesUiState(
    val carregando: Boolean = true,
    val filtroSelecionado: FiltroRecorrencia = FiltroRecorrencia.TODAS,
    val resumo: ResumoCentralRecorrencias = ResumoCentralRecorrencias(),
    val pendentes: List<OcorrenciaPendenteUi> = emptyList(),
    val sugestoesAssinatura: List<SugestaoDeAssinatura> = emptyList(),
    val todosItens: List<ItemCentralRecorrencia> = emptyList(),
    val itensFiltrados: List<ItemCentralRecorrencia> = emptyList(),
    val processandoOcorrenciaId: String? = null,
    val confirmacaoCancelamento: AssinaturaCancelamentoUi? = null,
    val erroAcao: String? = null,
) {
    val vazio: Boolean
        get() = !carregando && pendentes.isEmpty() && todosItens.isEmpty() && sugestoesAssinatura.isEmpty()
}
