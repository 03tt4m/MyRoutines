package it.matteopinna.myroutines.feature.calendar.presentation.settings

import it.matteopinna.myroutines.core.calendar.CalendarLabel
import it.matteopinna.myroutines.core.calendar.CalendarLabelPalette

private const val OPAQUE = 0xFF000000.toInt()
private const val RGB = 0xFFFFFF
private const val RGB_DIGITS = 6
private const val HEX = 16

/** A colour without a name: one of the calendar's labels ([index]) or one still free in the palette. */
internal data class UnnamedColor(
    val color: Int,
    val index: Int?,
)

/** The labels that have a name, with their place in the calendar's list, filtered by [query]. */
internal fun namedLabels(labels: List<CalendarLabel>, query: String = ""): List<IndexedValue<CalendarLabel>> =
    labels
        .withIndex()
        .filter { it.value.name.isNotBlank() && it.value.name.contains(query.trim(), ignoreCase = true) }

/** The calendar's own unnamed labels first, then the palette colours no label uses. */
internal fun unnamedColors(labels: List<CalendarLabel>): List<UnnamedColor> {
    val own = labels.withIndex().filter { it.value.name.isBlank() }.map { UnnamedColor(it.value.color, it.index) }
    val used = labels.mapTo(mutableSetOf()) { it.color }
    return own + CalendarLabelPalette.colors.filterNot { it in used }.map { UnnamedColor(it, null) }
}

internal fun colorCode(color: Int): String = "#" + (color and RGB).toString(HEX).padStart(RGB_DIGITS, '0').uppercase()

/** "#1A73E8" or "1a73e8" as an opaque colour; null while it is not a whole code. */
internal fun parseColorCode(text: String): Int? {
    val digits = text.trim().removePrefix("#")
    if (digits.length != RGB_DIGITS || digits.any { it.digitToIntOrNull(HEX) == null }) return null
    return OPAQUE or digits.toInt(HEX)
}
