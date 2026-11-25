package it.matteopinna.myroutines.app.shell

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import it.matteopinna.myroutines.app.navigation.Destination
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import org.jetbrains.compose.resources.stringResource

/** Every section, same order and names as the desktop sidebar. */
@Composable
internal fun MenuScreen(onNavigate: (Destination) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.cardGap)) {
        Destination.entries.filter { it.onDesktop }.forEach { destination ->
            ListItem(
                headlineContent = { Text(stringResource(destination.label)) },
                leadingContent = { Icon(destination.icon, contentDescription = null) },
                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.clip(MaterialTheme.shapes.medium).clickable { onNavigate(destination) },
            )
        }
    }
}
