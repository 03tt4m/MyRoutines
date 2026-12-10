package it.matteopinna.myroutines.feature.tasks.presentation.editor

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.editor_asap
import it.matteopinna.myroutines.feature.tasks.resources.editor_asap_hint
import it.matteopinna.myroutines.feature.tasks.resources.editor_card_organise
import it.matteopinna.myroutines.feature.tasks.resources.editor_milestone
import it.matteopinna.myroutines.feature.tasks.resources.editor_no_milestone
import it.matteopinna.myroutines.feature.tasks.resources.editor_notes
import org.jetbrains.compose.resources.stringResource

/** Context and energy the task asks for. */
@Composable
internal fun WorkFitCard(
    current: TaskDetails,
    update: (TaskDetails) -> Unit,
) {
    EditorCard {
        WorkFitSelectors(
            context = current.context,
            energy = current.energy,
            onContext = { update(current.copy(context = it)) },
            onEnergy = { update(current.copy(energy = it)) },
        )
    }
}

/** Where the task belongs and how much it matters: project, tags, priority and place. */
@Composable
internal fun OrganisationCard(
    viewModel: TaskEditorViewModel,
    draft: TaskDraft,
    update: (TaskDetails) -> Unit,
) {
    val places by viewModel.places.collectAsStateWithLifecycle()
    val current = draft.details
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val tags by viewModel.tags.collectAsStateWithLifecycle()
    EditorCard(stringResource(Res.string.editor_card_organise)) {
        ProjectAndCategory(
            projects = projects,
            categories = categories,
            projectId = current.projectId,
            categoryId = current.categoryId,
            onProject = { update(current.copy(projectId = it, milestoneId = null)) },
            onCategory = { update(current.copy(categoryId = it)) },
            onNewProject = viewModel.quickCreate::project,
            onNewCategory = viewModel.quickCreate::category,
        )
        val milestones by viewModel.milestones.collectAsStateWithLifecycle()
        if (milestones.isNotEmpty()) {
            LinkPicker(
                label = stringResource(Res.string.editor_milestone),
                items = milestones,
                selected = milestones.firstOrNull { it.id == current.milestoneId },
                noneLabel = stringResource(Res.string.editor_no_milestone),
                name = { it.title },
                color = null,
                onSelected = { update(current.copy(milestoneId = it?.id)) },
            )
        }
        TagsEditor(
            linked =
                tags.filter {
                    it.id in draft.tagIds
                },
            all = tags,
            onToggle = viewModel::toggleTag,
            onAdd = viewModel::addTag,
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        PrioritySelector(current.priority, onSelected = { update(current.copy(priority = it)) })
        TierSelector(current.tier, onSelected = { update(current.copy(tier = it)) })
        SwitchRow(
            title = stringResource(Res.string.editor_asap),
            hint = stringResource(Res.string.editor_asap_hint),
            checked = current.asap,
            onCheckedChange = { update(current.copy(asap = it)) },
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        PlaceSelector(
            places = places,
            placeId = current.placeId,
            onPlaceChanged = { update(current.copy(placeId = it)) },
            onNewPlace = viewModel.quickCreate::place,
        )
    }
}

@Composable
internal fun NotesSection(
    notes: String,
    onChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = notes,
        onValueChange = onChange,
        label = { Text(stringResource(Res.string.editor_notes)) },
        minLines = 4,
        modifier = Modifier.fillMaxWidth(),
    )
}
