package it.matteopinna.myroutines.designsystem.component

/**
 * The widths of the options of a segmented switch, row by row, so that no label is ever cut. [minimums] are
 * the widths of the bare labels and [padding] the room each one likes to have around: on a narrow screen
 * that room shrinks first, and only then the options go to a second row.
 */
internal fun pillRows(
    minimums: List<Int>,
    padding: Int,
    gap: Int,
    available: Int,
    stretch: Boolean,
): List<List<Int>> {
    if (minimums.isEmpty()) return emptyList()
    val gaps = gap * (minimums.size - 1)
    val room = available - gaps
    val natural = minimums.map { it + padding }
    return when {
        stretch && minimums.all { it <= room / minimums.size } -> listOf(minimums.map { room / minimums.size })
        natural.sum() <= room -> listOf(if (stretch) natural.sharing(room) else natural)
        minimums.sum() <= room -> listOf(minimums.sharing(room))
        else -> wrapped(minimums, gap, available).map { row -> row.sharing(available - gap * (row.size - 1)) }
    }
}

/** Splits what is left of [room] evenly. */
private fun List<Int>.sharing(room: Int): List<Int> {
    val extra = (room - sum()).coerceAtLeast(0) / size
    return map { it + extra }
}

private fun wrapped(minimums: List<Int>, gap: Int, available: Int): List<List<Int>> {
    val rows = mutableListOf(mutableListOf<Int>())
    minimums.forEach { width ->
        val row = rows.last()
        if (row.isNotEmpty() && row.sum() + gap * row.size + width > available) {
            rows += mutableListOf(width.coerceAtMost(available))
        } else {
            row += width.coerceAtMost(available)
        }
    }
    return rows
}
