package it.matteopinna.myroutines.app.shell

import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.feature.tasks.presentation.checklists.StandaloneChecklistScreen

/** The checklists, opened on one of them when a link asked for it. */
@Composable
internal fun ChecklistDestination(shell: ShellState) {
    StandaloneChecklistScreen(
        openId = shell.pendingChecklistId,
        onOpened = { shell.pendingChecklistId = null },
    )
}
