package it.matteopinna.myroutines.notifications.domain

import kotlinx.datetime.LocalDate

/** One open top-level task past its deadline, for the daily overdue notification. */
data class OverdueTask(
    val id: String,
    val title: String,
    val dueDate: LocalDate,
)

/**
 * Implemented by the tasks feature. The engine asks at delivery time, so the list is fresh and completed
 * or deleted tasks do not receive a notification.
 */
fun interface OverdueSource {
    suspend fun overdueTasks(today: LocalDate): List<OverdueTask>
}
