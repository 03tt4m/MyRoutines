package it.matteopinna.myroutines.feature.calendar.presentation.quick

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.core.calendar.CalendarLabel
import it.matteopinna.myroutines.designsystem.component.FieldCaption
import it.matteopinna.myroutines.feature.calendar.data.GoogleLabels
import it.matteopinna.myroutines.feature.calendar.presentation.GoogleColorPicker
import it.matteopinna.myroutines.feature.calendar.presentation.Swatch
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.calendar_label_title
import it.matteopinna.myroutines.feature.calendar.resources.calendar_label_unnamed
import it.matteopinna.myroutines.feature.calendar.resources.google_color_calendar
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

/** The colour of a Google event as dots only; the name of the chosen label is written above them. */
@Composable
internal fun GoogleDots(draft: QuickDraft, onDraft: (QuickDraft) -> Unit) {
    val labels by koinInject<GoogleLabels>().observe().collectAsStateWithLifecycle(emptyMap())
    val offered = draft.calendarId?.let { labels[it] }.orEmpty()
    if (offered.isEmpty()) {
        GoogleColorPicker(draft.color) { onDraft(draft.copy(color = it, labelId = null)) }
    } else {
        LabelDots(offered, draft.labelId) { label ->
            onDraft(draft.copy(color = label?.color ?: 0, labelId = label?.id ?: ""))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LabelDots(labels: List<CalendarLabel>, selected: String?, onSelect: (CalendarLabel?) -> Unit) {
    val chosen = labels.firstOrNull { it.id == selected }
    val own = stringResource(Res.string.google_color_calendar)
    val unnamed = stringResource(Res.string.calendar_label_unnamed)
    val name = chosen?.let { it.name.ifBlank { unnamed } } ?: own
    FieldCaption("${stringResource(Res.string.calendar_label_title)}: $name")
    FlowRow {
        Swatch(null, own, chosen == null) { onSelect(null) }
        labels.forEach { label ->
            Swatch(Color(label.color), label.name.ifBlank { unnamed }, label == chosen) { onSelect(label) }
        }
    }
}
