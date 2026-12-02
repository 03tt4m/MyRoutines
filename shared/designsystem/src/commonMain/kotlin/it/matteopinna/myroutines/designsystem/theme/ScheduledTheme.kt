package it.matteopinna.myroutines.designsystem.theme

/** Minutes in a day. */
const val MINUTES_PER_DAY = 24 * 60

private fun normalizeMinute(minute: Int): Int = ((minute % MINUTES_PER_DAY) + MINUTES_PER_DAY) % MINUTES_PER_DAY

/**
 * Whether the "Programmato" theme is dark at [minuteOfDay] (minutes from midnight), given the light
 * window [lightFrom]..[lightTo] (minutes from midnight): light from [lightFrom] inclusive to [lightTo]
 * exclusive, dark outside it. When the window wraps past midnight (from > to) the light spans the two
 * edges; when from == to there is no light window, so it is dark all day.
 */
fun isDarkAt(
    minuteOfDay: Int,
    lightFrom: Int,
    lightTo: Int,
): Boolean {
    val minute = normalizeMinute(minuteOfDay)
    val from = normalizeMinute(lightFrom)
    val to = normalizeMinute(lightTo)
    if (from == to) return true
    val light =
        if (from < to) {
            minute in from until to
        } else {
            minute >= from || minute < to
        }
    return !light
}

/**
 * Minutes from [now] (minutes from midnight) until the next light/dark boundary, in 1..[MINUTES_PER_DAY].
 * With no window (from == to) the whole day is a single period.
 */
fun minutesUntilBoundary(
    now: Int,
    lightFrom: Int,
    lightTo: Int,
): Int {
    val from = normalizeMinute(lightFrom)
    val to = normalizeMinute(lightTo)
    if (from == to) return MINUTES_PER_DAY
    val current = normalizeMinute(now)
    val candidates = listOf(from, to).map { (it - current + MINUTES_PER_DAY) % MINUTES_PER_DAY }.filter { it > 0 }
    return candidates.minOrNull() ?: MINUTES_PER_DAY
}
