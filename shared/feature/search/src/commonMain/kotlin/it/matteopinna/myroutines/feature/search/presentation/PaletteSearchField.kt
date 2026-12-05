package it.matteopinna.myroutines.feature.search.presentation

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.input.ImeAction
import it.matteopinna.myroutines.feature.search.resources.Res
import it.matteopinna.myroutines.feature.search.resources.palette_clear
import it.matteopinna.myroutines.feature.search.resources.palette_placeholder
import org.jetbrains.compose.resources.stringResource

/** The palette's query box; arrows move the selection and Enter opens it. */
@Composable
internal fun PaletteSearchField(
    query: String,
    onQuery: (String) -> Unit,
    focus: FocusRequester,
    onDown: () -> Unit,
    onUp: () -> Unit,
    onActivate: () -> Unit,
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQuery,
        placeholder = { Text(stringResource(Res.string.palette_placeholder)) },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQuery("") }) {
                    Icon(Icons.Rounded.Clear, contentDescription = stringResource(Res.string.palette_clear))
                }
            }
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onActivate() }),
        modifier =
            Modifier.fillMaxWidth().focusRequester(focus).onPreviewKeyEvent {
                handleNavigation(it, onDown, onUp, onActivate)
            },
    )
}

private fun handleNavigation(
    event: KeyEvent,
    onDown: () -> Unit,
    onUp: () -> Unit,
    onActivate: () -> Unit,
): Boolean {
    if (event.type != KeyEventType.KeyDown) return false
    val action =
        when (event.key) {
            Key.DirectionDown -> onDown
            Key.DirectionUp -> onUp
            Key.Enter, Key.NumPadEnter -> onActivate
            else -> return false
        }
    action()
    return true
}
