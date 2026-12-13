package com.novelgame.ai.core.model

import kotlinx.serialization.Serializable

@Serializable
data class ChartSeries(
    val name: String = "",
    val values: List<Double> = emptyList(),
)

/**
 * AI 只输出图表数据，客户端用 Skia 本地绘制，避免 Markdown/LaTeX 表格和图片。
 * kind: bar | line | pie | progress
 */
@Serializable
data class TurnChart(
    val kind: String = "bar",
    val title: String = "",
    val categories: List<String> = emptyList(),
    val series: List<ChartSeries> = emptyList(),
    val unit: String = "",
    val note: String = "",
    val stacked: Boolean = false,
)
