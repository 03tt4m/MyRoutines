package it.matteopinna.myroutines.android

import android.app.Application
import it.matteopinna.myroutines.app.di.sharedModules
import it.matteopinna.myroutines.database.di.androidDatabaseModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class MyRoutinesApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@MyRoutinesApplication)
            modules(sharedModules + androidDatabaseModule)
        }
    }
}
