package com.pingo.feature.transactions.impl

import androidx.compose.runtime.Composable
import com.pingo.core.designsystem.component.PingoDatePickerDialog
import java.time.LocalDate

@Composable
internal fun CalendarioDoLancamento(data: LocalDate, hoje: LocalDate, onSelecionar: (LocalDate) -> Unit, onFechar: () -> Unit) {
    PingoDatePickerDialog(
        data = data,
        hoje = hoje,
        onSelecionar = onSelecionar,
        onFechar = onFechar,
        tituloCabecalho = "DATA DO LANÇAMENTO",
        permitirDatasFuturas = false,
    )
}
