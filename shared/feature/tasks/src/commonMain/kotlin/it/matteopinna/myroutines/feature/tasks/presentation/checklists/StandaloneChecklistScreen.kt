package it.matteopinna.myroutines.feature.tasks.presentation.checklists

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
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
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.database.ChecklistProgress
import it.matteopinna.myroutines.database.StandaloneChecklist
import it.matteopinna.myroutines.designsystem.component.Button
import it.matteopinna.myroutines.designsystem.component.EmptyState
import it.matteopinna.myroutines.designsystem.component.LayoutWidths
import it.matteopinna.myroutines.designsystem.component.PageHeader
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.checklist_delete_text
import it.matteopinna.myroutines.feature.tasks.resources.checklist_delete_title
import it.matteopinna.myroutines.feature.tasks.resources.checklist_empty
import it.matteopinna.myroutines.feature.tasks.resources.checklist_new
import it.matteopinna.myroutines.feature.tasks.resources.checklist_pick
import it.matteopinna.myroutines.feature.tasks.resources.checklist_title
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** What the right-hand pane (or the whole page on a phone) shows. */
private enum class Pane { NONE, DETAIL, EDIT, CREATE }

/**
 * The checklists: the list with each one's progress, the open checklist beside it (a wide window) or in its
 * place (phone), and a separate form to create or change one. [openId] opens one when a link asked for it.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun StandaloneChecklistScreen(
    viewModel: StandaloneChecklistViewModel = koinViewModel(),
    openId: String? = null,
    onOpened: () -> Unit = {},
) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val lists: List<StandaloneChecklist> by viewModel.checklists.collectAsStateWithLifecycle(
        lifecycle = lifecycle,
        initialValue = emptyList(),
    )
    val progress by viewModel.progress.collectAsStateWithLifecycle(lifecycle = lifecycle, initialValue = emptyMap())
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    var paneName by rememberSaveable { mutableStateOf(Pane.NONE.name) }
    var confirmDeleteId by remember { mutableStateOf<String?>(null) }
    val pane = Pane.valueOf(paneName)
    val show: (Pane) -> Unit = { paneName = it.name }

    LaunchedEffect(openId) {
        if (openId != null) {
            selectedId = openId
            show(Pane.DETAIL)
            onOpened()
        }
    }
    // A checklist that is gone (deleted, or not loaded yet) closes its pane.
    val selected = lists.firstOrNull { it.id == selectedId }
    val effective = if (selected == null && pane != Pane.CREATE) Pane.NONE else pane

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = LayoutWidths.isWide(maxWidth)
        // Reading a checklist stays beside the list; writing one (new or edit) is a page of its own.
        val writing = effective == Pane.EDIT || effective == Pane.CREATE
        val spacing = AppTheme.spacing
        Column(Modifier.fillMaxSize().padding(horizontal = spacing.pageHorizontal)) {
            PageHeader(stringResource(Res.string.checklist_title)) {
                Button(onClick = { show(Pane.CREATE) }) { Text(stringResource(Res.string.checklist_new)) }
            }
            if (effective != Pane.NONE) {
                BackHandler { show(if (effective == Pane.EDIT) Pane.DETAIL else Pane.NONE) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.sectionGap)) {
                if (effective == Pane.NONE || (wide && !writing)) {
                    Column(Modifier.widthIn(max = if (wide) LayoutWidths.listMax else LayoutWidths.contentMax)) {
                        ChecklistList(lists, progress, selectedId.takeIf { wide }) {
                            selectedId = it
                            show(Pane.DETAIL)
                        }
                    }
                }
                if (effective != Pane.NONE) {
                    Column(Modifier.weight(1f, fill = false).widthIn(max = LayoutWidths.contentMax)) {
                        ChecklistPane(
                            pane = effective,
                            selected = selected,
                            progress = progress[selected?.id],
                            viewModel = viewModel,
                            showBack = !wide || writing,
                            show = show,
                            onCreated = {
                                selectedId = it
                                show(Pane.DETAIL)
                            },
                            onAskDelete = { confirmDeleteId = it },
                        )
                    }
                }
            }
        }
    }

    confirmDeleteId?.let { id ->
        ConfirmChecklistDelete(
            title = Res.string.checklist_delete_title,
            text = Res.string.checklist_delete_text,
            onDismiss = { confirmDeleteId = null },
        ) {
            viewModel.deleteChecklist(id)
            confirmDeleteId = null
            selectedId = null
            show(Pane.NONE)
        }
    }
}

@Composable
private fun ChecklistPane(
    pane: Pane,
    selected: StandaloneChecklist?,
    progress: ChecklistProgress?,
    viewModel: StandaloneChecklistViewModel,
    showBack: Boolean,
    show: (Pane) -> Unit,
    onCreated: (String) -> Unit,
    onAskDelete: (String) -> Unit,
) {
    when {
        pane == Pane.CREATE -> {
            ChecklistForm(
                initial = null,
                onSave = { draft, titles -> viewModel.create(draft, titles, onCreated) },
                onClose = { show(if (selected != null) Pane.DETAIL else Pane.NONE) },
                onDelete = null,
            )
        }

        selected != null && pane == Pane.EDIT -> {
            ChecklistForm(
                initial = selected,
                onSave = { draft, _ ->
                    viewModel.update(draft)
                    show(Pane.DETAIL)
                },
                onClose = { show(Pane.DETAIL) },
                onDelete = { onAskDelete(selected.id) },
            )
        }

        selected != null -> {
            StandaloneChecklistDetailScreen(
                viewModel = viewModel,
                checklist = selected,
                progress = progress,
                onEdit = { show(Pane.EDIT) },
                onBack = { show(Pane.NONE) },
                showBack = showBack,
            )
        }

        else -> {
            EmptyState(stringResource(Res.string.checklist_pick))
        }
    }
}

@Composable
private fun ChecklistList(
    lists: List<StandaloneChecklist>,
    progress: Map<String, ChecklistProgress>,
    selectedId: String?,
    onOpen: (String) -> Unit,
) {
    if (lists.isEmpty()) {
        EmptyState(stringResource(Res.string.checklist_empty))
    } else {
        ChecklistCards(lists, progress, selectedId, onOpen)
    }
}
