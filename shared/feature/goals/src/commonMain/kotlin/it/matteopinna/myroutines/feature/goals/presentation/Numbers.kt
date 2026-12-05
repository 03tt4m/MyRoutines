package it.matteopinna.myroutines.feature.goals.presentation

import kotlin.math.abs
import kotlin.math.roundToLong

private const val DECIMAL_BASE = 10

/** "12", "12,5", "0,25": at most [decimals] decimals, Italian comma, no trailing zeros. */
fun formatNumber(value: Double, decimals: Int = 1): String {
    var factor = 1L
    repeat(decimals) { factor *= DECIMAL_BASE }
    val scaled = (abs(value) * factor).roundToLong()
    val whole = scaled / factor
    val fraction = (scaled % factor).toString().padStart(decimals, '0').trimEnd('0')
    val sign = if (value < 0 && scaled != 0L) "-" else ""
    return if (fraction.isEmpty()) "$sign$whole" else "$sign$whole,$fraction"
}

/** Reads "1,5" or "1.5"; null for anything that is not a number. */
fun parseNumber(text: String): Double? =
    text
        .trim()
        .replace(',', '.')
        .takeIf { it.isNotEmpty() }
        ?.toDoubleOrNull()
        ?.takeIf { !it.isNaN() && !it.isInfinite() }
