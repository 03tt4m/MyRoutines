package it.matteopinna.myroutines.feature.calendar.presentation.review

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.Button
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.domain.planner.DayProfile
import it.matteopinna.myroutines.feature.calendar.domain.planner.Scored
import it.matteopinna.myroutines.feature.calendar.domain.review.PlanReview
import it.matteopinna.myroutines.feature.calendar.presentation.longLabel
import it.matteopinna.myroutines.feature.calendar.presentation.planner.label
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.week_close
import it.matteopinna.myroutines.feature.calendar.resources.week_closed
import it.matteopinna.myroutines.feature.calendar.resources.week_note
import it.matteopinna.myroutines.feature.calendar.resources.week_remove
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun TaskLine(
    scored: Scored,
    detail: String,
    highlight: Boolean,
    days: List<LocalDate>,
    today: LocalDate,
    moveLabel: String,
    onOpen: () -> Unit,
    onMove: (LocalDate?) -> Unit,
    canRemove: Boolean,
) {
    var menu by remember { mutableStateOf(false) }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClick = onOpen)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                scored.candidate.title,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                detail,
                style = MaterialTheme.typography.bodySmall,
                color =
                    if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (days.isNotEmpty() || canRemove) {
            Box {
                TextButton(onClick = { menu = true }) { Text(moveLabel) }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    days.forEach { day ->
                        DropdownMenuItem(
                            text = { Text(day.longLabel(today)) },
                            onClick = {
                                menu = false
                                onMove(day)
                            },
                        )
                    }
                    if (canRemove) {
                        DropdownMenuItem(
                            text = { Text(stringResource(Res.string.week_remove)) },
                            onClick = {
                                menu = false
                                onMove(null)
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun ProfileMenu(profile: DayProfile, enabled: Boolean, onSelected: (DayProfile) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        TextButton(onClick = { open = true }, enabled = enabled) {
            Text(stringResource(profile.label()))
            Icon(Icons.Rounded.ArrowDropDown, contentDescription = null)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DayProfile.entries.forEach { option ->
                DropdownMenuItem(
                    text = { Text(stringResource(option.label())) },
                    onClick = {
                        open = false
                        onSelected(option)
                    },
                )
            }
        }
    }
}

@Composable
internal fun WeekNote(saved: PlanReview?, onClose: (String) -> Unit) {
    var note by rememberSaveable(saved) { mutableStateOf(saved?.note.orEmpty()) }
    Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        if (saved != null) {
            Text(
                stringResource(Res.string.week_closed),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text(stringResource(Res.string.week_note)) },
            minLines = 3,
            modifier = Modifier.fillMaxWidth(),
        )
        Button(onClick = { onClose(note) }) { Text(stringResource(Res.string.week_close)) }
    }
}
