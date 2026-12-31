package com.hexacalc.app.math

import java.math.BigDecimal
import java.math.BigInteger
import kotlin.math.abs

/** Exact rational number reduced by gcd with strictly positive denominator. */
data class Rational(val num: BigInteger, val den: BigInteger = BigInteger.ONE) {
    init {
        require(den.signum() != 0)
    }

    val isZero: Boolean get() = num.signum() == 0
    val isOne: Boolean get() = num == BigInteger.ONE && den == BigInteger.ONE
    val isInteger: Boolean get() = den == BigInteger.ONE

    operator fun plus(other: Rational): Rational = of(num * other.den + other.num * den, den * other.den)
    operator fun minus(other: Rational): Rational = of(num * other.den - other.num * den, den * other.den)
    operator fun times(other: Rational): Rational = of(num * other.num, den * other.den)
    operator fun div(other: Rational): Rational = of(num * other.den, den * other.num)
    operator fun unaryMinus(): Rational = Rational(num.negate(), den)
    fun toDouble(): Double = num.toDouble() / den.toDouble()

    companion object {
        val ZERO = Rational(BigInteger.ZERO)
        val ONE = Rational(BigInteger.ONE)

        fun of(n: Long, d: Long = 1L): Rational = of(BigInteger.valueOf(n), BigInteger.valueOf(d))

        fun of(n: BigInteger, d: BigInteger): Rational {
            if (n.signum() == 0) return ZERO
            val sn = if (d.signum() < 0) n.negate() else n
            val sd = d.abs()
            val g = sn.gcd(sd)
            return Rational(sn / g, sd / g)
        }

        fun fromBigDecimal(bd: BigDecimal): Rational? {
            val s = bd.stripTrailingZeros()
            if (s.precision() > 14 || abs(s.scale()) > 12) return null
            val scale = s.scale()
            return if (scale <= 0) {
                of(s.unscaledValue().multiply(BigInteger.TEN.pow(-scale)), BigInteger.ONE)
            } else {
                of(s.unscaledValue(), BigInteger.TEN.pow(scale))
            }
        }
    }
}

/** Exact linear combination of square-free square roots: Σ coeff_i * √radicand_i. */
class ExactValue private constructor(val terms: Map<Long, Rational>) {
    val isZero: Boolean get() = terms.isEmpty()
    val isRational: Boolean get() = terms.isEmpty() || (terms.size == 1 && terms.containsKey(1L))
    val isInteger: Boolean get() = isZero || (isRational && terms.getValue(1L).isInteger)

    fun asRational(): Rational? = when {
        isZero -> Rational.ZERO
        isRational -> terms.getValue(1L)
        else -> null
    }

    operator fun unaryMinus(): ExactValue = ExactValue(terms.mapValues { -it.value })

    operator fun plus(other: ExactValue): ExactValue? {
        val next = terms.toMutableMap()
        other.terms.forEach { (rad, c) ->
            val sum = (next[rad] ?: Rational.ZERO) + c
            if (sum.isZero) next.remove(rad) else next[rad] = sum
        }
        return if (next.size <= 6 && !tooLarge(next)) ExactValue(next) else null
    }

    operator fun minus(other: ExactValue): ExactValue? = plus(-other)

    operator fun times(other: ExactValue): ExactValue? {
        val next = mutableMapOf<Long, Rational>()
        for ((r1, c1) in terms) {
            for ((r2, c2) in other.terms) {
                val (outer, sqFree) = simplifySqrtProduct(r1, r2) ?: return null
                val coeff = c1 * c2 * Rational.of(outer)
                val sum = (next[sqFree] ?: Rational.ZERO) + coeff
                if (sum.isZero) next.remove(sqFree) else next[sqFree] = sum
            }
        }
        return if (next.size <= 6 && !tooLarge(next)) ExactValue(next) else null
    }

    fun divideBy(other: ExactValue): ExactValue? {
        if (other.isZero) return null
        // Supports dividing by rational or single-term radical (a * √r) via rationalization
        if (other.terms.size == 1) {
            val (r, c) = other.terms.entries.first()
            val inv = ofTerm(r, Rational.ONE / (c * Rational.of(r)))
            return this * inv
        }
        // Supports simple binomial denominator (a + b√r) via conjugate multiplication
        if (other.terms.size == 2 && other.terms.containsKey(1L)) {
            val a = other.terms.getValue(1L)
            val radEntry = other.terms.entries.first { it.key != 1L }
            val r = radEntry.key
            val b = radEntry.value
            val denom = a * a - b * b * Rational.of(r)
            if (denom.isZero) return null
            val conj = ExactValue(mapOf(1L to a, r to -b))
            val num = this * conj ?: return null
            return num * ofRational(Rational.ONE / denom)
        }
        return null
    }

    fun powInt(exp: Int): ExactValue? {
        if (exp == 0) return ONE
        if (exp < 0) return ONE.divideBy(powInt(-exp) ?: return null)
        if (exp > 16) return null
        var acc = ONE
        repeat(exp) {
            acc = (acc * this) ?: return null
        }
        return acc
    }

    fun sqrt(): ExactValue? {
        val rat = asRational() ?: return null
        if (rat.num.signum() < 0) return null
        if (rat.isZero) return ZERO
        if (rat.num.bitLength() > 48 || rat.den.bitLength() > 48) return null
        val nLong = rat.num.toLong()
        val dLong = rat.den.toLong()
        // √(n/d) = √(n*d) / d
        val prod = runCatching { Math.multiplyExact(nLong, dLong) }.getOrNull() ?: return null
        val (outer, sqFree) = factorSquare(prod) ?: return null
        return ofTerm(sqFree, Rational.of(BigInteger.valueOf(outer), BigInteger.valueOf(dLong)))
    }

    fun format(unicodeMinus: Boolean = true): String {
        if (isZero) return "0"
        val sorted = terms.entries.sortedWith(compareBy<Map.Entry<Long, Rational>> { it.key != 1L }.thenBy { it.key })
        val sb = StringBuilder()
        sorted.forEachIndexed { idx, (rad, c) ->
            val neg = c.num.signum() < 0
            val absC = Rational(c.num.abs(), c.den)
            if (idx == 0) {
                if (neg) sb.append(if (unicodeMinus) '−' else '-')
            } else {
                sb.append(if (neg) (if (unicodeMinus) " − " else " - ") else " + ")
            }
            sb.append(formatTerm(absC, rad))
        }
        return sb.toString()
    }

    private fun formatTerm(c: Rational, rad: Long): String {
        if (rad == 1L) {
            return if (c.isInteger) c.num.toString() else "${c.num}/${c.den}"
        }
        val numStr = when {
            c.num == BigInteger.ONE -> "√$rad"
            else -> "${c.num}√$rad"
        }
        return if (c.isInteger) numStr else "$numStr/${c.den}"
    }

    private fun tooLarge(m: Map<Long, Rational>): Boolean =
        m.values.any { it.num.bitLength() > 44 || it.den.bitLength() > 44 }

    companion object {
        val ZERO = ExactValue(emptyMap())
        val ONE = ExactValue(mapOf(1L to Rational.ONE))

        fun ofRational(r: Rational): ExactValue =
            if (r.isZero) ZERO else ExactValue(mapOf(1L to r))

        fun ofTerm(radicand: Long, coeff: Rational): ExactValue =
            if (coeff.isZero) ZERO else ExactValue(mapOf(radicand to coeff))

        private fun gcdLong(a: Long, b: Long): Long {
            var x = abs(a)
            var y = abs(b)
            while (y != 0L) {
                val t = x % y
                x = y
                y = t
            }
            return x
        }

        private fun simplifySqrtProduct(r1: Long, r2: Long): Pair<Long, Long>? {
            val g = gcdLong(r1, r2)
            val prod = runCatching { Math.multiplyExact(r1 / g, r2 / g) }.getOrNull() ?: return null
            val (o2, sf) = factorSquare(prod) ?: return null
            val outer = runCatching { Math.multiplyExact(g, o2) }.getOrNull() ?: return null
            return outer to sf
        }

        fun factorSquare(value: Long): Pair<Long, Long>? {
            if (value < 0L) return null
            if (value == 0L) return 0L to 1L
            if (value > 1_000_000_000_000L) return null
            var remaining = value
            var outer = 1L
            var sqFree = 1L
            var d = 2L
            while (d * d <= remaining && d <= 200_000L) {
                var exp = 0
                while (remaining % d == 0L) {
                    remaining /= d
                    exp++
                }
                repeat(exp / 2) { outer *= d }
                if (exp % 2 == 1) sqFree *= d
                d = if (d == 2L) 3L else d + 2L
            }
            if (remaining > 1L) sqFree *= remaining
            return outer to sqFree
        }
    }
}

object ExactMathEvaluator {
    fun evaluateExact(
        expression: String,
        angleMode: AngleMode = AngleMode.DEG,
        ansExact: ExactValue? = null,
    ): String? {
        val cleaned = MathEngine.normalizeExpression(expression)
        if (cleaned.isEmpty()) return null
        val exact = runCatching {
            val tokens = MathEngine.tokenizeForExact(cleaned)
            val parser = ExactParser(tokens, angleMode, ansExact)
            val value = parser.parseExpression() ?: return null
            if (!parser.isAtEnd()) return null
            value
        }.getOrNull() ?: return null
        // Skip trivial plain integers/simple finite numbers without radical or fraction bar
        if (exact.isInteger) return null
        val formatted = exact.format(unicodeMinus = true)
        return if ('/' in formatted || '√' in formatted) formatted else null
    }

    private class ExactParser(
        private val tokens: List<ExactToken>,
        private val angleMode: AngleMode,
        private val ansExact: ExactValue?,
    ) {
        private var pos = 0
        fun isAtEnd(): Boolean = pos >= tokens.size
        private fun peek(): ExactToken? = tokens.getOrNull(pos)
        private fun consume(): ExactToken = tokens[pos++]

        fun parseExpression(): ExactValue? {
            var left = parseTerm() ?: return null
            while (true) {
                val t = peek()
                if (t is ExactToken.Op && (t.ch == '+' || t.ch == '-')) {
                    consume()
                    val right = parseTerm() ?: return null
                    left = if (t.ch == '+') (left + right) ?: return null else (left - right) ?: return null
                } else break
            }
            return left
        }

        private fun parseTerm(): ExactValue? {
            var left = parseUnary() ?: return null
            while (true) {
                val t = peek()
                when {
                    t is ExactToken.Op && (t.ch == '*' || t.ch == '/') -> {
                        consume()
                        val right = parseUnary() ?: return null
                        left = if (t.ch == '*') (left * right) ?: return null else left.divideBy(right) ?: return null
                    }
                    t is ExactToken.LParen || t is ExactToken.Number || (t is ExactToken.Ident && t.name != "mod") -> {
                        val right = parsePower() ?: return null
                        left = (left * right) ?: return null
                    }
                    else -> break
                }
            }
            return left
        }

        private fun parseUnary(): ExactValue? {
            val t = peek()
            if (t is ExactToken.Op && t.ch == '+') { consume(); return parseUnary() }
            if (t is ExactToken.Op && t.ch == '-') { consume(); return parseUnary()?.unaryMinus() }
            return parsePower()
        }

        private fun parsePower(): ExactValue? {
            val base = parsePostfix() ?: return null
            val t = peek()
            if (t is ExactToken.Op && t.ch == '^') {
                consume()
                val exp = parseUnary() ?: return null
                val r = exp.asRational() ?: return null
                return when {
                    r.isInteger -> base.powInt(r.num.toInt())
                    r.den == BigInteger.valueOf(2) && r.num.abs() <= BigInteger.valueOf(5) -> {
                        val sq = base.sqrt() ?: return null
                        sq.powInt(r.num.toInt())
                    }
                    else -> null
                }
            }
            return base
        }

        private fun parsePostfix(): ExactValue? {
            var value = parsePrimary() ?: return null
            while (true) {
                when (peek()) {
                    ExactToken.Square -> { consume(); value = value.powInt(2) ?: return null }
                    ExactToken.Cube -> { consume(); value = value.powInt(3) ?: return null }
                    ExactToken.Percent -> { consume(); value = (value * ExactValue.ofRational(Rational.of(1, 100))) ?: return null }
                    else -> break
                }
            }
            return value
        }

        private fun parsePrimary(): ExactValue? {
            val t = peek() ?: return null
            return when (t) {
                is ExactToken.Number -> {
                    consume()
                    val r = Rational.fromBigDecimal(t.value) ?: return null
                    ExactValue.ofRational(r)
                }
                ExactToken.LParen -> {
                    consume()
                    val v = parseExpression() ?: return null
                    if (peek() == ExactToken.RParen) consume()
                    v
                }
                is ExactToken.Ident -> {
                    consume()
                    parseIdent(t.name)
                }
                else -> null
            }
        }

        private fun parseIdent(name: String): ExactValue? {
            return when (name) {
                "sqrt" -> {
                    val arg = parseArg() ?: return null
                    arg.sqrt()
                }
                "sin" -> exactTrig("sin", parseArg() ?: return null)
                "cos" -> exactTrig("cos", parseArg() ?: return null)
                "tan", "tg" -> exactTrig("tan", parseArg() ?: return null)
                "cot", "ctg" -> exactTrig("tan", parseArg() ?: return null)?.let { ExactValue.ONE.divideBy(it) }
                "ans" -> ansExact
                "log", "log10" -> null
                else -> null
            }
        }

        private fun parseArg(): ExactValue? =
            if (peek() == ExactToken.LParen) {
                consume()
                val v = parseExpression() ?: return null
                if (peek() == ExactToken.RParen) consume()
                v
            } else {
                parsePower()
            }

        private fun exactTrig(fn: String, arg: ExactValue): ExactValue? {
            if (angleMode != AngleMode.DEG || !arg.isInteger) return null
            val raw = arg.asRational()!!.num.remainder(BigInteger.valueOf(360)).toInt()
            val deg = ((raw % 360) + 360) % 360
            return when (fn) {
                "sin" -> sinDegExact(deg)
                "cos" -> sinDegExact((deg + 90) % 360)
                "tan" -> {
                    val s = sinDegExact(deg) ?: return null
                    val c = sinDegExact((deg + 90) % 360) ?: return null
                    s.divideBy(c)
                }
                else -> null
            }
        }

        private fun sinDegExact(deg: Int): ExactValue? = when (deg) {
            0, 180 -> ExactValue.ZERO
            90 -> ExactValue.ONE
            270 -> -ExactValue.ONE
            30, 150 -> ExactValue.ofRational(Rational.of(1, 2))
            210, 330 -> ExactValue.ofRational(Rational.of(-1, 2))
            45, 135 -> ExactValue.ofTerm(2L, Rational.of(1, 2))
            225, 315 -> ExactValue.ofTerm(2L, Rational.of(-1, 2))
            60, 120 -> ExactValue.ofTerm(3L, Rational.of(1, 2))
            240, 300 -> ExactValue.ofTerm(3L, Rational.of(-1, 2))
            else -> null
        }
    }
}

sealed interface ExactToken {
    data class Number(val value: BigDecimal) : ExactToken
    data class Ident(val name: String) : ExactToken
    data class Op(val ch: Char) : ExactToken
    data object LParen : ExactToken
    data object RParen : ExactToken
    data object Comma : ExactToken
    data object Percent : ExactToken
    data object Square : ExactToken
    data object Cube : ExactToken
}
