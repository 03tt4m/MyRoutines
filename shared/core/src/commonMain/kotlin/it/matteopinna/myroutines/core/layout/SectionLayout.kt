package it.matteopinna.myroutines.core.layout

/**
 * Order of a page's blocks plus the ones the user switched off (modular pages, spec §9-§11).
 * Stored as enum names: renaming a label never loses the choice.
 */
data class SectionLayout<T : Enum<T>>(
    val order: List<T>,
    val hidden: Set<T> = emptySet(),
) {
    val visible: List<T> get() = order.filter { it !in hidden }

    fun toggled(section: T): SectionLayout<T> =
        copy(hidden = if (section in hidden) hidden - section else hidden + section)

    /** Moves [section] one place up ([delta] < 0) or down; stays put at the edges. */
    fun moved(section: T, delta: Int): SectionLayout<T> {
        val from = order.indexOf(section)
        val to = (from + delta).coerceIn(0, order.lastIndex)
        if (from < 0 || from == to) return this
        return copy(order = order.toMutableList().apply { add(to, removeAt(from)) })
    }

    /** Whether this is [defaultOrder] with exactly [hiddenSet] switched off: how a preset is recognised. */
    fun matches(defaultOrder: List<T>, hiddenSet: Set<T>): Boolean = order == defaultOrder && hidden == hiddenSet

    fun encodeOrder(): String = order.joinToString(SEPARATOR) { it.name }

    fun encodeHidden(): String = hidden.sortedBy { it.ordinal }.joinToString(SEPARATOR) { it.name }

    companion object {
        private const val SEPARATOR = ","

        /** Unknown names are ignored; entries missing from the stored order (added later) go last. */
        fun <T : Enum<T>> decode(all: List<T>, order: String?, hidden: String?): SectionLayout<T> =
            SectionLayout(
                order = (order.names(all) + all).distinct(),
                hidden = hidden.names(all).toSet(),
            )

        private fun <T : Enum<T>> String?.names(all: List<T>): List<T> =
            this
                ?.split(SEPARATOR)
                ?.mapNotNull { name -> all.firstOrNull { it.name == name.trim() } }
                .orEmpty()
    }
}
