package it.matteopinna.myroutines.app.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import it.matteopinna.myroutines.app.resources.Res
import it.matteopinna.myroutines.app.resources.settings_reset
import it.matteopinna.myroutines.app.resources.settings_scope_device
import it.matteopinna.myroutines.app.resources.settings_scope_shared
import it.matteopinna.myroutines.core.storage.SettingScope
import it.matteopinna.myroutines.designsystem.component.CardTitle
import it.matteopinna.myroutines.designsystem.component.SectionCard
import it.matteopinna.myroutines.designsystem.component.SegmentedPills
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Page title of a settings section (Space Grotesk title) with where the choice applies as a quiet label. */
@Composable
internal fun SectionTitle(title: StringResource, scope: SettingScope) {
    val scopeLabel =
        when (scope) {
            SettingScope.DEVICE -> stringResource(Res.string.settings_scope_device)
            SettingScope.SHARED -> stringResource(Res.string.settings_scope_shared)
        }
    Column(Modifier.padding(top = AppTheme.spacing.sectionGap)) {
        CardTitle(stringResource(title))
        Text(
            scopeLabel,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
internal fun ResetButton(onReset: () -> Unit) {
    TextButton(onClick = onReset) { Text(stringResource(Res.string.settings_reset)) }
}

@Composable
internal fun SwitchRow(
    title: String,
    hint: String?,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (hint != null) {
                Text(
                    hint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
internal fun <T> ChoiceRow(
    title: String,
    hint: String? = null,
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelected: (T) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        Text(title, style = MaterialTheme.typography.bodyLarge)
        if (hint != null) {
            Text(
                hint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        SegmentedPills(
            options = options.map { option -> label(option) },
            selected = options.indexOfFirst { option -> option == selected },
            onSelected = { chosen ->
                val option = options[chosen]
                onSelected(option)
            },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
