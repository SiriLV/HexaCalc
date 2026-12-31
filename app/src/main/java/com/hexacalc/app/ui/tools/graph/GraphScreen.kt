@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.hexacalc.app.ui.tools.graph

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hexacalc.app.R
import com.hexacalc.app.data.AppSettings
import com.hexacalc.app.math.AngleMode
import com.hexacalc.app.math.MathEngine
import com.hexacalc.app.ui.common.HexaTopBar
import com.hexacalc.app.ui.common.MetricTile
import com.hexacalc.app.ui.common.NumberInputField
import com.hexacalc.app.ui.common.ToolCard
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin

private val PLOT_PALETTE = listOf(
    Color(0xFF7C4DFF),
    Color(0xFFFF7043),
    Color(0xFF00BFA5),
    Color(0xFF2979FF),
    Color(0xFFE91E63),
    Color(0xFFFFC107),
    Color(0xFF66BB6A),
    Color(0xFF00BCD4),
    Color(0xFFAB47BC),
    Color(0xFF8D6E63),
)

private data class PlotFunction(
    val id: Int,
    val expression: String,
    val colorIndex: Int,
    val visible: Boolean = true,
)

private enum class GraphDim { D2, D3 }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GraphScreen(settings: AppSettings, onBack: () -> Unit) {
    var dim by remember { mutableStateOf(GraphDim.D2) }
    var nextId by remember { mutableIntStateOf(3) }
    val functions = remember {
        mutableStateListOf(
            PlotFunction(1, "sin(x)", 0, true),
            PlotFunction(2, "0.25*x^2 - 1", 1, true),
        )
    }
    var activeFnId by remember { mutableIntStateOf(1) }

    var centerX by remember { mutableDoubleStateOf(0.0) }
    var centerY by remember { mutableDoubleStateOf(0.0) }
    var spanX by remember { mutableDoubleStateOf(12.0) }

    var traceMode by remember { mutableStateOf(false) }
    var traceX by remember { mutableDoubleStateOf(0.0) }
    var showIntegral by remember { mutableStateOf(false) }
    var intA by remember { mutableStateOf("0") }
    var intB by remember { mutableStateOf("3.14159") }

    // 3D state
    var expr3d by remember { mutableStateOf("sin(sqrt(x^2 + y^2))") }
    var range3d by remember { mutableDoubleStateOf(6.0) }
    var resolution3d by remember { mutableIntStateOf(20) }
    var wireframe3d by remember { mutableStateOf(true) }
    var yaw3d by remember { mutableDoubleStateOf(0.68) }
    var pitch3d by remember { mutableDoubleStateOf(0.55) }
    var zoom3d by remember { mutableDoubleStateOf(1.0) }

    val fmt = remember(settings) {
        { v: Double -> MathEngine.formatDouble(v, 3, settings.decimalSeparator, settings.grouping) }
    }

    val activeFn = functions.firstOrNull { it.id == activeFnId } ?: functions.firstOrNull()
    val activeExpr = activeFn?.expression.orEmpty()
    val traceY = if (dim == GraphDim.D2 && activeExpr.isNotBlank()) MathEngine.evaluateAtX(activeExpr, traceX, AngleMode.RAD) else null
    val traceSlope = if (dim == GraphDim.D2 && activeExpr.isNotBlank()) MathEngine.numericalDerivative(activeExpr, traceX, AngleMode.RAD) else null
    val roots = remember(dim, activeExpr, centerX, spanX) {
        if (dim != GraphDim.D2 || activeExpr.isBlank()) emptyList()
        else MathEngine.findRoots(activeExpr, centerX - spanX / 2.0, centerX + spanX / 2.0, AngleMode.RAD).take(10)
    }
    val integralVal = remember(dim, activeExpr, intA, intB, showIntegral) {
        if (dim != GraphDim.D2 || !showIntegral || activeExpr.isBlank()) null
        else {
            val a = MathEngine.parseUserNumber(intA)
            val b = MathEngine.parseUserNumber(intB)
            if (a != null && b != null) MathEngine.definiteIntegral(activeExpr, a, b, AngleMode.RAD) else null
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            HexaTopBar(
                title = stringResource(R.string.tool_graph),
                onBack = onBack,
                actions = {
                    if (dim == GraphDim.D2) {
                        IconButton(onClick = { spanX = (spanX * 0.7).coerceAtLeast(0.4) }) {
                            Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.graph_zoom_in))
                        }
                        IconButton(onClick = { spanX = (spanX * 1.4).coerceAtMost(400.0) }) {
                            Icon(Icons.Rounded.Remove, contentDescription = stringResource(R.string.graph_zoom_out))
                        }
                        IconButton(onClick = { centerX = 0.0; centerY = 0.0; spanX = 12.0; traceX = 0.0 }) {
                            Icon(Icons.Rounded.CenterFocusStrong, contentDescription = stringResource(R.string.graph_reset))
                        }
                    } else {
                        IconButton(onClick = { yaw3d = 0.68; pitch3d = 0.55; zoom3d = 1.0 }) {
                            Icon(Icons.Rounded.CenterFocusStrong, contentDescription = stringResource(R.string.graph_reset))
                        }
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
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = dim == GraphDim.D2,
                        onClick = { dim = GraphDim.D2 },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                    ) { Text("2D  y = f(x)") }
                    SegmentedButton(
                        selected = dim == GraphDim.D3,
                        onClick = { dim = GraphDim.D3 },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                    ) { Text("3D  z = f(x, y)") }
                }
            }

            if (dim == GraphDim.D2) {
                item {
                    Graph2DCanvas(
                        functions = functions.toList(),
                        activeFnId = activeFn?.id ?: -1,
                        centerX = centerX,
                        centerY = centerY,
                        spanX = spanX,
                        traceMode = traceMode,
                        traceX = traceX,
                        traceY = traceY,
                        traceSlope = traceSlope,
                        roots = roots,
                        showIntegral = showIntegral,
                        intA = MathEngine.parseUserNumber(intA),
                        intB = MathEngine.parseUserNumber(intB),
                        onPanZoom = { newCx, newCy, newSpan ->
                            centerX = newCx
                            centerY = newCy
                            spanX = newSpan
                        },
                        onTraceX = { traceX = it },
                    )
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
                        Button(
                            onClick = {
                                val id = nextId++
                                functions.add(PlotFunction(id, "cos(x)", id % PLOT_PALETTE.size, true))
                                activeFnId = id
                            },
                        ) {
                            Icon(Icons.Rounded.Add, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.graph_add_fn))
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
                            Text(roots.joinToString(", ") { fmt(it) }, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }

                itemsIndexed(functions, key = { _, fn -> fn.id }) { idx, fn ->
                    val fnColor = PLOT_PALETTE[fn.colorIndex % PLOT_PALETTE.size]
                    val isActive = fn.id == activeFn?.id
                    ToolCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(fnColor)
                                    .border(if (isActive) 3.dp else 0.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                    .clickable {
                                        activeFnId = fn.id
                                        functions[idx] = fn.copy(colorIndex = (fn.colorIndex + 1) % PLOT_PALETTE.size)
                                    },
                            )
                            OutlinedTextField(
                                value = fn.expression,
                                onValueChange = {
                                    activeFnId = fn.id
                                    functions[idx] = fn.copy(expression = it)
                                },
                                label = { Text("f${idx + 1}(x)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                            )
                            IconButton(onClick = { functions[idx] = fn.copy(visible = !fn.visible) }) {
                                Icon(
                                    imageVector = if (fn.visible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                    contentDescription = null,
                                    tint = if (fn.visible) fnColor else MaterialTheme.colorScheme.outline,
                                )
                            }
                            if (functions.size > 1) {
                                IconButton(
                                    onClick = {
                                        functions.removeAt(idx)
                                        if (activeFnId == fn.id) activeFnId = functions.firstOrNull()?.id ?: -1
                                    },
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.action_delete))
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            PLOT_PALETTE.forEachIndexed { cIdx, c ->
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(c)
                                        .border(
                                            width = if (fn.colorIndex % PLOT_PALETTE.size == cIdx) 2.dp else 0.dp,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            shape = CircleShape,
                                        )
                                        .clickable {
                                            activeFnId = fn.id
                                            functions[idx] = fn.copy(colorIndex = cIdx)
                                        },
                                )
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = stringResource(R.string.graph_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                // 3D surface z = f(x, y)
                item {
                    Graph3DSurfaceCanvas(
                        expression = expr3d,
                        range = range3d,
                        resolution = resolution3d,
                        wireframe = wireframe3d,
                        yaw = yaw3d,
                        pitch = pitch3d,
                        zoom = zoom3d,
                        onOrbitZoom = { dy, dp, dz ->
                            yaw3d += dy
                            pitch3d = (pitch3d + dp).coerceIn(0.15, 1.48)
                            zoom3d = (zoom3d * dz).coerceIn(0.45, 3.0)
                        },
                    )
                }
                item {
                    ToolCard(title = stringResource(R.string.graph_functions)) {
                        val valid3d = remember(expr3d) { MathEngine.compile(expr3d) != null }
                        OutlinedTextField(
                            value = expr3d,
                            onValueChange = { expr3d = it },
                            label = { Text("z = f(x, y)") },
                            isError = expr3d.isNotBlank() && !valid3d,
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            listOf(
                                "sin(sqrt(x^2+y^2))",
                                "sin(x)*cos(y)",
                                "(x^2-y^2)/6",
                                "cos(x)+cos(y)",
                                "exp(-(x^2+y^2)/12)*4",
                            ).forEach { preset ->
                                FilterChip(
                                    selected = expr3d == preset,
                                    onClick = { expr3d = preset },
                                    label = { Text(preset) },
                                )
                            }
                        }
                        Text("${stringResource(R.string.graph_3d_range)}: ±${fmt(range3d)}", style = MaterialTheme.typography.labelLarge)
                        Slider(range3d.toFloat(), { range3d = it.toDouble() }, valueRange = 2f..15f)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.graph_3d_wireframe))
                            Switch(checked = wireframe3d, onCheckedChange = { wireframe3d = it })
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(14, 20, 26).forEach { res ->
                                FilterChip(
                                    selected = resolution3d == res,
                                    onClick = { resolution3d = res },
                                    label = { Text("${res}×$res") },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Graph2DCanvas(
    functions: List<PlotFunction>,
    activeFnId: Int,
    centerX: Double,
    centerY: Double,
    spanX: Double,
    traceMode: Boolean,
    traceX: Double,
    traceY: Double?,
    traceSlope: Double?,
    roots: List<Double>,
    showIntegral: Boolean,
    intA: Double?,
    intB: Double?,
    onPanZoom: (Double, Double, Double) -> Unit,
    onTraceX: (Double) -> Unit,
) {
    val measurer = rememberTextMeasurer()
    val curCx by rememberUpdatedState(centerX)
    val curCy by rememberUpdatedState(centerY)
    val curSpan by rememberUpdatedState(spanX)

    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f)
    val axisColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
    val tickTextColor = MaterialTheme.colorScheme.onSurfaceVariant
    val tickStyle = TextStyle(color = tickTextColor, fontSize = 10.sp, fontWeight = FontWeight.Medium)
    val activeFn = functions.firstOrNull { it.id == activeFnId }
    val activeColor = activeFn?.let { PLOT_PALETTE[it.colorIndex % PLOT_PALETTE.size] } ?: MaterialTheme.colorScheme.primary
    val tangentColor = MaterialTheme.colorScheme.secondary

    val compiledMap = remember(functions) {
        functions.associate { it.id to MathEngine.compile(it.expression) }
    }

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(340.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .pointerInput(traceMode) {
                if (traceMode) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        val frac = (change.position.x / size.width).coerceIn(0f, 1f)
                        onTraceX((curCx - curSpan / 2.0) + frac * curSpan)
                    }
                } else {
                    detectTransformGestures { centroid, pan, zoom, _ ->
                        val w = size.width.toDouble().coerceAtLeast(1.0)
                        val h = size.height.toDouble().coerceAtLeast(1.0)
                        val oldSpan = curSpan
                        val oldUnitsPerPx = oldSpan / w
                        val oldSpanY = h * oldUnitsPerPx

                        // World coordinate under pinch centroid stays fixed during zoom
                        val anchorX = (curCx - oldSpan / 2.0) + centroid.x * oldUnitsPerPx
                        val anchorY = (curCy + oldSpanY / 2.0) - centroid.y * oldUnitsPerPx

                        val safeZoom = if (zoom.isFinite() && zoom > 0.05f) zoom.toDouble() else 1.0
                        val newSpan = (oldSpan / safeZoom).coerceIn(0.25, 500.0)
                        val newUnitsPerPx = newSpan / w
                        val newSpanY = h * newUnitsPerPx

                        val nextCx = anchorX - (centroid.x - w / 2.0) * newUnitsPerPx - pan.x * newUnitsPerPx
                        val nextCy = anchorY + (centroid.y - h / 2.0) * newUnitsPerPx + pan.y * newUnitsPerPx
                        onPanZoom(nextCx, nextCy, newSpan)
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

        val step = niceStep(spanX / 5.5)
        val xAxisY = sy(0.0).coerceIn(18f, h - 24f)
        val yAxisX = sx(0.0).coerceIn(32f, w - 18f)

        // Grid + numeric X ticks
        var gx = floor(xMin / step) * step
        while (gx <= xMax + step * 0.001) {
            val px = sx(gx)
            drawLine(gridColor, Offset(px, 0f), Offset(px, h), strokeWidth = 1f)
            if (abs(gx) > step * 1e-4 && px in 22f..(w - 22f)) {
                val label = formatTick(gx, step)
                val tm = measurer.measure(label, tickStyle)
                val ly = (xAxisY + 4f).coerceIn(4f, h - tm.size.height - 2f)
                drawText(tm, topLeft = Offset(px - tm.size.width / 2f, ly))
            }
            gx += step
        }

        // Grid + numeric Y ticks
        var gy = floor(yMin / step) * step
        while (gy <= yMax + step * 0.001) {
            val py = sy(gy)
            drawLine(gridColor, Offset(0f, py), Offset(w, py), strokeWidth = 1f)
            if (abs(gy) > step * 1e-4 && py in 16f..(h - 16f)) {
                val label = formatTick(gy, step)
                val tm = measurer.measure(label, tickStyle)
                val lx = (yAxisX - tm.size.width - 6f).coerceIn(4f, w - tm.size.width - 4f)
                drawText(tm, topLeft = Offset(lx, py - tm.size.height / 2f))
            }
            gy += step
        }

        // Axes + origin 0 label
        if (0.0 in xMin..xMax) {
            val x0 = sx(0.0)
            drawLine(axisColor, Offset(x0, 0f), Offset(x0, h), strokeWidth = 2.6f)
        }
        if (0.0 in yMin..yMax) {
            val y0 = sy(0.0)
            drawLine(axisColor, Offset(0f, y0), Offset(w, y0), strokeWidth = 2.6f)
        }
        if (0.0 in xMin..xMax && 0.0 in yMin..yMax) {
            val tm0 = measurer.measure("0", tickStyle)
            drawText(tm0, topLeft = Offset(sx(0.0) + 4f, sy(0.0) + 4f))
        }

        val activeCompiled = activeFn?.let { compiledMap[it.id] }

        // Integral shade
        if (showIntegral && activeFn != null && activeFn.visible && activeCompiled != null && intA != null && intB != null && intA != intB) {
            val lo = minOf(intA, intB)
            val hi = maxOf(intA, intB)
            val path = Path()
            val n = 140
            path.moveTo(sx(lo), sy(0.0))
            for (i in 0..n) {
                val x = lo + (hi - lo) * i / n
                val y = activeCompiled.evaluate(x, 0.0, AngleMode.RAD) ?: 0.0
                path.lineTo(sx(x), sy(y.coerceIn(yMin - spanY, yMax + spanY)))
            }
            path.lineTo(sx(hi), sy(0.0))
            path.close()
            drawPath(path, activeColor.copy(alpha = 0.22f))
        }

        // Curves
        functions.forEach { fn ->
            if (!fn.visible || fn.expression.isBlank()) return@forEach
            val cFn = compiledMap[fn.id] ?: return@forEach
            val color = PLOT_PALETTE[fn.colorIndex % PLOT_PALETTE.size]
            val path = Path()
            var started = false
            var prevY: Double? = null
            val samples = w.toInt().coerceIn(260, 720)
            for (i in 0..samples) {
                val x = xMin + spanX * i / samples
                val y = cFn.evaluate(x, 0.0, AngleMode.RAD)
                if (y == null || !y.isFinite() || abs(y - centerY) > spanY * 10.0) {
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
            drawPath(path, color, style = Stroke(width = if (fn.id == activeFnId) 5.2f else 3.2f))
        }

        // Roots
        roots.forEach { r ->
            drawCircle(activeColor, radius = 7f, center = Offset(sx(r), sy(0.0)), style = Stroke(2.5f))
        }

        // Trace cursor + tangent
        if (traceMode && traceY != null) {
            val cx = sx(traceX)
            val cy = sy(traceY)
            drawLine(tangentColor.copy(alpha = 0.45f), Offset(cx, 0f), Offset(cx, h), strokeWidth = 1.6f)
            if (traceSlope != null) {
                val dx = spanX * 0.16
                drawLine(
                    tangentColor,
                    Offset(sx(traceX - dx), sy(traceY - traceSlope * dx)),
                    Offset(sx(traceX + dx), sy(traceY + traceSlope * dx)),
                    strokeWidth = 3f,
                )
            }
            drawCircle(activeColor, radius = 8f, center = Offset(cx, cy))
        }
    }
}

@Composable
private fun Graph3DSurfaceCanvas(
    expression: String,
    range: Double,
    resolution: Int,
    wireframe: Boolean,
    yaw: Double,
    pitch: Double,
    zoom: Double,
    onOrbitZoom: (Double, Double, Double) -> Unit,
) {
    val measurer = rememberTextMeasurer()
    val axisColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f)
    val labelStyle = TextStyle(color = MaterialTheme.colorScheme.onSurface, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    val wireColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.22f)
    val lowColor = Color(0xFF4F2CA3)
    val midColor = Color(0xFF00BFA5)
    val highColor = Color(0xFFFF8A33)

    val grid = remember(expression, range, resolution) {
        val compiled = MathEngine.compile(expression)
        val n = resolution.coerceIn(10, 30)
        val step = (2.0 * range) / n
        Array(n + 1) { i ->
            val x = -range + i * step
            DoubleArray(n + 1) { j ->
                val y = -range + j * step
                compiled?.evaluate(x, y, AngleMode.RAD)?.coerceIn(-range * 2.5, range * 2.5) ?: Double.NaN
            }
        }
    }

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(340.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, scale, _ ->
                    onOrbitZoom(
                        pan.x * 0.0085,
                        pan.y * 0.0075,
                        if (scale.isFinite() && scale > 0.05f) scale.toDouble() else 1.0,
                    )
                }
            },
    ) {
        val cx = size.width / 2f
        val cy = size.height / 2f + 12f
        val n = grid.size - 1
        var zMin = Double.POSITIVE_INFINITY
        var zMax = Double.NEGATIVE_INFINITY
        for (i in 0..n) for (j in 0..n) {
            val v = grid[i][j]
            if (v.isFinite()) {
                if (v < zMin) zMin = v
                if (v > zMax) zMax = v
            }
        }
        if (!zMin.isFinite() || !zMax.isFinite()) return@Canvas
        val zSpan = (zMax - zMin).takeIf { it > 1e-6 } ?: 1.0
        val zMid = (zMin + zMax) * 0.5

        val cosY = cos(yaw)
        val sinY = sin(yaw)
        val cosP = cos(pitch)
        val sinP = sin(pitch)
        val baseScale = (minOf(size.width, size.height) * 0.34 * zoom).toFloat()

        data class Proj(val x: Float, val y: Float, val depth: Double)
        fun project(nx: Double, ny: Double, nz: Double): Proj {
            val rx = nx * cosY - ny * sinY
            val ry = nx * sinY + ny * cosY
            val rz = nz * cosP - ry * sinP
            val depth = ry * cosP + nz * sinP
            val persp = 4.2 / (4.2 + depth * 0.55)
            return Proj(
                x = cx + (rx * persp * baseScale).toFloat(),
                y = cy - (rz * persp * baseScale).toFloat(),
                depth = depth,
            )
        }

        // Draw axes triad
        val origin = project(-1.0, -1.0, -0.7)
        val axX = project(1.12, -1.0, -0.7)
        val axY = project(-1.0, 1.12, -0.7)
        val axZ = project(-1.0, -1.0, 0.85)
        drawLine(axisColor, Offset(origin.x, origin.y), Offset(axX.x, axX.y), strokeWidth = 2.4f)
        drawLine(axisColor, Offset(origin.x, origin.y), Offset(axY.x, axY.y), strokeWidth = 2.4f)
        drawLine(axisColor, Offset(origin.x, origin.y), Offset(axZ.x, axZ.y), strokeWidth = 2.4f)
        drawText(measurer.measure("X (${formatTick(range, range)})", labelStyle), topLeft = Offset(axX.x - 16f, axX.y))
        drawText(measurer.measure("Y (${formatTick(range, range)})", labelStyle), topLeft = Offset(axY.x - 16f, axY.y))
        drawText(measurer.measure("Z [${formatTick(zMin, zSpan)}..${formatTick(zMax, zSpan)}]", labelStyle), topLeft = Offset(axZ.x - 12f, axZ.y - 16f))

        // Build depth-sorted surface quads
        data class Quad(val p0: Proj, val p1: Proj, val p2: Proj, val p3: Proj, val depth: Double, val t: Float)
        val quads = ArrayList<Quad>(n * n)
        for (i in 0 until n) {
            val nx0 = -1.0 + 2.0 * i / n
            val nx1 = -1.0 + 2.0 * (i + 1) / n
            for (j in 0 until n) {
                val z00 = grid[i][j]
                val z10 = grid[i + 1][j]
                val z11 = grid[i + 1][j + 1]
                val z01 = grid[i][j + 1]
                if (!z00.isFinite() || !z10.isFinite() || !z11.isFinite() || !z01.isFinite()) continue
                val ny0 = -1.0 + 2.0 * j / n
                val ny1 = -1.0 + 2.0 * (j + 1) / n
                val nz00 = (z00 - zMid) / zSpan * 1.1
                val nz10 = (z10 - zMid) / zSpan * 1.1
                val nz11 = (z11 - zMid) / zSpan * 1.1
                val nz01 = (z01 - zMid) / zSpan * 1.1
                val p0 = project(nx0, ny0, nz00)
                val p1 = project(nx1, ny0, nz10)
                val p2 = project(nx1, ny1, nz11)
                val p3 = project(nx0, ny1, nz01)
                val avgZ = (z00 + z10 + z11 + z01) * 0.25
                val t = ((avgZ - zMin) / zSpan).toFloat().coerceIn(0f, 1f)
                quads += Quad(p0, p1, p2, p3, (p0.depth + p1.depth + p2.depth + p3.depth) * 0.25, t)
            }
        }
        quads.sortByDescending { it.depth }
        val path = Path()
        for (q in quads) {
            path.reset()
            path.moveTo(q.p0.x, q.p0.y)
            path.lineTo(q.p1.x, q.p1.y)
            path.lineTo(q.p2.x, q.p2.y)
            path.lineTo(q.p3.x, q.p3.y)
            path.close()
            val c = if (q.t < 0.5f) lerp(lowColor, midColor, q.t * 2f) else lerp(midColor, highColor, (q.t - 0.5f) * 2f)
            drawPath(path, c.copy(alpha = 0.88f))
            if (wireframe) drawPath(path, wireColor, style = Stroke(width = 0.8f))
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

private fun formatTick(value: Double, step: Double): String {
    if (abs(value) < 1e-9) return "0"
    return when {
        abs(value) >= 1000.0 -> String.format(java.util.Locale.US, "%.0f", value)
        step >= 1.0 && abs(value - kotlin.math.round(value)) < 1e-6 -> String.format(java.util.Locale.US, "%.0f", value)
        step >= 0.1 -> String.format(java.util.Locale.US, "%.1f", value)
        else -> String.format(java.util.Locale.US, "%.2f", value)
    }
}
