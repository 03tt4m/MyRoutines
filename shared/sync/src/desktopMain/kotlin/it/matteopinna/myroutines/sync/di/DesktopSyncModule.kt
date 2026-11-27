package it.matteopinna.myroutines.sync.di

import it.matteopinna.myroutines.sync.auth.DpapiSessionStore
import it.matteopinna.myroutines.sync.auth.SessionStore
import it.matteopinna.myroutines.sync.config.DeviceDescription
import org.koin.dsl.module
import java.io.File
import java.net.InetAddress

fun desktopSyncModule(dataDirectory: File) =
    module {
        single<SessionStore> { DpapiSessionStore(File(dataDirectory, "session.bin")) }
        single {
            val name =
                System.getenv("COMPUTERNAME")
                    ?: runCatching { InetAddress.getLocalHost().hostName }.getOrNull()
                    ?: "PC"
            DeviceDescription(name = name, platform = System.getProperty("os.name").orEmpty())
        }
    }
