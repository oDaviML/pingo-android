package com.pingo.feature.transactions.impl

import androidx.compose.runtime.Composable

@Composable
internal fun PainelDoNovoLancamento(state: NovoLancamentoUiState, painel: PainelDoNovoLancamento, onEvent: (NovoLancamentoEvent) -> Unit) {
    if (painel == PainelDoNovoLancamento.PARCELAS) {
        PainelDeParcelas(state = state, onEvent = onEvent)
        return
    }
    PainelDeSelecao(
        titulo = tituloDoPainel(state, painel),
        opcoes = opcoesDoPainel(state, painel),
        selecionado = selecionadoDoPainel(state, painel),
        prefixo = prefixoDoPainel(painel),
        testTag = "painel-novo-lancamento",
        onSelecionar = { publicId -> onEvent(eventoDeSelecao(state, painel, publicId)) },
        onFechar = { onEvent(NovoLancamentoEvent.FecharPainel) },
    )
}

private fun opcoesDoPainel(state: NovoLancamentoUiState, painel: PainelDoNovoLancamento): List<OpcaoDePainel> = when (painel) {
    PainelDoNovoLancamento.CATEGORIA -> state.categorias.map { OpcaoDePainel(it.publicId, it.nome) }
    PainelDoNovoLancamento.CONTA, PainelDoNovoLancamento.DESTINO ->
        if (state.contas.isNotEmpty()) {
            state.contas.map { OpcaoDePainel(it.publicId, it.rotulo) }
        } else {
            state.instrumentos.map { OpcaoDePainel(it.publicId, it.rotulo) }
        }
    PainelDoNovoLancamento.CONTA_RECEITA -> state.opcoesReceita.map { OpcaoDePainel(it.publicId, it.rotulo) }
    PainelDoNovoLancamento.INSTRUMENTO -> state.instrumentos.map { OpcaoDePainel(it.publicId, it.rotulo) }
    PainelDoNovoLancamento.PARCELAS -> emptyList()
}

private fun selecionadoDoPainel(state: NovoLancamentoUiState, painel: PainelDoNovoLancamento): String? = when (painel) {
    PainelDoNovoLancamento.CATEGORIA -> state.categoria?.publicId
    PainelDoNovoLancamento.DESTINO -> state.destinoConta?.publicId ?: state.destino?.publicId
    PainelDoNovoLancamento.CONTA -> state.conta?.publicId
    PainelDoNovoLancamento.CONTA_RECEITA -> state.opcaoReceitaSelecionada?.publicId
    PainelDoNovoLancamento.INSTRUMENTO -> state.instrumento?.publicId
    PainelDoNovoLancamento.PARCELAS -> null
}

private fun prefixoDoPainel(painel: PainelDoNovoLancamento): String = when (painel) {
    PainelDoNovoLancamento.CATEGORIA -> "categoria-opcao"
    PainelDoNovoLancamento.CONTA, PainelDoNovoLancamento.CONTA_RECEITA -> "conta-opcao"
    PainelDoNovoLancamento.DESTINO -> "destino-opcao"
    else -> "instrumento-opcao"
}

private fun tituloDoPainel(state: NovoLancamentoUiState, painel: PainelDoNovoLancamento): String = when (painel) {
    PainelDoNovoLancamento.CATEGORIA -> "Categoria"
    PainelDoNovoLancamento.CONTA ->
        if (state.tipo == TipoDoLancamentoManual.TRANSFERENCIA) "Conta de origem" else "Conta"
    PainelDoNovoLancamento.CONTA_RECEITA -> "Conta ou benefício"
    PainelDoNovoLancamento.DESTINO -> "Conta de destino"
    PainelDoNovoLancamento.PARCELAS -> "Parcelamento"
    PainelDoNovoLancamento.INSTRUMENTO ->
        if (state.tipo == TipoDoLancamentoManual.TRANSFERENCIA) "Conta de origem" else "Instrumento"
}

private fun eventoDeSelecao(state: NovoLancamentoUiState, painel: PainelDoNovoLancamento, publicId: String): NovoLancamentoEvent =
    when (painel) {
        PainelDoNovoLancamento.CATEGORIA -> NovoLancamentoEvent.SelecionarCategoria(publicId)
        PainelDoNovoLancamento.CONTA -> NovoLancamentoEvent.SelecionarConta(publicId)
        PainelDoNovoLancamento.CONTA_RECEITA -> NovoLancamentoEvent.SelecionarContaReceita(publicId)
        PainelDoNovoLancamento.DESTINO ->
            if (state.contas.isNotEmpty()) {
                NovoLancamentoEvent.SelecionarConta(
                    publicId,
                )
            } else {
                NovoLancamentoEvent.SelecionarInstrumento(publicId)
            }
        PainelDoNovoLancamento.INSTRUMENTO, PainelDoNovoLancamento.PARCELAS -> NovoLancamentoEvent.SelecionarInstrumento(publicId)
    }
