package it.matteopinna.myroutines.feature.tasks.presentation.editor

import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.feature.tasks.domain.ChecklistItem
import it.matteopinna.myroutines.feature.tasks.domain.CustomField
import it.matteopinna.myroutines.feature.tasks.domain.DependencyNode
import it.matteopinna.myroutines.feature.tasks.domain.RecurrenceRule
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.domain.TaskDependencies
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails

@Composable
internal fun TaskRepeatBlock(
    viewModel: TaskEditorViewModel,
    rule: RecurrenceRule?,
    task: Task,
    current: TaskDetails,
) {
    RepeatSection(
        rule = rule,
        isSubtask = task.parentId != null,
        isOpen = task.state.isOpen,
        today = viewModel.today,
        start = current.dueDate ?: current.plannedDate ?: viewModel.today,
        onSave = viewModel::setRule,
        onSkip = viewModel::skipOccurrence,
        onStop = viewModel::stopRepeating,
    )
}

@Composable
internal fun TaskChecklistBlock(
    viewModel: TaskEditorViewModel,
    items: List<ChecklistItem>,
) {
    CompletionCriteriaSection(viewModel.taskId)
    ChecklistSection(
        items = items,
        onAdd = viewModel::addChecklistItem,
        onToggle = viewModel::toggleChecklistItem,
        onMove = viewModel::moveChecklistItem,
        onDelete = viewModel::deleteChecklistItem,
    )
}

@Composable
internal fun TaskDependenciesBlock(
    viewModel: TaskEditorViewModel,
    links: TaskDependencies,
    candidates: List<Task>,
    tree: DependencyNode?,
    customFields: List<CustomField>,
    onOpenTask: (String) -> Unit,
) {
    DependenciesSection(
        links = links,
        candidates = candidates,
        tree = tree,
        fieldNames = customFields.associate { it.id to it.name },
        onAdd = viewModel::addPrerequisite,
        onKindChange = viewModel::setDependencyKind,
        onOperatorChange = viewModel::setDependencyOperator,
        onRemove = viewModel::removeDependency,
        onTreeChange = viewModel::setDependencyTree,
        onOpenTask = onOpenTask,
    )
}
