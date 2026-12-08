package it.matteopinna.myroutines.feature.calendar.domain

import kotlinx.datetime.LocalDate

/**
 * Places overlapping timed items side by side: returns, for each item, its column and the number of
 * columns of its group of overlapping items.
 */
fun layoutColumns(items: List<CalendarItem>, day: LocalDate): Map<String, Pair<Int, Int>> {
    val sorted = items.sortedWith(compareBy({ it.minutesOn(day).first }, { -it.minutesOn(day).last }))
    val result = mutableMapOf<String, Pair<Int, Int>>()
    val group = mutableListOf<Pair<CalendarItem, Int>>()
    val columnEnds = mutableListOf<Int>()
    var groupEnd = -1

    fun closeGroup() {
        group.forEach { (item, column) -> result[item.key] = column to columnEnds.size }
        group.clear()
        columnEnds.clear()
    }

    sorted.forEach { item ->
        val range = item.minutesOn(day)
        // Very short items still take some room, so they do not hide under the next one.
        val end = maxOf(range.last, range.first + MIN_VISIBLE_MINUTES)
        if (range.first >= groupEnd) closeGroup()
        val free = columnEnds.indexOfFirst { it <= range.first }
        val column =
            if (free >= 0) {
                columnEnds[free] = end
                free
            } else {
                columnEnds += end
                columnEnds.lastIndex
            }
        group += item to column
        groupEnd = maxOf(groupEnd, end)
    }
    closeGroup()
    return result
}

const val MIN_VISIBLE_MINUTES = 20
