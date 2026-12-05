package it.matteopinna.myroutines.feature.timer.presentation

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import it.matteopinna.myroutines.core.ledger.Attribution
import it.matteopinna.myroutines.core.ledger.EntryDetails
import it.matteopinna.myroutines.core.ledger.equalWeights
import it.matteopinna.myroutines.feature.timer.domain.Activity
import it.matteopinna.myroutines.feature.timer.domain.AttributionOption

private const val WEIGHT_DIGITS = 3

/** The optional part of the activity dialog: details and what the activity counts for (ADR 0020). */
@Stable
internal class ActivityExtrasForm(
    initial: Activity?,
) {
    private val start = initial?.details ?: EntryDetails()
    var quantity by mutableStateOf(start.quantity?.let(::quantityText).orEmpty())
    var unit by mutableStateOf(start.quantityUnit.orEmpty())
    var quality by mutableStateOf(start.quality)
    var energy by mutableStateOf(start.energy)
    var attributions by mutableStateOf(initial?.attributions.orEmpty())

    /** An unreadable number becomes a negative one, so the draft is not valid and cannot be saved. */
    val details: EntryDetails
        get() {
            val text = quantity.trim().replace(',', '.')
            val number = if (text.isEmpty()) null else text.toDoubleOrNull() ?: -1.0
            return EntryDetails(number, unit.trim().ifEmpty { null }, quality, energy)
        }

    val hasContent: Boolean get() = details != EntryDetails() || attributions.isNotEmpty()

    val total: Int get() = attributions.sumOf { it.weight }

    fun add(option: AttributionOption) {
        if (attributions.any { it.type == option.type && it.targetId == option.id }) return
        split(attributions + Attribution(option.type, option.id, 0))
    }

    fun remove(attribution: Attribution) = split(attributions - attribution)

    fun setWeight(attribution: Attribution, text: String) {
        val weight = text.filter(Char::isDigit).take(WEIGHT_DIGITS).toIntOrNull() ?: 0
        attributions = attributions.map { if (it == attribution) it.copy(weight = weight) else it }
    }

    fun splitEqually() = split(attributions)

    private fun split(list: List<Attribution>) {
        val weights = equalWeights(list.size)
        attributions = list.mapIndexed { index, item -> item.copy(weight = weights[index]) }
    }
}

/** "3" rather than "3.0". */
private fun quantityText(value: Double): String =
    if (value % 1.0 == 0.0 && value < Long.MAX_VALUE) value.toLong().toString() else value.toString()
