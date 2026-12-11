package it.matteopinna.myroutines.feature.routines.presentation

import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.core.time.shortDateLabel
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.designsystem.component.HistoryLine
import it.matteopinna.myroutines.feature.routines.domain.Routine
import it.matteopinna.myroutines.feature.routines.domain.RoutineRun
import it.matteopinna.myroutines.feature.routines.domain.RunSource
import it.matteopinna.myroutines.feature.routines.resources.Res
import it.matteopinna.myroutines.feature.routines.resources.history_result
import it.matteopinna.myroutines.feature.routines.resources.history_spontaneous
import it.matteopinna.myroutines.feature.routines.resources.history_steps
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource

/** One run as a line of the history: when it started, how it went and what was declared. */
@Composable
internal fun runLine(
    run: RoutineRun,
    routine: Routine?,
    today: LocalDate,
    zone: TimeZone,
    onOpen: () -> Unit,
): HistoryLine {
    val time = run.startedAt.toLocalDateTime(zone).time
    val clock = "${time.hour.toString().padStart(2, '0')}:${time.minute.toString().padStart(2, '0')}"
    val details =
        buildList {
            add(stringResource(run.state.label()))
            if (routine?.hasVariantChoice == true) add(variantName(run.variant, routine))
            run.declared.quantity?.let { add("$it ${routine?.quantityUnit.orEmpty()}".trim()) }
            if (run.declared.resultReached == true) add(stringResource(Res.string.history_result))
            run.endedAt?.let { add(clockText(run.activeTimeAt(it))) }
            if (run.stepCount > 0) add(stringResource(Res.string.history_steps, run.doneCount, run.stepCount))
            if (run.source == RunSource.SPONTANEOUS) add(stringResource(Res.string.history_spontaneous))
        }
    return HistoryLine(
        at = "${shortDateLabel(run.day, today)}, $clock",
        change = details.joinToString(" · "),
        note = run.notes.takeIf { it.isNotBlank() },
        onClick = onOpen,
    )
}
