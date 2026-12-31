package com.hexacalc.app.math

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class MathDocTest {
    @Test
    fun fractionAndChainedDivisionPrecedence() {
        // 8 ÷ 4 ÷ 2 == (8/4)/2 == 1
        val chained = MathDoc.EMPTY
            .insertAtom("8")
            .insertFraction()
            .insertAtom("4")
            .insertFraction()
            .insertAtom("2")
        val expr = chained.toExpression()
        assertNotNull(expr)
        assertEquals("1", (MathEngine.evaluate(expr!!) as MathResult.Value).formatted)

        // 1 ÷ 2 ÷ 2 == 0.25
        val quarters = MathDoc.EMPTY
            .insertAtom("1")
            .insertFraction()
            .insertAtom("2")
            .insertFraction()
            .insertAtom("2")
        assertEquals("0.25", (MathEngine.evaluate(quarters.toExpression()!!) as MathResult.Value).formatted)

        // Nested division inside parentheses: 1 ÷ (1 ÷ 2) == 2
        val realNested = MathDoc.fromPlainString("1÷(1÷2)")
        assertEquals("2", (MathEngine.evaluate(realNested.toExpression()!!) as MathResult.Value).formatted)
    }

    @Test
    fun fractionInsideCompoundDenominator() {
        // 1 ÷ (2 + 3 ÷ 4) == 1 / 2.75 == 4/11
        val doc = MathDoc.EMPTY
            .insertAtom("1")
            .insertFraction()
            .insertAtom("2")
            .insertAtom("+")
            .insertAtom("3")
            .insertFraction()
            .insertAtom("4")
        val expr = doc.toExpression()!!
        assertEquals("4/11", ExactMathEvaluator.evaluateExact(expr))
    }

    @Test
    fun logBaseAndArgumentCursorAndSemicolonNavigation() {
        val doc = MathDoc.EMPTY
            .insertLog()
            .insertAtom("2")
            .moveRight() // base -> arg
            .insertAtom("8")
        assertEquals("log(2;8)", doc.toExpression())
        assertEquals("3", (MathEngine.evaluate(doc.toExpression()!!) as MathResult.Value).formatted)

        // ';' jumps directly from log base to log argument
        val viaSemi = MathDoc.EMPTY
            .insertLog()
            .insertAtom("3")
            .insertSemicolonOrNextLogSlot()
            .insertAtom("9")
        assertEquals("log(3;9)", viaSemi.toExpression())
        assertEquals("2", (MathEngine.evaluate(viaSemi.toExpression()!!) as MathResult.Value).formatted)

        // Empty base defaults cleanly to log10
        val log10 = MathDoc.EMPTY.insertLog().moveRight().insertAtom("1").insertAtom("0").insertAtom("0")
        assertEquals("2", (MathEngine.evaluate(log10.toExpression()!!) as MathResult.Value).formatted)
    }

    @Test
    fun fractionalAndChainedPowersAndRadicals() {
        val doc = MathDoc.EMPTY
            .insertAtom("1").insertAtom("2")
            .insertPower()
            .insertAtom("1").insertFraction().insertAtom("2")
        val expr = doc.toExpression()!!
        assertEquals("2√3", ExactMathEvaluator.evaluateExact(expr))

        // Chained sibling powers: (2^3)^2 == 64
        val chainedPow = MathDoc.EMPTY
            .insertAtom("2")
            .insertPower().insertAtom("3").moveRight()
            .insertPower().insertAtom("2")
        assertEquals("64", (MathEngine.evaluate(chainedPow.toExpression()!!) as MathResult.Value).formatted)

        val sum = MathDoc.EMPTY
            .insertAtom("1").insertFraction().insertAtom("2").moveRight()
            .insertAtom("+")
            .insertAtom("1").insertFraction().insertAtom("3")
        assertEquals("5/6", ExactMathEvaluator.evaluateExact(sum.toExpression()!!))
    }

    @Test
    fun incompleteNodeReturnsNullExpression() {
        val halfFrac = MathDoc.EMPTY.insertAtom("5").insertFraction()
        assertNull(halfFrac.toExpression())
    }

    @Test
    fun fromPlainStringParsesImplicitMultiplicationAndLogs() {
        val trig = MathDoc.fromPlainString("2sin(30)")
        assertEquals("1", (MathEngine.evaluate(trig.toExpression()!!) as MathResult.Value).formatted)

        val piMul = MathDoc.fromPlainString("2π")
        assertNotNull(piMul.toExpression())

        val logNode = MathDoc.fromPlainString("log(2;8)")
        assertEquals("3", (MathEngine.evaluate(logNode.toExpression()!!) as MathResult.Value).formatted)
    }

    @Test
    fun backspaceUnwrapsEmptyDenAndPreservesFilledDen() {
        val unwrapped = MathDoc.EMPTY.insertAtom("1").insertAtom("2").insertFraction().backspace()
        assertEquals("12", unwrapped.toExpression())
        assertEquals(2, unwrapped.cursor.index)

        // With filled denominator, backspace at index 0 of DEN jumps back to NUM non-destructively
        val filled = MathDoc.EMPTY
            .insertAtom("1").insertFraction().insertAtom("2")
            .moveLeft()
            .backspace()
        assertEquals("((1)/(2))", filled.toExpression())
        assertEquals(SlotKind.NUM, filled.cursor.path.last().slot)
    }

    @Test
    fun encodeDecodePreservesEmptySlotsAndCursorAcrossRotation() {
        val doc = MathDoc.EMPTY
            .insertLog()
            .insertAtom("2")
            .insertSemicolonOrNextLogSlot()
            .insertFraction()
        val encoded = doc.encodeState()
        val restored = MathDoc.decodeState(encoded)
        assertEquals(doc, restored)
    }

    @Test
    fun exitFractionAndInsertBeforeFirstDigitAndSafeBackspace() {
        // ((5+5)/(5×9)) + 4 == 10/45 + 4 == 38/9
        val doc = MathDoc.EMPTY
            .insertAtom("(").insertAtom("5").insertAtom("+").insertAtom("5").insertAtom(")")
            .insertFraction()
            .insertAtom("5").insertAtom("×").insertAtom("9")
            .moveRight() // exit denominator straight to root after fraction
            .insertAtom("+").insertAtom("4")
        val expr = doc.toExpression()!!
        assertEquals("38/9", ExactMathEvaluator.evaluateExact(expr))

        // Inserting '(' before the very first digit
        val withOpen = MathDoc.EMPTY
            .insertAtom("5").insertAtom("+").insertAtom("3")
            .moveCursorTo(MathCursor(emptyList(), 0))
            .insertAtom("(")
        assertEquals("(5+3", withOpen.toExpression())

        // Backspace at index 0 when nothing to delete is safe no-op
        assertEquals(MathDoc.EMPTY, MathDoc.EMPTY.backspace())
        val atZero = MathDoc.EMPTY.insertAtom("5").moveCursorTo(MathCursor(emptyList(), 0)).backspace()
        assertEquals("5", atZero.toExpression())

        // arc functions through MathDoc
        val arcDoc = MathDoc.EMPTY.insertFunc("arcsin").insertAtom("0").insertAtom(".").insertAtom("5")
        assertEquals("30", (MathEngine.evaluate(arcDoc.toExpression()!!, AngleMode.DEG) as MathResult.Value).formatted)
    }
}
