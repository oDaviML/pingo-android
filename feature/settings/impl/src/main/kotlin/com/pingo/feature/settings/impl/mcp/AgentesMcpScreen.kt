package com.pingo.feature.settings.impl.mcp

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pingo.core.designsystem.icon.PingoIcons
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgentesMcpScreen(onBack: () -> Unit, viewModel: AgentesMcpViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val copiarTexto: (String, String) -> Unit = { rotulo, texto ->
        copiarParaAreaDeTransferencia(context, rotulo, texto)
        scope.launch { snackbarHostState.showSnackbar("$rotulo copiado.") }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Agentes IA / MCP") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(PingoIcons.ArrowLeft, contentDescription = "Voltar") } },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = viewModel::abrirDialogoCriar) {
                Icon(PingoIcons.Plus, contentDescription = "Novo token MCP")
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        AgentesMcpContent(
            padding = padding,
            state = state,
            onSelecionarCliente = viewModel::selecionarCliente,
            onCopiar = copiarTexto,
            onRevogar = viewModel::solicitarRevogacao,
        )
    }

    AgentesMcpDialogosHost(state = state, viewModel = viewModel, onCopiar = copiarTexto)
}

@Composable
private fun AgentesMcpDialogosHost(state: AgentesMcpUiState, viewModel: AgentesMcpViewModel, onCopiar: (String, String) -> Unit) {
    if (state.mostrarDialogoCriar) {
        CriarTokenMcpDialog(
            processando = state.processando,
            onDismiss = viewModel::fecharDialogoCriar,
            onConfirmar = viewModel::criarToken,
        )
    }
    state.tokenRecemCriado?.let { criado ->
        TokenCriadoDialog(
            criado = criado,
            onCopiar = { onCopiar("Token MCP", criado.token) },
            onDismiss = viewModel::dispensarTokenCriado,
        )
    }
    state.tokenParaRevogar?.let { alvo ->
        RevogarTokenDialog(
            nome = alvo.nome,
            onDismiss = viewModel::cancelarRevogacao,
            onConfirmar = viewModel::confirmarRevogacao,
        )
    }
}

private fun copiarParaAreaDeTransferencia(context: Context, rotulo: String, texto: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText(rotulo, texto))
}
