package it.matteopinna.myroutines.app.shell

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.PageHeader
import it.matteopinna.myroutines.designsystem.theme.AppTheme

@Composable
internal fun SimplePage(title: String, modifier: Modifier, content: @Composable () -> Unit) {
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()).padding(horizontal = AppTheme.spacing.pageHorizontal),
    ) {
        PageHeader(title = title)
        content()
        // The last rows scroll clear of the floating search and capture buttons of the phone.
        Spacer(Modifier.height(CLEAR_OF_BUTTONS))
    }
}

private val CLEAR_OF_BUTTONS = 96.dp
