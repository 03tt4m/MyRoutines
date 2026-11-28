package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.isCtrlPressed
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.core.time.shortDateLabel
import it.matteopinna.myroutines.designsystem.component.label
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.designsystem.theme.labelColor
import it.matteopinna.myroutines.feature.tasks.domain.DependencyOperator
import it.matteopinna.myroutines.feature.tasks.domain.Priority
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.action_delete
import it.matteopinna.myroutines.feature.tasks.resources.action_select
import it.matteopinna.myroutines.feature.tasks.resources.complete_task
import it.matteopinna.myroutines.feature.tasks.resources.deps_blocked_or_row
import it.matteopinna.myroutines.feature.tasks.resources.deps_blocked_row
import it.matteopinna.myroutines.feature.tasks.resources.deps_waiting_row
import it.matteopinna.myroutines.feature.tasks.resources.due_on
import it.matteopinna.myroutines.feature.tasks.resources.planned_on
import it.matteopinna.myroutines.feature.tasks.resources.priority_high
import it.matteopinna.myroutines.feature.tasks.resources.priority_medium
import it.matteopinna.myroutines.feature.tasks.resources.progress_of
import it.matteopinna.myroutines.feature.tasks.resources.repeat_row
import it.matteopinna.myroutines.feature.tasks.resources.select_task
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun TaskRow(
    task: Task,
    today: LocalDate,
    onToggle: () -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    /** Multi-select mode: the checkbox picks the row instead of completing it, and a tap picks too. */
    selecting: Boolean = false,
    picked: Boolean = false,
    onPick: () -> Unit = {},
    /** Extra actions for screen readers, equivalent to the swipes. */
    onDelete: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val semantic = AppTheme.semanticColors
    val pickLabel = stringResource(Res.string.action_select)
    val deleteLabel = stringResource(Res.string.action_delete)
    val ctrlDown = LocalWindowInfo.current.keyboardModifiers.isCtrlPressed
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .background(if (selected || picked) colors.secondaryContainer else colors.surfaceContainerLow)
                .combinedClickable(
                    onClick = { if (selecting || ctrlDown) onPick() else onOpen() },
                    onLongClick = onPick,
                    onLongClickLabel = pickLabel,
                ).semantics {
                    customActions =
                        buildList {
                            add(
                                CustomAccessibilityAction(pickLabel) {
                                    onPick()
                                    true
                                },
                            )
                            if (onDelete != null) {
                                add(
                                    CustomAccessibilityAction(deleteLabel) {
                                        onDelete()
                                        true
                                    },
                                )
                            }
                        }
                }.padding(start = 4.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val checkLabel =
            stringResource(if (selecting) Res.string.select_task else Res.string.complete_task, task.title)
        Checkbox(
            checked = if (selecting) picked else task.isCompleted,
            onCheckedChange = { if (selecting) onPick() else onToggle() },
            modifier = Modifier.semantics { contentDescription = checkLabel },
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = task.title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (task.isCompleted) colors.onSurfaceVariant else colors.onSurface,
                textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val meta =
                buildList {
                    task.dueDate?.let {
                        add(stringResource(Res.string.due_on, shortDateLabel(it, today)) to dueColor(task, today))
                    }
                    if (task.dueDate == null) {
                        task.plannedDate?.let {
                            add(
                                stringResource(Res.string.planned_on, shortDateLabel(it, today)) to
                                    colors.onSurfaceVariant,
                            )
                        }
                    }
                    if (task.progress.total > 0) {
                        add(
                            stringResource(Res.string.progress_of, task.progress.done, task.progress.total) to
                                colors.onSurfaceVariant,
                        )
                    }
                    if (task.isBlocked) {
                        add(
                            stringResource(
                                if (task.dependencyOperator == DependencyOperator.OR) {
                                    Res.string.deps_blocked_or_row
                                } else {
                                    Res.string.deps_blocked_row
                                },
                                task.openStrict,
                            ) to semantic.warning,
                        )
                    } else if (task.state.isOpen && task.openRecommended > 0) {
                        val waiting = stringResource(Res.string.deps_waiting_row, task.openRecommended)
                        add(waiting to colors.onSurfaceVariant)
                    }
                    if (task.isRecurring) {
                        add(stringResource(Res.string.repeat_row) to colors.onSurfaceVariant)
                    }
                    task.context?.let { add(it.label() to colors.onSurfaceVariant) }
                    task.energy?.let { add(it.label() to colors.onSurfaceVariant) }
                    task.tags.forEach { add("#${it.name}" to labelColor(it.color)) }
                }
            if (meta.isNotEmpty() && !task.isCompleted) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.group)) {
                    meta.forEach { (text, color) ->
                        Text(text, style = MaterialTheme.typography.bodySmall, color = color)
                    }
                }
            }
        }
        if (!task.isCompleted && task.priority >= Priority.MEDIUM) {
            Text(
                text =
                    stringResource(
                        if (task.priority ==
                            Priority.HIGH
                        ) {
                            Res.string.priority_high
                        } else {
                            Res.string.priority_medium
                        },
                    ),
                style = MaterialTheme.typography.labelMedium,
                color = if (task.priority == Priority.HIGH) semantic.warning else colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun dueColor(task: Task, today: LocalDate) =
    when {
        task.dueDate == null -> MaterialTheme.colorScheme.onSurfaceVariant
        task.dueDate < today -> AppTheme.semanticColors.negative
        task.dueDate == today -> AppTheme.semanticColors.warning
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
