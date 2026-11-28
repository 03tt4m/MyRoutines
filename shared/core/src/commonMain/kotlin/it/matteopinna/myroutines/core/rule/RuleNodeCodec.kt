package it.matteopinna.myroutines.core.rule

import it.matteopinna.myroutines.core.work.Energy
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/**
 * Serializes a [RuleNode] to a compact text (spec §3/§4, ADR 0012) without external dependencies, so it can
 * live in `shared/core`. Empty = no rule. A malformed value decodes to null (treated as no rule).
 *
 * Format: leaf `L<cond>` (optionally `L<cond>#<tag>`), group `G<AND|OR>(<child>;<child>)`, not `N(<child>)`;
 * conditions `S`/`F`/`P`/`E`/`T`/`C`/`H`/`D`/`X` followed by their argument (profiles/places/values
 * comma-separated). The optional `#tag` on a leaf carries generic metadata (the dependency kind) and is
 * ignored by the evaluator.
 */
object RuleNodeCodec {
    fun encode(node: RuleNode?): String = node?.let(::encodeNode).orEmpty()

    fun decode(raw: String?): RuleNode? =
        raw
            ?.takeIf { it.isNotBlank() }
            ?.let { runCatching { parseNode(it, 0) }.getOrNull() }
            ?.takeIf { it.second >= 0 }
            ?.first

    private fun encodeNode(node: RuleNode): String =
        when (node) {
            is RuleNode.Leaf -> {
                "L" + encodeCondition(node.condition) + (node.tag?.let { "#$it" }.orEmpty())
            }

            is RuleNode.Group -> {
                "G" + node.operator.name + "(" + node.children.joinToString(";") { encodeNode(it) } +
                    ")"
            }

            is RuleNode.Not -> {
                "N(" + encodeNode(node.child) + ")"
            }
        }

    private fun encodeCondition(condition: RuleCondition): String =
        when (condition) {
            is RuleCondition.StateIs -> "S${condition.entityId}:${condition.state}"

            is RuleCondition.FieldIs -> "F${condition.entityId}:${condition.fieldId}:${condition.values.joinToString(
                ",",
            )}"

            is RuleCondition.ProfileIs -> "P" + condition.profiles.joinToString(",")

            is RuleCondition.EnergyIs -> "E" + condition.energy.name

            is RuleCondition.AfterTime -> "T" + condition.time.toString()

            is RuleCondition.Completed -> "C" + condition.entityId

            is RuleCondition.PlaceIs -> "H" + condition.places.joinToString(",")

            is RuleCondition.CalendarEventOn -> "D" + condition.day.toString()

            is RuleCondition.IsClosed -> "X" + condition.entityId
        }

    private fun parseNode(s: String, start: Int): Pair<RuleNode, Int> =
        when (s[start]) {
            'L' -> {
                val (cond, afterCond) = parseCondition(s, start + 1)
                // Optional `#tag` metadata (e.g. the dependency kind); the evaluator ignores it.
                if (afterCond < s.length && s[afterCond] == '#') {
                    val end = s.indexOfAny(charArrayOf(';', ')'), afterCond + 1).let { if (it < 0) s.length else it }
                    RuleNode.Leaf(cond, s.substring(afterCond + 1, end)) to end
                } else {
                    RuleNode.Leaf(cond) to afterCond
                }
            }

            'G' -> {
                parseGroup(s, start + 1)
            }

            'N' -> {
                val (child, afterChild) = parseNode(s, start + 2)
                require(s[afterChild] == ')')
                RuleNode.Not(child) to afterChild + 1
            }

            else -> {
                error("bad node")
            }
        }

    private fun parseGroup(s: String, start: Int): Pair<RuleNode, Int> {
        val operator = if (s.startsWith("AND", start)) RuleOperator.AND else RuleOperator.OR
        var index = s.indexOf('(', start) + 1
        val children = mutableListOf<RuleNode>()
        if (s[index] != ')') {
            while (true) {
                val (child, next) = parseNode(s, index)
                children += child
                index = next
                if (s[index] == ';') {
                    index++
                    continue
                }
                break
            }
        }
        require(s[index] == ')')
        return RuleNode.Group(operator, children) to index + 1
    }

    private fun parseCondition(s: String, start: Int): Pair<RuleCondition, Int> {
        val type = s[start]
        val argStart = start + 1
        // The argument ends at the next separator: `;`/`,` close a group, `#` introduces a leaf tag.
        val end = s.indexOfAny(charArrayOf(';', ')', '#'), argStart).let { if (it < 0) s.length else it }
        val argument = s.substring(argStart, end)
        val condition =
            when (type) {
                'S' -> {
                    argument.split(':', limit = 2).let { RuleCondition.StateIs(it[0], it[1]) }
                }

                'F' -> {
                    argument.split(':', limit = 3).let {
                        RuleCondition.FieldIs(
                            it[0],
                            it[1],
                            it[2]
                                .split(',')
                                .map(String::trim)
                                .filter(String::isNotEmpty)
                                .toSet(),
                        )
                    }
                }

                'P' -> {
                    RuleCondition.ProfileIs(
                        argument
                            .split(',')
                            .map(String::trim)
                            .filter(String::isNotEmpty)
                            .toSet(),
                    )
                }

                'E' -> {
                    RuleCondition.EnergyIs(Energy.fromStorage(argument) ?: error("bad energy"))
                }

                'T' -> {
                    RuleCondition.AfterTime(LocalTime.parse(argument))
                }

                'C' -> {
                    RuleCondition.Completed(argument)
                }

                'H' -> {
                    RuleCondition.PlaceIs(
                        argument
                            .split(',')
                            .map(String::trim)
                            .filter(String::isNotEmpty)
                            .toSet(),
                    )
                }

                'D' -> {
                    RuleCondition.CalendarEventOn(LocalDate.parse(argument))
                }

                'X' -> {
                    RuleCondition.IsClosed(argument)
                }

                else -> {
                    error("bad condition")
                }
            }
        return condition to end
    }
}
