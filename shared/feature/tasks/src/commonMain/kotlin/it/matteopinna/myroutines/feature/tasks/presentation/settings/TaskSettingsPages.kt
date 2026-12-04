package it.matteopinna.myroutines.feature.tasks.presentation.settings

import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.designsystem.settings.SettingsHeader
import it.matteopinna.myroutines.designsystem.settings.SettingsItem
import it.matteopinna.myroutines.designsystem.settings.SettingsPage
import it.matteopinna.myroutines.designsystem.settings.SettingsSection
import it.matteopinna.myroutines.feature.tasks.presentation.labels.LabelsManager
import it.matteopinna.myroutines.feature.tasks.presentation.templates.TemplatesManager
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.settings_group_labels
import it.matteopinna.myroutines.feature.tasks.resources.settings_group_tasks
import it.matteopinna.myroutines.feature.tasks.resources.settings_group_templates
import it.matteopinna.myroutines.feature.tasks.resources.settings_labels
import it.matteopinna.myroutines.feature.tasks.resources.settings_labels_keywords
import it.matteopinna.myroutines.feature.tasks.resources.settings_overdue
import it.matteopinna.myroutines.feature.tasks.resources.settings_overdue_keywords
import it.matteopinna.myroutines.feature.tasks.resources.settings_templates
import it.matteopinna.myroutines.feature.tasks.resources.settings_templates_keywords
import org.jetbrains.compose.resources.stringResource

/** Overdue tasks and completion of parent tasks. */
internal class TaskBehaviourSettingsPage : SettingsPage {
    override val section = SettingsSection.TASKS

    @Composable
    override fun header() =
        SettingsHeader(
            stringResource(Res.string.settings_overdue),
            stringResource(Res.string.settings_group_tasks),
        )

    @Composable
    override fun items() =
        listOf(
            SettingsItem(
                "overdue",
                stringResource(Res.string.settings_overdue),
                stringResource(Res.string.settings_overdue_keywords),
            ),
        )

    @Composable
    override fun Content(visibleIds: Set<String>) {
        OverdueSettingsSection()
        ParentCompletionSection()
    }
}

/** Categories and tags. */
internal class LabelsSettingsPage : SettingsPage {
    override val section = SettingsSection.LABELS

    @Composable
    override fun header() =
        SettingsHeader(
            stringResource(Res.string.settings_labels),
            stringResource(Res.string.settings_group_labels),
        )

    @Composable
    override fun items() =
        listOf(
            SettingsItem(
                "labels",
                stringResource(Res.string.settings_labels),
                stringResource(Res.string.settings_labels_keywords),
            ),
        )

    @Composable
    override fun Content(visibleIds: Set<String>) {
        LabelsManager()
    }
}

/** Task and project templates, custom fields. */
internal class TemplatesSettingsPage : SettingsPage {
    override val section = SettingsSection.TEMPLATES

    @Composable
    override fun header() =
        SettingsHeader(
            stringResource(Res.string.settings_templates),
            stringResource(Res.string.settings_group_templates),
        )

    @Composable
    override fun items() =
        listOf(
            SettingsItem(
                "templates",
                stringResource(Res.string.settings_templates),
                stringResource(Res.string.settings_templates_keywords),
            ),
        )

    @Composable
    override fun Content(visibleIds: Set<String>) {
        TemplatesManager()
    }
}
