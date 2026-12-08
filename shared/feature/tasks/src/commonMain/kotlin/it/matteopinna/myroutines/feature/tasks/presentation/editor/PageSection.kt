package it.matteopinna.myroutines.feature.tasks.presentation.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.section_add_checklist
import it.matteopinna.myroutines.feature.tasks.resources.section_add_prerequisites
import it.matteopinna.myroutines.feature.tasks.resources.section_add_subtasks
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

internal enum class PageSection(
    val add: StringResource,
) {
    CHECKLIST(Res.string.section_add_checklist),
    PREREQUISITES(Res.string.section_add_prerequisites),
    SUBTASKS(Res.string.section_add_subtasks),
}

/** Only the sections in [used] are shown; the others are a button until asked for. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun OnDemandSections(taskId: String, used: Set<PageSection>, content: @Composable (PageSection) -> Unit) {
    var asked by rememberSaveable(taskId) { mutableStateOf(emptyList<String>()) }
    val (shown, hidden) = PageSection.entries.partition { it in used || it.name in asked }
    shown.forEach { content(it) }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        hidden.forEach { section ->
            AssistChip(onClick = { asked = asked + section.name }, label = { Text(stringResource(section.add)) })
        }
    }
}
