package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.feature.tasks.domain.CompletedPeriod
import it.matteopinna.myroutines.feature.tasks.domain.GroupKey
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.domain.TaskGroup
import it.matteopinna.myroutines.feature.tasks.domain.TaskSection
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import it.matteopinna.myroutines.feature.tasks.domain.byCompletionPeriod
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.completed_earlier
import it.matteopinna.myroutines.feature.tasks.resources.completed_hide
import it.matteopinna.myroutines.feature.tasks.resources.completed_last_day
import it.matteopinna.myroutines.feature.tasks.resources.completed_last_week
import it.matteopinna.myroutines.feature.tasks.resources.completed_show
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

/** Which periods of the completed tasks are open: at the start the recent ones, not the old ones. */
internal class CompletedSections(
    private val toggled: Set<CompletedPeriod>,
    /** While searching or selecting everything is shown: nothing found or picked stays hidden. */
    private val all: Boolean,
    val onToggle: (CompletedPeriod) -> Unit,
) {
    fun isOpen(period: CompletedPeriod): Boolean =
        all || (period != CompletedPeriod.EARLIER) != (period in toggled)
}

/** True for the groups made of closed tasks, whose completed ones are listed by period. */
internal val TaskGroup.listsCompleted: Boolean
    get() =
        key == GroupKey.Date(TaskSection.COMPLETED) ||
            key == GroupKey.ByState(TaskState.COMPLETED) ||
            key == GroupKey.Closed

/** The completed tasks of [group], one collapsible section for each period. */
internal fun LazyListScope.completedSections(
    group: TaskGroup,
    now: Instant,
    open: CompletedSections,
    row: @Composable LazyItemScope.(Task) -> Unit,
) {
    byCompletionPeriod(group.tasks.filter { it.state == TaskState.COMPLETED }, now).forEach { (period, tasks) ->
        val expanded = open.isOpen(period)
        item(key = "completed-$period") { PeriodHeader(period, tasks.size, expanded) { open.onToggle(period) } }
        if (expanded) items(tasks, key = { it.id }) { row(it) }
    }
}

@Composable
private fun PeriodHeader(period: CompletedPeriod, count: Int, expanded: Boolean, onToggle: () -> Unit) {
    val title =
        when (period) {
            CompletedPeriod.LAST_DAY -> Res.string.completed_last_day
            CompletedPeriod.LAST_WEEK -> Res.string.completed_last_week
            CompletedPeriod.EARLIER -> Res.string.completed_earlier
        }
    val action = stringResource(if (expanded) Res.string.completed_hide else Res.string.completed_show)
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClickLabel = action, role = Role.Button, onClick = onToggle),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
    ) {
        SectionHeader("${stringResource(title)} ($count)")
        Icon(
            if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
