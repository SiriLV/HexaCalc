package com.hexacalc.app.ui.tools.geometry

import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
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
import com.hexacalc.app.ui.common.NumberInputField
import com.hexacalc.app.ui.common.ToolCard
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

private enum class GeoShape(@param:StringRes val labelRes: Int, val is3d: Boolean) {
    TRIANGLE(R.string.geo_triangle, false),
    RIGHT_TRIANGLE(R.string.geo_right_triangle, false),
    CIRCLE(R.string.geo_circle, false),
    SECTOR(R.string.geo_sector, false),
    RECTANGLE(R.string.geo_rectangle, false),
    TRAPEZOID(R.string.geo_trapezoid, false),
    POLYGON(R.string.geo_polygon, false),
    SPHERE(R.string.geo_sphere, true),
    CYLINDER(R.string.geo_cylinder, true),
    CONE(R.string.geo_cone, true),
    BOX(R.string.geo_box, true),
    PYRAMID(R.string.geo_pyramid, true),
}

private data class GeoOutput(
    val primaryLabelRes: Int,
    val primaryValue: Double?,
    val secondaryLabelRes: Int,
    val secondaryValue: Double?,
    val formula: String,
)

@Composable
fun GeometryScreen(settings: AppSettings, onBack: () -> Unit) {
    var shape by remember { mutableStateOf(GeoShape.TRIANGLE) }
    var p1 by remember { mutableStateOf("5") }
    var p2 by remember { mutableStateOf("6") }
    var p3 by remember { mutableStateOf("7") }

    val a = (MathEngine.parseUserNumber(p1) ?: 0.0).coerceAtLeast(0.0)
    val b = (MathEngine.parseUserNumber(p2) ?: 0.0).coerceAtLeast(0.0)
    val c = (MathEngine.parseUserNumber(p3) ?: 0.0).coerceAtLeast(0.0)

    val out = remember(shape, a, b, c) { computeShape(shape, a, b, c) }
    val fmt = remember(settings) {
        { v: Double -> MathEngine.formatDouble(v, 4, settings.decimalSeparator, settings.grouping) }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = { HexaTopBar(stringResource(R.string.tool_geometry), onBack = onBack) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    GeoShape.entries.forEach { item ->
                        FilterChip(
                            selected = item == shape,
                            onClick = { shape = item },
                            label = { Text(stringResource(item.labelRes)) },
                        )
                    }
                }
            }

            item {
                HeroResultCard(
                    label = stringResource(out.primaryLabelRes),
                    value = out.primaryValue?.let(fmt) ?: "—",
                    subtitle = out.formula,
                )
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricTile(
                        label = stringResource(out.secondaryLabelRes),
                        value = out.secondaryValue?.let(fmt) ?: "—",
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            item {
                ShapeCanvasCard(shape)
            }

            item {
                ToolCard {
                    when (shape) {
                        GeoShape.TRIANGLE -> {
                            NumberInputField(p1, { p1 = it }, "a")
                            NumberInputField(p2, { p2 = it }, "b")
                            NumberInputField(p3, { p3 = it }, "c")
                        }
                        GeoShape.RIGHT_TRIANGLE -> {
                            NumberInputField(p1, { p1 = it }, "a")
                            NumberInputField(p2, { p2 = it }, "b")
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
                            NumberInputField(p1, { p1 = it }, "n")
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
            }
        }
    }
}

private fun computeShape(shape: GeoShape, a: Double, b: Double, c: Double): GeoOutput =
    when (shape) {
        GeoShape.TRIANGLE -> {
            val valid = a > 0 && b > 0 && c > 0 && a + b > c && a + c > b && b + c > a
            val s = (a + b + c) / 2.0
            val area = if (valid) sqrt((s * (s - a) * (s - b) * (s - c)).coerceAtLeast(0.0)) else null
            GeoOutput(R.string.geo_area, area, R.string.geo_perimeter, if (valid) a + b + c else null, "S = √(s(s−a)(s−b)(s−c))")
        }
        GeoShape.RIGHT_TRIANGLE -> {
            val hyp = sqrt(a * a + b * b)
            GeoOutput(R.string.geo_area, 0.5 * a * b, R.string.geo_hypotenuse, hyp, "S = ab/2,  c = √(a² + b²)")
        }
        GeoShape.CIRCLE -> {
            GeoOutput(R.string.geo_area, PI * a * a, R.string.geo_circumference, 2 * PI * a, "S = πr²,  C = 2πr")
        }
        GeoShape.SECTOR -> {
            val rad = b * PI / 180.0
            GeoOutput(R.string.geo_area, 0.5 * a * a * rad, R.string.geo_arc_length, a * rad, "S = ½r²α,  L = rα")
        }
        GeoShape.RECTANGLE -> {
            GeoOutput(R.string.geo_area, a * b, R.string.geo_perimeter, 2 * (a + b), "S = ab,  P = 2(a + b)")
        }
        GeoShape.TRAPEZOID -> {
            val leg = sqrt(((b - a) / 2.0).let { it * it } + c * c)
            GeoOutput(R.string.geo_area, 0.5 * (a + b) * c, R.string.geo_perimeter, a + b + 2 * leg, "S = ½(a + b)h")
        }
        GeoShape.POLYGON -> {
            val n = a.toInt().coerceAtLeast(3)
            val area = n * b * b / (4.0 * tan(PI / n))
            GeoOutput(R.string.geo_area, area, R.string.geo_perimeter, n * b, "S = n·a² / (4·tan(π/n))")
        }
        GeoShape.SPHERE -> {
            GeoOutput(R.string.geo_volume, (4.0 / 3.0) * PI * a * a * a, R.string.geo_surface, 4 * PI * a * a, "V = ⁴⁄₃πr³,  A = 4πr²")
        }
        GeoShape.CYLINDER -> {
            GeoOutput(R.string.geo_volume, PI * a * a * b, R.string.geo_surface, 2 * PI * a * (a + b), "V = πr²h,  A = 2πr(r + h)")
        }
        GeoShape.CONE -> {
            val l = sqrt(a * a + b * b)
            GeoOutput(R.string.geo_volume, (1.0 / 3.0) * PI * a * a * b, R.string.geo_surface, PI * a * (a + l), "V = ⅓πr²h,  A = πr(r + l)")
        }
        GeoShape.BOX -> {
            GeoOutput(R.string.geo_volume, a * b * c, R.string.geo_surface, 2 * (a * b + b * c + a * c), "V = abc,  A = 2(ab + bc + ac)")
        }
        GeoShape.PYRAMID -> {
            val slant = sqrt((a / 2.0) * (a / 2.0) + b * b)
            GeoOutput(R.string.geo_volume, (1.0 / 3.0) * a * a * b, R.string.geo_surface, a * a + 2 * a * slant, "V = ⅓a²h,  A = a² + 2al")
        }
    }

@Composable
private fun ShapeCanvasCard(shape: GeoShape) {
    val strokeColor = MaterialTheme.colorScheme.primary
    val fillColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
    val accent = MaterialTheme.colorScheme.tertiary

    ToolCard {
        Canvas(modifier = Modifier.fillMaxWidth().height(150.dp)) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val r = minOf(size.width, size.height) * 0.36f
            val stroke = Stroke(width = 4.5f)
            when (shape) {
                GeoShape.TRIANGLE -> {
                    val p = Path().apply {
                        moveTo(cx, cy - r)
                        lineTo(cx - r * 1.1f, cy + r * 0.85f)
                        lineTo(cx + r * 1.25f, cy + r * 0.85f)
                        close()
                    }
                    drawPath(p, fillColor)
                    drawPath(p, strokeColor, style = stroke)
                }
                GeoShape.RIGHT_TRIANGLE -> {
                    val p = Path().apply {
                        moveTo(cx - r, cy - r)
                        lineTo(cx - r, cy + r * 0.85f)
                        lineTo(cx + r * 1.2f, cy + r * 0.85f)
                        close()
                    }
                    drawPath(p, fillColor)
                    drawPath(p, strokeColor, style = stroke)
                    drawRect(accent, Offset(cx - r, cy + r * 0.85f - 20f), Size(20f, 20f), style = Stroke(3f))
                }
                GeoShape.CIRCLE, GeoShape.SPHERE -> {
                    drawCircle(fillColor, r, Offset(cx, cy))
                    drawCircle(strokeColor, r, Offset(cx, cy), style = stroke)
                    if (shape == GeoShape.SPHERE) {
                        drawOval(accent, Offset(cx - r, cy - r * 0.32f), Size(r * 2f, r * 0.64f), style = Stroke(3f))
                    } else {
                        drawLine(accent, Offset(cx, cy), Offset(cx + r, cy), strokeWidth = 3.5f)
                    }
                }
                GeoShape.SECTOR -> {
                    drawArc(fillColor, startAngle = -35f, sweepAngle = 110f, useCenter = true, topLeft = Offset(cx - r, cy - r), size = Size(r * 2, r * 2))
                    drawArc(strokeColor, startAngle = -35f, sweepAngle = 110f, useCenter = true, topLeft = Offset(cx - r, cy - r), size = Size(r * 2, r * 2), style = stroke)
                }
                GeoShape.RECTANGLE -> {
                    drawRect(fillColor, Offset(cx - r * 1.35f, cy - r * 0.8f), Size(r * 2.7f, r * 1.6f))
                    drawRect(strokeColor, Offset(cx - r * 1.35f, cy - r * 0.8f), Size(r * 2.7f, r * 1.6f), style = stroke)
                }
                GeoShape.TRAPEZOID -> {
                    val p = Path().apply {
                        moveTo(cx - r * 0.7f, cy - r * 0.8f)
                        lineTo(cx + r * 0.7f, cy - r * 0.8f)
                        lineTo(cx + r * 1.3f, cy + r * 0.8f)
                        lineTo(cx - r * 1.3f, cy + r * 0.8f)
                        close()
                    }
                    drawPath(p, fillColor)
                    drawPath(p, strokeColor, style = stroke)
                }
                GeoShape.POLYGON -> {
                    val p = Path()
                    val n = 6
                    for (i in 0 until n) {
                        val ang = -PI / 2 + i * 2 * PI / n
                        val px = (cx + r * cos(ang)).toFloat()
                        val py = (cy + r * sin(ang)).toFloat()
                        if (i == 0) p.moveTo(px, py) else p.lineTo(px, py)
                    }
                    p.close()
                    drawPath(p, fillColor)
                    drawPath(p, strokeColor, style = stroke)
                }
                GeoShape.CYLINDER -> {
                    drawRect(fillColor, Offset(cx - r * 0.8f, cy - r * 0.75f), Size(r * 1.6f, r * 1.5f))
                    drawOval(fillColor, Offset(cx - r * 0.8f, cy - r), Size(r * 1.6f, r * 0.5f))
                    drawOval(strokeColor, Offset(cx - r * 0.8f, cy - r), Size(r * 1.6f, r * 0.5f), style = stroke)
                    drawOval(strokeColor, Offset(cx - r * 0.8f, cy + r * 0.5f), Size(r * 1.6f, r * 0.5f), style = stroke)
                    drawLine(strokeColor, Offset(cx - r * 0.8f, cy - r * 0.75f), Offset(cx - r * 0.8f, cy + r * 0.75f), strokeWidth = 4.5f)
                    drawLine(strokeColor, Offset(cx + r * 0.8f, cy - r * 0.75f), Offset(cx + r * 0.8f, cy + r * 0.75f), strokeWidth = 4.5f)
                }
                GeoShape.CONE -> {
                    val p = Path().apply {
                        moveTo(cx, cy - r)
                        lineTo(cx - r * 0.85f, cy + r * 0.75f)
                        lineTo(cx + r * 0.85f, cy + r * 0.75f)
                        close()
                    }
                    drawPath(p, fillColor)
                    drawPath(p, strokeColor, style = stroke)
                    drawOval(strokeColor, Offset(cx - r * 0.85f, cy + r * 0.5f), Size(r * 1.7f, r * 0.5f), style = Stroke(3.5f))
                }
                GeoShape.BOX -> {
                    val offX = r * 0.45f
                    val offY = r * 0.35f
                    val s = r * 1.25f
                    drawRect(fillColor, Offset(cx - s / 2f, cy - s / 2f + offY / 2f), Size(s, s * 0.85f))
                    drawRect(strokeColor, Offset(cx - s / 2f, cy - s / 2f + offY / 2f), Size(s, s * 0.85f), style = stroke)
                    drawRect(strokeColor, Offset(cx - s / 2f + offX, cy - s / 2f - offY / 2f), Size(s, s * 0.85f), style = Stroke(3f))
                    drawLine(accent, Offset(cx - s / 2f, cy - s / 2f + offY / 2f), Offset(cx - s / 2f + offX, cy - s / 2f - offY / 2f), strokeWidth = 3f)
                    drawLine(accent, Offset(cx + s / 2f, cy - s / 2f + offY / 2f), Offset(cx + s / 2f + offX, cy - s / 2f - offY / 2f), strokeWidth = 3f)
                }
                GeoShape.PYRAMID -> {
                    val apex = Offset(cx, cy - r)
                    val fl = Offset(cx - r * 0.9f, cy + r * 0.75f)
                    val fr = Offset(cx + r * 0.5f, cy + r * 0.9f)
                    val br = Offset(cx + r * 1.05f, cy + r * 0.3f)
                    val p = Path().apply {
                        moveTo(apex.x, apex.y); lineTo(fl.x, fl.y); lineTo(fr.x, fr.y); lineTo(br.x, br.y); close()
                    }
                    drawPath(p, fillColor)
                    drawPath(p, strokeColor, style = stroke)
                    drawLine(accent, apex, fr, strokeWidth = 3.5f)
                }
            }
        }
    }
}
