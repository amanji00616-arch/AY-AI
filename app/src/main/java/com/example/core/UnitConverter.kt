package com.example.core

import java.math.BigDecimal
import java.math.RoundingMode

enum class UnitCategory(val label: String, val units: List<UnitDef>) {
    LENGTH(
        "Length",
        listOf(
            UnitDef("m", "Meters (m)", 1.0),
            UnitDef("km", "Kilometers (km)", 1000.0),
            UnitDef("cm", "Centimeters (cm)", 0.01),
            UnitDef("mm", "Millimeters (mm)", 0.001),
            UnitDef("mi", "Miles (mi)", 1609.344),
            UnitDef("ft", "Feet (ft)", 0.3048),
            UnitDef("in", "Inches (in)", 0.0254)
        )
    ),
    WEIGHT(
        "Weight",
        listOf(
            UnitDef("kg", "Kilograms (kg)", 1.0),
            UnitDef("g", "Grams (g)", 0.001),
            UnitDef("mg", "Milligrams (mg)", 0.000001),
            UnitDef("lb", "Pounds (lb)", 0.45359237),
            UnitDef("oz", "Ounces (oz)", 0.028349523)
        )
    ),
    TEMPERATURE(
        "Temp",
        listOf(
            UnitDef("C", "Celsius (°C)", 1.0),
            UnitDef("F", "Fahrenheit (°F)", 1.0),
            UnitDef("K", "Kelvin (K)", 1.0)
        )
    ),
    DATA(
        "Data",
        listOf(
            UnitDef("MB", "Megabytes (MB)", 1024.0 * 1024.0),
            UnitDef("KB", "Kilobytes (KB)", 1024.0),
            UnitDef("B", "Bytes (B)", 1.0),
            UnitDef("GB", "Gigabytes (GB)", 1024.0 * 1024.0 * 1024.0),
            UnitDef("TB", "Terabytes (TB)", 1024.0 * 1024.0 * 1024.0 * 1024.0)
        )
    ),
    TIME(
        "Time",
        listOf(
            UnitDef("min", "Minutes", 60.0),
            UnitDef("s", "Seconds", 1.0),
            UnitDef("hr", "Hours", 3600.0),
            UnitDef("day", "Days", 86400.0)
        )
    ),
    SPEED(
        "Speed",
        listOf(
            UnitDef("kmh", "km/h", 1.0 / 3.6),
            UnitDef("ms", "m/s", 1.0),
            UnitDef("mph", "mph", 0.44704)
        )
    )
}

data class UnitDef(
    val code: String,
    val label: String,
    val toBaseFactor: Double
)

object UnitConverter {
    fun convert(
        category: UnitCategory,
        value: Double,
        fromCode: String,
        toCode: String
    ): Double? {
        if (value.isNaN() || value.isInfinite()) return null
        if (fromCode == toCode) return value

        if (category == UnitCategory.TEMPERATURE) {
            val celsius = when (fromCode) {
                "C" -> value
                "F" -> (value - 32.0) * 5.0 / 9.0
                "K" -> value - 273.15
                else -> return null
            }
            return when (toCode) {
                "C" -> celsius
                "F" -> celsius * 9.0 / 5.0 + 32.0
                "K" -> celsius + 273.15
                else -> null
            }
        }

        val from = category.units.firstOrNull { it.code == fromCode } ?: return null
        val to = category.units.firstOrNull { it.code == toCode } ?: return null
        val baseValue = value * from.toBaseFactor
        return baseValue / to.toBaseFactor
    }

    fun format(value: Double): String {
        val cleaned = if (kotlin.math.abs(value) < 1e-12) 0.0 else value
        return try {
            BigDecimal.valueOf(cleaned)
                .setScale(6, RoundingMode.HALF_UP)
                .stripTrailingZeros()
                .toPlainString()
        } catch (_: Exception) {
            String.format("%.4g", cleaned)
        }
    }
}
