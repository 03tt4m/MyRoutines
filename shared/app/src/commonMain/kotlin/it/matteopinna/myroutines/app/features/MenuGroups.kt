package it.matteopinna.myroutines.app.features

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.app.navigation.MenuGroup
import it.matteopinna.myroutines.app.navigation.MenuLayout
import it.matteopinna.myroutines.app.settings.MenuLayoutRepository
import org.koin.compose.koinInject

/** The menu as the user ordered it, without the areas switched off; empty headings are left out. */
@Composable
internal fun menuGroups(): List<MenuGroup> {
    val repository = koinInject<MenuLayoutRepository>()
    val layout by remember(repository) { repository.observe() }.collectAsStateWithLifecycle(MenuLayout())
    val visible = visibleDestinations()
    return layout.groups
        .map { group -> group.copy(items = group.items.filter { it in visible }) }
        .filter { it.items.isNotEmpty() }
}
