package com.hexacalc.app.ui.tools.sandbox

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SandboxEngineTest {
    @Test
    fun gearTrainPropagatesOppositeRatio() {
        val gears = SandboxTemplates.gearTrain().gears.toMutableList()
        SandboxEngine.propagateGearTrain(gears)
        assertTrue(gears[0].angularVel > 0.0)
        assertTrue(gears[1].angularVel < 0.0)
        assertTrue(gears[2].angularVel > 0.0)
        val expectedRatio = -gears[0].teeth.toDouble() / gears[1].teeth.toDouble()
        assertEquals(expectedRatio, gears[1].angularVel / gears[0].angularVel, 1e-6)
    }

    @Test
    fun jsonExportImportRoundTrip() {
        val original = SandboxTemplates.fluidFountain()
        val json = SandboxEngine.exportProjectJson(original)
        val restored = SandboxEngine.importProjectJson(json)
        assertNotNull(restored)
        assertEquals(original.name, restored!!.name)
        assertEquals(original.walls.size, restored.walls.size)
        assertEquals(original.emitters.size, restored.emitters.size)
    }

    @Test
    fun simulationAdvancesBodiesAndEmitsFluid() {
        var world = SandboxTemplates.fluidFountain()
        val acc = mutableMapOf<Int, Double>()
        repeat(10) {
            world = SandboxEngine.step(world, 0.02, acc)
        }
        assertTrue(world.fluids.isNotEmpty())
        assertTrue(world.bodies.first().y <= -2.0)
    }
}
