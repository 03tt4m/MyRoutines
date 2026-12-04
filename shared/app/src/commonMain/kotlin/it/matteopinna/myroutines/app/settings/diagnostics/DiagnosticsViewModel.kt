package it.matteopinna.myroutines.app.settings.diagnostics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.app.platform.FileTransfer
import it.matteopinna.myroutines.app.resources.Res
import it.matteopinna.myroutines.app.resources.diagnostics_done
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.logging.DiagnosticLog
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.time.Clock

/** Exports the local diagnostics file, only when the user asks (spec §12 "local diagnostics/log/export"). */
class DiagnosticsViewModel(
    private val log: DiagnosticLog,
    private val clock: Clock,
    private val zones: ZoneProvider,
    private val dispatchers: AppDispatchers,
) : ViewModel() {
    private val queue = MessageQueue()
    val messages = queue.messages

    fun export(transfer: FileTransfer, versionName: String) {
        viewModelScope.launch {
            val now = clock.now()
            val text =
                withContext(dispatchers.io) {
                    DiagnosticReport.build(
                        versionName = versionName,
                        schemaVersion = MyRoutinesDatabase.Schema.version,
                        timeZone = zones.current().id,
                        createdAt = now,
                        log = log.recentText(),
                    )
                }
            if (transfer.save(DiagnosticReport.fileName(now), "text/plain", text.encodeToByteArray())) {
                queue.send(UserMessage(Res.string.diagnostics_done))
            }
        }
    }
}
