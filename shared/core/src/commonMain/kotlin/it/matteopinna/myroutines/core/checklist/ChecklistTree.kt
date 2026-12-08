package it.matteopinna.myroutines.core.checklist

/** Where one checklist entry sits: under [parentId], inside [section] ("" is the part without a title). */
data class ChecklistPlace(
    val id: String,
    val parentId: String?,
    val section: String,
)

/** An entry as it is shown: [depth] 0 is a first level entry. */
data class ChecklistRow(
    val place: ChecklistPlace,
    val depth: Int,
)

/**
 * The levels and sections of a checklist, built from the entries in their stored order. An entry whose parent
 * is gone, is in another section or leads back to itself counts as first level, so nothing is ever hidden.
 */
class ChecklistTree(
    stored: List<ChecklistPlace>,
) {
    private val places: List<ChecklistPlace> = repair(stored)
    private val children: Map<String?, List<ChecklistPlace>> = places.groupBy { it.parentId }

    /** The entries in the order they are shown: section by section, each parent before its children. */
    val rows: List<ChecklistRow> =
        buildList {
            val roots = children[null].orEmpty()
            val sections = roots.map { it.section }.distinct().sortedBy { it.isNotEmpty() }
            sections.forEach { section ->
                roots.filter { it.section == section }.forEach { addBranch(it, 0) }
            }
        }

    val sections: List<String> = rows.map { it.place.section }.distinct()

    private fun MutableList<ChecklistRow>.addBranch(place: ChecklistPlace, depth: Int) {
        add(ChecklistRow(place, depth))
        children[place.id].orEmpty().forEach { addBranch(it, depth + 1) }
    }

    fun descendants(id: String): List<String> =
        children[id].orEmpty().flatMap { listOf(it.id) + descendants(it.id) }

    /** Makes the entry a child of the one just above it at the same level. Null when there is none. */
    fun indent(id: String): List<ChecklistPlace>? {
        val place = find(id) ?: return null
        val siblings = siblings(place)
        val above = siblings.getOrNull(siblings.indexOfFirst { it.id == id } - 1) ?: return null
        return rearrange(id) { rest, branch ->
            val moved = branch.first().copy(parentId = above.id)
            insertAfter(rest, above.id, listOf(moved) + branch.drop(1))
        }
    }

    /** Brings the entry one level up, right after the former parent. Null on a first level entry. */
    fun outdent(id: String): List<ChecklistPlace>? {
        val parent = find(find(id)?.parentId ?: return null) ?: return null
        return rearrange(id) { rest, branch ->
            val moved = branch.first().copy(parentId = parent.parentId)
            insertAfter(rest, parent.id, listOf(moved) + branch.drop(1))
        }
    }

    /** Swaps the entry with the one [offset] places away at the same level. */
    fun shift(id: String, offset: Int): List<ChecklistPlace>? {
        val place = find(id) ?: return null
        val siblings = siblings(place)
        val target = siblings.getOrNull(siblings.indexOfFirst { it.id == id } + offset) ?: return null
        return drop(id, target.id)
    }

    /**
     * Drops the entry (with its children) on [targetId]: it takes that entry's level and section, after it
     * when moving down and before it when moving up. Null when nothing would change.
     */
    fun drop(id: String, targetId: String): List<ChecklistPlace>? {
        val target = find(targetId) ?: return null
        if (id == targetId || targetId in descendants(id)) return null
        val down = indexOf(id) < indexOf(targetId)
        return rearrange(id) { rest, branch ->
            val moved = branch.first().copy(parentId = target.parentId, section = target.section)
            val block = listOf(moved) + branch.drop(1).map { it.copy(section = target.section) }
            if (down) insertAfter(rest, targetId, block) else insertBefore(rest, targetId, block)
        }
    }

    /** Moves the entry and its children to the end of [section], at the first level. */
    fun moveToSection(id: String, section: String): List<ChecklistPlace>? {
        if (find(id) == null) return null
        return rearrange(id) { rest, branch ->
            val moved = branch.first().copy(parentId = null, section = section.trim())
            rest + moved + branch.drop(1).map { it.copy(section = section.trim()) }
        }
    }

    fun renameSection(from: String, to: String): List<ChecklistPlace> =
        rows.map { (place) -> if (place.section == from) place.copy(section = to.trim()) else place }

    private fun find(id: String): ChecklistPlace? = places.firstOrNull { it.id == id }

    private fun indexOf(id: String): Int = rows.indexOfFirst { it.place.id == id }

    private fun siblings(place: ChecklistPlace): List<ChecklistPlace> =
        rows.map { it.place }.filter { it.parentId == place.parentId && it.section == place.section }

    private fun rearrange(
        id: String,
        change: (rest: List<ChecklistPlace>, branch: List<ChecklistPlace>) -> List<ChecklistPlace>,
    ): List<ChecklistPlace> {
        val branchIds = (listOf(id) + descendants(id)).toSet()
        val (branch, rest) = rows.map { it.place }.partition { it.id in branchIds }
        return change(rest, branch)
    }

    private fun insertBefore(
        list: List<ChecklistPlace>,
        id: String,
        block: List<ChecklistPlace>,
    ): List<ChecklistPlace> {
        val at = list.indexOfFirst { it.id == id }
        return list.subList(0, at) + block + list.subList(at, list.size)
    }

    /** After [id] and everything under it. */
    private fun insertAfter(
        list: List<ChecklistPlace>,
        id: String,
        block: List<ChecklistPlace>,
    ): List<ChecklistPlace> {
        val under = descendants(id).toSet()
        var at = list.indexOfFirst { it.id == id } + 1
        while (at < list.size && list[at].id in under) at++
        return list.subList(0, at) + block + list.subList(at, list.size)
    }

    private fun repair(stored: List<ChecklistPlace>): List<ChecklistPlace> {
        val byId = stored.associateBy { it.id }
        return stored.map { place ->
            val parent = place.parentId?.let(byId::get)
            val valid = parent != null && parent.section == place.section && !loops(place, byId)
            if (valid) place else place.copy(parentId = null)
        }
    }

    private fun loops(place: ChecklistPlace, byId: Map<String, ChecklistPlace>): Boolean {
        val seen = mutableSetOf(place.id)
        var next = place.parentId
        while (next != null) {
            if (!seen.add(next)) return true
            next = byId[next]?.parentId
        }
        return false
    }
}
