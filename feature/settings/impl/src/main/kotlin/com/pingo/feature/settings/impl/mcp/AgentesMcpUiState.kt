package com.pingo.feature.settings.impl.mcp

import androidx.compose.runtime.Immutable
import com.pingo.core.network.ApiTokenSummaryDto
import com.pingo.core.network.CreateApiTokenResponseDto

@Immutable
data class AgentesMcpUiState(
    val tokens: List<ApiTokenSummaryDto> = emptyList(),
    val carregando: Boolean = false,
    val processando: Boolean = false,
    val erro: String? = null,
    val mostrarDialogoCriar: Boolean = false,
    val tokenRecemCriado: CreateApiTokenResponseDto? = null,
    val tokenParaRevogar: ApiTokenSummaryDto? = null,
    val clienteSelecionado: ClienteMcpSuportado = ClienteMcpSuportado.ANTIGRAVITY,
    val urlMcp: String = "",
    val snippetAtual: String = "",
)
