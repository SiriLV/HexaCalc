package com.hexacalc.app.ui.tools.converter

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ConverterTest {
    @Test
    fun lengthAndMassLinearConversions() {
        val km = UnitCatalog.findById("km")!!
        val m = UnitCatalog.findById("m")!!
        assertEquals(2500.0, UnitCatalog.convert(2.5, km, m)!!, 1e-9)

        val kg = UnitCatalog.findById("kg")!!
        val lb = UnitCatalog.findById("lb")!!
        assertEquals(2.20462262, UnitCatalog.convert(1.0, kg, lb)!!, 1e-6)
    }

    @Test
    fun temperatureNonLinear() {
        val c = UnitCatalog.findById("C")!!
        val f = UnitCatalog.findById("F")!!
        val k = UnitCatalog.findById("K")!!
        assertEquals(212.0, UnitCatalog.convert(100.0, c, f)!!, 1e-9)
        assertEquals(0.0, UnitCatalog.convert(273.15, k, c)!!, 1e-9)
        assertEquals(-40.0, UnitCatalog.convert(-40.0, c, f)!!, 1e-9)
    }

    @Test
    fun fuelEconomyHandlesZeroSafely() {
        val l100 = UnitCatalog.findById("l100km")!!
        val kml = UnitCatalog.findById("kml")!!
        assertEquals(20.0, UnitCatalog.convert(5.0, l100, kml)!!, 1e-9)
        assertNull(UnitCatalog.convert(0.0, l100, kml))
    }

    @Test
    fun binaryVsDecimalData() {
        val kib = UnitCatalog.findById("KiB")!!
        val kb = UnitCatalog.findById("KB")!!
        assertEquals(1.024, UnitCatalog.convert(1.0, kib, kb)!!, 1e-9)
    }
}
