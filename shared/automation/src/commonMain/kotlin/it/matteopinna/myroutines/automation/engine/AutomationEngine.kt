package it.matteopinna.myroutines.automation.engine

import app.cash.sqldelight.coroutines.asFlow
import it.matteopinna.myroutines.automation.data.SqlAutomationRepository
import it.matteopinna.myroutines.automation.domain.AutomationRule
import it.matteopinna.myroutines.automation.domain.RunStatus
import it.matteopinna.myroutines.core.automation.AutomationAction
import it.matteopinna.myroutines.core.automation.AutomationActionHandler
import it.matteopinna.myroutines.core.automation.AutomationActionType
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.rule.RuleContext
import it.matteopinna.myroutines.core.rule.RuleContextProvider
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.notifications.data.NewNotification
import it.matteopinna.myroutines.notifications.data.NotificationCenter
import it.matteopinna.myroutines.notifications.domain.NotificationKind
import it.matteopinna.myroutines.notifications.engine.NotificationPoster
import it.matteopinna.myroutines.notifications.engine.PassOutcome
import it.matteopinna.myroutines.notifications.engine.PassParticipant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

/**
 * Runs the automation rules in the passes of the reminders engine (spec §13, ADR 0023): looks at the events
 * of the last day since the rule was set, checks the conditions, and either runs the actions or waits for the
 * user. A rule runs once per event; the log of runs is what remembers.
 */
class AutomationEngine internal constructor(
    private val database: MyRoutinesDatabase,
    private val repository: SqlAutomationRepository,
    private val events: AutomationEvents,
    private val handlers: List<AutomationActionHandler>,
    private val signals: RuleContextProvider,
    private val center: NotificationCenter,
    private val poster: NotificationPoster,
    private val outbox: SyncOutbox,
    private val ids: IdGenerator,
    private val clock: Clock,
    private val zones: ZoneProvider,
    private val dispatchers: AppDispatchers,
) : PassParticipant {
    private val runs = database.automationRunQueries
    private val lock = Mutex()

    override fun observeChanges(): Flow<Unit> =
        merge(
            repository.observeRules().map { },
            database.taskQueries
                .selectTopLevel()
                .asFlow()
                .map { },
            database.routineRunQueries
                .selectActive()
                .asFlow()
                .map { },
            database.activityEntryQueries
                .selectLive()
                .asFlow()
                .map { },
        )

    override suspend fun pass(now: Instant): PassOutcome =
        lock.withLock {
            withContext(dispatchers.io) {
                val device = outbox.deviceId()
                val mine = repository.rulesNow().filter { it.enabled && (it.deviceId == null || it.deviceId == device) }
                val notifications =
                    mine.flatMap { rule ->
                        val from = maxOf(now - WINDOW, rule.updatedAt)
                        events.between(rule, from, now).flatMap { handle(rule, it, now) }
                    }
                runs.purgeBefore((now - RETENTION).toEpochMilliseconds())
                PassOutcome(notifications, mine.mapNotNull { events.nextTime(it, now) }.minOrNull())
            }
        }

    /** Runs what a rule waited for after the user said yes. */
    suspend fun confirm(runId: String): Outcome<Unit> =
        withContext(dispatchers.io) {
            val run = runs.selectById(runId).executeAsOneOrNull()?.takeIf { it.status == RunStatus.PENDING.name }
            val rule = run?.let { repository.rule(it.rule_id) }
            if (run == null || rule == null) {
                setStatus(runId, RunStatus.IGNORED, "")
                return@withContext Outcome.Failure(AppError.NotFound("automation_run", runId))
            }
            val notifications = execute(rule, run.id, clock.now())
            notifications.forEach { item ->
                val stored = (center.record(item) as? Outcome.Success)?.value
                if (stored != null) poster.post(listOf(stored))
            }
            Outcome.Success(Unit)
        }

    suspend fun ignore(runId: String) = withContext(dispatchers.io) { setStatus(runId, RunStatus.IGNORED, "") }

    private suspend fun handle(rule: AutomationRule, event: AutomationEvent, now: Instant): List<NewNotification> {
        val key = "${rule.id}@${event.key}"
        if (runs.exists(key).executeAsOne() > 0) return emptyList()
        val id = ids.newId()
        val at = now.toEpochMilliseconds()
        val skip = skipReason(rule, now)
        if (skip != null) {
            runs.insert(id, rule.id, key, at, RunStatus.SKIPPED.name, skip)
            return emptyList()
        }
        if (rule.confirm && rule.changesData) {
            runs.insert(id, rule.id, key, at, RunStatus.PENDING.name, event.title)
            return listOf(asking(rule, key, now))
        }
        runs.insert(id, rule.id, key, at, RunStatus.PENDING.name, event.title)
        return execute(rule, id, now, key)
    }

    private fun skipReason(rule: AutomationRule, now: Instant): String? {
        val today = (now - 1.days).toEpochMilliseconds()
        return when {
            !rule.conditions.isEmpty && !rule.conditions.matches(context(now)) -> "condizioni non soddisfatte"
            runs.countExecuted(rule.id, today).executeAsOne() >= AutomationRule.MAX_RUNS_PER_DAY -> "limite giornaliero"
            else -> null
        }
    }

    private suspend fun execute(
        rule: AutomationRule,
        runId: String,
        now: Instant,
        key: String = runId,
    ): List<NewNotification> {
        val out = mutableListOf<NewNotification>()
        var failure: String? = null
        rule.actions.forEachIndexed { index, action ->
            if (failure != null) return@forEachIndexed
            if (action.type == AutomationActionType.NOTIFY) {
                out += notice(rule, action, "$key#$index", now)
            } else {
                failure = (run(action) as? Outcome.Failure)?.error?.message ?: failure
            }
        }
        setStatus(runId, if (failure == null) RunStatus.DONE else RunStatus.FAILED, failure.orEmpty())
        return out
    }

    private suspend fun run(action: AutomationAction): Outcome<Unit> =
        handlers.firstOrNull { action.type in it.types }?.run(action)
            ?: Outcome.Failure(AppError.NotFound("automation_action", action.type.name))

    private fun setStatus(runId: String, status: RunStatus, detail: String) =
        runs.setStatus(status = status.name, detail = detail, id = runId)

    private fun notice(rule: AutomationRule, action: AutomationAction, key: String, now: Instant) =
        NewNotification(
            kind = NotificationKind.AUTOMATION,
            title = rule.name,
            body = action.text,
            dueAt = now,
            link = null,
            targetId = null,
            silent = false,
            important = action.important,
            occurrenceKey = key,
        )

    private fun asking(rule: AutomationRule, key: String, now: Instant) =
        notice(rule, AutomationAction(AutomationActionType.NOTIFY, ASKING), "$key#ask", now)

    private fun context(now: Instant): RuleContext {
        val local = now.toLocalDateTime(zones.current())
        val day = local.date.toString()
        val completed =
            database.routineRunQueries
                .selectDays(from = day, to = day)
                .executeAsList()
                .filter { it.state == "COMPLETED" || it.state == "PARTIAL" }
                .mapTo(mutableSetOf()) { it.routine_id }
        return RuleContext(
            now = local.time,
            today = local.date,
            profile = signals.profile(),
            energy = signals.energy(),
            places = signals.places(),
            calendarDays = signals.calendarDays(),
            completed = completed,
        )
    }

    private companion object {
        val WINDOW = 1.days
        val RETENTION = 60.days
        const val ASKING = "Vuole eseguire delle azioni: apri Automazioni per confermare."
    }
}
