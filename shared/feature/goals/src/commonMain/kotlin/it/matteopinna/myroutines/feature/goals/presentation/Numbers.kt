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

private const val CLOCK_MINUTES = 60

/** "0:30" or "-1:15" as minutes; null for anything else. */
fun parseClock(text: String): Double? {
    val match = Regex("""(-?)(\d{1,5}):([0-5]\d)""").matchEntire(text.trim()) ?: return null
    val (sign, hours, minutes) = match.destructured
    val total = hours.toInt() * CLOCK_MINUTES + minutes.toInt()
    return (if (sign.isEmpty()) total else -total).toDouble()
}

/** Minutes as "h:mm". */
fun formatClock(minutes: Double): String {
    val total = abs(minutes.roundToLong())
    val sign = if (minutes.roundToLong() < 0) "-" else ""
    return "$sign${total / CLOCK_MINUTES}:" + (total % CLOCK_MINUTES).toString().padStart(2, '0')
}
