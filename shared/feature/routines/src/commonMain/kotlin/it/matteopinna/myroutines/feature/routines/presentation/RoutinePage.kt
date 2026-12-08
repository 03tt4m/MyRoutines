package it.matteopinna.myroutines.feature.routines.presentation

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.designsystem.component.SummaryCard
import it.matteopinna.myroutines.feature.routines.domain.Routine
import it.matteopinna.myroutines.feature.routines.resources.Res
import it.matteopinna.myroutines.feature.routines.resources.editor_days
import it.matteopinna.myroutines.feature.routines.resources.editor_notes
import it.matteopinna.myroutines.feature.routines.resources.editor_steps
import it.matteopinna.myroutines.feature.routines.resources.editor_time
import org.jetbrains.compose.resources.stringResource

private const val CLOCK_LENGTH = 5

/** The routine as it is; "Modifica" opens the form. */
@Composable
internal fun RoutinePage(routine: Routine) {
    Text(routine.title, style = MaterialTheme.typography.titleLarge)
    SummaryCard(
        listOf(
            stringResource(Res.string.editor_days) to scheduleText(routine.schedule),
            stringResource(Res.string.editor_time) to routine.preferredTime?.toString()?.take(CLOCK_LENGTH),
            stringResource(Res.string.editor_steps) to
                routine.steps.joinToString("\n") { it.title }.ifEmpty { null },
            stringResource(Res.string.editor_notes) to routine.notes,
        ),
    )
}
