package it.matteopinna.myroutines.app.features

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.app.navigation.Destination
import org.koin.compose.koinInject

/** Every page the navigation should list, without those of the areas switched off. */
@Composable
internal fun visibleDestinations(): List<Destination> {
    val flags = koinInject<FeatureFlags>()
    val off by remember(flags) { flags.observeOff() }.collectAsStateWithLifecycle(emptySet())
    return remember(off) {
        val hidden = off.flatMapTo(mutableSetOf()) { it.destinations }
        Destination.entries.filterNot { it in hidden }
    }
}
