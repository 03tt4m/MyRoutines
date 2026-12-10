package it.matteopinna.myroutines.feature.calendar.presentation.quick

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.component.Button
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.domain.TaskKindChoice
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.cancel
import it.matteopinna.myroutines.feature.calendar.resources.quick_more
import it.matteopinna.myroutines.feature.calendar.resources.quick_title
import it.matteopinna.myroutines.feature.calendar.resources.save
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

/**
 * The small card of the calendar: the few things changed often. [onMore] opens the full page with what is on
 * the card; it is also called, with no values, when the item cannot be edited here.
 */
@Composable
internal fun QuickDialog(
    target: QuickTarget,
    today: LocalDate,
    viewModel: QuickViewModel,
    onMore: (QuickDraft?) -> Unit,
    onClose: () -> Unit,
) {
    var draft by remember(target) { mutableStateOf<QuickDraft?>(null) }
    LaunchedEffect(target) {
        val loaded = viewModel.load(target)
        if (loaded == null) onMore(null) else draft = loaded
    }
    val shown = draft ?: return
    val creating = target is QuickTarget.New
    AlertDialog(
        onDismissRequest = onClose,
        title = if (creating) null else ({ Text(shown.title) }),
        text = { QuickContent(shown, creating, today, viewModel) { draft = it } },
        confirmButton = {
            Button(
                onClick = {
                    viewModel.save(target, shown)
                    onClose()
                },
                enabled = !creating || shown.title.isNotBlank(),
            ) { Text(stringResource(Res.string.save)) }
        },
        dismissButton = {
            // A new task has no page until it exists, so it needs a name first.
            TextButton(
                onClick = { onMore(shown) },
                enabled = !(creating && shown.type == QuickType.TASK && shown.title.isBlank()),
            ) { Text(stringResource(Res.string.quick_more)) }
            TextButton(onClick = onClose) { Text(stringResource(Res.string.cancel)) }
        },
    )
}

@Composable
private fun QuickContent(
    draft: QuickDraft,
    creating: Boolean,
    today: LocalDate,
    viewModel: QuickViewModel,
    onDraft: (QuickDraft) -> Unit,
) {
    val calendars by viewModel.writableCalendars.collectAsStateWithLifecycle(emptyList())
    val focus = remember { FocusRequester() }
    Column(
        Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
    ) {
        if (creating) {
            TypeLine(draft.type) { onDraft(draft.copy(type = it, color = 0, labelId = null)) }
            OutlinedTextField(
                value = draft.title,
                onValueChange = { onDraft(draft.copy(title = it)) },
                label = { Text(stringResource(Res.string.quick_title)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
            )
            LaunchedEffect(Unit) { focus.requestFocus() }
        }
        DayLine(draft.day, today) { onDraft(draft.copy(day = it)) }
        val task = draft.type == QuickType.TASK
        // An all-day event has no time to move.
        if (task || draft.minute != null) StartLine(draft.minute) { onDraft(draft.copy(minute = it)) }
        if (task) KindLine(draft.kind) { onDraft(draft.copy(kind = it)) }
        val timed = if (task) draft.kind == TaskKindChoice.TIMED else draft.minute != null
        if (timed) DurationLine(draft.minutes.coerceAtLeast(STEP_MINUTES)) { onDraft(draft.copy(minutes = it)) }
        if (!task) CalendarLines(draft, calendars, withLocal = creating, onDraft)
    }
}
