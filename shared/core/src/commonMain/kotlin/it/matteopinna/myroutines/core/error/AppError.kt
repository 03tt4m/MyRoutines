package it.matteopinna.myroutines.core.error

/** Expected failures, typed so the UI can explain them. Unexpected ones stay exceptions. */
sealed interface AppError {
    val message: String

    /**
     * Input the domain refuses. [message] is for logs and tests; [reason] picks the sentence the user reads
     * (spec "errors understandable and actionable").
     */
    data class Validation(
        val field: String,
        override val message: String,
        val reason: Reason = Reason.INVALID,
    ) : AppError {
        enum class Reason {
            /** A title, a name or a text the item needs is empty. */
            MISSING_TEXT,

            /** An end, a deadline or a later value comes before the start. */
            END_BEFORE_START,

            /** A number or a duration is outside what is allowed. */
            OUT_OF_RANGE,

            /** The change would create a loop (dependency, trigger, nesting). */
            CYCLE,

            /** Another item already has this name. */
            DUPLICATE_NAME,

            /** The item to change no longer exists. */
            NOT_FOUND,

            /** Anything else. */
            INVALID,
        }
    }

    data class NotFound(
        val entity: String,
        val id: String,
    ) : AppError {
        override val message: String get() = "$entity $id not found"
    }

    data class Conflict(
        override val message: String,
    ) : AppError

    data class Storage(
        override val message: String,
        val cause: Throwable? = null,
    ) : AppError
}
