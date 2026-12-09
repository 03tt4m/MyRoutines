package it.matteopinna.myroutines.app.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.app.resources.Res
import it.matteopinna.myroutines.app.resources.settings_advanced_hint
import it.matteopinna.myroutines.app.resources.settings_advanced_show
import it.matteopinna.myroutines.app.resources.settings_clear_search
import it.matteopinna.myroutines.app.resources.settings_no_results
import it.matteopinna.myroutines.app.resources.settings_search
import it.matteopinna.myroutines.designsystem.settings.SettingsPage
import it.matteopinna.myroutines.designsystem.settings.SettingsSection
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun SettingsSearchField(
    query: String,
    onQuery: (String) -> Unit,
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQuery,
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        placeholder = { Text(stringResource(Res.string.settings_search)) },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQuery("") }) {
                    Icon(Icons.Rounded.Clear, contentDescription = stringResource(Res.string.settings_clear_search))
                }
            }
        },
    )
}

/** The items matching the search, each under its page, as siblings of the hub column. */
@Composable
internal fun SettingsSearchResults(
    pages: List<SettingsPage>,
    visible: List<SettingsEntry>,
) {
    if (visible.isEmpty()) {
        Text(
            stringResource(Res.string.settings_no_results),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = AppTheme.spacing.sectionGap),
        )
    }
    val visibleIds = visible.map { it.id }.toSet()
    SettingsSection.entries.forEach { section ->
        if (visible.none { it.section == section }) return@forEach
        SectionPages(pages.filter { it.section == section }, visibleIds)
    }
}

/** One card per group and the switch for the advanced items, as siblings of the hub column. */
@Composable
internal fun SettingsCategories(
    entries: List<SettingsEntry>,
    showAdvanced: Boolean,
    onShowAdvanced: (Boolean) -> Unit,
    onOpen: (SettingsGroup) -> Unit,
    selected: SettingsGroup? = null,
) {
    SettingsGroup.entries.forEach { group ->
        val hasVisible = entries.any { it.section in group.sections && (showAdvanced || !it.advanced) }
        if (hasVisible) {
            CategoryCard(
                title = stringResource(group.title),
                description = stringResource(group.hint),
                onClick = { onOpen(group) },
                selected = group == selected,
            )
        }
    }
    val spacing = AppTheme.spacing
    SwitchRow(
        title = stringResource(Res.string.settings_advanced_show),
        hint = stringResource(Res.string.settings_advanced_hint),
        checked = showAdvanced,
        onChange = onShowAdvanced,
        modifier = Modifier.padding(top = spacing.sectionGap, bottom = spacing.sectionGap),
    )
}

/** The pages of one category. [visibleIds] keeps only the items the search (or the advanced toggle) allows. */
@Composable
internal fun SectionPages(
    pages: List<SettingsPage>,
    visibleIds: Set<String>,
) {
    pages.forEach { page ->
        key(page.section, page.position) { page.Content(visibleIds) }
    }
}

@Composable
private fun CategoryCard(
    title: String,
    description: String,
    onClick: () -> Unit,
    selected: Boolean,
) {
    val spacing = AppTheme.spacing
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        color =
            if (selected) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            },
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.padding(spacing.cardPadding),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(
                    description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
        }
    }
}
