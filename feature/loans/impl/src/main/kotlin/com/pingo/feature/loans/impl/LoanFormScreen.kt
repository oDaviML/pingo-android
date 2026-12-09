package com.pingo.feature.loans.impl

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pingo.core.designsystem.component.PingoBanner
import com.pingo.core.designsystem.component.PingoBannerTone
import com.pingo.core.designsystem.component.PingoBottomSheet
import com.pingo.core.designsystem.component.PingoButton
import com.pingo.core.designsystem.component.PingoButtonType
import com.pingo.core.designsystem.component.PingoCard
import com.pingo.core.designsystem.component.PingoCheckbox
import com.pingo.core.designsystem.component.PingoChoiceChip
import com.pingo.core.designsystem.component.PingoCurrencyField
import com.pingo.core.designsystem.component.PingoElevationLevel
import com.pingo.core.designsystem.component.PingoModalTopBar
import com.pingo.core.designsystem.component.PingoText
import com.pingo.core.designsystem.component.PingoTextField
import com.pingo.core.designsystem.component.pingoElevation
import com.pingo.core.designsystem.theme.PingoRadius
import com.pingo.core.designsystem.theme.PingoSpacing
import com.pingo.core.designsystem.theme.PingoTheme
import com.pingo.core.model.emprestimo.ModalidadeEmprestimo

@Composable
fun LoanFormScreen(onVoltar: () -> Unit, viewModel: LoanFormViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.salvo) {
        if (state.salvo) {
            onVoltar()
        }
    }
    LoanFormContent(
        state = state,
        onVoltar = onVoltar,
        onImportar = viewModel::importarTextoContrato,
        onAtualizar = viewModel::atualizarCampos,
        onSalvar = viewModel::salvar,
    )
}

@Composable
fun LoanFormContent(
    state: LoanFormUiState,
    onVoltar: () -> Unit,
    onImportar: (String) -> Unit,
    onAtualizar: ((LoanFormUiState) -> LoanFormUiState) -> Unit,
    onSalvar: () -> Unit,
) {
    var mostrarImportacao by remember { mutableStateOf(false) }
    var textoContrato by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PingoTheme.colors.background)
            .systemBarsPadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            PingoModalTopBar(
                title = if (state.edicaoId == null) "Novo empréstimo" else "Editar empréstimo",
                onClose = onVoltar,
                actionLabel = "Salvar",
                onAction = onSalvar,
            )
            LoanFormBody(
                modifier = Modifier.weight(
                    1f,
                ).verticalScroll(rememberScrollState()).padding(horizontal = PingoSpacing.xl, vertical = PingoSpacing.sm),
                state = state,
                onAbrirImportacao = { mostrarImportacao = true },
                onAtualizar = onAtualizar,
                onSalvar = onSalvar,
            )
        }
        if (mostrarImportacao) {
            ImportarResumoContratoSheet(
                texto = textoContrato,
                onTextoChange = { textoContrato = it },
                onDismiss = { mostrarImportacao = false },
                onConfirmar = {
                    onImportar(textoContrato)
                    mostrarImportacao = false
                },
            )
        }
    }
}

@Composable
private fun LoanFormBody(
    modifier: Modifier,
    state: LoanFormUiState,
    onAbrirImportacao: () -> Unit,
    onAtualizar: ((LoanFormUiState) -> LoanFormUiState) -> Unit,
    onSalvar: () -> Unit,
) {
    val shape = RoundedCornerShape(PingoRadius.xl)
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(PingoSpacing.lg)) {
        PingoButton(
            text = "Importar resumo de contrato (colar texto)",
            onClick = onAbrirImportacao,
            type = PingoButtonType.Tonal,
            fillWidth = true,
        )
        PingoCard(
            modifier = Modifier.pingoElevation(level = PingoElevationLevel.Level1, shape = shape),
            contentPadding = PingoSpacing.lg,
            gap = PingoSpacing.md,
        ) {
            PingoTextField(
                value = state.apelido,
                onValueChange = { v -> onAtualizar { it.copy(apelido = v) } },
                label = "Apelido (ex.: Consignado CLT Itaú)",
            )
            SeletorModalidadeChips(selecionada = state.modalidade, onSelecionar = { m -> onAtualizar { it.copy(modalidade = m) } })
            LoanFormCamposValores(state = state, onAtualizar = onAtualizar)
            LoanFormCamposDatasESwitches(state = state, onAtualizar = onAtualizar)
        }
        state.erro?.let { erro ->
            PingoBanner(title = erro, tone = PingoBannerTone.Error, showTrailingChevron = false)
        }
        PingoButton(text = "Salvar empréstimo", onClick = onSalvar, type = PingoButtonType.Primary, fillWidth = true)
    }
}

@Composable
private fun SeletorModalidadeChips(selecionada: ModalidadeEmprestimo, onSelecionar: (ModalidadeEmprestimo) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(PingoSpacing.sm),
    ) {
        ModalidadeEmprestimo.entries.forEach { modalidade ->
            PingoChoiceChip(
                text = rotuloModalidade(modalidade),
                selected = modalidade == selecionada,
                onClick = { onSelecionar(modalidade) },
            )
        }
    }
}

@Composable
private fun LoanFormCamposValores(state: LoanFormUiState, onAtualizar: ((LoanFormUiState) -> LoanFormUiState) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(PingoSpacing.md)) {
        PingoCurrencyField(
            value = state.valorLiberadoReais,
            onValueChange = { v -> onAtualizar { it.copy(valorLiberadoReais = v) } },
            label = "Valor liberado líquido (R$)",
        )
        PingoCurrencyField(
            value = state.iofReais,
            onValueChange = { v -> onAtualizar { it.copy(iofReais = v) } },
            label = "IOF (R$)",
        )
        PingoCurrencyField(
            value = state.valorTotalFinanciadoReais,
            onValueChange = { v -> onAtualizar { it.copy(valorTotalFinanciadoReais = v) } },
            label = "Total financiado (R$)",
        )
        LoanFormLinhaParcelasETaxas(state = state, onAtualizar = onAtualizar)
    }
}

@Composable
private fun LoanFormLinhaParcelasETaxas(state: LoanFormUiState, onAtualizar: ((LoanFormUiState) -> LoanFormUiState) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(PingoSpacing.sm)) {
        PingoTextField(
            value = state.totalParcelas,
            onValueChange = { v -> onAtualizar { it.copy(totalParcelas = v) } },
            label = "Parcelas",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f),
        )
        PingoCurrencyField(
            value = state.valorParcelaReais,
            onValueChange = { v -> onAtualizar { it.copy(valorParcelaReais = v) } },
            label = "Valor parcela (R$)",
            modifier = Modifier.weight(1.3f),
        )
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(PingoSpacing.sm)) {
        PingoTextField(
            value = state.jurosMensal,
            onValueChange = { v -> onAtualizar { it.copy(jurosMensal = v) } },
            label = "Juros a.m. (%)",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.weight(1f),
        )
        PingoTextField(
            value = state.cetMensal,
            onValueChange = { v -> onAtualizar { it.copy(cetMensal = v) } },
            label = "CET a.m. (%)",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun LoanFormCamposDatasESwitches(state: LoanFormUiState, onAtualizar: ((LoanFormUiState) -> LoanFormUiState) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(PingoSpacing.md)) {
        PingoTextField(
            value = state.dataContratacao,
            onValueChange = { v -> onAtualizar { it.copy(dataContratacao = v) } },
            label = "Contratação (AAAA-MM-DD)",
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(PingoSpacing.sm)) {
            PingoTextField(
                value = state.dataPrimeiraParcela,
                onValueChange = { v -> onAtualizar { it.copy(dataPrimeiraParcela = v) } },
                label = "1ª parcela (AAAA-MM-DD)",
                modifier = Modifier.weight(1.5f),
            )
            PingoTextField(
                value = state.diaVencimento,
                onValueChange = { v -> onAtualizar { it.copy(diaVencimento = v) } },
                label = "Dia",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
            )
        }
        PingoCheckbox(
            checked = state.descontoEmFolha,
            onCheckedChange = { v -> onAtualizar { it.copy(descontoEmFolha = v) } },
            label = "Desconto em folha (Consignado CLT)",
        )
        if (state.edicaoId == null) {
            PingoCheckbox(
                checked = state.registrarDepositoCredito,
                onCheckedChange = { v -> onAtualizar { it.copy(registrarDepositoCredito = v) } },
                label = "Registrar depósito como crédito (sem inflar salário)",
            )
        }
    }
}

@Composable
private fun ImportarResumoContratoSheet(texto: String, onTextoChange: (String) -> Unit, onDismiss: () -> Unit, onConfirmar: () -> Unit) {
    val colors = PingoTheme.colors
    val shape = RoundedCornerShape(PingoRadius.md)
    PingoBottomSheet(
        onDismissRequest = onDismiss,
        title = "Colar resumo do contrato",
        subtitle = "Cole o texto do contrato do banco para preencher os campos automaticamente.",
    ) {
        BasicTextField(
            value = texto,
            onValueChange = onTextoChange,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 120.dp)
                .background(color = colors.surface, shape = shape)
                .border(width = 1.5.dp, color = colors.outline, shape = shape)
                .padding(PingoSpacing.md),
            textStyle = PingoTheme.typography.body.copy(color = colors.onBackground),
            cursorBrush = SolidColor(colors.primary),
        )
        PingoButton(text = "Preencher campos", onClick = onConfirmar, type = PingoButtonType.Primary, fillWidth = true)
        PingoButton(text = "Cancelar", onClick = onDismiss, type = PingoButtonType.Text, fillWidth = true)
    }
}
