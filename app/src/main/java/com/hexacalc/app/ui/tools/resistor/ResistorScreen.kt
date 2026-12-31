@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.hexacalc.app.ui.tools.resistor

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hexacalc.app.R
import com.hexacalc.app.math.MathEngine
import com.hexacalc.app.ui.common.HeroResultCard
import com.hexacalc.app.ui.common.HexaTopBar
import com.hexacalc.app.ui.common.MetricTile
import com.hexacalc.app.ui.common.NumberInputField
import com.hexacalc.app.ui.common.ToolCard
import java.util.Locale

@Composable
fun ResistorScreen(onBack: () -> Unit) {
    val isRu = Locale.getDefault().language == "ru"
    var bandCount by remember { mutableIntStateOf(4) }
    var b1 by remember { mutableStateOf(ResistorBandColor.BROWN) }
    var b2 by remember { mutableStateOf(ResistorBandColor.BLACK) }
    var b3 by remember { mutableStateOf(ResistorBandColor.BLACK) }
    var mul by remember { mutableStateOf(ResistorBandColor.RED) }
    var tol by remember { mutableStateOf(ResistorBandColor.GOLD) }
    var tc by remember { mutableStateOf(ResistorBandColor.BROWN) }
    var revText by remember { mutableStateOf("1000") }

    val decoded = remember(bandCount, b1, b2, b3, mul, tol, tc) {
        ResistorMath.decode(bandCount, b1, b2, b3, mul, tol, tc)
    }

    val bandsToDraw = remember(bandCount, b1, b2, b3, mul, tol, tc) {
        when (bandCount) {
            4 -> listOf(b1, b2, mul, tol)
            5 -> listOf(b1, b2, b3, mul, tol)
            else -> listOf(b1, b2, b3, mul, tol, tc)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = { HexaTopBar(stringResource(R.string.tool_resistor), onBack = onBack) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    listOf(4, 5, 6).forEachIndexed { idx, cnt ->
                        SegmentedButton(
                            selected = bandCount == cnt,
                            onClick = { bandCount = cnt },
                            shape = SegmentedButtonDefaults.itemShape(idx, 3),
                        ) { Text(stringResource(R.string.res_bands_n, cnt)) }
                    }
                }
            }

            item {
                HeroResultCard(
                    label = stringResource(R.string.res_value),
                    value = decoded?.let { "${ResistorMath.formatOhms(it.ohms)} ±${it.tolerancePct}%" } ?: "—",
                    subtitle = decoded?.tempCoeffPpm?.let { "$it ppm/°C" },
                )
            }

            if (decoded != null) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MetricTile(stringResource(R.string.res_min), ResistorMath.formatOhms(decoded.minOhms), Modifier.weight(1f))
                        MetricTile(stringResource(R.string.res_max), ResistorMath.formatOhms(decoded.maxOhms), Modifier.weight(1f))
                    }
                }
            }

            item {
                ToolCard {
                    ResistorBodyCanvas(bands = bandsToDraw, isPrecision = bandCount >= 5)
                }
            }

            item {
                ToolCard(title = stringResource(R.string.res_reverse)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        NumberInputField(
                            value = revText,
                            onValueChange = { revText = it },
                            label = stringResource(R.string.res_ohms_input),
                            modifier = Modifier.weight(1f),
                            suffix = "Ω",
                        )
                        Button(
                            onClick = {
                                val v = MathEngine.parseUserNumber(revText) ?: return@Button
                                val enc = ResistorMath.encode(v, bandCount) ?: return@Button
                                b1 = enc[0]; b2 = enc[1]; b3 = enc[2]; mul = enc[3]
                            },
                        ) {
                            Text(stringResource(R.string.res_apply))
                        }
                    }
                }
            }

            item {
                BandPickerRow(stringResource(R.string.res_band_1), ResistorMath.firstDigitColors, b1, isRu) { b1 = it }
            }
            item {
                BandPickerRow(stringResource(R.string.res_band_2), ResistorMath.digitColors, b2, isRu) { b2 = it }
            }
            if (bandCount >= 5) {
                item {
                    BandPickerRow(stringResource(R.string.res_band_3), ResistorMath.digitColors, b3, isRu) { b3 = it }
                }
            }
            item {
                BandPickerRow(stringResource(R.string.res_band_mul), ResistorMath.multiplierColors, mul, isRu) { mul = it }
            }
            item {
                BandPickerRow(stringResource(R.string.res_band_tol), ResistorMath.toleranceColors, tol, isRu) { tol = it }
            }
            if (bandCount == 6) {
                item {
                    BandPickerRow(stringResource(R.string.res_band_tc), ResistorMath.tempColors, tc, isRu) { tc = it }
                }
            }
        }
    }
}

@Composable
private fun ResistorBodyCanvas(bands: List<ResistorBandColor>, isPrecision: Boolean) {
    Canvas(modifier = Modifier.fillMaxWidth().height(110.dp)) {
        val w = size.width
        val h = size.height
        val cy = h / 2f
        val bodyW = w * 0.64f
        val bodyH = 44.dp.toPx()
        val bodyLeft = (w - bodyW) / 2f
        val bodyTop = cy - bodyH / 2f

        // Metallic leads
        drawLine(
            brush = Brush.verticalGradient(listOf(Color(0xFFBDBDBD), Color(0xFFEEEEEE), Color(0xFF757575)), cy - 6f, cy + 6f),
            start = Offset(10f, cy),
            end = Offset(w - 10f, cy),
            strokeWidth = 8.dp.toPx(),
        )

        val bodyBrush = if (isPrecision) {
            Brush.verticalGradient(listOf(Color(0xFF64B5F6), Color(0xFF1E88E5), Color(0xFF0D47A1)), bodyTop, bodyTop + bodyH)
        } else {
            Brush.verticalGradient(listOf(Color(0xFFF3DDB3), Color(0xFFE0BA7A), Color(0xFFA67C42)), bodyTop, bodyTop + bodyH)
        }
        drawRoundRect(bodyBrush, Offset(bodyLeft, bodyTop), Size(bodyW, bodyH), CornerRadius(bodyH * 0.45f, bodyH * 0.45f))

        // Colored axial bands with realistic visual gap before tolerance/TCR group
        val bandW = (bodyW * 0.068f).coerceAtLeast(10f)
        val n = bands.size
        val startX = bodyLeft + bodyW * 0.12f
        val endX = bodyLeft + bodyW * 0.88f - bandW
        val step = if (n > 1) (endX - startX) / (n - 1) else 0f
        bands.forEachIndexed { i, b ->
            val bx = startX + i * step
            val adjX = when {
                n == 4 && i == 3 -> bx + 6f
                n == 5 && i == 4 -> bx + 6f
                n == 6 && i >= 4 -> bx + 6f
                else -> bx
            }
            drawRect(b.color, Offset(adjX, bodyTop + 1f), Size(bandW, bodyH - 2f))
            // Glossy highlight strip
            drawRect(Color.White.copy(alpha = 0.24f), Offset(adjX, bodyTop + bodyH * 0.14f), Size(bandW, bodyH * 0.14f))
        }
    }
}

@Composable
private fun BandPickerRow(
    title: String,
    options: List<ResistorBandColor>,
    selected: ResistorBandColor,
    isRu: Boolean,
    onSelect: (ResistorBandColor) -> Unit,
) {
    ToolCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            Text(if (isRu) selected.nameRu else selected.nameEn, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        }
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            options.forEach { c ->
                val isSel = c == selected
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(c.color)
                        .border(
                            width = if (isSel) 3.dp else 1.dp,
                            color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            shape = CircleShape,
                        )
                        .clickable { onSelect(c) },
                )
            }
        }
    }
}
