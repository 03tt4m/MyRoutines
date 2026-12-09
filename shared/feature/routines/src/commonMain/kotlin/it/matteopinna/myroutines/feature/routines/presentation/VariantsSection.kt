package it.matteopinna.myroutines.feature.routines.presentation

import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.feature.routines.domain.Routine
import it.matteopinna.myroutines.feature.routines.resources.Res
import it.matteopinna.myroutines.feature.routines.resources.delete
import it.matteopinna.myroutines.feature.routines.resources.variant_add
import it.matteopinna.myroutines.feature.routines.resources.variant_name
import it.matteopinna.myroutines.feature.routines.resources.variant_new
import it.matteopinna.myroutines.feature.routines.resources.variants_title
import org.jetbrains.compose.resources.stringResource

/** Spec §4 Variants: versions of the routine besides the three common ones. */
@Composable
internal fun VariantsSection(routine: Routine, onUpdate: ((Routine) -> Routine) -> Unit) {
    FieldLabel(stringResource(Res.string.variants_title))
    routine.variants.filter { it.isCustom }.forEach { variant ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = routine.variantNames[variant].orEmpty(),
                onValueChange = { name -> onUpdate { it.copy(variantNames = it.variantNames + (variant to name)) } },
                label = { Text(stringResource(Res.string.variant_name)) },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { onUpdate { it.copy(variantNames = it.variantNames - variant) } }) {
                Icon(Icons.Rounded.Close, contentDescription = stringResource(Res.string.delete))
            }
        }
    }
    val newName = stringResource(Res.string.variant_new)
    if (routine.addingVariant(newName) != null) {
        TextButton(onClick = { onUpdate { it.addingVariant(newName) ?: it } }) {
            Text(stringResource(Res.string.variant_add))
        }
    }
}
