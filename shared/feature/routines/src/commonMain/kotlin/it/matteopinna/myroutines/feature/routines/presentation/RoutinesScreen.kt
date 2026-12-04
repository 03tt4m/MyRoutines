package it.matteopinna.myroutines.feature.routines.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.component.EmptyState
import it.matteopinna.myroutines.designsystem.component.InboxConversion
import it.matteopinna.myroutines.designsystem.component.LayoutWidths
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.component.rememberInboxDraft
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.routines.resources.Res
import it.matteopinna.myroutines.feature.routines.resources.select_hint
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private const val EDIT = "edit:"
private const val RUN = "run:"
private const val HISTORY = "history:"

/**
 * Routines: list on the left, editor or run on the right on wide windows. On phones the editor or
 * the run replaces the list, and back returns to it. The history of a routine opens from its editor.
 * [openRunId] comes from Oggi.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun RoutinesScreen(
    title: String,
    modifier: Modifier = Modifier,
    openRunId: String? = null,
    onOpenRunHandled: () -> Unit = {},
    conversion: InboxConversion = InboxConversion(),
) {
    val viewModel = koinViewModel<RoutinesViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    ShowMessages(viewModel.messages)
    // "edit:<id>" (blank id = new routine) or "run:<id>": a String survives configuration changes.
    var selection by rememberSaveable { mutableStateOf<String?>(null) }
    var inboxDraft by rememberInboxDraft(conversion) { selection = EDIT }
    LaunchedEffect(openRunId) {
        if (openRunId != null) {
            selection = RUN + openRunId
            onOpenRunHandled()
        }
    }

    val close = { selection = null }
    val detail: @Composable (String) -> Unit = { current ->
        when {
            current.startsWith(RUN) -> {
                RunView(runId = current.removePrefix(RUN), onClose = close)
            }

            current.startsWith(HISTORY) -> {
                val routineId = current.removePrefix(HISTORY)
                RoutineHistory(
                    routineId = routineId,
                    onClose = { selection = EDIT + routineId },
                    onOpenRun = { selection = RUN + it },
                )
            }

            else -> {
                val prefill = inboxDraft.takeIf { current == EDIT }
                RoutineEditor(
                    routineId = current.removePrefix(EDIT),
                    prefill = prefill,
                    onClose = close,
                    onSaved = {
                        if (prefill != null) {
                            inboxDraft = null
                            conversion.onSaved(prefill, it)
                        }
                        selection = EDIT + it
                    },
                    onHistory = { selection = HISTORY + it },
                    onDuplicated = { selection = EDIT + it },
                )
            }
        }
    }
    val list: @Composable (Modifier, Boolean) -> Unit = { listModifier, wide ->
        RoutineList(
            title = title,
            state = state,
            selectedId = selection?.takeIf { wide && it.startsWith(EDIT) }?.removePrefix(EDIT),
            onNew = {
                inboxDraft = null
                selection = EDIT
            },
            onOpen = { selection = EDIT + it.id },
            onStart = { routine, variant -> viewModel.start(routine, variant) { runId -> selection = RUN + runId } },
            onResume = { selection = RUN + it.id },
            onSkip = viewModel::skipToday,
            modifier = listModifier,
        )
    }

    BoxWithConstraints(modifier.fillMaxSize()) {
        val wide = maxWidth >= LayoutWidths.wideFrom
        val listWidth = minOf(maxWidth * 0.46f, LayoutWidths.listMax)
        val current = selection
        if (wide) {
            Row(Modifier.fillMaxSize()) {
                list(Modifier.width(listWidth).fillMaxHeight(), true)
                Box(Modifier.weight(1f).fillMaxHeight().padding(start = AppTheme.spacing.cardGap)) {
                    if (current == null) {
                        EmptyState(stringResource(Res.string.select_hint), Modifier.padding(top = 72.dp))
                    } else {
                        detail(current)
                    }
                }
            }
        } else if (current == null) {
            list(Modifier.fillMaxSize(), false)
        } else {
            BackHandler { selection = null }
            detail(current)
        }
    }
}
