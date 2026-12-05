package it.matteopinna.myroutines.feature.tasks.presentation.fields

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.feature.tasks.domain.CustomField
import it.matteopinna.myroutines.feature.tasks.domain.FieldValues
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.field_calculated_empty
import it.matteopinna.myroutines.feature.tasks.resources.field_rating_of
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

/** One to five stars; tapping the current vote clears it. */
@Composable
internal fun RatingField(field: CustomField, rating: Int, onRate: (String) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(field.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Row(horizontalArrangement = Arrangement.spacedBy(0.dp)) {
            (1..FieldValues.MAX_RATING).forEach { star ->
                val label = stringResource(Res.string.field_rating_of, star)
                IconButton(
                    onClick = { onRate(if (star == rating) "" else star.toString()) },
                    modifier = Modifier.semantics { contentDescription = label },
                ) {
                    Icon(
                        Icons.Rounded.Star,
                        contentDescription = null,
                        tint =
                            if (star <= rating) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            },
                    )
                }
            }
        }
    }
}

@Composable
internal fun CalculatedField(field: CustomField, value: Double?) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(field.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Text(
            value?.let(::formatNumber) ?: stringResource(Res.string.field_calculated_empty),
            style = MaterialTheme.typography.bodyLarge,
            color =
                if (value ==
                    null
                ) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
        )
    }
}

/** Up to two decimals, with the Italian comma. */
internal fun formatNumber(value: Double): String {
    val rounded = kotlin.math.round(value * HUNDRED) / HUNDRED
    return FieldValues.plain(rounded).replace('.', ',')
}

internal fun String.toDateOrNull(): LocalDate? = runCatching { LocalDate.parse(this) }.getOrNull()

private const val HUNDRED = 100.0
