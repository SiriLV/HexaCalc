package com.hexacalc.app.math

import java.math.BigDecimal

enum class AngleMode {
    DEG,
    RAD,
}

enum class DecimalSeparator(val char: Char) {
    DOT('.'),
    COMMA(','),
}

enum class MathError {
    EMPTY,
    SYNTAX,
    DIVIDE_BY_ZERO,
    OVERFLOW,
    DOMAIN,
}

sealed interface MathResult {
    data class Value(
        val numeric: BigDecimal,
        val formatted: String,
        val rawPlain: String,
    ) : MathResult

    data class Failure(val error: MathError) : MathResult
}
