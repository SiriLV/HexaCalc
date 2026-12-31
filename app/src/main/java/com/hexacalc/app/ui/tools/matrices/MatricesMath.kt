package com.hexacalc.app.ui.tools.matrices

import kotlin.math.abs

typealias Matrix = Array<DoubleArray>

sealed interface LinearSystemResult {
    data class Unique(val solution: DoubleArray) : LinearSystemResult
    data object NoSolution : LinearSystemResult
    data object InfiniteSolutions : LinearSystemResult
}

object MatricesMath {
    private const val EPS = 1e-10

    fun identity(n: Int): Matrix = Array(n) { r -> DoubleArray(n) { c -> if (r == c) 1.0 else 0.0 } }

    fun zeros(n: Int): Matrix = Array(n) { DoubleArray(n) }

    fun copyOf(a: Matrix): Matrix = Array(a.size) { r -> a[r].copyOf() }

    fun add(a: Matrix, b: Matrix): Matrix =
        Array(a.size) { r -> DoubleArray(a[r].size) { c -> a[r][c] + b[r][c] } }

    fun subtract(a: Matrix, b: Matrix): Matrix =
        Array(a.size) { r -> DoubleArray(a[r].size) { c -> a[r][c] - b[r][c] } }

    fun multiply(a: Matrix, b: Matrix): Matrix {
        val n = a.size
        val m = b[0].size
        val kLen = b.size
        return Array(n) { r ->
            DoubleArray(m) { c ->
                var sum = 0.0
                for (k in 0 until kLen) sum += a[r][k] * b[k][c]
                clean(sum)
            }
        }
    }

    fun scale(a: Matrix, k: Double): Matrix =
        Array(a.size) { r -> DoubleArray(a[r].size) { c -> clean(a[r][c] * k) } }

    fun transpose(a: Matrix): Matrix =
        Array(a[0].size) { r -> DoubleArray(a.size) { c -> a[c][r] } }

    fun trace(a: Matrix): Double {
        var sum = 0.0
        for (i in a.indices) sum += a[i][i]
        return clean(sum)
    }

    fun determinant(a: Matrix): Double {
        val n = a.size
        val m = copyOf(a)
        var det = 1.0
        for (col in 0 until n) {
            var pivotRow = col
            for (r in col + 1 until n) {
                if (abs(m[r][col]) > abs(m[pivotRow][col])) pivotRow = r
            }
            if (abs(m[pivotRow][col]) < EPS) return 0.0
            if (pivotRow != col) {
                val tmp = m[col]
                m[col] = m[pivotRow]
                m[pivotRow] = tmp
                det = -det
            }
            val pivot = m[col][col]
            det *= pivot
            for (r in col + 1 until n) {
                val factor = m[r][col] / pivot
                for (c in col until n) m[r][c] -= factor * m[col][c]
            }
        }
        return clean(det)
    }

    fun inverse(a: Matrix): Matrix? {
        val n = a.size
        val aug = Array(n) { r ->
            DoubleArray(2 * n) { c ->
                if (c < n) a[r][c] else if (c - n == r) 1.0 else 0.0
            }
        }
        for (col in 0 until n) {
            var pivotRow = col
            for (r in col + 1 until n) {
                if (abs(aug[r][col]) > abs(aug[pivotRow][col])) pivotRow = r
            }
            if (abs(aug[pivotRow][col]) < EPS) return null
            if (pivotRow != col) {
                val tmp = aug[col]
                aug[col] = aug[pivotRow]
                aug[pivotRow] = tmp
            }
            val pivot = aug[col][col]
            for (c in 0 until 2 * n) aug[col][c] /= pivot
            for (r in 0 until n) {
                if (r != col) {
                    val factor = aug[r][col]
                    for (c in 0 until 2 * n) aug[r][c] -= factor * aug[col][c]
                }
            }
        }
        return Array(n) { r -> DoubleArray(n) { c -> clean(aug[r][c + n]) } }
    }

    fun rank(a: Matrix): Int {
        val rows = a.size
        val cols = a[0].size
        val m = copyOf(a)
        var r = 0
        for (col in 0 until cols) {
            if (r >= rows) break
            var pivotRow = r
            for (i in r + 1 until rows) {
                if (abs(m[i][col]) > abs(m[pivotRow][col])) pivotRow = i
            }
            if (abs(m[pivotRow][col]) < EPS) continue
            val tmp = m[r]
            m[r] = m[pivotRow]
            m[pivotRow] = tmp
            val pivot = m[r][col]
            for (c in col until cols) m[r][c] /= pivot
            for (i in 0 until rows) {
                if (i != r) {
                    val factor = m[i][col]
                    for (c in col until cols) m[i][c] -= factor * m[r][c]
                }
            }
            r++
        }
        return r
    }

    fun solveLinearSystem(a: Matrix, b: DoubleArray): LinearSystemResult {
        val n = a.size
        val aug = Array(n) { r ->
            DoubleArray(n + 1) { c -> if (c < n) a[r][c] else b[r] }
        }
        var pivotCount = 0
        var col = 0
        while (pivotCount < n && col < n) {
            var pivotRow = pivotCount
            for (r in pivotCount + 1 until n) {
                if (abs(aug[r][col]) > abs(aug[pivotRow][col])) pivotRow = r
            }
            if (abs(aug[pivotRow][col]) < EPS) {
                col++
                continue
            }
            val tmp = aug[pivotCount]
            aug[pivotCount] = aug[pivotRow]
            aug[pivotRow] = tmp
            val pivot = aug[pivotCount][col]
            for (c in col..n) aug[pivotCount][c] /= pivot
            for (r in 0 until n) {
                if (r != pivotCount) {
                    val factor = aug[r][col]
                    for (c in col..n) aug[r][c] -= factor * aug[pivotCount][c]
                }
            }
            pivotCount++
            col++
        }
        for (r in pivotCount until n) {
            if (abs(aug[r][n]) > EPS) return LinearSystemResult.NoSolution
        }
        if (pivotCount < n) return LinearSystemResult.InfiniteSolutions
        return LinearSystemResult.Unique(DoubleArray(n) { r -> clean(aug[r][n]) })
    }

    private fun clean(v: Double): Double = if (abs(v) < 1e-11) 0.0 else v
}
