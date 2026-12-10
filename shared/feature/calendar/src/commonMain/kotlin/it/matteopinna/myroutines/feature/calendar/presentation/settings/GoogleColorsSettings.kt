package it.matteopinna.myroutines.feature.calendar.presentation.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import it.matteopinna.myroutines.core.calendar.GoogleColorLabel
import it.matteopinna.myroutines.core.calendar.GoogleColorLabels
import it.matteopinna.myroutines.core.calendar.GoogleEventColors
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.google_colors_category
import it.matteopinna.myroutines.feature.calendar.resources.google_colors_description
import it.matteopinna.myroutines.feature.calendar.resources.google_colors_name_hint
import it.matteopinna.myroutines.feature.calendar.resources.google_colors_no_category
import it.matteopinna.myroutines.feature.calendar.resources.google_colors_title
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private const val STOP_TIMEOUT_MS = 5_000L

/** The eleven Google event colours with the names and categories the user gave them. */
internal class GoogleColorsSettingsViewModel(
    private val labels: GoogleColorLabels,
    database: MyRoutinesDatabase,
    dispatchers: AppDispatchers,
) : ViewModel() {
    val colors: StateFlow<Map<String, GoogleColorLabel>> =
        labels.observe().stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyMap())

    /** Category id and name, in the order the user keeps them. */
    val categories: StateFlow<List<Pair<String, String>>> =
        database.labelQueries
            .selectCategories()
            .asFlow()
            .mapToList(dispatchers.io)
            .map { rows -> rows.map { it.id to it.name } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    fun setLabel(colorId: String, label: String) {
        viewModelScope.launch { labels.setLabel(colorId, label) }
    }

    fun setCategory(colorId: String, categoryId: String?) {
        viewModelScope.launch { labels.setCategory(colorId, categoryId) }
    }
}

/** One row for each colour: its swatch and Google's name, the name the user gives it, and its category. */
@Composable
internal fun ClassicColors() {
    var open by rememberSaveable { mutableStateOf(false) }
    TextButton(onClick = { open = !open }) { Text(stringResource(Res.string.google_colors_title)) }
    if (open) GoogleColorsSettingsSection()
}

@Composable
private fun GoogleColorsSettingsSection() {
    val viewModel = koinViewModel<GoogleColorsSettingsViewModel>()
    val labels by viewModel.colors.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        Text(
            stringResource(Res.string.google_colors_description),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        GoogleEventColors.all.forEach { color ->
            val current = labels[color.id]
            ColorRow(
                color = Color(color.argb),
                googleName = color.name,
                label = current?.label.orEmpty(),
                categoryName = categories.firstOrNull { it.first == current?.categoryId }?.second,
                categories = categories,
                onLabel = { viewModel.setLabel(color.id, it) },
                onCategory = { viewModel.setCategory(color.id, it) },
            )
        }
    }
}

@Composable
private fun ColorRow(
    color: Color,
    googleName: String,
    label: String,
    categoryName: String?,
    categories: List<Pair<String, String>>,
    onLabel: (String) -> Unit,
    onCategory: (String?) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Swatch(color)
        // The text is kept here while typing so each keystroke does not wait for the store.
        var text by remember(label) { mutableStateOf(label) }
        OutlinedTextField(
            value = text,
            onValueChange = {
                text = it
                onLabel(it)
            },
            label = { Text(googleName) },
            placeholder = { Text(stringResource(Res.string.google_colors_name_hint)) },
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
        CategoryMenu(categoryName, categories, onCategory)
    }
}

@Composable
private fun CategoryMenu(selected: String?, categories: List<Pair<String, String>>, onSelect: (String?) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Column {
        OutlinedButton(onClick = { open = true }) {
            Text(selected ?: stringResource(Res.string.google_colors_category), maxLines = 1)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.google_colors_no_category)) },
                onClick = {
                    open = false
                    onSelect(null)
                },
            )
            categories.forEach { (id, name) ->
                DropdownMenuItem(
                    text = { Text(name) },
                    onClick = {
                        open = false
                        onSelect(id)
                    },
                )
            }
        }
    }
}

@Composable
private fun Swatch(color: Color) {
    Box(Modifier.size(28.dp).clip(CircleShape).background(color))
}
