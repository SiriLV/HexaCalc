package com.hexacalc.app.ui.tools.matrices

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MatricesMathTest {
    @Test
    fun determinantAndInverse() {
        val a = arrayOf(
            doubleArrayOf(2.0, 1.0),
            doubleArrayOf(5.0, 3.0),
        )
        assertEquals(1.0, MatricesMath.determinant(a), 1e-9)
        val inv = MatricesMath.inverse(a)
        assertNotNull(inv)
        val prod = MatricesMath.multiply(a, inv!!)
        assertEquals(1.0, prod[0][0], 1e-9)
        assertEquals(0.0, prod[0][1], 1e-9)
        assertEquals(0.0, prod[1][0], 1e-9)
        assertEquals(1.0, prod[1][1], 1e-9)
    }

    @Test
    fun singularMatrixReturnsNullInverse() {
        val s = arrayOf(
            doubleArrayOf(1.0, 2.0),
            doubleArrayOf(2.0, 4.0),
        )
        assertEquals(0.0, MatricesMath.determinant(s), 1e-9)
        assertEquals(1, MatricesMath.rank(s))
        assertNull(MatricesMath.inverse(s))
    }

    @Test
    fun solveLinearSystems() {
        val a = arrayOf(
            doubleArrayOf(2.0, 1.0),
            doubleArrayOf(1.0, -1.0),
        )
        val res = MatricesMath.solveLinearSystem(a, doubleArrayOf(5.0, 1.0))
        assertTrue(res is LinearSystemResult.Unique)
        val x = (res as LinearSystemResult.Unique).solution
        assertEquals(2.0, x[0], 1e-9)
        assertEquals(1.0, x[1], 1e-9)

        val dep = arrayOf(doubleArrayOf(1.0, 1.0), doubleArrayOf(2.0, 2.0))
        assertEquals(LinearSystemResult.NoSolution, MatricesMath.solveLinearSystem(dep, doubleArrayOf(2.0, 5.0)))
        assertEquals(LinearSystemResult.InfiniteSolutions, MatricesMath.solveLinearSystem(dep, doubleArrayOf(2.0, 4.0)))
    }
}
