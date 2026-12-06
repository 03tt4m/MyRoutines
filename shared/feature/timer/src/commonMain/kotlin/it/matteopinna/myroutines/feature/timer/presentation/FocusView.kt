package it.matteopinna.myroutines.feature.timer.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.timer.domain.InterruptionCategory
import it.matteopinna.myroutines.feature.timer.domain.TimerSession
import it.matteopinna.myroutines.feature.timer.resources.Res
import it.matteopinna.myroutines.feature.timer.resources.focus_exit
import it.matteopinna.myroutines.feature.timer.resources.overtime
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

/**
 * Full-screen focus on the running session (spec §6 Focus mode): the clock, the few controls that
 * matter, the notes and, when the session is for a task, its checklist. Navigation is hidden by the shell.
 */
@Composable
internal fun FocusView(
    session: TimerSession,
    now: Instant,
    onExit: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onFinish: () -> Unit,
    onStartBreak: () -> Unit,
    onInterruption: (InterruptionCategory) -> Unit,
    onNotesChange: (String) -> Unit,
    taskChecklist: @Composable (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val elapsed = session.elapsedAt(now)
    val remaining = session.remainingAt(now)
    val overtime = remaining != null && remaining.isNegative()
    val clock =
        when {
            remaining == null -> clockText(elapsed)
            overtime -> "+" + clockText(-remaining)
            else -> clockText(remaining, roundUp = true)
        }
    // Typed text lives here: the saved value comes back late (debounced) and must not move the cursor.
    var notes by remember(session.id) { mutableStateOf(session.notes) }

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = AppTheme.spacing.pageHorizontal, vertical = AppTheme.spacing.pageTop),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                kindLabel(session, now),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onExit) {
                Icon(Icons.Rounded.Close, contentDescription = stringResource(Res.string.focus_exit))
            }
        }
        Column(
            Modifier.widthIn(max = 560.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            if (session.title.isNotBlank()) {
                Text(
                    session.title,
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            FocusClock(session, elapsed, clock, overtime)

            FocusControls(session, onPause, onResume, onFinish, onStartBreak)

            if (session.isPaused) {
                InterruptionPicker(selected = session.openInterruption?.category, onSelected = onInterruption)
            }

            if (!session.kind.isBreak) {
                FocusNotes(notes, session.taskId, taskChecklist) {
                    notes = it
                    onNotesChange(it)
                }
            }

            Spacer(Modifier.height(32.dp))
        }
    }
}
