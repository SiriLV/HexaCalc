package com.hexacalc.app.ui.tools.projectile

import com.hexacalc.app.ui.tools.bodymass.ActivityLevel
import com.hexacalc.app.ui.tools.bodymass.BodyMassMath
import com.hexacalc.app.ui.tools.bodymass.BmiCategory
import com.hexacalc.app.ui.tools.bodymass.Sex
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

class ScienceMathTest {
    @Test
    fun vacuumRangeMatchesAnalyticFormula() {
        val v0 = 20.0
        val g = 9.80665
        val res = ProjectileMath.simulate(v0, 45.0, 0.0, g, airDrag = false)
        val expectedRange = v0 * v0 * sin(PI / 2.0) / g
        val expectedMaxH = v0 * v0 * 0.5 / (2.0 * g)
        assertEquals(expectedRange, res.range, 0.3)
        assertEquals(expectedMaxH, res.maxHeight, 0.15)
    }

    @Test
    fun airDragReducesRange() {
        val vac = ProjectileMath.simulate(30.0, 45.0, 0.0, 9.80665, airDrag = false)
        val drag = ProjectileMath.simulate(30.0, 45.0, 0.0, 9.80665, airDrag = true, massKg = 0.058, areaM2 = 0.0034)
        assertTrue(drag.range < vac.range)
    }

    @Test
    fun backwardLaunchAndBouncesWork() {
        val back = ProjectileMath.simulate(25.0, 135.0, 0.0, 9.80665, airDrag = false)
        assertTrue(back.range < 0.0)
        val bouncy = ProjectileMath.simulate(20.0, 60.0, 0.0, 9.80665, airDrag = false, restitution = 0.65)
        assertTrue(bouncy.bounceCount >= 2)
    }

    @Test
    fun bmiNormalAndBmr() {
        val res = BodyMassMath.calculate(70.0, 175.0, 28, Sex.MALE, ActivityLevel.MODERATE)!!
        assertEquals(22.857, res.bmi, 0.01)
        assertEquals(BmiCategory.NORMAL, res.category)
        assertTrue(res.tdee > res.bmr)
    }
}
