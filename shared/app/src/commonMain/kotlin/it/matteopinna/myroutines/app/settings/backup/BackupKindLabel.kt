package it.matteopinna.myroutines.app.settings.backup

import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.app.resources.Res
import it.matteopinna.myroutines.app.resources.backup_kind_automatic
import it.matteopinna.myroutines.app.resources.backup_kind_manual
import it.matteopinna.myroutines.app.resources.backup_kind_pre_migration
import it.matteopinna.myroutines.app.resources.backup_kind_pre_restore
import it.matteopinna.myroutines.database.backup.BackupReason
import org.jetbrains.compose.resources.stringResource

/** Returns the localized label for a backup reason. */
@Composable
internal fun kindLabel(reason: BackupReason): String =
    stringResource(
        when (reason) {
            BackupReason.MANUAL -> Res.string.backup_kind_manual
            BackupReason.AUTOMATIC -> Res.string.backup_kind_automatic
            BackupReason.PRE_MIGRATION -> Res.string.backup_kind_pre_migration
            BackupReason.PRE_RESTORE -> Res.string.backup_kind_pre_restore
        },
    )
