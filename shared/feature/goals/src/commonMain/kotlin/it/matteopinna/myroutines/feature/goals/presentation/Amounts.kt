package it.matteopinna.myroutines.feature.goals.presentation

import androidx.compose.ui.text.input.KeyboardType
import it.matteopinna.myroutines.feature.goals.domain.GoalKind

/** An entry added by hand: time is "h:mm" or plain minutes. */
internal fun parseAmount(kind: GoalKind, text: String): Double? =
    if (kind == GoalKind.TIME && ':' in text) parseClock(text) else parseNumber(text)

internal fun amountKeyboard(kind: GoalKind): KeyboardType =
    if (kind == GoalKind.TIME) KeyboardType.Text else KeyboardType.Decimal
