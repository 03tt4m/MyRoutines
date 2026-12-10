package it.matteopinna.myroutines.feature.projects.presentation

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.core.time.shortDateLabel
import it.matteopinna.myroutines.designsystem.component.Button
import it.matteopinna.myroutines.designsystem.component.CancelButton
import it.matteopinna.myroutines.designsystem.component.EditorScaffold
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.component.SectionCard
import it.matteopinna.myroutines.designsystem.component.SummaryCard
import it.matteopinna.myroutines.feature.projects.resources.Res
import it.matteopinna.myroutines.feature.projects.resources.close
import it.matteopinna.myroutines.feature.projects.resources.editor_category
import it.matteopinna.myroutines.feature.projects.resources.editor_notes
import it.matteopinna.myroutines.feature.projects.resources.project_due
import it.matteopinna.myroutines.feature.projects.resources.project_edit
import it.matteopinna.myroutines.feature.projects.resources.project_name
import it.matteopinna.myroutines.feature.projects.resources.project_new
import it.matteopinna.myroutines.feature.projects.resources.project_objective
import it.matteopinna.myroutines.feature.projects.resources.project_save
import it.matteopinna.myroutines.feature.projects.resources.project_sections_after_save
import it.matteopinna.myroutines.feature.projects.resources.project_start
import it.matteopinna.myroutines.feature.tasks.domain.Label
import it.matteopinna.myroutines.feature.tasks.domain.Project
import it.matteopinna.myroutines.feature.tasks.presentation.fields.OwnFields
import it.matteopinna.myroutines.feature.tasks.presentation.fields.filled
import org.jetbrains.compose.resources.stringResource

/** "Modifica" and "Nuovo progetto": the fields in two columns, saved with "Salva". */
@Composable
internal fun ProjectEditPage(
    project: Project,
    viewModel: ProjectEditorViewModel,
    links: ProjectLinks,
    onOpenTask: (String) -> Unit,
    onLeave: () -> Unit,
    onSave: () -> Unit,
) {
    EditorScaffold(
        title = stringResource(if (viewModel.isNew) Res.string.project_new else Res.string.project_edit),
        backLabel = stringResource(Res.string.close),
        onBack = onLeave,
        actions = {
            CancelButton(onLeave)
            Button(onClick = onSave) { Text(stringResource(Res.string.project_save)) }
        },
        primary = {
            ProjectMainFields(project, viewModel)
            if (viewModel.isNew) {
                Hint(stringResource(Res.string.project_sections_after_save))
            } else {
                ProjectEditSections(project, viewModel, links, onOpenTask)
            }
        },
        secondary = { ProjectSideFields(project, viewModel) },
    )
}

/** Left column of the editor: what the project is. Nothing is written until "Salva". */
@Composable
internal fun ProjectMainFields(project: Project, viewModel: ProjectEditorViewModel) {
    SectionCard {
        OutlinedTextField(
            value = project.name,
            onValueChange = { name -> viewModel.update { it.copy(name = name) } },
            label = { Text(stringResource(Res.string.project_name)) },
            isError = project.name.isBlank(),
            textStyle = MaterialTheme.typography.titleLarge,
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = project.objective,
            onValueChange = { objective -> viewModel.update { it.copy(objective = objective) } },
            label = { Text(stringResource(Res.string.project_objective)) },
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = project.notes,
            onValueChange = { notes -> viewModel.update { it.copy(notes = notes) } },
            label = { Text(stringResource(Res.string.editor_notes)) },
            minLines = 3,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Right column: where it stands, how it is filed and when. */
@Composable
internal fun ProjectSideFields(project: Project, viewModel: ProjectEditorViewModel) {
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    ProjectFields(project, categories, viewModel)
    if (!viewModel.isNew) {
        val fields by viewModel.customValues.state.collectAsStateWithLifecycle()
        OwnFields(viewModel.customValues, fields, viewModel.today)
    }
}

@Composable
internal fun ProjectSummary(project: Project, categories: List<Label>, viewModel: ProjectEditorViewModel) {
    val fields by viewModel.customValues.state.collectAsStateWithLifecycle()
    val today = viewModel.today
    SummaryCard(
        listOf(
            stringResource(Res.string.project_objective) to project.objective,
            stringResource(Res.string.project_start) to project.startDate?.let { shortDateLabel(it, today) },
            stringResource(Res.string.project_due) to project.dueDate?.let { shortDateLabel(it, today) },
            stringResource(Res.string.editor_category) to categories.firstOrNull { it.id == project.categoryId }?.name,
            stringResource(Res.string.editor_notes) to project.notes,
        ) + fields.filled(),
    )
}
