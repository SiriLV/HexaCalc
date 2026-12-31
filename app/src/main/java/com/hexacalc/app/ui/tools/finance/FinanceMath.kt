package com.hexacalc.app.ui.tools.finance

import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.pow

enum class EarlyStrategy { REDUCE_TERM, REDUCE_PAYMENT }
enum class Compounding(val periodsPerYear: Int) { MONTHLY(12), QUARTERLY(4), ANNUAL(1) }
enum class TvmTarget { FV, PV, PMT, N }

data class YearlyBalance(val year: Int, val principal: Double, val interest: Double)

data class LoanSummary(
    val monthlyPayment: Double,
    val totalPayment: Double,
    val totalInterest: Double,
    val schedule: List<YearlyBalance>,
)

data class EarlyRepaymentSummary(
    val baseMonths: Int,
    val newMonths: Int,
    val monthsSaved: Int,
    val baseInterest: Double,
    val newInterest: Double,
    val interestSaved: Double,
    val basePayment: Double,
    val finalPayment: Double,
)

data class SavingsSummary(
    val finalBalance: Double,
    val totalPrincipal: Double,
    val totalInterest: Double,
    val schedule: List<YearlyBalance>,
)

data class VatResult(val net: Double, val vat: Double, val gross: Double)
data class DiscountResult(val finalPrice: Double, val difference: Double, val effectivePercent: Double)

object FinanceMath {
    fun annuityPayment(principal: Double, annualRatePct: Double, months: Int): Double {
        if (principal <= 0.0 || months <= 0) return 0.0
        val r = annualRatePct / 100.0 / 12.0
        if (r == 0.0) return principal / months
        val factor = (1.0 + r).pow(months)
        return principal * r * factor / (factor - 1.0)
    }

    fun calculateLoan(principal: Double, annualRatePct: Double, months: Int): LoanSummary? {
        if (principal <= 0.0 || annualRatePct < 0.0 || months <= 0 || months > 1200) return null
        val pmt = annuityPayment(principal, annualRatePct, months)
        val r = annualRatePct / 100.0 / 12.0
        var balance = principal
        var paidPrincipal = 0.0
        var paidInterest = 0.0
        val yearly = mutableListOf<YearlyBalance>()
        for (m in 1..months) {
            val interest = balance * r
            val princPart = (pmt - interest).coerceAtMost(balance)
            balance = (balance - princPart).coerceAtLeast(0.0)
            paidPrincipal += princPart
            paidInterest += interest
            if (m % 12 == 0 || m == months) {
                yearly += YearlyBalance((m + 11) / 12, paidPrincipal, paidInterest)
            }
        }
        return LoanSummary(
            monthlyPayment = pmt,
            totalPayment = paidPrincipal + paidInterest,
            totalInterest = paidInterest,
            schedule = yearly,
        )
    }

    fun calculateEarlyRepayment(
        principal: Double,
        annualRatePct: Double,
        months: Int,
        extraMonthly: Double,
        lumpSum: Double,
        lumpAtMonth: Int,
        strategy: EarlyStrategy,
    ): EarlyRepaymentSummary? {
        val base = calculateLoan(principal, annualRatePct, months) ?: return null
        val r = annualRatePct / 100.0 / 12.0
        var balance = principal
        var currentPmt = base.monthlyPayment
        var totalInterest = 0.0
        var m = 0
        while (balance > 0.01 && m < months + 120) {
            m++
            val interest = balance * r
            totalInterest += interest
            val scheduledPrinc = (currentPmt - interest).coerceAtLeast(0.0)
            val extra = extraMonthly.coerceAtLeast(0.0) + if (m == lumpAtMonth) lumpSum.coerceAtLeast(0.0) else 0.0
            val paymentToPrincipal = (scheduledPrinc + extra).coerceAtMost(balance)
            balance -= paymentToPrincipal
            if (strategy == EarlyStrategy.REDUCE_PAYMENT && balance > 0.01 && extra > 0.0 && m < months) {
                currentPmt = annuityPayment(balance, annualRatePct, months - m)
            }
        }
        return EarlyRepaymentSummary(
            baseMonths = months,
            newMonths = m,
            monthsSaved = (months - m).coerceAtLeast(0),
            baseInterest = base.totalInterest,
            newInterest = totalInterest,
            interestSaved = (base.totalInterest - totalInterest).coerceAtLeast(0.0),
            basePayment = base.monthlyPayment,
            finalPayment = currentPmt,
        )
    }

    fun calculateSavings(
        initial: Double,
        monthlyContribution: Double,
        annualRatePct: Double,
        years: Int,
        compounding: Compounding,
    ): SavingsSummary? {
        if (initial < 0.0 || monthlyContribution < 0.0 || annualRatePct < 0.0 || years <= 0 || years > 100) return null
        val months = years * 12
        val monthsPerPeriod = 12 / compounding.periodsPerYear
        var balance = initial
        var contributed = initial
        var pendingInterest = 0.0
        val monthlyRate = annualRatePct / 100.0 / 12.0
        val schedule = mutableListOf<YearlyBalance>()
        for (m in 1..months) {
            balance += monthlyContribution
            contributed += monthlyContribution
            pendingInterest += balance * monthlyRate
            if (m % monthsPerPeriod == 0) {
                balance += pendingInterest
                pendingInterest = 0.0
            }
            if (m % 12 == 0) {
                schedule += YearlyBalance(m / 12, contributed, (balance - contributed).coerceAtLeast(0.0))
            }
        }
        if (pendingInterest > 0.0) balance += pendingInterest
        return SavingsSummary(
            finalBalance = balance,
            totalPrincipal = contributed,
            totalInterest = (balance - contributed).coerceAtLeast(0.0),
            schedule = schedule,
        )
    }

    fun calculateVat(amount: Double, ratePct: Double, included: Boolean): VatResult? {
        if (amount < 0.0 || ratePct < 0.0) return null
        return if (included) {
            val net = amount / (1.0 + ratePct / 100.0)
            VatResult(net = net, vat = amount - net, gross = amount)
        } else {
            val vat = amount * ratePct / 100.0
            VatResult(net = amount, vat = vat, gross = amount + vat)
        }
    }

    fun calculateDiscount(price: Double, percent: Double, isMarkup: Boolean): DiscountResult? {
        if (price < 0.0 || percent < 0.0) return null
        val diff = price * percent / 100.0
        val finalPrice = if (isMarkup) price + diff else (price - diff).coerceAtLeast(0.0)
        return DiscountResult(finalPrice = finalPrice, difference = diff, effectivePercent = percent)
    }

    fun solveSimpleInterest(principal: Double, annualRatePct: Double, years: Double): Pair<Double, Double>? {
        if (principal < 0.0 || annualRatePct < 0.0 || years < 0.0) return null
        val interest = principal * (annualRatePct / 100.0) * years
        return interest to (principal + interest)
    }

    /**
     * Standard TVM convention: PV + PMT * ((1+r)^n - 1)/r + FV * (1+r)^(-n) = 0,
     * simplified here with intuitive positive savings sign: FV = PV*(1+r)^n + PMT*((1+r)^n - 1)/r.
     */
    fun solveTvm(
        target: TvmTarget,
        pv: Double,
        fv: Double,
        pmt: Double,
        annualRatePct: Double,
        periods: Double,
        periodsPerYear: Int = 12,
    ): Double? {
        val r = annualRatePct / 100.0 / periodsPerYear
        return when (target) {
            TvmTarget.FV -> {
                if (periods < 0.0) return null
                if (abs(r) < 1e-12) pv + pmt * periods
                else {
                    val g = (1.0 + r).pow(periods)
                    pv * g + pmt * (g - 1.0) / r
                }
            }
            TvmTarget.PV -> {
                if (periods < 0.0) return null
                if (abs(r) < 1e-12) fv - pmt * periods
                else {
                    val g = (1.0 + r).pow(periods)
                    (fv - pmt * (g - 1.0) / r) / g
                }
            }
            TvmTarget.PMT -> {
                if (periods <= 0.0) return null
                if (abs(r) < 1e-12) (fv - pv) / periods
                else {
                    val g = (1.0 + r).pow(periods)
                    (fv - pv * g) * r / (g - 1.0)
                }
            }
            TvmTarget.N -> {
                if (abs(r) < 1e-12) {
                    if (abs(pmt) < 1e-12) return null
                    ((fv - pv) / pmt).takeIf { it >= 0.0 && it.isFinite() }
                } else {
                    val num = fv * r + pmt
                    val den = pv * r + pmt
                    if (num <= 0.0 || den <= 0.0) return null
                    (ln(num / den) / ln(1.0 + r)).takeIf { it >= 0.0 && it.isFinite() }
                }
            }
        }?.takeIf { it.isFinite() }
    }
}
