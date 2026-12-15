package it.matteopinna.myroutines.notifications.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.component.SectionCard
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.notifications.domain.AutoGroup
import it.matteopinna.myroutines.notifications.domain.AutoKind
import it.matteopinna.myroutines.notifications.domain.AutoRules
import it.matteopinna.myroutines.notifications.domain.ReminderLabels
import it.matteopinna.myroutines.notifications.resources.Res
import it.matteopinna.myroutines.notifications.resources.auto_at_start
import it.matteopinna.myroutines.notifications.resources.auto_before
import it.matteopinna.myroutines.notifications.resources.auto_events
import it.matteopinna.myroutines.notifications.resources.auto_hint
import it.matteopinna.myroutines.notifications.resources.auto_tasks
import org.jetbrains.compose.resources.stringResource

/**
 * Reminders that ring by themselves for every item of a task category or of a calendar, without setting one on
 * each. A reminder set by hand on an item replaces them for that item.
 */
@Composable
internal fun AutoRemindersCard(viewModel: NotificationSettingsViewModel) {
    val groups by viewModel.autoGroups.collectAsStateWithLifecycle()
    val rules by viewModel.autoRules.collectAsStateWithLifecycle()
    if (groups.isEmpty()) return
    SectionCard {
        Hint(stringResource(Res.string.auto_hint))
        AutoKind.entries.forEach { kind ->
            val own = groups.filter { it.kind == kind }
            if (own.isEmpty()) return@forEach
            Text(
                stringResource(if (kind == AutoKind.TASKS) Res.string.auto_tasks else Res.string.auto_events),
                style = MaterialTheme.typography.titleSmall,
            )
            own.forEach { group -> GroupRow(group, rules[group.key].orEmpty()) { viewModel.toggleAuto(group.key, it) } }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GroupRow(group: AutoGroup, offsets: List<Int>, onToggle: (Int) -> Unit) {
    Column(Modifier, verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight)) {
        Text(group.title, style = MaterialTheme.typography.bodyLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
            AutoRules.CHOICES.forEach { minutes ->
                FilterChip(
                    shape = MaterialTheme.shapes.small,
                    selected = minutes in offsets,
                    onClick = { onToggle(minutes) },
                    label = {
                        Text(
                            if (minutes == 0) {
                                stringResource(Res.string.auto_at_start)
                            } else {
                                stringResource(Res.string.auto_before, ReminderLabels.duration(minutes))
                            },
                        )
                    },
                )
            }
        }
    }
}
