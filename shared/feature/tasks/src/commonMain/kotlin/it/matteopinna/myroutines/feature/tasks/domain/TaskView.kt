package it.matteopinna.myroutines.feature.tasks.domain

/**
 * Views of the Tasks list from spec §3 ("Next Actions", "Waiting", "Blocked").
 * They combine with the project and tag filters and keep the usual sections.
 */
enum class TaskView {
    /** Every task, completed ones included. */
    ALL,

    /** Open tasks that can be done now: no open strict prerequisite, not waiting on someone, not paused. */
    READY,

    /** Waiting on someone or something, or handed to someone else. */
    WAITING,

    /** Marked as blocked, or held back by an open strict prerequisite. */
    BLOCKED,
    ;

    fun includes(task: Task): Boolean =
        when (this) {
            ALL -> true
            READY -> task.state.isOpen && !task.isBlocked && task.state !in NOT_READY
            WAITING -> task.state == TaskState.WAITING || task.state == TaskState.DELEGATED
            BLOCKED -> task.state == TaskState.BLOCKED || task.isBlocked
        }

    private companion object {
        val NOT_READY = setOf(TaskState.WAITING, TaskState.DELEGATED, TaskState.BLOCKED, TaskState.SUSPENDED)
    }
}
