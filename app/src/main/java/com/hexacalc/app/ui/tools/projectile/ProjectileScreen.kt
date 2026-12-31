package com.hexacalc.app.ui.tools.projectile

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.hexacalc.app.math.MathEngine
import com.hexacalc.app.ui.common.HexaTopBar
import com.hexacalc.app.ui.common.MetricTile
import com.hexacalc.app.ui.common.ToolCard
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

@Composable
fun ProjectileScreen(settings: AppSettings, onBack: () -> Unit) {
    val isRu = Locale.getDefault().language == "ru"
    var speed by remember { mutableDoubleStateOf(30.0) }
    var angle by remember { mutableDoubleStateOf(45.0) }
    var height0 by remember { mutableDoubleStateOf(10.0) }
    var gravity by remember { mutableDoubleStateOf(9.80665) }
    var airDensity by remember { mutableDoubleStateOf(1.225) }
    var massKg by remember { mutableDoubleStateOf(5.0) }
    var dragCoeff by remember { mutableDoubleStateOf(0.47) }
    var areaM2 by remember { mutableDoubleStateOf(0.018) }
    var wind by remember { mutableDoubleStateOf(0.0) }
    var restitution by remember { mutableDoubleStateOf(0.5) }
    var airDrag by remember { mutableStateOf(true) }
    var selectedPlanetId by remember { mutableStateOf("earth") }
    var selectedObjId by remember { mutableStateOf("cannonball") }

    val vacuumResult = remember(speed, angle, height0, gravity) {
        ProjectileMath.simulate(speed, angle, height0, gravity, airDrag = false)
    }
    val simResult = remember(speed, angle, height0, gravity, airDrag, airDensity, dragCoeff, massKg, areaM2, wind, restitution) {
        ProjectileMath.simulate(
            speed = speed,
            angleDeg = angle,
            height0 = height0,
            gravity = gravity,
            airDrag = airDrag,
            airDensity = airDensity,
            dragCoeff = dragCoeff,
            massKg = massKg,
            areaM2 = areaM2,
            windSpeed = wind,
            restitution = restitution,
        )
    }

    var playing by remember { mutableStateOf(false) }
    var simTime by remember { mutableDoubleStateOf(0.0) }
    var launchId by remember { mutableIntStateOf(0) }

    LaunchedEffect(playing, launchId, simResult) {
        if (!playing) return@LaunchedEffect
        val total = simResult.flightTime.coerceAtLeast(0.05)
        val visualDuration = (total * 0.45).coerceIn(1.2, 5.5)
        val speedFactor = total / visualDuration
        var lastNanos = withFrameNanos { it }
        while (playing) {
            val now = withFrameNanos { it }
            val dt = ((now - lastNanos) / 1_000_000_000.0).coerceIn(0.0, 0.05)
            lastNanos = now
            val next = simTime + dt * speedFactor
            if (next >= total) {
                simTime = total
                playing = false
            } else {
                simTime = next
            }
        }
    }

    val currentPt = ProjectileMath.sampleAtTime(simResult, simTime)
    val ke = 0.5 * massKg * currentPt.speed * currentPt.speed
    val pe = massKg * gravity * currentPt.y
    val landed = simResult.flightTime > 0.0 && simTime >= simResult.flightTime - 1e-4

    val fmt = remember(settings) {
        { v: Double -> MathEngine.formatDouble(v, 2, settings.decimalSeparator, settings.grouping) }
    }

    val measurer = rememberTextMeasurer()
    val primary = MaterialTheme.colorScheme.primary
    val accent = MaterialTheme.colorScheme.tertiary
    val muted = MaterialTheme.colorScheme.outlineVariant
    val groundColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f)
    val labelStyle = TextStyle(color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp, fontWeight = FontWeight.Medium)

    // Symmetric or dynamic X span supporting full 360° backward launches
    val worldMinX = minOf(vacuumResult.minX, simResult.minX, 0.0)
    val worldMaxX = maxOf(vacuumResult.maxX, simResult.maxX, 10.0)
    val xPad = maxOf(5.0, (worldMaxX - worldMinX) * 0.08)
    val xLo = worldMinX - xPad
    val xHi = worldMaxX + xPad
    val worldMaxY = maxOf(vacuumResult.maxHeight, simResult.maxHeight, height0, 5.0) * 1.18
    val curXLo by rememberUpdatedState(xLo)
    val curXHi by rememberUpdatedState(xHi)
    val curH0 by rememberUpdatedState(height0)
    val curMaxY by rememberUpdatedState(worldMaxY)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = { HexaTopBar(stringResource(R.string.tool_projectile), onBack = onBack) },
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
                        .height(270.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .pointerInput(Unit) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                // Full 360° angle vector drag from current origin launch point
                                val padL = 28f
                                val padR = 28f
                                val padT = 24f
                                val padB = 34f
                                val plotW = size.width - padL - padR
                                val plotH = size.height - padT - padB
                                val ox = (padL + (0.0 - curXLo) / (curXHi - curXLo).coerceAtLeast(1.0) * plotW).toFloat()
                                val oy = (size.height - padB - curH0 / curMaxY.coerceAtLeast(1.0) * plotH).toFloat()
                                val dx = change.position.x - ox
                                val dy = oy - change.position.y
                                val deg = ((Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())) % 360.0) + 360.0) % 360.0
                                val dist = hypot(dx.toDouble(), dy.toDouble())
                                angle = deg
                                speed = (dist / 2.6).coerceIn(1.0, 120.0)
                                playing = false
                                simTime = 0.0
                            }
                        },
                ) {
                    val padL = 28f
                    val padR = 28f
                    val padT = 24f
                    val padB = 34f
                    val plotW = size.width - padL - padR
                    val plotH = size.height - padT - padB
                    val spanX = (xHi - xLo).coerceAtLeast(1.0)

                    fun sx(x: Double): Float = (padL + (x - xLo) / spanX * plotW).toFloat()
                    fun sy(y: Double): Float = (size.height - padB - y / worldMaxY * plotH).toFloat()

                    // Ground & origin marker
                    drawLine(groundColor, Offset(padL - 8f, sy(0.0)), Offset(size.width - padR + 8f, sy(0.0)), strokeWidth = 3f)
                    drawLine(muted.copy(alpha = 0.5f), Offset(sx(0.0), padT), Offset(sx(0.0), sy(0.0)), strokeWidth = 1.6f)
                    drawText(measurer.measure("${fmt(xLo)} m", labelStyle), topLeft = Offset(padL, sy(0.0) + 6f))
                    drawText(measurer.measure("${fmt(xHi)} m", labelStyle), topLeft = Offset(size.width - padR - 46f, sy(0.0) + 6f))

                    // Wind indicator arrow at top right
                    if (abs(wind) > 0.2) {
                        val wx = size.width - 70f
                        val wy = 24f
                        val dir = if (wind > 0) 1f else -1f
                        drawLine(Color(0xFF00BFA5), Offset(wx - dir * 18f, wy), Offset(wx + dir * 18f, wy), strokeWidth = 3f)
                        drawText(measurer.measure("wind ${fmt(wind)} m/s", labelStyle), topLeft = Offset(wx - 34f, wy + 6f))
                    }

                    // Vacuum reference
                    if (airDrag) {
                        val vacPath = Path()
                        vacuumResult.points.forEachIndexed { idx, p ->
                            if (idx == 0) vacPath.moveTo(sx(p.x), sy(p.y)) else vacPath.lineTo(sx(p.x), sy(p.y))
                        }
                        drawPath(vacPath, muted, style = Stroke(2.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))))
                    }

                    // Full trajectory preview + active path
                    val fullPath = Path()
                    simResult.points.forEachIndexed { idx, p ->
                        if (idx == 0) fullPath.moveTo(sx(p.x), sy(p.y)) else fullPath.lineTo(sx(p.x), sy(p.y))
                    }
                    drawPath(fullPath, primary.copy(alpha = 0.26f), style = Stroke(4f))

                    val activePath = Path()
                    var moved = false
                    for (p in simResult.points) {
                        if (p.t > simTime) break
                        if (!moved) { activePath.moveTo(sx(p.x), sy(p.y)); moved = true }
                        else activePath.lineTo(sx(p.x), sy(p.y))
                    }
                    if (moved) {
                        activePath.lineTo(sx(currentPt.x), sy(currentPt.y))
                        drawPath(activePath, primary, style = Stroke(5.5f))
                    }

                    // Launch vector arrow (360°)
                    val rad = angle * PI / 180.0
                    val vecLen = (speed / 120.0 * 78.0 + 18.0).toFloat()
                    val start = Offset(sx(0.0), sy(height0))
                    val tip = Offset(start.x + vecLen * cos(rad).toFloat(), start.y - vecLen * sin(rad).toFloat())
                    drawLine(accent, start, tip, strokeWidth = 4f)
                    drawCircle(accent, radius = 5f, center = tip)

                    // Projectile ball
                    val ball = Offset(sx(currentPt.x), sy(currentPt.y))
                    if (landed) {
                        drawCircle(accent.copy(alpha = 0.35f), radius = 19f, center = ball, style = Stroke(3.2f))
                    }
                    drawCircle(accent, radius = 9.5f, center = ball)
                }
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            if (playing) {
                                playing = false
                            } else {
                                if (simTime >= simResult.flightTime - 1e-3) simTime = 0.0
                                launchId++
                                playing = true
                            }
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null)
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(if (playing) R.string.proj_pause else R.string.proj_launch))
                    }
                    OutlinedButton(onClick = { playing = false; simTime = 0.0 }) {
                        Icon(Icons.Rounded.Replay, contentDescription = stringResource(R.string.proj_reset))
                    }
                }
            }

            item {
                Slider(
                    value = if (simResult.flightTime > 0.0) (simTime / simResult.flightTime).toFloat().coerceIn(0f, 1f) else 0f,
                    onValueChange = { playing = false; simTime = it * simResult.flightTime },
                )
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricTile(stringResource(R.string.proj_range), "${fmt(simResult.range)} m", Modifier.weight(1f))
                    MetricTile(stringResource(R.string.proj_max_h), "${fmt(simResult.maxHeight)} m", Modifier.weight(1f))
                    MetricTile(stringResource(R.string.proj_time), "${fmt(simResult.flightTime)} s", Modifier.weight(1f))
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricTile("KE", "${fmt(ke)} J", Modifier.weight(1f))
                    MetricTile("PE", "${fmt(pe)} J", Modifier.weight(1f))
                    MetricTile(stringResource(R.string.proj_bounces), "${simResult.bounceCount}", Modifier.weight(1f))
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricTile(stringResource(R.string.proj_impact), "${fmt(simResult.impactSpeed)} m/s", Modifier.weight(1f))
                    MetricTile(stringResource(R.string.proj_opt_angle), "${fmt(simResult.optimalAngleDeg)}°", Modifier.weight(1f))
                }
            }

            item {
                ToolCard {
                    Text("${stringResource(R.string.proj_speed)}: ${fmt(speed)} m/s", style = MaterialTheme.typography.labelLarge)
                    Slider(speed.toFloat(), { speed = it.toDouble(); playing = false; simTime = 0.0 }, valueRange = 0f..150f)

                    Text("${stringResource(R.string.proj_angle)}: ${fmt(angle)}° (0–360°)", style = MaterialTheme.typography.labelLarge)
                    Slider(angle.toFloat(), { angle = it.toDouble(); playing = false; simTime = 0.0 }, valueRange = 0f..360f)

                    Text("${stringResource(R.string.proj_height)}: ${fmt(height0)} m", style = MaterialTheme.typography.labelLarge)
                    Slider(height0.toFloat(), { height0 = it.toDouble(); playing = false; simTime = 0.0 }, valueRange = 0f..150f)

                    Text("${stringResource(R.string.proj_gravity)}: ${fmt(gravity)} m/s²", style = MaterialTheme.typography.labelLarge)
                    Slider(gravity.toFloat(), { gravity = it.toDouble(); playing = false; simTime = 0.0 }, valueRange = 0.5f..30f)

                    Text("${stringResource(R.string.proj_wind)}: ${fmt(wind)} m/s", style = MaterialTheme.typography.labelLarge)
                    Slider(wind.toFloat(), { wind = it.toDouble(); playing = false; simTime = 0.0 }, valueRange = -30f..30f)

                    Text("${stringResource(R.string.proj_bounce)}: ${fmt(restitution)}", style = MaterialTheme.typography.labelLarge)
                    Slider(restitution.toFloat(), { restitution = it.toDouble(); playing = false; simTime = 0.0 }, valueRange = 0f..0.95f)

                    Text("${stringResource(R.string.proj_mass)}: ${fmt(massKg)} kg", style = MaterialTheme.typography.labelLarge)
                    Slider(massKg.toFloat(), { massKg = it.toDouble(); playing = false; simTime = 0.0 }, valueRange = 0.01f..50f)

                    Text("Cd: ${fmt(dragCoeff)}", style = MaterialTheme.typography.labelLarge)
                    Slider(dragCoeff.toFloat(), { dragCoeff = it.toDouble(); playing = false; simTime = 0.0 }, valueRange = 0.05f..2.0f)

                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(stringResource(R.string.proj_air_drag))
                        Switch(checked = airDrag, onCheckedChange = { airDrag = it; playing = false; simTime = 0.0 })
                    }
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PLANET_PRESETS.forEach { p ->
                            FilterChip(
                                selected = selectedPlanetId == p.id,
                                onClick = {
                                    selectedPlanetId = p.id
                                    gravity = p.gravity
                                    airDensity = p.airDensity
                                    playing = false; simTime = 0.0
                                },
                                label = { Text(if (isRu) p.nameRu else p.nameEn) },
                            )
                        }
                    }
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OBJECT_PRESETS.forEach { o ->
                            FilterChip(
                                selected = selectedObjId == o.id,
                                onClick = {
                                    selectedObjId = o.id
                                    dragCoeff = o.dragCoeff
                                    massKg = o.massKg
                                    areaM2 = o.areaM2
                                    playing = false; simTime = 0.0
                                },
                                label = { Text(if (isRu) o.nameRu else o.nameEn) },
                            )
                        }
                    }
                }
            }
        }
    }
}
