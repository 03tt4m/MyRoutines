package it.matteopinna.myroutines.feature.tasks.presentation.templates

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import it.matteopinna.myroutines.core.work.Energy
import it.matteopinna.myroutines.core.work.WorkContext
import it.matteopinna.myroutines.feature.tasks.domain.Priority
import it.matteopinna.myroutines.feature.tasks.domain.TaskTemplateContent
import it.matteopinna.myroutines.feature.tasks.domain.Tier

/** What the new task template dialog is being filled with; numbers stay text until saved. */
internal class TaskTemplateForm(
    name: MutableState<String>,
    description: MutableState<String>,
    title: MutableState<String>,
    notes: MutableState<String>,
    estimate: MutableState<String>,
    dueOffset: MutableState<String>,
    plannedOffset: MutableState<String>,
    checklist: MutableState<String>,
    subtasks: MutableState<String>,
    asap: MutableState<Boolean>,
    hardDeadline: MutableState<Boolean>,
    priorityName: MutableState<String>,
    tierName: MutableState<String>,
    contextName: MutableState<String?>,
    energyName: MutableState<String?>,
    fieldValues: MutableState<Map<String, String>>,
) {
    var name by name
    var description by description
    var title by title
    var notes by notes
    var estimate by estimate
    var dueOffset by dueOffset
    var plannedOffset by plannedOffset
    var checklist by checklist
    var subtasks by subtasks
    var asap by asap
    var hardDeadline by hardDeadline
    var priorityName by priorityName
    var tierName by tierName
    var contextName by contextName
    var energyName by energyName
    var fieldValues by fieldValues

    val priority: Priority get() = Priority.entries.first { it.name == priorityName }
    val tier: Tier get() = Tier.entries.first { it.name == tierName }

    val canSave: Boolean
        get() = name.isNotBlank() && title.isNotBlank() && listOf(estimate, dueOffset, plannedOffset).all(::isNumber)

    private fun isNumber(text: String) = text.isBlank() || text.toIntOrNull() != null

    fun content(): TaskTemplateContent {
        val parsedDueOffset = dueOffset.toIntOrNull()
        return TaskTemplateContent(
            title = title.trim(),
            notes = notes,
            priority = priority,
            fields = fieldValues,
            asap = asap,
            tier = tier,
            estimateMinutes = estimate.toIntOrNull(),
            context = WorkContext.fromStorage(contextName),
            energy = Energy.fromStorage(energyName),
            dueOffsetDays = parsedDueOffset,
            hardDeadline = hardDeadline && parsedDueOffset != null,
            plannedOffsetDays = plannedOffset.toIntOrNull(),
            checklist = checklist.lines().filter(String::isNotBlank),
            subtasks = subtasks.lines().filter(String::isNotBlank),
        )
    }
}

@Composable
private fun <T> rememberField(initial: T): MutableState<T> = rememberSaveable { mutableStateOf(initial) }

@Composable
internal fun rememberTaskTemplateForm(): TaskTemplateForm {
    val name = rememberField("")
    val description = rememberField("")
    val title = rememberField("")
    val notes = rememberField("")
    val estimate = rememberField("")
    val dueOffset = rememberField("")
    val plannedOffset = rememberField("")
    val checklist = rememberField("")
    val subtasks = rememberField("")
    val asap = rememberField(false)
    val hardDeadline = rememberField(false)
    val priorityName = rememberField(Priority.NONE.name)
    val tierName = rememberField(Tier.TARGET.name)
    val contextName = rememberField(null as String?)
    val energyName = rememberField(null as String?)
    val fieldValues = rememberField(emptyMap<String, String>())
    return remember {
        TaskTemplateForm(
            name,
            description,
            title,
            notes,
            estimate,
            dueOffset,
            plannedOffset,
            checklist,
            subtasks,
            asap,
            hardDeadline,
            priorityName,
            tierName,
            contextName,
            energyName,
            fieldValues,
        )
    }
}
