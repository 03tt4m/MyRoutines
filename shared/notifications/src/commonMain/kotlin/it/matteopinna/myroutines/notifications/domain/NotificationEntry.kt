package it.matteopinna.myroutines.notifications.domain

import kotlin.time.Instant

enum class NotificationKind {
    REMINDER,
    TIMER,
    AUTOMATION,
    ;

    companion object {
        fun fromStorage(value: String): NotificationKind = entries.firstOrNull { it.name == value } ?: REMINDER
    }
}

/** Where tapping a notification leads. */
enum class LinkTarget { TASK, EVENT, ROUTINE, TIMER }

/** A notification as the center keeps it. */
data class NotificationEntry(
    val id: String,
    val kind: NotificationKind,
    val title: String,
    val body: String,
    val dueAt: Instant,
    val deliveredAt: Instant,
    val link: LinkTarget?,
    val targetId: String?,
    val silent: Boolean,
    val important: Boolean,
    val snoozedUntil: Instant?,
    val readAt: Instant?,
    val completedAt: Instant?,
) {
    val isUnread: Boolean get() = readAt == null && snoozedUntil == null
    val isSnoozed: Boolean get() = snoozedUntil != null
    val isCompleted: Boolean get() = completedAt != null

    /** Only reminders of one task can be completed from the notification, and only once. */
    val canComplete: Boolean get() = link == LinkTarget.TASK && targetId != null && completedAt == null
}
