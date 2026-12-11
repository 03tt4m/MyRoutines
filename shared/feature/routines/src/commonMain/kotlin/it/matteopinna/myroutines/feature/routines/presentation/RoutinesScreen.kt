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
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.core.inbox.InboxDraft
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

/** A run opened from the history: "past:<routine>|<run>". */
private const val PAST = "past:"

private const val LIST_SHARE = 0.46f

/**
 * Routines: list on the left and, on wide windows, the overview of the chosen one beside it; its form and a
 * run are pages of their own. On phones one page at a time, and back returns to the list.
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
    var editing by remember { mutableStateOf(false) }
    LaunchedEffect(openRunId) {
        if (openRunId != null) {
            selection = RUN + openRunId
            onOpenRunHandled()
        }
    }

    val detail: @Composable (String) -> Unit = { current ->
        RoutineDetail(
            current = current,
            inboxDraft = inboxDraft,
            onSelect = { selection = it },
            onEditingChange = { editing = it },
            onPrefillSaved = { prefill, id ->
                inboxDraft = null
                conversion.onSaved(prefill, id)
            },
        )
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
            onTick = viewModel::tick,
            modifier = listModifier,
        )
    }

    val current = selection
    // The form and a run take the whole page; the overview stays beside the list.
    val ownPage = current != null && (current.startsWith(RUN) || (current.startsWith(EDIT) && editing))
    RoutinePanes(modifier, current, ownPage, list, detail, onBack = { selection = selection?.let(::backFrom) })
}

/** Where system back leads: a past run to its routine, the rest to the list. */
internal fun backFrom(selection: String): String? =
    if (selection.startsWith(PAST)) EDIT + selection.removePrefix(PAST).substringBefore('|') else null

/** What the selection points at: a run, or a routine to read and change. */
@Composable
private fun RoutineDetail(
    current: String,
    inboxDraft: InboxDraft?,
    onSelect: (String?) -> Unit,
    onEditingChange: (Boolean) -> Unit,
    onPrefillSaved: (InboxDraft, String) -> Unit,
) {
    val close = { onSelect(null) }
    when {
        current.startsWith(RUN) -> {
            RunView(runId = current.removePrefix(RUN), onClose = close)
        }

        current.startsWith(PAST) -> {
            RunView(runId = current.substringAfter('|'), onClose = { onSelect(backFrom(current)) })
        }

        else -> {
            val routineId = current.removePrefix(EDIT)
            val prefill = inboxDraft.takeIf { current == EDIT }
            RoutineEditor(
                routineId = routineId,
                prefill = prefill,
                onClose = close,
                onSaved = {
                    if (prefill != null) onPrefillSaved(prefill, it)
                    onSelect(EDIT + it)
                },
                onOpenRun = { onSelect("$PAST$routineId|$it") },
                onDuplicated = { onSelect(EDIT + it) },
                onEditingChange = onEditingChange,
            )
        }
    }
}

/**
 * Wide window: the list stays beside the overview (reading); the form and the execution are pages of their own.
 * Narrow window or phone: one page at a time. Back returns to the list.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun RoutinePanes(
    modifier: Modifier,
    current: String?,
    ownPage: Boolean,
    list: @Composable (Modifier, Boolean) -> Unit,
    detail: @Composable (String) -> Unit,
    onBack: () -> Unit,
) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val wide = maxWidth >= LayoutWidths.wideFrom
        val listWidth = minOf(maxWidth * LIST_SHARE, LayoutWidths.listMax)
        if (current != null) BackHandler { onBack() }
        if (wide) {
            Row(Modifier.fillMaxSize()) {
                if (!ownPage) list(Modifier.width(listWidth).fillMaxHeight(), true)
                val gap = if (ownPage) 0.dp else AppTheme.spacing.cardGap
                Box(Modifier.weight(1f).fillMaxHeight().padding(start = gap)) {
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
            detail(current)
        }
    }
}
