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
import it.matteopinna.myroutines.designsystem.component.SummaryCard
import it.matteopinna.myroutines.feature.projects.resources.Res
import it.matteopinna.myroutines.feature.projects.resources.editor_category
import it.matteopinna.myroutines.feature.projects.resources.editor_notes
import it.matteopinna.myroutines.feature.projects.resources.project_due
import it.matteopinna.myroutines.feature.projects.resources.project_name
import it.matteopinna.myroutines.feature.projects.resources.project_objective
import it.matteopinna.myroutines.feature.projects.resources.project_sections_after_save
import it.matteopinna.myroutines.feature.projects.resources.project_start
import it.matteopinna.myroutines.feature.tasks.domain.Label
import it.matteopinna.myroutines.feature.tasks.domain.Project
import it.matteopinna.myroutines.feature.tasks.presentation.fields.CustomFieldsCard
import it.matteopinna.myroutines.feature.tasks.presentation.fields.filled
import org.jetbrains.compose.resources.stringResource

/** The fields of the project: nothing is written until "Salva". */
@Composable
internal fun ProjectFormFields(project: Project, viewModel: ProjectEditorViewModel) {
    OutlinedTextField(
        value = project.name,
        onValueChange = { name -> viewModel.update { it.copy(name = name) } },
        label = { Text(stringResource(Res.string.project_name)) },
        isError = project.name.isBlank(),
        textStyle = MaterialTheme.typography.titleLarge,
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    if (viewModel.isNew) ProjectStateChips(project.state, viewModel::setState)
    ProjectFields(project, categories, viewModel)
    if (!viewModel.isNew) {
        val fields by viewModel.customValues.state.collectAsStateWithLifecycle()
        CustomFieldsCard(fields, viewModel.today, viewModel.customValues::set)
    } else {
        Text(
            stringResource(Res.string.project_sections_after_save),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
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
