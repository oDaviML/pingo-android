package com.pingo.feature.recurrences.impl

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.pingo.core.data.recorrencia.CampoDeRecorrencia
import com.pingo.core.designsystem.component.PingoBanner
import com.pingo.core.designsystem.component.PingoBannerTone
import com.pingo.core.designsystem.component.PingoButton
import com.pingo.core.designsystem.component.PingoCard
import com.pingo.core.designsystem.component.PingoChoiceChip
import com.pingo.core.designsystem.component.PingoCurrencyField
import com.pingo.core.designsystem.component.PingoSkeletonList
import com.pingo.core.designsystem.component.PingoText
import com.pingo.core.designsystem.component.PingoTextField
import com.pingo.core.designsystem.component.PingoTopBar
import com.pingo.core.designsystem.theme.PingoRadius
import com.pingo.core.designsystem.theme.PingoSpacing
import com.pingo.core.designsystem.theme.PingoTheme
import com.pingo.core.model.TipoLancamento
import com.pingo.core.model.recorrencia.ModoRecorrencia
import com.pingo.core.model.recorrencia.RegraDiaRecorrencia
import com.pingo.core.ui.EstadoVazioCard

@Composable
fun RecorrenciaFormContent(
    state: RecorrenciaFormUiState,
    onEvent: (RecorrenciaFormEvent) -> Unit,
    onVoltar: () -> Unit,
    onNovaConta: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PingoTheme.colors.background)
            .systemBarsPadding(),
    ) {
        PingoTopBar(
            title = if (state.editando) "Editar recorrência" else "Nova recorrência",
            onBack = onVoltar,
        )

        when {
            state.carregando -> PingoSkeletonList(count = SKELETON_FORM, modifier = Modifier.padding(PingoSpacing.lg))
            state.semContas -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(PingoSpacing.lg),
                    contentAlignment = Alignment.Center,
                ) {
                    EstadoVazioCard(
                        titulo = "Cadastre uma conta primeiro",
                        descricao = "Toda recorrência precisa estar ligada a uma conta ou benefício.",
                        acaoTexto = "Adicionar conta",
                        onAcao = onNovaConta,
                    )
                }
            }
            else -> FormularioScrollavel(state = state, onEvent = onEvent)
        }
    }
}

@Composable
private fun FormularioScrollavel(state: RecorrenciaFormUiState, onEvent: (RecorrenciaFormEvent) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(PingoSpacing.lg)
            .testTag("formulario-recorrencia"),
        verticalArrangement = Arrangement.spacedBy(PingoSpacing.lg),
    ) {
        SeletorTipoRecorrencia(selecionado = state.tipo, onSelecionar = { onEvent(RecorrenciaFormEvent.SelecionarTipo(it)) })

        CamposBasicosFormularioRecorrencia(state = state, onEvent = onEvent)
        SecaoVinculoRecorrencia(state = state, onEvent = onEvent)
        SecaoCategoriaRecorrencia(state = state, onEvent = onEvent)
        SecaoRegraDiaRecorrencia(state = state, onEvent = onEvent)
        SecaoModoEInicio(state = state, onEvent = onEvent)
        PingoButton(
            text = if (state.editando) "Salvar alterações" else "Criar recorrência",
            onClick = { onEvent(RecorrenciaFormEvent.Salvar) },
            fillWidth = true,
            enabled = !state.salvando,
            loading = state.salvando,
            modifier = Modifier.testTag("botao-salvar-recorrencia"),
        )
    }
}

@Composable
private fun CamposBasicosFormularioRecorrencia(state: RecorrenciaFormUiState, onEvent: (RecorrenciaFormEvent) -> Unit) {
    PingoTextField(
        value = state.descricao,
        onValueChange = { onEvent(RecorrenciaFormEvent.AlterarDescricao(it)) },
        label = "Descrição",
        supportingText = if (CampoDeRecorrencia.DESCRICAO in state.erros) "Informe uma descrição" else null,
        isError = CampoDeRecorrencia.DESCRICAO in state.erros,
        enabled = !state.salvando,
        modifier = Modifier.testTag("campo-descricao-recorrencia"),
    )
    PingoCurrencyField(
        value = state.valorTexto,
        onValueChange = { onEvent(RecorrenciaFormEvent.AlterarValor(it)) },
        label = "Valor previsto",
        supportingText = if (CampoDeRecorrencia.VALOR in state.erros) "Informe um valor maior que zero" else null,
        isError = CampoDeRecorrencia.VALOR in state.erros,
        enabled = !state.salvando,
        modifier = Modifier.testTag("campo-valor-recorrencia"),
    )
}

@Composable
private fun SeletorTipoRecorrencia(selecionado: TipoLancamento, onSelecionar: (TipoLancamento) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(PingoSpacing.sm)) {
        PingoChoiceChip(
            text = "Despesa",
            selected = selecionado == TipoLancamento.DESPESA,
            onClick = { onSelecionar(TipoLancamento.DESPESA) },
            modifier = Modifier.testTag("tipo-despesa"),
        )
        PingoChoiceChip(
            text = "Receita",
            selected = selecionado == TipoLancamento.RECEITA,
            onClick = { onSelecionar(TipoLancamento.RECEITA) },
            modifier = Modifier.testTag("tipo-receita"),
        )
    }
}

@Composable
private fun SecaoVinculoRecorrencia(state: RecorrenciaFormUiState, onEvent: (RecorrenciaFormEvent) -> Unit) {
    val erroVinculo = CampoDeRecorrencia.CONTA in state.erros || CampoDeRecorrencia.INSTRUMENTO in state.erros
    PingoCard(gap = PingoSpacing.sm) {
        if (state.tipo == TipoLancamento.DESPESA) {
            SelecaoVinculoDespesa(state = state, onEvent = onEvent)
        } else {
            SelecaoVinculoReceita(state = state, onEvent = onEvent)
        }
        if (erroVinculo) {
            PingoText(
                text = "Selecione uma conta ou forma válida",
                style = PingoTheme.typography.caption,
                color = PingoTheme.colors.expense,
            )
        }
    }
}

@Composable
private fun SelecaoVinculoDespesa(state: RecorrenciaFormUiState, onEvent: (RecorrenciaFormEvent) -> Unit) {
    PingoText(text = "Conta", style = PingoTheme.typography.bodySmall, color = PingoTheme.colors.onSurfaceVariant)
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(PingoSpacing.sm),
    ) {
        state.contas.forEach { conta ->
            PingoChoiceChip(
                text = conta.apelido,
                selected = conta.publicId == state.contaSelecionadaId,
                onClick = { onEvent(RecorrenciaFormEvent.SelecionarContaDespesa(conta.publicId)) },
                modifier = Modifier.testTag("conta-${conta.publicId}"),
            )
        }
    }
    if (state.formasPagamentoDespesa.isNotEmpty()) {
        PingoText(text = "Forma de pagamento", style = PingoTheme.typography.bodySmall, color = PingoTheme.colors.onSurfaceVariant)
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(PingoSpacing.sm),
        ) {
            state.formasPagamentoDespesa.forEach { forma ->
                PingoChoiceChip(
                    text = forma.rotulo,
                    selected = forma.instrumentoPublicId == state.instrumentoSelecionadoId,
                    onClick = { onEvent(RecorrenciaFormEvent.SelecionarFormaPagamentoDespesa(forma.instrumentoPublicId)) },
                    modifier = Modifier.testTag("forma-${forma.instrumentoPublicId ?: "conta"}"),
                )
            }
        }
    }
}

@Composable
private fun SelecaoVinculoReceita(state: RecorrenciaFormUiState, onEvent: (RecorrenciaFormEvent) -> Unit) {
    PingoText(text = "Conta ou benefício", style = PingoTheme.typography.bodySmall, color = PingoTheme.colors.onSurfaceVariant)
    if (state.destinosReceita.isEmpty()) {
        PingoText(
            text = "Nenhuma conta corrente ou voucher ativo disponível.",
            style = PingoTheme.typography.bodySmall,
            color = PingoTheme.colors.expense,
        )
    } else {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(PingoSpacing.sm),
        ) {
            state.destinosReceita.forEach { destino ->
                val selecionado = destino.contaPublicId == state.contaSelecionadaId &&
                    destino.instrumentoPublicId == state.instrumentoSelecionadoId
                PingoChoiceChip(
                    text = destino.rotulo,
                    selected = selecionado,
                    onClick = {
                        onEvent(RecorrenciaFormEvent.SelecionarDestinoReceita(destino.contaPublicId, destino.instrumentoPublicId))
                    },
                    modifier = Modifier.testTag("destino-${destino.chave}"),
                )
            }
        }
    }
}

@Composable
private fun SecaoCategoriaRecorrencia(state: RecorrenciaFormUiState, onEvent: (RecorrenciaFormEvent) -> Unit) {
    if (state.categoriasFiltradas.isEmpty()) {
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(PingoSpacing.xs)) {
        PingoText(text = "Categoria", style = PingoTheme.typography.bodySmall, color = PingoTheme.colors.onSurfaceVariant)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(PingoSpacing.sm),
        ) {
            PingoChoiceChip(
                text = "Sem categoria",
                selected = state.categoriaSelecionadaId == null,
                onClick = { onEvent(RecorrenciaFormEvent.SelecionarCategoria(null)) },
            )
            state.categoriasFiltradas.forEach { categoria ->
                PingoChoiceChip(
                    text = categoria.nome,
                    selected = categoria.publicId == state.categoriaSelecionadaId,
                    onClick = { onEvent(RecorrenciaFormEvent.SelecionarCategoria(categoria.publicId)) },
                )
            }
        }
    }
}

@Composable
private fun SecaoRegraDiaRecorrencia(state: RecorrenciaFormUiState, onEvent: (RecorrenciaFormEvent) -> Unit) {
    val erroRegra = CampoDeRecorrencia.REGRA_DIA in state.erros
    PingoCard(gap = PingoSpacing.sm) {
        PingoText(text = "Quando acontece", style = PingoTheme.typography.bodySmall, color = PingoTheme.colors.onSurfaceVariant)
        ChipsRegraDiaRecorrencia(selecionada = state.regraDia, onSelecionar = { onEvent(RecorrenciaFormEvent.SelecionarRegraDia(it)) })
        if (state.regraDia != RegraDiaRecorrencia.ULTIMO_DIA_UTIL) {
            CampoDiaRegraRecorrencia(
                regraDia = state.regraDia,
                diaTexto = state.diaTexto,
                erroRegra = erroRegra,
                habilitado = !state.salvando,
                onAlterarDia = { onEvent(RecorrenciaFormEvent.AlterarDia(it)) },
            )
        }
        if (state.proximasDatasPreview.isNotEmpty()) {
            val datas = state.proximasDatasPreview.joinToString(" e ") { formatarDataCompleta(it) }
            PingoBanner(title = "Próximas datas previstas: $datas", tone = PingoBannerTone.Info)
        }
    }
}

@Composable
private fun ChipsRegraDiaRecorrencia(selecionada: RegraDiaRecorrencia, onSelecionar: (RegraDiaRecorrencia) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(PingoSpacing.sm),
    ) {
        PingoChoiceChip(
            text = "Dia fixo",
            selected = selecionada == RegraDiaRecorrencia.DIA_FIXO,
            onClick = { onSelecionar(RegraDiaRecorrencia.DIA_FIXO) },
            modifier = Modifier.testTag("regra-dia-fixo"),
        )
        PingoChoiceChip(
            text = "Dia útil",
            selected = selecionada == RegraDiaRecorrencia.DIA_UTIL,
            onClick = { onSelecionar(RegraDiaRecorrencia.DIA_UTIL) },
            modifier = Modifier.testTag("regra-dia-util"),
        )
        PingoChoiceChip(
            text = "Último dia útil",
            selected = selecionada == RegraDiaRecorrencia.ULTIMO_DIA_UTIL,
            onClick = { onSelecionar(RegraDiaRecorrencia.ULTIMO_DIA_UTIL) },
            modifier = Modifier.testTag("regra-ultimo-dia-util"),
        )
    }
}

@Composable
private fun CampoDiaRegraRecorrencia(
    regraDia: RegraDiaRecorrencia,
    diaTexto: String,
    erroRegra: Boolean,
    habilitado: Boolean,
    onAlterarDia: (String) -> Unit,
) {
    val labelDia = if (regraDia == RegraDiaRecorrencia.DIA_UTIL) "Qual dia útil (1 a 23)" else "Dia do mês (1 a 31)"
    val erroMsg = if (regraDia == RegraDiaRecorrencia.DIA_UTIL) "Informe um dia útil entre 1 e 23" else "Informe um dia entre 1 e 31"
    PingoTextField(
        value = diaTexto,
        onValueChange = onAlterarDia,
        label = labelDia,
        supportingText = if (erroRegra) erroMsg else null,
        isError = erroRegra,
        enabled = habilitado,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.testTag("campo-dia-recorrencia"),
    )
}

@Composable
private fun SecaoModoEInicio(state: RecorrenciaFormUiState, onEvent: (RecorrenciaFormEvent) -> Unit) {
    PingoCard(gap = PingoSpacing.sm) {
        SelecaoModoRecorrencia(modo = state.modo, onSelecionar = { onEvent(RecorrenciaFormEvent.SelecionarModo(it)) })
        SelecaoDataInicioRecorrencia(
            dataInicio = state.dataInicio,
            hoje = state.hoje,
            onSelecionar = { onEvent(RecorrenciaFormEvent.SelecionarDataInicio(it)) },
        )
    }
}

@Composable
private fun SelecaoModoRecorrencia(modo: ModoRecorrencia, onSelecionar: (ModoRecorrencia) -> Unit) {
    PingoText(text = "Como registrar", style = PingoTheme.typography.bodySmall, color = PingoTheme.colors.onSurfaceVariant)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(PingoSpacing.sm),
    ) {
        ModoRecorrenciaCard(
            titulo = "Automática",
            subtitulo = "Lança e concilia só",
            selecionado = modo == ModoRecorrencia.AUTOMATICA,
            onClick = { onSelecionar(ModoRecorrencia.AUTOMATICA) },
            modifier = Modifier.weight(1f).testTag("modo-automatica"),
        )
        ModoRecorrenciaCard(
            titulo = "Lembrete",
            subtitulo = "Pede confirmação",
            selecionado = modo == ModoRecorrencia.LEMBRETE,
            onClick = { onSelecionar(ModoRecorrencia.LEMBRETE) },
            modifier = Modifier.weight(1f).testTag("modo-lembrete"),
        )
    }
}

@Composable
private fun ModoRecorrenciaCard(
    titulo: String,
    subtitulo: String,
    selecionado: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PingoTheme.colors
    val shape = RoundedCornerShape(PingoRadius.md)
    val fundo = if (selecionado) colors.primaryContainer else colors.surfaceVariant
    val borda = if (selecionado) colors.primary else colors.outlineVariant
    val corTitulo = if (selecionado) colors.onPrimaryContainer else colors.onBackground
    val corSubtitulo = if (selecionado) colors.onPrimaryContainer.copy(alpha = 0.8f) else colors.onSurfaceVariant

    Column(
        modifier = modifier
            .clip(shape)
            .background(fundo)
            .border(width = if (selecionado) 1.5.dp else 1.dp, color = borda, shape = shape)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = PingoSpacing.md, vertical = PingoSpacing.md),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        PingoText(text = titulo, style = PingoTheme.typography.label, color = corTitulo, maxLines = 1)
        PingoText(text = subtitulo, style = PingoTheme.typography.caption, color = corSubtitulo, maxLines = 2)
    }
}

@Composable
private fun SelecaoDataInicioRecorrencia(
    dataInicio: java.time.LocalDate,
    hoje: java.time.LocalDate,
    onSelecionar: (java.time.LocalDate) -> Unit,
) {
    val inicioDoMes = hoje.withDayOfMonth(1)
    val proximoMes = inicioDoMes.plusMonths(1)
    PingoText(
        text = "Data de início (${formatarDataCompleta(dataInicio)})",
        style = PingoTheme.typography.bodySmall,
        color = PingoTheme.colors.onSurfaceVariant,
    )
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(PingoSpacing.sm),
    ) {
        PingoChoiceChip(text = "Hoje", selected = dataInicio == hoje, onClick = { onSelecionar(hoje) })
        PingoChoiceChip(text = "Dia 1º do mês", selected = dataInicio == inicioDoMes, onClick = { onSelecionar(inicioDoMes) })
        PingoChoiceChip(text = "Próximo mês", selected = dataInicio == proximoMes, onClick = { onSelecionar(proximoMes) })
    }
}

private const val SKELETON_FORM = 5
