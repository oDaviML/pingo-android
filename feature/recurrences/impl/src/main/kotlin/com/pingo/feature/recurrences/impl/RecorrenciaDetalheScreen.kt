package com.pingo.feature.recurrences.impl

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun RecorrenciaDetalheScreen(
    onVoltar: () -> Unit,
    onEditar: (String) -> Unit,
    onAbrirLancamento: (String) -> Unit,
    viewModel: RecorrenciaDetalheViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.excluido) {
        if (state.excluido) {
            onVoltar()
        }
    }

    RecorrenciaDetalheContent(
        state = state,
        onEvent = viewModel::onEvent,
        onVoltar = onVoltar,
        onEditar = onEditar,
        onAbrirLancamento = onAbrirLancamento,
    )
}
