package it.matteopinna.myroutines.feature.timer.domain

import it.matteopinna.myroutines.core.i18n.AppLanguage

private val TRANSLATIONS =
    mapOf(
        "Studio" to ("Study" to "Estudio"),
        "Programmazione" to ("Programming" to "Programación"),
        "Lettura" to ("Reading" to "Lectura"),
        "Scrittura" to ("Writing" to "Escritura"),
        "Lavoro" to ("Work" to "Trabajo"),
        "Intervalli 40/20" to ("Intervals 40/20" to "Intervalos 40/20"),
        "Progressivo" to ("Progressive" to "Progresivo"),
    )

/**
 * A shipped preset the user has not renamed is shown in the app's language. The stored name stays Italian:
 * every device seeds the same row, so translating it in place would make them overwrite each other.
 */
fun TimerPreset.nameIn(language: AppLanguage): String {
    val shipped = TimerPreset.BUILT_IN.any { it.id == id && it.name == name }
    val translation = TRANSLATIONS[name].takeIf { shipped } ?: return name
    return language.pick(name, translation.first, translation.second)
}

val TimerPreset.displayName: String get() = nameIn(AppLanguage.current())
