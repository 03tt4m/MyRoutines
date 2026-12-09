package it.matteopinna.myroutines.feature.projects.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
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
import it.matteopinna.myroutines.designsystem.component.EmptyState
import it.matteopinna.myroutines.designsystem.component.InboxConversion
import it.matteopinna.myroutines.designsystem.component.LayoutWidths
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.component.SubPageHost
import it.matteopinna.myroutines.designsystem.component.rememberInboxDraft
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.projects.resources.Res
import it.matteopinna.myroutines.feature.projects.resources.project_select_hint
import it.matteopinna.myroutines.feature.projects.resources.state_project_active
import it.matteopinna.myroutines.feature.projects.resources.state_project_archived
import it.matteopinna.myroutines.feature.projects.resources.state_project_cancelled
import it.matteopinna.myroutines.feature.projects.resources.state_project_completed
import it.matteopinna.myroutines.feature.projects.resources.state_project_on_hold
import it.matteopinna.myroutines.feature.tasks.domain.ProjectState
import it.matteopinna.myroutines.feature.tasks.presentation.templates.ProjectFromTemplateDialog
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** New project: the detail pane is open on an empty draft. */
private const val NEW = ""

internal fun ProjectState.label(): StringResource =
    when (this) {
        ProjectState.ACTIVE -> Res.string.state_project_active
        ProjectState.ON_HOLD -> Res.string.state_project_on_hold
        ProjectState.COMPLETED -> Res.string.state_project_completed
        ProjectState.CANCELLED -> Res.string.state_project_cancelled
        ProjectState.ARCHIVED -> Res.string.state_project_archived
    }

/** Projects: list and detail side by side on wide windows, one at a time on phones. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun ProjectsScreen(
    title: String,
    onOpenTask: (String) -> Unit,
    modifier: Modifier = Modifier,
    onOpenInTasks: (projectId: String) -> Unit = {},
    onOpenRoutines: () -> Unit = {},
    onOpenChecklist: (String) -> Unit = {},
    onOpenGoals: () -> Unit = {},
    conversion: InboxConversion = InboxConversion(),
    onAttachFile: suspend (projectId: String, projectName: String) -> ProjectAttachment = { _, _ ->
        ProjectAttachment.NotConnected
    },
) {
    val viewModel = koinViewModel<ProjectsViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val templates by viewModel.projectTemplates.collectAsStateWithLifecycle()
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    var fromTemplate by rememberSaveable { mutableStateOf(false) }
    ShowMessages(viewModel.messages)
    var inboxDraft by rememberInboxDraft(conversion) { selected = NEW }
    if (fromTemplate && templates.isNotEmpty()) {
        ProjectFromTemplateDialog(
            templates = templates,
            today = viewModel.today,
            onDismiss = { fromTemplate = false },
            onCreate = { template, name, start, until ->
                fromTemplate = false
                viewModel.createFromTemplate(template, name, start, until) { selected = it }
            },
        )
    }

    var writing by remember { mutableStateOf(false) }
    BoxWithConstraints(modifier.fillMaxSize()) {
        val wide = maxWidth >= LayoutWidths.wideFrom
        val listWidth = minOf(maxWidth * 0.46f, LayoutWidths.listMax)
        val list: @Composable (Modifier) -> Unit = { listModifier ->
            ProjectList(
                title = title,
                state = state,
                selectedId = selected.takeIf { wide },
                onNew = {
                    inboxDraft = null
                    selected = NEW
                },
                onFromTemplate = if (templates.isEmpty()) null else ({ fromTemplate = true }),
                onOpen = { selected = it.id },
                modifier = listModifier,
            )
        }
        val current = selected
        val detail: @Composable (String) -> Unit = { id ->
            val prefill = inboxDraft.takeIf { id == NEW }
            ProjectEditor(
                projectId = id,
                prefill = prefill,
                onClose = { selected = null },
                onSaved = {
                    if (prefill != null) {
                        inboxDraft = null
                        conversion.onSaved(prefill, it)
                    }
                    selected = it
                },
                onOpenProject = { selected = it },
                onEditingChange = { writing = it },
                onOpenTask = onOpenTask,
                links = ProjectLinks(onOpenInTasks, onOpenRoutines, onOpenChecklist, onOpenGoals, onAttachFile),
            )
        }
        if (current == null) writing = false
        if (wide) {
            // Reading a project stays beside the list; writing one (new or edit) takes the whole page.
            Row(Modifier.fillMaxSize()) {
                if (!(writing || current == NEW)) list(Modifier.width(listWidth).fillMaxHeight())
                Box(Modifier.weight(1f).fillMaxHeight().padding(start = AppTheme.spacing.cardGap)) {
                    if (current == null) {
                        EmptyState(stringResource(Res.string.project_select_hint), Modifier.padding(top = 72.dp))
                    } else {
                        detail(current)
                    }
                }
            }
        } else if (current == null) {
            list(Modifier.fillMaxSize())
        } else {
            BackHandler { selected = null }
            SubPageHost { detail(current) }
        }
    }
}
