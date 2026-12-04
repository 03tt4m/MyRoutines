package it.matteopinna.myroutines.app.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.app.AppInfo
import it.matteopinna.myroutines.app.resources.Res
import it.matteopinna.myroutines.app.resources.settings_advanced_hint
import it.matteopinna.myroutines.app.resources.settings_advanced_show
import it.matteopinna.myroutines.app.resources.settings_back
import it.matteopinna.myroutines.app.resources.settings_clear_search
import it.matteopinna.myroutines.app.resources.settings_no_results
import it.matteopinna.myroutines.app.resources.settings_search
import it.matteopinna.myroutines.designsystem.component.LayoutWidths
import it.matteopinna.myroutines.designsystem.settings.SettingsHeader
import it.matteopinna.myroutines.designsystem.settings.SettingsPage
import it.matteopinna.myroutines.designsystem.settings.SettingsSection
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.getKoin

/** Settings hub: a short list of categories, each opening its own page; search looks across all of them. */
@Composable
internal fun SettingsHub(appInfo: AppInfo, settings: AppSettings, actions: SettingsActions) {
    val spacing = AppTheme.spacing
    var query by rememberSaveable { mutableStateOf("") }
    var showAdvanced by rememberSaveable { mutableStateOf(false) }
    var openName by rememberSaveable { mutableStateOf<String?>(null) }
    val open = openName?.let { name -> SettingsSection.entries.firstOrNull { it.name == name } }

    val koin = getKoin()
    val modulePages = remember(koin) { koin.getAll<SettingsPage>() }
    val pages =
        (appSettingsPages(appInfo, settings, actions) + modulePages)
            .sortedWith(compareBy({ it.section }, { it.position }))
    val entries =
        pages.flatMap { page ->
            page.items().map { SettingsEntry(it.id, page.section, it.title, it.keywords, it.advanced) }
        }
    val searching = query.isNotBlank()

    Column(
        modifier = Modifier.widthIn(max = LayoutWidths.contentMax),
        verticalArrangement = Arrangement.spacedBy(spacing.cardGap),
    ) {
        if (open != null && !searching) {
            BackButton(onBack = { openName = null })
            SectionPages(
                pages = pages.filter { it.section == open },
                visibleIds =
                    entries
                        .filter { it.section == open && (showAdvanced || !it.advanced) }
                        .map { it.id }
                        .toSet(),
            )
            return@Column
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text(stringResource(Res.string.settings_search)) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Rounded.Clear, contentDescription = stringResource(Res.string.settings_clear_search))
                    }
                }
            },
        )

        if (searching) {
            val visible = filterEntries(entries, query, showAdvanced)
            if (visible.isEmpty()) {
                Text(
                    stringResource(Res.string.settings_no_results),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = spacing.sectionGap),
                )
            }
            val visibleIds = visible.map { it.id }.toSet()
            SettingsSection.entries.forEach { section ->
                if (visible.none { it.section == section }) return@forEach
                SectionPages(pages.filter { it.section == section }, visibleIds)
            }
        } else {
            SettingsSection.entries.forEach { section ->
                val hasVisible = entries.any { it.section == section && (showAdvanced || !it.advanced) }
                if (hasVisible) {
                    var header: SettingsHeader? = null
                    for (page in pages) if (page.section == section) header = page.header() ?: header
                    CategoryCard(
                        title = header?.title.orEmpty(),
                        description = header?.description.orEmpty(),
                        onClick = { openName = section.name },
                    )
                }
            }
            SwitchRow(
                title = stringResource(Res.string.settings_advanced_show),
                hint = stringResource(Res.string.settings_advanced_hint),
                checked = showAdvanced,
                onChange = { showAdvanced = it },
                modifier = Modifier.padding(top = spacing.sectionGap, bottom = spacing.sectionGap),
            )
        }
    }
}

/** The pages of one category. [visibleIds] keeps only the items the search (or the advanced toggle) allows. */
@Composable
private fun SectionPages(pages: List<SettingsPage>, visibleIds: Set<String>) {
    pages.forEach { page ->
        key(page.section, page.position) { page.Content(visibleIds) }
    }
}

@Composable
private fun CategoryCard(title: String, description: String, onClick: () -> Unit) {
    val spacing = AppTheme.spacing
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.padding(spacing.cardPadding),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge)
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

@Composable
private fun BackButton(onBack: () -> Unit) {
    TextButton(onClick = onBack) {
        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text(stringResource(Res.string.settings_back))
    }
}
