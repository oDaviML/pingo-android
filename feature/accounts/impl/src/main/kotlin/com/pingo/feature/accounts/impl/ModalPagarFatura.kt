package com.pingo.feature.accounts.impl

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.pingo.core.designsystem.component.PingoBanner
import com.pingo.core.designsystem.component.PingoBannerTone
import com.pingo.core.designsystem.component.PingoBottomSheet
import com.pingo.core.designsystem.component.PingoButton
import com.pingo.core.designsystem.component.PingoButtonType
import com.pingo.core.designsystem.component.PingoCheckbox
import com.pingo.core.designsystem.component.PingoCurrencyField
import com.pingo.core.designsystem.component.PingoIcon
import com.pingo.core.designsystem.component.PingoText
import com.pingo.core.designsystem.icon.PingoIcons
import com.pingo.core.designsystem.theme.PingoRadius
import com.pingo.core.designsystem.theme.PingoSpacing
import com.pingo.core.designsystem.theme.PingoTheme
import java.util.Locale
import kotlin.math.roundToLong

@Composable
internal fun PagarFaturaBottomSheet(
    state: ModalPagarFaturaUiState,
    onAlterarValor: (String) -> Unit,
    onAlternarRegistrarNoExtrato: (Boolean) -> Unit,
    onConfirmar: () -> Unit,
    onFechar: () -> Unit,
) {
    PingoBottomSheet(
        onDismissRequest = onFechar,
        title = "Pagar fatura",
        subtitle = state.tituloFatura,
        modifier = Modifier.testTag("modal-pagar-fatura"),
    ) {
        ContaOrigemFaturaBox(nomeContaOrigem = state.nomeContaOrigem)
        PingoCurrencyField(
            value = state.valorTexto,
            onValueChange = onAlterarValor,
            label = "Valor pago",
            modifier = Modifier.testTag("campo-valor-pagamento-fatura"),
        )
        PingoCheckbox(
            checked = state.registrarNoExtrato,
            onCheckedChange = onAlternarRegistrarNoExtrato,
            label = "Registrar pagamento no extrato",
            modifier = Modifier.testTag("checkbox-registrar-extrato-fatura"),
        )
        state.erro?.let { mensagem ->
            PingoBanner(title = mensagem, tone = PingoBannerTone.Error, showTrailingChevron = false)
        }
        PingoButton(
            text = "Confirmar pagamento",
            onClick = onConfirmar,
            type = PingoButtonType.Primary,
            enabled = state.podeConfirmar,
            loading = state.salvando,
            fillWidth = true,
            modifier = Modifier.testTag("botao-confirmar-pagamento-fatura"),
        )
    }
}

@Composable
private fun ContaOrigemFaturaBox(nomeContaOrigem: String) {
    val colors = PingoTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(color = colors.surfaceVariant, shape = RoundedCornerShape(PingoRadius.md))
            .padding(horizontal = PingoSpacing.md, vertical = PingoSpacing.md)
            .testTag("conta-debito-fatura"),
        horizontalArrangement = Arrangement.spacedBy(PingoSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PingoIcon(
            imageVector = PingoIcons.Landmark,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = colors.brand,
        )
        PingoText(
            text = "Debitado em $nomeContaOrigem",
            style = PingoTheme.typography.bodyStrong,
            color = colors.onBackground,
            modifier = Modifier.weight(1f),
        )
    }
}

internal fun parsearCentavosMoeda(texto: String): Long? {
    val limpo = texto.trim()
        .replace("R$", "")
        .replace(" ", "")
        .replace(".", "")
        .replace(",", ".")
    val valor = limpo.toDoubleOrNull() ?: return null
    return (valor * 100.0).roundToLong()
}

internal fun formatarCentavosParaCampo(centavos: Long): String =
    String.format(Locale.forLanguageTag("pt-BR"), "%.2f", centavos.coerceAtLeast(0L) / 100.0)
