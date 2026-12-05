package it.matteopinna.myroutines.sync.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.component.SectionCard
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.sync.calendar.CalendarConflict
import it.matteopinna.myroutines.sync.calendar.ConflictReason
import it.matteopinna.myroutines.sync.calendar.GoogleImportConflict
import it.matteopinna.myroutines.sync.resources.Res
import it.matteopinna.myroutines.sync.resources.calendar_apply
import it.matteopinna.myroutines.sync.resources.calendar_conflict_deleted
import it.matteopinna.myroutines.sync.resources.calendar_conflict_edited
import it.matteopinna.myroutines.sync.resources.calendar_conflict_refused
import it.matteopinna.myroutines.sync.resources.calendar_discard
import it.matteopinna.myroutines.sync.resources.calendar_import_conflicts
import it.matteopinna.myroutines.sync.resources.calendar_import_conflicts_hint
import it.matteopinna.myroutines.sync.resources.calendar_import_google_version
import it.matteopinna.myroutines.sync.resources.calendar_import_keep_app
import it.matteopinna.myroutines.sync.resources.calendar_import_use_google
import org.jetbrains.compose.resources.stringResource

/** A version of an event set aside, to apply or discard. */
@Composable
internal fun CalendarConflictItem(
    conflict: CalendarConflict,
    importedConflicts: List<GoogleImportConflict>,
    viewModel: CalendarAccountViewModel,
) {
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight)) {
        Text(conflict.title, style = MaterialTheme.typography.bodyLarge)
        val reason =
            when (conflict.reason) {
                ConflictReason.EDITED_ON_GOOGLE -> Res.string.calendar_conflict_edited
                ConflictReason.DELETED_ON_GOOGLE -> Res.string.calendar_conflict_deleted
                ConflictReason.REFUSED_BY_GOOGLE -> Res.string.calendar_conflict_refused
            }
        Hint("${conflict.calendar} · ${stringResource(reason)}")
        Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
            TextButton(onClick = { viewModel.applyMine(conflict) }) {
                Text(stringResource(Res.string.calendar_apply))
            }
            TextButton(onClick = { viewModel.discard(conflict) }) {
                Text(stringResource(Res.string.calendar_discard))
            }
        }
        if (importedConflicts.isNotEmpty()) ImportedConflictsBlock(importedConflicts, viewModel)
    }
}

/** Imported events whose Google source changed after the user edited the copy. */
@Composable
internal fun ImportedConflictsBlock(
    importedConflicts: List<GoogleImportConflict>,
    viewModel: CalendarAccountViewModel,
) {
    Title(stringResource(Res.string.calendar_import_conflicts))
    SectionCard {
        Hint(stringResource(Res.string.calendar_import_conflicts_hint))
        importedConflicts.forEach { conflict ->
            Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight)) {
                Text(conflict.googleTitle, style = MaterialTheme.typography.bodyLarge)
                Hint(
                    stringResource(
                        Res.string.calendar_import_google_version,
                        conflict.calendar,
                        conflict.localTitle,
                    ),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                    TextButton(onClick = { viewModel.useImportedGoogleVersion(conflict) }) {
                        Text(stringResource(Res.string.calendar_import_use_google))
                    }
                    TextButton(onClick = { viewModel.keepImportedAppVersion(conflict) }) {
                        Text(stringResource(Res.string.calendar_import_keep_app))
                    }
                }
            }
        }
    }
}
