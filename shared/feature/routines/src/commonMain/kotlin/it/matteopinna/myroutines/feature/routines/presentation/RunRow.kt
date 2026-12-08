package it.matteopinna.myroutines.feature.routines.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.core.time.shortDateLabel
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.feature.routines.domain.Routine
import it.matteopinna.myroutines.feature.routines.domain.RoutineRun
import it.matteopinna.myroutines.feature.routines.domain.RunSource
import it.matteopinna.myroutines.feature.routines.resources.Res
import it.matteopinna.myroutines.feature.routines.resources.history_result
import it.matteopinna.myroutines.feature.routines.resources.history_spontaneous
import it.matteopinna.myroutines.feature.routines.resources.history_steps
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun RunRow(
    run: RoutineRun,
    routine: Routine?,
    today: LocalDate,
    onOpen: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(colors.surfaceContainerLow)
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClick = onOpen)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            shortDateLabel(run.day, today) + " · " + stringResource(run.state.label()),
            style = MaterialTheme.typography.titleSmall,
        )
        val details =
            buildList {
                if (routine?.hasVariantChoice == true) add(variantName(run.variant, routine))
                run.declared.quantity?.let { add("$it ${routine?.quantityUnit.orEmpty()}".trim()) }
                if (run.declared.resultReached == true) add(stringResource(Res.string.history_result))
                run.endedAt?.let { add(clockText(run.activeTimeAt(it))) }
                if (run.stepCount > 0) add(stringResource(Res.string.history_steps, run.doneCount, run.stepCount))
                if (run.source == RunSource.SPONTANEOUS) add(stringResource(Res.string.history_spontaneous))
            }
        Text(details.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        if (run.notes.isNotBlank()) {
            Text(run.notes, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant, maxLines = 2)
        }
    }
}
