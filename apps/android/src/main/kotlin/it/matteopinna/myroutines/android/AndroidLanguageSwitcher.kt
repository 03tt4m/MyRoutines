package it.matteopinna.myroutines.android

import android.app.LocaleManager
import android.content.Context
import android.os.LocaleList
import it.matteopinna.myroutines.core.i18n.AppLanguage
import it.matteopinna.myroutines.core.i18n.LanguageSwitcher

/** Android's own per-app language: also changeable from the system settings, and applied at once. */
class AndroidLanguageSwitcher(
    context: Context,
) : LanguageSwitcher {
    private val locales = context.getSystemService(LocaleManager::class.java)

    override val needsRestart = false

    override fun chosen(): AppLanguage? {
        val list = locales.applicationLocales
        return if (list.isEmpty) null else AppLanguage.of(list[0].language)
    }

    override fun choose(language: AppLanguage?) {
        locales.applicationLocales =
            language?.let { LocaleList.forLanguageTags(it.tag) } ?: LocaleList.getEmptyLocaleList()
    }
}
