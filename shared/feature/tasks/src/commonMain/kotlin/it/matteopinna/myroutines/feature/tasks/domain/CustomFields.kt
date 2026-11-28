package it.matteopinna.myroutines.feature.tasks.domain

import it.matteopinna.myroutines.core.error.AppError
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlin.math.abs
import kotlin.math.floor

/** What a custom field belongs to (spec §3 Templates/custom fields). */
enum class FieldScope {
    TASK,
    PROJECT,
    ;

    companion object {
        fun fromStorage(value: String): FieldScope = entries.firstOrNull { it.name == value } ?: TASK
    }
}

/** The types of the spec: text, number, boolean, date/time, select, rating, duration, percentage, calculated, link. */
enum class FieldKind {
    TEXT,
    NUMBER,
    BOOLEAN,
    DATE,
    DATETIME,
    SELECT,
    RATING,
    DURATION,
    PERCENTAGE,
    CALCULATED,
    LINK,
    ;

    /** Usable in a formula. */
    val isNumeric: Boolean get() = this == NUMBER || this == RATING || this == DURATION || this == PERCENTAGE

    companion object {
        fun fromStorage(value: String): FieldKind = entries.firstOrNull { it.name == value } ?: TEXT
    }
}

/** What a LINK field points to. */
enum class LinkTarget {
    TASK,
    PROJECT,
    GOAL,
    ROUTINE,
    ;

    companion object {
        fun fromStorage(value: String?): LinkTarget = entries.firstOrNull { it.name == value } ?: TASK
    }
}

/**
 * A field the user adds to every task or every project. [options] are the choices of a SELECT, [formula] the
 * expression of a CALCULATED field (`{Nome} * 2`), [target] what a LINK points to. The kind never changes after
 * creation: stored values would no longer read.
 */
data class CustomField(
    val id: String,
    val scope: FieldScope,
    val name: String,
    val kind: FieldKind,
    val options: List<String> = emptyList(),
    val formula: String = "",
    val target: LinkTarget = LinkTarget.TASK,
) {
    /** [others]: the existing fields, this one included or not. */
    fun validate(others: List<CustomField>): AppError.Validation? {
        val clean = name.trim()
        val siblings = others.filter { it.scope == scope && it.id != id }
        return when {
            clean.isEmpty() -> {
                AppError.Validation(FIELD_NAME, "Name is empty", AppError.Validation.Reason.MISSING_TEXT)
            }

            clean.contains('{') || clean.contains('}') -> {
                AppError.Validation(FIELD_NAME, "Braces in name", AppError.Validation.Reason.INVALID)
            }

            siblings.any { it.name.trim().equals(clean, ignoreCase = true) } -> {
                AppError.Validation(FIELD_DUPLICATE, "Name already used", AppError.Validation.Reason.DUPLICATE_NAME)
            }

            kind == FieldKind.SELECT && options.none { it.isNotBlank() } -> {
                AppError.Validation(FIELD_OPTIONS, "No options", AppError.Validation.Reason.INVALID)
            }

            kind == FieldKind.CALCULATED && !Formula.isValid(formula, siblings) -> {
                AppError.Validation(FIELD_FORMULA, "Invalid formula", AppError.Validation.Reason.INVALID)
            }

            else -> {
                null
            }
        }
    }

    companion object {
        const val FIELD_NAME = "name"
        const val FIELD_DUPLICATE = "duplicate"
        const val FIELD_OPTIONS = "options"
        const val FIELD_FORMULA = "formula"
    }
}

/** A task, project, goal or routine a LINK field can point to. */
data class LinkChoice(
    val target: LinkTarget,
    val id: String,
    val title: String,
)

/** Stored form of the values: plain text, the same on every device whatever the language. */
object FieldValues {
    const val MAX_RATING = 5
    const val TRUE = "true"
    const val FALSE = "false"

    /**
     * The value to store for what the user typed or picked; "" clears it, null means it is not valid.
     * CALCULATED fields store nothing: they are computed.
     */
    fun normalize(field: CustomField, input: String): String? {
        val text = input.trim()
        if (text.isEmpty()) return ""
        return when (field.kind) {
            FieldKind.TEXT -> input.trimEnd()
            FieldKind.NUMBER -> number(text)?.let(::plain)
            FieldKind.BOOLEAN -> text.lowercase().takeIf { it == TRUE || it == FALSE }
            FieldKind.DATE -> runCatching { LocalDate.parse(text) }.getOrNull()?.toString()
            FieldKind.DATETIME -> runCatching { LocalDateTime.parse(text) }.getOrNull()?.toString()
            FieldKind.SELECT -> field.options.firstOrNull { it.trim() == text }?.trim()
            FieldKind.RATING -> text.toIntOrNull()?.takeIf { it in 1..MAX_RATING }?.toString()
            FieldKind.DURATION -> text.toIntOrNull()?.takeIf { it >= 0 }?.toString()
            FieldKind.PERCENTAGE -> number(text)?.takeIf { it in 0.0..100.0 }?.let(::plain)
            FieldKind.CALCULATED -> null
            FieldKind.LINK -> text
        }
    }

    /** The number a formula reads from a stored value; null when empty or not numeric. */
    fun numberOf(field: CustomField, stored: String?): Double? =
        if (field.kind.isNumeric && !stored.isNullOrBlank()) stored.toDoubleOrNull() else null

    /** Computed values of the CALCULATED fields of [fields], from the stored [values] (field id to value). */
    fun calculated(fields: List<CustomField>, values: Map<String, String>): Map<String, Double?> {
        val byName = fields.associateBy { it.name.trim().lowercase() }
        return fields.filter { it.kind == FieldKind.CALCULATED }.associate { field ->
            field.id to
                Formula.evaluate(field.formula) { name ->
                    byName[name.trim().lowercase()]?.let { ref -> numberOf(ref, values[ref.id]) }
                }
        }
    }

    /** 3.0 as "3", 2.5 as "2.5". */
    fun plain(value: Double): String =
        if (value == floor(value) && abs(value) < LONG_SAFE) value.toLong().toString() else value.toString()

    /** Accepts a comma as decimal separator, as people type in Italian. */
    private fun number(text: String): Double? = text.replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() }

    private const val LONG_SAFE = 1e15
}

/**
 * Arithmetic over other numeric fields: numbers, `{Field name}`, `+ - * /` and brackets. Nothing else, so a
 * formula can never run code or loop (a CALCULATED field cannot read another one).
 */
object Formula {
    fun isValid(formula: String, fields: List<CustomField>): Boolean {
        val expression = parse(formula) ?: return false
        val numeric = fields.filter { it.kind.isNumeric }.map { it.name.trim().lowercase() }.toSet()
        return expression.references().all { it.trim().lowercase() in numeric }
    }

    /** Null when the formula does not read, a field is empty or it divides by zero. */
    fun evaluate(formula: String, resolve: (String) -> Double?): Double? =
        parse(formula)?.value(resolve)?.takeIf { it.isFinite() }

    private fun parse(formula: String): Expression? {
        val tokens = tokenize(formula) ?: return null
        if (tokens.isEmpty()) return null
        val parser = Parser(tokens)
        val expression = parser.sum() ?: return null
        return expression.takeIf { parser.atEnd }
    }

    private fun tokenize(text: String): List<Token>? {
        val tokens = mutableListOf<Token>()
        var index = 0
        while (index < text.length) {
            val char = text[index]
            when {
                char.isWhitespace() -> {
                    index++
                }

                char in SYMBOLS -> {
                    tokens += Token.Symbol(char)
                    index++
                }

                char == '{' -> {
                    val end = text.indexOf('}', index + 1)
                    val name = if (end < 0) "" else text.substring(index + 1, end)
                    if (name.isBlank()) return null
                    tokens += Token.Ref(name)
                    index = end + 1
                }

                char.isDigit() || char == '.' || char == ',' -> {
                    val start = index
                    while (index < text.length && (text[index].isDigit() || text[index] in ".,")) index++
                    val value = text.substring(start, index).replace(',', '.').toDoubleOrNull() ?: return null
                    tokens += Token.Number(value)
                }

                else -> {
                    return null
                }
            }
        }
        return tokens
    }

    private const val SYMBOLS = "+-*/()"

    private sealed interface Token {
        data class Number(
            val value: Double,
        ) : Token

        data class Ref(
            val name: String,
        ) : Token

        data class Symbol(
            val char: Char,
        ) : Token
    }

    private sealed interface Expression {
        fun value(resolve: (String) -> Double?): Double?

        fun references(): Set<String>

        data class Constant(
            val number: Double,
        ) : Expression {
            override fun value(resolve: (String) -> Double?): Double = number

            override fun references(): Set<String> = emptySet()
        }

        data class Reference(
            val name: String,
        ) : Expression {
            override fun value(resolve: (String) -> Double?): Double? = resolve(name)

            override fun references(): Set<String> = setOf(name)
        }

        data class Negate(
            val inner: Expression,
        ) : Expression {
            override fun value(resolve: (String) -> Double?): Double? = inner.value(resolve)?.let { -it }

            override fun references(): Set<String> = inner.references()
        }

        data class Binary(
            val operator: Char,
            val left: Expression,
            val right: Expression,
        ) : Expression {
            override fun value(resolve: (String) -> Double?): Double? {
                val a = left.value(resolve) ?: return null
                val b = right.value(resolve) ?: return null
                return when (operator) {
                    '+' -> a + b
                    '-' -> a - b
                    '*' -> a * b
                    else -> if (b == 0.0) null else a / b
                }
            }

            override fun references(): Set<String> = left.references() + right.references()
        }
    }

    /** Recursive descent: sum := product (('+'|'-') product)*, product := unary (('*'|'/') unary)*. */
    private class Parser(
        private val tokens: List<Token>,
    ) {
        private var position = 0
        val atEnd: Boolean get() = position == tokens.size

        fun sum(): Expression? {
            var left = product() ?: return null
            while (true) {
                val operator = symbol("+-") ?: return left
                left = Expression.Binary(operator, left, product() ?: return null)
            }
        }

        private fun product(): Expression? {
            var left = unary() ?: return null
            while (true) {
                val operator = symbol("*/") ?: return left
                left = Expression.Binary(operator, left, unary() ?: return null)
            }
        }

        private fun unary(): Expression? {
            if (symbol("-") != null) return unary()?.let(Expression::Negate)
            if (symbol("(") != null) {
                val inner = sum() ?: return null
                return if (symbol(")") != null) inner else null
            }
            return when (val token = tokens.getOrNull(position)) {
                is Token.Number -> Expression.Constant(token.value).also { position++ }
                is Token.Ref -> Expression.Reference(token.name).also { position++ }
                else -> null
            }
        }

        private fun symbol(allowed: String): Char? {
            val token = tokens.getOrNull(position) as? Token.Symbol ?: return null
            if (token.char !in allowed) return null
            position++
            return token.char
        }
    }
}
