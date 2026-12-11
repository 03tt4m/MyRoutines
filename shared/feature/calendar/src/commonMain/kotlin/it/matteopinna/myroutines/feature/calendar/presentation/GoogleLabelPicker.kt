package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.core.calendar.CalendarLabel
import it.matteopinna.myroutines.designsystem.component.FilterChip
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.calendar_label_title
import it.matteopinna.myroutines.feature.calendar.resources.calendar_label_unnamed
import it.matteopinna.myroutines.feature.calendar.resources.google_color_calendar
import org.jetbrains.compose.resources.stringResource

/** The labels of the calendar, each with its dot and name; null means the calendar's own colour. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GoogleLabelPicker(labels: List<CalendarLabel>, selected: String?, onSelect: (CalendarLabel?) -> Unit) {
    val chosen = labels.firstOrNull { it.id == selected }
    EditorCard {
        Text(stringResource(Res.string.calendar_label_title), style = MaterialTheme.typography.bodyLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = chosen == null,
                onClick = { onSelect(null) },
                label = { Text(stringResource(Res.string.google_color_calendar)) },
            )
            labels.forEach { label ->
                FilterChip(
                    selected = label == chosen,
                    onClick = { onSelect(label) },
                    label = { Text(label.name.ifBlank { stringResource(Res.string.calendar_label_unnamed) }) },
                    leadingIcon = { Box(Modifier.size(14.dp).clip(CircleShape).background(Color(label.color))) },
                )
            }
        }
    }
}
