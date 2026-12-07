package it.matteopinna.myroutines.android

import it.matteopinna.myroutines.android.quick.QuickActions
import it.matteopinna.myroutines.android.shortcut.FocusShortcuts
import it.matteopinna.myroutines.android.widget.DayAhead
import it.matteopinna.myroutines.android.widget.WidgetOptions
import it.matteopinna.myroutines.android.widget.WidgetRefresher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

/** Widgets, Quick Settings tiles, shortcuts and the share target: all go through [QuickActions]. */
val quickModule =
    module {
        single { QuickActions(get(), get(), get(), get(), get(), get(), get()) }
        single { WidgetOptions(androidContext()) }
        single { DayAhead(get(), get(), get(), get(), get()) }
        single {
            WidgetRefresher(
                androidContext(),
                get(),
                get(),
                get(),
                get(),
                get(),
                CoroutineScope(SupervisorJob() + Dispatchers.Default),
                get(),
            )
        }
        single { FocusShortcuts(androidContext(), get()) }
    }
