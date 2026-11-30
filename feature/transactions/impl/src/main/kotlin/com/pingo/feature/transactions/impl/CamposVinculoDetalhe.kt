package com.pingo.feature.transactions.impl

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.pingo.core.data.detalhe.CampoDoDetalhe
import com.pingo.core.designsystem.component.PingoCheckbox
import com.pingo.core.designsystem.component.PingoChoiceChip
import com.pingo.core.designsystem.component.PingoText
import com.pingo.core.designsystem.icon.PingoIcons
import com.pingo.core.designsystem.theme.PingoSpacing
import com.pingo.core.designsystem.theme.PingoTheme

@Composable
internal fun CampoContaReceitaDetalhe(state: DetalheDoLancamentoUiState, onEvent: (DetalheDoLancamentoEvent) -> Unit) {
    CampoDeSelecao(
        campo = CampoSelecionavel(
            rotulo = "Conta ou benefício",
            texto = state.opcaoReceitaSelecionada?.rotulo ?: state.conta?.rotulo ?: "Escolha onde entrou",
            preenchido = state.opcaoReceitaSelecionada != null || state.conta != null,
            icone = PingoIcons.Landmark,
            testTag = "campo-conta-detalhe",
            erro = CampoDoDetalhe.CONTA in state.erros ||
                CampoDoDetalhe.INSTRUMENTO in state.erros ||
                state.semContas,
            mensagem = when {
                CampoDoDetalhe.CONTA in state.erros -> RotulosDoDetalhe.mensagemDoCampo(CampoDoDetalhe.CONTA, state)
                CampoDoDetalhe.INSTRUMENTO in state.erros -> RotulosDoDetalhe.mensagemDoCampo(CampoDoDetalhe.INSTRUMENTO, state)
                state.semContas -> RotulosDoDetalhe.mensagemDoCampo(CampoDoDetalhe.CONTA, state)
                else -> null
            },
        ),
        onClick = { onEvent(DetalheDoLancamentoEvent.AbrirPainel(PainelDoDetalhe.CONTA_RECEITA)) },
    )
}

@Composable
internal fun CampoContaDespesaDetalhe(state: DetalheDoLancamentoUiState, onEvent: (DetalheDoLancamentoEvent) -> Unit) {
    CampoDeSelecao(
        campo = CampoSelecionavel(
            rotulo = "Conta",
            texto = state.conta?.rotulo ?: state.instrumento?.rotulo ?: "Escolha uma conta",
            preenchido = state.conta != null || state.instrumento != null,
            icone = PingoIcons.Landmark,
            testTag = "campo-instrumento-detalhe",
            erro = CampoDoDetalhe.CONTA in state.erros || state.semContas,
            mensagem = RotulosDoDetalhe.mensagemDoCampo(CampoDoDetalhe.CONTA, state)
                ?.takeIf { CampoDoDetalhe.CONTA in state.erros || state.semContas },
        ),
        onClick = { onEvent(DetalheDoLancamentoEvent.AbrirPainel(PainelDoDetalhe.CONTA)) },
    )
    if (state.formasPagamento.isNotEmpty()) {
        FormasDePagamentoDetalheChips(state = state, onEvent = onEvent)
    }
}

@Composable
internal fun CampoCategoriaDetalhe(state: DetalheDoLancamentoUiState, onEvent: (DetalheDoLancamentoEvent) -> Unit) {
    CampoDeSelecao(
        campo = CampoSelecionavel(
            rotulo = "Categoria",
            texto = state.categoria?.nome ?: "Escolher categoria",
            preenchido = state.categoria != null,
            icone = PingoIcons.Tag,
            testTag = "campo-categoria-detalhe",
            erro = CampoDoDetalhe.CATEGORIA in state.erros,
            mensagem = RotulosDoDetalhe.mensagemDoCampo(CampoDoDetalhe.CATEGORIA, state)
                ?.takeIf { CampoDoDetalhe.CATEGORIA in state.erros },
        ),
        onClick = { onEvent(DetalheDoLancamentoEvent.AbrirPainel(PainelDoDetalhe.CATEGORIA)) },
    )
    if (state.categoria != null) {
        PingoCheckbox(
            checked = state.aplicarCategoriaATodos,
            onCheckedChange = { aplicar -> onEvent(DetalheDoLancamentoEvent.AplicarATodosAlterado(aplicar)) },
            label = "Aplicar a todos deste estabelecimento",
            modifier = Modifier.testTag("aplicar-a-todos-detalhe"),
        )
    }
}

@Composable
private fun FormasDePagamentoDetalheChips(state: DetalheDoLancamentoUiState, onEvent: (DetalheDoLancamentoEvent) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(PingoSpacing.xs)) {
        PingoText(
            text = "Forma de pagamento",
            style = PingoTheme.typography.bodySmall,
            color = if (CampoDoDetalhe.INSTRUMENTO in state.erros) {
                PingoTheme.colors.expense
            } else {
                PingoTheme.colors.onSurfaceVariant
            },
        )
        androidx.compose.foundation.layout.FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(PingoSpacing.xs),
            verticalArrangement = Arrangement.spacedBy(PingoSpacing.xs),
        ) {
            state.formasPagamento.forEach { opcao ->
                val selecionada = state.formaPagamento?.instrumentoPublicId == opcao.instrumentoPublicId &&
                    (state.formaPagamento != null || opcao.instrumentoPublicId == null)
                PingoChoiceChip(
                    text = opcao.rotulo,
                    selected = selecionada,
                    onClick = { onEvent(DetalheDoLancamentoEvent.SelecionarFormaPagamento(opcao.instrumentoPublicId)) },
                )
            }
        }
    }
}
