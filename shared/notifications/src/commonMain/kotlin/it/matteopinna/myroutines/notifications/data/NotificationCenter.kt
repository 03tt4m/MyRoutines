package it.matteopinna.myroutines.notifications.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOne
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.Notification_entry
import it.matteopinna.myroutines.database.write
import it.matteopinna.myroutines.notifications.domain.LinkTarget
import it.matteopinna.myroutines.notifications.domain.NotificationEntry
import it.matteopinna.myroutines.notifications.domain.NotificationKind
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlin.time.Clock
import kotlin.time.Instant

/** What a new notification says and where it leads, before it gets an id. */
data class NewNotification(
    val kind: NotificationKind,
    val title: String,
    val body: String,
    val dueAt: Instant,
    val link: LinkTarget?,
    val targetId: String?,
    val silent: Boolean,
    val important: Boolean = false,
    val occurrenceKey: String? = null,
    val reminderId: String? = null,
)

/**
 * The notification center history (spec §13), device-local. Every write here is quick and local: the
 * OS notification is only a copy of what is stored, so nothing is lost if the system drops it.
 */
class NotificationCenter(
    private val database: MyRoutinesDatabase,
    private val ids: IdGenerator,
    private val clock: Clock,
    private val dispatchers: AppDispatchers,
) {
    private val queries = database.notificationEntryQueries

    fun observeRecent(limit: Long = HISTORY_LIMIT): Flow<List<NotificationEntry>> =
        queries
            .selectRecent(limit)
            .asFlow()
            .mapToList(dispatchers.io)
            .map { rows -> rows.map { it.toDomain() } }

    fun observeUnreadCount(): Flow<Long> = queries.countUnread().asFlow().mapToOne(dispatchers.io)

    fun observeSnoozed(): Flow<List<NotificationEntry>> =
        queries
            .selectSnoozed(::Notification_entry)
            .asFlow()
            .mapToList(dispatchers.io)
            .map { rows -> rows.map { it.toDomain() } }

    suspend fun find(id: String): NotificationEntry? =
        withContext(dispatchers.io) { queries.selectById(id).executeAsOneOrNull()?.toDomain() }

    /** Inserts the notifications not stored yet and returns them; one already there is skipped. */
    internal fun insertWithin(items: List<NewNotification>, now: Instant): List<NotificationEntry> =
        items.mapNotNull { item ->
            val key = item.occurrenceKey
            if (key != null && queries.hasOccurrence(key).executeAsOne() > 0) return@mapNotNull null
            val id = ids.newId()
            val at = now.toEpochMilliseconds()
            queries.insert(
                id = id,
                kind = item.kind.name,
                occurrence_key = key,
                reminder_id = item.reminderId,
                target_type = item.link?.name,
                target_id = item.targetId,
                title = item.title,
                body = item.body,
                due_at = item.dueAt.toEpochMilliseconds(),
                delivered_at = at,
                silent = if (item.silent) 1 else 0,
                important = if (item.important) 1 else 0,
                created_at = at,
                updated_at = at,
            )
            queries.selectById(id).executeAsOne().toDomain()
        }

    /** The reminders still unanswered on screen, delivered since [since]. */
    internal fun activeRemindersWithin(since: Instant): List<Notification_entry> =
        queries.selectActiveReminders(since.toEpochMilliseconds(), ::Notification_entry).executeAsList()

    /** Takes a notification out of the center, as if the user had removed it. */
    internal fun withdrawWithin(id: String, now: Instant) =
        queries.setDeleted(deletedAt = now.toEpochMilliseconds(), id = id)

    /** True when someone already answered a ring of this chain: its repetitions stop. */
    internal fun isAnswered(chain: String): Boolean =
        queries.countAnswered(chain = chain, chainPattern = "$chain#%").executeAsOne() > 0

    internal fun snoozedDueWithin(now: Instant): List<NotificationEntry> =
        queries
            .selectSnoozed(::Notification_entry)
            .executeAsList()
            .map { it.toDomain() }
            .filter { (it.snoozedUntil ?: return@filter false) <= now }

    internal fun nextSnoozeWithin(now: Instant): Instant? =
        queries
            .selectSnoozed(::Notification_entry)
            .executeAsList()
            .mapNotNull { it.snoozed_until }
            .map(Instant::fromEpochMilliseconds)
            .filter { it > now }
            .minOrNull()

    internal fun redeliverWithin(id: String, now: Instant, silent: Boolean): NotificationEntry {
        queries.redeliver(deliveredAt = now.toEpochMilliseconds(), silent = if (silent) 1 else 0, id = id)
        return queries.selectById(id).executeAsOne().toDomain()
    }

    internal fun purgeWithin(before: Instant) = queries.purgeBefore(before.toEpochMilliseconds())

    /** A one-off notification (timer alerts): stored and returned, never deduplicated. */
    suspend fun record(item: NewNotification): Outcome<NotificationEntry?> =
        database.write(dispatchers) { insertWithin(listOf(item), clock.now()).firstOrNull() }

    suspend fun snooze(id: String, until: Instant): Outcome<Unit> =
        write { queries.snooze(until = until.toEpochMilliseconds(), updatedAt = it, id = id) }

    suspend fun markRead(id: String): Outcome<Unit> = write { queries.markRead(readAt = it, id = id) }

    suspend fun markAllRead(): Outcome<Unit> = write { queries.markAllRead(readAt = it) }

    suspend fun markCompleted(id: String): Outcome<Unit> = write { queries.markCompleted(at = it, id = id) }

    suspend fun delete(id: String): Outcome<Unit> = write { queries.setDeleted(deletedAt = it, id = id) }

    suspend fun deleteRead(): Outcome<Unit> = write { queries.deleteRead(deletedAt = it) }

    private suspend fun write(block: (Long) -> Unit): Outcome<Unit> =
        database.write(dispatchers) { block(clock.now().toEpochMilliseconds()) }

    private companion object {
        const val HISTORY_LIMIT = 300L
    }
}

internal fun Notification_entry.toDomain(): NotificationEntry =
    NotificationEntry(
        id = id,
        kind = NotificationKind.fromStorage(kind),
        title = title,
        body = body,
        dueAt = Instant.fromEpochMilliseconds(due_at),
        deliveredAt = Instant.fromEpochMilliseconds(delivered_at),
        link = LinkTarget.entries.firstOrNull { it.name == target_type },
        targetId = target_id,
        silent = silent != 0L,
        important = important != 0L,
        snoozedUntil = snoozed_until?.let(Instant::fromEpochMilliseconds),
        readAt = read_at?.let(Instant::fromEpochMilliseconds),
        completedAt = completed_at?.let(Instant::fromEpochMilliseconds),
    )
