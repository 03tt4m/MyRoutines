package it.matteopinna.myroutines.feature.projects.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import it.matteopinna.myroutines.designsystem.component.EmptyState
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.projects.domain.LinkedGoal
import it.matteopinna.myroutines.feature.projects.domain.ProjectLink
import it.matteopinna.myroutines.feature.projects.domain.RoutineChoice
import it.matteopinna.myroutines.feature.projects.resources.Res
import it.matteopinna.myroutines.feature.projects.resources.docs_add_link
import it.matteopinna.myroutines.feature.projects.resources.docs_add_routine
import it.matteopinna.myroutines.feature.projects.resources.docs_empty
import it.matteopinna.myroutines.feature.projects.resources.docs_goals
import it.matteopinna.myroutines.feature.projects.resources.docs_goals_empty
import it.matteopinna.myroutines.feature.projects.resources.docs_links
import it.matteopinna.myroutines.feature.projects.resources.docs_open_goals
import it.matteopinna.myroutines.feature.projects.resources.docs_routines_empty
import it.matteopinna.myroutines.feature.tasks.domain.ProjectLinkKind
import org.jetbrains.compose.resources.stringResource

/** Callbacks of the documents view; the two link ones return false when the address is not valid. */
internal class DocsActions(
    val onAddLink: (title: String, address: String) -> Boolean,
    val onUpdateLink: (ProjectLink, title: String, address: String?) -> Boolean,
    val onLinkRoutine: (RoutineChoice) -> Unit,
    val onRemove: (ProjectLink) -> Unit,
    val onOpenFailed: () -> Unit,
    val onOpenRoutines: () -> Unit,
    val onOpenGoals: () -> Unit,
)

/** Pages, Drive files and folders, routines, and the goals that count the project (spec §3 Notes/files). */
@Composable
internal fun ProjectDocsPanel(
    links: List<ProjectLink>,
    routines: List<RoutineChoice>,
    goals: List<LinkedGoal>,
    actions: DocsActions,
) {
    var adding by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<ProjectLink?>(null) }
    val uriHandler = LocalUriHandler.current
    val open = { url: String -> runCatching { uriHandler.openUri(url) }.onFailure { actions.onOpenFailed() } }

    SectionHeader(stringResource(Res.string.docs_links))
    AddLinkButtons(links, routines, onAddLink = { adding = true }, onLinkRoutine = actions.onLinkRoutine)
    val documentLinks = links.filter { it.kind != ProjectLinkKind.CALENDAR_EVENT }
    if (documentLinks.isEmpty()) EmptyState(stringResource(Res.string.docs_empty))
    documentLinks.forEach { link ->
        LinkRow(
            link = link,
            onOpen = {
                when (link.kind) {
                    ProjectLinkKind.URL -> link.url?.let(open)
                    ProjectLinkKind.ROUTINE -> actions.onOpenRoutines()
                    ProjectLinkKind.CALENDAR_EVENT -> Unit
                }
            },
            onEdit = { editing = link },
            onRemove = { actions.onRemove(link) },
        )
    }

    ProjectGoals(goals, actions.onOpenGoals)

    if (adding) {
        LinkDialog(title = "", address = "", onDismiss = { adding = false }) { title, address ->
            if (actions.onAddLink(title, address)) adding = false
        }
    }
    editing?.let { link ->
        LinkDialog(
            title = link.title,
            address = if (link.kind == ProjectLinkKind.URL) link.url.orEmpty() else null,
            onDismiss = { editing = null },
        ) { title, address ->
            if (actions.onUpdateLink(link, title, address)) editing = null
        }
    }
}

/** Adds an address, or links one of the routines not linked yet. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddLinkButtons(
    links: List<ProjectLink>,
    routines: List<RoutineChoice>,
    onAddLink: () -> Unit,
    onLinkRoutine: (RoutineChoice) -> Unit,
) {
    var picking by remember { mutableStateOf(false) }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        OutlinedButton(onClick = onAddLink) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
            Text(stringResource(Res.string.docs_add_link), Modifier.padding(start = ButtonDefaults.IconSpacing))
        }
        Box {
            val linked = links.mapNotNullTo(mutableSetOf()) { it.targetId }
            val available = routines.filterNot { it.id in linked }
            OutlinedButton(onClick = { picking = true }) {
                Icon(
                    Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(ButtonDefaults.IconSize),
                )
                Text(stringResource(Res.string.docs_add_routine), Modifier.padding(start = ButtonDefaults.IconSpacing))
            }
            DropdownMenu(expanded = picking, onDismissRequest = { picking = false }) {
                if (available.isEmpty()) {
                    DropdownMenuItem(
                        text = { Text(stringResource(Res.string.docs_routines_empty)) },
                        enabled = false,
                        onClick = {},
                    )
                }
                available.forEach { routine ->
                    DropdownMenuItem(text = { Text(routine.title) }, onClick = {
                        picking = false
                        onLinkRoutine(routine)
                    })
                }
            }
        }
    }
}

@Composable
private fun ProjectGoals(goals: List<LinkedGoal>, onOpenGoals: () -> Unit) {
    SectionHeader(stringResource(Res.string.docs_goals))
    if (goals.isEmpty()) {
        Text(
            stringResource(Res.string.docs_goals_empty),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    goals.forEach { goal ->
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.group),
        ) {
            Icon(ProjectIcons.Flag, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(goal.title, style = MaterialTheme.typography.bodyLarge)
        }
    }
    TextButton(onClick = onOpenGoals) { Text(stringResource(Res.string.docs_open_goals)) }
}
