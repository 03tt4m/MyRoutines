package it.matteopinna.myroutines.feature.tasks.presentation.templates

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.designsystem.component.FormPage
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.domain.CustomField
import it.matteopinna.myroutines.feature.tasks.domain.LinkChoice
import it.matteopinna.myroutines.feature.tasks.domain.ProjectTemplateContent
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.cancel
import it.matteopinna.myroutines.feature.tasks.resources.save
import it.matteopinna.myroutines.feature.tasks.resources.template_new_project
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun ProjectTemplatePage(
    fields: List<CustomField>,
    linkTargets: List<LinkChoice>,
    today: LocalDate,
    onDismiss: () -> Unit,
    onConfirm: (name: String, description: String, content: ProjectTemplateContent) -> Unit,
) {
    val form = rememberProjectTemplateForm()

    FormPage(
        title = stringResource(Res.string.template_new_project),
        saveLabel = stringResource(Res.string.save),
        cancelLabel = stringResource(Res.string.cancel),
        canSave = form.canSave,
        onSave = { onConfirm(form.name, form.description, form.content()) },
        onCancel = onDismiss,
        scrolls = false,
    ) {
        ProjectTemplateFields(form, fields, linkTargets, today)
    }
}
