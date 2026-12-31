package com.hexacalc.app.ui.tools.statistics

import com.hexacalc.app.ui.tools.matrices.LinearSystemResult
import com.hexacalc.app.ui.tools.matrices.MatricesMath
import kotlin.math.ceil
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sqrt

data class StatsSummary(
    val count: Int,
    val sum: Double,
    val mean: Double,
    val median: Double,
    val modes: List<Double>,
    val min: Double,
    val max: Double,
    val range: Double,
    val q1: Double,
    val q3: Double,
    val iqr: Double,
    val popVariance: Double,
    val popStdDev: Double,
    val sampleVariance: Double?,
    val sampleStdDev: Double?,
    val bins: List<Int>,
)

data class RegressionResult(
    val coefficients: DoubleArray,
    val rSquared: Double,
) {
    fun predict(x: Double): Double =
        coefficients.indices.sumOf { i -> coefficients[i] * x.pow(i) }
}

object StatisticsMath {
    fun parseNumbers(raw: String): List<Double> =
        raw.split(Regex("[\\s,;]+"))
            .mapNotNull { token ->
                val cleaned = token.replace('−', '-').trim()
                cleaned.toDoubleOrNull()?.takeIf { it.isFinite() }
            }

    fun parsePairs(raw: String): List<Pair<Double, Double>> =
        raw.lines()
            .mapNotNull { line ->
                val parts = line.trim().split(Regex("[\\s,;]+")).filter { it.isNotBlank() }
                if (parts.size < 2) null
                else {
                    val x = parts[0].replace('−', '-').toDoubleOrNull()
                    val y = parts[1].replace('−', '-').toDoubleOrNull()
                    if (x != null && y != null && x.isFinite() && y.isFinite()) x to y else null
                }
            }

    fun summarize(values: List<Double>): StatsSummary? {
        if (values.isEmpty()) return null
        val sorted = values.sorted()
        val n = sorted.size
        val sum = sorted.sum()
        val mean = sum / n
        val min = sorted.first()
        val max = sorted.last()
        val median = percentile(sorted, 0.5)
        val q1 = percentile(sorted, 0.25)
        val q3 = percentile(sorted, 0.75)

        val freq = sorted.groupingBy { it }.eachCount()
        val maxFreq = freq.values.maxOrNull() ?: 1
        val modes = if (maxFreq > 1) freq.filterValues { it == maxFreq }.keys.sorted() else emptyList()

        val sumSq = sorted.sumOf { (it - mean) * (it - mean) }
        val popVar = sumSq / n
        val sampleVar = if (n > 1) sumSq / (n - 1) else null

        val binCount = ceil(1.0 + 3.322 * ln(n.toDouble().coerceAtLeast(1.0)) / ln(2.0)).toInt().coerceIn(5, 10)
        val bins = IntArray(binCount)
        if (max == min) {
            bins[binCount / 2] = n
        } else {
            val width = (max - min) / binCount
            sorted.forEach { v ->
                val idx = ((v - min) / width).toInt().coerceIn(0, binCount - 1)
                bins[idx]++
            }
        }

        return StatsSummary(
            count = n,
            sum = sum,
            mean = mean,
            median = median,
            modes = modes,
            min = min,
            max = max,
            range = max - min,
            q1 = q1,
            q3 = q3,
            iqr = q3 - q1,
            popVariance = popVar,
            popStdDev = sqrt(popVar),
            sampleVariance = sampleVar,
            sampleStdDev = sampleVar?.let(::sqrt),
            bins = bins.toList(),
        )
    }

    fun polynomialRegression(points: List<Pair<Double, Double>>, degree: Int): RegressionResult? {
        if (degree !in 1..2 || points.size < degree + 1) return null
        val m = degree + 1
        val normal = Array(m) { DoubleArray(m) }
        val rhs = DoubleArray(m)
        for ((x, y) in points) {
            for (r in 0 until m) {
                val xr = x.pow(r)
                rhs[r] += xr * y
                for (c in 0 until m) normal[r][c] += x.pow(r + c)
            }
        }
        val solved = MatricesMath.solveLinearSystem(normal, rhs)
        val coeffs = (solved as? LinearSystemResult.Unique)?.solution ?: return null
        val meanY = points.sumOf { it.second } / points.size
        val ssTot = points.sumOf { (it.second - meanY).pow(2) }
        val ssRes = points.sumOf { (x, y) ->
            val pred = coeffs.indices.sumOf { i -> coeffs[i] * x.pow(i) }
            (y - pred).pow(2)
        }
        val r2 = if (ssTot == 0.0) 1.0 else (1.0 - ssRes / ssTot).coerceIn(-1.0, 1.0)
        return RegressionResult(coeffs, r2)
    }

    private fun percentile(sorted: List<Double>, p: Double): Double {
        if (sorted.size == 1) return sorted[0]
        val pos = p * (sorted.size - 1)
        val lo = pos.toInt()
        val hi = (lo + 1).coerceAtMost(sorted.lastIndex)
        val frac = pos - lo
        return sorted[lo] + frac * (sorted[hi] - sorted[lo])
    }
}
