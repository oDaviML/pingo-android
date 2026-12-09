package com.pingo.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.pingo.core.designsystem.icon.PingoIcons
import com.pingo.core.designsystem.theme.PingoRadius
import com.pingo.core.designsystem.theme.PingoSpacing
import com.pingo.core.designsystem.theme.PingoTheme
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private object PingoDateFormats {
    private val LOCALE = Locale("pt", "BR")
    private val CABECALHO_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, d 'de' MMM", LOCALE)
    private val MES_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", LOCALE)
    private val CAMPO_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy", LOCALE)

    val diasDaSemana: List<String> = listOf("D", "S", "T", "Q", "Q", "S", "S")

    fun cabecalho(data: LocalDate): String = capitalizado(data.format(CABECALHO_FORMAT))

    fun mes(mes: YearMonth): String = capitalizado(mes.format(MES_FORMAT))

    fun campo(data: LocalDate): String = data.format(CAMPO_FORMAT)

    private fun capitalizado(texto: String): String =
        texto.replaceFirstChar { if (it.isLowerCase()) it.titlecase(LOCALE) else it.toString() }
}

fun formatarDataPingo(isoData: String, fallback: String = "Selecionar data"): String =
    runCatching { LocalDate.parse(isoData).let(PingoDateFormats::campo) }.getOrDefault(fallback)

@Suppress("LongParameterList")
@Composable
fun PingoDateField(
    label: String,
    valueText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
    isError: Boolean = false,
    fieldTag: String? = null,
) {
    val colors = PingoTheme.colors
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(PingoSpacing.xs)) {
        PingoText(
            text = label,
            style = PingoTheme.typography.bodySmall,
            color = if (isError) colors.expense else colors.onSurfaceVariant,
        )
        PingoDateFieldBox(valueText = valueText, isError = isError, fieldTag = fieldTag, onClick = onClick)
        if (supportingText != null) {
            PingoText(
                text = supportingText,
                style = PingoTheme.typography.caption,
                color = if (isError) colors.expense else colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PingoDateFieldBox(valueText: String, isError: Boolean, fieldTag: String?, onClick: () -> Unit) {
    val colors = PingoTheme.colors
    val shape = RoundedCornerShape(PingoRadius.md)
    val baseMod = Modifier
        .fillMaxWidth()
        .heightIn(min = 56.dp)
        .background(color = colors.surface, shape = shape)
        .border(width = 1.5.dp, color = if (isError) colors.expense else colors.outline, shape = shape)
        .let { if (fieldTag != null) it.testTag(fieldTag) else it }
        .clickable(role = Role.Button, onClick = onClick)
        .padding(horizontal = PingoSpacing.lg)

    Row(
        modifier = baseMod,
        horizontalArrangement = Arrangement.spacedBy(PingoSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PingoIcon(
            imageVector = PingoIcons.CalendarDays,
            contentDescription = null,
            modifier = Modifier.size(22.dp),
            tint = if (isError) colors.expense else colors.primary,
        )
        PingoText(
            text = valueText,
            style = PingoTheme.typography.body,
            color = colors.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        PingoIcon(
            imageVector = if (isError) PingoIcons.TriangleAlert else PingoIcons.ChevronDown,
            contentDescription = if (isError) "Campo com erro" else null,
            modifier = Modifier.size(20.dp),
            tint = if (isError) colors.expense else colors.onSurfaceVariant,
        )
    }
}

@Suppress("LongParameterList")
@Composable
fun PingoDatePickerDialog(
    data: LocalDate,
    hoje: LocalDate,
    onSelecionar: (LocalDate) -> Unit,
    onFechar: () -> Unit,
    tituloCabecalho: String = "DATA SELECIONADA",
    permitirDatasFuturas: Boolean = false,
) {
    var mesVisivel by remember { mutableStateOf(YearMonth.from(data)) }
    var selecionada by remember { mutableStateOf(data) }
    val interacao = remember { MutableInteractionSource() }

    Dialog(
        onDismissRequest = onFechar,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(PingoTheme.colors.scrim)
                .clickable(interactionSource = interacao, indication = null) { onFechar() },
            contentAlignment = Alignment.Center,
        ) {
            CorpoDoDatePicker(
                tituloCabecalho = tituloCabecalho,
                mes = mesVisivel,
                selecionada = selecionada,
                hoje = hoje,
                permitirDatasFuturas = permitirDatasFuturas,
                gestos = DatePickerGestos(
                    onAnoAnterior = { mesVisivel = mesVisivel.minusYears(1) },
                    onAnoSeguinte = { mesVisivel = mesVisivel.plusYears(1) },
                    onIrParaHoje = {
                        mesVisivel = YearMonth.from(hoje)
                        selecionada = hoje
                    },
                    onMesAnterior = { mesVisivel = mesVisivel.minusMonths(1) },
                    onMesSeguinte = { mesVisivel = mesVisivel.plusMonths(1) },
                    onSelecionarDia = { selecionada = it },
                    onConfirmar = { onSelecionar(selecionada) },
                    onFechar = onFechar,
                ),
            )
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun CorpoDoDatePicker(
    tituloCabecalho: String,
    mes: YearMonth,
    selecionada: LocalDate,
    hoje: LocalDate,
    permitirDatasFuturas: Boolean,
    gestos: DatePickerGestos,
) {
    val interacao = remember { MutableInteractionSource() }
    val forma = RoundedCornerShape(PingoRadius.xl)

    Column(
        modifier = Modifier
            .padding(horizontal = PingoSpacing.xxxl)
            .fillMaxWidth()
            .pingoElevation(level = PingoElevationLevel.Level3, shape = forma)
            .background(color = PingoTheme.colors.surface, shape = forma)
            .clickable(interactionSource = interacao, indication = null) {}
            .padding(PingoSpacing.xxl)
            .testTag("calendario-do-lancamento"),
        verticalArrangement = Arrangement.spacedBy(PingoSpacing.md),
    ) {
        PingoText(text = tituloCabecalho, style = PingoTheme.typography.overline, color = PingoTheme.colors.onSurfaceVariant)
        PingoText(text = PingoDateFormats.cabecalho(selecionada), style = PingoTheme.typography.headline)
        DatePickerMesHeader(mes = mes, onAnterior = gestos.onMesAnterior, onSeguinte = gestos.onMesSeguinte)
        DatePickerAtalhos(onAnoAnterior = gestos.onAnoAnterior, onHoje = gestos.onIrParaHoje, onAnoSeguinte = gestos.onAnoSeguinte)
        DatePickerDiasSemana()
        DatePickerGradeDias(
            mes = mes,
            selecionada = selecionada,
            hoje = hoje,
            permitirDatasFuturas = permitirDatasFuturas,
            onSelecionar = gestos.onSelecionarDia,
        )
        DatePickerAcoes(onCancelar = gestos.onFechar, onConfirmar = gestos.onConfirmar)
    }
}

private data class DatePickerGestos(
    val onAnoAnterior: () -> Unit,
    val onAnoSeguinte: () -> Unit,
    val onIrParaHoje: () -> Unit,
    val onMesAnterior: () -> Unit,
    val onMesSeguinte: () -> Unit,
    val onSelecionarDia: (LocalDate) -> Unit,
    val onConfirmar: () -> Unit,
    val onFechar: () -> Unit,
)

@Composable
private fun DatePickerAtalhos(onAnoAnterior: () -> Unit, onHoje: () -> Unit, onAnoSeguinte: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(PingoSpacing.xs, Alignment.CenterHorizontally),
    ) {
        DatePickerAtalhoChip(rotulo = "-1 ano", testTag = "ano-anterior", onClick = onAnoAnterior)
        DatePickerAtalhoChip(rotulo = "Hoje", testTag = "calendario-hoje", onClick = onHoje)
        DatePickerAtalhoChip(rotulo = "+1 ano", testTag = "ano-seguinte", onClick = onAnoSeguinte)
    }
}

@Composable
private fun DatePickerAtalhoChip(rotulo: String, testTag: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .background(color = PingoTheme.colors.surfaceVariant, shape = RoundedCornerShape(PingoRadius.full))
            .testTag(testTag)
            .clickable(onClick = onClick)
            .padding(horizontal = PingoSpacing.md, vertical = PingoSpacing.xs),
        contentAlignment = Alignment.Center,
    ) {
        PingoText(text = rotulo, style = PingoTheme.typography.caption, color = PingoTheme.colors.onSurfaceVariant)
    }
}

@Composable
private fun DatePickerMesHeader(mes: YearMonth, onAnterior: () -> Unit, onSeguinte: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DatePickerMesNavButton(icone = PingoIcons.ChevronLeft, descricao = "Mês anterior", testTag = "mes-anterior", onClick = onAnterior)
        PingoText(text = PingoDateFormats.mes(mes), style = PingoTheme.typography.subtitle)
        DatePickerMesNavButton(icone = PingoIcons.ChevronRight, descricao = "Próximo mês", testTag = "mes-seguinte", onClick = onSeguinte)
    }
}

@Composable
private fun DatePickerMesNavButton(icone: ImageVector, descricao: String, testTag: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .testTag(testTag)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        PingoIcon(
            imageVector = icone,
            contentDescription = descricao,
            modifier = Modifier.size(20.dp),
            tint = PingoTheme.colors.onBackground,
        )
    }
}

@Composable
private fun DatePickerDiasSemana() {
    Row(modifier = Modifier.fillMaxWidth()) {
        PingoDateFormats.diasDaSemana.forEach { dia ->
            PingoText(
                text = dia,
                style = PingoTheme.typography.caption,
                color = PingoTheme.colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun DatePickerGradeDias(
    mes: YearMonth,
    selecionada: LocalDate,
    hoje: LocalDate,
    permitirDatasFuturas: Boolean,
    onSelecionar: (LocalDate) -> Unit,
) {
    val celulas = celulasDoMes(mes)
    Column(verticalArrangement = Arrangement.spacedBy(PingoSpacing.xs)) {
        celulas.chunked(DIAS_NA_SEMANA).forEach { semana ->
            Row(modifier = Modifier.fillMaxWidth()) {
                semana.forEach { data ->
                    Box(modifier = Modifier.weight(1f).height(40.dp), contentAlignment = Alignment.Center) {
                        if (data != null) {
                            DatePickerDiaCelula(
                                data = data,
                                selecionada = selecionada,
                                hoje = hoje,
                                permitirDatasFuturas = permitirDatasFuturas,
                                onSelecionar = onSelecionar,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DatePickerDiaCelula(
    data: LocalDate,
    selecionada: LocalDate,
    hoje: LocalDate,
    permitirDatasFuturas: Boolean,
    onSelecionar: (LocalDate) -> Unit,
) {
    val selecionado = data == selecionada
    val desabilitado = !permitirDatasFuturas && data.isAfter(hoje)
    val cor = when {
        selecionado -> PingoTheme.colors.onPrimary
        desabilitado -> PingoTheme.colors.onDisabled
        else -> PingoTheme.colors.onBackground
    }
    val todayOutline = if (data == hoje && !selecionado) {
        Modifier.border(1.5.dp, PingoTheme.colors.primary, RoundedCornerShape(PingoRadius.full))
    } else {
        Modifier
    }

    Box(
        modifier = Modifier
            .size(36.dp)
            .background(
                color = if (selecionado) PingoTheme.colors.primary else Color.Transparent,
                shape = RoundedCornerShape(PingoRadius.full),
            )
            .then(todayOutline)
            .testTag("dia-$data")
            .clickable(enabled = !desabilitado, onClick = { onSelecionar(data) }),
        contentAlignment = Alignment.Center,
    ) {
        PingoText(text = data.dayOfMonth.toString(), style = PingoTheme.typography.body, color = cor, textAlign = TextAlign.Center)
    }
}

@Composable
private fun DatePickerAcoes(onCancelar: () -> Unit, onConfirmar: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PingoButton(text = "Cancelar", onClick = onCancelar, type = PingoButtonType.Text)
        PingoButton(text = "Confirmar", onClick = onConfirmar, modifier = Modifier.testTag("confirmar-data"))
    }
}

private fun celulasDoMes(mes: YearMonth): List<LocalDate?> {
    val deslocamento = mes.atDay(1).dayOfWeek.value % DIAS_NA_SEMANA
    val dias = (1..mes.lengthOfMonth()).map { mes.atDay(it) }
    return List(deslocamento) { null } + dias
}

private const val DIAS_NA_SEMANA = 7
