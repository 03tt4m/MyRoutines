package it.matteopinna.myroutines.feature.tasks.domain

/**
 * What happens when a task with open subtasks is completed (spec §3).
 * ASK: the user confirms with a dialog. COMPLETE: subtasks are completed too.
 * LEAVE: subtasks stay open.
 */
enum class ParentCompletion {
    ASK,
    COMPLETE,
    LEAVE,
    ;

    companion object {
        val DEFAULT = ASK

        fun fromStorage(value: String?): ParentCompletion = entries.firstOrNull { it.name == value } ?: DEFAULT
    }
}
