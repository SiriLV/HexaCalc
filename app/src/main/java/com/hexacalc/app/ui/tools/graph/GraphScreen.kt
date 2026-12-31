package com.hexacalc.app.ui.tools.graph

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.hexacalc.app.R
import com.hexacalc.app.data.AppSettings
import com.hexacalc.app.math.AngleMode
import com.hexacalc.app.math.MathEngine
import com.hexacalc.app.ui.common.HexaTopBar
import com.hexacalc.app.ui.common.MetricTile
import com.hexacalc.app.ui.common.NumberInputField
import com.hexacalc.app.ui.common.ToolCard
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GraphScreen(settings: AppSettings, onBack: () -> Unit) {
    var f1 by remember { mutableStateOf("sin(x)") }
    var f2 by remember { mutableStateOf("0.25*x^2 - 1") }
    var f3 by remember { mutableStateOf("") }
    var activeFn by remember { mutableIntStateOf(0) }

    var centerX by remember { mutableDoubleStateOf(0.0) }
    var centerY by remember { mutableDoubleStateOf(0.0) }
    var spanX by remember { mutableDoubleStateOf(12.0) }

    var traceMode by remember { mutableStateOf(false) }
    var traceX by remember { mutableDoubleStateOf(0.0) }
    var showIntegral by remember { mutableStateOf(false) }
    var intA by remember { mutableStateOf("0") }
    var intB by remember { mutableStateOf("3.14159") }

    val expressions = listOf(f1, f2, f3)
    val curveColors = listOf(
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.tertiary,
        Color(0xFF1F9D6B),
    )
    val activeExpr = expressions[activeFn]
    val angleMode = AngleMode.RAD

    val fmt = remember(settings) {
        { v: Double -> MathEngine.formatDouble(v, 4, settings.decimalSeparator, settings.grouping) }
    }

    val traceY = remember(activeExpr, traceX) { MathEngine.evaluateAtX(activeExpr, traceX, angleMode) }
    val traceSlope = remember(activeExpr, traceX) { MathEngine.numericalDerivative(activeExpr, traceX, angleMode) }
    val roots = remember(activeExpr, centerX, spanX) {
        if (activeExpr.isBlank()) emptyList()
        else MathEngine.findRoots(activeExpr, centerX - spanX / 2.0, centerX + spanX / 2.0, angleMode).take(8)
    }
    val integralVal = remember(activeExpr, intA, intB, showIntegral) {
        if (!showIntegral || activeExpr.isBlank()) null
        else {
            val a = MathEngine.parseUserNumber(intA)
            val b = MathEngine.parseUserNumber(intB)
            if (a != null && b != null) MathEngine.definiteIntegral(activeExpr, a, b, angleMode) else null
        }
    }

    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    val axisColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
    val shadeColor = curveColors[activeFn].copy(alpha = 0.22f)
    val tangentColor = MaterialTheme.colorScheme.secondary

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            HexaTopBar(
                title = stringResource(R.string.tool_graph),
                onBack = onBack,
                actions = {
                    IconButton(onClick = { spanX = (spanX * 0.75).coerceAtLeast(0.5) }) {
                        Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.graph_zoom_in))
                    }
                    IconButton(onClick = { spanX = (spanX * 1.35).coerceAtMost(200.0) }) {
                        Icon(Icons.Rounded.Remove, contentDescription = stringResource(R.string.graph_zoom_out))
                    }
                    IconButton(onClick = { centerX = 0.0; centerY = 0.0; spanX = 12.0; traceX = 0.0 }) {
                        Icon(Icons.Rounded.CenterFocusStrong, contentDescription = stringResource(R.string.graph_reset))
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .pointerInput(traceMode, spanX, centerX) {
                            if (traceMode) {
                                detectDragGestures { change, _ ->
                                    change.consume()
                                    val frac = (change.position.x / size.width).coerceIn(0f, 1f)
                                    traceX = (centerX - spanX / 2.0) + frac * spanX
                                }
                            } else {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    val scale = if (zoom.isFinite() && zoom > 0.01f) zoom else 1f
                                    spanX = (spanX / scale).coerceIn(0.5, 200.0)
                                    val unitsPerPx = spanX / size.width
                                    centerX -= pan.x * unitsPerPx
                                    centerY += pan.y * unitsPerPx
                                }
                            }
                        },
                ) {
                    val w = size.width
                    val h = size.height
                    val unitsPerPx = spanX / w
                    val spanY = h * unitsPerPx
                    val xMin = centerX - spanX / 2.0
                    val xMax = centerX + spanX / 2.0
                    val yMin = centerY - spanY / 2.0
                    val yMax = centerY + spanY / 2.0

                    fun sx(x: Double): Float = ((x - xMin) / spanX * w).toFloat()
                    fun sy(y: Double): Float = ((yMax - y) / spanY * h).toFloat()

                    val step = niceStep(spanX / 6.0)
                    var gx = floor(xMin / step) * step
                    while (gx <= xMax) {
                        val px = sx(gx)
                        drawLine(gridColor, Offset(px, 0f), Offset(px, h), strokeWidth = 1f)
                        gx += step
                    }
                    var gy = floor(yMin / step) * step
                    while (gy <= yMax) {
                        val py = sy(gy)
                        drawLine(gridColor, Offset(0f, py), Offset(w, py), strokeWidth = 1f)
                        gy += step
                    }

                    if (0.0 in xMin..xMax) {
                        drawLine(axisColor, Offset(sx(0.0), 0f), Offset(sx(0.0), h), strokeWidth = 2.4f)
                    }
                    if (0.0 in yMin..yMax) {
                        drawLine(axisColor, Offset(0f, sy(0.0)), Offset(w, sy(0.0)), strokeWidth = 2.4f)
                    }

                    // Shaded definite integral under active curve
                    if (showIntegral && activeExpr.isNotBlank()) {
                        val a = MathEngine.parseUserNumber(intA)
                        val b = MathEngine.parseUserNumber(intB)
                        if (a != null && b != null && a != b) {
                            val lo = minOf(a, b)
                            val hi = maxOf(a, b)
                            val path = Path()
                            val n = 120
                            path.moveTo(sx(lo), sy(0.0))
                            for (i in 0..n) {
                                val x = lo + (hi - lo) * i / n
                                val y = MathEngine.evaluateAtX(activeExpr, x, angleMode) ?: 0.0
                                path.lineTo(sx(x), sy(y.coerceIn(yMin - spanY, yMax + spanY)))
                            }
                            path.lineTo(sx(hi), sy(0.0))
                            path.close()
                            drawPath(path, shadeColor)
                        }
                    }

                    // Plot curves
                    expressions.forEachIndexed { idx, expr ->
                        if (expr.isBlank()) return@forEachIndexed
                        val path = Path()
                        var started = false
                        var prevY: Double? = null
                        val samples = w.toInt().coerceIn(220, 600)
                        for (i in 0..samples) {
                            val x = xMin + spanX * i / samples
                            val y = MathEngine.evaluateAtX(expr, x, angleMode)
                            if (y == null || !y.isFinite() || abs(y - centerY) > spanY * 8.0) {
                                started = false
                                prevY = null
                                continue
                            }
                            val jump = prevY != null && abs(y - prevY) > spanY * 2.5
                            val px = sx(x)
                            val py = sy(y)
                            if (!started || jump) {
                                path.moveTo(px, py)
                                started = true
                            } else {
                                path.lineTo(px, py)
                            }
                            prevY = y
                        }
                        drawPath(path, curveColors[idx], style = Stroke(width = if (idx == activeFn) 5f else 3f))
                    }

                    // Roots markers
                    roots.forEach { r ->
                        drawCircle(curveColors[activeFn], radius = 7f, center = Offset(sx(r), sy(0.0)), style = Stroke(2.5f))
                    }

                    // Trace cursor & tangent line
                    if (traceMode && traceY != null) {
                        val cx = sx(traceX)
                        val cy = sy(traceY)
                        drawLine(tangentColor.copy(alpha = 0.45f), Offset(cx, 0f), Offset(cx, h), strokeWidth = 1.5f)
                        if (traceSlope != null) {
                            val dx = spanX * 0.16
                            val x1 = traceX - dx
                            val y1 = traceY - traceSlope * dx
                            val x2 = traceX + dx
                            val y2 = traceY + traceSlope * dx
                            drawLine(tangentColor, Offset(sx(x1), sy(y1)), Offset(sx(x2), sy(y2)), strokeWidth = 3f)
                        }
                        drawCircle(curveColors[activeFn], radius = 8f, center = Offset(cx, cy))
                    }
                }
            }

            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = traceMode,
                        onClick = { traceMode = !traceMode },
                        label = { Text(stringResource(R.string.graph_trace)) },
                    )
                    FilterChip(
                        selected = showIntegral,
                        onClick = { showIntegral = !showIntegral },
                        label = { Text(stringResource(R.string.graph_integral)) },
                    )
                    listOf("f₁", "f₂", "f₃").forEachIndexed { idx, label ->
                        FilterChip(
                            selected = activeFn == idx,
                            onClick = { activeFn = idx },
                            label = { Text(label) },
                        )
                    }
                }
            }

            if (traceMode) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MetricTile("x", fmt(traceX), Modifier.weight(1f))
                        MetricTile("f(x)", traceY?.let(fmt) ?: "—", Modifier.weight(1f))
                        MetricTile("f'(x)", traceSlope?.let(fmt) ?: "—", Modifier.weight(1f))
                    }
                }
            }

            if (showIntegral) {
                item {
                    ToolCard(title = stringResource(R.string.graph_integral)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NumberInputField(intA, { intA = it }, "a", Modifier.weight(1f))
                            NumberInputField(intB, { intB = it }, "b", Modifier.weight(1f))
                        }
                        Text(
                            text = "∫ f(x) dx = ${integralVal?.let(fmt) ?: "—"}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            if (roots.isNotEmpty()) {
                item {
                    ToolCard(title = stringResource(R.string.graph_roots)) {
                        Text(
                            text = roots.joinToString(", ") { fmt(it) },
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }

            item {
                ToolCard(title = stringResource(R.string.graph_functions)) {
                    OutlinedTextField(f1, { f1 = it }, label = { Text("f₁(x)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(f2, { f2 = it }, label = { Text("f₂(x)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(f3, { f3 = it }, label = { Text("f₃(x)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Text(
                        text = stringResource(R.string.graph_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

private fun niceStep(raw: Double): Double {
    if (raw <= 0.0 || !raw.isFinite()) return 1.0
    val exp = floor(log10(raw))
    val base = 10.0.pow(exp)
    val frac = raw / base
    val nice = when {
        frac <= 1.0 -> 1.0
        frac <= 2.0 -> 2.0
        frac <= 5.0 -> 5.0
        else -> 10.0
    }
    return nice * base.coerceAtLeast(1e-6)
}
