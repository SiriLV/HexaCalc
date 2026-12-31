package com.hexacalc.app.math

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class MathEngineTest {
    private fun evalValue(expr: String, mode: AngleMode = AngleMode.DEG, ans: String = "0"): String {
        val result = MathEngine.evaluate(
            expression = expr,
            angleMode = mode,
            precision = 10,
            decimalSeparator = DecimalSeparator.DOT,
            groupingEnabled = false,
            ans = BigDecimal(ans),
        )
        assertTrue("Expected Value for '$expr' but got $result", result is MathResult.Value)
        return (result as MathResult.Value).formatted
    }

    private fun evalError(expr: String, mode: AngleMode = AngleMode.DEG): MathError {
        val result = MathEngine.evaluate(expr, angleMode = mode)
        assertTrue("Expected Failure for '$expr' but got $result", result is MathResult.Failure)
        return (result as MathResult.Failure).error
    }

    @Test
    fun arithmeticAndPrecedence() {
        assertEquals("14", evalValue("2+3×4"))
        assertEquals("20", evalValue("(2+3)×4"))
        assertEquals("0.3", evalValue("0.1+0.2"))
        assertEquals("512", evalValue("2^3^2"))
        assertEquals("−9", evalValue("-3^2"))
        assertEquals("9", evalValue("(-3)^2"))
    }

    @Test
    fun implicitMultiplicationAndConstants() {
        assertEquals("14", evalValue("2(3+4)"))
        assertEquals("12", evalValue("(2)(6)"))
        assertEquals("1", evalValue("2sin(30)"))
        assertEquals("3.1415926536", evalValue("π"))
        assertEquals("10", evalValue("2ans", ans = "5"))
    }

    @Test
    fun percentageSemantics() {
        assertEquals("110", evalValue("100+10%"))
        assertEquals("150", evalValue("200−25%"))
        assertEquals("0.5", evalValue("50%"))
        assertEquals("20", evalValue("200×10%"))
    }

    @Test
    fun scientificFunctionsAndErrors() {
        assertEquals("0", evalValue("sin(180)", AngleMode.DEG))
        assertEquals("0", evalValue("cos(90)", AngleMode.DEG))
        assertEquals("1", evalValue("sin(π/2)", AngleMode.RAD))
        assertEquals("120", evalValue("5!"))
        assertEquals("10", evalValue("nCr(5;2)"))
        assertEquals("20", evalValue("nPr(5;2)"))
        assertEquals("5", evalValue("√(25)"))
        assertEquals("3", evalValue("∛(27)"))
        assertEquals("2", evalValue("log(100)"))
        assertEquals("3", evalValue("log2(8)"))
        assertEquals(MathError.DIVIDE_BY_ZERO, evalError("10÷0"))
        assertEquals(MathError.DOMAIN, evalError("√(-4)"))
        assertEquals(MathError.DOMAIN, evalError("tan(90)", AngleMode.DEG))
        assertEquals(MathError.OVERFLOW, evalError("500!"))
    }

    @Test
    fun calculusAndRoots() {
        assertEquals(4.0, MathEngine.numericalDerivative("x^2", 2.0)!!, 1e-4)
        assertEquals(1.0 / 3.0, MathEngine.definiteIntegral("x^2", 0.0, 1.0)!!, 1e-6)
        val roots = MathEngine.findRoots("x^2-4", -5.0, 5.0)
        assertEquals(2, roots.size)
        assertEquals(-2.0, roots[0], 1e-4)
        assertEquals(2.0, roots[1], 1e-4)
    }
}
