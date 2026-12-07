package it.matteopinna.myroutines.feature.tasks.presentation.settings

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.component.SectionCard
import it.matteopinna.myroutines.feature.tasks.data.ParentCompletionSettings
import it.matteopinna.myroutines.feature.tasks.domain.LabelRepository
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.parent_completion_category
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

/** A category's own choice about subtasks; a project's choice still wins over it. */
@Composable
internal fun CategoryParentCompletion() {
    val labels = koinInject<LabelRepository>()
    val settings = koinInject<ParentCompletionSettings>()
    val scope = rememberCoroutineScope()
    val categories by remember { labels.observeCategories() }.collectAsStateWithLifecycle(emptyList())
    if (categories.isEmpty()) return
    SectionCard {
        Hint(stringResource(Res.string.parent_completion_category))
        categories.forEach { category ->
            key(category.id) {
                val chosen by
                    remember { settings.observeCategory(category.id) }.collectAsStateWithLifecycle(null)
                Text(category.name)
                CompletionChips(chosen) { scope.launch { settings.setCategory(category.id, it) } }
            }
        }
    }
}
