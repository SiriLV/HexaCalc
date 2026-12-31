package com.hexacalc.app.ui.tools.resistor

import androidx.compose.ui.graphics.Color
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

enum class ResistorBandColor(
    val color: Color,
    val digit: Int? = null,
    val multiplier: Double? = null,
    val tolerancePct: Double? = null,
    val tempCoeffPpm: Int? = null,
    val nameEn: String,
    val nameRu: String,
) {
    BLACK(Color(0xFF1F1F1F), 0, 1.0, null, 250, "Black", "Чёрный"),
    BROWN(Color(0xFF794825), 1, 10.0, 1.0, 100, "Brown", "Коричневый"),
    RED(Color(0xFFD32F2F), 2, 100.0, 2.0, 50, "Red", "Красный"),
    ORANGE(Color(0xFFF57C00), 3, 1_000.0, null, 15, "Orange", "Оранжевый"),
    YELLOW(Color(0xFFFBC02D), 4, 10_000.0, null, 25, "Yellow", "Жёлтый"),
    GREEN(Color(0xFF388E3C), 5, 100_000.0, 0.5, 20, "Green", "Зелёный"),
    BLUE(Color(0xFF1976D2), 6, 1_000_000.0, 0.25, 10, "Blue", "Синий"),
    VIOLET(Color(0xFF7B1FA2), 7, 10_000_000.0, 0.1, 5, "Violet", "Фиолетовый"),
    GRAY(Color(0xFF757575), 8, 100_000_000.0, 0.05, 1, "Gray", "Серый"),
    WHITE(Color(0xFFF5F5F5), 9, 1_000_000_000.0, null, null, "White", "Белый"),
    GOLD(Color(0xFFD4AF37), null, 0.1, 5.0, null, "Gold", "Золотой"),
    SILVER(Color(0xFFBDBDBD), null, 0.01, 10.0, null, "Silver", "Серебряный"),
}

data class ResistorDecoded(
    val ohms: Double,
    val tolerancePct: Double,
    val minOhms: Double,
    val maxOhms: Double,
    val tempCoeffPpm: Int?,
)

object ResistorMath {
    val digitColors = ResistorBandColor.entries.filter { it.digit != null }
    val firstDigitColors = digitColors.filter { it.digit != 0 }
    val multiplierColors = ResistorBandColor.entries.filter { it.multiplier != null }
    val toleranceColors = ResistorBandColor.entries.filter { it.tolerancePct != null }
    val tempColors = ResistorBandColor.entries.filter { it.tempCoeffPpm != null }

    fun decode(
        bandCount: Int,
        b1: ResistorBandColor,
        b2: ResistorBandColor,
        b3: ResistorBandColor,
        mul: ResistorBandColor,
        tol: ResistorBandColor,
        tc: ResistorBandColor? = null,
    ): ResistorDecoded? {
        val d1 = b1.digit ?: return null
        val d2 = b2.digit ?: return null
        val m = mul.multiplier ?: return null
        val t = tol.tolerancePct ?: return null
        val sig = if (bandCount == 4) {
            (d1 * 10 + d2).toDouble()
        } else {
            val d3 = b3.digit ?: return null
            (d1 * 100 + d2 * 10 + d3).toDouble()
        }
        val ohms = sig * m
        return ResistorDecoded(
            ohms = ohms,
            tolerancePct = t,
            minOhms = ohms * (1.0 - t / 100.0),
            maxOhms = ohms * (1.0 + t / 100.0),
            tempCoeffPpm = if (bandCount == 6) tc?.tempCoeffPpm else null,
        )
    }

    /** Encodes a positive resistance in ohms into 4- or 5-band colors. */
    fun encode(ohms: Double, bandCount: Int): List<ResistorBandColor>? {
        if (!ohms.isFinite() || ohms <= 0.0) return null
        val digits = if (bandCount == 4) 2 else 3
        val exp = floor(log10(ohms)).toInt()
        val mulPower = exp - (digits - 1)
        val scaled = kotlin.math.round(ohms / 10.0.pow(mulPower)).toInt()
        val maxScaled = 10.0.pow(digits).toInt()
        val normScaled: Int
        val normMulPower: Int
        if (scaled >= maxScaled) {
            normScaled = scaled / 10
            normMulPower = mulPower + 1
        } else {
            normScaled = scaled
            normMulPower = mulPower
        }
        val mulColor = multiplierColors.minByOrNull { kotlin.math.abs(log10(it.multiplier!!) - normMulPower) } ?: return null
        val str = normScaled.toString().padStart(digits, '0')
        val c1 = digitColors.firstOrNull { it.digit == str[0].digitToInt() } ?: return null
        val c2 = digitColors.firstOrNull { it.digit == str[1].digitToInt() } ?: return null
        val c3 = if (digits == 3) digitColors.firstOrNull { it.digit == str[2].digitToInt() } ?: return null else ResistorBandColor.BLACK
        return listOf(c1, c2, c3, mulColor, ResistorBandColor.BROWN)
    }

    fun formatOhms(ohms: Double): String = when {
        ohms >= 1e9 -> "${cleanNum(ohms / 1e9)} GΩ"
        ohms >= 1e6 -> "${cleanNum(ohms / 1e6)} MΩ"
        ohms >= 1e3 -> "${cleanNum(ohms / 1e3)} kΩ"
        else -> "${cleanNum(ohms)} Ω"
    }

    private fun cleanNum(v: Double): String {
        val s = String.format(java.util.Locale.US, "%.3f", v).trimEnd('0').trimEnd('.')
        return s.ifEmpty { "0" }
    }
}
