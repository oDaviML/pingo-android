package com.pingo.feature.recurrences.impl

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun RecurrencesScreen(
    onVoltar: () -> Unit,
    onNovaRecorrencia: () -> Unit,
    onAbrirDetalhe: (String) -> Unit,
    onAbrirConta: (String) -> Unit,
    mostrarTopBar: Boolean = true,
    viewModel: RecurrencesViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    RecurrencesContent(
        state = state,
        onEvent = viewModel::onEvent,
        onVoltar = onVoltar,
        onNovaRecorrencia = onNovaRecorrencia,
        onAbrirDetalhe = onAbrirDetalhe,
        onAbrirConta = onAbrirConta,
        mostrarTopBar = mostrarTopBar,
    )
}
