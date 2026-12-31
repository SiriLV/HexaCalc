@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.hexacalc.app.ui.tools.dates

import android.app.DatePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material3.Icon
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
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
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.util.Locale

private enum class DateTab { DIFF, OFFSET, AGE }

@Composable
fun DateCalculatorScreen(onBack: () -> Unit) {
    var tab by remember { mutableStateOf(DateTab.DIFF) }
    val formatter = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = { HexaTopBar(stringResource(R.string.tool_dates), onBack = onBack) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = tab == DateTab.DIFF,
                        onClick = { tab = DateTab.DIFF },
                        shape = SegmentedButtonDefaults.itemShape(0, 3),
                    ) { Text(stringResource(R.string.date_tab_diff)) }
                    SegmentedButton(
                        selected = tab == DateTab.OFFSET,
                        onClick = { tab = DateTab.OFFSET },
                        shape = SegmentedButtonDefaults.itemShape(1, 3),
                    ) { Text(stringResource(R.string.date_tab_offset)) }
                    SegmentedButton(
                        selected = tab == DateTab.AGE,
                        onClick = { tab = DateTab.AGE },
                        shape = SegmentedButtonDefaults.itemShape(2, 3),
                    ) { Text(stringResource(R.string.date_tab_age)) }
                }
            }
            item {
                when (tab) {
                    DateTab.DIFF -> DiffTab(formatter)
                    DateTab.OFFSET -> OffsetTab(formatter)
                    DateTab.AGE -> AgeTab(formatter)
                }
            }
        }
    }
}

@Composable
private fun DiffTab(formatter: DateTimeFormatter) {
    var start by remember { mutableStateOf(LocalDate.now()) }
    var end by remember { mutableStateOf(LocalDate.now().plusDays(45)) }
    val diff = remember(start, end) { DateMath.difference(start, end) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        HeroResultCard(
            label = stringResource(R.string.date_total_days),
            value = "${diff.totalDays}",
            subtitle = stringResource(R.string.date_ymd, diff.years, diff.months, diff.days),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricTile(stringResource(R.string.date_weeks), "${diff.totalWeeks}w ${diff.remainingDaysAfterWeeks}d", Modifier.weight(1f))
            MetricTile(stringResource(R.string.date_weekdays), "${diff.weekdays}", Modifier.weight(1f))
        }
        ToolCard {
            DatePickerRow(stringResource(R.string.date_start), start, formatter) { start = it }
            DatePickerRow(stringResource(R.string.date_end), end, formatter) { end = it }
        }
    }
}

@Composable
private fun OffsetTab(formatter: DateTimeFormatter) {
    var base by remember { mutableStateOf(LocalDate.now()) }
    var subtract by remember { mutableStateOf(false) }
    var years by remember { mutableStateOf("0") }
    var months by remember { mutableStateOf("1") }
    var weeks by remember { mutableStateOf("0") }
    var days by remember { mutableStateOf("14") }

    val target = remember(base, subtract, years, months, weeks, days) {
        DateMath.shiftDate(
            base = base,
            years = MathEngine.parseUserNumber(years)?.toInt() ?: 0,
            months = MathEngine.parseUserNumber(months)?.toInt() ?: 0,
            weeks = MathEngine.parseUserNumber(weeks)?.toInt() ?: 0,
            days = MathEngine.parseUserNumber(days)?.toInt() ?: 0,
            subtract = subtract,
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        HeroResultCard(
            label = stringResource(R.string.date_result),
            value = target.format(formatter),
            subtitle = target.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault())
                .replaceFirstChar { it.titlecase(Locale.getDefault()) },
        )
        ToolCard {
            DatePickerRow(stringResource(R.string.date_start), base, formatter) { base = it }
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = !subtract,
                    onClick = { subtract = false },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                ) { Text(stringResource(R.string.date_add)) }
                SegmentedButton(
                    selected = subtract,
                    onClick = { subtract = true },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                ) { Text(stringResource(R.string.date_subtract)) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumberInputField(years, { years = it }, stringResource(R.string.fin_years), Modifier.weight(1f))
                NumberInputField(months, { months = it }, stringResource(R.string.fin_months), Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumberInputField(weeks, { weeks = it }, stringResource(R.string.date_weeks), Modifier.weight(1f))
                NumberInputField(days, { days = it }, stringResource(R.string.date_days), Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun AgeTab(formatter: DateTimeFormatter) {
    var birth by remember { mutableStateOf(LocalDate.of(2000, 1, 1)) }
    val today = remember { LocalDate.now() }
    val age = remember(birth, today) { DateMath.ageSummary(birth, today) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        HeroResultCard(
            label = stringResource(R.string.date_age_label),
            value = age?.let { stringResource(R.string.date_ymd, it.years, it.months, it.days) } ?: "—",
            subtitle = age?.let { stringResource(R.string.date_total_lived, it.totalDays) },
        )
        if (age != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricTile(stringResource(R.string.date_next_birthday), "${age.daysUntilNextBirthday} d", Modifier.weight(1f))
                MetricTile(
                    stringResource(R.string.date_weekday),
                    age.nextBirthdayDayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault())
                        .replaceFirstChar { it.titlecase(Locale.getDefault()) },
                    Modifier.weight(1f),
                )
            }
        }
        ToolCard {
            DatePickerRow(stringResource(R.string.date_birth), birth, formatter) { birth = it }
        }
    }
}

@Composable
private fun DatePickerRow(
    label: String,
    date: LocalDate,
    formatter: DateTimeFormatter,
    onSelect: (LocalDate) -> Unit,
) {
    val context = LocalContext.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable {
                DatePickerDialog(
                    context,
                    { _, y, m, d -> onSelect(LocalDate.of(y, m + 1, d)) },
                    date.year,
                    date.monthValue - 1,
                    date.dayOfMonth,
                ).show()
            }
            .padding(horizontal = 14.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(date.format(formatter), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        }
        Icon(Icons.Rounded.CalendarToday, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
    }
}
