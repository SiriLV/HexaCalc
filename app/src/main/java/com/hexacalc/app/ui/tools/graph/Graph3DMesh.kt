package com.hexacalc.app.ui.tools.graph

import com.hexacalc.app.math.AngleMode
import com.hexacalc.app.math.MathEngine
import kotlin.math.sqrt

data class Vec3(val x: Float, val y: Float, val z: Float)

data class MeshQuad(
    val p0: Vec3,
    val p1: Vec3,
    val p2: Vec3,
    val p3: Vec3,
    val normal: Vec3,
    val colorT: Float,
)

data class Graph3DMeshData(
    val quads: List<MeshQuad>,
    val xLabel: String,
    val yLabel: String,
    val zLabel: String,
    val valid: Boolean,
)

object Graph3DMeshBuilder {
    /** Splits "lhs = rhs" into "(lhs)-(rhs)" so implicit equations work with or without '='. */
    fun compileImplicit(raw: String): MathEngine.CompiledExpression? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        val normalized = if ('=' in trimmed) {
            val parts = trimmed.split('=')
            if (parts.size != 2 || parts[0].isBlank() || parts[1].isBlank()) return null
            "(${parts[0]})-(${parts[1]})"
        } else {
            trimmed
        }
        return MathEngine.compile(normalized)
    }

    /** Builds a normalized [-1..1]³ mesh for explicit z = f(x, y). */
    fun buildExplicit(expression: String, range: Double, resolution: Int): Graph3DMeshData {
        val compiled = MathEngine.compile(expression)
            ?: return Graph3DMeshData(emptyList(), "X", "Y", "Z", valid = false)
        val n = resolution.coerceIn(10, 28)
        val step = (2.0 * range) / n
        val grid = Array(n + 1) { i ->
            val x = -range + i * step
            DoubleArray(n + 1) { j ->
                val y = -range + j * step
                compiled.evaluate(x, y, AngleMode.RAD)?.coerceIn(-range * 2.5, range * 2.5) ?: Double.NaN
            }
        }
        var zMin = Double.POSITIVE_INFINITY
        var zMax = Double.NEGATIVE_INFINITY
        for (i in 0..n) for (j in 0..n) {
            val v = grid[i][j]
            if (v.isFinite()) {
                if (v < zMin) zMin = v
                if (v > zMax) zMax = v
            }
        }
        if (!zMin.isFinite() || !zMax.isFinite()) {
            return Graph3DMeshData(emptyList(), "X", "Y", "Z", valid = false)
        }
        val zSpan = (zMax - zMin).takeIf { it > 1e-6 } ?: 1.0
        val zMid = (zMin + zMax) * 0.5
        val quads = ArrayList<MeshQuad>(n * n)
        for (i in 0 until n) {
            val nx0 = (-1.0 + 2.0 * i / n).toFloat()
            val nx1 = (-1.0 + 2.0 * (i + 1) / n).toFloat()
            for (j in 0 until n) {
                val z00 = grid[i][j]
                val z10 = grid[i + 1][j]
                val z11 = grid[i + 1][j + 1]
                val z01 = grid[i][j + 1]
                if (!z00.isFinite() || !z10.isFinite() || !z11.isFinite() || !z01.isFinite()) continue
                val ny0 = (-1.0 + 2.0 * j / n).toFloat()
                val ny1 = (-1.0 + 2.0 * (j + 1) / n).toFloat()
                val p0 = Vec3(nx0, ny0, ((z00 - zMid) / zSpan * 1.1).toFloat())
                val p1 = Vec3(nx1, ny0, ((z10 - zMid) / zSpan * 1.1).toFloat())
                val p2 = Vec3(nx1, ny1, ((z11 - zMid) / zSpan * 1.1).toFloat())
                val p3 = Vec3(nx0, ny1, ((z01 - zMid) / zSpan * 1.1).toFloat())
                val avgZ = (z00 + z10 + z11 + z01) * 0.25
                val t = ((avgZ - zMin) / zSpan).toFloat().coerceIn(0f, 1f)
                quads += MeshQuad(p0, p1, p2, p3, quadNormal(p0, p1, p2, p3), t)
            }
        }
        return Graph3DMeshData(
            quads = quads,
            xLabel = "X (±${trimNum(range)})",
            yLabel = "Y (±${trimNum(range)})",
            zLabel = "Z [${trimNum(zMin)}..${trimNum(zMax)}]",
            valid = quads.isNotEmpty(),
        )
    }

    /**
     * Builds a smooth implicit isosurface mesh for F(x, y, z) = 0 using Naive Surface Nets.
     * Supports arbitrary equations in x, y, and z (spheres, tori, cones, hyperboloids, gyroids).
     */
    fun buildImplicit(expression: String, range: Double, resolution: Int): Graph3DMeshData {
        val compiled = compileImplicit(expression)
            ?: return Graph3DMeshData(emptyList(), "X", "Y", "Z", valid = false)
        val n = resolution.coerceIn(10, 20)
        val side = n + 1
        val step = (2.0 * range) / n
        val field = DoubleArray(side * side * side)
        fun idx(i: Int, j: Int, k: Int) = (i * side + j) * side + k

        var anyFinite = false
        for (i in 0..n) {
            val x = -range + i * step
            for (j in 0..n) {
                val y = -range + j * step
                for (k in 0..n) {
                    val z = -range + k * step
                    val v = compiled.evaluate(x, y, AngleMode.RAD, z = z) ?: Double.NaN
                    field[idx(i, j, k)] = v
                    if (v.isFinite()) anyFinite = true
                }
            }
        }
        if (!anyFinite) return Graph3DMeshData(emptyList(), "X", "Y", "Z", valid = false)

        // Vertex index per active cell (-1 if cell contains no surface crossing)
        val cellVert = IntArray(n * n * n) { -1 }
        fun cIdx(i: Int, j: Int, k: Int) = (i * n + j) * n + k
        val verts = ArrayList<Vec3>()

        // 12 edges of unit cube using corner indices (di, dj, dk)
        val corners = arrayOf(
            intArrayOf(0, 0, 0), intArrayOf(1, 0, 0), intArrayOf(0, 1, 0), intArrayOf(1, 1, 0),
            intArrayOf(0, 0, 1), intArrayOf(1, 0, 1), intArrayOf(0, 1, 1), intArrayOf(1, 1, 1),
        )
        val edges = arrayOf(
            0 to 1, 2 to 3, 4 to 5, 6 to 7,
            0 to 2, 1 to 3, 4 to 6, 5 to 7,
            0 to 4, 1 to 5, 2 to 6, 3 to 7,
        )

        val cv = DoubleArray(8)
        for (i in 0 until n) for (j in 0 until n) for (k in 0 until n) {
            var negCount = 0
            var validCorners = true
            for (c in 0 until 8) {
                val v = field[idx(i + corners[c][0], j + corners[c][1], k + corners[c][2])]
                if (!v.isFinite()) { validCorners = false; break }
                cv[c] = v
                if (v < 0.0) negCount++
            }
            if (!validCorners || negCount == 0 || negCount == 8) continue

            var sx = 0.0
            var sy = 0.0
            var sz = 0.0
            var count = 0
            for ((a, b) in edges) {
                val va = cv[a]
                val vb = cv[b]
                if ((va < 0.0) == (vb < 0.0)) continue
                val denom = vb - va
                val t = if (kotlin.math.abs(denom) > 1e-12) (-va / denom).coerceIn(0.0, 1.0) else 0.5
                sx += corners[a][0] + t * (corners[b][0] - corners[a][0])
                sy += corners[a][1] + t * (corners[b][1] - corners[a][1])
                sz += corners[a][2] + t * (corners[b][2] - corners[a][2])
                count++
            }
            if (count == 0) continue
            val gx = i + sx / count
            val gy = j + sy / count
            val gz = k + sz / count
            cellVert[cIdx(i, j, k)] = verts.size
            verts += Vec3(
                x = (-1.0 + 2.0 * gx / n).toFloat(),
                y = (-1.0 + 2.0 * gy / n).toFloat(),
                z = (-1.0 + 2.0 * gz / n).toFloat(),
            )
        }

        if (verts.isEmpty()) return Graph3DMeshData(emptyList(), "X", "Y", "Z", valid = false)

        val quads = ArrayList<MeshQuad>(verts.size)
        fun emitQuad(a: Int, b: Int, c: Int, d: Int) {
            if (a < 0 || b < 0 || c < 0 || d < 0) return
            val p0 = verts[a]; val p1 = verts[b]; val p2 = verts[c]; val p3 = verts[d]
            val avgZ = (p0.z + p1.z + p2.z + p3.z) * 0.25f
            val colorT = ((avgZ + 1f) * 0.5f).coerceIn(0f, 1f)
            quads += MeshQuad(p0, p1, p2, p3, quadNormal(p0, p1, p2, p3), colorT)
        }

        // X-axis interior edges (i -> i+1) at fixed (j, k) in 1..n-1
        for (i in 0 until n) for (j in 1 until n) for (k in 1 until n) {
            val v0 = field[idx(i, j, k)]
            val v1 = field[idx(i + 1, j, k)]
            if (v0.isFinite() && v1.isFinite() && (v0 < 0.0) != (v1 < 0.0)) {
                emitQuad(cellVert[cIdx(i, j - 1, k - 1)], cellVert[cIdx(i, j, k - 1)], cellVert[cIdx(i, j, k)], cellVert[cIdx(i, j - 1, k)])
            }
        }
        // Y-axis interior edges (j -> j+1)
        for (i in 1 until n) for (j in 0 until n) for (k in 1 until n) {
            val v0 = field[idx(i, j, k)]
            val v1 = field[idx(i, j + 1, k)]
            if (v0.isFinite() && v1.isFinite() && (v0 < 0.0) != (v1 < 0.0)) {
                emitQuad(cellVert[cIdx(i - 1, j, k - 1)], cellVert[cIdx(i, j, k - 1)], cellVert[cIdx(i, j, k)], cellVert[cIdx(i - 1, j, k)])
            }
        }
        // Z-axis interior edges (k -> k+1)
        for (i in 1 until n) for (j in 1 until n) for (k in 0 until n) {
            val v0 = field[idx(i, j, k)]
            val v1 = field[idx(i, j, k + 1)]
            if (v0.isFinite() && v1.isFinite() && (v0 < 0.0) != (v1 < 0.0)) {
                emitQuad(cellVert[cIdx(i - 1, j - 1, k)], cellVert[cIdx(i, j - 1, k)], cellVert[cIdx(i, j, k)], cellVert[cIdx(i - 1, j, k)])
            }
        }

        return Graph3DMeshData(
            quads = quads,
            xLabel = "X (±${trimNum(range)})",
            yLabel = "Y (±${trimNum(range)})",
            zLabel = "Z (±${trimNum(range)})",
            valid = quads.isNotEmpty(),
        )
    }

    /** Builds a normalized parametric surface mesh for separate x(u,v), y(u,v), z(u,v) expressions. */
    fun buildParametric(
        exprX: String,
        exprY: String,
        exprZ: String,
        uMin: Double,
        uMax: Double,
        vMin: Double,
        vMax: Double,
        resolution: Int,
    ): Graph3DMeshData {
        val cx = MathEngine.compile(exprX) ?: return Graph3DMeshData(emptyList(), "X", "Y", "Z", valid = false)
        val cy = MathEngine.compile(exprY) ?: return Graph3DMeshData(emptyList(), "X", "Y", "Z", valid = false)
        val cz = MathEngine.compile(exprZ) ?: return Graph3DMeshData(emptyList(), "X", "Y", "Z", valid = false)
        if (!uMin.isFinite() || !uMax.isFinite() || !vMin.isFinite() || !vMax.isFinite() || uMax <= uMin || vMax <= vMin) {
            return Graph3DMeshData(emptyList(), "X", "Y", "Z", valid = false)
        }
        val n = resolution.coerceIn(10, 28)
        val du = (uMax - uMin) / n
        val dv = (vMax - vMin) / n
        val pts = Array(n + 1) { Array<Vec3?>(n + 1) { null } }

        var minX = Double.POSITIVE_INFINITY; var maxX = Double.NEGATIVE_INFINITY
        var minY = Double.POSITIVE_INFINITY; var maxY = Double.NEGATIVE_INFINITY
        var minZ = Double.POSITIVE_INFINITY; var maxZ = Double.NEGATIVE_INFINITY

        for (i in 0..n) {
            val u = uMin + i * du
            for (j in 0..n) {
                val v = vMin + j * dv
                val vx = cx.evaluate(0.0, 0.0, AngleMode.RAD, u = u, v = v) ?: continue
                val vy = cy.evaluate(0.0, 0.0, AngleMode.RAD, u = u, v = v) ?: continue
                val vz = cz.evaluate(0.0, 0.0, AngleMode.RAD, u = u, v = v) ?: continue
                pts[i][j] = Vec3(vx.toFloat(), vy.toFloat(), vz.toFloat())
                if (vx < minX) minX = vx; if (vx > maxX) maxX = vx
                if (vy < minY) minY = vy; if (vy > maxY) maxY = vy
                if (vz < minZ) minZ = vz; if (vz > maxZ) maxZ = vz
            }
        }
        if (!minX.isFinite() || !maxX.isFinite()) {
            return Graph3DMeshData(emptyList(), "X", "Y", "Z", valid = false)
        }
        val midX = ((minX + maxX) * 0.5).toFloat()
        val midY = ((minY + maxY) * 0.5).toFloat()
        val midZ = ((minZ + maxZ) * 0.5).toFloat()
        val maxSpan = maxOf(maxX - minX, maxY - minY, maxZ - minZ, 1e-4).toFloat()
        val scale = 2f / maxSpan
        val zSpan = (maxZ - minZ).takeIf { it > 1e-6 }?.toFloat() ?: 1f

        fun norm(p: Vec3) = Vec3((p.x - midX) * scale, (p.y - midY) * scale, (p.z - midZ) * scale)

        val quads = ArrayList<MeshQuad>(n * n)
        for (i in 0 until n) for (j in 0 until n) {
            val r0 = pts[i][j] ?: continue
            val r1 = pts[i + 1][j] ?: continue
            val r2 = pts[i + 1][j + 1] ?: continue
            val r3 = pts[i][j + 1] ?: continue
            val p0 = norm(r0); val p1 = norm(r1); val p2 = norm(r2); val p3 = norm(r3)
            val avgZ = (r0.z + r1.z + r2.z + r3.z) * 0.25f
            val t = ((avgZ - minZ.toFloat()) / zSpan).coerceIn(0f, 1f)
            quads += MeshQuad(p0, p1, p2, p3, quadNormal(p0, p1, p2, p3), t)
        }

        return Graph3DMeshData(
            quads = quads,
            xLabel = "X [${trimNum(minX)}..${trimNum(maxX)}]",
            yLabel = "Y [${trimNum(minY)}..${trimNum(maxY)}]",
            zLabel = "Z [${trimNum(minZ)}..${trimNum(maxZ)}]",
            valid = quads.isNotEmpty(),
        )
    }

    private fun quadNormal(p0: Vec3, p1: Vec3, p2: Vec3, p3: Vec3): Vec3 {
        val ax = p2.x - p0.x; val ay = p2.y - p0.y; val az = p2.z - p0.z
        val bx = p3.x - p1.x; val by = p3.y - p1.y; val bz = p3.z - p1.z
        val nx = ay * bz - az * by
        val ny = az * bx - ax * bz
        val nz = ax * by - ay * bx
        val len = sqrt(nx * nx + ny * ny + nz * nz)
        return if (len > 1e-6f) Vec3(nx / len, ny / len, nz / len) else Vec3(0f, 0f, 1f)
    }

    private fun trimNum(v: Double): String =
        when {
            !v.isFinite() -> "—"
            kotlin.math.abs(v) >= 100.0 -> String.format(java.util.Locale.US, "%.0f", v)
            kotlin.math.abs(v - kotlin.math.round(v)) < 1e-3 -> String.format(java.util.Locale.US, "%.0f", v)
            else -> String.format(java.util.Locale.US, "%.1f", v)
        }
}
