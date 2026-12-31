package com.hexacalc.app.ui.tools.bodymass

enum class Sex { MALE, FEMALE }

enum class BmiCategory {
    UNDERWEIGHT, NORMAL, OVERWEIGHT, OBESE_1, OBESE_2, OBESE_3
}

enum class ActivityLevel(val factor: Double) {
    SEDENTARY(1.2),
    LIGHT(1.375),
    MODERATE(1.55),
    ACTIVE(1.725),
    EXTRA(1.9),
}

data class BodyMassSummary(
    val bmi: Double,
    val category: BmiCategory,
    val healthyMinKg: Double,
    val healthyMaxKg: Double,
    val bmr: Double,
    val tdee: Double,
)

object BodyMassMath {
    fun calculate(
        weightKg: Double,
        heightCm: Double,
        ageYears: Int,
        sex: Sex,
        activity: ActivityLevel,
    ): BodyMassSummary? {
        if (weightKg <= 0.0 || heightCm <= 0.0 || ageYears <= 0) return null
        val hM = heightCm / 100.0
        val bmi = weightKg / (hM * hM)
        val category = when {
            bmi < 18.5 -> BmiCategory.UNDERWEIGHT
            bmi < 25.0 -> BmiCategory.NORMAL
            bmi < 30.0 -> BmiCategory.OVERWEIGHT
            bmi < 35.0 -> BmiCategory.OBESE_1
            bmi < 40.0 -> BmiCategory.OBESE_2
            else -> BmiCategory.OBESE_3
        }
        val bmrBase = 10.0 * weightKg + 6.25 * heightCm - 5.0 * ageYears
        val bmr = if (sex == Sex.MALE) bmrBase + 5.0 else bmrBase - 161.0
        return BodyMassSummary(
            bmi = bmi,
            category = category,
            healthyMinKg = 18.5 * hM * hM,
            healthyMaxKg = 24.9 * hM * hM,
            bmr = bmr,
            tdee = bmr * activity.factor,
        )
    }
}
