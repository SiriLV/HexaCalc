package com.hexacalc.app.ui.tools.statistics

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.hexacalc.app.R
import com.hexacalc.app.data.AppSettings
import com.hexacalc.app.math.MathEngine
import com.hexacalc.app.ui.common.HeroResultCard
import com.hexacalc.app.ui.common.HexaTopBar
import com.hexacalc.app.ui.common.MetricTile
import com.hexacalc.app.ui.common.ToolCard
import com.hexacalc.app.ui.common.rememberGrowthProgress

private enum class StatsMode { SUMMARY, REGRESSION }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatisticsScreen(settings: AppSettings, onBack: () -> Unit) {
    var mode by remember { mutableStateOf(StatsMode.SUMMARY) }
    var dataText by remember { mutableStateOf("12, 15, 18, 22, 22, 25, 29, 31, 35, 42") }
    var pairsText by remember { mutableStateOf("1 2.1\n2 3.9\n3 6.2\n4 7.8\n5 10.3\n6 12.1") }
    var degree by remember { mutableIntStateOf(1) }

    val fmt = remember(settings) {
        { v: Double -> MathEngine.formatDouble(v, 4, settings.decimalSeparator, settings.grouping) }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = { HexaTopBar(stringResource(R.string.tool_statistics), onBack = onBack) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = mode == StatsMode.SUMMARY,
                        onClick = { mode = StatsMode.SUMMARY },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                    ) { Text(stringResource(R.string.stat_mode_summary)) }
                    SegmentedButton(
                        selected = mode == StatsMode.REGRESSION,
                        onClick = { mode = StatsMode.REGRESSION },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                    ) { Text(stringResource(R.string.stat_mode_regression)) }
                }
            }

            if (mode == StatsMode.SUMMARY) {
                val values = remember(dataText) { StatisticsMath.parseNumbers(dataText) }
                val summary = remember(values) { StatisticsMath.summarize(values) }

                item {
                    ToolCard {
                        OutlinedTextField(
                            value = dataText,
                            onValueChange = { dataText = it },
                            label = { Text(stringResource(R.string.stat_input_hint)) },
                            minLines = 2,
                            maxLines = 5,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                if (summary != null) {
                    item {
                        HeroResultCard(
                            label = stringResource(R.string.stat_mean),
                            value = fmt(summary.mean),
                            subtitle = "n = ${summary.count} · Σ = ${fmt(summary.sum)}",
                        )
                    }
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                MetricTile(stringResource(R.string.stat_median), fmt(summary.median), Modifier.weight(1f))
                                MetricTile(stringResource(R.string.stat_stddev_s), summary.sampleStdDev?.let(fmt) ?: "—", Modifier.weight(1f))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                MetricTile("Min", fmt(summary.min), Modifier.weight(1f))
                                MetricTile("Max", fmt(summary.max), Modifier.weight(1f))
                                MetricTile("IQR", fmt(summary.iqr), Modifier.weight(1f))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                MetricTile("Q1", fmt(summary.q1), Modifier.weight(1f))
                                MetricTile("Q3", fmt(summary.q3), Modifier.weight(1f))
                                MetricTile(stringResource(R.string.stat_stddev_p), fmt(summary.popStdDev), Modifier.weight(1f))
                            }
                            if (summary.modes.isNotEmpty()) {
                                MetricTile(stringResource(R.string.stat_mode), summary.modes.joinToString(", ") { fmt(it) }, Modifier.fillMaxWidth())
                            }
                        }
                    }
                    item {
                        HistogramCard(summary.bins, dataText)
                    }
                    item {
                        BoxPlotCard(summary, dataText)
                    }
                }
            } else {
                val points = remember(pairsText) { StatisticsMath.parsePairs(pairsText) }
                val reg = remember(points, degree) { StatisticsMath.polynomialRegression(points, degree) }

                item {
                    ToolCard {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = degree == 1, onClick = { degree = 1 }, label = { Text(stringResource(R.string.stat_linear)) })
                            FilterChip(selected = degree == 2, onClick = { degree = 2 }, label = { Text(stringResource(R.string.stat_quadratic)) })
                        }
                        OutlinedTextField(
                            value = pairsText,
                            onValueChange = { pairsText = it },
                            label = { Text(stringResource(R.string.stat_pairs_hint)) },
                            minLines = 4,
                            maxLines = 8,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                if (reg != null) {
                    val equation = if (degree == 1) {
                        "y = ${fmt(reg.coefficients[1])}·x + ${fmt(reg.coefficients[0])}"
                    } else {
                        "y = ${fmt(reg.coefficients[2])}·x² + ${fmt(reg.coefficients[1])}·x + ${fmt(reg.coefficients[0])}"
                    }
                    item {
                        HeroResultCard(
                            label = "R² = ${fmt(reg.rSquared)}",
                            value = equation,
                        )
                    }
                    item {
                        ScatterPlotCard(points, reg, "$pairsText|$degree")
                    }
                }
            }
        }
    }
}

@Composable
private fun HistogramCard(bins: List<Int>, animKey: Any?) {
    val progress by rememberGrowthProgress(animKey, 0.5)
    val maxCount = (bins.maxOrNull() ?: 1).coerceAtLeast(1)
    val primary = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.surfaceContainerHighest

    ToolCard(title = stringResource(R.string.stat_histogram)) {
        Canvas(modifier = Modifier.fillMaxWidth().height(130.dp)) {
            val gap = 8f
            val barW = ((size.width - gap * (bins.size - 1)) / bins.size).coerceAtLeast(6f)
            val corner = CornerRadius(6f, 6f)
            bins.forEachIndexed { idx, count ->
                val x = idx * (barW + gap)
                drawRoundRect(track, Offset(x, 0f), Size(barW, size.height), corner)
                val barH = size.height * (count.toFloat() / maxCount) * progress
                if (barH > 0f) {
                    drawRoundRect(primary, Offset(x, size.height - barH), Size(barW, barH), corner)
                }
            }
        }
    }
}

@Composable
private fun BoxPlotCard(s: StatsSummary, animKey: Any?) {
    val progress by rememberGrowthProgress(animKey, 0.45)
    val primary = MaterialTheme.colorScheme.primary
    val accent = MaterialTheme.colorScheme.tertiary
    val span = (s.max - s.min).takeIf { it > 0.0 } ?: 1.0

    ToolCard(title = stringResource(R.string.stat_boxplot)) {
        Canvas(modifier = Modifier.fillMaxWidth().height(72.dp)) {
            val midY = size.height / 2f
            fun px(v: Double): Float = ((v - s.min) / span * (size.width - 24f) + 12f).toFloat()
            val xMin = px(s.min)
            val xQ1 = px(s.q1)
            val xMed = px(s.median)
            val xQ3 = px(s.q3)
            val xMax = px(s.max)
            val half = 18f * progress
            drawLine(primary, Offset(xMin, midY), Offset(xMax, midY), strokeWidth = 4f)
            drawLine(primary, Offset(xMin, midY - half), Offset(xMin, midY + half), strokeWidth = 4f)
            drawLine(primary, Offset(xMax, midY - half), Offset(xMax, midY + half), strokeWidth = 4f)
            drawRoundRect(
                color = primary.copy(alpha = 0.28f),
                topLeft = Offset(xQ1, midY - half),
                size = Size((xQ3 - xQ1).coerceAtLeast(2f) * progress, half * 2f),
                cornerRadius = CornerRadius(6f, 6f),
            )
            drawRoundRect(
                color = primary,
                topLeft = Offset(xQ1, midY - half),
                size = Size((xQ3 - xQ1).coerceAtLeast(2f) * progress, half * 2f),
                cornerRadius = CornerRadius(6f, 6f),
                style = Stroke(3f),
            )
            drawLine(accent, Offset(xMed, midY - half), Offset(xMed, midY + half), strokeWidth = 5f)
        }
    }
}

@Composable
private fun ScatterPlotCard(points: List<Pair<Double, Double>>, reg: RegressionResult, animKey: Any?) {
    val progress by rememberGrowthProgress(animKey, 0.5)
    val primary = MaterialTheme.colorScheme.primary
    val accent = MaterialTheme.colorScheme.tertiary
    val grid = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)

    ToolCard(title = stringResource(R.string.stat_scatter)) {
        Canvas(modifier = Modifier.fillMaxWidth().height(180.dp)) {
            val minX = points.minOf { it.first }
            val maxX = points.maxOf { it.first }
            val minY = minOf(points.minOf { it.second }, reg.predict(minX), reg.predict(maxX))
            val maxY = maxOf(points.maxOf { it.second }, reg.predict(minX), reg.predict(maxX))
            val dx = (maxX - minX).takeIf { it > 0.0 } ?: 1.0
            val dy = (maxY - minY).takeIf { it > 0.0 } ?: 1.0
            val pad = 20f

            fun sx(x: Double) = pad + ((x - minX) / dx * (size.width - 2 * pad)).toFloat()
            fun sy(y: Double) = size.height - pad - ((y - minY) / dy * (size.height - 2 * pad)).toFloat()

            drawRect(grid, Offset(pad, pad), Size(size.width - 2 * pad, size.height - 2 * pad), style = Stroke(1.5f))

            val path = Path()
            val steps = 80
            val drawnSteps = (steps * progress).toInt().coerceAtLeast(1)
            for (i in 0..drawnSteps) {
                val x = minX + dx * i / steps
                val y = reg.predict(x)
                if (i == 0) path.moveTo(sx(x), sy(y)) else path.lineTo(sx(x), sy(y))
            }
            drawPath(path, accent, style = Stroke(4.5f))

            points.forEach { (x, y) ->
                drawCircle(primary, radius = 8f, center = Offset(sx(x), sy(y)))
            }
        }
    }
}
