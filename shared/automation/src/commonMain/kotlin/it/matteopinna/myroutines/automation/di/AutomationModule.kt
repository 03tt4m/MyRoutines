package it.matteopinna.myroutines.automation.di

import it.matteopinna.myroutines.automation.data.SqlAutomationRepository
import it.matteopinna.myroutines.automation.engine.AutomationEngine
import it.matteopinna.myroutines.automation.engine.AutomationEvents
import it.matteopinna.myroutines.automation.presentation.AutomationSettingsPage
import it.matteopinna.myroutines.automation.presentation.AutomationViewModel
import it.matteopinna.myroutines.core.automation.AutomationActionHandler
import it.matteopinna.myroutines.designsystem.settings.SettingsPage
import it.matteopinna.myroutines.notifications.engine.PassParticipant
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.bind
import org.koin.dsl.module

/** Handlers of the actions come from the features, with `bind AutomationActionHandler::class`. */
val automationModule =
    module {
        single { AutomationSettingsPage() } bind SettingsPage::class
        single { SqlAutomationRepository(get(), get(), get(), get(), get()) }
        single { AutomationEvents(get(), get(), get()) }
        single {
            AutomationEngine(
                database = get(),
                repository = get(),
                events = get(),
                handlers = getAll<AutomationActionHandler>(),
                signals = get(),
                center = get(),
                poster = get(),
                outbox = get(),
                ids = get(),
                clock = get(),
                zones = get(),
                dispatchers = get(),
            )
        } bind PassParticipant::class
        viewModel { AutomationViewModel(get(), get(), getAll<AutomationActionHandler>()) }
    }
