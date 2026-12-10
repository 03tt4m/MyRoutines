package it.matteopinna.myroutines.designsystem.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.designsystem.theme.AppTheme

/** The title of a group of settings: the same everywhere, over the card or the rows it names. */
@Composable
fun SettingsHeading(text: String, modifier: Modifier = Modifier) {
    Column(modifier.padding(top = AppTheme.spacing.sectionGap)) { CardTitle(text) }
}
