package it.matteopinna.myroutines.feature.tasks.domain

/**
 * What the Tasks list is showing: view, project or tag filter, context and energy, schedule and
 * effort, grouping and layout.
 * A saved view (spec §3 "Custom saved views") is a [ListSetup] with a name.
 */
data class ListSetup(
    val view: TaskView = TaskView.ALL,
    val projectId: String? = null,
    val tagId: String? = null,
    val fit: FitFilter = FitFilter(),
    val customFieldFilters: CustomFieldFilters = CustomFieldFilters(),
    val grouping: TaskGrouping = TaskGrouping.DATE,
    val customFieldGroupingId: String? = null,
    val layout: TaskLayout = TaskLayout.LIST,
    val schedule: ScheduleFilter = ScheduleFilter(),
)

data class SavedTaskView(
    val id: String,
    val name: String,
    val setup: ListSetup,
)

/** The longest name kept for a saved view. */
const val SAVED_VIEW_NAME_MAX = 40

/**
 * Adds a view named [name] with [setup], or replaces the setup of the view that already has that name
 * (ignoring case and spaces around it), so saving twice never makes two chips with the same name.
 * A blank name changes nothing. New views go at the end.
 */
fun List<SavedTaskView>.save(name: String, setup: ListSetup, newId: () -> String): List<SavedTaskView> {
    val clean = name.trim().take(SAVED_VIEW_NAME_MAX)
    if (clean.isEmpty()) return this
    val existing = indexOfFirst { it.name.equals(clean, ignoreCase = true) }
    return if (existing >= 0) {
        toMutableList().also { it[existing] = it[existing].copy(name = clean, setup = setup) }
    } else {
        this + SavedTaskView(newId(), clean, setup)
    }
}

fun List<SavedTaskView>.remove(id: String): List<SavedTaskView> = filterNot { it.id == id }

/** Puts back a removed view where it was, for Annulla. */
fun List<SavedTaskView>.restore(view: SavedTaskView, index: Int): List<SavedTaskView> =
    if (any { it.id == view.id }) {
        this
    } else {
        toMutableList().also { it.add(index.coerceIn(0, size), view) }
    }

/** The saved view whose setup is the one on screen, if any: its chip shows as selected. */
fun List<SavedTaskView>.matching(setup: ListSetup): SavedTaskView? = firstOrNull { it.setup == setup }
