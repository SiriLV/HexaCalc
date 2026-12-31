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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.hexacalc.app.R
import com.hexacalc.app.data.AppSettings
import com.hexacalc.app.math.MathEngine
import com.hexacalc.app.ui.common.HexaTopBar
import com.hexacalc.app.ui.common.MetricTile
import com.hexacalc.app.ui.common.ToolCard
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

@Composable
fun ProjectileScreen(settings: AppSettings, onBack: () -> Unit) {
    val isRu = Locale.getDefault().language == "ru"
    var speed by remember { mutableDoubleStateOf(30.0) }
    var angle by remember { mutableDoubleStateOf(45.0) }
    var height0 by remember { mutableDoubleStateOf(0.0) }
    var airDrag by remember { mutableStateOf(true) }
    var planet by remember { mutableStateOf(PLANET_PRESETS.first()) }
    var obj by remember { mutableStateOf(OBJECT_PRESETS.first()) }

    val vacuumResult = remember(speed, angle, height0, planet) {
        ProjectileMath.simulate(speed, angle, height0, planet.gravity, airDrag = false)
    }
    val simResult = remember(speed, angle, height0, planet, obj, airDrag) {
        ProjectileMath.simulate(
            speed = speed,
            angleDeg = angle,
            height0 = height0,
            gravity = planet.gravity,
            airDrag = airDrag,
            airDensity = planet.airDensity,
            dragCoeff = obj.dragCoeff,
            massKg = obj.massKg,
            areaM2 = obj.areaM2,
        )
    }

    var playing by remember { mutableStateOf(false) }
    var simTime by remember { mutableDoubleStateOf(0.0) }
    var launchId by remember { mutableStateOf(0) }

    // Frame-clock playback independent of system animation scale
    LaunchedEffect(playing, launchId, simResult) {
        if (!playing) return@LaunchedEffect
        val total = simResult.flightTime.coerceAtLeast(0.1)
        val visualDuration = (total * 0.45).coerceIn(1.2, 4.5)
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
    val landed = simResult.flightTime > 0.0 && simTime >= simResult.flightTime - 1e-4
    val fmt = remember(settings) {
        { v: Double -> MathEngine.formatDouble(v, 2, settings.decimalSeparator, settings.grouping) }
    }

    val primary = MaterialTheme.colorScheme.primary
    val accent = MaterialTheme.colorScheme.tertiary
    val muted = MaterialTheme.colorScheme.outlineVariant
    val groundColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)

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
                        .height(250.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .pointerInput(Unit) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                val originX = 36f
                                val originY = size.height - 34f
                                val dx = (change.position.x - originX).coerceAtLeast(10f)
                                val dy = (originY - change.position.y).coerceAtLeast(1f)
                                val deg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).coerceIn(5.0, 88.0)
                                val dist = hypot(dx.toDouble(), dy.toDouble())
                                angle = deg
                                speed = (dist / 4.2).coerceIn(5.0, 80.0)
                                playing = false
                                simTime = 0.0
                            }
                        },
                ) {
                    val padL = 36f
                    val padR = 24f
                    val padT = 24f
                    val padB = 34f
                    val plotW = size.width - padL - padR
                    val plotH = size.height - padT - padB
                    val maxRange = maxOf(vacuumResult.range, simResult.range, 10.0) * 1.08
                    val maxHeight = maxOf(vacuumResult.maxHeight, simResult.maxHeight, 5.0) * 1.15

                    fun sx(x: Double): Float = (padL + x / maxRange * plotW).toFloat()
                    fun sy(y: Double): Float = (size.height - padB - y / maxHeight * plotH).toFloat()

                    // Ground line
                    drawLine(groundColor, Offset(padL - 12f, sy(0.0)), Offset(size.width - padR + 8f, sy(0.0)), strokeWidth = 3f)

                    // Vacuum dashed reference trajectory
                    if (airDrag) {
                        val vacPath = Path()
                        vacuumResult.points.forEachIndexed { idx, p ->
                            if (idx == 0) vacPath.moveTo(sx(p.x), sy(p.y)) else vacPath.lineTo(sx(p.x), sy(p.y))
                        }
                        drawPath(
                            vacPath,
                            muted,
                            style = Stroke(width = 3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))),
                        )
                    }

                    // Active trajectory traveled up to simTime + faint full preview
                    val fullPath = Path()
                    simResult.points.forEachIndexed { idx, p ->
                        if (idx == 0) fullPath.moveTo(sx(p.x), sy(p.y)) else fullPath.lineTo(sx(p.x), sy(p.y))
                    }
                    drawPath(fullPath, primary.copy(alpha = 0.25f), style = Stroke(width = 4f))

                    val activePath = Path()
                    var moved = false
                    for (p in simResult.points) {
                        if (p.t > simTime) break
                        if (!moved) { activePath.moveTo(sx(p.x), sy(p.y)); moved = true }
                        else activePath.lineTo(sx(p.x), sy(p.y))
                    }
                    if (moved) {
                        activePath.lineTo(sx(currentPt.x), sy(currentPt.y))
                        drawPath(activePath, primary, style = Stroke(width = 5.5f))
                    }

                    // Launch vector arrow
                    val rad = angle * Math.PI / 180.0
                    val vecLen = (speed / 80.0 * 78.0 + 18.0).toFloat()
                    val start = Offset(sx(0.0), sy(height0))
                    val tip = Offset(start.x + vecLen * cos(rad).toFloat(), start.y - vecLen * sin(rad).toFloat())
                    drawLine(accent, start, tip, strokeWidth = 4f)

                    // Projectile ball + landing ring
                    val ball = Offset(sx(currentPt.x), sy(currentPt.y))
                    if (landed) {
                        drawCircle(accent.copy(alpha = 0.35f), radius = 20f, center = ball, style = Stroke(3.5f))
                    }
                    drawCircle(accent, radius = 10f, center = ball)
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
                    MetricTile(stringResource(R.string.proj_impact), "${fmt(simResult.impactSpeed)} m/s", Modifier.weight(1f))
                    MetricTile(stringResource(R.string.proj_opt_angle), "${fmt(simResult.optimalAngleDeg)}°", Modifier.weight(1f))
                }
            }

            item {
                ToolCard {
                    Text("${stringResource(R.string.proj_speed)}: ${fmt(speed)} m/s", style = MaterialTheme.typography.labelLarge)
                    Slider(speed.toFloat(), { speed = it.toDouble(); playing = false; simTime = 0.0 }, valueRange = 5f..80f)
                    Text("${stringResource(R.string.proj_angle)}: ${fmt(angle)}°", style = MaterialTheme.typography.labelLarge)
                    Slider(angle.toFloat(), { angle = it.toDouble(); playing = false; simTime = 0.0 }, valueRange = 5f..88f)
                    Text("${stringResource(R.string.proj_height)}: ${fmt(height0)} m", style = MaterialTheme.typography.labelLarge)
                    Slider(height0.toFloat(), { height0 = it.toDouble(); playing = false; simTime = 0.0 }, valueRange = 0f..50f)
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(stringResource(R.string.proj_air_drag))
                        Switch(checked = airDrag, onCheckedChange = { airDrag = it; playing = false; simTime = 0.0 })
                    }
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PLANET_PRESETS.forEach { p ->
                            FilterChip(
                                selected = planet.id == p.id,
                                onClick = { planet = p; playing = false; simTime = 0.0 },
                                label = { Text(if (isRu) p.nameRu else p.nameEn) },
                            )
                        }
                    }
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OBJECT_PRESETS.forEach { o ->
                            FilterChip(
                                selected = obj.id == o.id,
                                onClick = { obj = o; playing = false; simTime = 0.0 },
                                label = { Text(if (isRu) o.nameRu else o.nameEn) },
                            )
                        }
                    }
                }
            }
        }
    }
}
