package it.matteopinna.myroutines.database.ledger

import it.matteopinna.myroutines.core.ledger.Attribution
import it.matteopinna.myroutines.core.ledger.AttributionTarget
import it.matteopinna.myroutines.database.RepositoryFixture
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

abstract class LedgerAttributionFixture : RepositoryFixture() {
    internal val ledger = ActivityLedger(database, outbox, ids, clock)

    internal fun task(id: String, project: String? = null) {
        database.taskQueries.insert(
            id,
            null,
            id,
            "",
            "TODO",
            0,
            0,
            "2026-12-01",
            0,
            null,
            null,
            0,
            null,
            1,
            1,
            project,
            null,
            "TARGET",
            null,
            null,
        )
    }

    internal fun entry(durationMs: Long, task: String? = null, start: Long = 1_000, title: String = "Studio"): String =
        ledger.insert(
            LedgerEntry(
                source = "MANUAL",
                title = title,
                startedAt = Instant.fromEpochMilliseconds(start),
                endedAt = Instant.fromEpochMilliseconds(start + durationMs),
                duration = durationMs.milliseconds,
                pause = 0.milliseconds,
                outcome = "COMPLETED",
                taskId = task,
            ),
        )

    internal fun onTask(id: String, weight: Int) = Attribution(AttributionTarget.TASK, id, weight)

    internal fun onProject(id: String, weight: Int) = Attribution(AttributionTarget.PROJECT, id, weight)

    internal fun trackedOn(task: String): Long =
        database.analyticsQueries
            .tasksInRange(0, Long.MAX_VALUE, "0000-00-00", "9999-99-99")
            .executeAsList()
            .firstOrNull { it.id == task }
            ?.tracked_ms ?: 0

    internal fun projectTime(project: String): Long =
        database.projectQueries
            .timeSpent(since = 0, projectId = project)
            .executeAsOne()
            .total_ms
}
