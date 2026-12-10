package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.core.calendar.GoogleColorLabels
import it.matteopinna.myroutines.core.calendar.GoogleEventColors
import it.matteopinna.myroutines.feature.calendar.data.GoogleLabels
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.google_color_calendar
import it.matteopinna.myroutines.feature.calendar.resources.google_color_title
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

/** The labels of the event's calendar when it has them, else the colours of Google's older palette. */
@Composable
internal fun GoogleEventColorField(
    calendarId: String?,
    color: Int,
    labelId: String?,
    onChange: (color: Int, labelId: String?) -> Unit,
) {
    val labels by koinInject<GoogleLabels>().observe().collectAsStateWithLifecycle(emptyMap())
    val offered = calendarId?.let { labels[it] }.orEmpty()
    if (offered.isEmpty()) {
        GoogleColorPicker(color) { onChange(it, null) }
    } else {
        GoogleLabelPicker(offered, labelId) { label -> onChange(label?.color ?: 0, label?.id ?: "") }
    }
}

/**
 * The colour of a Google event: the calendar's own or one of the eleven Google offers, each shown with the
 * name the user gave it (or Google's). [color] is the ARGB of the colour, 0 for the calendar's.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GoogleColorPicker(color: Int, onChange: (Int) -> Unit) {
    val labels by koinInject<GoogleColorLabels>().observe().collectAsStateWithLifecycle(emptyMap())
    val calendarName = stringResource(Res.string.google_color_calendar)
    val chosen = GoogleEventColors.idFor(color)
    val shownName =
        chosen?.let { id -> labels[id]?.label?.ifBlank { null } ?: GoogleEventColors.byId(id)?.name } ?: calendarName
    EditorCard {
        Text(stringResource(Res.string.google_color_title), style = MaterialTheme.typography.bodyLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Swatch(null, calendarName, selected = chosen == null) { onChange(0) }
            GoogleEventColors.all.forEach { option ->
                val name = labels[option.id]?.label?.ifBlank { null } ?: option.name
                Swatch(Color(option.argb), name, selected = chosen == option.id) { onChange(option.argb) }
            }
        }
        Text(shownName, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
internal fun Swatch(color: Color?, name: String, selected: Boolean, onSelect: () -> Unit) {
    Box(
        Modifier
            .size(44.dp)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect)
            .semantics { contentDescription = name },
        contentAlignment = Alignment.Center,
    ) {
        val ring = if (selected) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape) else Modifier
        val fill = color ?: MaterialTheme.colorScheme.surfaceContainerHighest
        Box(
            Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(fill)
                .then(ring),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Icon(
                    Icons.Rounded.Check,
                    contentDescription = null,
                    tint = if (color == null) MaterialTheme.colorScheme.onSurface else Color.White,
                )
            }
        }
    }
}
