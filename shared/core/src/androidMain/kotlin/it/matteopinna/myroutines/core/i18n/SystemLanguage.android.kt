package it.matteopinna.myroutines.core.i18n

import java.util.Locale

internal actual fun systemLanguageTag(): String = Locale.getDefault().language
