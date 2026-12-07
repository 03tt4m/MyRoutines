package it.matteopinna.myroutines.core.i18n

/**
 * The languages of the app (ADR 0032). Screens use the string resources; [pick] is for the few texts written by
 * plain code, such as notification bodies and short dates. Italian answers for every other system language.
 */
enum class AppLanguage(
    val tag: String,
    /** The name of the language in itself, the same in every translation. */
    val displayName: String,
) {
    ITALIAN("it", "Italiano"),
    ENGLISH("en", "English"),
    SPANISH("es", "Español"),
    ;

    fun <T> pick(italian: T, english: T, spanish: T): T =
        when (this) {
            ITALIAN -> italian
            ENGLISH -> english
            SPANISH -> spanish
        }

    companion object {
        fun of(tag: String?): AppLanguage {
            val primary = tag?.take(2)?.lowercase()
            return entries.firstOrNull { it.tag == primary } ?: ITALIAN
        }

        fun current(): AppLanguage = of(systemLanguageTag())
    }
}

/** The language the process runs in now. */
internal expect fun systemLanguageTag(): String

/** The language chosen for this device; null follows the system. */
interface LanguageSwitcher {
    fun chosen(): AppLanguage?

    fun choose(language: AppLanguage?)

    /** True where the choice shows only after the app is closed and opened again. */
    val needsRestart: Boolean
}
