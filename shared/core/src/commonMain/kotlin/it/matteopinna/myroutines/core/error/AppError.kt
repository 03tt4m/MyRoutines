package it.matteopinna.myroutines.core.error

/** Expected failures, typed so the UI can explain them. Unexpected ones stay exceptions. */
sealed interface AppError {
    val message: String

    data class Validation(
        val field: String,
        override val message: String,
    ) : AppError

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
