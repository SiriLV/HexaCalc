package com.hexacalc.app.math

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import kotlin.math.abs

object MathEngine {
    private val SINGLE_ARG_FUNCTIONS = setOf(
        "sin", "cos", "tan", "tg", "cot", "ctg",
        "asin", "arcsin", "acos", "arccos", "atan", "arctan", "atg", "arctg", "acot", "arccot", "actg", "arcctg",
        "sinh", "cosh", "tanh", "asinh", "arcsinh", "acosh", "arccosh", "atanh", "arctanh",
        "ln", "log", "log10", "log2", "exp",
        "sqrt", "cbrt", "abs", "floor", "ceil", "round", "fact",
    )
    private val TWO_ARG_FUNCTIONS = setOf("ncr", "npr", "mod", "pow", "gcd", "lcm", "log")

    /** Pre-tokenized expression for fast repeated evaluation in graphing, roots, and integrals. */
    class CompiledExpression internal constructor(private val tokens: List<Token>) {
        fun evaluate(
            x: Double,
            y: Double = 0.0,
            angleMode: AngleMode = AngleMode.RAD,
            z: Double = 0.0,
            u: Double = 0.0,
            v: Double = 0.0,
        ): Double? {
            if (!x.isFinite() || !y.isFinite() || !z.isFinite() || !u.isFinite() || !v.isFinite()) return null
            return runCatching {
                val parser = Parser(
                    tokens = tokens,
                    angleMode = angleMode,
                    xValue = BigDecimal.valueOf(x),
                    yValue = BigDecimal.valueOf(y),
                    zValue = BigDecimal.valueOf(z),
                    uValue = BigDecimal.valueOf(u),
                    vValue = BigDecimal.valueOf(v),
                    ansValue = BigDecimal.ZERO,
                )
                val value = parser.parseExpression().toDouble()
                if (!parser.isAtEnd()) null else value.takeIf { it.isFinite() }
            }.getOrNull()
        }
    }

    fun compile(expression: String): CompiledExpression? {
        val cleaned = normalizeExpression(expression)
        if (cleaned.isEmpty()) return null
        return runCatching { CompiledExpression(tokenize(cleaned)) }.getOrNull()
    }

    fun evaluate(
        expression: String,
        angleMode: AngleMode = AngleMode.DEG,
        precision: Int = 10,
        decimalSeparator: DecimalSeparator = DecimalSeparator.DOT,
        groupingEnabled: Boolean = true,
        ans: BigDecimal = BigDecimal.ZERO,
    ): MathResult {
        val cleaned = normalizeExpression(expression)
        if (cleaned.isEmpty()) return MathResult.Failure(MathError.EMPTY)
        return try {
            val tokens = tokenize(cleaned)
            val parser = Parser(tokens, angleMode, xValue = null, ansValue = ans)
            val result = parser.parseExpression()
            if (!parser.isAtEnd()) throw MathEvalException(MathError.SYNTAX)
            val formatted = formatNumber(result, precision, decimalSeparator, groupingEnabled)
            val rawPlain = result.round(MathFunctions.CONTEXT).stripTrailingZeros().toPlainString()
            MathResult.Value(
                numeric = result,
                formatted = formatted,
                rawPlain = if (rawPlain == "-0") "0" else rawPlain,
            )
        } catch (e: MathEvalException) {
            MathResult.Failure(e.error)
        } catch (_: ArithmeticException) {
            MathResult.Failure(MathError.OVERFLOW)
        }
    }

    fun evaluateAtX(
        expression: String,
        x: Double,
        angleMode: AngleMode = AngleMode.RAD,
    ): Double? = evaluateAtXY(expression, x, y = 0.0, angleMode = angleMode)

    fun evaluateAtXY(
        expression: String,
        x: Double,
        y: Double,
        angleMode: AngleMode = AngleMode.RAD,
    ): Double? = compile(expression)?.evaluate(x, y, angleMode)

    internal fun tokenizeForExact(raw: String): List<ExactToken> =
        tokenize(raw).map { tok ->
            when (tok) {
                is Token.Number -> ExactToken.Number(tok.value)
                is Token.Ident -> ExactToken.Ident(tok.name)
                is Token.Op -> ExactToken.Op(tok.ch)
                Token.LParen -> ExactToken.LParen
                Token.RParen -> ExactToken.RParen
                Token.Comma -> ExactToken.Comma
                Token.Percent -> ExactToken.Percent
                Token.Square -> ExactToken.Square
                Token.Cube -> ExactToken.Cube
                Token.Factorial -> throw MathEvalException(MathError.SYNTAX)
            }
        }

    fun numericalDerivative(
        expression: String,
        x: Double,
        angleMode: AngleMode = AngleMode.RAD,
    ): Double? {
        val compiled = compile(expression) ?: return null
        val h = 1e-6 * maxOf(1.0, abs(x))
        val fPlus = compiled.evaluate(x + h, 0.0, angleMode) ?: return null
        val fMinus = compiled.evaluate(x - h, 0.0, angleMode) ?: return null
        val slope = (fPlus - fMinus) / (2.0 * h)
        return slope.takeIf { it.isFinite() }
    }

    fun definiteIntegral(
        expression: String,
        a: Double,
        b: Double,
        angleMode: AngleMode = AngleMode.RAD,
        steps: Int = 200,
    ): Double? {
        if (!a.isFinite() || !b.isFinite() || a == b) return if (a == b) 0.0 else null
        val compiled = compile(expression) ?: return null
        val n = if (steps % 2 == 0) steps else steps + 1
        val h = (b - a) / n
        val fa = compiled.evaluate(a, 0.0, angleMode) ?: return null
        val fb = compiled.evaluate(b, 0.0, angleMode) ?: return null
        var sum = fa + fb
        for (i in 1 until n) {
            val y = compiled.evaluate(a + i * h, 0.0, angleMode) ?: return null
            sum += (if (i % 2 == 0) 2.0 else 4.0) * y
        }
        return (sum * h / 3.0).takeIf { it.isFinite() }
    }

    fun findRoots(
        expression: String,
        xMin: Double,
        xMax: Double,
        angleMode: AngleMode = AngleMode.RAD,
        samples: Int = 400,
    ): List<Double> {
        val compiled = compile(expression) ?: return emptyList()
        val roots = mutableListOf<Double>()
        val step = (xMax - xMin) / samples
        var prevX = xMin
        var prevY = compiled.evaluate(prevX, 0.0, angleMode)
        for (i in 1..samples) {
            val currX = xMin + i * step
            val currY = compiled.evaluate(currX, 0.0, angleMode)
            if (prevY != null && currY != null) {
                if (abs(currY) < 1e-10) {
                    if (roots.none { abs(it - currX) < step * 1.5 }) roots += cleanZero(currX)
                } else if (prevY * currY < 0.0) {
                    val root = bisect(compiled, prevX, currX, angleMode)
                    if (root != null && roots.none { abs(it - root) < step }) roots += cleanZero(root)
                }
            }
            prevX = currX
            prevY = currY
        }
        return roots
    }

    private fun bisect(compiled: CompiledExpression, lowStart: Double, highStart: Double, mode: AngleMode): Double? {
        var lo = lowStart
        var hi = highStart
        var fLo = compiled.evaluate(lo, 0.0, mode) ?: return null
        repeat(48) {
            val mid = (lo + hi) * 0.5
            val fMid = compiled.evaluate(mid, 0.0, mode) ?: return null
            if (abs(fMid) < 1e-12) return mid
            if (fLo * fMid <= 0.0) {
                hi = mid
            } else {
                lo = mid
                fLo = fMid
            }
        }
        val finalMid = (lo + hi) * 0.5
        val fCheck = compiled.evaluate(finalMid, 0.0, mode) ?: return null
        return finalMid.takeIf { abs(fCheck) < 1e-4 }
    }

    private fun cleanZero(v: Double): Double = if (abs(v) < 1e-9) 0.0 else v

    fun normalizeExpression(input: String): String =
        input
            .replace('×', '*')
            .replace('·', '*')
            .replace('÷', '/')
            .replace('−', '-')
            .replace('–', '-')
            .replace('²', '\u00B2')
            .replace('³', '\u00B3')
            .replace(',', '.')
            .replace(" ", "")
            .replace("\u00A0", "")
            .replace("\u202F", "")
            .trim()

    fun formatNumber(
        value: BigDecimal,
        precision: Int = 10,
        decimalSeparator: DecimalSeparator = DecimalSeparator.DOT,
        groupingEnabled: Boolean = true,
    ): String {
        val rounded = value.round(MathFunctions.CONTEXT)
        if (rounded.compareTo(BigDecimal.ZERO) == 0) return "0"
        val absVal = rounded.abs()
        val isNeg = rounded.signum() < 0
        val sign = if (isNeg) "−" else ""
        val useSci = absVal >= BigDecimal("1E12") || (absVal > BigDecimal.ZERO && absVal < BigDecimal("1E-6"))
        if (useSci) {
            val sciCtx = MathContext(precision.coerceIn(2, 12), RoundingMode.HALF_UP)
            val sci = absVal.round(sciCtx).stripTrailingZeros().toString()
            return sign + sci.replace('.', decimalSeparator.char)
        }
        val scale = precision.coerceIn(0, 12)
        val plain = absVal.setScale(scale, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
        val parts = plain.split('.')
        val intPart = if (groupingEnabled) groupDigits(parts[0]) else parts[0]
        val fracPart = parts.getOrNull(1)
        return if (fracPart.isNullOrEmpty()) {
            sign + intPart
        } else {
            sign + intPart + decimalSeparator.char + fracPart
        }
    }

    fun formatDouble(
        value: Double,
        precision: Int = 6,
        decimalSeparator: DecimalSeparator = DecimalSeparator.DOT,
        groupingEnabled: Boolean = true,
    ): String {
        if (!value.isFinite()) return "—"
        return formatNumber(BigDecimal.valueOf(value), precision, decimalSeparator, groupingEnabled)
    }

    fun parseUserNumber(raw: String): Double? {
        val cleaned = raw.trim()
            .replace(" ", "")
            .replace("\u00A0", "")
            .replace("\u202F", "")
            .replace('−', '-')
            .replace(',', '.')
        if (cleaned.isEmpty()) return null
        return cleaned.toDoubleOrNull()?.takeIf { it.isFinite() }
    }

    fun autoCloseBrackets(expression: String): String {
        var open = 0
        for (ch in expression) {
            if (ch == '(') open++
            else if (ch == ')' && open > 0) open--
        }
        return if (open > 0) expression + ")".repeat(open) else expression
    }

    private fun groupDigits(digits: String): String {
        if (digits.length <= 3) return digits
        val sb = StringBuilder()
        digits.forEachIndexed { idx, ch ->
            if (idx > 0 && (digits.length - idx) % 3 == 0) sb.append('\u202F')
            sb.append(ch)
        }
        return sb.toString()
    }

    internal sealed interface Token {
        data class Number(val value: BigDecimal) : Token
        data class Ident(val name: String) : Token
        data class Op(val ch: Char) : Token
        data object LParen : Token
        data object RParen : Token
        data object Comma : Token
        data object Factorial : Token
        data object Percent : Token
        data object Square : Token
        data object Cube : Token
    }

    private fun tokenize(raw: String): List<Token> {
        val s = autoCloseBrackets(raw)
        val out = mutableListOf<Token>()
        var i = 0
        while (i < s.length) {
            val ch = s[i]
            when {
                ch.isDigit() || ch == '.' -> {
                    val start = i
                    var seenDot = ch == '.'
                    i++
                    while (i < s.length && (s[i].isDigit() || (s[i] == '.' && !seenDot))) {
                        if (s[i] == '.') seenDot = true
                        i++
                    }
                    if (i < s.length && (s[i] == 'e' || s[i] == 'E')) {
                        val expStart = i
                        var j = i + 1
                        if (j < s.length && (s[j] == '+' || s[j] == '-')) j++
                        val digitStart = j
                        while (j < s.length && s[j].isDigit()) j++
                        if (j > digitStart) {
                            i = j
                        } else {
                            i = expStart
                        }
                    }
                    val numStr = s.substring(start, i)
                    val bd = runCatching { BigDecimal(numStr) }
                        .getOrElse { throw MathEvalException(MathError.SYNTAX) }
                    out += Token.Number(bd)
                }
                ch == 'π' -> { out += Token.Ident("pi"); i++ }
                ch == 'φ' -> { out += Token.Ident("phi"); i++ }
                ch == '√' -> { out += Token.Ident("sqrt"); i++ }
                ch == '∛' -> { out += Token.Ident("cbrt"); i++ }
                ch.isLetter() -> {
                    val start = i
                    while (i < s.length) {
                        val cur = s.substring(start, i)
                        val takeDigit = s[i].isDigit() &&
                            ((cur == "log" && (s[i] == '1' || s[i] == '2')) || (cur == "log1" && s[i] == '0'))
                        if (s[i].isLetter() || takeDigit) i++ else break
                    }
                    out += Token.Ident(s.substring(start, i).lowercase())
                }
                ch == '+' || ch == '-' || ch == '*' || ch == '/' || ch == '^' -> { out += Token.Op(ch); i++ }
                ch == '(' -> { out += Token.LParen; i++ }
                ch == ')' -> { out += Token.RParen; i++ }
                ch == ';' -> { out += Token.Comma; i++ }
                ch == '!' -> { out += Token.Factorial; i++ }
                ch == '%' -> { out += Token.Percent; i++ }
                ch == '\u00B2' -> { out += Token.Square; i++ }
                ch == '\u00B3' -> { out += Token.Cube; i++ }
                else -> throw MathEvalException(MathError.SYNTAX)
            }
        }
        return out
    }

    private class Parser(
        private val tokens: List<Token>,
        private val angleMode: AngleMode,
        private val xValue: BigDecimal?,
        private val ansValue: BigDecimal,
        private val yValue: BigDecimal? = null,
        private val zValue: BigDecimal? = null,
        private val uValue: BigDecimal? = null,
        private val vValue: BigDecimal? = null,
    ) {
        private var pos = 0

        fun isAtEnd(): Boolean = pos >= tokens.size

        private fun peek(): Token? = tokens.getOrNull(pos)

        private fun consume(): Token = tokens[pos++]

        fun parseExpression(): BigDecimal {
            var left = parseTerm()
            while (true) {
                val t = peek()
                if (t is Token.Op && (t.ch == '+' || t.ch == '-')) {
                    consume()
                    val rightInfo = parseTermWithPercent()
                    val rhs = if (rightInfo.isPercent) {
                        left.multiply(rightInfo.value, MathFunctions.CONTEXT)
                    } else {
                        rightInfo.value
                    }
                    left = if (t.ch == '+') left.add(rhs, MathFunctions.CONTEXT) else left.subtract(rhs, MathFunctions.CONTEXT)
                } else {
                    break
                }
            }
            return left
        }

        private data class TermValue(val value: BigDecimal, val isPercent: Boolean)

        private fun parseTermWithPercent(): TermValue {
            val startPos = pos
            val saved = parseUnary()
            val prevWasPercent = pos > startPos && tokens.getOrNull(pos - 1) is Token.Percent
            val next = peek()
            val isStandalonePercent = prevWasPercent && (
                next == null || next is Token.RParen || next is Token.Comma ||
                    (next is Token.Op && (next.ch == '+' || next.ch == '-'))
                )
            if (isStandalonePercent) {
                return TermValue(saved, isPercent = true)
            }
            pos = startPos
            return TermValue(parseTerm(), isPercent = false)
        }

        private fun parseTerm(): BigDecimal {
            var left = parseUnary()
            while (true) {
                val t = peek()
                when {
                    t is Token.Op && (t.ch == '*' || t.ch == '/') -> {
                        consume()
                        val right = parseUnary()
                        left = if (t.ch == '*') left.multiply(right, MathFunctions.CONTEXT)
                        else MathFunctions.divide(left, right)
                    }
                    t is Token.Ident && t.name == "mod" -> {
                        consume()
                        left = MathFunctions.modulo(left, parseUnary())
                    }
                    shouldImplicitMultiply(t) -> {
                        val right = parsePower()
                        left = left.multiply(right, MathFunctions.CONTEXT)
                    }
                    else -> break
                }
            }
            return left
        }

        private fun shouldImplicitMultiply(next: Token?): Boolean =
            next is Token.LParen || next is Token.Number || (next is Token.Ident && next.name != "mod")

        private fun parseUnary(): BigDecimal {
            val t = peek()
            if (t is Token.Op && t.ch == '+') {
                consume()
                return parseUnary()
            }
            if (t is Token.Op && t.ch == '-') {
                consume()
                return parseUnary().negate()
            }
            return parsePower()
        }

        private fun parsePower(): BigDecimal {
            val base = parsePostfix()
            val t = peek()
            if (t is Token.Op && t.ch == '^') {
                consume()
                val exponent = parseUnary()
                return MathFunctions.power(base, exponent)
            }
            return base
        }

        private fun parsePostfix(): BigDecimal {
            var value = parsePrimary()
            while (true) {
                when (peek()) {
                    Token.Factorial -> { consume(); value = MathFunctions.factorial(value) }
                    Token.Percent -> { consume(); value = MathFunctions.percentOf(value) }
                    Token.Square -> { consume(); value = MathFunctions.power(value, BigDecimal.valueOf(2)) }
                    Token.Cube -> { consume(); value = MathFunctions.power(value, BigDecimal.valueOf(3)) }
                    else -> break
                }
            }
            return value
        }

        private fun parsePrimary(): BigDecimal {
            val t = peek() ?: throw MathEvalException(MathError.SYNTAX)
            return when (t) {
                is Token.Number -> { consume(); t.value }
                Token.LParen -> {
                    consume()
                    val v = parseExpression()
                    if (peek() == Token.RParen) consume()
                    v
                }
                is Token.Ident -> {
                    consume()
                    parseIdent(t.name)
                }
                else -> throw MathEvalException(MathError.SYNTAX)
            }
        }

        private fun parseIdent(name: String): BigDecimal =
            when (name) {
                "pi" -> MathFunctions.PI_BD
                "e" -> MathFunctions.E_BD
                "phi" -> MathFunctions.PHI_BD
                "ans" -> ansValue
                "x" -> xValue ?: throw MathEvalException(MathError.SYNTAX)
                "y" -> yValue ?: throw MathEvalException(MathError.SYNTAX)
                "z" -> zValue ?: throw MathEvalException(MathError.SYNTAX)
                "u" -> uValue ?: throw MathEvalException(MathError.SYNTAX)
                "v" -> vValue ?: throw MathEvalException(MathError.SYNTAX)
                "log" -> {
                    if (peek() == Token.LParen) {
                        consume()
                        val first = parseExpression()
                        if (peek() == Token.Comma) {
                            consume()
                            val second = parseExpression()
                            if (peek() == Token.RParen) consume()
                            // log(base; value)
                            val base = first.toDouble()
                            val value = second.toDouble()
                            if (base <= 0.0 || base == 1.0 || value <= 0.0) throw MathEvalException(MathError.DOMAIN)
                            val rawLog = kotlin.math.ln(value) / kotlin.math.ln(base)
                            val roundedLog = kotlin.math.round(rawLog)
                            val cleanLog = if (kotlin.math.abs(rawLog - roundedLog) < 1e-12) roundedLog else rawLog
                            MathFunctions.toDecimal(cleanLog)
                        } else {
                            if (peek() == Token.RParen) consume()
                            MathFunctions.applyUnary("log10", first, angleMode)
                        }
                    } else {
                        val arg = parsePower()
                        MathFunctions.applyUnary("log10", arg, angleMode)
                    }
                }
                in SINGLE_ARG_FUNCTIONS -> {
                    val arg = if (peek() == Token.LParen) {
                        consume()
                        val v = parseExpression()
                        if (peek() == Token.RParen) consume()
                        v
                    } else {
                        parsePower()
                    }
                    when (name) {
                        "tg" -> MathFunctions.applyUnary("tan", arg, angleMode)
                        "cot", "ctg" -> MathFunctions.divide(BigDecimal.ONE, MathFunctions.applyUnary("tan", arg, angleMode))
                        "arcsin" -> MathFunctions.applyUnary("asin", arg, angleMode)
                        "arccos" -> MathFunctions.applyUnary("acos", arg, angleMode)
                        "atg", "arctan", "arctg" -> MathFunctions.applyUnary("atan", arg, angleMode)
                        "acot", "arccot", "actg", "arcctg" -> {
                            val halfPi = if (angleMode == AngleMode.DEG) BigDecimal.valueOf(90)
                            else MathFunctions.PI_BD.divide(BigDecimal.valueOf(2), MathFunctions.CONTEXT)
                            halfPi.subtract(MathFunctions.applyUnary("atan", arg, angleMode), MathFunctions.CONTEXT)
                        }
                        "arcsinh" -> MathFunctions.applyUnary("asinh", arg, angleMode)
                        "arccosh" -> MathFunctions.applyUnary("acosh", arg, angleMode)
                        "arctanh" -> MathFunctions.applyUnary("atanh", arg, angleMode)
                        else -> MathFunctions.applyUnary(name, arg, angleMode)
                    }
                }
                in TWO_ARG_FUNCTIONS -> {
                    if (peek() != Token.LParen) throw MathEvalException(MathError.SYNTAX)
                    consume()
                    val a = parseExpression()
                    if (peek() != Token.Comma) throw MathEvalException(MathError.SYNTAX)
                    consume()
                    val b = parseExpression()
                    if (peek() == Token.RParen) consume()
                    applyTwoArg(name, a, b)
                }
                else -> throw MathEvalException(MathError.SYNTAX)
            }

        private fun applyTwoArg(name: String, a: BigDecimal, b: BigDecimal): BigDecimal =
            when (name) {
                "ncr" -> MathFunctions.nCr(a, b)
                "npr" -> MathFunctions.nPr(a, b)
                "mod" -> MathFunctions.modulo(a, b)
                "pow" -> MathFunctions.power(a, b)
                "gcd" -> {
                    val ia = runCatching { a.stripTrailingZeros().longValueExact() }.getOrElse { throw MathEvalException(MathError.DOMAIN) }
                    val ib = runCatching { b.stripTrailingZeros().longValueExact() }.getOrElse { throw MathEvalException(MathError.DOMAIN) }
                    BigDecimal.valueOf(gcd(kotlin.math.abs(ia), kotlin.math.abs(ib)))
                }
                "lcm" -> {
                    val ia = runCatching { a.stripTrailingZeros().longValueExact() }.getOrElse { throw MathEvalException(MathError.DOMAIN) }
                    val ib = runCatching { b.stripTrailingZeros().longValueExact() }.getOrElse { throw MathEvalException(MathError.DOMAIN) }
                    if (ia == 0L || ib == 0L) BigDecimal.ZERO
                    else BigDecimal.valueOf(kotlin.math.abs(ia / gcd(kotlin.math.abs(ia), kotlin.math.abs(ib)) * ib))
                }
                else -> throw MathEvalException(MathError.SYNTAX)
            }

        private fun gcd(a: Long, b: Long): Long = if (b == 0L) a else gcd(b, a % b)
    }
}
