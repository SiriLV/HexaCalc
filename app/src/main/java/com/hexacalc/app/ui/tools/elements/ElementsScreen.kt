package com.hexacalc.app.ui.tools.elements

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hexacalc.app.R
import com.hexacalc.app.ui.common.HexaTopBar
import com.hexacalc.app.ui.common.MetricTile
import com.hexacalc.app.ui.common.ToolCard
import com.hexacalc.app.ui.common.rememberFrameClock
import com.hexacalc.app.ui.common.rememberGrowthProgress
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ElementsScreen(onBack: () -> Unit) {
    val isRu = Locale.getDefault().language == "ru"
    var query by remember { mutableStateOf("") }
    var selectedFamily by remember { mutableStateOf<ElementFamily?>(null) }
    var selected by remember { mutableStateOf(PERIODIC_ELEMENTS[5]) } // Carbon by default

    val filtered = remember(query, selectedFamily) {
        val q = query.trim().lowercase()
        PERIODIC_ELEMENTS.filter { el ->
            (selectedFamily == null || el.family == selectedFamily) &&
                (q.isEmpty() ||
                    el.symbol.lowercase().contains(q) ||
                    el.nameEn.lowercase().contains(q) ||
                    el.nameRu.lowercase().contains(q) ||
                    el.number.toString() == q)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = { HexaTopBar(stringResource(R.string.tool_elements), onBack = onBack) },
    ) { padding ->
        LazyVerticalGrid(
            columns = GridCells.Adaptive(76.dp),
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                ElementDetailCard(selected, isRu)
            }
            item(span = { GridItemSpan(maxLineSpan) }) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(stringResource(R.string.el_search)) },
                    leadingIcon = { Icon(Icons.Rounded.Search, null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Rounded.Close, stringResource(R.string.action_clear))
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                )
            }
            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FilterChip(
                        selected = selectedFamily == null,
                        onClick = { selectedFamily = null },
                        label = { Text(stringResource(R.string.history_all)) },
                    )
                    ElementFamily.entries.forEach { fam ->
                        FilterChip(
                            selected = selectedFamily == fam,
                            onClick = { selectedFamily = if (selectedFamily == fam) null else fam },
                            label = { Text(stringResource(fam.labelRes)) },
                        )
                    }
                }
            }
            items(filtered, key = { it.number }) { el ->
                val isSel = el.number == selected.number
                val tint = el.family.color
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(tint.copy(alpha = if (isSel) 0.34f else 0.16f))
                        .border(
                            width = if (isSel) 2.dp else 0.5.dp,
                            color = if (isSel) tint else tint.copy(alpha = 0.4f),
                            shape = RoundedCornerShape(14.dp),
                        )
                        .clickable { selected = el }
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(el.number.toString(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(el.symbol, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = tint)
                    Text(
                        text = if (isRu) el.nameRu else el.nameEn,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun ElementDetailCard(el: ElementInfo, isRu: Boolean) {
    val name = if (isRu) el.nameRu else el.nameEn
    val phase = if (isRu) el.phaseRu else el.phaseEn

    ToolCard(title = "${el.number} · ${el.symbol} — $name") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            BohrAtomView(
                shells = el.shells,
                accentColor = el.family.color,
                symbol = el.symbol,
                modifier = Modifier.weight(1f).height(160.dp),
                key = el.number,
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                MetricTile(stringResource(R.string.el_mass), "${el.mass} u", Modifier.fillMaxWidth())
                MetricTile(stringResource(R.string.el_phase), phase, Modifier.fillMaxWidth())
                MetricTile(stringResource(R.string.el_group_period), "${el.group} / ${el.period}", Modifier.fillMaxWidth())
            }
        }
        Text(
            text = "${stringResource(R.string.el_shells)}: ${el.shells.joinToString(" · ")}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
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
