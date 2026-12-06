package it.matteopinna.myroutines.app.settings

import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.app.resources.Res
import it.matteopinna.myroutines.app.resources.settings_text_size
import it.matteopinna.myroutines.app.resources.settings_text_size_large
import it.matteopinna.myroutines.app.resources.settings_text_size_largest
import it.matteopinna.myroutines.app.resources.settings_text_size_normal
import it.matteopinna.myroutines.app.windows.ChoiceRow
import it.matteopinna.myroutines.designsystem.theme.TextSize
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun TextSizeRow(selected: TextSize, onSelected: (TextSize) -> Unit) {
    ChoiceRow(
        title = stringResource(Res.string.settings_text_size),
        options = TextSize.entries,
        selected = selected,
        label = {
            stringResource(
                when (it) {
                    TextSize.NORMAL -> Res.string.settings_text_size_normal
                    TextSize.LARGE -> Res.string.settings_text_size_large
                    TextSize.LARGEST -> Res.string.settings_text_size_largest
                },
            )
        },
        onSelected = onSelected,
    )
}
