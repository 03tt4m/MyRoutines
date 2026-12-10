package it.matteopinna.myroutines.feature.goals.presentation

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.ChoiceField
import it.matteopinna.myroutines.designsystem.component.LabelColorPicker
import it.matteopinna.myroutines.designsystem.component.SectionCard
import it.matteopinna.myroutines.feature.goals.domain.Goal
import it.matteopinna.myroutines.feature.goals.resources.Res
import it.matteopinna.myroutines.feature.goals.resources.check_due_before_start
import it.matteopinna.myroutines.feature.goals.resources.editor_color
import it.matteopinna.myroutines.feature.goals.resources.editor_details
import it.matteopinna.myroutines.feature.goals.resources.editor_due
import it.matteopinna.myroutines.feature.goals.resources.editor_none
import it.matteopinna.myroutines.feature.goals.resources.editor_parent
import it.matteopinna.myroutines.feature.goals.resources.editor_parent_none
import it.matteopinna.myroutines.feature.goals.resources.editor_start
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun ParentSection(
    form: GoalForm,
    parents: List<Goal>,
    onChange: ((GoalForm) -> GoalForm) -> Unit,
) {
    if (parents.isNotEmpty() || form.parentId != null) {
        val none = stringResource(Res.string.editor_parent_none)
        SectionCard(stringResource(Res.string.editor_parent)) {
            ChoiceField(
                label = "",
                options = listOf<String?>(null) + parents.map { it.id },
                selected = form.parentId,
                optionLabel = { id -> parents.firstOrNull { it.id == id }?.title ?: none },
                onSelected = { id -> onChange { it.copy(parentId = id) } },
            )
        }
    }
}

/** Dates and colour. */
@Composable
internal fun DetailsCard(
    form: GoalForm,
    today: LocalDate,
    onChange: ((GoalForm) -> GoalForm) -> Unit,
) {
    SectionCard(stringResource(Res.string.editor_details)) {
        val none = stringResource(Res.string.editor_none)
        DateField(
            label = stringResource(Res.string.editor_start),
            date = form.startDate,
            today = today,
            noneLabel = none,
            clearable = false,
            onChange = { date -> if (date != null) onChange { it.copy(startDate = date) } },
        )
        DateField(
            label = stringResource(Res.string.editor_due),
            date = form.dueDate,
            today = today,
            noneLabel = none,
            onChange = { date -> onChange { it.copy(dueDate = date) } },
        )
        if (form.dueDate != null && form.dueDate < form.startDate) {
            ProblemText(stringResource(Res.string.check_due_before_start))
        }
        LabelColorPicker(stringResource(Res.string.editor_color), form.color) { color ->
            onChange { it.copy(color = color) }
        }
    }
}

@Composable
internal fun LevelField(
    label: String,
    value: String,
    suffix: String,
    modifier: Modifier,
    keyboard: KeyboardType = KeyboardType.Decimal,
    onChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        suffix = suffix.takeIf { it.isNotBlank() }?.let { { Text(it) } },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        modifier = modifier,
    )
}
