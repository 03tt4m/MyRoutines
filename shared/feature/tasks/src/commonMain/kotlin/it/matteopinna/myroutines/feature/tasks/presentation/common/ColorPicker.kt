package it.matteopinna.myroutines.feature.tasks.presentation.common

import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.designsystem.component.LabelColorPicker
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.project_color
import org.jetbrains.compose.resources.stringResource

@Composable
fun ColorPicker(selected: Int, onSelected: (Int) -> Unit) {
    LabelColorPicker(stringResource(Res.string.project_color), selected, onSelected)
}
