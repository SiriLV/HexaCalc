@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.hexacalc.app.ui.tools.sandbox

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hexacalc.app.R
import com.hexacalc.app.ui.common.HexaTopBar
import com.hexacalc.app.ui.common.MetricTile
import com.hexacalc.app.ui.common.ToolCard
import java.util.Locale
import java.util.UUID
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class SandboxView { D2, D3 }
private enum class SandboxTool(val labelRes: Int) {
    BALL(R.string.sb_tool_ball),
    FLUID(R.string.sb_tool_fluid),
    GEAR(R.string.sb_tool_gear),
    EMITTER(R.string.sb_tool_emitter),
    WALL(R.string.sb_tool_wall),
    ERASE(R.string.sb_tool_erase),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SandboxScreen(
    savedProjects: List<SandboxProject>,
    onSaveProject: (SandboxProject) -> Unit,
    onDeleteProject: (String) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isRu = Locale.getDefault().language == "ru"

    var baseSnapshot by remember { mutableStateOf(SandboxTemplates.gearTrain()) }
    var world by remember { mutableStateOf(baseSnapshot) }
    var playing by remember { mutableStateOf(true) }
    var viewMode by remember { mutableStateOf(SandboxView.D2) }
    var activeTool by remember { mutableStateOf(SandboxTool.BALL) }
    var material by remember { mutableStateOf(SandboxMaterial.RUBBER) }
    var fluidType by remember { mutableStateOf(FluidType.WATER) }
    var emitterAngle by remember { mutableDoubleStateOf(35.0) }
    var wallStart by remember { mutableStateOf<Pair<Double, Double>?>(null) }

    var yaw3d by remember { mutableDoubleStateOf(0.45) }
    var pitch3d by remember { mutableDoubleStateOf(0.32) }
    var zoom3d by remember { mutableDoubleStateOf(1.0) }

    var showProjectsDialog by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }
    val emitAccum = remember { mutableStateMapOf<Int, Double>() }

    val exportedMsg = stringResource(R.string.sb_exported)
    val importedMsg = stringResource(R.string.sb_imported)
    val savedMsg = stringResource(R.string.sb_saved)
    val failMsg = stringResource(R.string.msg_import_failed)

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val json = SandboxEngine.exportProjectJson(world)
                    val stream = context.contentResolver.openOutputStream(uri) ?: return@runCatching false
                    stream.bufferedWriter(Charsets.UTF_8).use { it.write(json) }
                    true
                }.getOrDefault(false)
            }
            Toast.makeText(context, if (ok) exportedMsg else failMsg, Toast.LENGTH_SHORT).show()
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val loaded = withContext(Dispatchers.IO) {
                runCatching {
                    val stream = context.contentResolver.openInputStream(uri) ?: return@runCatching null
                    val raw = stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    SandboxEngine.importProjectJson(raw)
                }.getOrNull()
            }
            if (loaded != null) {
                baseSnapshot = loaded
                world = loaded
                emitAccum.clear()
                Toast.makeText(context, importedMsg, Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, failMsg, Toast.LENGTH_SHORT).show()
            }
        }
    }

    LaunchedEffect(playing) {
        if (!playing) return@LaunchedEffect
        var lastNanos = withFrameNanos { it }
        while (playing) {
            val now = withFrameNanos { it }
            val dt = ((now - lastNanos) / 1_000_000_000.0).coerceIn(0.0, 0.032)
            lastNanos = now
            world = SandboxEngine.step(world, dt, emitAccum)
        }
    }

    fun loadProject(p: SandboxProject) {
        baseSnapshot = p
        world = p
        emitAccum.clear()
        wallStart = null
    }

    fun handleTap2D(wx: Double, wy: Double) {
        when (activeTool) {
            SandboxTool.BALL -> {
                val id = (world.bodies.maxOfOrNull { it.id } ?: 0) + 1
                world = world.copy(
                    bodies = (world.bodies + SandboxBody(id, wx, wy, 0.0, 0.0, 0.0, 0.0, 0.52, material))
                        .takeLast(SandboxEngine.MAX_BODIES),
                )
            }
            SandboxTool.FLUID -> {
                val burst = List(10) {
                    val ox = (Math.random() - 0.5) * 0.45
                    val oy = (Math.random() - 0.5) * 0.45
                    SandboxFluidParticle(wx + ox, wy + oy, 0.0, ox * 2, oy * 2, 0.0, fluidType)
                }
                world = world.copy(fluids = (world.fluids + burst).takeLast(SandboxEngine.MAX_FLUID_PARTICLES))
            }
            SandboxTool.GEAR -> {
                val id = (world.gears.maxOfOrNull { it.id } ?: 0) + 1
                val teeth = 10 + (id % 3) * 2
                val rad = 0.78 + (teeth - 8) * 0.09
                val isMotor = world.gears.none { it.isMotor }
                world = world.copy(
                    gears = world.gears + SandboxGear(
                        id = id,
                        x = wx,
                        y = wy,
                        teeth = teeth,
                        radius = rad,
                        isMotor = isMotor,
                        motorRpm = 24.0,
                        colorHex = if (isMotor) 0xFFFF8A33 else 0xFF7E57C2,
                    ),
                )
            }
            SandboxTool.EMITTER -> {
                val id = (world.emitters.maxOfOrNull { it.id } ?: 0) + 1
                world = world.copy(
                    emitters = world.emitters + SandboxEmitter(
                        id = id,
                        x = wx,
                        y = wy,
                        angleDeg = emitterAngle,
                        speed = 8.5,
                        ratePerSec = 10.0,
                        spawnsFluid = true,
                        fluidType = fluidType,
                        material = material,
                    ),
                )
            }
            SandboxTool.WALL -> {
                val prev = wallStart
                if (prev == null) {
                    wallStart = wx to wy
                } else {
                    val id = (world.walls.maxOfOrNull { it.id } ?: 0) + 1
                    world = world.copy(walls = world.walls + SandboxWall(id, prev.first, prev.second, wx, wy))
                    wallStart = null
                }
            }
            SandboxTool.ERASE -> {
                world = world.copy(
                    bodies = world.bodies.filterNot { hypot(it.x - wx, it.y - wy) <= it.radius + 0.45 },
                    gears = world.gears.filterNot { hypot(it.x - wx, it.y - wy) <= it.radius + 0.25 },
                    emitters = world.emitters.filterNot { hypot(it.x - wx, it.y - wy) <= 0.7 },
                    walls = world.walls.filterNot {
                        val mx = (it.x1 + it.x2) * 0.5
                        val my = (it.y1 + it.y2) * 0.5
                        hypot(mx - wx, my - wy) <= 0.9
                    },
                    fluids = world.fluids.filterNot { hypot(it.x - wx, it.y - wy) <= 0.8 },
                )
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            HexaTopBar(
                title = stringResource(R.string.tool_sandbox),
                onBack = onBack,
                actions = {
                    IconButton(onClick = { showProjectsDialog = true }) {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = stringResource(R.string.sb_projects))
                    }
                    IconButton(onClick = { showSaveDialog = true }) {
                        Icon(Icons.Rounded.Save, contentDescription = stringResource(R.string.action_save))
                    }
                    IconButton(onClick = { exportLauncher.launch("${world.name.replace(' ', '_')}.hexasandbox.json") }) {
                        Icon(Icons.Rounded.FileUpload, contentDescription = stringResource(R.string.action_export))
                    }
                    IconButton(onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) }) {
                        Icon(Icons.Rounded.Download, contentDescription = stringResource(R.string.action_import))
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = viewMode == SandboxView.D2,
                        onClick = { viewMode = SandboxView.D2 },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                    ) { Text("2D Lab") }
                    SegmentedButton(
                        selected = viewMode == SandboxView.D3,
                        onClick = { viewMode = SandboxView.D3 },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                    ) { Text("3D View") }
                }
            }

            item {
                SandboxCanvas(
                    world = world,
                    viewMode = viewMode,
                    wallStart = wallStart,
                    yaw = yaw3d,
                    pitch = pitch3d,
                    zoom = zoom3d,
                    onTap2D = ::handleTap2D,
                    onOrbitZoom = { dy, dp, dz ->
                        yaw3d += dy
                        pitch3d = (pitch3d + dp).coerceIn(-0.4, 1.35)
                        zoom3d = (zoom3d * dz).coerceIn(0.55, 2.5)
                    },
                )
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { playing = !playing },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null)
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(if (playing) R.string.proj_pause else R.string.proj_launch))
                    }
                    OutlinedButton(onClick = { loadProject(baseSnapshot) }) {
                        Icon(Icons.Rounded.Replay, contentDescription = stringResource(R.string.proj_reset))
                    }
                    OutlinedButton(onClick = {
                        world = world.copy(bodies = emptyList(), fluids = emptyList(), gears = emptyList(), springs = emptyList(), emitters = emptyList(), walls = emptyList())
                        wallStart = null
                    }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.action_clear))
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MetricTile(stringResource(R.string.sb_bodies), "${world.bodies.size}", Modifier.weight(1f))
                    MetricTile(stringResource(R.string.sb_gears), "${world.gears.size}", Modifier.weight(1f))
                    MetricTile(stringResource(R.string.sb_fluids), "${world.fluids.size}", Modifier.weight(1f))
                }
            }

            item {
                ToolCard(title = stringResource(R.string.sb_templates)) {
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SandboxTemplates.all.forEach { tpl ->
                            FilterChip(
                                selected = baseSnapshot.id == tpl.id,
                                onClick = { loadProject(tpl) },
                                label = { Text(tpl.name) },
                            )
                        }
                    }
                }
            }

            item {
                ToolCard(title = stringResource(R.string.sb_tools)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        SandboxTool.entries.forEach { tool ->
                            FilterChip(
                                selected = activeTool == tool,
                                onClick = { activeTool = tool; wallStart = null },
                                label = { Text(stringResource(tool.labelRes)) },
                            )
                        }
                    }
                    if (activeTool == SandboxTool.BALL || activeTool == SandboxTool.EMITTER) {
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            SandboxMaterial.entries.forEach { mat ->
                                FilterChip(
                                    selected = material == mat,
                                    onClick = { material = mat },
                                    label = { Text(if (isRu) mat.nameRu else mat.nameEn) },
                                )
                            }
                        }
                    }
                    if (activeTool == SandboxTool.FLUID || activeTool == SandboxTool.EMITTER) {
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FluidType.entries.forEach { ft ->
                                FilterChip(
                                    selected = fluidType == ft,
                                    onClick = { fluidType = ft },
                                    label = { Text(if (isRu) ft.nameRu else ft.nameEn) },
                                )
                            }
                        }
                    }
                    if (activeTool == SandboxTool.EMITTER) {
                        Text("${stringResource(R.string.proj_angle)}: ${emitterAngle.toInt()}°", style = MaterialTheme.typography.labelLarge)
                        Slider(emitterAngle.toFloat(), { emitterAngle = it.toDouble() }, valueRange = 0f..360f)
                    }
                }
            }

            item {
                ToolCard(title = stringResource(R.string.sb_environment)) {
                    Text("${stringResource(R.string.proj_gravity)}: ${String.format(Locale.US, "%.1f", world.gravity)} m/s²", style = MaterialTheme.typography.labelLarge)
                    Slider(world.gravity.toFloat(), { world = world.copy(gravity = it.toDouble()) }, valueRange = -10f..25f)
                    Text("${stringResource(R.string.proj_wind)}: ${String.format(Locale.US, "%.1f", world.wind)} m/s", style = MaterialTheme.typography.labelLarge)
                    Slider(world.wind.toFloat(), { world = world.copy(wind = it.toDouble()) }, valueRange = -15f..15f)
                }
            }
        }
    }

    if (showSaveDialog) {
        var name by remember { mutableStateOf(world.name) }
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text(stringResource(R.string.sb_save_project)) },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.curr_name)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val saved = world.copy(
                        id = "proj_${UUID.randomUUID().toString().take(8)}",
                        name = name.trim().ifEmpty { "Sandbox Lab" },
                    )
                    onSaveProject(saved)
                    baseSnapshot = saved
                    Toast.makeText(context, savedMsg, Toast.LENGTH_SHORT).show()
                    showSaveDialog = false
                }) { Text(stringResource(R.string.action_save)) }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }

    if (showProjectsDialog) {
        AlertDialog(
            onDismissRequest = { showProjectsDialog = false },
            title = { Text(stringResource(R.string.sb_projects)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (savedProjects.isEmpty()) {
                        Text(stringResource(R.string.sb_no_projects), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        savedProjects.forEach { proj ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                    .clickable {
                                        loadProject(proj)
                                        showProjectsDialog = false
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(proj.name, modifier = Modifier.weight(1f), fontWeight = FontWeight.Medium)
                                IconButton(onClick = { onDeleteProject(proj.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.action_delete))
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showProjectsDialog = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
}

@Composable
private fun SandboxCanvas(
    world: SandboxProject,
    viewMode: SandboxView,
    wallStart: Pair<Double, Double>?,
    yaw: Double,
    pitch: Double,
    zoom: Double,
    onTap2D: (Double, Double) -> Unit,
    onOrbitZoom: (Double, Double, Double) -> Unit,
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)
    val wallColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
    val springColor = MaterialTheme.colorScheme.tertiary
    val emitterColor = MaterialTheme.colorScheme.primary

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(330.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .pointerInput(viewMode) {
                if (viewMode == SandboxView.D2) {
                    detectTapGestures { offset ->
                        val wx = (offset.x / size.width - 0.5) * (2.0 * SandboxEngine.WORLD_HALF_W)
                        val wy = (0.5 - offset.y / size.height) * (2.0 * SandboxEngine.WORLD_HALF_H)
                        onTap2D(wx, wy)
                    }
                } else {
                    detectTransformGestures { _, pan, scale, _ ->
                        onOrbitZoom(
                            pan.x * 0.008,
                            pan.y * 0.006,
                            if (scale.isFinite() && scale > 0.05f) scale.toDouble() else 1.0,
                        )
                    }
                }
            },
    ) {
        val w = size.width
        val h = size.height
        val cosY = cos(yaw)
        val sinY = sin(yaw)
        val cosP = cos(pitch)
        val sinP = sin(pitch)

        fun project(wx: Double, wy: Double, wz: Double = 0.0): Pair<Offset, Float> {
            if (viewMode == SandboxView.D2) {
                val sx = ((wx / SandboxEngine.WORLD_HALF_W) * 0.5 + 0.5) * w
                val sy = (0.5 - (wy / SandboxEngine.WORLD_HALF_H) * 0.5) * h
                return Offset(sx.toFloat(), sy.toFloat()) to (w / (2f * SandboxEngine.WORLD_HALF_W.toFloat()))
            } else {
                val nx = wx / SandboxEngine.WORLD_HALF_W
                val ny = wy / SandboxEngine.WORLD_HALF_H
                val nz = wz / 4.0
                val rx = nx * cosY - nz * sinY
                val rz = nx * sinY + nz * cosY
                val ry = ny * cosP - rz * sinP
                val depth = rz * cosP + ny * sinP
                val persp = (3.4 / (3.4 + depth * 0.7)).toFloat()
                val scale = (minOf(w, h) * 0.42f * zoom.toFloat()) * persp
                return Offset(w / 2f + rx.toFloat() * scale * 1.15f, h / 2f - ry.toFloat() * scale) to (scale / 4.8f)
            }
        }

        // Background grid (or 3D floor plane)
        if (viewMode == SandboxView.D2) {
            for (gx in -5..5) {
                val (p1, _) = project(gx.toDouble(), -SandboxEngine.WORLD_HALF_H)
                val (p2, _) = project(gx.toDouble(), SandboxEngine.WORLD_HALF_H)
                drawLine(gridColor, p1, p2, 1f)
            }
            for (gy in -4..4) {
                val (p1, _) = project(-SandboxEngine.WORLD_HALF_W, gy.toDouble())
                val (p2, _) = project(SandboxEngine.WORLD_HALF_W, gy.toDouble())
                drawLine(gridColor, p1, p2, 1f)
            }
        } else {
            for (gx in -6..6 step 2) {
                val (p1, _) = project(gx.toDouble(), -SandboxEngine.WORLD_HALF_H, -2.2)
                val (p2, _) = project(gx.toDouble(), -SandboxEngine.WORLD_HALF_H, 2.2)
                drawLine(gridColor, p1, p2, 1.2f)
            }
            for (gz in -2..2) {
                val (p1, _) = project(-SandboxEngine.WORLD_HALF_W, -SandboxEngine.WORLD_HALF_H, gz.toDouble())
                val (p2, _) = project(SandboxEngine.WORLD_HALF_W, -SandboxEngine.WORLD_HALF_H, gz.toDouble())
                drawLine(gridColor, p1, p2, 1.2f)
            }
        }

        // Walls
        world.walls.forEach { wall ->
            val (a, _) = project(wall.x1, wall.y1, wall.z)
            val (b, _) = project(wall.x2, wall.y2, wall.z)
            drawLine(wallColor, a, b, strokeWidth = 6.dp.toPx(), cap = StrokeCap.Round)
        }
        wallStart?.let { (sx, sy) ->
            val (p, _) = project(sx, sy)
            drawCircle(emitterColor, radius = 6.dp.toPx(), center = p)
        }

        // Gears
        world.gears.forEach { g ->
            val (center, scalePx) = project(g.x, g.y, g.z)
            val rPx = (g.radius * scalePx).toFloat()
            drawGear(center, rPx, g.teeth, g.angle, Color(g.colorHex), g.isMotor)
        }

        // Springs
        val bodyMap = world.bodies.associateBy { it.id }
        world.springs.forEach { sp ->
            val a = bodyMap[sp.bodyAId] ?: return@forEach
            val b = bodyMap[sp.bodyBId] ?: return@forEach
            val (pa, _) = project(a.x, a.y, a.z)
            val (pb, _) = project(b.x, b.y, b.z)
            drawSpringCoil(pa, pb, springColor)
        }

        // Fluids
        world.fluids.forEach { f ->
            val (p, scalePx) = project(f.x, f.y, f.z)
            val rPx = (0.17f * scalePx).coerceAtLeast(3.5f)
            drawCircle(Color(f.type.colorHex).copy(alpha = 0.85f), radius = rPx, center = p)
        }

        // Rigid Bodies (3D specular shading)
        world.bodies.forEach { b ->
            val (p, scalePx) = project(b.x, b.y, b.z)
            val rPx = (b.radius * scalePx).toFloat().coerceAtLeast(5f)
            val baseColor = Color(b.material.colorHex)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.55f), baseColor, baseColor.copy(alpha = 0.8f)),
                    center = p + Offset(-rPx * 0.28f, -rPx * 0.28f),
                    radius = rPx * 1.4f,
                ),
                radius = rPx,
                center = p,
            )
            if (b.pinned) {
                drawCircle(Color.White, radius = rPx * 0.28f, center = p)
            }
        }

        // Emitters
        world.emitters.forEach { em ->
            val (p, scalePx) = project(em.x, em.y, em.z)
            val rad = em.angleDeg * PI / 180.0
            val tip = p + Offset((cos(rad) * scalePx * 0.9).toFloat(), (-sin(rad) * scalePx * 0.9).toFloat())
            drawLine(emitterColor, p, tip, strokeWidth = 5.dp.toPx(), cap = StrokeCap.Round)
            drawCircle(emitterColor, radius = 8.dp.toPx(), center = p)
        }
    }
}

private fun DrawScope.drawGear(
    center: Offset,
    radius: Float,
    teeth: Int,
    angleRad: Double,
    color: Color,
    isMotor: Boolean,
) {
    val path = Path()
    val steps = teeth.coerceAtLeast(6) * 2
    val outerR = radius * 1.12f
    val innerR = radius * 0.88f
    for (i in 0 until steps) {
        val r = if (i % 2 == 0) outerR else innerR
        val a0 = angleRad + i * 2.0 * PI / steps
        val a1 = angleRad + (i + 1) * 2.0 * PI / steps
        val x0 = center.x + (r * cos(a0)).toFloat()
        val y0 = center.y - (r * sin(a0)).toFloat()
        val x1 = center.x + (r * cos(a1)).toFloat()
        val y1 = center.y - (r * sin(a1)).toFloat()
        if (i == 0) path.moveTo(x0, y0) else path.lineTo(x0, y0)
        path.lineTo(x1, y1)
    }
    path.close()
    drawPath(path, color.copy(alpha = 0.82f))
    drawPath(path, color, style = Stroke(width = 2f))
    drawCircle(Color(0xFF1A1424), radius = radius * 0.34f, center = center)
    if (isMotor) {
        drawCircle(Color(0xFFFFE082), radius = radius * 0.16f, center = center)
    }
    // Rotation spoke indicator
    val spokeEnd = Offset(center.x + (radius * 0.72 * cos(angleRad)).toFloat(), center.y - (radius * 0.72 * sin(angleRad)).toFloat())
    drawLine(Color.White.copy(alpha = 0.6f), center, spokeEnd, strokeWidth = 2.5f)
}

private fun DrawScope.drawSpringCoil(a: Offset, b: Offset, color: Color) {
    val dx = b.x - a.x
    val dy = b.y - a.y
    val len = hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(1f)
    val nx = -dy / len
    val ny = dx / len
    val coils = 8
    val amp = 7.dp.toPx()
    val path = Path().apply {
        moveTo(a.x, a.y)
        for (i in 1 until coils) {
            val t = i.toFloat() / coils
            val side = if (i % 2 == 0) -1f else 1f
            lineTo(a.x + dx * t + nx * amp * side, a.y + dy * t + ny * amp * side)
        }
        lineTo(b.x, b.y)
    }
    drawPath(path, color, style = Stroke(width = 2.2.dp.toPx()))
}
