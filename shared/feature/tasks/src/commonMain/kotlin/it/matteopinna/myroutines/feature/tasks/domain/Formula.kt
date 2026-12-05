package it.matteopinna.myroutines.feature.tasks.domain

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

    @Suppress("ReturnCount") // Gives up at the first unreadable part.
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
