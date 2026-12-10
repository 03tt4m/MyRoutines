package it.matteopinna.myroutines.designsystem.component

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.designsystem.theme.PlatformStyle

/** Page title on the left, discreet status and page actions on the right. */
@Composable
fun PageHeader(
    title: String,
    modifier: Modifier = Modifier,
    /** What comes before the title, such as the way back. */
    leading: @Composable RowScope.() -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
) {
    val spacing = AppTheme.spacing
    val titleStyle =
        if (AppTheme.platformStyle == PlatformStyle.DESKTOP) {
            MaterialTheme.typography.headlineLarge
        } else {
            MaterialTheme.typography.headlineSmall
        }
    Row(
        modifier = modifier.fillMaxWidth().padding(top = spacing.pageTop, bottom = spacing.cardGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leading()
        Text(
            text = title,
            style = titleStyle,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        actions()
    }
}
