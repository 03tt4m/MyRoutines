package it.matteopinna.myroutines.core.travel

/** CAR, BIKE and FOOT are worked out from the addresses; TRAIN, PLANE and SHIP are typed by hand. */
enum class TravelMode(
    val calculated: Boolean,
) {
    CAR(true),
    BIKE(true),
    FOOT(true),
    TRAIN(false),
    PLANE(false),
    SHIP(false),
    ;

    companion object {
        fun fromStorage(value: String): TravelMode = entries.firstOrNull { it.name == value } ?: CAR
    }
}

sealed interface TravelResult {
    data class Found(
        val minutes: Int,
        /** What the service understood the two addresses to be, to check before saving. */
        val from: String,
        val to: String,
    ) : TravelResult

    data object NoKey : TravelResult

    /** The service refused the key, or its daily quota is used up. */
    data object Refused : TravelResult

    data object AddressNotFound : TravelResult

    data object Unavailable : TravelResult
}

/** How long it takes to get from an address to another, asked to an outside service (ADR 0041). */
interface TravelTimes {
    fun hasKey(): Boolean

    /** The key in use came with the build: there is nothing to remove. */
    val hasBuiltInKey: Boolean get() = false

    /** A blank key removes it. It stays on this device. */
    fun setKey(key: String)

    suspend fun between(from: String, to: String, mode: TravelMode): TravelResult
}
