package it.matteopinna.myroutines.feature.tasks.presentation.editor

import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.historyStamp
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.designsystem.component.HistoryDialog
import it.matteopinna.myroutines.designsystem.component.HistoryLine
import it.matteopinna.myroutines.feature.tasks.domain.StateHistoryEntry
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.close
import it.matteopinna.myroutines.feature.tasks.resources.history_none
import it.matteopinna.myroutines.feature.tasks.resources.state_TODO
import it.matteopinna.myroutines.feature.tasks.resources.state_history_change
import it.matteopinna.myroutines.feature.tasks.resources.state_history_reason
import it.matteopinna.myroutines.feature.tasks.resources.state_history_title
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import kotlin.time.Clock

/** State transitions of the task, newest first, with the optional reason (spec §3 States). */
@Composable
internal fun StateHistoryDialog(history: List<StateHistoryEntry>, onDismiss: () -> Unit) {
    val zone = koinInject<ZoneProvider>().current()
    val today = koinInject<Clock>().today(zone)
    val lines =
        history.sortedByDescending { it.changedAt }.map { entry ->
            HistoryLine(
                at = historyStamp(entry.changedAt, zone, today),
                change =
                    stringResource(
                        Res.string.state_history_change,
                        stringResource(entry.fromState?.label() ?: Res.string.state_TODO),
                        stringResource(entry.toState.label()),
                    ),
                note = entry.reason?.let { stringResource(Res.string.state_history_reason, it) },
            )
        }
    HistoryDialog(
        title = stringResource(Res.string.state_history_title),
        lines = lines,
        emptyText = stringResource(Res.string.history_none),
        closeLabel = stringResource(Res.string.close),
        onDismiss = onDismiss,
    )
}
