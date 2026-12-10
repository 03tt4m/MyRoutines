package it.matteopinna.myroutines.app.settings.diagnostics

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import it.matteopinna.myroutines.app.platform.LocalFileTransfer
import it.matteopinna.myroutines.app.resources.Res
import it.matteopinna.myroutines.app.resources.diagnostics_export
import it.matteopinna.myroutines.app.resources.diagnostics_hint
import it.matteopinna.myroutines.app.resources.diagnostics_title
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import it.matteopinna.myroutines.designsystem.component.SettingsHeading
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** Settings > Diagnostics: one button that saves the local log where the user chooses. */
@Composable
internal fun DiagnosticsSection(versionName: String, modifier: Modifier = Modifier) {
    val viewModel = koinViewModel<DiagnosticsViewModel>()
    val transfer = LocalFileTransfer.current
    ShowMessages(viewModel.messages)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.cardGap)) {
        SettingsHeading(stringResource(Res.string.diagnostics_title))
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(AppTheme.spacing.cardPadding),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.cardGap),
        ) {
            Text(
                stringResource(Res.string.diagnostics_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(onClick = { viewModel.export(transfer, versionName) }) {
                Text(stringResource(Res.string.diagnostics_export))
            }
        }
    }
}
