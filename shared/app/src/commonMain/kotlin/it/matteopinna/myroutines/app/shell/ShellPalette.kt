package it.matteopinna.myroutines.app.shell

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import it.matteopinna.myroutines.app.features.visibleDestinations
import it.matteopinna.myroutines.app.navigation.Destination
import it.matteopinna.myroutines.app.navigation.destination
import it.matteopinna.myroutines.app.resources.Res
import it.matteopinna.myroutines.app.resources.command_capture
import it.matteopinna.myroutines.app.resources.command_capture_keywords
import it.matteopinna.myroutines.feature.search.domain.SearchKind
import it.matteopinna.myroutines.feature.search.presentation.Command
import it.matteopinna.myroutines.feature.search.presentation.CommandPalette
import org.jetbrains.compose.resources.stringResource

/** Ctrl+K: the commands of the shell and the search over everything stored. */
@Composable
internal fun ShellPalette(
    onCapture: () -> Unit,
    onTaskFound: (String) -> Unit,
    navigate: (Destination) -> Unit,
    onDismiss: () -> Unit,
) {
    val captureTitle = stringResource(Res.string.command_capture)
    val captureKeywords = stringResource(Res.string.command_capture_keywords)
    val destinations = visibleDestinations().filter { it.onDesktop }
    val labels = destinations.map { stringResource(it.label) }
    val commands =
        remember(labels, captureTitle, captureKeywords) {
            listOf(
                Command(
                    id = "capture",
                    title = captureTitle,
                    icon = Icons.Rounded.Add,
                    keywords = captureKeywords.split(' '),
                    run = onCapture,
                ),
            ) +
                destinations.mapIndexed { index, destination ->
                    Command(
                        id = "go:${destination.name}",
                        title = labels[index],
                        icon = destination.icon,
                        run = { navigate(destination) },
                    )
                }
        }
    CommandPalette(
        commands = commands,
        onOpenResult = { result ->
            if (result.kind == SearchKind.TASK) onTaskFound(result.id)
            navigate(result.kind.destination())
        },
        onDismiss = onDismiss,
    )
}
