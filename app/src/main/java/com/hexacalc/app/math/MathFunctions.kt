package com.hexacalc.app.math

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.acosh
import kotlin.math.asin
import kotlin.math.asinh
import kotlin.math.atan
import kotlin.math.atanh
import kotlin.math.cbrt
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.cosh
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.sin
import kotlin.math.sinh
import kotlin.math.tan
import kotlin.math.tanh

internal class MathEvalException(val error: MathError) : RuntimeException(error.name)

internal object MathFunctions {
    val CONTEXT: MathContext = MathContext.DECIMAL128
    val MAX_EXPONENT_ABS = 1000
    val MAX_FACTORIAL = 170
    val PI_BD: BigDecimal = BigDecimal("3.141592653589793238462643383279503")
    val E_BD: BigDecimal = BigDecimal("2.718281828459045235360287471352662")
    val PHI_BD: BigDecimal = BigDecimal("1.618033988749894848204586834365638")
    private val HUNDRED = BigDecimal("100")
    private val ZERO_EPS = 1e-12

    fun toDecimal(value: Double): BigDecimal {
        if (value.isNaN()) throw MathEvalException(MathError.DOMAIN)
        if (value.isInfinite()) throw MathEvalException(MathError.OVERFLOW)
        val clean = if (abs(value) < 1e-14) 0.0 else value
        return runCatching { BigDecimal.valueOf(clean).round(CONTEXT) }
            .getOrElse { throw MathEvalException(MathError.OVERFLOW) }
    }

    fun percentOf(value: BigDecimal): BigDecimal = value.divide(HUNDRED, CONTEXT)

    fun divide(a: BigDecimal, b: BigDecimal): BigDecimal {
        if (b.compareTo(BigDecimal.ZERO) == 0) throw MathEvalException(MathError.DIVIDE_BY_ZERO)
        return runCatching { a.divide(b, CONTEXT) }
            .getOrElse { throw MathEvalException(MathError.OVERFLOW) }
    }

    fun modulo(a: BigDecimal, b: BigDecimal): BigDecimal {
        if (b.compareTo(BigDecimal.ZERO) == 0) throw MathEvalException(MathError.DIVIDE_BY_ZERO)
        return a.remainder(b, CONTEXT)
    }

    fun power(base: BigDecimal, expVal: BigDecimal): BigDecimal {
        val exactInt = exactIntOrNull(expVal)
        if (exactInt != null && abs(exactInt) <= MAX_EXPONENT_ABS) {
            if (base.compareTo(BigDecimal.ZERO) == 0 && exactInt < 0) {
                throw MathEvalException(MathError.DIVIDE_BY_ZERO)
            }
            if (base.compareTo(BigDecimal.ZERO) == 0 && exactInt == 0) {
                return BigDecimal.ONE
            }
            return runCatching { base.pow(exactInt, CONTEXT) }
                .getOrElse { throw MathEvalException(MathError.OVERFLOW) }
        }
        val b = base.toDouble()
        val e = expVal.toDouble()
        if (b == 0.0 && e < 0.0) throw MathEvalException(MathError.DIVIDE_BY_ZERO)
        if (b < 0.0 && e != floor(e)) throw MathEvalException(MathError.DOMAIN)
        val result = b.pow(e)
        return toDecimal(result)
    }

    fun sqrtBd(x: BigDecimal): BigDecimal {
        if (x.signum() < 0) throw MathEvalException(MathError.DOMAIN)
        if (x.signum() == 0) return BigDecimal.ZERO
        return if (x.abs() < BigDecimal("1e300") && x.abs() > BigDecimal("1e-300")) {
            newtonSqrt(x)
        } else {
            toDecimal(kotlin.math.sqrt(x.toDouble()))
        }
    }

    private fun newtonSqrt(value: BigDecimal): BigDecimal {
        val scaleCtx = MathContext(34, RoundingMode.HALF_EVEN)
        val initial = kotlin.math.sqrt(value.toDouble())
        if (!initial.isFinite() || initial == 0.0) return toDecimal(initial)
        var x = BigDecimal.valueOf(initial)
        val two = BigDecimal.valueOf(2)
        repeat(8) {
            x = x.add(value.divide(x, scaleCtx), scaleCtx).divide(two, scaleCtx)
        }
        return x.round(CONTEXT)
    }

    fun factorial(x: BigDecimal): BigDecimal {
        val n = exactIntOrNull(x) ?: throw MathEvalException(MathError.DOMAIN)
        if (n < 0) throw MathEvalException(MathError.DOMAIN)
        if (n > MAX_FACTORIAL) throw MathEvalException(MathError.OVERFLOW)
        var acc = BigDecimal.ONE
        for (i in 2..n) {
            acc = acc.multiply(BigDecimal.valueOf(i.toLong()), CONTEXT)
        }
        return acc
    }

    fun nCr(nBd: BigDecimal, kBd: BigDecimal): BigDecimal {
        val n = exactIntOrNull(nBd) ?: throw MathEvalException(MathError.DOMAIN)
        val k = exactIntOrNull(kBd) ?: throw MathEvalException(MathError.DOMAIN)
        if (n < 0 || k < 0 || k > n) throw MathEvalException(MathError.DOMAIN)
        if (n > 1000) throw MathEvalException(MathError.OVERFLOW)
        val r = minOf(k, n - k)
        var result = BigDecimal.ONE
        for (i in 1..r) {
            result = result.multiply(BigDecimal.valueOf((n - r + i).toLong()))
                .divide(BigDecimal.valueOf(i.toLong()), CONTEXT)
        }
        return result.round(CONTEXT)
    }

    fun nPr(nBd: BigDecimal, kBd: BigDecimal): BigDecimal {
        val n = exactIntOrNull(nBd) ?: throw MathEvalException(MathError.DOMAIN)
        val k = exactIntOrNull(kBd) ?: throw MathEvalException(MathError.DOMAIN)
        if (n < 0 || k < 0 || k > n) throw MathEvalException(MathError.DOMAIN)
        if (n > 170 && k > 100) throw MathEvalException(MathError.OVERFLOW)
        var result = BigDecimal.ONE
        for (i in 0 until k) {
            result = result.multiply(BigDecimal.valueOf((n - i).toLong()), CONTEXT)
            if (result.precision() - result.scale() > 300) throw MathEvalException(MathError.OVERFLOW)
        }
        return result
    }

    fun applyUnary(name: String, x: BigDecimal, angleMode: AngleMode): BigDecimal {
        val d = x.toDouble()
        return when (name) {
            "sin" -> cleanTrig(sin(toRadians(d, angleMode)))
            "cos" -> cleanTrig(cos(toRadians(d, angleMode)))
            "tan" -> {
                val c = cos(toRadians(d, angleMode))
                if (abs(c) < ZERO_EPS) throw MathEvalException(MathError.DOMAIN)
                cleanTrig(tan(toRadians(d, angleMode)))
            }
            "asin" -> {
                if (d < -1.0 || d > 1.0) throw MathEvalException(MathError.DOMAIN)
                toDecimal(fromRadians(asin(d), angleMode))
            }
            "acos" -> {
                if (d < -1.0 || d > 1.0) throw MathEvalException(MathError.DOMAIN)
                toDecimal(fromRadians(acos(d), angleMode))
            }
            "atan" -> toDecimal(fromRadians(atan(d), angleMode))
            "sinh" -> toDecimal(sinh(d))
            "cosh" -> toDecimal(cosh(d))
            "tanh" -> toDecimal(tanh(d))
            "asinh" -> toDecimal(asinh(d))
            "acosh" -> {
                if (d < 1.0) throw MathEvalException(MathError.DOMAIN)
                toDecimal(acosh(d))
            }
            "atanh" -> {
                if (d <= -1.0 || d >= 1.0) throw MathEvalException(MathError.DOMAIN)
                toDecimal(atanh(d))
            }
            "ln" -> {
                if (d <= 0.0) throw MathEvalException(MathError.DOMAIN)
                toDecimal(ln(d))
            }
            "log", "log10" -> {
                if (d <= 0.0) throw MathEvalException(MathError.DOMAIN)
                toDecimal(log10(d))
            }
            "log2" -> {
                if (d <= 0.0) throw MathEvalException(MathError.DOMAIN)
                val raw = ln(d) / ln(2.0)
                val rounded = round(raw)
                toDecimal(if (abs(raw - rounded) < 1e-12) rounded else raw)
            }
            "exp" -> toDecimal(exp(d))
            "sqrt" -> sqrtBd(x)
            "cbrt" -> toDecimal(cbrt(d))
            "abs" -> x.abs()
            "floor" -> x.setScale(0, RoundingMode.FLOOR)
            "ceil" -> x.setScale(0, RoundingMode.CEILING)
            "round" -> x.setScale(0, RoundingMode.HALF_UP)
            "fact" -> factorial(x)
            else -> throw MathEvalException(MathError.SYNTAX)
        }
    }

    private fun toRadians(value: Double, mode: AngleMode): Double =
        if (mode == AngleMode.DEG) value * PI / 180.0 else value

    private fun fromRadians(value: Double, mode: AngleMode): Double =
        if (mode == AngleMode.DEG) value * 180.0 / PI else value

    private fun cleanTrig(v: Double): BigDecimal {
        if (!v.isFinite()) throw MathEvalException(MathError.DOMAIN)
        return when {
            abs(v) < ZERO_EPS -> BigDecimal.ZERO
            abs(v - 1.0) < ZERO_EPS -> BigDecimal.ONE
            abs(v + 1.0) < ZERO_EPS -> BigDecimal.ONE.negate()
            else -> toDecimal(v)
        }
    }

    private fun exactIntOrNull(value: BigDecimal): Int? =
        runCatching { value.stripTrailingZeros().intValueExact() }.getOrNull()
}
