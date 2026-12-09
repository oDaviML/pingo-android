package com.pingo.feature.settings.impl.mcp

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.pingo.core.network.CreateApiTokenResponseDto

@Composable
internal fun CriarTokenMcpDialog(processando: Boolean, onDismiss: () -> Unit, onConfirmar: (String, Boolean, Int?) -> Unit) {
    var nome by remember { mutableStateOf("") }
    var escrita by remember { mutableStateOf(false) }
    var validadeDias by remember { mutableStateOf<Int?>(90) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Novo token MCP") },
        text = {
            CriarTokenCampos(
                nome = nome,
                onNomeChange = { nome = it },
                escrita = escrita,
                onEscritaChange = { escrita = it },
                validadeDias = validadeDias,
                onValidadeChange = { validadeDias = it },
            )
        },
        confirmButton = {
            Button(enabled = !processando, onClick = { onConfirmar(nome, escrita, validadeDias) }) { Text("Gerar token") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

@Composable
private fun CriarTokenCampos(
    nome: String,
    onNomeChange: (String) -> Unit,
    escrita: Boolean,
    onEscritaChange: (Boolean) -> Unit,
    validadeDias: Int?,
    onValidadeChange: (Int?) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = nome,
            onValueChange = onNomeChange,
            label = { Text("Rótulo do agente (ex.: Antigravity)") },
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(if (escrita) "Leitura e escrita" else "Somente leitura", style = MaterialTheme.typography.bodyMedium)
            Switch(checked = escrita, onCheckedChange = onEscritaChange)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(30 to "30d", 90 to "90d", 365 to "1a", null to "Sem").forEach { (dias, rotulo) ->
                FilterChip(selected = validadeDias == dias, onClick = { onValidadeChange(dias) }, label = { Text(rotulo) })
            }
        }
    }
}

@Composable
internal fun TokenCriadoDialog(criado: CreateApiTokenResponseDto, onCopiar: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Token gerado (copie agora)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Por segurança, este token não será exibido novamente.", style = MaterialTheme.typography.bodySmall)
                Text(criado.token, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                OutlinedButton(onClick = onCopiar, modifier = Modifier.fillMaxWidth()) { Text("Copiar token") }
            }
        },
        confirmButton = { Button(onClick = onDismiss) { Text("Entendi") } },
    )
}

@Composable
internal fun RevogarTokenDialog(nome: String, onDismiss: () -> Unit, onConfirmar: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Revogar token") },
        text = { Text("O agente \"$nome\" perderá acesso imediato à sua conta via MCP.") },
        confirmButton = { Button(onClick = onConfirmar) { Text("Revogar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}
