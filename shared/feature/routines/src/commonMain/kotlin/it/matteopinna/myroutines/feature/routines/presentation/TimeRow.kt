package it.matteopinna.myroutines.feature.routines.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.designsystem.component.ChoiceField
import it.matteopinna.myroutines.designsystem.component.SectionCard
import it.matteopinna.myroutines.designsystem.component.SegmentedPills
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.component.TimePickDialog
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.routines.domain.Routine
import it.matteopinna.myroutines.feature.routines.domain.RoutineKind
import it.matteopinna.myroutines.feature.routines.domain.Variant
import it.matteopinna.myroutines.feature.routines.resources.Res
import it.matteopinna.myroutines.feature.routines.resources.editor_default_variant
import it.matteopinna.myroutines.feature.routines.resources.editor_kind
import it.matteopinna.myroutines.feature.routines.resources.editor_time
import it.matteopinna.myroutines.feature.routines.resources.editor_time_none
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun EditorCard(title: String? = null, content: @Composable ColumnScope.() -> Unit) {
    SectionCard(title) {
        Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.group), content = content)
    }
}

@Composable
internal fun KindSelector(kind: RoutineKind, onSelected: (RoutineKind) -> Unit) {
    ChoiceField(
        label = stringResource(Res.string.editor_kind),
        options = RoutineKind.entries,
        selected = kind,
        optionLabel = { stringResource(it.label()) },
        onSelected = onSelected,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TimeRow(time: LocalTime?, onChange: (LocalTime?) -> Unit) {
    var picking by rememberSaveable { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(Res.string.editor_time),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = { picking = true }) {
            Text(time?.text() ?: stringResource(Res.string.editor_time_none))
        }
        if (time != null) {
            IconButton(onClick = { onChange(null) }) {
                Icon(Icons.Rounded.Close, contentDescription = stringResource(Res.string.editor_time_none))
            }
        }
    }
    if (picking) {
        TimePickDialog(
            title = stringResource(Res.string.editor_time),
            initial = time ?: LocalTime(7, 0),
            onDismiss = { picking = false },
            onConfirm = {
                picking = false
                onChange(it)
            },
        )
    }
}

@Composable
internal fun VariantSelector(routine: Routine, onSelected: (Variant) -> Unit) {
    FieldLabel(stringResource(Res.string.editor_default_variant))
    val labels =
        Variant.BASE.map { variant ->
            val minutes = routine.minutesFor(variant)
            stringResource(variant.label()) + (minutes?.let { " · ${minutesText(it)}" } ?: "")
        }
    SegmentedPills(
        options = labels,
        selected = Variant.BASE.indexOf(routine.defaultVariant),
        onSelected = { onSelected(Variant.BASE[it]) },
        modifier = Modifier.fillMaxWidth(),
        stretch = true,
    )
}
