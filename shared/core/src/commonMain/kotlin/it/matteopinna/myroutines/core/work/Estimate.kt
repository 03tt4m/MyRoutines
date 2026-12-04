package it.matteopinna.myroutines.core.work

import kotlin.math.roundToInt

/**
 * How long a task is expected to take (ADR 0019): the fixed estimate wins; without it, the middle of the
 * range, or its only end when just one is set. Null when nothing was estimated.
 */
fun expectedMinutes(fixed: Int?, min: Int?, max: Int?): Int? =
    fixed ?: listOfNotNull(min, max).takeIf { it.isNotEmpty() }?.average()?.roundToInt()
