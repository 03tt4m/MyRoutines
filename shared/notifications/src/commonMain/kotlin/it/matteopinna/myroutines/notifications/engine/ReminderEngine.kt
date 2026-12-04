package it.matteopinna.myroutines.notifications.engine

import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.write
import it.matteopinna.myroutines.notifications.data.NewNotification
import it.matteopinna.myroutines.notifications.data.NotificationCenter
import it.matteopinna.myroutines.notifications.data.OverdueNotificationMode
import it.matteopinna.myroutines.notifications.data.ReminderSettings
import it.matteopinna.myroutines.notifications.domain.DueReminder
import it.matteopinna.myroutines.notifications.domain.LinkTarget
import it.matteopinna.myroutines.notifications.domain.NotificationEntry
import it.matteopinna.myroutines.notifications.domain.NotificationKind
import it.matteopinna.myroutines.notifications.domain.OverdueSource
import it.matteopinna.myroutines.notifications.domain.QuietHoursRepository
import it.matteopinna.myroutines.notifications.domain.ReminderLabels
import it.matteopinna.myroutines.notifications.domain.ReminderRepository
import it.matteopinna.myroutines.notifications.domain.ReminderSource
import it.matteopinna.myroutines.notifications.domain.ReminderSpec
import it.matteopinna.myroutines.notifications.domain.ReminderTargetType
import it.matteopinna.myroutines.notifications.domain.covers
import it.matteopinna.myroutines.notifications.domain.schedule
import it.matteopinna.myroutines.notifications.domain.timeOfDay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** What one pass delivered, and when the next one is due. */
data class Tick(
    val delivered: List<NotificationEntry>,
    val nextAt: Instant?,
)

/**
 * Turns reminders into notifications. Each pass delivers what fell due since the previous one (up to a
 * day back, for a phone that was off) and says when the next one is due. Passes can come from the
 * supervisor and from an alarm at the same time: the lock and the occurrence key make each reminder
 * ring once.
 */
class ReminderEngine internal constructor(
    private val database: MyRoutinesDatabase,
    private val reminders: ReminderRepository,
    private val sources: List<ReminderSource>,
    private val center: NotificationCenter,
    private val quietHours: QuietHoursRepository,
    private val settings: ReminderSettings,
    private val clock: Clock,
    private val zones: ZoneProvider,
    private val dispatchers: AppDispatchers,
    private val overdue: OverdueSource? = null,
) {
    private val lock = Mutex()

    /** Anything that can move a reminder: the reminders, the items, quiet hours, settings, snoozes. */
    fun observeInputs(): Flow<Unit> =
        merge(
            reminders.observeAll().map { },
            quietHours.observe().map { },
            settings.observe().map { },
            center.observeSnoozed().map { },
            *sources.map { it.observeChanges() }.toTypedArray(),
        )

    fun source(type: ReminderTargetType): ReminderSource? = sources.firstOrNull { it.type == type }

    suspend fun tick(): Tick =
        lock.withLock {
            val now = clock.now()
            val preferences = settings.current()
            if (!preferences.enabled) {
                settings.setLastCheck(now)
                return Tick(emptyList(), null)
            }
            val since = maxOf(settings.lastCheck() ?: now, now - LOOKBACK)
            val due = plan(since, now + HORIZON, preferences.defaultMinute)
            val zone = zones.current()
            val quietNow = quietHours.observe().first().covers(now.toLocalDateTime(zone))
            val today = now.toLocalDateTime(zone).date
            val fresh =
                due.filter { it.dueAt <= now }.map { item ->
                    val important = item.reminder.spec.important
                    NewNotification(
                        kind = NotificationKind.REMINDER,
                        title = item.occurrence.title,
                        body = ReminderLabels.body(item.reminder.target.type, item.occurrence, today),
                        dueAt = item.dueAt,
                        link =
                            item.reminder.target.type
                                .link(),
                        targetId = item.reminder.target.id,
                        // Late reminders (the phone was off) arrive quietly: they are news, not alarms.
                        silent = !important && (quietNow || now - item.dueAt > LATE),
                        important = important,
                        occurrenceKey = item.key,
                        reminderId = item.reminder.id,
                    )
                } +
                    overdueNotifications(
                        since = since,
                        now = now,
                        minute = preferences.overdueMinute,
                        mode = preferences.overdueMode,
                        zone = zone,
                        quietNow = quietNow,
                    )
            val written =
                database.write(dispatchers) {
                    val inserted = center.insertWithin(fresh, now)
                    val snoozed =
                        center.snoozedDueWithin(now).map {
                            center.redeliverWithin(it.id, now, silent = quietNow && !it.important)
                        }
                    center.purgeWithin(now - RETENTION)
                    (inserted + snoozed) to center.nextSnoozeWithin(now)
                }
            val (delivered, nextSnooze) =
                (written as? Outcome.Success)?.value
                    ?: (emptyList<NotificationEntry>() to null)
            settings.setLastCheck(now)
            val nextReminder = due.firstOrNull { it.dueAt > now }?.dueAt
            val nextDigest = preferences.overdueMinute?.let { nextDigestAt(now, it, zone) }
            Tick(delivered, listOfNotNull(nextReminder, nextSnooze, nextDigest, now + HORIZON).min())
        }

    /**
     * The daily overdue reminder, when its time fell within this pass. Its occurrence key prevents duplicates;
     * with nothing late, nothing arrives.
     */
    private suspend fun overdueNotifications(
        since: Instant,
        now: Instant,
        minute: Int?,
        mode: OverdueNotificationMode,
        zone: TimeZone,
        quietNow: Boolean,
    ): List<NewNotification> {
        val source = overdue ?: return emptyList()
        if (minute == null) return emptyList()
        val today = now.toLocalDateTime(zone).date
        val at = today.atTime(timeOfDay(minute)).toInstant(zone)
        if (at <= since || at > now) return emptyList()
        val tasks = source.overdueTasks(today).distinctBy { it.id }
        if (tasks.isEmpty()) return emptyList()
        val silent = quietNow || now - at > LATE
        return when (mode) {
            OverdueNotificationMode.SUMMARY -> {
                listOf(
                    NewNotification(
                        kind = NotificationKind.REMINDER,
                        title = ReminderLabels.overdueTitle(tasks.size),
                        body = ReminderLabels.overdueBody(tasks.map { it.title }),
                        dueAt = at,
                        link = LinkTarget.TASK,
                        targetId = null,
                        silent = silent,
                        occurrenceKey = "overdue@$today",
                    ),
                )
            }

            OverdueNotificationMode.INDIVIDUAL -> {
                tasks.map { task ->
                    NewNotification(
                        kind = NotificationKind.REMINDER,
                        title = task.title,
                        body = ReminderLabels.overdueTaskBody(task, today),
                        dueAt = at,
                        link = LinkTarget.TASK,
                        targetId = task.id,
                        silent = silent,
                        occurrenceKey = "overdue@${task.id}@$today",
                    )
                }
            }
        }
    }

    private fun nextDigestAt(now: Instant, minute: Int, zone: TimeZone): Instant {
        val today = now.toLocalDateTime(zone).date
        val at = today.atTime(timeOfDay(minute)).toInstant(zone)
        return if (at > now) at else today.plus(1, DateTimeUnit.DAY).atTime(timeOfDay(minute)).toInstant(zone)
    }

    /** Reminders that will ring within [within], for the "In arrivo" list of the center. */
    suspend fun upcoming(within: Duration): List<DueReminder> {
        val preferences = settings.current()
        if (!preferences.enabled) return emptyList()
        val now = clock.now()
        return plan(now, now + within, preferences.defaultMinute).filter { it.dueAt > now }
    }

    private suspend fun plan(from: Instant, to: Instant, defaultMinute: Int): List<DueReminder> {
        val zone = zones.current()
        val all = reminders.observeAll().first()
        val firstDay = from.toLocalDateTime(zone).date.minus(1, DateTimeUnit.DAY)
        // A reminder rings up to a week before its anchor: look that far ahead for anchors.
        val lastDay =
            (to + ReminderSpec.MAX_OFFSET_MINUTES.minutes)
                .toLocalDateTime(zone)
                .date
                .plus(1, DateTimeUnit.DAY)
        val occurrences =
            all.groupBy { it.target.type }.mapValues { (type, list) ->
                source(type)?.occurrences(list.mapTo(mutableSetOf()) { it.target.id }, firstDay, lastDay).orEmpty()
            }
        return schedule(all, occurrences, defaultMinute).filter { it.dueAt >= from && it.dueAt <= to }
    }

    private companion object {
        val LOOKBACK = 1.days
        val HORIZON = 1.days
        val LATE = 15.minutes
        val RETENTION = 60.days
    }
}

fun ReminderTargetType.link(): LinkTarget =
    when (this) {
        ReminderTargetType.TASK -> LinkTarget.TASK
        ReminderTargetType.EVENT -> LinkTarget.EVENT
        ReminderTargetType.ROUTINE -> LinkTarget.ROUTINE
    }
