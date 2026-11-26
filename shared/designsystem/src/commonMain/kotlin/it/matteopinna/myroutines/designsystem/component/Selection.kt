package it.matteopinna.myroutines.designsystem.component

/**
 * Multi-select state of a list (spec §11): which ids are picked and whether selection mode is on.
 * Immutable, so a ViewModel can keep it in a StateFlow. Mode ends when the last item is unpicked.
 */
data class Selection(
    val ids: Set<String> = emptySet(),
    val active: Boolean = false,
) {
    val count: Int get() = ids.size

    fun isSelected(id: String): Boolean = id in ids

    /** Turns the mode on with nothing picked yet (the "Seleziona" button). */
    fun enter(): Selection = copy(active = true)

    fun toggle(id: String): Selection {
        val next = if (id in ids) ids - id else ids + id
        return Selection(next, active = next.isNotEmpty())
    }

    fun selectAll(all: Collection<String>): Selection = Selection(all.toSet(), active = all.isNotEmpty())

    /** Drops ids that are no longer in the list (deleted or filtered out meanwhile). */
    fun retainOnly(visible: Set<String>): Selection {
        val kept = ids.filterTo(mutableSetOf()) { it in visible }
        return if (kept.size == ids.size) this else Selection(kept, active = active && kept.isNotEmpty())
    }

    companion object {
        val NONE = Selection()
    }
}
