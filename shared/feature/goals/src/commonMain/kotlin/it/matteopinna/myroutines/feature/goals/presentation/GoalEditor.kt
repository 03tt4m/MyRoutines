package it.matteopinna.myroutines.feature.goals.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.core.inbox.InboxDraft
import it.matteopinna.myroutines.designsystem.component.LabelColorPicker
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.goals.domain.GoalKind
import it.matteopinna.myroutines.feature.goals.domain.GoalPeriod
import it.matteopinna.myroutines.feature.goals.resources.Res
import it.matteopinna.myroutines.feature.goals.resources.close
import it.matteopinna.myroutines.feature.goals.resources.editor_color
import it.matteopinna.myroutines.feature.goals.resources.editor_compound_hint
import it.matteopinna.myroutines.feature.goals.resources.editor_compound_target
import it.matteopinna.myroutines.feature.goals.resources.editor_days
import it.matteopinna.myroutines.feature.goals.resources.editor_due
import it.matteopinna.myroutines.feature.goals.resources.editor_hours
import it.matteopinna.myroutines.feature.goals.resources.editor_kind
import it.matteopinna.myroutines.feature.goals.resources.editor_kind_locked
import it.matteopinna.myroutines.feature.goals.resources.editor_levels
import it.matteopinna.myroutines.feature.goals.resources.editor_levels_hint
import it.matteopinna.myroutines.feature.goals.resources.editor_none
import it.matteopinna.myroutines.feature.goals.resources.editor_notes
import it.matteopinna.myroutines.feature.goals.resources.editor_outcome_hint
import it.matteopinna.myroutines.feature.goals.resources.editor_parent
import it.matteopinna.myroutines.feature.goals.resources.editor_parent_none
import it.matteopinna.myroutines.feature.goals.resources.editor_percent
import it.matteopinna.myroutines.feature.goals.resources.editor_period
import it.matteopinna.myroutines.feature.goals.resources.editor_reason
import it.matteopinna.myroutines.feature.goals.resources.editor_save
import it.matteopinna.myroutines.feature.goals.resources.editor_start
import it.matteopinna.myroutines.feature.goals.resources.editor_start_value
import it.matteopinna.myroutines.feature.goals.resources.editor_title
import it.matteopinna.myroutines.feature.goals.resources.editor_unit
import it.matteopinna.myroutines.feature.goals.resources.kind_completion_hint
import it.matteopinna.myroutines.feature.goals.resources.kind_compound_hint
import it.matteopinna.myroutines.feature.goals.resources.kind_consistency_hint
import it.matteopinna.myroutines.feature.goals.resources.kind_frequency_hint
import it.matteopinna.myroutines.feature.goals.resources.kind_outcome_hint
import it.matteopinna.myroutines.feature.goals.resources.kind_quantity_hint
import it.matteopinna.myroutines.feature.goals.resources.kind_time_hint
import it.matteopinna.myroutines.feature.goals.resources.level_ideal
import it.matteopinna.myroutines.feature.goals.resources.level_minimum
import it.matteopinna.myroutines.feature.goals.resources.level_target
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

private fun GoalKind.hint(): StringResource =
    when (this) {
        GoalKind.TIME -> Res.string.kind_time_hint
        GoalKind.FREQUENCY -> Res.string.kind_frequency_hint
        GoalKind.QUANTITY -> Res.string.kind_quantity_hint
        GoalKind.COMPLETION -> Res.string.kind_completion_hint
        GoalKind.CONSISTENCY -> Res.string.kind_consistency_hint
        GoalKind.OUTCOME -> Res.string.kind_outcome_hint
        GoalKind.COMPOUND -> Res.string.kind_compound_hint
    }

/** New goal (blank id) or the fields of an existing one. Saved with "Salva". */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GoalEditor(
    goalId: String,
    onClose: () -> Unit,
    onSaved: (String) -> Unit,
    prefill: InboxDraft? = null,
) {
    val viewModel =
        koinViewModel<GoalEditorViewModel>(key = "goal-editor-$goalId-${prefill?.requestId.orEmpty()}") {
            parametersOf(*listOfNotNull(goalId, prefill).toTypedArray())
        }
    val loaded by viewModel.form.collectAsStateWithLifecycle()
    ShowMessages(viewModel.messages)
    val form = loaded ?: return
    val spacing = AppTheme.spacing

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = spacing.pageHorizontal, vertical = spacing.pageTop)
            .widthIn(max = 760.dp),
        verticalArrangement = Arrangement.spacedBy(spacing.cardGap),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(Res.string.close))
            }
            Spacer(Modifier.weight(1f))
            Button(onClick = { viewModel.save(onSaved) }) { Text(stringResource(Res.string.editor_save)) }
        }
        OutlinedTextField(
            value = form.title,
            onValueChange = { title -> viewModel.update { it.copy(title = title) } },
            label = { Text(stringResource(Res.string.editor_title)) },
            textStyle = MaterialTheme.typography.titleLarge,
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        SectionHeader(stringResource(Res.string.editor_kind))
        if (viewModel.isNew) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                GoalKind.entries.forEach { kind ->
                    FilterChip(
                        selected = form.kind == kind,
                        onClick = {
                            viewModel.update {
                                it.copy(
                                    kind = kind,
                                    period = if (kind.hasPeriod) it.period else GoalPeriod.NONE,
                                )
                            }
                        },
                        label = { Text(stringResource(kind.label())) },
                    )
                }
            }
        }
        Hint(stringResource(form.kind.hint()))
        if (form.kind.hasPeriod) {
            SectionHeader(stringResource(Res.string.editor_period))
            if (viewModel.isNew) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                    GoalPeriod.entries.forEach { period ->
                        FilterChip(
                            selected = form.period == period,
                            onClick = { viewModel.update { it.copy(period = period) } },
                            label = { Text(stringResource(period.label())) },
                        )
                    }
                }
            } else {
                Text(stringResource(form.period.label()), style = MaterialTheme.typography.bodyLarge)
            }
        }
        if (!viewModel.isNew) Hint(stringResource(Res.string.editor_kind_locked))
        if (form.kind == GoalKind.QUANTITY || form.kind == GoalKind.OUTCOME) {
            OutlinedTextField(
                value = form.unit,
                onValueChange = { unit -> viewModel.update { it.copy(unit = unit) } },
                label = { Text(stringResource(Res.string.editor_unit)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        SectionHeader(stringResource(Res.string.editor_levels))
        val suffix =
            when (form.kind) {
                GoalKind.TIME -> stringResource(Res.string.editor_hours)
                GoalKind.FREQUENCY, GoalKind.CONSISTENCY -> stringResource(Res.string.editor_days)
                GoalKind.QUANTITY, GoalKind.OUTCOME -> form.unit
                GoalKind.COMPLETION -> stringResource(Res.string.editor_percent)
                GoalKind.COMPOUND -> ""
            }
        when (form.kind) {
            GoalKind.OUTCOME -> {
                Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                    LevelField(
                        stringResource(Res.string.editor_start_value),
                        form.startValue,
                        suffix,
                        Modifier.weight(1f),
                    ) { text ->
                        viewModel.update { it.copy(startValue = text) }
                    }
                    LevelField(
                        stringResource(Res.string.level_target),
                        form.target,
                        suffix,
                        Modifier.weight(1f),
                    ) { text ->
                        viewModel.update { it.copy(target = text) }
                    }
                }
                Hint(stringResource(Res.string.editor_outcome_hint))
            }

            GoalKind.COMPOUND -> {
                LevelField(
                    stringResource(Res.string.editor_compound_target),
                    form.target,
                    suffix,
                    Modifier.fillMaxWidth(),
                ) { text ->
                    viewModel.update { it.copy(target = text) }
                }
                Hint(stringResource(Res.string.editor_compound_hint))
            }

            else -> {
                Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                    LevelField(
                        stringResource(Res.string.level_minimum),
                        form.minimum,
                        suffix,
                        Modifier.weight(1f),
                    ) { text ->
                        viewModel.update { it.copy(minimum = text) }
                    }
                    LevelField(
                        stringResource(Res.string.level_target),
                        form.target,
                        suffix,
                        Modifier.weight(1f),
                    ) { text ->
                        viewModel.update { it.copy(target = text) }
                    }
                    LevelField(
                        stringResource(Res.string.level_ideal),
                        form.ideal,
                        suffix,
                        Modifier.weight(1f),
                    ) { text ->
                        viewModel.update { it.copy(ideal = text) }
                    }
                }
                Hint(stringResource(Res.string.editor_levels_hint))
            }
        }
        if (form.kind != GoalKind.COMPOUND) {
            val parents by viewModel.parents.collectAsStateWithLifecycle()
            if (parents.isNotEmpty() || form.parentId != null) {
                SectionHeader(stringResource(Res.string.editor_parent))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                    FilterChip(
                        selected = form.parentId == null,
                        onClick = { viewModel.update { it.copy(parentId = null) } },
                        label = { Text(stringResource(Res.string.editor_parent_none)) },
                    )
                    parents.forEach { parent ->
                        FilterChip(
                            selected = form.parentId == parent.id,
                            onClick = { viewModel.update { it.copy(parentId = parent.id) } },
                            label = { Text(parent.title) },
                        )
                    }
                }
            }
        }

        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.medium) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.group)) {
                val none = stringResource(Res.string.editor_none)
                DateField(
                    label = stringResource(Res.string.editor_start),
                    date = form.startDate,
                    today = viewModel.today,
                    noneLabel = none,
                    clearable = false,
                    onChange = { date -> if (date != null) viewModel.update { it.copy(startDate = date) } },
                )
                DateField(
                    label = stringResource(Res.string.editor_due),
                    date = form.dueDate,
                    today = viewModel.today,
                    noneLabel = none,
                    onChange = { date -> viewModel.update { it.copy(dueDate = date) } },
                )
                LabelColorPicker(stringResource(Res.string.editor_color), form.color) { color ->
                    viewModel.update { it.copy(color = color) }
                }
            }
        }
        if (viewModel.changesPlan) {
            OutlinedTextField(
                value = form.reason,
                onValueChange = { reason -> viewModel.update { it.copy(reason = reason) } },
                label = { Text(stringResource(Res.string.editor_reason)) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        OutlinedTextField(
            value = form.notes,
            onValueChange = { notes -> viewModel.update { it.copy(notes = notes) } },
            label = { Text(stringResource(Res.string.editor_notes)) },
            minLines = 3,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(48.dp))
    }
}

@Composable
private fun LevelField(
    label: String,
    value: String,
    suffix: String,
    modifier: Modifier,
    onChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        suffix = suffix.takeIf { it.isNotBlank() }?.let { { Text(it) } },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier,
    )
}

@Composable
internal fun Hint(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
