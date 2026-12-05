package it.matteopinna.myroutines.core.ledger

private const val FULL_WEIGHT = 100

/** What an entry may also say (ADR 0020), all optional. */
data class EntryDetails(
    val quantity: Double? = null,
    val quantityUnit: String? = null,
    /** 1 (poor) to 5. */
    val quality: Int? = null,
    /** 1 (low) to 3. */
    val energy: Int? = null,
) {
    val isValid: Boolean
        get() =
            (quantity == null || (quantity >= 0 && quantity.isFinite())) &&
                (quality == null || quality in QUALITY) &&
                (energy == null || energy in ENERGY)

    companion object {
        val QUALITY = 1..5
        val ENERGY = 1..3
    }
}

enum class AttributionTarget { TASK, PROJECT, ROUTINE, GOAL }

/** One thing an entry counts for, with its weight in percent. */
data class Attribution(
    val type: AttributionTarget,
    val targetId: String,
    val weight: Int,
) {
    fun rowId(activityId: String): String = "$activityId:${type.name}:$targetId"
}

/** Empty, or weights from 1 to 100 adding up to 100 with no repeated target. */
fun validAttributions(list: List<Attribution>): Boolean =
    list.isEmpty() ||
        (
            list.all { it.weight in 1..FULL_WEIGHT } && list.sumOf { it.weight } == FULL_WEIGHT &&
                list.distinctBy { it.type to it.targetId }.size == list.size
        )

/** Weights for [count] targets that add up to 100, the rest on the first ones. */
fun equalWeights(count: Int): List<Int> =
    List(count) { FULL_WEIGHT / count + if (it < FULL_WEIGHT % count) 1 else 0 }
