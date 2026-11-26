package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.core.time.shortDateLabel
import it.matteopinna.myroutines.feature.tasks.domain.BatchAction
import it.matteopinna.myroutines.feature.tasks.domain.Priority
import it.matteopinna.myroutines.feature.tasks.domain.Project
import it.matteopinna.myroutines.feature.tasks.domain.Tier
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.batch_no_project
import it.matteopinna.myroutines.feature.tasks.resources.batch_title_complete
import it.matteopinna.myroutines.feature.tasks.resources.batch_title_delete
import it.matteopinna.myroutines.feature.tasks.resources.batch_title_due
import it.matteopinna.myroutines.feature.tasks.resources.batch_title_due_clear
import it.matteopinna.myroutines.feature.tasks.resources.batch_title_priority
import it.matteopinna.myroutines.feature.tasks.resources.batch_title_project
import it.matteopinna.myroutines.feature.tasks.resources.batch_title_reopen
import it.matteopinna.myroutines.feature.tasks.resources.batch_title_tier
import it.matteopinna.myroutines.feature.tasks.resources.priority_high
import it.matteopinna.myroutines.feature.tasks.resources.priority_low
import it.matteopinna.myroutines.feature.tasks.resources.priority_medium
import it.matteopinna.myroutines.feature.tasks.resources.priority_none
import it.matteopinna.myroutines.feature.tasks.resources.tier_essential
import it.matteopinna.myroutines.feature.tasks.resources.tier_optional
import it.matteopinna.myroutines.feature.tasks.resources.tier_target
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

internal fun Priority.label(): StringResource =
    when (this) {
        Priority.NONE -> Res.string.priority_none
        Priority.LOW -> Res.string.priority_low
        Priority.MEDIUM -> Res.string.priority_medium
        Priority.HIGH -> Res.string.priority_high
    }

internal fun Tier.label(): StringResource =
    when (this) {
        Tier.ESSENTIAL -> Res.string.tier_essential
        Tier.TARGET -> Res.string.tier_target
        Tier.OPTIONAL -> Res.string.tier_optional
    }

/** Title of the confirmation: what the batch does, to how many tasks. */
@Composable
internal fun BatchAction.title(count: Int, today: LocalDate, projects: List<Project>): String =
    when (this) {
        BatchAction.Complete -> {
            stringResource(Res.string.batch_title_complete, count)
        }

        BatchAction.Reopen -> {
            stringResource(Res.string.batch_title_reopen, count)
        }

        BatchAction.Delete -> {
            stringResource(Res.string.batch_title_delete, count)
        }

        is BatchAction.SetPriority -> {
            stringResource(Res.string.batch_title_priority, count, stringResource(priority.label()))
        }

        is BatchAction.SetDueDate -> {
            if (date == null) {
                stringResource(Res.string.batch_title_due_clear, count)
            } else {
                stringResource(Res.string.batch_title_due, count, shortDateLabel(date, today))
            }
        }

        is BatchAction.MoveToProject -> {
            val name =
                projects.firstOrNull { it.id == projectId }?.name ?: stringResource(Res.string.batch_no_project)
            stringResource(Res.string.batch_title_project, count, name)
        }

        is BatchAction.SetTier -> {
            stringResource(Res.string.batch_title_tier, count, stringResource(tier.label()))
        }
    }
