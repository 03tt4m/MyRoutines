package it.matteopinna.myroutines.notifications.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.CardTitle
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.notifications.data.ReminderPreferences
import it.matteopinna.myroutines.notifications.data.ReminderSettings
import it.matteopinna.myroutines.notifications.domain.ReminderAnchor
import it.matteopinna.myroutines.notifications.domain.ReminderLabels
import it.matteopinna.myroutines.notifications.domain.ReminderRepository
import it.matteopinna.myroutines.notifications.domain.ReminderSpec
import it.matteopinna.myroutines.notifications.domain.ReminderTarget
import it.matteopinna.myroutines.notifications.domain.ReminderTargetType
import it.matteopinna.myroutines.notifications.domain.fitTo
import it.matteopinna.myroutines.notifications.resources.Res
import it.matteopinna.myroutines.notifications.resources.reminder_add
import it.matteopinna.myroutines.notifications.resources.reminder_hint_routine
import it.matteopinna.myroutines.notifications.resources.reminder_hint_task
import it.matteopinna.myroutines.notifications.resources.reminder_important
import it.matteopinna.myroutines.notifications.resources.reminder_no_date
import it.matteopinna.myroutines.notifications.resources.reminder_remove
import it.matteopinna.myroutines.notifications.resources.reminders_disabled
import it.matteopinna.myroutines.notifications.resources.reminders_title
import it.matteopinna.myroutines.notifications.resources.repeat_summary
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

/**
 * The reminders of one item, as a list with "Aggiungi promemoria". Stateless: the editor owns the list.
 * [anchors] are the moments the item has now (a task without dates has none); [timed] tells whether an
 * anchor has a time of day, which decides between "10 minuti prima" and "il giorno prima alle 9:00".
 */
@Composable
fun RemindersField(
    type: ReminderTargetType,
    reminders: List<ReminderSpec>,
    anchors: List<ReminderAnchor>,
    timed: (ReminderAnchor) -> Boolean,
    onChange: (List<ReminderSpec>) -> Unit,
    modifier: Modifier = Modifier,
    /** True when the field is a card of its own, with the title the other cards have. */
    asCard: Boolean = false,
) {
    val settings = koinInject<ReminderSettings>()
    val preferences by remember(settings) { settings.observe() }.collectAsState(ReminderPreferences())
    var adding by rememberSaveable { mutableStateOf(false) }

    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight)) {
        if (asCard) {
            CardTitle(stringResource(Res.string.reminders_title))
        } else {
            Text(
                stringResource(Res.string.reminders_title),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (!preferences.enabled && reminders.isNotEmpty()) {
            Hint(stringResource(Res.string.reminders_disabled), modifier = Modifier.padding(vertical = 4.dp))
        }
        reminders.forEach { spec ->
            ReminderRow(
                label = reminderLabel(spec, anchors, timed, preferences.defaultMinute),
                important = spec.important,
                onRemove = { onChange(reminders - spec) },
            )
        }
        if (anchors.isEmpty()) {
            Hint(
                stringResource(
                    if (type ==
                        ReminderTargetType.ROUTINE
                    ) {
                        Res.string.reminder_hint_routine
                    } else {
                        Res.string.reminder_hint_task
                    },
                ),
                modifier = Modifier.padding(vertical = 4.dp),
            )
        } else {
            TextButton(onClick = { adding = true }) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(Res.string.reminder_add))
            }
        }
    }

    if (adding && anchors.isNotEmpty()) {
        AddReminderDialog(
            anchors = anchors,
            timed = timed,
            defaultMinute = preferences.defaultMinute,
            onDismiss = { adding = false },
            onAdd = { spec ->
                adding = false
                if (spec !in reminders) onChange(reminders + spec)
            },
        )
    }
}

/** [RemindersField] saved as soon as it changes, for editors that save every field right away. */
@Composable
fun LiveRemindersField(
    target: ReminderTarget,
    anchors: List<ReminderAnchor>,
    timed: (ReminderAnchor) -> Boolean,
    modifier: Modifier = Modifier,
) {
    val repository = koinInject<ReminderRepository>()
    val reminders by remember(target) { repository.observe(target) }.collectAsState(emptyList())
    val scope = rememberCoroutineScope()
    RemindersField(
        type = target.type,
        reminders = reminders,
        anchors = anchors,
        timed = timed,
        onChange = { specs -> scope.launch { repository.replace(target, specs) } },
        modifier = modifier,
    )
}

@Composable
private fun reminderLabel(
    spec: ReminderSpec,
    anchors: List<ReminderAnchor>,
    timed: (ReminderAnchor) -> Boolean,
    defaultMinute: Int,
): String {
    val text = ReminderLabels.describe(spec.fitTo(timed(spec.anchor)), timed(spec.anchor), defaultMinute)
    val repeated =
        spec.repeat
            ?.let {
                " · " + stringResource(Res.string.repeat_summary, it.everyMinutes, it.times)
            }.orEmpty()
    return repeated.let { suffix -> anchoredLabel(spec, anchors, text) + suffix }
}

@Composable
private fun anchoredLabel(spec: ReminderSpec, anchors: List<ReminderAnchor>, text: String): String =
    when {
        spec.anchor !in anchors -> "$text (${stringResource(Res.string.reminder_no_date)})"
        anchors.size > 1 -> "${ReminderLabels.anchorLabel(spec.anchor)}: ${text.replaceFirstChar { it.lowercase() }}"
        else -> text
    }

@Composable
private fun ReminderRow(label: String, important: Boolean, onRemove: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            if (important) Icons.Rounded.Warning else Icons.Rounded.Notifications,
            contentDescription = if (important) stringResource(Res.string.reminder_important) else null,
            tint = if (important) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(12.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        IconButton(onClick = onRemove) {
            Icon(Icons.Rounded.Close, contentDescription = stringResource(Res.string.reminder_remove))
        }
    }
}
