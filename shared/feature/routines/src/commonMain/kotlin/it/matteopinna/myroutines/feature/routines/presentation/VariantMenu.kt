package it.matteopinna.myroutines.feature.routines.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.feature.routines.domain.Routine
import it.matteopinna.myroutines.feature.routines.domain.Variant
import it.matteopinna.myroutines.feature.routines.resources.Res
import it.matteopinna.myroutines.feature.routines.resources.run_variant_change
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun VariantMenu(
    variant: Variant,
    routine: Routine,
    onSelected: (Variant) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    Box {
        TextButton(onClick = { open = true }) {
            Text(variantName(variant, routine) + " · " + stringResource(Res.string.run_variant_change))
            Icon(Icons.Rounded.ArrowDropDown, contentDescription = null)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            routine.variants.forEach { entry ->
                DropdownMenuItem(
                    text = { Text(variantName(entry, routine)) },
                    enabled = entry != variant,
                    onClick = {
                        open = false
                        onSelected(entry)
                    },
                )
            }
        }
    }
}
