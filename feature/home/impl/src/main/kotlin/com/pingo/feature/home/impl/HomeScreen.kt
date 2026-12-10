package com.pingo.feature.home.impl

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pingo.core.designsystem.component.AbaInferior
import com.pingo.core.designsystem.component.PingoBottomBar
import com.pingo.core.designsystem.component.PingoButton
import com.pingo.core.designsystem.component.PingoButtonSize
import com.pingo.core.designsystem.component.PingoButtonType
import com.pingo.core.designsystem.component.PingoCard
import com.pingo.core.designsystem.component.PingoElevationLevel
import com.pingo.core.designsystem.component.PingoHomeTopBar
import com.pingo.core.designsystem.component.PingoSkeletonList
import com.pingo.core.designsystem.component.PingoStatusTag
import com.pingo.core.designsystem.component.PingoText
import com.pingo.core.designsystem.component.pingoElevation
import com.pingo.core.designsystem.theme.PingoRadius
import com.pingo.core.designsystem.theme.PingoSpacing
import com.pingo.core.designsystem.theme.PingoTheme
import com.pingo.core.model.OrigemLancamento
import com.pingo.core.model.emprestimo.ItemChecklistConsignado
import com.pingo.core.ui.Valores
import java.time.ZoneId

@Suppress("LongParameterList")
@Composable
fun HomeScreen(
    onOpenSettings: () -> Unit,
    onOpenCaptura: () -> Unit,
    onOpenRevisao: () -> Unit,
    onOpenNovo: () -> Unit,
    onSelecionarAba: (AbaInferior) -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
    emprestimosViewModel: HomeEmprestimosViewModel = hiltViewModel(),
    mostrarBarraInferior: Boolean = true,
    onAbrirFaturas: (String) -> Unit = { onSelecionarAba(AbaInferior.CARTEIRA) },
    onAbrirRecorrencias: () -> Unit = {},
    onAbrirRecorrencia: (String) -> Unit = {},
    onAbrirEmprestimos: () -> Unit = {},
    onAbrirFluxo: () -> Unit = { onSelecionarAba(AbaInferior.PLANO) },
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val checklistConsignado by emprestimosViewModel.checklist.collectAsStateWithLifecycle()

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.atualizarCaptura()
    }

    HomeContent(
        state = state,
        onOpenSettings = onOpenSettings,
        onOpenCaptura = onOpenCaptura,
        onOpenRevisao = onOpenRevisao,
        onOpenNovo = onOpenNovo,
        onMesAnterior = viewModel::mesAnterior,
        onMesProximo = viewModel::mesProximo,
        onSelecionarAba = onSelecionarAba,
        mostrarBarraInferior = mostrarBarraInferior,
        onAbrirFaturas = onAbrirFaturas,
        onAbrirRecorrencias = onAbrirRecorrencias,
        onAbrirRecorrencia = onAbrirRecorrencia,
        onAbrirFluxo = onAbrirFluxo,
        blocoEmprestimos = {
            BlocoChecklistConsignadoInicio(
                itens = checklistConsignado,
                onConfirmar = emprestimosViewModel::confirmarDescontoEmFolha,
                onAbrirEmprestimos = onAbrirEmprestimos,
            )
        },
        acoesAtualizacao = AcoesAtualizacaoHome(
            onAbrir = viewModel::abrirAtualizacao,
            onFechar = viewModel::fecharAtualizacao,
            onVerificar = viewModel::verificarAtualizacao,
            onBaixar = viewModel::baixarAtualizacao,
            onInstalar = { arquivo -> runCatching { context.startActivity(viewModel.intentInstalacaoApk(arquivo)) } },
            onPermitirFontes = { runCatching { context.startActivity(viewModel.intentPermissaoFontesDesconhecidas()) } },
            onAbrirRelease = { url -> runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) } },
        ),
    )
}

@Composable
@Suppress("LongParameterList")
fun HomeContent(
    state: HomeUiState,
    onOpenSettings: () -> Unit,
    onOpenCaptura: () -> Unit,
    onOpenRevisao: () -> Unit,
    onOpenNovo: () -> Unit,
    onMesAnterior: () -> Unit,
    onMesProximo: () -> Unit,
    onSelecionarAba: (AbaInferior) -> Unit = {},
    zona: ZoneId = ZoneId.systemDefault(),
    mostrarBarraInferior: Boolean = true,
    onAbrirFaturas: (String) -> Unit = { onSelecionarAba(AbaInferior.CARTEIRA) },
    onAbrirRecorrencias: () -> Unit = {},
    onAbrirRecorrencia: (String) -> Unit = {},
    onAbrirFluxo: () -> Unit = { onSelecionarAba(AbaInferior.PLANO) },
    acoesAtualizacao: AcoesAtualizacaoHome = AcoesAtualizacaoHome(),
    blocoEmprestimos: (@Composable () -> Unit)? = null,
) {
    val animarTopoId = rememberNovoCapturadoNoTopo(state = state)

    Box(modifier = Modifier.fillMaxSize().background(PingoTheme.colors.background)) {
        Column(modifier = Modifier.fillMaxSize()) {
            CorpoDaInicio(
                state = state,
                onOpenSettings = onOpenSettings,
                onOpenCaptura = onOpenCaptura,
                onOpenRevisao = onOpenRevisao,
                onOpenNovo = onOpenNovo,
                onMesAnterior = onMesAnterior,
                onMesProximo = onMesProximo,
                onSelecionarAba = onSelecionarAba,
                onAbrirFaturas = onAbrirFaturas,
                onAbrirRecorrencias = onAbrirRecorrencias,
                onAbrirRecorrencia = onAbrirRecorrencia,
                onAbrirFluxo = onAbrirFluxo,
                blocoEmprestimos = blocoEmprestimos,
                zona = zona,
                animarTopoId = animarTopoId.value,
                onAnimacaoConcluida = { animarTopoId.value = null },
                modifier = Modifier.weight(1f),
            )

            if (mostrarBarraInferior) {
                PingoBottomBar(
                    selecionada = AbaInferior.INICIO,
                    onSelecionar = onSelecionarAba,
                    onNovo = onOpenNovo,
                )
            }
        }
        if (state.mostrarSheetAtualizacao) {
            AtualizacaoDoInicioSheet(state = state, acoes = acoesAtualizacao)
        }
    }
}

@Composable
private fun rememberNovoCapturadoNoTopo(state: HomeUiState): androidx.compose.runtime.MutableState<String?> {
    var inicializado by remember { mutableStateOf(false) }
    var ultimoTopoId by remember { mutableStateOf<String?>(null) }
    val animarTopoId = remember { mutableStateOf<String?>(null) }
    val topo = state.ultimos.firstOrNull()?.lancamento

    LaunchedEffect(state.carregando, topo?.publicId) {
        if (state.carregando) {
            return@LaunchedEffect
        }
        val novoId = topo?.publicId
        if (!inicializado) {
            ultimoTopoId = novoId
            inicializado = true
            return@LaunchedEffect
        }
        if (novoId != null && novoId != ultimoTopoId) {
            ultimoTopoId = novoId
            if (topo.origem == OrigemLancamento.NOTIFICACAO) {
                animarTopoId.value = novoId
            }
        }
    }
    return animarTopoId
}

@Suppress("LongParameterList")
@Composable
private fun CorpoDaInicio(
    state: HomeUiState,
    onOpenSettings: () -> Unit,
    onOpenCaptura: () -> Unit,
    onOpenRevisao: () -> Unit,
    onOpenNovo: () -> Unit,
    onMesAnterior: () -> Unit,
    onMesProximo: () -> Unit,
    onSelecionarAba: (AbaInferior) -> Unit,
    onAbrirFaturas: (String) -> Unit,
    onAbrirRecorrencias: () -> Unit,
    onAbrirRecorrencia: (String) -> Unit,
    onAbrirFluxo: () -> Unit,
    blocoEmprestimos: (@Composable () -> Unit)?,
    zona: ZoneId,
    animarTopoId: String?,
    onAnimacaoConcluida: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
    ) {
        PingoHomeTopBar(
            greeting = state.saudacao,
            name = "Pingo",
            onNotificationsClick = {
                if (state.pendentes > 0) onOpenRevisao() else onOpenCaptura()
            },
            onSettingsClick = onOpenSettings,
            hasUnreadNotifications = state.pendentes > 0 || state.capturaParada,
            pendingReviewCount = state.pendentes,
        )

        SecoesDaInicio(
            state = state,
            onOpenCaptura = onOpenCaptura,
            onOpenRevisao = onOpenRevisao,
            onOpenNovo = onOpenNovo,
            onMesAnterior = onMesAnterior,
            onMesProximo = onMesProximo,
            onSelecionarAba = onSelecionarAba,
            onAbrirFaturas = onAbrirFaturas,
            onAbrirRecorrencias = onAbrirRecorrencias,
            onAbrirRecorrencia = onAbrirRecorrencia,
            onAbrirFluxo = onAbrirFluxo,
            blocoEmprestimos = blocoEmprestimos,
            zona = zona,
            animarTopoId = animarTopoId,
            onAnimacaoConcluida = onAnimacaoConcluida,
        )
    }
}

@Suppress("LongParameterList")
@Composable
private fun SecoesDaInicio(
    state: HomeUiState,
    onOpenCaptura: () -> Unit,
    onOpenRevisao: () -> Unit,
    onOpenNovo: () -> Unit,
    onMesAnterior: () -> Unit,
    onMesProximo: () -> Unit,
    onSelecionarAba: (AbaInferior) -> Unit,
    onAbrirFaturas: (String) -> Unit,
    onAbrirRecorrencias: () -> Unit,
    onAbrirRecorrencia: (String) -> Unit,
    onAbrirFluxo: () -> Unit,
    blocoEmprestimos: (@Composable () -> Unit)?,
    zona: ZoneId,
    animarTopoId: String?,
    onAnimacaoConcluida: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = PingoSpacing.xl),
        verticalArrangement = Arrangement.spacedBy(PingoSpacing.lg),
    ) {
        SeletorDeMes(state = state, onMesAnterior = onMesAnterior, onMesProximo = onMesProximo)

        if (state.capturaParada) {
            AvisoDeCapturaParada(descricao = descricaoDaCaptura(state), onCorrigir = onOpenCaptura)
        }

        if (state.pendentes > 0) {
            AvisoDeRevisao(quantidade = state.pendentes, onAbrir = onOpenRevisao)
        }
        blocoEmprestimos?.invoke()

        when {
            state.carregando -> PingoSkeletonList(count = 4)
            state.vazia -> InicioVazio(onOpenNovo = onOpenNovo)
            else -> ConteudoAtivoDaInicio(
                state = state,
                onSelecionarAba = onSelecionarAba,
                onAbrirFaturas = onAbrirFaturas,
                onAbrirRecorrencias = onAbrirRecorrencias,
                onAbrirRecorrencia = onAbrirRecorrencia,
                onAbrirFluxo = onAbrirFluxo,
                zona = zona,
                animarTopoId = animarTopoId,
                onAnimacaoConcluida = onAnimacaoConcluida,
            )
        }
        Spacer(modifier = Modifier.height(PingoSpacing.lg))
    }
}

@Suppress("LongParameterList")
@Composable
private fun ConteudoAtivoDaInicio(
    state: HomeUiState,
    onSelecionarAba: (AbaInferior) -> Unit,
    onAbrirFaturas: (String) -> Unit,
    onAbrirRecorrencias: () -> Unit,
    onAbrirRecorrencia: (String) -> Unit,
    onAbrirFluxo: () -> Unit,
    zona: ZoneId,
    animarTopoId: String?,
    onAnimacaoConcluida: () -> Unit,
) {
    SaldoDoMes(state = state, onAbrirFluxo = onAbrirFluxo)
    BentoResumoFinanceiroInicio(
        faturas = state.faturasAbertas,
        vouchers = state.saldosVoucher,
        onAbrirFatura = onAbrirFaturas,
        onVerCarteira = { onSelecionarAba(AbaInferior.CARTEIRA) },
    )
    BlocoProximasRecorrencias(
        itens = state.proximasRecorrencias,
        onVerTodas = onAbrirRecorrencias,
        onAbrirRecorrencia = onAbrirRecorrencia,
    )
    TopCategorias(
        state = state,
        onVerRelatorio = { onSelecionarAba(AbaInferior.ANALISES) },
    )
    UltimosLancamentos(
        state = state,
        onVerTudo = { onSelecionarAba(AbaInferior.EXTRATO) },
        zona = zona,
        animarTopoId = animarTopoId,
        onAnimacaoConcluida = onAnimacaoConcluida,
    )
}

@Composable
private fun BlocoChecklistConsignadoInicio(
    itens: List<ItemChecklistConsignado>,
    onConfirmar: (String) -> Unit,
    onAbrirEmprestimos: () -> Unit,
) {
    if (itens.isEmpty()) {
        return
    }
    val primeiro = itens.first()
    val colors = PingoTheme.colors
    val shape = RoundedCornerShape(PingoRadius.xl)
    PingoCard(
        modifier = Modifier.fillMaxWidth().pingoElevation(level = PingoElevationLevel.Level1, shape = shape),
        contentPadding = PingoSpacing.lg,
        gap = PingoSpacing.sm,
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            PingoText(text = "Conferir Consignado CLT", style = PingoTheme.typography.subtitle, modifier = Modifier.weight(1f))
            PingoStatusTag(label = "Pendente", containerColor = colors.warningContainer, contentColor = colors.onWarningContainer)
        }
        PingoText(
            text = "${primeiro.apelido} · Parcela ${primeiro.numeroParcela} (${Valores.formatar(primeiro.valorNominalCentavos)}) " +
                "em ${primeiro.dataVencimento}",
            style = PingoTheme.typography.caption,
            color = colors.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(PingoSpacing.sm)) {
            PingoButton(
                text = "Descontada em folha",
                onClick = { onConfirmar(primeiro.parcelaPublicId) },
                type = PingoButtonType.Primary,
                size = PingoButtonSize.Small,
            )
            PingoButton(
                text = "Ver empréstimos",
                onClick = onAbrirEmprestimos,
                type = PingoButtonType.Outline,
                size = PingoButtonSize.Small,
            )
        }
    }
}
