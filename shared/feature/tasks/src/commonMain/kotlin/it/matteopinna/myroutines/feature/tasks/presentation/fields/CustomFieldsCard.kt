package it.matteopinna.myroutines.feature.tasks.presentation.fields

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.component.TimePickDialog
import it.matteopinna.myroutines.feature.tasks.domain.CustomField
import it.matteopinna.myroutines.feature.tasks.domain.FieldKind
import it.matteopinna.myroutines.feature.tasks.domain.FieldValues
import it.matteopinna.myroutines.feature.tasks.presentation.editor.DateRow
import it.matteopinna.myroutines.feature.tasks.presentation.editor.EditorCard
import it.matteopinna.myroutines.feature.tasks.presentation.editor.LinkPicker
import it.matteopinna.myroutines.feature.tasks.presentation.editor.SwitchRow
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.field_calculated_empty
import it.matteopinna.myroutines.feature.tasks.resources.field_invalid
import it.matteopinna.myroutines.feature.tasks.resources.field_minutes
import it.matteopinna.myroutines.feature.tasks.resources.field_none
import it.matteopinna.myroutines.feature.tasks.resources.field_rating_of
import it.matteopinna.myroutines.feature.tasks.resources.field_time
import it.matteopinna.myroutines.feature.tasks.resources.fields_title
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.stringResource

/**
 * The custom fields of a task or project, each with the editor of its type. [onSet] receives what the user
 * typed or picked and returns false when it is not a valid value; [debounce] is true while typing.
 */
@Composable
internal fun CustomFieldsCard(
    state: FieldsState,
    today: LocalDate,
    onSet: (field: CustomField, input: String, debounce: Boolean) -> Boolean,
) {
    if (state.fields.isEmpty()) return
    SectionHeader(stringResource(Res.string.fields_title))
    EditorCard {
        state.fields.forEach { field ->
            val stored = state.values[field.id].orEmpty()
            when (field.kind) {
                FieldKind.TEXT, FieldKind.NUMBER, FieldKind.DURATION, FieldKind.PERCENTAGE -> {
                    TypedField(field, stored, onSet)
                }

                FieldKind.BOOLEAN -> {
                    SwitchRow(field.name, null, stored == FieldValues.TRUE) { checked ->
                        onSet(field, if (checked) FieldValues.TRUE else "", false)
                    }
                }

                FieldKind.DATE -> {
                    DateRow(field.name, stored.toDateOrNull(), today) { onSet(field, it?.toString().orEmpty(), false) }
                }

                FieldKind.DATETIME -> {
                    DateTimeField(field, stored, today, onSet)
                }

                FieldKind.SELECT -> {
                    LinkPicker(
                        label = field.name,
                        items = field.options,
                        selected = field.options.firstOrNull { it == stored },
                        noneLabel = stringResource(Res.string.field_none),
                        name = { it },
                        color = null,
                        onSelected = { onSet(field, it.orEmpty(), false) },
                    )
                }

                FieldKind.RATING -> {
                    RatingField(field, stored.toIntOrNull() ?: 0) { onSet(field, it, false) }
                }

                FieldKind.CALCULATED -> {
                    CalculatedField(field, state.calculated[field.id])
                }

                FieldKind.LINK -> {
                    val choices = state.links.filter { it.target == field.target }
                    LinkPicker(
                        label = field.name,
                        items = choices,
                        selected = choices.firstOrNull { it.id == stored },
                        noneLabel = stringResource(Res.string.field_none),
                        name = { it.title },
                        color = null,
                        onSelected = { onSet(field, it?.id.orEmpty(), false) },
                    )
                }
            }
        }
    }
}

/** Text and numbers: saved while typing when valid, an error under the field when not. */
@Composable
private fun TypedField(
    field: CustomField,
    stored: String,
    onSet: (CustomField, String, Boolean) -> Boolean,
) {
    var text by remember(field.id) { mutableStateOf(stored) }
    var invalid by remember(field.id) { mutableStateOf(false) }
    val numeric = field.kind != FieldKind.TEXT
    OutlinedTextField(
        value = text,
        onValueChange = {
            text = it
            invalid = !onSet(field, it, true)
        },
        label = { Text(field.name) },
        suffix =
            when (field.kind) {
                FieldKind.PERCENTAGE -> ({ Text("%") })
                FieldKind.DURATION -> ({ Text(stringResource(Res.string.field_minutes)) })
                else -> null
            },
        isError = invalid,
        supportingText = if (invalid) ({ Text(stringResource(Res.string.field_invalid)) }) else null,
        singleLine = numeric,
        minLines = 1,
        keyboardOptions =
            KeyboardOptions(
                keyboardType =
                    when (field.kind) {
                        FieldKind.DURATION -> KeyboardType.Number
                        FieldKind.TEXT -> KeyboardType.Text
                        else -> KeyboardType.Decimal
                    },
            ),
        modifier = Modifier.fillMaxWidth(),
    )
}

/** A day, then an hour of that day; the hour starts at 9:00 when only the day is picked. */
@Composable
private fun DateTimeField(
    field: CustomField,
    stored: String,
    today: LocalDate,
    onSet: (CustomField, String, Boolean) -> Boolean,
) {
    val current = runCatching { LocalDateTime.parse(stored) }.getOrNull()
    var picking by remember { mutableStateOf(false) }
    DateRow(field.name, current?.date, today) { date ->
        val time = current?.time ?: DEFAULT_TIME
        onSet(field, date?.let { LocalDateTime(it, time).toString() }.orEmpty(), false)
    }
    if (current != null) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(Res.string.field_time),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = { picking = true }) {
                Text(current.time.toString().take(TIME_CHARS))
            }
        }
    }
    if (picking && current != null) {
        TimePickDialog(
            title = field.name,
            initial = current.time,
            onDismiss = { picking = false },
            onConfirm = { time ->
                picking = false
                onSet(field, LocalDateTime(current.date, time).toString(), false)
            },
        )
    }
}

/** One to five stars; tapping the current vote clears it. */
@Composable
private fun RatingField(field: CustomField, rating: Int, onRate: (String) -> Unit) {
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
private fun CalculatedField(field: CustomField, value: Double?) {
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

private fun String.toDateOrNull(): LocalDate? = runCatching { LocalDate.parse(this) }.getOrNull()

private val DEFAULT_TIME = LocalTime(9, 0)
private const val TIME_CHARS = 5
private const val HUNDRED = 100.0
