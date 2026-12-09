package it.matteopinna.myroutines.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import it.matteopinna.myroutines.designsystem.theme.AppTheme

/**
 * A dedicated page for creating or editing one element: title, Annulla and Salva on top, the fields below.
 * Back (and Esc) cancels, like the Annulla button. Nothing is written until [onSave].
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun FormPage(
    title: String,
    saveLabel: String,
    cancelLabel: String,
    canSave: Boolean,
    onSave: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    /** False when the page sits inside something that already scrolls (the settings hub). */
    scrolls: Boolean = true,
    content: @Composable () -> Unit,
) {
    val spacing = AppTheme.spacing
    BackHandler(onBack = onCancel)
    Column(
        modifier
            .then(if (scrolls) Modifier.fillMaxSize().verticalScroll(rememberScrollState()) else Modifier)
            .padding(horizontal = spacing.pageHorizontal)
            .widthIn(max = LayoutWidths.contentMax),
        verticalArrangement = Arrangement.spacedBy(spacing.cardGap),
    ) {
        PageHeader(title = title) {
            TextButton(onClick = onCancel) { Text(cancelLabel) }
            Button(onClick = onSave, enabled = canSave) { Text(saveLabel) }
        }
        content()
    }
}
