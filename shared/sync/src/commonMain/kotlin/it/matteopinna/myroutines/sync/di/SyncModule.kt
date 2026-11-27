package it.matteopinna.myroutines.sync.di

import it.matteopinna.myroutines.sync.auth.FirebaseAuth
import it.matteopinna.myroutines.sync.auth.SessionTokens
import it.matteopinna.myroutines.sync.config.SyncConfig
import it.matteopinna.myroutines.sync.engine.SyncCoordinator
import it.matteopinna.myroutines.sync.engine.SyncEngine
import it.matteopinna.myroutines.sync.presentation.SyncViewModel
import it.matteopinna.myroutines.sync.remote.CloudStore
import it.matteopinna.myroutines.sync.remote.FirestoreCloudStore
import it.matteopinna.myroutines.sync.remote.FirebaseRealtimeSyncSignal
import it.matteopinna.myroutines.sync.remote.RealtimeSyncSignal
import it.matteopinna.myroutines.sync.remote.createHttpClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module

/** Platform modules add a `SessionStore` and a `DeviceDescription` (androidSyncModule, desktopSyncModule). */
val syncModule =
    module {
        single { SyncConfig.fromBuild() }
        single { createHttpClient() }
        single { FirebaseAuth(get(), get(), get(), get()) } bind SessionTokens::class
        single<CloudStore> { FirestoreCloudStore(get(), get()) }
        single<RealtimeSyncSignal> { FirebaseRealtimeSyncSignal(get(), get(), get(), get()) }
        single { SyncEngine(get(), get(), get(), get(), get(), get()) }
        single {
            SyncCoordinator(
                get(),
                get(),
                get(),
                get(),
                CoroutineScope(SupervisorJob() + Dispatchers.Default),
                get(),
                get(),
                get(),
            )
        }
        viewModelOf(::SyncViewModel)
    }
