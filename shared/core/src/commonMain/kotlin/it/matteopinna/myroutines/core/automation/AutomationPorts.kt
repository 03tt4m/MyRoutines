package it.matteopinna.myroutines.core.automation

import it.matteopinna.myroutines.core.error.Outcome
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/** What an automation rule can do (spec §13, ADR 0023). None of them completes or deletes anything. */
enum class AutomationActionType {
    NOTIFY,
    CREATE_TASK,
    PLAN_TASK,
    START_ROUTINE,
    SET_PROFILE,
    ;

    /** Whether it writes data, as opposed to only telling the user. */
    val changesData: Boolean get() = this != NOTIFY

    /** Whether [AutomationAction.targetId] names something to pick. */
    val needsTarget: Boolean get() = this == PLAN_TASK || this == START_ROUTINE || this == SET_PROFILE

    /** Whether [AutomationAction.text] is the title or the message. */
    val needsText: Boolean get() = this == NOTIFY || this == CREATE_TASK

    companion object {
        fun fromStorage(value: String?): AutomationActionType? = entries.firstOrNull { it.name == value }
    }
}

data class AutomationAction(
    val type: AutomationActionType,
    val text: String = "",
    val targetId: String = "",
    /** For a notification: it sounds in the quiet hours too. */
    val important: Boolean = false,
) {
    val isComplete: Boolean
        get() = (!type.needsText || text.isNotBlank()) && (!type.needsTarget || targetId.isNotBlank())
}

/** Something an action can point at: a task, a routine, a type of day. */
data class AutomationChoice(
    val id: String,
    val title: String,
)

/**
 * Implemented by the features for the actions on their own data, so the automation module reaches none of
 * them (ADR 0002). Registered in Koin with `bind AutomationActionHandler::class`.
 */
interface AutomationActionHandler {
    val types: Set<AutomationActionType>

    /** What [type] can point at; empty when it needs no target. */
    fun choices(type: AutomationActionType): Flow<List<AutomationChoice>> = flowOf(emptyList())

    suspend fun run(action: AutomationAction): Outcome<Unit>
}
