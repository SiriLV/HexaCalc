package com.hexacalc.app.ui.tools.geometry

import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hexacalc.app.R
import com.hexacalc.app.data.AppSettings
import com.hexacalc.app.math.MathEngine
import com.hexacalc.app.ui.common.HeroResultCard
import com.hexacalc.app.ui.common.HexaTopBar
import com.hexacalc.app.ui.common.MetricTile
import com.hexacalc.app.ui.common.NumberInputField
import com.hexacalc.app.ui.common.ToolCard
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

private enum class GeoShape(@param:StringRes val labelRes: Int) {
    TRIANGLE(R.string.geo_triangle),
    CIRCLE(R.string.geo_circle),
    SECTOR(R.string.geo_sector),
    RECTANGLE(R.string.geo_rectangle),
    TRAPEZOID(R.string.geo_trapezoid),
    POLYGON(R.string.geo_polygon),
    SPHERE(R.string.geo_sphere),
    CYLINDER(R.string.geo_cylinder),
    CONE(R.string.geo_cone),
    BOX(R.string.geo_box),
    PYRAMID(R.string.geo_pyramid),
}

private data class TriangleInfo(
    @param:StringRes val typeRes: Int,
    val angA: Double,
    val angB: Double,
    val angC: Double,
    val rightVertex: Char?, // 'A', 'B', 'C'
    val eqAB: Boolean,
    val eqBC: Boolean,
    val eqAC: Boolean,
)

private data class GeoOutput(
    val primaryLabelRes: Int,
    val primaryValue: Double?,
    val secondaryLabelRes: Int,
    val secondaryValue: Double?,
    val formula: String,
    @param:StringRes val errorRes: Int? = null,
    val extraInfo: String? = null,
    val triangleInfo: TriangleInfo? = null,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GeometryScreen(settings: AppSettings, onBack: () -> Unit) {
    var shapeName by rememberSaveable { mutableStateOf(GeoShape.TRIANGLE.name) }
    val shape = GeoShape.valueOf(shapeName)
    var p1 by rememberSaveable { mutableStateOf("3") }
    var p2 by rememberSaveable { mutableStateOf("4") }
    var p3 by rememberSaveable { mutableStateOf("5") }

    val a = MathEngine.parseUserNumber(p1) ?: Double.NaN
    val b = MathEngine.parseUserNumber(p2) ?: Double.NaN
    val c = MathEngine.parseUserNumber(p3) ?: Double.NaN

    val fmt = remember(settings) {
        { v: Double -> MathEngine.formatDouble(v, 3, settings.decimalSeparator, settings.grouping) }
    }
    val out = remember(shape, a, b, c) { computeShape(shape, a, b, c, fmt) }

    // Regular verticalScroll Column + fixed input position prevents focus/keyboard dismissal when errors toggle
    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = { HexaTopBar(stringResource(R.string.tool_geometry), onBack = onBack) },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                GeoShape.entries.forEach { item ->
                    FilterChip(
                        selected = item == shape,
                        onClick = {
                            shapeName = item.name
                            when (item) {
                                GeoShape.TRIANGLE -> { p1 = "3"; p2 = "4"; p3 = "5" }
                                GeoShape.CIRCLE, GeoShape.SPHERE -> { p1 = "5" }
                                GeoShape.SECTOR -> { p1 = "6"; p2 = "120" }
                                GeoShape.RECTANGLE -> { p1 = "8"; p2 = "5" }
                                GeoShape.TRAPEZOID -> { p1 = "4"; p2 = "9"; p3 = "4" }
                                GeoShape.POLYGON -> { p1 = "6"; p2 = "4" }
                                GeoShape.CYLINDER, GeoShape.CONE -> { p1 = "3"; p2 = "7" }
                                GeoShape.BOX -> { p1 = "6"; p2 = "4"; p3 = "3" }
                                GeoShape.PYRAMID -> { p1 = "5"; p2 = "7" }
                            }
                        },
                        label = { Text(stringResource(item.labelRes)) },
                    )
                }
            }

            HeroResultCard(
                label = stringResource(out.primaryLabelRes),
                value = out.primaryValue?.let(fmt) ?: "—",
                subtitle = out.triangleInfo?.let {
                    "${stringResource(it.typeRes)} · ${out.formula}"
                } ?: out.formula,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricTile(
                    label = stringResource(out.secondaryLabelRes),
                    value = out.secondaryValue?.let(fmt) ?: "—",
                    modifier = Modifier.weight(1f),
                )
                MetricTile(
                    label = stringResource(R.string.geo_angles_info),
                    value = out.extraInfo ?: "—",
                    modifier = Modifier.weight(1.3f),
                )
            }

            ParametricShapeCanvas(
                shape = shape,
                a = a,
                b = b,
                c = c,
                valid = out.errorRes == null,
                triangleInfo = out.triangleInfo,
                fmt = fmt,
            )

            // Input card stays in a stable slot so the soft keyboard never closes while typing
            ToolCard {
                when (shape) {
                    GeoShape.TRIANGLE -> {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                Triple("3", "4", "5") to "3-4-5",
                                Triple("5", "5", "5") to "5-5-5",
                                Triple("5", "5", "7") to "5-5-7",
                                Triple("5", "6", "7") to "5-6-7",
                            ).forEach { (vals, label) ->
                                FilterChip(
                                    selected = p1 == vals.first && p2 == vals.second && p3 == vals.third,
                                    onClick = { p1 = vals.first; p2 = vals.second; p3 = vals.third },
                                    label = { Text(label) },
                                )
                            }
                        }
                        NumberInputField(p1, { p1 = it }, "a")
                        NumberInputField(p2, { p2 = it }, "b")
                        NumberInputField(p3, { p3 = it }, "c")
                    }
                    GeoShape.CIRCLE, GeoShape.SPHERE -> {
                        NumberInputField(p1, { p1 = it }, "r")
                    }
                    GeoShape.SECTOR -> {
                        NumberInputField(p1, { p1 = it }, "r")
                        NumberInputField(p2, { p2 = it }, "α (°)")
                    }
                    GeoShape.RECTANGLE -> {
                        NumberInputField(p1, { p1 = it }, "a")
                        NumberInputField(p2, { p2 = it }, "b")
                    }
                    GeoShape.TRAPEZOID -> {
                        NumberInputField(p1, { p1 = it }, "a")
                        NumberInputField(p2, { p2 = it }, "b")
                        NumberInputField(p3, { p3 = it }, "h")
                    }
                    GeoShape.POLYGON -> {
                        NumberInputField(p1, { p1 = it }, "n (3..100)")
                        NumberInputField(p2, { p2 = it }, "a")
                    }
                    GeoShape.CYLINDER, GeoShape.CONE -> {
                        NumberInputField(p1, { p1 = it }, "r")
                        NumberInputField(p2, { p2 = it }, "h")
                    }
                    GeoShape.BOX -> {
                        NumberInputField(p1, { p1 = it }, "a")
                        NumberInputField(p2, { p2 = it }, "b")
                        NumberInputField(p3, { p3 = it }, "c")
                    }
                    GeoShape.PYRAMID -> {
                        NumberInputField(p1, { p1 = it }, "a")
                        NumberInputField(p2, { p2 = it }, "h")
                    }
                }
            }

            if (out.errorRes != null) {
                Text(
                    text = stringResource(out.errorRes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.errorContainer)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                )
            }
        }
    }
}

private fun isPosFinite(v: Double): Boolean = v.isFinite() && v > 0.0 && v <= 1e9

private fun classifyTriangle(a: Double, b: Double, c: Double, angA: Double, angB: Double, angC: Double): TriangleInfo {
    val epsSide = 1e-4 * maxOf(a, b, c)
    val eqAB = abs(a - b) <= epsSide
    val eqBC = abs(b - c) <= epsSide
    val eqAC = abs(a - c) <= epsSide
    val isEquilateral = eqAB && eqBC
    val isIsosceles = eqAB || eqBC || eqAC
    val rightVertex = when {
        abs(angA - 90.0) <= 0.1 -> 'A'
        abs(angB - 90.0) <= 0.1 -> 'B'
        abs(angC - 90.0) <= 0.1 -> 'C'
        else -> null
    }
    val isObtuse = angA > 90.1 || angB > 90.1 || angC > 90.1

    val typeRes = when {
        isEquilateral -> R.string.geo_tri_equilateral
        rightVertex != null && isIsosceles -> R.string.geo_tri_right_isosceles
        rightVertex != null -> R.string.geo_tri_right
        isIsosceles && isObtuse -> R.string.geo_tri_obtuse_isosceles
        isIsosceles -> R.string.geo_tri_isosceles
        isObtuse -> R.string.geo_tri_obtuse
        else -> R.string.geo_tri_acute
    }
    return TriangleInfo(typeRes, angA, angB, angC, rightVertex, eqAB, eqBC, eqAC)
}

private fun computeShape(
    shape: GeoShape,
    a: Double,
    b: Double,
    c: Double,
    fmt: (Double) -> String,
): GeoOutput =
    when (shape) {
        GeoShape.TRIANGLE -> {
            when {
                !isPosFinite(a) || !isPosFinite(b) || !isPosFinite(c) ->
                    GeoOutput(R.string.geo_area, null, R.string.geo_perimeter, null, "S = √(s(s−a)(s−b)(s−c))", R.string.geo_err_positive)
                a + b <= c || a + c <= b || b + c <= a ->
                    GeoOutput(R.string.geo_area, null, R.string.geo_perimeter, null, "S = √(s(s−a)(s−b)(s−c))", R.string.geo_err_triangle)
                else -> {
                    val s = (a + b + c) / 2.0
                    val area = sqrt((s * (s - a) * (s - b) * (s - c)).coerceAtLeast(0.0))
                    val angA = Math.toDegrees(acos(((b * b + c * c - a * a) / (2 * b * c)).coerceIn(-1.0, 1.0)))
                    val angB = Math.toDegrees(acos(((a * a + c * c - b * b) / (2 * a * c)).coerceIn(-1.0, 1.0)))
                    val angC = (180.0 - angA - angB).coerceAtLeast(0.0)
                    val tri = classifyTriangle(a, b, c, angA, angB, angC)
                    GeoOutput(
                        R.string.geo_area, area,
                        R.string.geo_perimeter, a + b + c,
                        "S = √(s(s−a)(s−b)(s−c))",
                        extraInfo = "${fmt(angA)}° / ${fmt(angB)}° / ${fmt(angC)}°",
                        triangleInfo = tri,
                    )
                }
            }
        }
        GeoShape.CIRCLE -> {
            if (!isPosFinite(a)) GeoOutput(R.string.geo_area, null, R.string.geo_circumference, null, "S = πr², C = 2πr", R.string.geo_err_positive)
            else GeoOutput(R.string.geo_area, PI * a * a, R.string.geo_circumference, 2 * PI * a, "S = πr², C = 2πr", extraInfo = "d = ${fmt(2 * a)}")
        }
        GeoShape.SECTOR -> {
            when {
                !isPosFinite(a) || !b.isFinite() -> GeoOutput(R.string.geo_area, null, R.string.geo_arc_length, null, "S = ½r²α, L = rα", R.string.geo_err_positive)
                b <= 0.0 || b > 360.0 -> GeoOutput(R.string.geo_area, null, R.string.geo_arc_length, null, "S = ½r²α, L = rα", R.string.geo_err_angle)
                else -> {
                    val rad = b * PI / 180.0
                    GeoOutput(R.string.geo_area, 0.5 * a * a * rad, R.string.geo_arc_length, a * rad, "S = ½r²α, L = rα", extraInfo = "α = ${fmt(b)}°")
                }
            }
        }
        GeoShape.RECTANGLE -> {
            if (!isPosFinite(a) || !isPosFinite(b)) GeoOutput(R.string.geo_area, null, R.string.geo_perimeter, null, "S = ab, P = 2(a + b)", R.string.geo_err_positive)
            else GeoOutput(R.string.geo_area, a * b, R.string.geo_perimeter, 2 * (a + b), "S = ab, P = 2(a + b)", extraInfo = "d = ${fmt(sqrt(a * a + b * b))}")
        }
        GeoShape.TRAPEZOID -> {
            if (!isPosFinite(a) || !isPosFinite(b) || !isPosFinite(c)) {
                GeoOutput(R.string.geo_area, null, R.string.geo_perimeter, null, "S = ½(a + b)h", R.string.geo_err_positive)
            } else {
                val leg = sqrt(((b - a) / 2.0) * ((b - a) / 2.0) + c * c)
                GeoOutput(R.string.geo_area, 0.5 * (a + b) * c, R.string.geo_perimeter, a + b + 2 * leg, "S = ½(a + b)h", extraInfo = "l = ${fmt(leg)}")
            }
        }
        GeoShape.POLYGON -> {
            val nInt = if (a.isFinite()) a.toInt() else -1
            when {
                !a.isFinite() || !isPosFinite(b) -> GeoOutput(R.string.geo_area, null, R.string.geo_perimeter, null, "S = n·a² / (4·tan(π/n))", R.string.geo_err_positive)
                a != nInt.toDouble() || nInt !in 3..100 -> GeoOutput(R.string.geo_area, null, R.string.geo_perimeter, null, "S = n·a² / (4·tan(π/n))", R.string.geo_err_polygon)
                else -> {
                    val area = nInt * b * b / (4.0 * tan(PI / nInt))
                    val intAng = (nInt - 2) * 180.0 / nInt
                    GeoOutput(R.string.geo_area, area, R.string.geo_perimeter, nInt * b, "S = n·a² / (4·tan(π/n))", extraInfo = "α = ${fmt(intAng)}°")
                }
            }
        }
        GeoShape.SPHERE -> {
            if (!isPosFinite(a)) GeoOutput(R.string.geo_volume, null, R.string.geo_surface, null, "V = ⁴⁄₃πr³, A = 4πr²", R.string.geo_err_positive)
            else GeoOutput(R.string.geo_volume, (4.0 / 3.0) * PI * a * a * a, R.string.geo_surface, 4 * PI * a * a, "V = ⁴⁄₃πr³, A = 4πr²")
        }
        GeoShape.CYLINDER -> {
            if (!isPosFinite(a) || !isPosFinite(b)) GeoOutput(R.string.geo_volume, null, R.string.geo_surface, null, "V = πr²h, A = 2πr(r + h)", R.string.geo_err_positive)
            else GeoOutput(R.string.geo_volume, PI * a * a * b, R.string.geo_surface, 2 * PI * a * (a + b), "V = πr²h, A = 2πr(r + h)")
        }
        GeoShape.CONE -> {
            if (!isPosFinite(a) || !isPosFinite(b)) GeoOutput(R.string.geo_volume, null, R.string.geo_surface, null, "V = ⅓πr²h, A = πr(r + l)", R.string.geo_err_positive)
            else {
                val l = sqrt(a * a + b * b)
                GeoOutput(R.string.geo_volume, (1.0 / 3.0) * PI * a * a * b, R.string.geo_surface, PI * a * (a + l), "V = ⅓πr²h, A = πr(r + l)", extraInfo = "l = ${fmt(l)}")
            }
        }
        GeoShape.BOX -> {
            if (!isPosFinite(a) || !isPosFinite(b) || !isPosFinite(c)) GeoOutput(R.string.geo_volume, null, R.string.geo_surface, null, "V = abc, A = 2(ab + bc + ac)", R.string.geo_err_positive)
            else GeoOutput(R.string.geo_volume, a * b * c, R.string.geo_surface, 2 * (a * b + b * c + a * c), "V = abc, A = 2(ab + bc + ac)", extraInfo = "d = ${fmt(sqrt(a * a + b * b + c * c))}")
        }
        GeoShape.PYRAMID -> {
            if (!isPosFinite(a) || !isPosFinite(b)) GeoOutput(R.string.geo_volume, null, R.string.geo_surface, null, "V = ⅓a²h, A = a² + 2al", R.string.geo_err_positive)
            else {
                val slant = sqrt((a / 2.0) * (a / 2.0) + b * b)
                GeoOutput(R.string.geo_volume, (1.0 / 3.0) * a * a * b, R.string.geo_surface, a * a + 2 * a * slant, "V = ⅓a²h, A = a² + 2al", extraInfo = "l = ${fmt(slant)}")
            }
        }
    }

@Composable
private fun ParametricShapeCanvas(
    shape: GeoShape,
    a: Double,
    b: Double,
    c: Double,
    valid: Boolean,
    triangleInfo: TriangleInfo?,
    fmt: (Double) -> String,
) {
    val measurer = rememberTextMeasurer()
    val strokeColor = if (valid) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
    val fillColor = (if (valid) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer).copy(alpha = 0.55f)
    val accent = MaterialTheme.colorScheme.tertiary
    val labelStyle = TextStyle(color = MaterialTheme.colorScheme.onSurface, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    val dashed = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))

    ToolCard {
        Canvas(modifier = Modifier.fillMaxWidth().height(210.dp)) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f
            val pad = 34.dp.toPx()
            val availW = (w - 2 * pad).coerceAtLeast(40f)
            val availH = (h - 2 * pad).coerceAtLeast(40f)
            val stroke = Stroke(width = 2.4.dp.toPx())

            if (!valid) {
                drawLine(strokeColor, Offset(cx - 32f, cy - 32f), Offset(cx + 32f, cy + 32f), strokeWidth = 4f)
                drawLine(strokeColor, Offset(cx + 32f, cy - 32f), Offset(cx - 32f, cy + 32f), strokeWidth = 4f)
                return@Canvas
            }

            when (shape) {
                GeoShape.TRIANGLE -> {
                    // Place side c horizontally from pA=(0,0) to pB=(c,0); vertex pC opposite c via law of cosines
                    // Opposite sides: a = BC, b = AC, c = AB
                    val xC = (b * b + c * c - a * a) / (2.0 * c)
                    val yC = sqrt((b * b - xC * xC).coerceAtLeast(0.0))
                    val minX = minOf(0.0, c, xC)
                    val maxX = maxOf(0.0, c, xC)
                    val spanX = (maxX - minX).coerceAtLeast(1e-6)
                    val spanY = yC.coerceAtLeast(1e-6)
                    val s = minOf(availW / spanX, availH / spanY)
                    fun pt(x: Double, y: Double) = Offset(
                        (cx - (spanX * s) / 2.0 + (x - minX) * s).toFloat(),
                        (cy + (spanY * s) / 2.0 - y * s).toFloat(),
                    )
                    val pA = pt(0.0, 0.0)
                    val pB = pt(c, 0.0)
                    val pC = pt(xC, yC)
                    val path = Path().apply { moveTo(pA.x, pA.y); lineTo(pB.x, pB.y); lineTo(pC.x, pC.y); close() }
                    drawPath(path, fillColor)
                    drawPath(path, strokeColor, style = stroke)

                    // Draw exact 90° right-angle square marker at whichever vertex is 90°
                    triangleInfo?.rightVertex?.let { rv ->
                        val (v, n1, n2) = when (rv) {
                            'A' -> Triple(pA, pB, pC) // angle opposite a (BC) is at vertex A
                            'B' -> Triple(pB, pA, pC) // angle opposite b (AC) is at vertex B
                            else -> Triple(pC, pA, pB) // angle opposite c (AB) is at vertex C
                        }
                        drawRightAngleMarker(v, n1, n2, 13.dp.toPx(), accent)
                    }

                    // Draw equality tick marks on matching sides for isosceles/equilateral triangles
                    triangleInfo?.let { info ->
                        when {
                            info.eqAB && info.eqBC -> {
                                drawSideTick(pB, pC, accent)
                                drawSideTick(pA, pC, accent)
                                drawSideTick(pA, pB, accent)
                            }
                            info.eqAB -> {
                                drawSideTick(pB, pC, accent)
                                drawSideTick(pA, pC, accent)
                            }
                            info.eqBC -> {
                                drawSideTick(pA, pC, accent)
                                drawSideTick(pA, pB, accent)
                            }
                            info.eqAC -> {
                                drawSideTick(pB, pC, accent)
                                drawSideTick(pA, pB, accent)
                            }
                        }
                    }

                    drawTag(measurer, "c=${fmt(c)}", Offset((pA.x + pB.x) / 2f, pA.y + 14f), labelStyle)
                    drawTag(measurer, "b=${fmt(b)}", Offset((pA.x + pC.x) / 2f - 20f, (pA.y + pC.y) / 2f - 8f), labelStyle)
                    drawTag(measurer, "a=${fmt(a)}", Offset((pB.x + pC.x) / 2f + 20f, (pB.y + pC.y) / 2f - 8f), labelStyle)
                }
                GeoShape.CIRCLE -> {
                    val r = minOf(availW, availH) / 2f
                    drawCircle(fillColor, r, Offset(cx, cy))
                    drawCircle(strokeColor, r, Offset(cx, cy), style = stroke)
                    drawLine(accent, Offset(cx, cy), Offset(cx + r, cy), strokeWidth = 2.2.dp.toPx())
                    drawTag(measurer, "r=${fmt(a)}", Offset(cx + r / 2f, cy - 14f), labelStyle)
                }
                GeoShape.SECTOR -> {
                    val r = minOf(availW, availH) / 2f
                    val sweep = b.toFloat().coerceIn(0f, 360f)
                    val start = -sweep / 2f
                    drawArc(fillColor, start, sweep, true, Offset(cx - r, cy - r), Size(r * 2, r * 2))
                    drawArc(strokeColor, start, sweep, true, Offset(cx - r, cy - r), Size(r * 2, r * 2), style = stroke)
                    drawTag(measurer, "r=${fmt(a)}", Offset(cx, cy + 16f), labelStyle)
                    drawTag(measurer, "${fmt(b)}°", Offset(cx + r * 0.45f, cy - 14f), labelStyle)
                }
                GeoShape.RECTANGLE -> {
                    val s = minOf(availW / a, availH / b)
                    val rw = (a * s).toFloat().coerceAtLeast(18f)
                    val rh = (b * s).toFloat().coerceAtLeast(18f)
                    drawRect(fillColor, Offset(cx - rw / 2f, cy - rh / 2f), Size(rw, rh))
                    drawRect(strokeColor, Offset(cx - rw / 2f, cy - rh / 2f), Size(rw, rh), style = stroke)
                    drawLine(accent, Offset(cx - rw / 2f, cy + rh / 2f), Offset(cx + rw / 2f, cy - rh / 2f), strokeWidth = 1.6.dp.toPx(), pathEffect = dashed)
                    drawTag(measurer, "a=${fmt(a)}", Offset(cx, cy + rh / 2f + 14f), labelStyle)
                    drawTag(measurer, "b=${fmt(b)}", Offset(cx - rw / 2f - 26f, cy), labelStyle)
                }
                GeoShape.TRAPEZOID -> {
                    val maxBase = maxOf(a, b)
                    val s = minOf(availW / maxBase, availH / c)
                    val topW = (a * s).toFloat()
                    val botW = (b * s).toFloat()
                    val trapH = (c * s).toFloat().coerceAtLeast(16f)
                    val p = Path().apply {
                        moveTo(cx - topW / 2f, cy - trapH / 2f)
                        lineTo(cx + topW / 2f, cy - trapH / 2f)
                        lineTo(cx + botW / 2f, cy + trapH / 2f)
                        lineTo(cx - botW / 2f, cy + trapH / 2f)
                        close()
                    }
                    drawPath(p, fillColor)
                    drawPath(p, strokeColor, style = stroke)
                    drawLine(accent, Offset(cx, cy - trapH / 2f), Offset(cx, cy + trapH / 2f), strokeWidth = 1.8.dp.toPx(), pathEffect = dashed)
                    drawTag(measurer, "a=${fmt(a)}", Offset(cx, cy - trapH / 2f - 14f), labelStyle)
                    drawTag(measurer, "b=${fmt(b)}", Offset(cx, cy + trapH / 2f + 14f), labelStyle)
                    drawTag(measurer, "h=${fmt(c)}", Offset(cx + 22f, cy), labelStyle)
                }
                GeoShape.POLYGON -> {
                    val n = a.toInt().coerceIn(3, 40)
                    val r = minOf(availW, availH) / 2f
                    val p = Path()
                    for (i in 0 until n) {
                        val ang = -PI / 2.0 + i * 2.0 * PI / n
                        val px = (cx + r * cos(ang)).toFloat()
                        val py = (cy + r * sin(ang)).toFloat()
                        if (i == 0) p.moveTo(px, py) else p.lineTo(px, py)
                    }
                    p.close()
                    drawPath(p, fillColor)
                    drawPath(p, strokeColor, style = stroke)
                    drawTag(measurer, "n=$n, a=${fmt(b)}", Offset(cx, cy), labelStyle)
                }
                GeoShape.SPHERE -> {
                    val r = minOf(availW, availH) / 2f
                    drawCircle(fillColor, r, Offset(cx, cy))
                    drawCircle(strokeColor, r, Offset(cx, cy), style = stroke)
                    drawOval(accent, Offset(cx - r, cy - r * 0.30f), Size(r * 2f, r * 0.60f), style = Stroke(1.8.dp.toPx(), pathEffect = dashed))
                    drawLine(accent, Offset(cx, cy), Offset(cx + r, cy), strokeWidth = 2.dp.toPx())
                    drawTag(measurer, "r=${fmt(a)}", Offset(cx + r / 2f, cy - 14f), labelStyle)
                }
                GeoShape.CYLINDER -> {
                    val diam = 2.0 * a
                    val s = minOf(availW / diam, availH / (b + diam * 0.3))
                    val rw = (diam * s).toFloat().coerceAtLeast(28f)
                    val rh = (b * s).toFloat().coerceAtLeast(20f)
                    val eh = (rw * 0.28f).coerceAtMost(32f)
                    drawRect(fillColor, Offset(cx - rw / 2f, cy - rh / 2f), Size(rw, rh))
                    drawOval(fillColor, Offset(cx - rw / 2f, cy - rh / 2f - eh / 2f), Size(rw, eh))
                    drawOval(strokeColor, Offset(cx - rw / 2f, cy - rh / 2f - eh / 2f), Size(rw, eh), style = stroke)
                    drawOval(strokeColor, Offset(cx - rw / 2f, cy + rh / 2f - eh / 2f), Size(rw, eh), style = stroke)
                    drawLine(strokeColor, Offset(cx - rw / 2f, cy - rh / 2f), Offset(cx - rw / 2f, cy + rh / 2f), strokeWidth = stroke.width)
                    drawLine(strokeColor, Offset(cx + rw / 2f, cy - rh / 2f), Offset(cx + rw / 2f, cy + rh / 2f), strokeWidth = stroke.width)
                    drawTag(measurer, "r=${fmt(a)}", Offset(cx + rw / 4f, cy - rh / 2f - 10f), labelStyle)
                    drawTag(measurer, "h=${fmt(b)}", Offset(cx + rw / 2f + 24f, cy), labelStyle)
                }
                GeoShape.CONE -> {
                    val diam = 2.0 * a
                    val s = minOf(availW / diam, availH / (b + diam * 0.25))
                    val rw = (diam * s).toFloat().coerceAtLeast(28f)
                    val rh = (b * s).toFloat().coerceAtLeast(20f)
                    val eh = (rw * 0.28f).coerceAtMost(30f)
                    val apex = Offset(cx, cy - rh / 2f)
                    val baseY = cy + rh / 2f
                    val p = Path().apply { moveTo(apex.x, apex.y); lineTo(cx - rw / 2f, baseY); lineTo(cx + rw / 2f, baseY); close() }
                    drawPath(p, fillColor)
                    drawPath(p, strokeColor, style = stroke)
                    drawOval(strokeColor, Offset(cx - rw / 2f, baseY - eh / 2f), Size(rw, eh), style = Stroke(1.8.dp.toPx()))
                    drawLine(accent, apex, Offset(cx, baseY), strokeWidth = 1.8.dp.toPx(), pathEffect = dashed)
                    drawTag(measurer, "h=${fmt(b)}", Offset(cx + 18f, cy), labelStyle)
                    drawTag(measurer, "r=${fmt(a)}", Offset(cx + rw / 4f, baseY + 14f), labelStyle)
                }
                GeoShape.BOX -> {
                    val depthScale = 0.42
                    val totalW = a + c * depthScale
                    val totalH = b + c * depthScale
                    val s = minOf(availW / totalW, availH / totalH)
                    val fw = (a * s).toFloat().coerceAtLeast(20f)
                    val fh = (b * s).toFloat().coerceAtLeast(16f)
                    val dx = (c * depthScale * s).toFloat()
                    val dy = (c * depthScale * s * 0.72).toFloat()
                    val fl = Offset(cx - (fw + dx) / 2f, cy + (fh + dy) / 2f)
                    val frontTopLeft = Offset(fl.x, fl.y - fh)
                    val backTopLeft = Offset(frontTopLeft.x + dx, frontTopLeft.y - dy)
                    drawRect(fillColor, frontTopLeft, Size(fw, fh))
                    drawRect(strokeColor, frontTopLeft, Size(fw, fh), style = stroke)
                    drawRect(strokeColor, backTopLeft, Size(fw, fh), style = Stroke(1.8.dp.toPx()))
                    drawLine(accent, frontTopLeft, backTopLeft, strokeWidth = 1.8.dp.toPx())
                    drawLine(accent, frontTopLeft + Offset(fw, 0f), backTopLeft + Offset(fw, 0f), strokeWidth = 1.8.dp.toPx())
                    drawLine(accent, fl + Offset(fw, 0f), backTopLeft + Offset(fw, fh), strokeWidth = 1.8.dp.toPx())
                    drawLine(accent, fl, backTopLeft + Offset(0f, fh), strokeWidth = 1.4.dp.toPx(), pathEffect = dashed)
                    drawTag(measurer, "a=${fmt(a)}", Offset(fl.x + fw / 2f, fl.y + 14f), labelStyle)
                    drawTag(measurer, "b=${fmt(b)}", Offset(fl.x - 22f, fl.y - fh / 2f), labelStyle)
                    drawTag(measurer, "c=${fmt(c)}", Offset(backTopLeft.x + fw + 10f, backTopLeft.y + fh / 2f), labelStyle)
                }
                GeoShape.PYRAMID -> {
                    val s = minOf(availW / (a * 1.4), availH / (b + a * 0.4))
                    val bw = (a * s).toFloat().coerceAtLeast(24f)
                    val ph = (b * s).toFloat().coerceAtLeast(20f)
                    val apex = Offset(cx, cy - ph / 2f)
                    val fl = Offset(cx - bw * 0.55f, cy + ph / 2f)
                    val fr = Offset(cx + bw * 0.35f, cy + ph / 2f + 12f)
                    val br = Offset(cx + bw * 0.65f, cy + ph / 2f - 18f)
                    val bl = Offset(cx - bw * 0.25f, cy + ph / 2f - 30f)
                    val p = Path().apply { moveTo(apex.x, apex.y); lineTo(fl.x, fl.y); lineTo(fr.x, fr.y); lineTo(br.x, br.y); close() }
                    drawPath(p, fillColor)
                    drawPath(p, strokeColor, style = stroke)
                    drawLine(strokeColor, apex, fr, strokeWidth = stroke.width)
                    drawLine(accent, apex, Offset((fl.x + br.x) / 2f, (fl.y + br.y) / 2f), strokeWidth = 1.6.dp.toPx(), pathEffect = dashed)
                    drawLine(accent, bl, fl, strokeWidth = 1.4.dp.toPx(), pathEffect = dashed)
                    drawLine(accent, bl, br, strokeWidth = 1.4.dp.toPx(), pathEffect = dashed)
                    drawTag(measurer, "a=${fmt(a)}", Offset((fl.x + fr.x) / 2f, fr.y + 14f), labelStyle)
                    drawTag(measurer, "h=${fmt(b)}", Offset(cx + 22f, cy), labelStyle)
                }
            }
        }
    }
}

private fun DrawScope.drawRightAngleMarker(vertex: Offset, p1: Offset, p2: Offset, sizePx: Float, color: androidx.compose.ui.graphics.Color) {
    val l1 = hypot(p1.x - vertex.x, p1.y - vertex.y).coerceAtLeast(1f)
    val l2 = hypot(p2.x - vertex.x, p2.y - vertex.y).coerceAtLeast(1f)
    val d = minOf(sizePx, l1 * 0.28f, l2 * 0.28f)
    val u1 = Offset((p1.x - vertex.x) / l1 * d, (p1.y - vertex.y) / l1 * d)
    val u2 = Offset((p2.x - vertex.x) / l2 * d, (p2.y - vertex.y) / l2 * d)
    val c1 = vertex + u1
    val corner = vertex + u1 + u2
    val c2 = vertex + u2
    drawLine(color, c1, corner, strokeWidth = 2.dp.toPx())
    drawLine(color, corner, c2, strokeWidth = 2.dp.toPx())
}

private fun DrawScope.drawSideTick(p1: Offset, p2: Offset, color: androidx.compose.ui.graphics.Color) {
    val mx = (p1.x + p2.x) * 0.5f
    val my = (p1.y + p2.y) * 0.5f
    val len = hypot(p2.x - p1.x, p2.y - p1.y).coerceAtLeast(1f)
    val nx = -(p2.y - p1.y) / len * 6.dp.toPx()
    val ny = (p2.x - p1.x) / len * 6.dp.toPx()
    drawLine(color, Offset(mx - nx, my - ny), Offset(mx + nx, my + ny), strokeWidth = 2.dp.toPx())
}

private fun DrawScope.drawTag(measurer: TextMeasurer, text: String, center: Offset, style: TextStyle) {
    val result = measurer.measure(text, style)
    val x = (center.x - result.size.width / 2f).coerceIn(4f, size.width - result.size.width - 4f)
    val y = (center.y - result.size.height / 2f).coerceIn(4f, size.height - result.size.height - 4f)
    drawText(result, topLeft = Offset(x, y))
}
