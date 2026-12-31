package com.hexacalc.app.ui.tools.converter

import androidx.annotation.StringRes
import com.hexacalc.app.R

enum class UnitCategory(@param:StringRes val titleRes: Int) {
    LENGTH(R.string.unit_cat_length),
    AREA(R.string.unit_cat_area),
    VOLUME(R.string.unit_cat_volume),
    MASS(R.string.unit_cat_mass),
    TEMPERATURE(R.string.unit_cat_temperature),
    SPEED(R.string.unit_cat_speed),
    TIME(R.string.unit_cat_time),
    DATA(R.string.unit_cat_data),
    PRESSURE(R.string.unit_cat_pressure),
    ENERGY(R.string.unit_cat_energy),
    POWER(R.string.unit_cat_power),
    FORCE(R.string.unit_cat_force),
    ANGLE(R.string.unit_cat_angle),
    FREQUENCY(R.string.unit_cat_frequency),
    FUEL(R.string.unit_cat_fuel),
    TORQUE(R.string.unit_cat_torque),
}

data class UnitDef(
    val id: String,
    val category: UnitCategory,
    val symbol: String,
    @param:StringRes val nameRes: Int,
    /** Linear scale relative to the category base SI unit. Unused for non-linear categories. */
    val toBaseFactor: Double = 1.0,
)

object UnitCatalog {
    val all: List<UnitDef> = listOf(
        // Length (base: m)
        UnitDef("m", UnitCategory.LENGTH, "m", R.string.unit_m, 1.0),
        UnitDef("km", UnitCategory.LENGTH, "km", R.string.unit_km, 1000.0),
        UnitDef("cm", UnitCategory.LENGTH, "cm", R.string.unit_cm, 0.01),
        UnitDef("mm", UnitCategory.LENGTH, "mm", R.string.unit_mm, 0.001),
        UnitDef("um", UnitCategory.LENGTH, "µm", R.string.unit_um, 1e-6),
        UnitDef("nm", UnitCategory.LENGTH, "nm", R.string.unit_nm, 1e-9),
        UnitDef("in", UnitCategory.LENGTH, "in", R.string.unit_in, 0.0254),
        UnitDef("ft", UnitCategory.LENGTH, "ft", R.string.unit_ft, 0.3048),
        UnitDef("yd", UnitCategory.LENGTH, "yd", R.string.unit_yd, 0.9144),
        UnitDef("mi", UnitCategory.LENGTH, "mi", R.string.unit_mi, 1609.344),
        UnitDef("nmi", UnitCategory.LENGTH, "nmi", R.string.unit_nmi, 1852.0),

        // Area (base: m²)
        UnitDef("m2", UnitCategory.AREA, "m²", R.string.unit_m2, 1.0),
        UnitDef("km2", UnitCategory.AREA, "km²", R.string.unit_km2, 1e6),
        UnitDef("cm2", UnitCategory.AREA, "cm²", R.string.unit_cm2, 1e-4),
        UnitDef("mm2", UnitCategory.AREA, "mm²", R.string.unit_mm2, 1e-6),
        UnitDef("ha", UnitCategory.AREA, "ha", R.string.unit_ha, 10_000.0),
        UnitDef("a", UnitCategory.AREA, "a", R.string.unit_are, 100.0),
        UnitDef("acre", UnitCategory.AREA, "ac", R.string.unit_acre, 4046.8564224),
        UnitDef("ft2", UnitCategory.AREA, "ft²", R.string.unit_ft2, 0.09290304),
        UnitDef("in2", UnitCategory.AREA, "in²", R.string.unit_in2, 0.00064516),

        // Volume (base: L)
        UnitDef("L", UnitCategory.VOLUME, "L", R.string.unit_l, 1.0),
        UnitDef("mL", UnitCategory.VOLUME, "mL", R.string.unit_ml, 0.001),
        UnitDef("m3", UnitCategory.VOLUME, "m³", R.string.unit_m3, 1000.0),
        UnitDef("cm3", UnitCategory.VOLUME, "cm³", R.string.unit_cm3, 0.001),
        UnitDef("gal_us", UnitCategory.VOLUME, "gal (US)", R.string.unit_gal_us, 3.785411784),
        UnitDef("gal_uk", UnitCategory.VOLUME, "gal (UK)", R.string.unit_gal_uk, 4.54609),
        UnitDef("qt_us", UnitCategory.VOLUME, "qt", R.string.unit_qt, 0.946352946),
        UnitDef("pt_us", UnitCategory.VOLUME, "pt", R.string.unit_pt, 0.473176473),
        UnitDef("floz_us", UnitCategory.VOLUME, "fl oz", R.string.unit_floz, 0.0295735295625),
        UnitDef("cup", UnitCategory.VOLUME, "cup", R.string.unit_cup, 0.2365882365),
        UnitDef("tbsp", UnitCategory.VOLUME, "tbsp", R.string.unit_tbsp, 0.01478676478125),
        UnitDef("tsp", UnitCategory.VOLUME, "tsp", R.string.unit_tsp, 0.00492892159375),

        // Mass (base: kg)
        UnitDef("kg", UnitCategory.MASS, "kg", R.string.unit_kg, 1.0),
        UnitDef("g", UnitCategory.MASS, "g", R.string.unit_g, 0.001),
        UnitDef("mg", UnitCategory.MASS, "mg", R.string.unit_mg, 1e-6),
        UnitDef("ug", UnitCategory.MASS, "µg", R.string.unit_ug, 1e-9),
        UnitDef("t", UnitCategory.MASS, "t", R.string.unit_t, 1000.0),
        UnitDef("lb", UnitCategory.MASS, "lb", R.string.unit_lb, 0.45359237),
        UnitDef("oz", UnitCategory.MASS, "oz", R.string.unit_oz, 0.028349523125),
        UnitDef("st", UnitCategory.MASS, "st", R.string.unit_st, 6.35029318),
        UnitDef("ct", UnitCategory.MASS, "ct", R.string.unit_ct, 0.0002),

        // Temperature (non-linear; base: K)
        UnitDef("C", UnitCategory.TEMPERATURE, "°C", R.string.unit_c),
        UnitDef("F", UnitCategory.TEMPERATURE, "°F", R.string.unit_f),
        UnitDef("K", UnitCategory.TEMPERATURE, "K", R.string.unit_k),
        UnitDef("R", UnitCategory.TEMPERATURE, "°R", R.string.unit_r),

        // Speed (base: m/s)
        UnitDef("mps", UnitCategory.SPEED, "m/s", R.string.unit_mps, 1.0),
        UnitDef("kmh", UnitCategory.SPEED, "km/h", R.string.unit_kmh, 1.0 / 3.6),
        UnitDef("mph", UnitCategory.SPEED, "mph", R.string.unit_mph, 0.44704),
        UnitDef("kn", UnitCategory.SPEED, "kn", R.string.unit_kn, 1852.0 / 3600.0),
        UnitDef("fps", UnitCategory.SPEED, "ft/s", R.string.unit_fps, 0.3048),
        UnitDef("mach", UnitCategory.SPEED, "Mach", R.string.unit_mach, 343.0),

        // Time (base: s)
        UnitDef("s", UnitCategory.TIME, "s", R.string.unit_s, 1.0),
        UnitDef("ms", UnitCategory.TIME, "ms", R.string.unit_ms, 0.001),
        UnitDef("us", UnitCategory.TIME, "µs", R.string.unit_us, 1e-6),
        UnitDef("ns", UnitCategory.TIME, "ns", R.string.unit_ns, 1e-9),
        UnitDef("min", UnitCategory.TIME, "min", R.string.unit_min, 60.0),
        UnitDef("h", UnitCategory.TIME, "h", R.string.unit_h, 3600.0),
        UnitDef("day", UnitCategory.TIME, "d", R.string.unit_day, 86_400.0),
        UnitDef("wk", UnitCategory.TIME, "wk", R.string.unit_wk, 604_800.0),
        UnitDef("mo", UnitCategory.TIME, "mo", R.string.unit_mo, 2_629_746.0),
        UnitDef("yr", UnitCategory.TIME, "yr", R.string.unit_yr, 31_556_952.0),

        // Data (base: byte)
        UnitDef("B", UnitCategory.DATA, "B", R.string.unit_byte, 1.0),
        UnitDef("bit", UnitCategory.DATA, "bit", R.string.unit_bit, 0.125),
        UnitDef("KB", UnitCategory.DATA, "KB", R.string.unit_kb, 1e3),
        UnitDef("MB", UnitCategory.DATA, "MB", R.string.unit_mb, 1e6),
        UnitDef("GB", UnitCategory.DATA, "GB", R.string.unit_gb, 1e9),
        UnitDef("TB", UnitCategory.DATA, "TB", R.string.unit_tb, 1e12),
        UnitDef("PB", UnitCategory.DATA, "PB", R.string.unit_pb, 1e15),
        UnitDef("KiB", UnitCategory.DATA, "KiB", R.string.unit_kib, 1024.0),
        UnitDef("MiB", UnitCategory.DATA, "MiB", R.string.unit_mib, 1024.0 * 1024.0),
        UnitDef("GiB", UnitCategory.DATA, "GiB", R.string.unit_gib, 1024.0 * 1024.0 * 1024.0),
        UnitDef("TiB", UnitCategory.DATA, "TiB", R.string.unit_tib, 1024.0 * 1024.0 * 1024.0 * 1024.0),

        // Pressure (base: Pa)
        UnitDef("Pa", UnitCategory.PRESSURE, "Pa", R.string.unit_pa, 1.0),
        UnitDef("kPa", UnitCategory.PRESSURE, "kPa", R.string.unit_kpa, 1000.0),
        UnitDef("MPa", UnitCategory.PRESSURE, "MPa", R.string.unit_mpa, 1e6),
        UnitDef("bar", UnitCategory.PRESSURE, "bar", R.string.unit_bar, 1e5),
        UnitDef("atm", UnitCategory.PRESSURE, "atm", R.string.unit_atm, 101_325.0),
        UnitDef("mmHg", UnitCategory.PRESSURE, "mmHg", R.string.unit_mmhg, 133.322387415),
        UnitDef("psi", UnitCategory.PRESSURE, "psi", R.string.unit_psi, 6894.757293168),

        // Energy (base: J)
        UnitDef("J", UnitCategory.ENERGY, "J", R.string.unit_j, 1.0),
        UnitDef("kJ", UnitCategory.ENERGY, "kJ", R.string.unit_kj, 1000.0),
        UnitDef("MJ", UnitCategory.ENERGY, "MJ", R.string.unit_mj, 1e6),
        UnitDef("cal", UnitCategory.ENERGY, "cal", R.string.unit_cal, 4.184),
        UnitDef("kcal", UnitCategory.ENERGY, "kcal", R.string.unit_kcal, 4184.0),
        UnitDef("Wh", UnitCategory.ENERGY, "Wh", R.string.unit_wh, 3600.0),
        UnitDef("kWh", UnitCategory.ENERGY, "kWh", R.string.unit_kwh, 3.6e6),
        UnitDef("eV", UnitCategory.ENERGY, "eV", R.string.unit_ev, 1.602176634e-19),
        UnitDef("BTU", UnitCategory.ENERGY, "BTU", R.string.unit_btu, 1055.05585262),

        // Power (base: W)
        UnitDef("W", UnitCategory.POWER, "W", R.string.unit_w, 1.0),
        UnitDef("mW", UnitCategory.POWER, "mW", R.string.unit_mw, 0.001),
        UnitDef("kW", UnitCategory.POWER, "kW", R.string.unit_kw, 1000.0),
        UnitDef("MW", UnitCategory.POWER, "MW", R.string.unit_megaw, 1e6),
        UnitDef("hp", UnitCategory.POWER, "hp", R.string.unit_hp, 745.69987158227),
        UnitDef("ps", UnitCategory.POWER, "PS", R.string.unit_ps, 735.49875),

        // Force (base: N)
        UnitDef("N", UnitCategory.FORCE, "N", R.string.unit_n, 1.0),
        UnitDef("kN", UnitCategory.FORCE, "kN", R.string.unit_kn_force, 1000.0),
        UnitDef("kgf", UnitCategory.FORCE, "kgf", R.string.unit_kgf, 9.80665),
        UnitDef("lbf", UnitCategory.FORCE, "lbf", R.string.unit_lbf, 4.4482216152605),
        UnitDef("dyn", UnitCategory.FORCE, "dyn", R.string.unit_dyn, 1e-5),

        // Angle (base: deg)
        UnitDef("deg", UnitCategory.ANGLE, "°", R.string.unit_deg, 1.0),
        UnitDef("rad", UnitCategory.ANGLE, "rad", R.string.unit_rad, 180.0 / Math.PI),
        UnitDef("grad", UnitCategory.ANGLE, "gon", R.string.unit_grad, 0.9),
        UnitDef("arcmin", UnitCategory.ANGLE, "′", R.string.unit_arcmin, 1.0 / 60.0),
        UnitDef("arcsec", UnitCategory.ANGLE, "″", R.string.unit_arcsec, 1.0 / 3600.0),
        UnitDef("turn", UnitCategory.ANGLE, "turn", R.string.unit_turn, 360.0),

        // Frequency (base: Hz)
        UnitDef("Hz", UnitCategory.FREQUENCY, "Hz", R.string.unit_hz, 1.0),
        UnitDef("kHz", UnitCategory.FREQUENCY, "kHz", R.string.unit_khz, 1e3),
        UnitDef("MHz", UnitCategory.FREQUENCY, "MHz", R.string.unit_mhz, 1e6),
        UnitDef("GHz", UnitCategory.FREQUENCY, "GHz", R.string.unit_ghz, 1e9),
        UnitDef("rpm", UnitCategory.FREQUENCY, "rpm", R.string.unit_rpm, 1.0 / 60.0),

        // Fuel economy (non-linear; base: km/L)
        UnitDef("l100km", UnitCategory.FUEL, "L/100km", R.string.unit_l100km),
        UnitDef("kml", UnitCategory.FUEL, "km/L", R.string.unit_kml),
        UnitDef("mpg_us", UnitCategory.FUEL, "mpg (US)", R.string.unit_mpg_us),
        UnitDef("mpg_uk", UnitCategory.FUEL, "mpg (UK)", R.string.unit_mpg_uk),

        // Torque (base: N·m)
        UnitDef("Nm", UnitCategory.TORQUE, "N·m", R.string.unit_nm_torque, 1.0),
        UnitDef("kNm", UnitCategory.TORQUE, "kN·m", R.string.unit_knm, 1000.0),
        UnitDef("kgfm", UnitCategory.TORQUE, "kgf·m", R.string.unit_kgfm, 9.80665),
        UnitDef("lbft", UnitCategory.TORQUE, "lbf·ft", R.string.unit_lbft, 1.3558179483314),
        UnitDef("lbin", UnitCategory.TORQUE, "lbf·in", R.string.unit_lbin, 0.1129848290276),
    )

    private val byId = all.associateBy { it.id }

    fun findById(id: String): UnitDef? = byId[id]

    fun byCategory(category: UnitCategory): List<UnitDef> = all.filter { it.category == category }

    fun convert(value: Double, from: UnitDef, to: UnitDef): Double? {
        if (!value.isFinite() || from.category != to.category) return null
        if (from.id == to.id) return value
        return when (from.category) {
            UnitCategory.TEMPERATURE -> convertTemperature(value, from.id, to.id)
            UnitCategory.FUEL -> convertFuel(value, from.id, to.id)
            else -> {
                val base = value * from.toBaseFactor
                (base / to.toBaseFactor).takeIf { it.isFinite() }
            }
        }
    }

    private fun convertTemperature(value: Double, from: String, to: String): Double? {
        val kelvin = when (from) {
            "C" -> value + 273.15
            "F" -> (value - 32.0) * 5.0 / 9.0 + 273.15
            "K" -> value
            "R" -> value * 5.0 / 9.0
            else -> return null
        }
        val out = when (to) {
            "C" -> kelvin - 273.15
            "F" -> (kelvin - 273.15) * 9.0 / 5.0 + 32.0
            "K" -> kelvin
            "R" -> kelvin * 9.0 / 5.0
            else -> return null
        }
        return out.takeIf { it.isFinite() }
    }

    private fun convertFuel(value: Double, from: String, to: String): Double? {
        if (value <= 0.0) return null
        val kmPerLiter = when (from) {
            "kml" -> value
            "l100km" -> 100.0 / value
            "mpg_us" -> value * 1.609344 / 3.785411784
            "mpg_uk" -> value * 1.609344 / 4.54609
            else -> return null
        }
        if (kmPerLiter <= 0.0 || !kmPerLiter.isFinite()) return null
        val out = when (to) {
            "kml" -> kmPerLiter
            "l100km" -> 100.0 / kmPerLiter
            "mpg_us" -> kmPerLiter * 3.785411784 / 1.609344
            "mpg_uk" -> kmPerLiter * 4.54609 / 1.609344
            else -> return null
        }
        return out.takeIf { it.isFinite() }
    }
}
