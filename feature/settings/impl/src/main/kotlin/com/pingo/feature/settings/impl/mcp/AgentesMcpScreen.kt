package com.pingo.feature.settings.impl.mcp

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pingo.core.designsystem.component.PingoBanner
import com.pingo.core.designsystem.component.PingoBannerTone
import com.pingo.core.designsystem.component.PingoTopBar
import com.pingo.core.designsystem.icon.PingoIcons
import com.pingo.core.designsystem.theme.PingoSpacing
import com.pingo.core.designsystem.theme.PingoTheme
import kotlinx.coroutines.delay

@Composable
fun AgentesMcpScreen(onBack: () -> Unit, viewModel: AgentesMcpViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var mensagemCopiada by remember { mutableStateOf<String?>(null) }
    val copiarTexto: (String, String) -> Unit = { rotulo, texto ->
        copiarParaAreaDeTransferencia(context, rotulo, texto)
        mensagemCopiada = "$rotulo copiado."
    }

    LaunchedEffect(mensagemCopiada) {
        if (mensagemCopiada != null) {
            delay(3_000L)
            mensagemCopiada = null
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(PingoTheme.colors.background).systemBarsPadding()) {
        Column(modifier = Modifier.fillMaxSize()) {
            PingoTopBar(
                title = "Agentes IA / MCP",
                onBack = onBack,
                actionIcon = PingoIcons.Plus,
                actionContentDescription = "Novo token MCP",
                onAction = viewModel::abrirDialogoCriar,
            )
            BannerCopia(mensagem = mensagemCopiada, onDismiss = { mensagemCopiada = null })
            AgentesMcpContent(
                modifier = Modifier.weight(1f),
                state = state,
                onSelecionarCliente = viewModel::selecionarCliente,
                onCopiar = copiarTexto,
                onNovoToken = viewModel::abrirDialogoCriar,
                onRevogar = viewModel::solicitarRevogacao,
            )
        }
        AgentesMcpDialogosHost(state = state, viewModel = viewModel, onCopiar = copiarTexto)
    }
}

@Composable
private fun BannerCopia(mensagem: String?, onDismiss: () -> Unit) {
    mensagem?.let { msg ->
        PingoBanner(
            title = msg,
            tone = PingoBannerTone.Info,
            onClick = onDismiss,
            showTrailingChevron = false,
            modifier = Modifier.padding(horizontal = PingoSpacing.xl, vertical = PingoSpacing.xs),
        )
    }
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
