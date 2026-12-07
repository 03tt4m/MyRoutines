package it.matteopinna.myroutines.desktop

import it.matteopinna.myroutines.core.i18n.AppLanguage
import it.matteopinna.myroutines.core.i18n.LanguageSwitcher
import it.matteopinna.myroutines.core.storage.KeyValueStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.util.Locale

/** Device-local key of the language chosen on this PC; empty follows Windows. */
internal const val LANGUAGE_KEY = "appearance.language"

/**
 * The choice is applied once at startup, before any text is read: the resources follow the default locale of
 * the process and would not repaint a screen already open.
 */
internal class DesktopLanguage(
    private val store: KeyValueStore,
) : LanguageSwitcher {
    override val needsRestart = true

    override fun chosen(): AppLanguage? =
        runBlocking { store.observe(LANGUAGE_KEY).first() }
            ?.takeIf { it.isNotEmpty() }
            ?.let(AppLanguage::of)

    override fun choose(language: AppLanguage?) {
        runBlocking { store.put(LANGUAGE_KEY, language?.tag.orEmpty()) }
    }

    fun applyAtStartup() {
        chosen()?.let { Locale.setDefault(Locale.forLanguageTag(it.tag)) }
    }
}
