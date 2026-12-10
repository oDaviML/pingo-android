package com.pingo.feature.home.impl

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.pingo.core.designsystem.component.PingoUpdateModal
import com.pingo.core.network.update.EstadoAtualizacaoDoApp
import com.pingo.core.network.update.FormatadorDeChangelog

@Composable
internal fun AtualizacaoDoInicioSheet(state: HomeUiState, acoes: AcoesAtualizacaoHome) {
    val estado = state.estadoAtualizacao
    val notas = notasDoEstado(estado)
    val itens = remember(notas) { extrairItensChangelog(notas) }

    when (estado) {
        is EstadoAtualizacaoDoApp.Disponivel -> ModalDisponivel(estado, itens, acoes)
        is EstadoAtualizacaoDoApp.Baixando -> ModalBaixando(estado, itens, acoes)
        is EstadoAtualizacaoDoApp.ProntoParaInstalar -> ModalProntoParaInstalar(estado, itens, acoes)
        is EstadoAtualizacaoDoApp.Falha -> ModalFalhaAtualizacao(estado, itens, acoes)
        else -> ModalStatusAtualizacao(estado, state.versaoApp, acoes)
    }
}

@Composable
private fun ModalDisponivel(estado: EstadoAtualizacaoDoApp.Disponivel, itens: List<String>, acoes: AcoesAtualizacaoHome) {
    PingoUpdateModal(
        title = "Nova versão disponível",
        versionSubtitle = "Pingo v${estado.info.versao}",
        changelogItems = itens,
        primaryLabel = "Atualizar agora",
        secondaryLabel = "Depois",
        onPrimaryClick = { acoes.onBaixar(estado.info) },
        onDismiss = acoes.onFechar,
        modifier = Modifier.testTag("sheet-atualizacao-home"),
    )
}

@Composable
private fun ModalBaixando(estado: EstadoAtualizacaoDoApp.Baixando, itens: List<String>, acoes: AcoesAtualizacaoHome) {
    PingoUpdateModal(
        title = "Baixando atualização",
        versionSubtitle = "Pingo v${estado.info.versao}",
        changelogItems = itens,
        primaryLabel = "Baixando...",
        secondaryLabel = "Ocultar",
        onPrimaryClick = {},
        onDismiss = acoes.onFechar,
        primaryLoading = true,
        progressFraction = estado.percentual / 100f,
        statusMessage = "Baixando v${estado.info.versao} (${estado.percentual}%)",
        modifier = Modifier.testTag("sheet-atualizacao-home"),
    )
}

@Composable
private fun ModalProntoParaInstalar(estado: EstadoAtualizacaoDoApp.ProntoParaInstalar, itens: List<String>, acoes: AcoesAtualizacaoHome) {
    val textoAcao = if (estado.precisaPermissaoFontes) "Permitir fontes" else "Instalar agora"
    val acaoPrincipal: () -> Unit = if (estado.precisaPermissaoFontes) {
        acoes.onPermitirFontes
    } else {
        { acoes.onInstalar(estado.arquivoApk) }
    }
    PingoUpdateModal(
        title = "Pronto para instalar",
        versionSubtitle = "Pingo v${estado.info.versao}",
        changelogItems = itens,
        primaryLabel = textoAcao,
        secondaryLabel = "Depois",
        onPrimaryClick = acaoPrincipal,
        onDismiss = acoes.onFechar,
        statusMessage = "A nova versão já foi baixada no aparelho.",
        modifier = Modifier.testTag("sheet-atualizacao-home"),
    )
}

@Composable
private fun ModalFalhaAtualizacao(estado: EstadoAtualizacaoDoApp.Falha, itens: List<String>, acoes: AcoesAtualizacaoHome) {
    val info = estado.info
    PingoUpdateModal(
        title = "Não foi possível atualizar",
        versionSubtitle = info?.let { "Pingo v${it.versao}" } ?: "Atualização",
        changelogItems = itens,
        primaryLabel = if (info != null) "Tentar novamente" else "Verificar de novo",
        secondaryLabel = "Depois",
        onPrimaryClick = { if (info != null) acoes.onBaixar(info) else acoes.onVerificar() },
        onDismiss = acoes.onFechar,
        statusMessage = estado.mensagem,
        modifier = Modifier.testTag("sheet-atualizacao-home"),
    )
}

@Composable
private fun ModalStatusAtualizacao(estado: EstadoAtualizacaoDoApp, versaoApp: String, acoes: AcoesAtualizacaoHome) {
    val versao = when (estado) {
        is EstadoAtualizacaoDoApp.Atualizado -> "Pingo v${estado.versao}"
        else -> versaoApp.takeIf { it.isNotBlank() }?.let { "Pingo v$it" } ?: "Pingo"
    }
    val mensagem = when (estado) {
        EstadoAtualizacaoDoApp.Verificando -> "Consultando novas versões disponíveis..."
        is EstadoAtualizacaoDoApp.Atualizado -> "Você já está na versão mais recente."
        else -> "Nenhuma nova atualização encontrada no momento."
    }
    PingoUpdateModal(
        title = if (estado is EstadoAtualizacaoDoApp.Verificando) "Verificando atualização" else "Pingo atualizado",
        versionSubtitle = versao,
        changelogItems = emptyList(),
        primaryLabel = "Verificar novamente",
        secondaryLabel = "Fechar",
        onPrimaryClick = acoes.onVerificar,
        onDismiss = acoes.onFechar,
        primaryLoading = estado is EstadoAtualizacaoDoApp.Verificando,
        statusMessage = mensagem,
        modifier = Modifier.testTag("sheet-atualizacao-home"),
    )
}

private fun notasDoEstado(estado: EstadoAtualizacaoDoApp): String = when (estado) {
    is EstadoAtualizacaoDoApp.Disponivel -> estado.info.notas
    is EstadoAtualizacaoDoApp.Baixando -> estado.info.notas
    is EstadoAtualizacaoDoApp.ProntoParaInstalar -> estado.info.notas
    is EstadoAtualizacaoDoApp.Falha -> estado.info?.notas.orEmpty()
    else -> ""
}

private fun extrairItensChangelog(notas: String): List<String> {
    if (notas.isBlank()) {
        return emptyList()
    }
    val formatado = FormatadorDeChangelog.formatar(notas).secoes.flatMap { secao ->
        secao.itens.map { item ->
            val destaque = item.destaque
            if (!destaque.isNullOrBlank()) "$destaque: ${item.descricao}" else item.descricao
        }
    }
    if (formatado.isNotEmpty()) {
        return formatado.take(MAX_ITENS_MODAL)
    }
    return notas.lines()
        .map { it.trim().removePrefix("-").removePrefix("*").removePrefix("•").trim() }
        .filter { it.isNotBlank() }
        .take(MAX_ITENS_MODAL)
}

private const val MAX_ITENS_MODAL = 5
