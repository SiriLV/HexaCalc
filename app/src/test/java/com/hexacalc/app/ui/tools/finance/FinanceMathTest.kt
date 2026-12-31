package com.hexacalc.app.ui.tools.finance

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FinanceMathTest {
    @Test
    fun annuityZeroRate() {
        assertEquals(1000.0, FinanceMath.annuityPayment(12000.0, 0.0, 12), 1e-6)
    }

    @Test
    fun loanMatchesStandardFormula() {
        val summary = FinanceMath.calculateLoan(100000.0, 12.0, 12)
        assertNotNull(summary)
        assertEquals(8884.88, summary!!.monthlyPayment, 0.05)
        assertEquals(106618.55, summary.totalPayment, 0.5)
        assertEquals(1, summary.schedule.size)
    }

    @Test
    fun earlyRepaymentSavesInterestAndTerm() {
        val res = FinanceMath.calculateEarlyRepayment(1_000_000.0, 15.0, 120, 5000.0, 100_000.0, 12, EarlyStrategy.REDUCE_TERM)
        assertNotNull(res)
        assertTrue(res!!.monthsSaved > 0)
        assertTrue(res.interestSaved > 0.0)
    }

    @Test
    fun vatAddAndExtractRoundTrip() {
        val added = FinanceMath.calculateVat(1000.0, 22.0, included = false)!!
        assertEquals(220.0, added.vat, 1e-6)
        assertEquals(1220.0, added.gross, 1e-6)
        val extracted = FinanceMath.calculateVat(1220.0, 22.0, included = true)!!
        assertEquals(1000.0, extracted.net, 1e-6)
        assertEquals(220.0, extracted.vat, 1e-6)
    }

    @Test
    fun tvmSolvesRoundTrip() {
        val fv = FinanceMath.solveTvm(TvmTarget.FV, pv = 10000.0, fv = 0.0, pmt = 200.0, annualRatePct = 6.0, periods = 24.0)!!
        val pv = FinanceMath.solveTvm(TvmTarget.PV, pv = 0.0, fv = fv, pmt = 200.0, annualRatePct = 6.0, periods = 24.0)!!
        assertEquals(10000.0, pv, 1e-3)
        val n = FinanceMath.solveTvm(TvmTarget.N, pv = 10000.0, fv = fv, pmt = 200.0, annualRatePct = 6.0, periods = 0.0)!!
        assertEquals(24.0, n, 1e-3)
    }
}
