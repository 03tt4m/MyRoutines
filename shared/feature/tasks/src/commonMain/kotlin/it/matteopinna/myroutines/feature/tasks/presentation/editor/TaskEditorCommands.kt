package it.matteopinna.myroutines.feature.tasks.presentation.editor

import it.matteopinna.myroutines.feature.tasks.domain.ChecklistItem
import it.matteopinna.myroutines.feature.tasks.domain.DependencyKind
import it.matteopinna.myroutines.feature.tasks.domain.DependencyLink
import it.matteopinna.myroutines.feature.tasks.domain.DependencyNode
import it.matteopinna.myroutines.feature.tasks.domain.DependencyOperator
import it.matteopinna.myroutines.feature.tasks.domain.Label
import it.matteopinna.myroutines.feature.tasks.domain.RecurrenceRule
import it.matteopinna.myroutines.feature.tasks.domain.Task

// What the task editor does with the series, the prerequisites, the checklist, subtasks and tags.

fun TaskEditorViewModel.setRule(rule: RecurrenceRule, onSaved: () -> Unit) = recurrenceActions.setRule(rule, onSaved)

fun TaskEditorViewModel.stopRepeating() = recurrenceActions.stopRepeating()

fun TaskEditorViewModel.skipOccurrence() = recurrenceActions.skipOccurrence()

fun TaskEditorViewModel.addPrerequisite(prerequisite: Task) = dependencyActions.addPrerequisite(prerequisite)

fun TaskEditorViewModel.setDependencyKind(link: DependencyLink, kind: DependencyKind) =
    dependencyActions
        .setDependencyKind(
            link,
            kind,
        )

fun TaskEditorViewModel.setDependencyOperator(operator: DependencyOperator) =
    dependencyActions.setDependencyOperator(
        operator,
    )

/** Replaces the nested dependency tree; null goes back to the flat prerequisites. */
fun TaskEditorViewModel.setDependencyTree(node: DependencyNode?) = dependencyActions.setDependencyTree(node)

fun TaskEditorViewModel.removeDependency(link: DependencyLink) = dependencyActions.removeDependency(link)

fun TaskEditorViewModel.addChecklistItem(title: String) = contentActions.addChecklistItem(title)

fun TaskEditorViewModel.toggleChecklistItem(item: ChecklistItem) = contentActions.toggleChecklistItem(item)

fun TaskEditorViewModel.renameChecklistItem(item: ChecklistItem, title: String) =
    contentActions.renameChecklistItem(
        item,
        title,
    )

fun TaskEditorViewModel.deleteChecklistItem(item: ChecklistItem) = contentActions.deleteChecklistItem(item)

fun TaskEditorViewModel.moveChecklistItem(item: ChecklistItem, offset: Int) =
    contentActions.moveChecklistItem(
        item,
        offset,
    )

fun TaskEditorViewModel.addSubtask(title: String) = contentActions.addSubtask(title)

fun TaskEditorViewModel.toggleSubtask(subtask: Task) = actions.toggleCompleted(subtask)

fun TaskEditorViewModel.toggleTag(tag: Label) = contentActions.toggleTag(tag)

/** Links the tag with this name, creating it when it does not exist yet. */
fun TaskEditorViewModel.addTag(name: String) = contentActions.addTag(name)
