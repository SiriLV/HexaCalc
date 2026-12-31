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
        val tgRes = MathEngine.evaluate("tg(45)", AngleMode.DEG) as MathResult.Value
        assertEquals("1", tgRes.formatted)
        val atgRes = MathEngine.evaluate("atg(1)", AngleMode.DEG) as MathResult.Value
        assertEquals("45", atgRes.formatted)
        assertEquals("√3/2", ExactMathEvaluator.evaluateExact("sin(60)", AngleMode.DEG))
        assertEquals("2√3", ExactMathEvaluator.evaluateExact("12^(1÷2)"))
        val compiled = MathEngine.compile("sin(x)*cos(y)")!!
        assertEquals(1.0, compiled.evaluate(Math.PI / 2.0, 0.0, AngleMode.RAD)!!, 1e-9)
        val z = MathEngine.evaluateAtXY("sin(x)*cos(y)", Math.PI / 2.0, 0.0, AngleMode.RAD)
        assertNotNull(z)
        assertEquals(1.0, z!!, 1e-9)
    }

    @Test
    fun fractionsAndConjugatesSimplifyCleanly() {
        assertEquals("1", MathEngine.evaluate("(√2+1)(√2−1)")?.let { (it as MathResult.Value).formatted })
        assertEquals("√2/2", ExactMathEvaluator.evaluateExact("√(1/2)"))
        assertEquals("1/6", ExactMathEvaluator.evaluateExact("1/(2×3)"))
        assertEquals("110", (MathEngine.evaluate("100+10%") as MathResult.Value).formatted)
    }
}
