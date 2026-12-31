package com.hexacalc.app.math

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class ExactMathTest {
    @Test
    fun simplifiesRadicalsAndFractionalPowers() {
        assertEquals("2√3", ExactMathEvaluator.evaluateExact("√12"))
        assertEquals("2√3", ExactMathEvaluator.evaluateExact("12^(1/2)"))
        assertEquals("5√2", ExactMathEvaluator.evaluateExact("√8+√18"))
        assertEquals("√2/2", ExactMathEvaluator.evaluateExact("1/√2"))
    }

    @Test
    fun rationalArithmeticAndTrigExact() {
        assertEquals("5/6", ExactMathEvaluator.evaluateExact("1/2+1/3"))
        assertEquals("3/2", ExactMathEvaluator.evaluateExact("6/4"))
        assertEquals("5/2", ExactMathEvaluator.evaluateExact("100/40"))
        assertEquals("2√5", ExactMathEvaluator.evaluateExact("√20"))
        assertEquals("√3/2", ExactMathEvaluator.evaluateExact("sin(60)", AngleMode.DEG))
        assertEquals("1/2", ExactMathEvaluator.evaluateExact("cos(60)", AngleMode.DEG))
        assertEquals("1/2", ExactMathEvaluator.evaluateExact("sin(30)", AngleMode.DEG))
    }

    @Test
    fun customBaseLogarithmAnd3DEval() {
        val logRes = MathEngine.evaluate("log(2;8)") as MathResult.Value
        assertEquals("3", logRes.formatted)
        val z = MathEngine.evaluateAtXY("sin(x)*cos(y)", Math.PI / 2.0, 0.0, AngleMode.RAD)
        assertNotNull(z)
        assertEquals(1.0, z!!, 1e-9)
    }
}
