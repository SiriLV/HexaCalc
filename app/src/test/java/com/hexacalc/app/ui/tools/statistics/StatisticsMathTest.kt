package com.hexacalc.app.ui.tools.statistics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class StatisticsMathTest {
    @Test
    fun summaryComputesCentralTendencyAndQuartiles() {
        val s = StatisticsMath.summarize(listOf(1.0, 2.0, 2.0, 3.0, 4.0, 5.0))
        assertNotNull(s)
        assertEquals(6, s!!.count)
        assertEquals(17.0 / 6.0, s.mean, 1e-9)
        assertEquals(2.5, s.median, 1e-9)
        assertEquals(listOf(2.0), s.modes)
        assertEquals(1.0, s.min, 1e-9)
        assertEquals(5.0, s.max, 1e-9)
    }

    @Test
    fun linearRegressionExactLine() {
        val pts = listOf(0.0 to 1.0, 1.0 to 3.0, 2.0 to 5.0, 3.0 to 7.0)
        val reg = StatisticsMath.polynomialRegression(pts, 1)!!
        assertEquals(1.0, reg.coefficients[0], 1e-9)
        assertEquals(2.0, reg.coefficients[1], 1e-9)
        assertEquals(1.0, reg.rSquared, 1e-9)
    }
}
