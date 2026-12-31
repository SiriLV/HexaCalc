@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.hexacalc.app.ui.tools.elements

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hexacalc.app.R
import com.hexacalc.app.ui.common.HexaTopBar
import com.hexacalc.app.ui.common.MetricTile
import com.hexacalc.app.ui.common.ToolCard
import com.hexacalc.app.ui.common.rememberFrameClock
import com.hexacalc.app.ui.common.rememberGrowthProgress
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class ElementsView { TABLE, LIST }

@Composable
fun ElementsScreen(onBack: () -> Unit) {
    val isRu = Locale.getDefault().language == "ru"
    var viewModeName by rememberSaveable { mutableStateOf(ElementsView.TABLE.name) }
    val viewMode = ElementsView.valueOf(viewModeName)
    var query by rememberSaveable { mutableStateOf("") }
    var selectedFamilyName by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedFamily = selectedFamilyName?.let { runCatching { ElementFamily.valueOf(it) }.getOrNull() }
    var selectedNumber by rememberSaveable { mutableIntStateOf(1) } // Hydrogen
    val selected = PERIODIC_ELEMENTS.firstOrNull { it.number == selectedNumber } ?: PERIODIC_ELEMENTS[0]

    val q = query.trim().lowercase()
    fun matches(el: ElementInfo): Boolean {
        val latin = ELEMENT_DETAILS[el.number]?.latinName?.lowercase().orEmpty()
        return (selectedFamily == null || el.family == selectedFamily) &&
            (q.isEmpty() ||
                el.symbol.lowercase().contains(q) ||
                el.nameEn.lowercase().contains(q) ||
                el.nameRu.lowercase().contains(q) ||
                latin.contains(q) ||
                el.number.toString() == q)
    }

    val filteredList = remember(q, selectedFamily) { PERIODIC_ELEMENTS.filter(::matches) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = { HexaTopBar("${stringResource(R.string.tool_elements)} (${PERIODIC_ELEMENTS.size}/118)", onBack = onBack) },
    ) { padding ->
        if (viewMode == ElementsView.TABLE) {
            LazyColumn(
                modifier = Modifier.padding(padding).fillMaxSize(),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item {
                    ElementDetailCard(selected, isRu)
                }
                item {
                    ElementsControls(
                        viewMode = viewMode,
                        onViewChange = { viewModeName = it.name },
                        query = query,
                        onQueryChange = { query = it },
                        selectedFamily = selectedFamily,
                        onFamilyChange = { selectedFamilyName = it?.name },
                    )
                }
                item {
                    PeriodicTableGrid(
                        selected = selected,
                        isRu = isRu,
                        matches = ::matches,
                        onSelect = { selectedNumber = it.number },
                    )
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(80.dp),
                modifier = Modifier.padding(padding).fillMaxSize(),
                contentPadding = PaddingValues(14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) { ElementDetailCard(selected, isRu) }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    ElementsControls(
                        viewMode = viewMode,
                        onViewChange = { viewModeName = it.name },
                        query = query,
                        onQueryChange = { query = it },
                        selectedFamily = selectedFamily,
                        onFamilyChange = { selectedFamilyName = it?.name },
                    )
                }
                items(filteredList, key = { it.number }) { el ->
                    val isSel = el.number == selected.number
                    val tint = el.family.color
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(tint.copy(alpha = if (isSel) 0.34f else 0.16f))
                            .border(if (isSel) 2.dp else 0.5.dp, if (isSel) tint else tint.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                            .clickable { selectedNumber = el.number }
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(el.number.toString(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(el.symbol, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = tint)
                        Text(if (isRu) el.nameRu else el.nameEn, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
private fun ElementsControls(
    viewMode: ElementsView,
    onViewChange: (ElementsView) -> Unit,
    query: String,
    onQueryChange: (String) -> Unit,
    selectedFamily: ElementFamily?,
    onFamilyChange: (ElementFamily?) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = viewMode == ElementsView.TABLE,
                onClick = { onViewChange(ElementsView.TABLE) },
                shape = SegmentedButtonDefaults.itemShape(0, 2),
            ) { Text(stringResource(R.string.el_view_table)) }
            SegmentedButton(
                selected = viewMode == ElementsView.LIST,
                onClick = { onViewChange(ElementsView.LIST) },
                shape = SegmentedButtonDefaults.itemShape(1, 2),
            ) { Text(stringResource(R.string.el_view_list)) }
        }
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = { Text(stringResource(R.string.el_search)) },
            leadingIcon = { Icon(Icons.Rounded.Search, null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Rounded.Close, stringResource(R.string.action_clear))
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            FilterChip(
                selected = selectedFamily == null,
                onClick = { onFamilyChange(null) },
                label = { Text(stringResource(R.string.history_all)) },
            )
            ElementFamily.entries.forEach { fam ->
                FilterChip(
                    selected = selectedFamily == fam,
                    onClick = { onFamilyChange(if (selectedFamily == fam) null else fam) },
                    label = { Text(stringResource(fam.labelRes)) },
                )
            }
        }
    }
}

@Composable
private fun PeriodicTableGrid(
    selected: ElementInfo,
    isRu: Boolean,
    matches: (ElementInfo) -> Boolean,
    onSelect: (ElementInfo) -> Unit,
) {
    val byPos = remember {
        PERIODIC_ELEMENTS
            .filter { it.number !in 57..71 && it.number !in 89..103 }
            .associateBy { it.period to it.group }
    }
    val lanthanides = remember { PERIODIC_ELEMENTS.filter { it.number in 57..71 } }
    val actinides = remember { PERIODIC_ELEMENTS.filter { it.number in 89..103 } }
    val cellW = 48.dp
    val cellH = 54.dp
    val gap = 3.dp

    ToolCard {
        Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
            Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    for (g in 1..18) {
                        Box(Modifier.width(cellW), contentAlignment = Alignment.Center) {
                            Text(g.toString(), fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                for (p in 1..7) {
                    Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                        for (g in 1..18) {
                            when {
                                p == 6 && g == 3 -> RangePlaceholder("57–71", ElementFamily.LANTHANIDE.color, cellW, cellH)
                                p == 7 && g == 3 -> RangePlaceholder("89–103", ElementFamily.ACTINIDE.color, cellW, cellH)
                                else -> {
                                    val el = byPos[p to g]
                                    if (el != null) {
                                        TableCell(el, el.number == selected.number, matches(el), isRu, cellW, cellH) { onSelect(el) }
                                    } else {
                                        Spacer(Modifier.width(cellW).height(cellH))
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    Spacer(Modifier.width(cellW * 2 + gap))
                    lanthanides.forEach { el ->
                        TableCell(el, el.number == selected.number, matches(el), isRu, cellW, cellH) { onSelect(el) }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    Spacer(Modifier.width(cellW * 2 + gap))
                    actinides.forEach { el ->
                        TableCell(el, el.number == selected.number, matches(el), isRu, cellW, cellH) { onSelect(el) }
                    }
                }
            }
        }
    }
}

@Composable
private fun RangePlaceholder(label: String, tint: Color, width: androidx.compose.ui.unit.Dp, height: androidx.compose.ui.unit.Dp) {
    Box(
        modifier = Modifier
            .width(width)
            .height(height)
            .clip(RoundedCornerShape(8.dp))
            .background(tint.copy(alpha = 0.14f))
            .border(0.75.dp, tint.copy(alpha = 0.45f), RoundedCornerShape(8.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = tint)
    }
}

@Composable
private fun TableCell(
    el: ElementInfo,
    isSel: Boolean,
    highlighted: Boolean,
    isRu: Boolean,
    width: androidx.compose.ui.unit.Dp,
    height: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit,
) {
    val tint = el.family.color
    Column(
        modifier = Modifier
            .width(width)
            .height(height)
            .alpha(if (highlighted) 1f else 0.24f)
            .clip(RoundedCornerShape(8.dp))
            .background(tint.copy(alpha = if (isSel) 0.40f else 0.17f))
            .border(if (isSel) 2.dp else 0.6.dp, if (isSel) tint else tint.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(el.number.toString(), fontSize = 8.sp, lineHeight = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(el.symbol, fontSize = 14.sp, lineHeight = 15.sp, fontWeight = FontWeight.Bold, color = tint)
        Text(
            text = if (isRu) el.nameRu else el.nameEn,
            fontSize = 7.sp,
            lineHeight = 8.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ElementDetailCard(el: ElementInfo, isRu: Boolean) {
    val name = if (isRu) el.nameRu else el.nameEn
    val phase = if (isRu) el.phaseRu else el.phaseEn
    val details = remember(el.number) { ELEMENT_DETAILS[el.number] }
    val configStr = remember(el.number) { formatElectronConfig(el.number) }
    val valenceSubshells = remember(el.number) { valenceSubshellsForDiagram(el.number) }
    val roundedMass = el.mass.roundToInt()
    val neutrons = (roundedMass - el.number).coerceAtLeast(0)
    val blockChar = elementBlock(el)
    val familyName = stringResource(el.family.labelRes)
    val isGas = el.phaseEn == "Gas"
    val densUnit = stringResource(if (isGas) R.string.el_unit_gl else R.string.el_unit_gcm3)
    val massText = if (isRu) el.mass.toString().replace('.', ',') else el.mass.toString()

    ToolCard(title = "${el.number} · ${el.symbol} — $name") {
        // Bohr atom + quick summary metrics
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            BohrAtomView(
                shells = el.shells,
                accentColor = el.family.color,
                symbol = el.symbol,
                modifier = Modifier.weight(1f).height(152.dp),
                key = el.number,
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                MetricTile(stringResource(R.string.el_mass), "$massText u", Modifier.fillMaxWidth())
                MetricTile(stringResource(R.string.el_phase), phase, Modifier.fillMaxWidth())
                MetricTile(stringResource(R.string.el_group_period), "${el.group} / ${el.period}", Modifier.fillMaxWidth())
            }
        }

        if (details != null) {
            // 1. Passport section
            SectionHeader(stringResource(R.string.el_sec_passport), el.family.color)
            PassportRow(stringResource(R.string.el_atomic_number), "${el.number} (${el.number} p⁺, ${el.number} e⁻)")
            PassportRow(stringResource(R.string.el_latin_name), details.latinName)
            PassportRow(
                stringResource(R.string.el_mass),
                "$massText (${stringResource(R.string.el_rounded_fmt, roundedMass)})",
            )
            PassportRow(
                stringResource(R.string.el_position),
                "${stringResource(R.string.el_period_fmt, el.period)}, ${romanGroupLabel(el, isRu)}",
            )
            PassportRow(
                stringResource(R.string.el_family_block),
                "$familyName (${stringResource(R.string.el_block_fmt, blockChar.toString())})",
            )

            // 2. Atomic Structure section
            SectionHeader(stringResource(R.string.el_sec_atom), el.family.color)
            PassportRow(stringResource(R.string.el_nucleus), stringResource(R.string.el_nucleus_fmt, el.number, neutrons))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.el_config),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = configStr,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
            PassportRow(stringResource(R.string.el_shells), "${el.shells.joinToString(" · ")} e⁻")
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.el_orbitals),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    valenceSubshells.forEach { sub ->
                        OrbitalBoxGroup(sub, el.family.color)
                    }
                }
            }
            PassportRow(stringResource(R.string.el_valence), details.valence)
            PassportRow(stringResource(R.string.el_oxidation), details.oxidationStates)
            PassportRow(
                stringResource(R.string.el_electroneg),
                details.electronegativity?.let { v ->
                    val s = String.format(Locale.US, "%.2f", v)
                    if (isRu) s.replace('.', ',') else s
                } ?: "—",
            )

            // 3. Physical Properties section
            SectionHeader(stringResource(R.string.el_sec_physical), el.family.color)
            PassportRow(stringResource(R.string.el_phase), phase)
            PassportRow(stringResource(R.string.el_appearance), if (isRu) details.appearanceRu else details.appearanceEn)
            PassportRow(
                stringResource(R.string.el_density),
                details.densityValue?.let { valStr ->
                    val locVal = if (isRu) valStr.replace('.', ',') else valStr
                    "$locVal $densUnit"
                } ?: "—",
            )
            PassportRow(
                stringResource(R.string.el_melting),
                details.meltingC?.let { "${if (isRu) it.replace('.', ',') else it} °C" } ?: "—",
            )
            PassportRow(
                stringResource(R.string.el_boiling),
                details.boilingC?.let { "${if (isRu) it.replace('.', ',') else it} °C" } ?: "—",
            )
        }
    }
}

@Composable
private fun SectionHeader(title: String, accent: Color) {
    Column(modifier = Modifier.fillMaxWidth().padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        HorizontalDivider(color = accent.copy(alpha = 0.25f))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = accent,
        )
    }
}

@Composable
private fun PassportRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.46f).padding(end = 8.dp),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(0.54f),
        )
    }
}

@Composable
private fun OrbitalBoxGroup(subshell: Subshell, accent: Color) {
    val boxes = remember(subshell) { hundBoxes(subshell) }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(
            text = subshell.label,
            style = MaterialTheme.typography.labelMedium,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(end = 2.dp),
        )
        boxes.forEach { count ->
            Box(
                modifier = Modifier
                    .size(width = 22.dp, height = 22.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (count > 0) accent.copy(alpha = 0.14f) else Color.Transparent)
                    .border(1.dp, accent.copy(alpha = 0.72f), RoundedCornerShape(4.dp)),
                contentAlignment = Alignment.Center,
            ) {
                val arrows = when (count) {
                    2 -> "↑↓"
                    1 -> "↑"
                    else -> ""
                }
                Text(
                    text = arrows,
                    fontSize = 11.sp,
                    lineHeight = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                )
            }
        }
    }
}

@Composable
private fun BohrAtomView(
    shells: List<Int>,
    accentColor: Color,
    symbol: String,
    modifier: Modifier = Modifier,
    key: Any?,
) {
    val timeSec by rememberFrameClock()
    val reveal by rememberGrowthProgress(key, 0.45)
    val ringColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
    val electronColor = MaterialTheme.colorScheme.tertiary

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val maxR = minOf(size.width, size.height) * 0.46f
            val nucleusBasePx = 19.dp.toPx()
            val nucleusR = (nucleusBasePx * (0.65f + 0.35f * reveal)).coerceAtMost(maxR * 0.45f)
            val count = shells.size.coerceAtLeast(1)
            val innerGap = 8.dp.toPx()
            val strokePx = 1.dp.toPx()
            val electronR = 3.dp.toPx()

            drawCircle(accentColor.copy(alpha = 0.25f), nucleusR + 5.dp.toPx(), Offset(cx, cy))
            drawCircle(accentColor, nucleusR, Offset(cx, cy))

            shells.forEachIndexed { idx, electrons ->
                val r = (nucleusR + innerGap + (maxR - nucleusR - innerGap) * ((idx + 1).toFloat() / count)) * reveal
                drawCircle(ringColor, r, Offset(cx, cy), style = Stroke(width = strokePx))
                val angularSpeed = (1.15 - idx * 0.13).coerceAtLeast(0.3) * if (idx % 2 == 0) 1.0 else -1.0
                for (e in 0 until electrons) {
                    val theta = (2.0 * PI * e / electrons) + timeSec * angularSpeed
                    val ex = cx + r * cos(theta).toFloat()
                    val ey = cy + r * sin(theta).toFloat()
                    drawCircle(electronColor, radius = electronR, center = Offset(ex, ey))
                }
            }
        }
        Text(
            text = symbol,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = Color.White,
        )
    }
}
