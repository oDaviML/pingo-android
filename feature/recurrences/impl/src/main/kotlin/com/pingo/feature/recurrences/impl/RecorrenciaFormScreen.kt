package com.pingo.feature.recurrences.impl

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun RecorrenciaFormScreen(onVoltar: () -> Unit, onNovaConta: () -> Unit, viewModel: RecorrenciaFormViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.salvo) {
        if (state.salvo) {
            onVoltar()
        }
    }

    RecorrenciaFormContent(
        state = state,
        onEvent = viewModel::onEvent,
        onVoltar = onVoltar,
        onNovaConta = onNovaConta,
    )
}
