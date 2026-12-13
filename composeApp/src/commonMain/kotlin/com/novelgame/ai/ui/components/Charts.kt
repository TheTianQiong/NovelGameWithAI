package com.novelgame.ai.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.novelgame.ai.core.model.ChartSeries
import com.novelgame.ai.core.model.TurnChart
import com.novelgame.ai.ui.theme.Palette

private fun seriesColors(p: Palette): List<Color> = listOf(
    p.accentBright, p.gold, p.pink, p.green, p.blue, p.purple, p.danger,
)

@Composable
fun ChartCard(chart: TurnChart, p: Palette, compact: Boolean = false) {
    NeonPanel(
        p,
        title = chart.title.ifBlank { "图表" },
        subtitle = listOfNotNull(
            chart.unit.takeIf { it.isNotBlank() },
            chart.note.takeIf { it.isNotBlank() }?.take(20),
        ).joinToString(" · ").ifBlank { null },
        accent = p.blue,
    ) {
        ChartBody(chart, p, compact)
    }
}

@Composable
fun ChartBody(chart: TurnChart, p: Palette, compact: Boolean = false) {
    val categories = chart.categories.ifEmpty {
        val n = chart.series.maxOfOrNull { it.values.size } ?: 0
        (1..n).map { it.toString() }
    }
    val series = chart.series.filter { it.values.isNotEmpty() }
    if (categories.isEmpty() || series.isEmpty()) {
        HintText("图表没有数据。", p)
        return
    }
    when (chart.kind) {
        "line" -> LineChartBody(chart, categories, series, p, compact)
        "pie" -> PieChartBody(chart, categories, series, p, compact)
        "progress" -> ProgressChartBody(chart, categories, series, p)
        else -> BarChartBody(chart, categories, series, p, compact)
    }
}

@Composable
private fun ChartLegend(series: List<ChartSeries>, p: Palette) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val colors = seriesColors(p)
        series.forEachIndexed { i, s ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(colors[i % colors.size]))
                Spacer(Modifier.width(4.dp))
                Text(
                    s.name.ifBlank { "系列${i + 1}" },
                    style = MaterialTheme.typography.labelSmall,
                    color = p.muted,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun BarChartBody(
    chart: TurnChart,
    categories: List<String>,
    series: List<ChartSeries>,
    p: Palette,
    compact: Boolean,
) {
    val colors = seriesColors(p)
    val max = if (chart.stacked) {
        categories.indices.maxOfOrNull { i -> series.sumOf { it.values.getOrElse(i) { 0.0 } } } ?: 1.0
    } else {
        series.maxOfOrNull { s -> s.values.maxOrNull() ?: 0.0 } ?: 1.0
    }.coerceAtLeast(1.0)
    Column {
        ChartLegend(series, p)
        Spacer(Modifier.height(3.dp))
        Text("最高 ${formatChartValue(max)}${chart.unit}", style = MaterialTheme.typography.labelSmall, color = p.muted)
        Spacer(Modifier.height(2.dp))
        Canvas(Modifier.fillMaxWidth().height(if (compact) 76.dp else 132.dp)) {
            val grid = p.border.copy(alpha = 0.55f)
            for (i in 0..3) {
                val y = size.height * i / 3f
                drawLine(grid, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
            }
            val groupW = size.width / categories.size
            categories.indices.forEach { ci ->
                val values = series.map { it.values.getOrElse(ci) { 0.0 } }
                if (chart.stacked) {
                    var bottom = size.height
                    val barW = groupW * 0.58f
                    val left = ci * groupW + (groupW - barW) / 2f
                    values.forEachIndexed { si, v ->
                        val h = (v / max).toFloat() * size.height
                        if (h > 0f) {
                            bottom -= h
                            drawRect(
                                colors[si % colors.size],
                                topLeft = Offset(left, bottom),
                                size = Size(barW, h),
                            )
                        }
                    }
                } else {
                    val barW = groupW * 0.72f / series.size
                    values.forEachIndexed { si, v ->
                        val h = (v / max).toFloat() * size.height
                        if (h > 0f) {
                            drawRect(
                                colors[si % colors.size],
                                topLeft = Offset(
                                    ci * groupW + groupW * 0.14f + si * barW,
                                    size.height - h,
                                ),
                                size = Size(barW * 0.82f, h),
                            )
                        }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth()) {
            categories.forEach { label ->
                Text(
                    label,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall,
                    color = p.muted,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun LineChartBody(
    chart: TurnChart,
    categories: List<String>,
    series: List<ChartSeries>,
    p: Palette,
    compact: Boolean,
) {
    val colors = seriesColors(p)
    val max = (series.maxOfOrNull { s -> s.values.maxOrNull() ?: 0.0 } ?: 1.0).coerceAtLeast(1.0)
    Column {
        ChartLegend(series, p)
        Spacer(Modifier.height(3.dp))
        Canvas(Modifier.fillMaxWidth().height(if (compact) 76.dp else 132.dp)) {
            val grid = p.border.copy(alpha = 0.55f)
            for (i in 0..3) {
                val y = size.height * i / 3f
                drawLine(grid, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
            }
            val n = categories.size
            series.forEachIndexed { si, s ->
                val color = colors[si % colors.size]
                val points = categories.indices.map { i ->
                    val x = if (n <= 1) size.width / 2f else size.width * (i + 0.5f) / n
                    val value = s.values.getOrElse(i) { 0.0 }
                    Offset(x, size.height - (value / max).toFloat() * size.height)
                }
                points.zipWithNext().forEach { (a, b) ->
                    drawLine(color, a, b, strokeWidth = 2.5f)
                }
                points.forEach { drawCircle(color, radius = 3.2f, center = it) }
            }
        }
        Row(Modifier.fillMaxWidth()) {
            categories.forEach { label ->
                Text(
                    label,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall,
                    color = p.muted,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun PieChartBody(
    chart: TurnChart,
    categories: List<String>,
    series: List<ChartSeries>,
    p: Palette,
    compact: Boolean,
) {
    val values = series.first().values
    val total = values.sum().takeIf { it > 0.0 } ?: 1.0
    val colors = seriesColors(p)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.size(if (compact) 86.dp else 128.dp)) {
            var start = -90f
            values.forEachIndexed { i, v ->
                val sweep = (v / total * 360f).toFloat()
                if (sweep > 0f) {
                    drawArc(
                        color = colors[i % colors.size],
                        startAngle = start,
                        sweepAngle = sweep,
                        useCenter = true,
                    )
                    start += sweep
                }
            }
            drawCircle(p.panel, radius = size.minDimension * 0.28f)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            categories.forEachIndexed { i, label ->
                val value = values.getOrElse(i) { 0.0 }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(colors[i % colors.size]))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        label,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        "${formatChartValue(value)}${chart.unit} · ${(value / total * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = p.muted,
                    )
                }
            }
        }
    }
}

@Composable
private fun ProgressChartBody(
    chart: TurnChart,
    categories: List<String>,
    series: List<ChartSeries>,
    p: Palette,
) {
    val values = series.first().values
    val max = (values.maxOrNull() ?: 1.0).coerceAtLeast(1.0)
    val color = seriesColors(p).first()
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        categories.forEachIndexed { i, label ->
            val value = values.getOrElse(i) { 0.0 }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.width(72.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Box(
                    Modifier
                        .weight(1f)
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(p.panelAlt)
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth((value / max).toFloat().coerceIn(0f, 1f))
                            .height(8.dp)
                            .background(color)
                    )
                }
                Spacer(Modifier.width(7.dp))
                Text(
                    "${formatChartValue(value)}${chart.unit}",
                    style = MaterialTheme.typography.labelSmall,
                    color = p.text,
                )
            }
        }
    }
}

fun formatChartValue(v: Double): String {
    val rounded = kotlin.math.round(v * 10.0) / 10.0
    return if (rounded % 1.0 == 0.0) rounded.toLong().toString() else rounded.toString()
}
