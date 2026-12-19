package it.matteopinna.myroutines.automation.data

import it.matteopinna.myroutines.automation.domain.AutomationRule
import it.matteopinna.myroutines.automation.domain.AutomationRun
import it.matteopinna.myroutines.automation.domain.AutomationTrigger
import it.matteopinna.myroutines.automation.domain.RunStatus
import it.matteopinna.myroutines.automation.domain.TriggerType
import it.matteopinna.myroutines.core.automation.AutomationAction
import it.matteopinna.myroutines.core.automation.AutomationActionType
import it.matteopinna.myroutines.core.routine.RoutineTrigger
import it.matteopinna.myroutines.database.Automation_rule
import it.matteopinna.myroutines.database.Automation_run
import kotlinx.datetime.DayOfWeek
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.time.Instant

@Serializable
private data class ActionDto(
    val type: String,
    val text: String = "",
    val targetId: String = "",
    val important: Boolean = false,
)

private val json = Json { ignoreUnknownKeys = true }

internal fun List<AutomationAction>.encode(): String =
    json.encodeToString(map { ActionDto(it.type.name, it.text, it.targetId, it.important) })

/** An action this version does not know is dropped, so a rule from a newer app never runs half-understood. */
internal fun decodeActions(raw: String): List<AutomationAction> =
    runCatching { json.decodeFromString<List<ActionDto>>(raw) }
        .getOrDefault(emptyList())
        .mapNotNull { dto ->
            AutomationActionType
                .fromStorage(
                    dto.type,
                )?.let { AutomationAction(it, dto.text, dto.targetId, dto.important) }
        }

/** Actions this version reads whole: valid JSON and every type known (E-A7-1). */
internal fun readsWhole(actions: String): Boolean =
    actions.isBlank() ||
        runCatching { json.decodeFromString<List<ActionDto>>(actions) }
            .getOrNull()
            ?.all { AutomationActionType.fromStorage(it.type) != null } == true

internal fun Set<DayOfWeek>.toMask(): Long = fold(0L) { mask, day -> mask or (1L shl day.ordinal) }

internal fun maskToDays(mask: Long): Set<DayOfWeek> =
    DayOfWeek.entries.filterTo(mutableSetOf()) {
        mask and
            (1L shl it.ordinal) !=
            0L
    }

internal fun Automation_rule.toDomain() =
    AutomationRule(
        id = id,
        name = name,
        trigger =
            AutomationTrigger(
                TriggerType.fromStorage(trigger_type),
                trigger_target,
                trigger_minute?.toInt(),
                maskToDays(trigger_days),
            ),
        conditions = RoutineTrigger.fromStorage(null, conditions),
        actions = decodeActions(actions),
        enabled = enabled != 0L,
        confirm = confirm != 0L,
        deviceId = device_id,
        updatedAt = Instant.fromEpochMilliseconds(updated_at),
        unreadable = !RoutineTrigger.readsWhole(conditions) || !readsWhole(actions),
    )

internal fun Automation_run.toDomain() =
    AutomationRun(id, rule_id, Instant.fromEpochMilliseconds(at), RunStatus.fromStorage(status), detail)
