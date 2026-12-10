package com.pingo.core.designsystem.component.chart

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pingo.core.designsystem.component.PingoText
import com.pingo.core.designsystem.theme.PingoRadius
import com.pingo.core.designsystem.theme.PingoSpacing
import com.pingo.core.designsystem.theme.PingoTheme
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil

fun computeBarFractions(points: List<PingoIncomeExpensePoint>): List<Pair<Float, Float>> {
    if (points.isEmpty()) return emptyList()
    val maxVal = computeNiceAxisMax(points)
    if (maxVal <= 0.0) return List(points.size) { 0f to 0f }
    return points.map { point ->
        val inc = (sanitizeAmount(point.income) / maxVal).toFloat().coerceIn(0f, 1f)
        val exp = (sanitizeAmount(point.expense) / maxVal).toFloat().coerceIn(0f, 1f)
        inc to exp
    }
}

private fun sanitizeAmount(value: Double): Double = if (value.isFinite() && value > 0.0) value else 0.0

private fun computeNiceAxisMax(points: List<PingoIncomeExpensePoint>): Double {
    val rawMax = points.maxOfOrNull { maxOf(sanitizeAmount(it.income), sanitizeAmount(it.expense)) } ?: 0.0
    if (rawMax <= 0.0) return 0.0
    val step = when {
        rawMax <= 600.0 -> 200.0
        rawMax <= 3_000.0 -> 1_000.0
        rawMax <= 9_000.0 -> 2_000.0
        else -> 5_000.0
    }
    return ceil(rawMax / step) * step
}

internal fun formatCompactAxisValue(value: Double): String {
    if (value <= 0.0) return "0"
    return if (value >= 1_000.0) {
        val thousands = value / 1_000.0
        if (thousands % 1.0 == 0.0) "${thousands.toInt()}k" else String.format(Locale("pt", "BR"), "%.1fk", thousands)
    } else {
        value.toInt().toString()
    }
}

internal fun formatCompactNetDelta(income: Double, expense: Double): String {
    val diff = sanitizeAmount(income) - sanitizeAmount(expense)
    val sign = if (diff >= 0.0) "+" else "-"
    val absDiff = abs(diff)
    return if (absDiff >= 1_000.0) {
        String.format(Locale("pt", "BR"), "%s%.1fk", sign, absDiff / 1_000.0)
    } else {
        "$sign${absDiff.toInt()}"
    }
}

@Suppress("LongParameterList")
@Composable
fun PingoIncomeExpenseBars(
    points: List<PingoIncomeExpensePoint>,
    modifier: Modifier = Modifier,
    incomeLabel: String = "Receitas",
    expenseLabel: String = "Despesas",
    expenseColorOverride: Color? = null,
    headerBadgeText: String? = null,
    headerBadgePositive: Boolean = true,
    summaryMetrics: List<PingoChartSummaryMetric> = emptyList(),
    barChartHeight: Dp = 140.dp,
    onSelectMonth: ((Int) -> Unit)? = null,
) {
    val colors = PingoTheme.colors
    val axisMax = computeNiceAxisMax(points)
    val fractions = computeBarFractions(points)
    val baseExpenseColor = expenseColorOverride ?: colors.expense

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(PingoSpacing.md),
    ) {
        IncomeExpenseHeader(
            incomeLabel = incomeLabel,
            expenseLabel = expenseLabel,
            expenseColor = baseExpenseColor,
            badgeText = headerBadgeText,
            badgePositive = headerBadgePositive,
        )
        if (points.isNotEmpty()) {
            BarsWithYAxis(
                points = points,
                fractions = fractions,
                axisMax = axisMax,
                baseExpenseColor = baseExpenseColor,
                barChartHeight = barChartHeight,
                onSelectMonth = onSelectMonth,
            )
        }
        if (summaryMetrics.isNotEmpty()) {
            ChartSummaryGrid(metrics = summaryMetrics)
        }
    }
}

@Composable
private fun IncomeExpenseHeader(
    incomeLabel: String,
    expenseLabel: String,
    expenseColor: Color,
    badgeText: String?,
    badgePositive: Boolean,
) {
    val colors = PingoTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(PingoSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LegendDotItem(color = colors.income, label = incomeLabel)
            LegendDotItem(color = expenseColor, label = expenseLabel)
        }
        if (badgeText != null) {
            val bg = if (badgePositive) colors.incomeContainer else colors.expenseContainer
            val fg = if (badgePositive) colors.income else colors.expense
            Box(
                modifier = Modifier
                    .background(color = bg, shape = RoundedCornerShape(PingoRadius.sm))
                    .padding(horizontal = PingoSpacing.sm, vertical = 3.dp),
            ) {
                PingoText(text = badgeText, style = PingoTheme.typography.labelSmall, color = fg, maxLines = 1)
            }
        }
    }
}

@Composable
private fun LegendDotItem(color: Color, label: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .background(color = color, shape = RoundedCornerShape(3.dp)),
        )
        PingoText(text = label, style = PingoTheme.typography.caption, color = PingoTheme.colors.onSurfaceVariant, maxLines = 1)
    }
}

@Suppress("LongParameterList")
@Composable
private fun BarsWithYAxis(
    points: List<PingoIncomeExpensePoint>,
    fractions: List<Pair<Float, Float>>,
    axisMax: Double,
    baseExpenseColor: Color,
    barChartHeight: Dp,
    onSelectMonth: ((Int) -> Unit)?,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(PingoSpacing.xs),
        verticalAlignment = Alignment.Bottom,
    ) {
        YAxisColumn(axisMax = axisMax, barChartHeight = barChartHeight)
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                points.forEachIndexed { index, point ->
                    val (incFrac, expFrac) = fractions[index]
                    MonthBarColumn(
                        point = point,
                        incomeFraction = incFrac,
                        expenseFraction = expFrac,
                        baseExpenseColor = baseExpenseColor,
                        barChartHeight = barChartHeight,
                        modifier = Modifier.weight(1f),
                        onClick = onSelectMonth?.let { cb -> { cb(index) } },
                    )
                }
            }
        }
    }
}

@Composable
private fun YAxisColumn(axisMax: Double, barChartHeight: Dp) {
    val labels = listOf(
        formatCompactAxisValue(axisMax),
        formatCompactAxisValue(axisMax * 2.0 / 3.0),
        formatCompactAxisValue(axisMax / 3.0),
        "0",
    )
    Column(
        modifier = Modifier
            .width(28.dp)
            .padding(bottom = 22.dp)
            .height(barChartHeight),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.End,
    ) {
        labels.forEach { label ->
            PingoText(text = label, style = PingoTheme.typography.caption, color = PingoTheme.colors.onSurfaceVariant, maxLines = 1)
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun MonthBarColumn(
    point: PingoIncomeExpensePoint,
    incomeFraction: Float,
    expenseFraction: Float,
    baseExpenseColor: Color,
    barChartHeight: Dp,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val colors = PingoTheme.colors
    val alpha = if (point.isHighlighted) 1f else 0.55f
    val expenseBarColor = if (point.isDeficit) colors.expense else baseExpenseColor.copy(alpha = alpha)
    val deltaText = point.netLabel ?: formatCompactNetDelta(point.income, point.expense)
    val colBg = when {
        point.isDeficit && point.isHighlighted -> colors.expenseContainer
        point.isHighlighted -> colors.surfaceVariant
        else -> Color.Transparent
    }
    val clickMod = if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp))
            .background(colBg)
            .then(clickMod)
            .padding(top = 4.dp, bottom = 2.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = "${point.monthLabel}: receitas ${point.incomeFormatted}, despesas ${point.expenseFormatted}"
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        PingoText(text = deltaText, style = PingoTheme.typography.caption, color = netDeltaColor(point, deltaText), maxLines = 1)
        MonthBarPair(
            incomeFraction = incomeFraction,
            expenseFraction = expenseFraction,
            incomeColor = colors.income.copy(alpha = alpha),
            expenseColor = expenseBarColor,
            height = barChartHeight - 20.dp,
        )
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(colors.outlineVariant))
        MonthAxisLabel(point = point)
    }
}

@Composable
private fun netDeltaColor(point: PingoIncomeExpensePoint, deltaText: String): Color {
    val colors = PingoTheme.colors
    return when {
        point.isDeficit || deltaText.startsWith("-") -> colors.expense
        point.isHighlighted -> colors.income
        else -> colors.onSurfaceVariant
    }
}

@Composable
private fun MonthBarPair(incomeFraction: Float, expenseFraction: Float, incomeColor: Color, expenseColor: Color, height: Dp) {
    Row(
        modifier = Modifier.height(height),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        SingleBar(fraction = incomeFraction, color = incomeColor)
        SingleBar(fraction = expenseFraction, color = expenseColor)
    }
}

@Composable
private fun MonthAxisLabel(point: PingoIncomeExpensePoint) {
    val colors = PingoTheme.colors
    val color = when {
        point.isDeficit -> colors.expense
        point.isHighlighted -> colors.primary
        else -> colors.onSurfaceVariant
    }
    val style = if (point.isHighlighted || point.isDeficit) {
        PingoTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
    } else {
        PingoTheme.typography.caption
    }
    PingoText(text = point.monthLabel, style = style, color = color, maxLines = 1)
}

@Composable
private fun SingleBar(fraction: Float, color: Color) {
    val barShape = RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp, bottomStart = 2.dp, bottomEnd = 2.dp)
    Box(
        modifier = Modifier
            .width(11.dp)
            .fillMaxHeight(fraction.coerceIn(0f, 1f))
            .background(color = color, shape = barShape),
    )
}

@Composable
private fun ChartSummaryGrid(metrics: List<PingoChartSummaryMetric>) {
    val colors = PingoTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(color = colors.surfaceVariant, shape = RoundedCornerShape(PingoRadius.md))
            .padding(horizontal = PingoSpacing.md, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(PingoSpacing.sm),
    ) {
        metrics.forEach { metric ->
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                PingoText(
                    text = metric.label,
                    style = PingoTheme.typography.caption,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                PingoText(
                    text = metric.value,
                    style = PingoTheme.typography.amountSmall,
                    color = metric.valueColor ?: colors.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
