package it.matteopinna.myroutines.notifications.domain

/**
 * A reminder that insists (spec §13, ADR 0023): it rings again every [everyMinutes], [times] more times,
 * while nobody answers. With [escalate] the last one is important and sounds in the quiet hours too.
 */
data class ReminderRepeat(
    val everyMinutes: Int,
    val times: Int,
    val escalate: Boolean = false,
) {
    fun normalized(): ReminderRepeat =
        copy(everyMinutes = everyMinutes.coerceIn(MIN_EVERY, MAX_EVERY), times = times.coerceIn(1, MAX_TIMES))

    companion object {
        const val MIN_EVERY = 5
        const val MAX_EVERY = 24 * 60
        const val MAX_TIMES = 10

        /** From the columns; null when the reminder rings once. */
        fun fromStorage(everyMinutes: Long?, times: Long, escalate: Long): ReminderRepeat? {
            if (everyMinutes == null || times <= 0) return null
            return ReminderRepeat(everyMinutes.toInt(), times.toInt(), escalate != 0L).normalized()
        }
    }
}
