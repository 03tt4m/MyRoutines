package it.matteopinna.myroutines.feature.tasks.presentation.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.core.time.shortDateLabel
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.domain.StateHistoryEntry
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import it.matteopinna.myroutines.feature.tasks.presentation.fields.CustomFieldsCard
import it.matteopinna.myroutines.feature.tasks.presentation.tasks.BypassDialog
import it.matteopinna.myroutines.feature.tasks.presentation.tasks.ParentCompletionDialog
import it.matteopinna.myroutines.feature.tasks.presentation.tasks.StateReasonDialog
import it.matteopinna.myroutines.feature.tasks.presentation.templates.TemplateNameDialog
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.cancel
import it.matteopinna.myroutines.feature.tasks.resources.close
import it.matteopinna.myroutines.feature.tasks.resources.due_original
import it.matteopinna.myroutines.feature.tasks.resources.editor_asap
import it.matteopinna.myroutines.feature.tasks.resources.editor_asap_hint
import it.matteopinna.myroutines.feature.tasks.resources.editor_delete
import it.matteopinna.myroutines.feature.tasks.resources.editor_due
import it.matteopinna.myroutines.feature.tasks.resources.editor_estimate
import it.matteopinna.myroutines.feature.tasks.resources.editor_hard_deadline
import it.matteopinna.myroutines.feature.tasks.resources.editor_milestone
import it.matteopinna.myroutines.feature.tasks.resources.editor_no_milestone
import it.matteopinna.myroutines.feature.tasks.resources.editor_notes
import it.matteopinna.myroutines.feature.tasks.resources.editor_planned
import it.matteopinna.myroutines.feature.tasks.resources.editor_start_timer
import it.matteopinna.myroutines.feature.tasks.resources.editor_title
import it.matteopinna.myroutines.feature.tasks.resources.more_actions
import it.matteopinna.myroutines.feature.tasks.resources.state_TODO
import it.matteopinna.myroutines.feature.tasks.resources.state_history_change
import it.matteopinna.myroutines.feature.tasks.resources.state_history_reason
import it.matteopinna.myroutines.feature.tasks.resources.state_history_title
import it.matteopinna.myroutines.feature.tasks.resources.task_make_independent
import it.matteopinna.myroutines.feature.tasks.resources.task_move_under
import it.matteopinna.myroutines.feature.tasks.resources.task_move_under_empty
import it.matteopinna.myroutines.feature.tasks.resources.task_move_under_hint
import it.matteopinna.myroutines.feature.tasks.resources.task_move_under_search
import it.matteopinna.myroutines.feature.tasks.resources.task_move_under_title
import it.matteopinna.myroutines.feature.tasks.resources.template_save
import it.matteopinna.myroutines.feature.tasks.resources.template_save_task_hint
import it.matteopinna.myroutines.notifications.domain.ReminderAnchor
import it.matteopinna.myroutines.notifications.domain.ReminderTarget
import it.matteopinna.myroutines.notifications.domain.ReminderTargetType
import it.matteopinna.myroutines.notifications.presentation.LiveRemindersField
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** Full task editor. Every change is saved as it happens; there is no "Salva" button. */
@Composable
fun TaskEditor(
    taskId: String,
    onClose: () -> Unit,
    onOpenSubtask: (String) -> Unit,
    modifier: Modifier = Modifier,
    onStartTimer: (String) -> Unit = {},
) {
    val viewModel = koinViewModel<TaskEditorViewModel>(key = "task-editor-$taskId") { parametersOf(taskId) }
    val task by viewModel.task.collectAsStateWithLifecycle()
    val draft by viewModel.draft.collectAsStateWithLifecycle()
    val places by viewModel.places.collectAsStateWithLifecycle()
    val checklist by viewModel.checklist.collectAsStateWithLifecycle()
    val subtasks by viewModel.subtasks.collectAsStateWithLifecycle()
    val rule by viewModel.rule.collectAsStateWithLifecycle()
    val links by viewModel.links.collectAsStateWithLifecycle()
    val tree by viewModel.tree.collectAsStateWithLifecycle()
    val customFields by viewModel.customFields.collectAsStateWithLifecycle()
    val candidates by viewModel.prerequisiteCandidates.collectAsStateWithLifecycle()
    val parentCandidates by viewModel.parentCandidates.collectAsStateWithLifecycle()
    val stateHistory by viewModel.stateHistory.collectAsStateWithLifecycle()
    ShowMessages(viewModel.messages)
    BypassDialog(viewModel.actions)
    ParentCompletionDialog(viewModel.actions)
    StateReasonDialog(viewModel.actions)
    DisposableEffect(viewModel) { onDispose { viewModel.flush() } }

    var savingTemplate by rememberSaveable { mutableStateOf(false) }
    var pickingParent by rememberSaveable { mutableStateOf(false) }
    val current = draft ?: return
    val loadedTask = task ?: return
    val spacing = AppTheme.spacing
    val update: (TaskDetails) -> Unit = { viewModel.update(it) }

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.pageHorizontal, vertical = spacing.pageTop)
                .widthIn(max = 760.dp),
        verticalArrangement = Arrangement.spacedBy(spacing.cardGap),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(Res.string.close))
            }
            Row(Modifier.weight(1f)) {}
            if (loadedTask.state.isOpen) {
                TextButton(onClick = { onStartTimer(taskId) }) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Text(stringResource(Res.string.editor_start_timer))
                }
            }
            IconButton(onClick = { viewModel.delete(onDeleted = onClose) }) {
                Icon(Icons.Rounded.Delete, contentDescription = stringResource(Res.string.editor_delete))
            }
            MoreMenu(
                stringResource(Res.string.template_save),
                onSelect = { savingTemplate = true },
                extraItems =
                    buildList {
                        if (loadedTask.parentId != null) {
                            add(stringResource(Res.string.task_make_independent) to { viewModel.makeIndependent() })
                        }
                        if (loadedTask.parentId == null && subtasks.isEmpty()) {
                            add(stringResource(Res.string.task_move_under) to { pickingParent = true })
                        }
                    },
            )
        }
        if (savingTemplate) {
            TemplateNameDialog(
                title = stringResource(Res.string.template_save),
                hint = stringResource(Res.string.template_save_task_hint),
                initialName = current.title,
                onDismiss = { savingTemplate = false },
                onConfirm = { name, description ->
                    savingTemplate = false
                    viewModel.saveAsTemplate(name, description)
                },
            )
        }
        if (pickingParent) {
            ParentPickerDialog(
                candidates = parentCandidates,
                hint = stringResource(Res.string.task_move_under_hint),
                onDismiss = { pickingParent = false },
                onPick = { parent ->
                    pickingParent = false
                    viewModel.moveUnder(parent.id)
                },
            )
        }

        OutlinedTextField(
            value = current.title,
            onValueChange = { viewModel.update(current.copy(title = it), debounce = true) },
            label = { Text(stringResource(Res.string.editor_title)) },
            textStyle = MaterialTheme.typography.titleLarge,
            modifier = Modifier.fillMaxWidth(),
        )

        EditorCard {
            StateSelector(loadedTask.state, onSelected = viewModel::setState)
            PrioritySelector(current.priority, onSelected = { update(current.copy(priority = it)) })
            TierSelector(current.tier, onSelected = { update(current.copy(tier = it)) })
            SwitchRow(
                title = stringResource(Res.string.editor_asap),
                hint = stringResource(Res.string.editor_asap_hint),
                checked = current.asap,
                onCheckedChange = { update(current.copy(asap = it)) },
            )
        }

        EditorCard {
            WorkFitSelectors(
                context = current.context,
                energy = current.energy,
                onContext = { update(current.copy(context = it)) },
                onEnergy = { update(current.copy(energy = it)) },
            )
        }

        EditorCard {
            PlaceSelector(
                places = places,
                currentPlaceId = current.placeId,
                currentNextPlaceId = current.nextPlaceId,
                onPlaceChanged = { update(current.copy(placeId = it)) },
                onNextPlaceChanged = { update(current.copy(nextPlaceId = it)) },
                onDeletePlace = { viewModel.deletePlace(it) },
            )
        }

        EditorCard {
            DateRow(
                label = stringResource(Res.string.editor_due),
                date = current.dueDate,
                today = viewModel.today,
                onDateChange = {
                    update(
                        current.copy(dueDate = it, hardDeadline = it != null && current.hardDeadline),
                    )
                },
            )
            val original = loadedTask.originalDueDate
            if (original != null && original != current.dueDate) {
                Text(
                    stringResource(Res.string.due_original, shortDateLabel(original, viewModel.today)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (current.dueDate != null) {
                SwitchRow(
                    title = stringResource(Res.string.editor_hard_deadline),
                    hint = null,
                    checked = current.hardDeadline,
                    onCheckedChange = { update(current.copy(hardDeadline = it)) },
                )
            }
            DateRow(
                label = stringResource(Res.string.editor_planned),
                date = current.plannedDate,
                today = viewModel.today,
                onDateChange = { update(current.copy(plannedDate = it)) },
            )
            OutlinedTextField(
                value = current.estimateMinutes?.toString().orEmpty(),
                onValueChange = { text ->
                    val digits = text.filter(Char::isDigit).take(4)
                    viewModel.update(current.copy(estimateMinutes = digits.toIntOrNull()), debounce = true)
                },
                label = { Text(stringResource(Res.string.editor_estimate)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
            )
            val suggested by viewModel.suggestedEstimateMinutes.collectAsStateWithLifecycle()
            suggested?.takeIf { it != current.estimateMinutes }?.let { minutes ->
                SuggestedEstimate(minutes, onUse = { update(current.copy(estimateMinutes = minutes)) })
            }
            LiveRemindersField(
                target = ReminderTarget(ReminderTargetType.TASK, viewModel.taskId),
                anchors =
                    listOfNotNull(
                        ReminderAnchor.DUE.takeIf { current.dueDate != null },
                        ReminderAnchor.PLANNED.takeIf { current.plannedDate != null },
                    ),
                // Task dates are days: reminders are "the day before at 9:00", never "10 minutes before".
                timed = { false },
            )
        }

        RepeatSection(
            rule = rule,
            isSubtask = loadedTask.parentId != null,
            isOpen = loadedTask.state.isOpen,
            today = viewModel.today,
            start = current.dueDate ?: current.plannedDate ?: viewModel.today,
            onSave = viewModel::setRule,
            onSkip = viewModel::skipOccurrence,
            onStop = viewModel::stopRepeating,
        )

        ChecklistSection(
            items = checklist,
            onAdd = viewModel::addChecklistItem,
            onToggle = viewModel::toggleChecklistItem,
            onMove = viewModel::moveChecklistItem,
            onDelete = viewModel::deleteChecklistItem,
        )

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
            onOpenTask = onOpenSubtask,
        )

        val projects by viewModel.projects.collectAsStateWithLifecycle()
        val categories by viewModel.categories.collectAsStateWithLifecycle()
        val tags by viewModel.tags.collectAsStateWithLifecycle()
        EditorCard {
            ProjectAndCategory(
                projects = projects,
                categories = categories,
                projectId = current.projectId,
                categoryId = current.categoryId,
                onProject = { update(current.copy(projectId = it, milestoneId = null)) },
                onCategory = { update(current.copy(categoryId = it)) },
            )
            val milestones by viewModel.milestones.collectAsStateWithLifecycle()
            if (milestones.isNotEmpty()) {
                LinkPicker(
                    label = stringResource(Res.string.editor_milestone),
                    items = milestones,
                    selected = milestones.firstOrNull { it.id == current.milestoneId },
                    noneLabel = stringResource(Res.string.editor_no_milestone),
                    name = { it.title },
                    color = null,
                    onSelected = { update(current.copy(milestoneId = it?.id)) },
                )
            }
            TagsEditor(linked = loadedTask.tags, all = tags, onToggle = viewModel::toggleTag, onAdd = viewModel::addTag)
        }

        val fields by viewModel.customValues.state.collectAsStateWithLifecycle()
        CustomFieldsCard(fields, viewModel.today, viewModel.customValues::set)

        SubtasksSection(
            subtasks = subtasks,
            today = viewModel.today,
            onAdd = viewModel::addSubtask,
            onToggle = viewModel::toggleSubtask,
            onOpen = { onOpenSubtask(it.id) },
        )

        SectionHeader(stringResource(Res.string.editor_notes))
        OutlinedTextField(
            value = current.notes,
            onValueChange = { viewModel.update(current.copy(notes = it), debounce = true) },
            minLines = 4,
            modifier = Modifier.fillMaxWidth(),
        )

        StateHistorySection(history = stateHistory)
    }
}

/** A "more" button with one action, for actions used rarely (Salva come modello). */
@Composable
internal fun MoreMenu(
    label: String,
    onSelect: () -> Unit,
    extraItems: List<Pair<String, () -> Unit>> = emptyList(),
) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) {
            Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(Res.string.more_actions))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(text = { Text(label) }, onClick = {
                open = false
                onSelect()
            })
            extraItems.forEach { (itemLabel, action) ->
                DropdownMenuItem(text = { Text(itemLabel) }, onClick = {
                    open = false
                    action()
                })
            }
        }
    }
}

/** Searchable list of open top-level tasks to move this task under. */
@Composable
private fun ParentPickerDialog(
    candidates: List<Task>,
    hint: String,
    onDismiss: () -> Unit,
    onPick: (Task) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val shown = candidates.filter { it.title.contains(query.trim(), ignoreCase = true) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.task_move_under_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.group)) {
                Text(
                    hint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(stringResource(Res.string.task_move_under_search)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (shown.isEmpty()) {
                    Text(
                        stringResource(Res.string.task_move_under_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    LazyColumn(Modifier.heightIn(max = 360.dp)) {
                        items(shown, key = { it.id }) { task ->
                            Text(
                                task.title,
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.fillMaxWidth().clickable { onPick(task) }.padding(vertical = 12.dp),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}

/** State transitions of the task, oldest first, with the optional reason (spec §3 States). */
@Composable
private fun StateHistorySection(history: List<StateHistoryEntry>) {
    if (history.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        SectionHeader(stringResource(Res.string.state_history_title))
        history.forEach { entry ->
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    stringResource(
                        Res.string.state_history_change,
                        stringResource(entry.fromState?.label() ?: Res.string.state_TODO),
                        stringResource(entry.toState.label()),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
                entry.reason?.let { reason ->
                    Text(
                        stringResource(Res.string.state_history_reason, reason),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
internal fun EditorCard(content: @Composable () -> Unit) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .padding(AppTheme.spacing.cardPadding),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) { content() }
}

@Composable
internal fun SwitchRow(title: String, hint: String?, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (hint != null) {
                Text(
                    hint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
