package it.matteopinna.myroutines.sync.tasks

import it.matteopinna.myroutines.core.error.Outcome

/** What one pass did, for the settings page. */
data class TasksReport(
    val sent: Int,
    val received: Int,
    val conflicts: Int,
    /** False when another device is the one talking to Google: only the lists were read. */
    val active: Boolean = true,
)

internal class TasksTally {
    var sent = 0
    var received = 0
    var conflicts = 0

    fun report() = TasksReport(sent, received, conflicts)
}

/** A change that cannot be saved stops the pass: it will be tried again. */
internal fun <T> Outcome<T>.orStop(): T =
    when (this) {
        is Outcome.Success -> value
        is Outcome.Failure -> error("Cannot save a change from Google Tasks: $error")
    }
