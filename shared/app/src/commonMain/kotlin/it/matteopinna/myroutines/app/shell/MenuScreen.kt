package it.matteopinna.myroutines.app.shell

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.app.features.menuGroups
import it.matteopinna.myroutines.app.navigation.Destination
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import org.jetbrains.compose.resources.stringResource

/** Every section, same order, headings and names as the desktop sidebar. */
@Composable
internal fun MenuScreen(onNavigate: (Destination) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.cardGap)) {
        // What is already in the bottom bar is not repeated here.
        menuGroups().forEach { (group, destinations) ->
            val others = destinations.filterNot { it.inMobileBar }
            if (others.isEmpty()) return@forEach
            SectionHeader(stringResource(group.label))
            others.forEach { destination -> MenuItem(destination, onNavigate) }
        }
    }
}

@Composable
private fun MenuItem(destination: Destination, onNavigate: (Destination) -> Unit) {
    ListItem(
        headlineContent = { Text(stringResource(destination.label)) },
        leadingContent = { Icon(destination.icon, contentDescription = null) },
        trailingContent = { if (destination == Destination.NOTIFICATIONS) UnreadBadge(unreadNotifications()) },
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier =
            Modifier.clip(RoundedCornerShape(0.dp)).heightIn(min = 48.dp).clickable(role = Role.Button) {
                onNavigate(destination)
            },
    )
}
