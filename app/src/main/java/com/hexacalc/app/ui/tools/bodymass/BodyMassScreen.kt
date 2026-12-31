package com.hexacalc.app.ui.tools.bodymass

import androidx.compose.foundation.Canvas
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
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
import com.hexacalc.app.ui.common.rememberGrowthProgress

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun BodyMassScreen(settings: AppSettings, onBack: () -> Unit) {
    var weightText by remember { mutableStateOf("70") }
    var heightText by remember { mutableStateOf("175") }
    var ageText by remember { mutableStateOf("28") }
    var sex by remember { mutableStateOf(Sex.MALE) }
    var activity by remember { mutableStateOf(ActivityLevel.MODERATE) }

    val weight = MathEngine.parseUserNumber(weightText) ?: 0.0
    val height = MathEngine.parseUserNumber(heightText) ?: 0.0
    val age = MathEngine.parseUserNumber(ageText)?.toInt() ?: 0
    val summary = remember(weight, height, age, sex, activity) {
        BodyMassMath.calculate(weight, height, age, sex, activity)
    }

    val fmt1 = { v: Double -> MathEngine.formatDouble(v, 1, settings.decimalSeparator, settings.grouping) }
    val fmt0 = { v: Double -> MathEngine.formatDouble(v, 0, settings.decimalSeparator, settings.grouping) }

    val categoryRes = summary?.category?.let {
        when (it) {
            BmiCategory.UNDERWEIGHT -> R.string.bmi_underweight
            BmiCategory.NORMAL -> R.string.bmi_normal
            BmiCategory.OVERWEIGHT -> R.string.bmi_overweight
            BmiCategory.OBESE_1 -> R.string.bmi_obese_1
            BmiCategory.OBESE_2 -> R.string.bmi_obese_2
            BmiCategory.OBESE_3 -> R.string.bmi_obese_3
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = { HexaTopBar(stringResource(R.string.tool_bodymass), onBack = onBack) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                HeroResultCard(
                    label = stringResource(R.string.bmi_index),
                    value = summary?.let { fmt1(it.bmi) } ?: "—",
                    subtitle = categoryRes?.let { stringResource(it) },
                )
            }

            if (summary != null) {
                item { BmiGaugeCard(summary.bmi) }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MetricTile(
                            label = stringResource(R.string.bmi_healthy_range),
                            value = "${fmt1(summary.healthyMinKg)}–${fmt1(summary.healthyMaxKg)} kg",
                            modifier = Modifier.weight(1f),
                        )
                        MetricTile(
                            label = stringResource(R.string.bmi_bmr),
                            value = "${fmt0(summary.bmr)} kcal",
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MetricTile(stringResource(R.string.bmi_loss), "${fmt0((summary.tdee - 450).coerceAtLeast(0.0))} kcal", Modifier.weight(1f))
                        MetricTile(stringResource(R.string.bmi_maintain), "${fmt0(summary.tdee)} kcal", Modifier.weight(1f))
                        MetricTile(stringResource(R.string.bmi_gain), "${fmt0(summary.tdee + 350)} kcal", Modifier.weight(1f))
                    }
                }
            }

            item {
                ToolCard {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = sex == Sex.MALE,
                            onClick = { sex = Sex.MALE },
                            shape = SegmentedButtonDefaults.itemShape(0, 2),
                        ) { Text(stringResource(R.string.bmi_male)) }
                        SegmentedButton(
                            selected = sex == Sex.FEMALE,
                            onClick = { sex = Sex.FEMALE },
                            shape = SegmentedButtonDefaults.itemShape(1, 2),
                        ) { Text(stringResource(R.string.bmi_female)) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NumberInputField(weightText, { weightText = it }, stringResource(R.string.bmi_weight), Modifier.weight(1f), suffix = "kg")
                        NumberInputField(heightText, { heightText = it }, stringResource(R.string.bmi_height), Modifier.weight(1f), suffix = "cm")
                    }
                    NumberInputField(ageText, { ageText = it }, stringResource(R.string.bmi_age))
                    Text(stringResource(R.string.bmi_activity), style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            ActivityLevel.SEDENTARY to R.string.bmi_act_sedentary,
                            ActivityLevel.LIGHT to R.string.bmi_act_light,
                            ActivityLevel.MODERATE to R.string.bmi_act_moderate,
                            ActivityLevel.ACTIVE to R.string.bmi_act_active,
                            ActivityLevel.EXTRA to R.string.bmi_act_extra,
                        ).forEach { (lvl, resId) ->
                            FilterChip(
                                selected = activity == lvl,
                                onClick = { activity = lvl },
                                label = { Text(stringResource(resId)) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BmiGaugeCard(bmi: Double) {
    val minBmi = 14.0
    val maxBmi = 42.0
    val targetFrac = ((bmi - minBmi) / (maxBmi - minBmi)).toFloat().coerceIn(0f, 1f)
    val progress by rememberGrowthProgress(bmi.toInt(), 0.55)
    val markerColor = MaterialTheme.colorScheme.onSurface

    val segments = listOf(
        18.5 to Color(0xFF42A5F5),
        25.0 to Color(0xFF26A69A),
        30.0 to Color(0xFFFFCA28),
        35.0 to Color(0xFFFF8A33),
        42.0 to Color(0xFFEF5350),
    )

    ToolCard(title = stringResource(R.string.bmi_scale)) {
        Canvas(modifier = Modifier.fillMaxWidth().height(34.dp)) {
            val barH = 18f
            val y = (size.height - barH) / 2f
            var prev = minBmi
            segments.forEach { (end, color) ->
                val x0 = ((prev - minBmi) / (maxBmi - minBmi) * size.width).toFloat()
                val x1 = ((end - minBmi) / (maxBmi - minBmi) * size.width).toFloat()
                drawRoundRect(
                    color = color,
                    topLeft = Offset(x0 + 1f, y),
                    size = Size((x1 - x0 - 2f).coerceAtLeast(1f), barH),
                    cornerRadius = CornerRadius(6f, 6f),
                )
                prev = end
            }
            val markerX = size.width * (targetFrac * progress)
            drawCircle(markerColor, radius = 11f, center = Offset(markerX, size.height / 2f))
        }
    }
}
