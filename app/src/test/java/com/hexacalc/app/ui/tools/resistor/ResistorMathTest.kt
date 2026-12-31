package com.hexacalc.app.ui.tools.resistor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class ResistorMathTest {
    @Test
    fun decodesFourFiveAndSixBands() {
        val r4 = ResistorMath.decode(4, ResistorBandColor.BROWN, ResistorBandColor.BLACK, ResistorBandColor.BLACK, ResistorBandColor.RED, ResistorBandColor.GOLD)
        assertNotNull(r4)
        assertEquals(1000.0, r4!!.ohms, 1e-6)
        assertEquals(5.0, r4.tolerancePct, 1e-6)
        assertEquals("1 kΩ", ResistorMath.formatOhms(r4.ohms))

        val r6 = ResistorMath.decode(6, ResistorBandColor.RED, ResistorBandColor.VIOLET, ResistorBandColor.BLACK, ResistorBandColor.ORANGE, ResistorBandColor.BROWN, ResistorBandColor.RED)
        assertNotNull(r6)
        assertEquals(270_000.0, r6!!.ohms, 1e-6)
        assertEquals(50, r6.tempCoeffPpm)
    }

    @Test
    fun reverseEncodesResistance() {
        val bands = ResistorMath.encode(4700.0, 4)!!
        assertEquals(ResistorBandColor.YELLOW, bands[0])
        assertEquals(ResistorBandColor.VIOLET, bands[1])
        assertEquals(ResistorBandColor.RED, bands[3])

        val low = ResistorMath.encode(0.47, 4)!!
        assertEquals(ResistorBandColor.YELLOW, low[0])
        assertEquals(ResistorBandColor.VIOLET, low[1])
        assertEquals(ResistorBandColor.SILVER, low[3])
    }
}
