package com.hexacalc.app.ui.tools.graph

import com.hexacalc.app.math.AngleMode
import com.hexacalc.app.math.MathEngine
import com.hexacalc.app.math.MathResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Graph3DAndArcTest {
    @Test
    fun arcAndCotangentFunctionsEvaluateAccurately() {
        assertEquals("30", (MathEngine.evaluate("arcsin(0.5)", AngleMode.DEG) as MathResult.Value).formatted)
        assertEquals("60", (MathEngine.evaluate("arccos(0.5)", AngleMode.DEG) as MathResult.Value).formatted)
        assertEquals("45", (MathEngine.evaluate("arctg(1)", AngleMode.DEG) as MathResult.Value).formatted)
        assertEquals("90", (MathEngine.evaluate("arcctg(0)", AngleMode.DEG) as MathResult.Value).formatted)
        assertEquals("45", (MathEngine.evaluate("arcctg(1)", AngleMode.DEG) as MathResult.Value).formatted)
        assertEquals("135", (MathEngine.evaluate("arcctg(-1)", AngleMode.DEG) as MathResult.Value).formatted)
        assertEquals("1", (MathEngine.evaluate("cot(45)", AngleMode.DEG) as MathResult.Value).formatted)
        assertEquals("1", (MathEngine.evaluate("ctg(45)", AngleMode.DEG) as MathResult.Value).formatted)
    }

    @Test
    fun explicitImplicitAndParametricMeshesGenerateQuads() {
        val exp = Graph3DMeshBuilder.buildExplicit("sin(x)*cos(y)", range = 4.0, resolution = 12)
        assertTrue(exp.valid)
        assertTrue(exp.quads.isNotEmpty())

        val impSphere = Graph3DMeshBuilder.buildImplicit("x^2 + y^2 + z^2 = 9", range = 4.5, resolution = 12)
        assertTrue(impSphere.valid)
        assertTrue(impSphere.quads.size > 100)

        val paramSphere = Graph3DMeshBuilder.buildParametric(
            exprX = "3*sin(v)*cos(u)",
            exprY = "3*sin(v)*sin(u)",
            exprZ = "3*cos(v)",
            uMin = 0.0, uMax = 6.283,
            vMin = 0.0, vMax = 3.142,
            resolution = 12,
        )
        assertTrue(paramSphere.valid)
        assertTrue(paramSphere.quads.size > 80)
    }
}
