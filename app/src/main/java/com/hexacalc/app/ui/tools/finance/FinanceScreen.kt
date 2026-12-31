@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.hexacalc.app.ui.tools.finance

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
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

private enum class FinanceTab(val labelRes: Int) {
    LOAN(R.string.fin_tab_loan),
    EARLY(R.string.fin_tab_early),
    SAVINGS(R.string.fin_tab_savings),
    VAT(R.string.fin_tab_vat),
    DISCOUNT(R.string.fin_tab_discount),
    SIMPLE(R.string.fin_tab_simple),
    TVM(R.string.fin_tab_tvm),
}

@Composable
fun FinanceScreen(settings: AppSettings, onBack: () -> Unit) {
    var tab by remember { mutableStateOf(FinanceTab.LOAN) }
    val fmt = remember(settings) {
        { v: Double -> MathEngine.formatDouble(v, 2, settings.decimalSeparator, settings.grouping) }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = { HexaTopBar(title = stringResource(R.string.tool_finance), onBack = onBack) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FinanceTab.entries.forEach { item ->
                        FilterChip(
                            selected = item == tab,
                            onClick = { tab = item },
                            label = { Text(stringResource(item.labelRes)) },
                        )
                    }
                }
            }
            item {
                when (tab) {
                    FinanceTab.LOAN -> LoanSection(fmt)
                    FinanceTab.EARLY -> EarlyRepaymentSection(fmt)
                    FinanceTab.SAVINGS -> SavingsSection(fmt)
                    FinanceTab.VAT -> VatSection(fmt)
                    FinanceTab.DISCOUNT -> DiscountSection(fmt)
                    FinanceTab.SIMPLE -> SimpleInterestSection(fmt)
                    FinanceTab.TVM -> TvmSection(fmt)
                }
            }
        }
    }
}

@Composable
private fun LoanSection(fmt: (Double) -> String) {
    var amount by remember { mutableStateOf("1000000") }
    var rate by remember { mutableStateOf("16") }
    var term by remember { mutableStateOf("5") }
    var inYears by remember { mutableStateOf(true) }

    val p = MathEngine.parseUserNumber(amount) ?: 0.0
    val r = MathEngine.parseUserNumber(rate) ?: 0.0
    val t = MathEngine.parseUserNumber(term)?.toInt() ?: 0
    val months = if (inYears) t * 12 else t
    val summary = remember(p, r, months) { FinanceMath.calculateLoan(p, r, months) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        HeroResultCard(
            label = stringResource(R.string.fin_monthly_payment),
            value = summary?.let { fmt(it.monthlyPayment) } ?: "—",
            subtitle = summary?.let { "${stringResource(R.string.fin_total_interest)}: ${fmt(it.totalInterest)}" },
        )
        if (summary != null) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricTile(stringResource(R.string.fin_principal), fmt(p), Modifier.weight(1f))
                MetricTile(stringResource(R.string.fin_total_paid), fmt(summary.totalPayment), Modifier.weight(1f))
            }
            StackedBarChart(
                title = stringResource(R.string.fin_breakdown_chart),
                entries = summary.schedule,
                primaryLabel = stringResource(R.string.fin_principal),
                secondaryLabel = stringResource(R.string.fin_interest),
                animKey = "$p|$r|$months",
            )
        }
        ToolCard {
            NumberInputField(amount, { amount = it }, stringResource(R.string.fin_loan_amount))
            NumberInputField(rate, { rate = it }, stringResource(R.string.fin_annual_rate), suffix = "%")
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = inYears,
                    onClick = { inYears = true },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                ) { Text(stringResource(R.string.fin_years)) }
                SegmentedButton(
                    selected = !inYears,
                    onClick = { inYears = false },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                ) { Text(stringResource(R.string.fin_months)) }
            }
            NumberInputField(
                value = term,
                onValueChange = { term = it },
                label = stringResource(if (inYears) R.string.fin_years else R.string.fin_months),
            )
        }
    }
}

@Composable
private fun EarlyRepaymentSection(fmt: (Double) -> String) {
    var amount by remember { mutableStateOf("2000000") }
    var rate by remember { mutableStateOf("18") }
    var monthsStr by remember { mutableStateOf("120") }
    var extraMonthly by remember { mutableStateOf("10000") }
    var lumpSum by remember { mutableStateOf("0") }
    var lumpMonth by remember { mutableStateOf("12") }
    var strategy by remember { mutableStateOf(EarlyStrategy.REDUCE_TERM) }

    val summary = remember(amount, rate, monthsStr, extraMonthly, lumpSum, lumpMonth, strategy) {
        FinanceMath.calculateEarlyRepayment(
            principal = MathEngine.parseUserNumber(amount) ?: 0.0,
            annualRatePct = MathEngine.parseUserNumber(rate) ?: 0.0,
            months = MathEngine.parseUserNumber(monthsStr)?.toInt() ?: 0,
            extraMonthly = MathEngine.parseUserNumber(extraMonthly) ?: 0.0,
            lumpSum = MathEngine.parseUserNumber(lumpSum) ?: 0.0,
            lumpAtMonth = MathEngine.parseUserNumber(lumpMonth)?.toInt() ?: 0,
            strategy = strategy,
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        HeroResultCard(
            label = stringResource(R.string.fin_interest_saved),
            value = summary?.let { fmt(it.interestSaved) } ?: "—",
            subtitle = summary?.let {
                stringResource(R.string.fin_months_saved, it.monthsSaved, it.newMonths)
            },
        )
        if (summary != null) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricTile(stringResource(R.string.fin_base_payment), fmt(summary.basePayment), Modifier.weight(1f))
                MetricTile(stringResource(R.string.fin_new_payment), fmt(summary.finalPayment), Modifier.weight(1f))
            }
            StackedBarChart(
                title = stringResource(R.string.fin_total_interest),
                entries = listOf(
                    YearlyBalance(1, summary.newInterest, 0.0),
                    YearlyBalance(2, summary.baseInterest, 0.0),
                ),
                primaryLabel = stringResource(R.string.fin_new_vs_base),
                secondaryLabel = "",
                animKey = "$amount|$rate|$monthsStr|$extraMonthly|$lumpSum|$lumpMonth|$strategy",
            )
        }
        ToolCard {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = strategy == EarlyStrategy.REDUCE_TERM,
                    onClick = { strategy = EarlyStrategy.REDUCE_TERM },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                ) { Text(stringResource(R.string.fin_reduce_term)) }
                SegmentedButton(
                    selected = strategy == EarlyStrategy.REDUCE_PAYMENT,
                    onClick = { strategy = EarlyStrategy.REDUCE_PAYMENT },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                ) { Text(stringResource(R.string.fin_reduce_payment)) }
            }
            NumberInputField(amount, { amount = it }, stringResource(R.string.fin_loan_amount))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumberInputField(rate, { rate = it }, stringResource(R.string.fin_annual_rate), Modifier.weight(1f), suffix = "%")
                NumberInputField(monthsStr, { monthsStr = it }, stringResource(R.string.fin_months), Modifier.weight(1f))
            }
            NumberInputField(extraMonthly, { extraMonthly = it }, stringResource(R.string.fin_extra_monthly))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumberInputField(lumpSum, { lumpSum = it }, stringResource(R.string.fin_lump_sum), Modifier.weight(1f))
                NumberInputField(lumpMonth, { lumpMonth = it }, stringResource(R.string.fin_lump_month), Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun SavingsSection(fmt: (Double) -> String) {
    var initial by remember { mutableStateOf("100000") }
    var monthly by remember { mutableStateOf("10000") }
    var rate by remember { mutableStateOf("12") }
    var yearsStr by remember { mutableStateOf("5") }
    var comp by remember { mutableStateOf(Compounding.MONTHLY) }

    val summary = remember(initial, monthly, rate, yearsStr, comp) {
        FinanceMath.calculateSavings(
            initial = MathEngine.parseUserNumber(initial) ?: 0.0,
            monthlyContribution = MathEngine.parseUserNumber(monthly) ?: 0.0,
            annualRatePct = MathEngine.parseUserNumber(rate) ?: 0.0,
            years = MathEngine.parseUserNumber(yearsStr)?.toInt() ?: 0,
            compounding = comp,
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        HeroResultCard(
            label = stringResource(R.string.fin_final_balance),
            value = summary?.let { fmt(it.finalBalance) } ?: "—",
            subtitle = summary?.let { "${stringResource(R.string.fin_interest)}: ${fmt(it.totalInterest)}" },
        )
        if (summary != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricTile(stringResource(R.string.fin_contributed), fmt(summary.totalPrincipal), Modifier.weight(1f))
                MetricTile(stringResource(R.string.fin_interest), fmt(summary.totalInterest), Modifier.weight(1f))
            }
            StackedBarChart(
                title = stringResource(R.string.fin_growth_chart),
                entries = summary.schedule,
                primaryLabel = stringResource(R.string.fin_contributed),
                secondaryLabel = stringResource(R.string.fin_interest),
                animKey = "$initial|$monthly|$rate|$yearsStr|$comp",
            )
        }
        ToolCard {
            NumberInputField(initial, { initial = it }, stringResource(R.string.fin_initial))
            NumberInputField(monthly, { monthly = it }, stringResource(R.string.fin_monthly_add))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumberInputField(rate, { rate = it }, stringResource(R.string.fin_annual_rate), Modifier.weight(1f), suffix = "%")
                NumberInputField(yearsStr, { yearsStr = it }, stringResource(R.string.fin_years), Modifier.weight(1f))
            }
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                Compounding.entries.forEachIndexed { i, c ->
                    SegmentedButton(
                        selected = comp == c,
                        onClick = { comp = c },
                        shape = SegmentedButtonDefaults.itemShape(i, Compounding.entries.size),
                    ) {
                        Text(
                            stringResource(
                                when (c) {
                                    Compounding.MONTHLY -> R.string.fin_comp_monthly
                                    Compounding.QUARTERLY -> R.string.fin_comp_quarterly
                                    Compounding.ANNUAL -> R.string.fin_comp_annual
                                }
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VatSection(fmt: (Double) -> String) {
    var amount by remember { mutableStateOf("10000") }
    var rate by remember { mutableStateOf("22") }
    var included by remember { mutableStateOf(false) }

    val result = remember(amount, rate, included) {
        FinanceMath.calculateVat(
            amount = MathEngine.parseUserNumber(amount) ?: 0.0,
            ratePct = MathEngine.parseUserNumber(rate) ?: 0.0,
            included = included,
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        HeroResultCard(
            label = stringResource(if (included) R.string.fin_net_amount else R.string.fin_gross_amount),
            value = result?.let { fmt(if (included) it.net else it.gross) } ?: "—",
            subtitle = result?.let { "${stringResource(R.string.fin_vat_amount)}: ${fmt(it.vat)}" },
        )
        ToolCard {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = !included,
                    onClick = { included = false },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                ) { Text(stringResource(R.string.fin_vat_add)) }
                SegmentedButton(
                    selected = included,
                    onClick = { included = true },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                ) { Text(stringResource(R.string.fin_vat_extract)) }
            }
            NumberInputField(amount, { amount = it }, stringResource(R.string.fin_amount))
            NumberInputField(rate, { rate = it }, stringResource(R.string.fin_vat_rate), suffix = "%")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("5", "10", "20", "22").forEach { preset ->
                    FilterChip(
                        selected = rate == preset,
                        onClick = { rate = preset },
                        label = { Text("$preset%") },
                    )
                }
            }
        }
    }
}

@Composable
private fun DiscountSection(fmt: (Double) -> String) {
    var price by remember { mutableStateOf("5000") }
    var pct by remember { mutableStateOf("15") }
    var markup by remember { mutableStateOf(false) }

    val result = remember(price, pct, markup) {
        FinanceMath.calculateDiscount(
            price = MathEngine.parseUserNumber(price) ?: 0.0,
            percent = MathEngine.parseUserNumber(pct) ?: 0.0,
            isMarkup = markup,
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        HeroResultCard(
            label = stringResource(R.string.fin_final_price),
            value = result?.let { fmt(it.finalPrice) } ?: "—",
            subtitle = result?.let {
                "${stringResource(if (markup) R.string.fin_markup_diff else R.string.fin_discount_diff)}: ${fmt(it.difference)}"
            },
        )
        ToolCard {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = !markup,
                    onClick = { markup = false },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                ) { Text(stringResource(R.string.fin_discount)) }
                SegmentedButton(
                    selected = markup,
                    onClick = { markup = true },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                ) { Text(stringResource(R.string.fin_markup)) }
            }
            NumberInputField(price, { price = it }, stringResource(R.string.fin_price))
            NumberInputField(pct, { pct = it }, stringResource(R.string.fin_percent), suffix = "%")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("5", "10", "15", "25", "50").forEach { preset ->
                    FilterChip(
                        selected = pct == preset,
                        onClick = { pct = preset },
                        label = { Text("$preset%") },
                    )
                }
            }
        }
    }
}

@Composable
private fun SimpleInterestSection(fmt: (Double) -> String) {
    var principal by remember { mutableStateOf("50000") }
    var rate by remember { mutableStateOf("10") }
    var years by remember { mutableStateOf("3") }

    val result = remember(principal, rate, years) {
        FinanceMath.solveSimpleInterest(
            principal = MathEngine.parseUserNumber(principal) ?: 0.0,
            annualRatePct = MathEngine.parseUserNumber(rate) ?: 0.0,
            years = MathEngine.parseUserNumber(years) ?: 0.0,
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        HeroResultCard(
            label = stringResource(R.string.fin_final_balance),
            value = result?.let { fmt(it.second) } ?: "—",
            subtitle = result?.let { "${stringResource(R.string.fin_interest)}: ${fmt(it.first)}" },
        )
        ToolCard {
            NumberInputField(principal, { principal = it }, stringResource(R.string.fin_principal))
            NumberInputField(rate, { rate = it }, stringResource(R.string.fin_annual_rate), suffix = "%")
            NumberInputField(years, { years = it }, stringResource(R.string.fin_years))
        }
    }
}

@Composable
private fun TvmSection(fmt: (Double) -> String) {
    var target by remember { mutableStateOf(TvmTarget.FV) }
    var pv by remember { mutableStateOf("10000") }
    var fv by remember { mutableStateOf("20000") }
    var pmt by remember { mutableStateOf("500") }
    var rate by remember { mutableStateOf("8") }
    var n by remember { mutableStateOf("60") }

    val solved = remember(target, pv, fv, pmt, rate, n) {
        FinanceMath.solveTvm(
            target = target,
            pv = MathEngine.parseUserNumber(pv) ?: 0.0,
            fv = MathEngine.parseUserNumber(fv) ?: 0.0,
            pmt = MathEngine.parseUserNumber(pmt) ?: 0.0,
            annualRatePct = MathEngine.parseUserNumber(rate) ?: 0.0,
            periods = MathEngine.parseUserNumber(n) ?: 0.0,
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        HeroResultCard(
            label = "${stringResource(R.string.fin_solve_for)} ${target.name}",
            value = solved?.let { if (target == TvmTarget.N) "${fmt(it)} mo" else fmt(it) } ?: "—",
        )
        ToolCard {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                TvmTarget.entries.forEachIndexed { idx, t ->
                    SegmentedButton(
                        selected = t == target,
                        onClick = { target = t },
                        shape = SegmentedButtonDefaults.itemShape(idx, TvmTarget.entries.size),
                    ) { Text(t.name) }
                }
            }
            if (target != TvmTarget.PV) NumberInputField(pv, { pv = it }, "PV")
            if (target != TvmTarget.FV) NumberInputField(fv, { fv = it }, "FV")
            if (target != TvmTarget.PMT) NumberInputField(pmt, { pmt = it }, "PMT")
            NumberInputField(rate, { rate = it }, stringResource(R.string.fin_annual_rate), suffix = "%")
            if (target != TvmTarget.N) NumberInputField(n, { n = it }, "N (${stringResource(R.string.fin_months)})")
        }
    }
}

@Composable
private fun StackedBarChart(
    title: String,
    entries: List<YearlyBalance>,
    primaryLabel: String,
    secondaryLabel: String,
    animKey: Any?,
) {
    if (entries.isEmpty()) return
    val progress by rememberGrowthProgress(animKey, 0.55)
    val primaryColor = MaterialTheme.colorScheme.primary
    val accentColor = MaterialTheme.colorScheme.tertiary
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val maxTotal = (entries.maxOfOrNull { it.principal + it.interest } ?: 1.0).coerceAtLeast(1.0)

    ToolCard(title = title) {
        Canvas(modifier = Modifier.fillMaxWidth().height(148.dp)) {
            val count = entries.size
            val gap = (size.width * 0.015f).coerceIn(2f, 10f)
            val barWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(4f)
            val corner = CornerRadius(6f, 6f)
            entries.forEachIndexed { idx, item ->
                val x = idx * (barWidth + gap)
                drawRoundRect(trackColor, Offset(x, 0f), Size(barWidth, size.height), corner)
                val pFrac = (item.principal / maxTotal).toFloat() * progress
                val iFrac = (item.interest / maxTotal).toFloat() * progress
                val pH = size.height * pFrac
                val iH = size.height * iFrac
                if (iH > 0f) {
                    drawRoundRect(
                        color = accentColor,
                        topLeft = Offset(x, size.height - pH - iH),
                        size = Size(barWidth, iH + pH),
                        cornerRadius = corner,
                    )
                }
                if (pH > 0f) {
                    drawRoundRect(
                        color = primaryColor,
                        topLeft = Offset(x, size.height - pH),
                        size = Size(barWidth, pH),
                        cornerRadius = corner,
                    )
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("■ $primaryLabel", style = MaterialTheme.typography.labelSmall, color = primaryColor)
            if (secondaryLabel.isNotBlank()) {
                Text("■ $secondaryLabel", style = MaterialTheme.typography.labelSmall, color = accentColor)
            }
        }
    }
}
