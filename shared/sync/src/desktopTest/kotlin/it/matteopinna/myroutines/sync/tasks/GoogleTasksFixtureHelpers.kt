package it.matteopinna.myroutines.sync.tasks

import it.matteopinna.myroutines.database.Task

internal fun GoogleTasksFixture.row(id: String): Task = database.taskQueries.selectById(id).executeAsOne()

internal fun GoogleTasksFixture.allTasks(): List<Task> = database.taskQueries.selectTopLevel().executeAsList()

internal fun GoogleTasksFixture.edit(id: String, title: String? = null, notes: String? = null, estimate: Long? = null) {
    clock.millis += GoogleTasksFixture.MINUTE
    val current = row(id)
    database.taskQueries.applyExternal(
        title ?: current.title,
        notes ?: current.notes,
        current.due_date,
        null,
        clock.millis,
        id,
    )
    if (estimate != null) setEstimate(id, estimate)
}

/** A task with a duration fixed at 9:00 of a day: on Calendar, not on Google Tasks. */
internal fun GoogleTasksFixture.fix(id: String, day: String?) {
    val minute = if (day == null) "NULL" else "540"
    val date = day?.let { "'$it'" } ?: "NULL"
    driver.execute(
        null,
        "UPDATE task SET size = 'TIMED', planned_date = $date, planned_minute = $minute WHERE id = '$id'",
        0,
    )
}

/** The copier's link: the task is on Calendar. */
internal fun GoogleTasksFixture.onCalendar(id: String, copied: Boolean = true) {
    if (copied) {
        database.googleCopyQueries.upsertCopy("task:$id", "calendar", "hash", clock.millis)
    } else {
        database.googleCopyQueries.markCopyDeleted(clock.millis, "task:$id")
    }
}

internal fun GoogleTasksFixture.project(id: String) {
    driver.execute(
        null,
        "INSERT INTO project(id, name, created_at, updated_at) VALUES ('$id', '$id', 1, 1)",
        0,
    )
}

internal fun GoogleTasksFixture.setProject(taskId: String, projectId: String) {
    driver.execute(null, "UPDATE task SET project_id = '$projectId' WHERE id = '$taskId'", 0)
}

internal fun GoogleTasksFixture.setEstimate(id: String, minutes: Long?) {
    driver.execute(null, "UPDATE task SET estimate_minutes = ${minutes ?: "NULL"} WHERE id = '$id'", 0)
}
