package com.pingo.feature.settings.impl.mcp

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pingo.core.designsystem.component.PingoBanner
import com.pingo.core.designsystem.component.PingoBannerTone
import com.pingo.core.designsystem.component.PingoCard
import com.pingo.core.designsystem.icon.PingoIcons
import com.pingo.core.network.ApiTokenSummaryDto

@Composable
internal fun AgentesMcpContent(
    padding: PaddingValues,
    state: AgentesMcpUiState,
    onSelecionarCliente: (ClienteMcpSuportado) -> Unit,
    onCopiar: (String, String) -> Unit,
    onRevogar: (ApiTokenSummaryDto) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            McpConfigCard(state = state, onSelecionarCliente = onSelecionarCliente, onCopiar = onCopiar)
        }
        state.erro?.let { erro ->
            item { PingoBanner(title = "Atenção", description = erro, tone = PingoBannerTone.Warning) }
        }
        if (state.tokens.isEmpty() && !state.carregando) {
            item {
                PingoCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Nenhum token MCP criado. Toque em + para gerar um token pessoal.",
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        } else {
            items(state.tokens, key = { it.publicId }) { token ->
                ApiTokenItemCard(token = token, onRevogar = { onRevogar(token) })
            }
        }
    }
}

@Composable
private fun McpConfigCard(
    state: AgentesMcpUiState,
    onSelecionarCliente: (ClienteMcpSuportado) -> Unit,
    onCopiar: (String, String) -> Unit,
) {
    PingoCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Endpoint Streamable HTTP", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(state.urlMcp, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ClienteMcpSuportado.entries.forEach { cliente ->
                    FilterChip(
                        selected = cliente == state.clienteSelecionado,
                        onClick = { onSelecionarCliente(cliente) },
                        label = { Text(cliente.rotulo) },
                    )
                }
            }
            Text(state.snippetAtual, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
            OutlinedButton(onClick = { onCopiar("Configuração ${state.clienteSelecionado.rotulo}", state.snippetAtual) }) {
                Text("Copiar configuração")
            }
        }
    }
}

@Composable
private fun ApiTokenItemCard(token: ApiTokenSummaryDto, onRevogar: () -> Unit) {
    PingoCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(token.nome, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    "${token.tokenPrefixo} · ${token.escopos.joinToString(", ")}",
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                )
                Text(
                    if (token.ativo) "Ativo" else "Revogado / Expirado",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (token.ativo) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                )
            }
            if (token.ativo) {
                IconButton(onClick = onRevogar) {
                    Icon(PingoIcons.Trash2, contentDescription = "Revogar token")
                }
            }
        }
    }
}
