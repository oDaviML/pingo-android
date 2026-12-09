package com.pingo.feature.settings.impl.mcp

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import com.pingo.core.designsystem.component.PingoBanner
import com.pingo.core.designsystem.component.PingoBannerTone
import com.pingo.core.designsystem.component.PingoBottomSheet
import com.pingo.core.designsystem.component.PingoButton
import com.pingo.core.designsystem.component.PingoButtonType
import com.pingo.core.designsystem.component.PingoChoiceChip
import com.pingo.core.designsystem.component.PingoDestructiveDialog
import com.pingo.core.designsystem.component.PingoText
import com.pingo.core.designsystem.component.PingoTextField
import com.pingo.core.designsystem.theme.PingoRadius
import com.pingo.core.designsystem.theme.PingoSpacing
import com.pingo.core.designsystem.theme.PingoTheme
import com.pingo.core.network.CreateApiTokenResponseDto

@Composable
internal fun CriarTokenMcpDialog(processando: Boolean, onDismiss: () -> Unit, onConfirmar: (String, Boolean, Int?) -> Unit) {
    var nome by remember { mutableStateOf("") }
    var escrita by remember { mutableStateOf(false) }
    var validadeDias by remember { mutableStateOf<Int?>(90) }

    PingoBottomSheet(
        onDismissRequest = onDismiss,
        title = "Novo token MCP",
        subtitle = "O segredo será exibido uma única vez após a criação.",
    ) {
        PingoTextField(value = nome, onValueChange = { nome = it }, label = "Rótulo do agente (ex.: Antigravity)")
        SeletorPermissaoEValidade(
            escrita = escrita,
            onEscritaChange = { escrita = it },
            validadeDias = validadeDias,
            onValidadeChange = { validadeDias = it },
        )
        PingoButton(
            text = "Gerar token",
            onClick = { onConfirmar(nome, escrita, validadeDias) },
            type = PingoButtonType.Primary,
            enabled = !processando && nome.isNotBlank(),
            loading = processando,
            fillWidth = true,
        )
        PingoButton(text = "Cancelar", onClick = onDismiss, type = PingoButtonType.Text, fillWidth = true)
    }
}

@Composable
private fun SeletorPermissaoEValidade(
    escrita: Boolean,
    onEscritaChange: (Boolean) -> Unit,
    validadeDias: Int?,
    onValidadeChange: (Int?) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(PingoSpacing.sm)) {
        PingoText(text = "Permissão", style = PingoTheme.typography.bodySmall, color = PingoTheme.colors.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(PingoSpacing.sm)) {
            PingoChoiceChip(text = "Somente leitura", selected = !escrita, onClick = { onEscritaChange(false) })
            PingoChoiceChip(text = "Leitura e escrita", selected = escrita, onClick = { onEscritaChange(true) })
        }
        PingoText(text = "Validade", style = PingoTheme.typography.bodySmall, color = PingoTheme.colors.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(PingoSpacing.sm)) {
            listOf(30 to "30d", 90 to "90d", 365 to "1 ano", null to "Sem").forEach { (dias, rotulo) ->
                PingoChoiceChip(text = rotulo, selected = validadeDias == dias, onClick = { onValidadeChange(dias) })
            }
        }
    }
}

@Composable
internal fun TokenCriadoDialog(criado: CreateApiTokenResponseDto, onCopiar: () -> Unit, onDismiss: () -> Unit) {
    val colors = PingoTheme.colors
    PingoBottomSheet(
        onDismissRequest = onDismiss,
        title = "Token gerado",
        subtitle = "Copie agora para configurar seu agente.",
    ) {
        PingoBanner(
            title = "Por segurança, este segredo não será exibido novamente.",
            tone = PingoBannerTone.Warning,
            showTrailingChevron = false,
        )
        PingoText(
            text = criado.token,
            style = PingoTheme.typography.caption.copy(fontFamily = FontFamily.Monospace),
            color = colors.onBackground,
            modifier = Modifier
                .fillMaxWidth()
                .background(color = colors.surfaceVariant, shape = RoundedCornerShape(PingoRadius.md))
                .padding(PingoSpacing.md),
        )
        PingoButton(text = "Copiar token", onClick = onCopiar, type = PingoButtonType.Tonal, fillWidth = true)
        PingoButton(text = "Entendi", onClick = onDismiss, type = PingoButtonType.Primary, fillWidth = true)
    }
}

@Composable
internal fun RevogarTokenDialog(nome: String, onDismiss: () -> Unit, onConfirmar: () -> Unit) {
    PingoDestructiveDialog(
        title = "Revogar token",
        description = "O agente \"$nome\" perderá acesso imediato à sua conta via MCP.",
        confirmText = "Revogar",
        onConfirm = onConfirmar,
        onDismissRequest = onDismiss,
    )
}
