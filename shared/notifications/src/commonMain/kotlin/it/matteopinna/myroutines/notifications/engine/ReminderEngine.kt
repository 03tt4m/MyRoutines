package it.matteopinna.myroutines.notifications.engine

import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.write
import it.matteopinna.myroutines.notifications.data.NotificationCenter
import it.matteopinna.myroutines.notifications.data.ReminderSettings
import it.matteopinna.myroutines.notifications.domain.AutoReminderSource
import it.matteopinna.myroutines.notifications.domain.AutoRules
import it.matteopinna.myroutines.notifications.domain.DueReminder
import it.matteopinna.myroutines.notifications.domain.NotificationEntry
import it.matteopinna.myroutines.notifications.domain.OverdueSource
import it.matteopinna.myroutines.notifications.domain.QuietHoursRepository
import it.matteopinna.myroutines.notifications.domain.ReminderRepository
import it.matteopinna.myroutines.notifications.domain.ReminderSource
import it.matteopinna.myroutines.notifications.domain.ReminderSpec
import it.matteopinna.myroutines.notifications.domain.ReminderTargetType
import it.matteopinna.myroutines.notifications.domain.covers
import it.matteopinna.myroutines.notifications.domain.schedule
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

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
    overdue: OverdueSource? = null,
    private val participants: List<PassParticipant> = emptyList(),
    private val autoSources: List<AutoReminderSource> = emptyList(),
) {
    private val lock = Mutex()
    private val digest = OverdueDigest(overdue)

    /** Anything that can move a reminder: the reminders, the items, quiet hours, settings, snoozes. */
    fun observeInputs(): Flow<Unit> =
        merge(
            reminders.observeAll().map { },
            quietHours.observe().map { },
            settings.observe().map { },
            center.observeSnoozed().map { },
            *sources.map { it.observeChanges() }.toTypedArray(),
            *participants.map { it.observeChanges() }.toTypedArray(),
            settings.observeAuto().map { },
            *autoSources.map { it.observeChanges() }.toTypedArray(),
        )

    fun source(type: ReminderTargetType): ReminderSource? = sources.firstOrNull { it.type == type }

    suspend fun tick(): Tick =
        lock.withLock {
            val now = clock.now()
            val preferences = settings.current()
            val passes = participants.map { it.pass(now) }
            if (!preferences.enabled) {
                settings.setLastCheck(now)
                return Tick(emptyList(), passes.mapNotNull { it.nextAt }.minOrNull())
            }
            val since = maxOf(settings.lastCheck() ?: now, now - LOOKBACK)
            val due = plan(since, now + HORIZON, preferences.defaultMinute)
            val zone = zones.current()
            val quietNow = quietHours.observe().first().covers(now.toLocalDateTime(zone))
            val today = now.toLocalDateTime(zone).date
            val fresh =
                ringing(due, now).map { it.toNotification(now, today, quietNow) } +
                    passes.flatMap { it.notifications }.map { it.copy(silent = !it.important && quietNow) } +
                    digest.notifications(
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
            val stale = withdrawStale(now)
            val (delivered, nextSnooze) =
                (written as? Outcome.Success)?.value
                    ?: (emptyList<NotificationEntry>() to null)
            // Only a stored pass moves the mark: after a failed write the same reminders are due again next time.
            val stored = written is Outcome.Success
            if (stored) settings.setLastCheck(now)
            val nextReminder = due.firstOrNull { it.dueAt > now }?.dueAt
            val nextDigest = preferences.overdueMinute?.let { digest.nextAt(now, it, zone) }
            Tick(
                delivered,
                (
                    listOfNotNull(
                        nextReminder,
                        stale.nextEnd,
                        nextSnooze,
                        nextDigest,
                        now + HORIZON,
                        (now + RETRY).takeUnless { stored },
                    ) + passes.mapNotNull { it.nextAt }
                ).min(),
                stale.ids,
            )
        }

    /** What was taken back in a pass, and when the next shown reminder's event ends. */
    private class Withdrawal(
        val ids: List<String>,
        val nextEnd: Instant?,
    )

    /**
     * A reminder on screen follows its item: if the item was completed, deleted, moved, loses the reminder, or an
     * event is over, the notification goes away by itself. The same plan that rings the reminders says what is
     * still valid: an entry whose occurrence is no longer in it is stale.
     */
    private suspend fun withdrawStale(now: Instant): Withdrawal {
        val shown = withContext(dispatchers.io) { center.activeRemindersWithin(now - SHOWN_FOR) }
        if (shown.isEmpty()) return Withdrawal(emptyList(), null)
        val preferences = settings.current()
        val first = Instant.fromEpochMilliseconds(shown.minOf { it.due_at })
        val valid = plan(first, now + HORIZON, preferences.defaultMinute).associateBy { it.key }
        val (keep, gone) =
            shown.partition { row ->
                val end = valid[row.occurrence_key]?.occurrence?.endsAt
                row.occurrence_key in valid && (end == null || end > now)
            }
        if (gone.isNotEmpty()) {
            database.write(dispatchers) { gone.forEach { center.withdrawWithin(it.id, now) } }
        }
        val nextEnd = keep.mapNotNull { valid[it.occurrence_key]?.occurrence?.endsAt }.filter { it > now }.minOrNull()
        return Withdrawal(gone.map { it.id }, nextEnd)
    }

    /** Reminders that will ring within [within], for the "In arrivo" list of the center. */
    suspend fun upcoming(within: Duration): List<DueReminder> {
        val preferences = settings.current()
        if (!preferences.enabled) return emptyList()
        val now = clock.now()
        return plan(now, now + within, preferences.defaultMinute).filter { it.dueAt > now && it.repetition == 0 }
    }

    /**
     * What has to ring now: reminders whose time came, and for a chain of repetitions only its latest
     * ring, unless someone answered it.
     */
    private suspend fun ringing(due: List<DueReminder>, now: Instant): List<DueReminder> =
        withContext(dispatchers.io) {
            due
                // A reminder that comes after its event is over would only be noise.
                .filter { it.dueAt <= now && (it.occurrence.endsAt?.let { end -> end > now } ?: true) }
                .groupBy { it.chain }
                .values
                .map { chain -> chain.maxBy { it.repetition } }
                .filter { it.repetition == 0 || !center.isAnswered(it.chain) }
        }

    private suspend fun plan(from: Instant, to: Instant, defaultMinute: Int): List<DueReminder> {
        val zone = zones.current()
        val all = reminders.observeAll().first()
        // A repetition rings after its reminder: anchors that old still matter.
        val longestChain = all.maxOfOrNull { it.spec.repeat?.let { r -> r.everyMinutes * r.times } ?: 0 } ?: 0
        val firstDay = (from - longestChain.minutes).toLocalDateTime(zone).date.minus(1, DateTimeUnit.DAY)
        // A reminder rings up to a week before its anchor: look that far ahead for anchors.
        val lastDay =
            (to + ReminderSpec.MAX_OFFSET_MINUTES.minutes)
                .toLocalDateTime(zone)
                .date
                .plus(1, DateTimeUnit.DAY)
        val handSet = all.mapTo(mutableSetOf()) { it.target.id }
        val rules = settings.autoRules()
        val auto =
            if (rules.isEmpty()) {
                emptyList()
            } else {
                autoSources
                    .flatMap {
                        it.candidates(
                            firstDay,
                            lastDay,
                        )
                    }.filter { rules[it.group].orEmpty().isNotEmpty() }
            }
        val own =
            all.groupBy { it.target.type }.mapValues { (type, list) ->
                source(type)?.occurrences(list.mapTo(mutableSetOf()) { it.target.id }, firstDay, lastDay).orEmpty()
            }
        val occurrences =
            (own.keys + auto.map { it.type }).associateWith { type ->
                own[type].orEmpty() + auto.filter { it.type == type }.map { it.occurrence }
            }
        val automatic = AutoRules.remindersFor(rules, auto, handSet)
        return schedule(all + automatic, occurrences, defaultMinute).filter { it.dueAt >= from && it.dueAt <= to }
    }

    private companion object {
        val LOOKBACK = 1.days
        val HORIZON = 1.days
        val RETRY = 5.minutes
        val RETENTION = 60.days

        /** A reminder left unanswered this long is not checked any more: it is old news. */
        val SHOWN_FOR = 7.days
    }
}
