package it.matteopinna.myroutines.designsystem.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

private val MAX_HEIGHT = 420.dp

/** One change: when, what and, if there is one, the reason. */
data class HistoryLine(
    val at: String,
    val change: String,
    val note: String? = null,
    val onClick: (() -> Unit)? = null,
)

/** The history of something, opened from its "more" menu: newest first, scrolling when it is long. */
@Composable
fun HistoryDialog(
    title: String,
    lines: List<HistoryLine>,
    emptyText: String,
    closeLabel: String,
    onDismiss: () -> Unit,
    action: @Composable (() -> Unit)? = null,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = MAX_HEIGHT).verticalScroll(rememberScrollState())) {
                if (lines.isEmpty()) Text(emptyText)
                lines.forEach { line -> HistoryRow(line) }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(closeLabel) } },
        dismissButton = action,
    )
}

@Composable
private fun HistoryRow(line: HistoryLine) {
    val colors = MaterialTheme.colorScheme
    val click = line.onClick
    val modifier = if (click == null) Modifier else Modifier.clickable(role = Role.Button, onClick = click)
    Column(modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Text(line.at, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
        Text(line.change, style = MaterialTheme.typography.bodyLarge)
        line.note?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant) }
    }
    HorizontalDivider(color = colors.outlineVariant)
}
