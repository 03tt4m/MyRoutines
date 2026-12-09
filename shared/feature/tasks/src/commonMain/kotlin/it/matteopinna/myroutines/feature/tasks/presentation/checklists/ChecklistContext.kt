package it.matteopinna.myroutines.feature.tasks.presentation.checklists

import it.matteopinna.myroutines.database.ChecklistReset
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.checklist_context_general
import it.matteopinna.myroutines.feature.tasks.resources.checklist_context_home
import it.matteopinna.myroutines.feature.tasks.resources.checklist_context_study
import it.matteopinna.myroutines.feature.tasks.resources.checklist_context_travel
import it.matteopinna.myroutines.feature.tasks.resources.checklist_context_work
import it.matteopinna.myroutines.feature.tasks.resources.checklist_reset_daily
import it.matteopinna.myroutines.feature.tasks.resources.checklist_reset_manual
import it.matteopinna.myroutines.feature.tasks.resources.checklist_reset_weekly
import org.jetbrains.compose.resources.StringResource

/** The setting a checklist belongs to; stored by name, so a checklist keeps it in every language. */
internal enum class ChecklistContext(
    val label: StringResource,
) {
    STUDY(Res.string.checklist_context_study),
    WORK(Res.string.checklist_context_work),
    TRAVEL(Res.string.checklist_context_travel),
    HOME(Res.string.checklist_context_home),
    GENERAL(Res.string.checklist_context_general),
    ;

    companion object {
        /** Null for an empty or unknown value, such as one written by a newer version. */
        fun fromStored(value: String): ChecklistContext? = entries.firstOrNull { it.name == value }
    }
}

internal fun ChecklistReset.label(): StringResource =
    when (this) {
        ChecklistReset.MANUAL -> Res.string.checklist_reset_manual
        ChecklistReset.DAILY -> Res.string.checklist_reset_daily
        ChecklistReset.WEEKLY -> Res.string.checklist_reset_weekly
    }
