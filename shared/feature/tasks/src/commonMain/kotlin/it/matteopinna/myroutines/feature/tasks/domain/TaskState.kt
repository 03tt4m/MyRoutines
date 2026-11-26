package it.matteopinna.myroutines.feature.tasks.domain

/** Default workflow from spec §3. User-defined states come later and will extend this set. */
enum class TaskState(
    val isOpen: Boolean,
) {
    TODO(isOpen = true),
    PLANNED(isOpen = true),
    IN_PROGRESS(isOpen = true),
    WAITING(isOpen = true),
    BLOCKED(isOpen = true),
    DELEGATED(isOpen = true),
    SUSPENDED(isOpen = true),
    COMPLETED(isOpen = false),
    CANCELLED(isOpen = false),
    ARCHIVED(isOpen = false),
    ;

    companion object {
        fun fromStorage(value: String): TaskState = entries.firstOrNull { it.name == value } ?: TODO
    }
}

enum class Priority(
    val level: Int,
) {
    NONE(0),
    LOW(1),
    MEDIUM(2),
    HIGH(3),
    ;

    companion object {
        fun fromLevel(level: Long): Priority = entries.firstOrNull { it.level.toLong() == level } ?: NONE
    }
}
