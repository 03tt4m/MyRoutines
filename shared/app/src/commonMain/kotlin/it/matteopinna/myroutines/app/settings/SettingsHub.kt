package it.matteopinna.myroutines.app.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.app.AppInfo
import it.matteopinna.myroutines.app.privacy.LocalOpenSettings
import it.matteopinna.myroutines.app.resources.Res
import it.matteopinna.myroutines.app.resources.settings_back
import it.matteopinna.myroutines.app.suggestions.SuggestionsCard
import it.matteopinna.myroutines.designsystem.component.LayoutWidths
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.settings.SettingsPage
import it.matteopinna.myroutines.designsystem.settings.SettingsSection
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.getKoin

/** Settings hub: a short list of categories, each opening its own page; search looks across all of them. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun SettingsHub(appInfo: AppInfo, settings: AppSettings, actions: SettingsActions) {
    var query by rememberSaveable { mutableStateOf("") }
    var showAdvanced by rememberSaveable { mutableStateOf(false) }
    var openName by rememberSaveable { mutableStateOf<String?>(null) }
    val open = openName?.let { name -> SettingsGroup.entries.firstOrNull { it.name == name } }

    val koin = getKoin()
    val modulePages = remember(koin) { koin.getAll<SettingsPage>() }
    val pages =
        (appSettingsPages(appInfo, settings, actions) + modulePages)
            .sortedWith(compareBy({ it.section }, { it.position }))
    val entries =
        pages.flatMap { page ->
            page.items().map { SettingsEntry(it.id, page.section, it.title, it.keywords, it.advanced) }
        }
    val openSection: (SettingsSection) -> Unit = {
        query = ""
        openName = SettingsGroup.of(it).name
    }
    // System back leaves the search or the open category before leaving Settings.
    BackHandler(enabled = query.isNotBlank() || open != null) {
        if (query.isNotBlank()) query = "" else openName = null
    }
    CompositionLocalProvider(LocalOpenSettings provides openSection) {
        BoxWithConstraints {
            if (LayoutWidths.isWide(maxWidth)) {
                TwoPaneHub(pages, entries, open, query, showAdvanced, { query = it }, { showAdvanced = it }) {
                    openName = it
                }
            } else {
                HubContent(pages, entries, open, query, showAdvanced, { query = it }, { showAdvanced = it }) {
                    openName = it
                }
            }
        }
    }
}

/** A wide window: the categories stay on the left and the one chosen opens on the right. */
@Composable
private fun TwoPaneHub(
    pages: List<SettingsPage>,
    entries: List<SettingsEntry>,
    open: SettingsGroup?,
    query: String,
    showAdvanced: Boolean,
    onQuery: (String) -> Unit,
    onShowAdvanced: (Boolean) -> Unit,
    onOpenName: (String?) -> Unit,
) {
    val spacing = AppTheme.spacing
    val searching = query.isNotBlank()
    val shown = open ?: SettingsGroup.entries.firstOrNull()
    Row(horizontalArrangement = Arrangement.spacedBy(spacing.sectionGap)) {
        Column(
            modifier = Modifier.width(CATEGORIES_WIDTH),
            verticalArrangement = Arrangement.spacedBy(spacing.cardGap),
        ) {
            SettingsSearchField(query, onQuery)
            SettingsCategories(entries, showAdvanced, onShowAdvanced, { onOpenName(it.name) }, shown)
        }
        Column(
            modifier = Modifier.weight(1f).widthIn(max = LayoutWidths.contentMax),
            verticalArrangement = Arrangement.spacedBy(spacing.cardGap),
        ) {
            if (searching) {
                SettingsSearchResults(pages, filterEntries(entries, query, showAdvanced))
            } else if (shown != null) {
                val visibleIds =
                    entries.filter { it.section in shown.sections && (showAdvanced || !it.advanced) }.map { it.id }
                SectionPages(pages.filter { it.section in shown.sections }, visibleIds.toSet())
            }
        }
    }
}

private val CATEGORIES_WIDTH = 300.dp

@Composable
private fun HubContent(
    pages: List<SettingsPage>,
    entries: List<SettingsEntry>,
    open: SettingsGroup?,
    query: String,
    showAdvanced: Boolean,
    onQuery: (String) -> Unit,
    onShowAdvanced: (Boolean) -> Unit,
    onOpenName: (String?) -> Unit,
) {
    val spacing = AppTheme.spacing
    val searching = query.isNotBlank()
    Column(
        modifier = Modifier.widthIn(max = LayoutWidths.contentMax),
        verticalArrangement = Arrangement.spacedBy(spacing.cardGap),
    ) {
        if (open != null && !searching) {
            BackButton(onBack = { onOpenName(null) })
            SectionPages(
                pages = pages.filter { it.section in open.sections },
                visibleIds =
                    entries
                        .filter { it.section in open.sections && (showAdvanced || !it.advanced) }
                        .map { it.id }
                        .toSet(),
            )
            return@Column
        }

        SettingsSearchField(query, onQuery)

        if (searching) {
            SettingsSearchResults(pages, filterEntries(entries, query, showAdvanced))
        } else {
            SuggestionsCard()
            SettingsCategories(
                entries = entries,
                showAdvanced = showAdvanced,
                onShowAdvanced = onShowAdvanced,
                onOpen = { onOpenName(it.name) },
            )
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
