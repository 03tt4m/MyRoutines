package it.matteopinna.myroutines.feature.calendar.presentation.quick

import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.designsystem.component.FieldCaption
import it.matteopinna.myroutines.designsystem.component.LabelColorPicker
import it.matteopinna.myroutines.designsystem.component.SegmentedPills
import it.matteopinna.myroutines.feature.calendar.domain.TaskKindChoice
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.event_color
import it.matteopinna.myroutines.feature.calendar.resources.quick_kind
import it.matteopinna.myroutines.feature.calendar.resources.quick_kind_normal
import it.matteopinna.myroutines.feature.calendar.resources.quick_kind_quick
import it.matteopinna.myroutines.feature.calendar.resources.quick_kind_timed
import it.matteopinna.myroutines.feature.calendar.resources.quick_type_block
import it.matteopinna.myroutines.feature.calendar.resources.quick_type_event
import it.matteopinna.myroutines.feature.calendar.resources.quick_type_task
import org.jetbrains.compose.resources.stringResource

/** Attività, Evento or Blocco, only for something new. */
@Composable
internal fun TypeLine(type: QuickType, onType: (QuickType) -> Unit) {
    val types = QuickType.entries
    SegmentedPills(
        options =
            listOf(
                stringResource(Res.string.quick_type_task),
                stringResource(Res.string.quick_type_event),
                stringResource(Res.string.quick_type_block),
            ),
        selected = types.indexOf(type),
        onSelected = { onType(types[it]) },
    )
}

@Composable
internal fun KindLine(kind: TaskKindChoice, onKind: (TaskKindChoice) -> Unit) {
    val kinds = TaskKindChoice.entries
    FieldCaption(stringResource(Res.string.quick_kind))
    SegmentedPills(
        options =
            listOf(
                stringResource(Res.string.quick_kind_quick),
                stringResource(Res.string.quick_kind_normal),
                stringResource(Res.string.quick_kind_timed),
            ),
        selected = kinds.indexOf(kind),
        onSelected = { onKind(kinds[it]) },
    )
}

/** The colour: the ones of its Google calendar, or the app's own. */
@Composable
internal fun ColorLine(draft: QuickDraft, onDraft: (QuickDraft) -> Unit) {
    if (draft.type == QuickType.EVENT && draft.calendarId != null) {
        GoogleDots(draft, onDraft)
    } else {
        LabelColorPicker(stringResource(Res.string.event_color), draft.color) { onDraft(draft.copy(color = it)) }
    }
}
