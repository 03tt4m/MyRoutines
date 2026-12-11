package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.domain.ItemRef
import it.matteopinna.myroutines.feature.calendar.domain.ItemType
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.task_check
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** What the check boxes of a page know and do. */
internal data class TaskChecks(
    val done: Set<String>,
    val toggle: (taskId: String, done: Boolean) -> Unit,
)

/** Absent where items are only shown, such as the events on Today: no boxes there. */
internal val LocalTaskChecks = compositionLocalOf<TaskChecks?> { null }

/** The task an item is about: itself, or the one a block holds time for. Events and activity have no box. */
internal val CalendarItem.checkTaskId: String?
    get() =
        when (type) {
            ItemType.PLANNED_TASK, ItemType.DEADLINE, ItemType.BLOCK -> (ref as? ItemRef.Task)?.id ?: taskId
            else -> null
        }

/** Struck through when done, also a block whose task was ticked off. */
@Composable
internal fun CalendarItem.isStruck(): Boolean =
    struckThrough || checkTaskId?.let { it in LocalTaskChecks.current?.done.orEmpty() } == true

/** Gives the page its check boxes; [onOpenTask] takes over when completing needs the task's own questions. */
@Composable
internal fun ProvideTaskChecks(onOpenTask: (String) -> Unit, content: @Composable () -> Unit) {
    val viewModel = koinViewModel<TaskCheckViewModel>()
    val done by viewModel.done.collectAsStateWithLifecycle()
    ShowMessages(viewModel.messages)
    val open by rememberUpdatedState(onOpenTask)
    val checks = remember(done, viewModel) { TaskChecks(done) { id, checked -> viewModel.toggle(id, checked, open) } }
    CompositionLocalProvider(LocalTaskChecks provides checks, content = content)
}

/** A small square that ticks the task off, drawn to fit calendar blocks as well as rows. */
@Composable
internal fun TaskCheckBox(
    taskId: String?,
    done: Boolean,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    touch: Dp = 24.dp,
) {
    val checks = LocalTaskChecks.current ?: return
    if (taskId == null) return
    val checked = done || taskId in checks.done
    val label = stringResource(Res.string.task_check)
    Box(
        modifier
            .size(touch)
            .clip(MaterialTheme.shapes.extraSmall)
            .toggleable(checked, role = Role.Checkbox) { checks.toggle(taskId, it) }
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(16.dp)
                .clip(MaterialTheme.shapes.extraSmall)
                .background(if (checked) color.copy(alpha = CHECKED_FILL) else Color.Transparent)
                .border(1.5.dp, color, MaterialTheme.shapes.extraSmall),
            contentAlignment = Alignment.Center,
        ) {
            if (checked) {
                Icon(
                    Icons.Rounded.Check,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}

private const val CHECKED_FILL = 0.2f
