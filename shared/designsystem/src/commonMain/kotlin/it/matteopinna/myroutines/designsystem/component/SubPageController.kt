package it.matteopinna.myroutines.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout

/** Opens a full page above the page that hosts [SubPageHost]; [close] goes back to it. */
class SubPageController internal constructor(
    private val show: (@Composable () -> Unit) -> Unit,
    val close: () -> Unit,
) {
    fun open(page: @Composable () -> Unit) = show(page)
}

/** Null where there is no host: the caller then has nothing to open. */
val LocalSubPage = staticCompositionLocalOf<SubPageController?> { null }

/**
 * Lets the content open a sub-element (a milestone, a step) as a page of its own instead of a dialog.
 * While the sub-page is open the content stays composed but out of sight, so what is being typed in it is kept.
 */
@Composable
fun SubPageHost(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    var page by remember { mutableStateOf<(@Composable () -> Unit)?>(null) }
    val controller = remember { SubPageController(show = { page = it }, close = { page = null }) }
    val open = page
    Box(modifier.fillMaxSize()) {
        CompositionLocalProvider(LocalSubPage provides controller) {
            Box(if (open == null) Modifier.fillMaxSize() else Modifier.layout { _, _ -> layout(0, 0) {} }) {
                content()
            }
            open?.invoke()
        }
    }
}
