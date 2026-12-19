package it.matteopinna.myroutines.automation.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import it.matteopinna.myroutines.automation.domain.AutomationRule
import it.matteopinna.myroutines.automation.domain.AutomationRun
import it.matteopinna.myroutines.core.automation.AutomationChoice
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.database.write
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlin.time.Clock

/** The rules, synced like every user setting, and the device-local log of what they did. */
class SqlAutomationRepository internal constructor(
    private val database: MyRoutinesDatabase,
    private val outbox: SyncOutbox,
    private val ids: IdGenerator,
    private val clock: Clock,
    private val dispatchers: AppDispatchers,
) {
    private val rules = database.automationRuleQueries
    private val runs = database.automationRunQueries
    private val payloads = AutomationPayloads(outbox)

    fun observeRules(): Flow<List<AutomationRule>> =
        rules
            .selectAll()
            .asFlow()
            .mapToList(dispatchers.io)
            .map { rows -> rows.map { it.toDomain() } }

    /** The task templates a "task completed" rule can be narrowed to (ADR 0043). */
    fun observeTemplates(): Flow<List<AutomationChoice>> =
        database.itemTemplateQueries
            .selectAll()
            .asFlow()
            .mapToList(dispatchers.io)
            .map { rows -> rows.map { AutomationChoice(it.id, it.name) } }

    /** The live rules as they are now, for the engine's pass. */
    suspend fun rulesNow(): List<AutomationRule> =
        withContext(dispatchers.io) { rules.selectAll().executeAsList().map { it.toDomain() } }

    suspend fun rule(id: String): AutomationRule? =
        withContext(dispatchers.io) {
            rules
                .selectById(id)
                .executeAsOneOrNull()
                ?.takeIf { it.deleted_at == null }
                ?.toDomain()
        }

    fun observeRecent(limit: Long = RECENT): Flow<List<AutomationRun>> =
        runs
            .selectRecent(limit)
            .asFlow()
            .mapToList(dispatchers.io)
            .map { rows -> rows.map { it.toDomain() } }

    fun observePending(): Flow<List<AutomationRun>> =
        runs
            .selectPending()
            .asFlow()
            .mapToList(dispatchers.io)
            .map { rows -> rows.map { it.toDomain() } }

    /** Creates the rule when its id is blank. A rule that changes data is tied to this device. */
    suspend fun save(rule: AutomationRule): Outcome<String> {
        rule.problem()?.takeUnless { rule.unreadable }?.let {
            return Outcome.Failure(AppError.Validation("rule", it.name, AppError.Validation.Reason.INVALID))
        }
        return database.write(dispatchers) {
            val now = clock.now().toEpochMilliseconds()
            val device = if (rule.changesData) rule.deviceId ?: outbox.deviceId() else null
            val existing = rule.id.takeIf { it.isNotBlank() }?.let { rules.selectById(it).executeAsOneOrNull() }
            val id = existing?.id ?: ids.newId()
            // What this version cannot read stays as it was written (E-A7-1).
            val kept = existing?.takeIf { rule.unreadable }
            if (existing == null) {
                rules.insert(
                    id,
                    rule.name.trim(),
                    rule.enabled.toLong(),
                    rule.trigger.type.name,
                    rule.trigger.targetId,
                    rule.trigger.minute?.toLong(),
                    rule.trigger.days.toMask(),
                    rule.conditions.storedConditions(),
                    rule.actions.encode(),
                    rule.confirm.toLong(),
                    device,
                    now,
                    now,
                )
            } else {
                rules.update(
                    name = rule.name.trim(),
                    enabled = rule.enabled.toLong(),
                    triggerType = rule.trigger.type.name,
                    triggerTarget = rule.trigger.targetId,
                    triggerMinute = rule.trigger.minute?.toLong(),
                    triggerDays = rule.trigger.days.toMask(),
                    conditions = kept?.conditions ?: rule.conditions.storedConditions(),
                    actions = kept?.actions ?: rule.actions.encode(),
                    confirm = rule.confirm.toLong(),
                    deviceId = device,
                    updatedAt = now,
                    id = id,
                )
            }
            payloads.record(rules.selectById(id).executeAsOne())
            id
        }
    }

    suspend fun setEnabled(rule: AutomationRule, enabled: Boolean): Outcome<String> = save(rule.copy(enabled = enabled))

    suspend fun delete(id: String): Outcome<Unit> =
        database.write(dispatchers) {
            val now = clock.now().toEpochMilliseconds()
            rules.setDeleted(deletedAt = now, updatedAt = now, id = id)
            payloads.record(rules.selectById(id).executeAsOne())
        }

    private fun Boolean.toLong() = if (this) 1L else 0L

    private companion object {
        const val RECENT = 40L
    }
}
