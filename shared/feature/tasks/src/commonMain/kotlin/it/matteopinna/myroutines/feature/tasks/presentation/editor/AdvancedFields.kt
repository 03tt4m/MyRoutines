package it.matteopinna.myroutines.feature.tasks.presentation.editor

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.editor_advanced
import it.matteopinna.myroutines.feature.tasks.resources.editor_anticipate
import it.matteopinna.myroutines.feature.tasks.resources.editor_anticipate_hint
import it.matteopinna.myroutines.feature.tasks.resources.editor_earliest_after_due
import it.matteopinna.myroutines.feature.tasks.resources.editor_earliest_date
import it.matteopinna.myroutines.feature.tasks.resources.editor_opportunistic
import it.matteopinna.myroutines.feature.tasks.resources.editor_opportunistic_hint
import it.matteopinna.myroutines.feature.tasks.resources.editor_planned_before_earliest
import it.matteopinna.myroutines.feature.tasks.resources.editor_preferred_date
import it.matteopinna.myroutines.feature.tasks.resources.editor_start_after_due
import it.matteopinna.myroutines.feature.tasks.resources.editor_start_date
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

/** Fields used less often, closed until asked for; an error in them opens the card. */
@Composable
internal fun AdvancedSection(
    taskId: String,
    details: TaskDetails,
    today: LocalDate,
    onChange: (TaskDetails) -> Unit,
) {
    var opened by rememberSaveable(taskId) { mutableStateOf(false) }
    val open = opened || details.startsAfterDue || details.earliestAfterDue || details.plannedTooEarly
    EditorCard {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Button) { opened = !open },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(Res.string.editor_advanced),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
            )
            Icon(
                if (open) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
            )
        }
        if (open) {
            DateRow(
                label = stringResource(Res.string.editor_start_date),
                date = details.startDate,
                today = today,
                onDateChange = { onChange(details.copy(startDate = it)) },
            )
            if (details.startsAfterDue) StartAfterDueText()
            EarliestDateRow(details, today, onChange)
            DateRow(
                label = stringResource(Res.string.editor_preferred_date),
                date = details.preferredDate,
                today = today,
                onDateChange = { onChange(details.copy(preferredDate = it)) },
            )
            SwitchRow(
                title = stringResource(Res.string.editor_opportunistic),
                hint = stringResource(Res.string.editor_opportunistic_hint),
                checked = details.opportunistic,
                onCheckedChange = { onChange(details.copy(opportunistic = it)) },
            )
            SwitchRow(
                title = stringResource(Res.string.editor_anticipate),
                hint = stringResource(Res.string.editor_anticipate_hint),
                checked = details.canAnticipate,
                onCheckedChange = { onChange(details.copy(canAnticipate = it)) },
            )
            DifficultySelector(details.difficulty, onSelected = { onChange(details.copy(difficulty = it)) })
        }
    }
}

@Composable
private fun EarliestDateRow(
    details: TaskDetails,
    today: LocalDate,
    onChange: (TaskDetails) -> Unit,
) {
    DateRow(
        label = stringResource(Res.string.editor_earliest_date),
        date = details.earliestDate,
        today = today,
        onDateChange = { onChange(details.copy(earliestDate = it)) },
    )
    if (details.earliestAfterDue) ErrorText(stringResource(Res.string.editor_earliest_after_due))
    if (details.plannedTooEarly) ErrorText(stringResource(Res.string.editor_planned_before_earliest))
}

@Composable
internal fun StartAfterDueText() = ErrorText(stringResource(Res.string.editor_start_after_due))
