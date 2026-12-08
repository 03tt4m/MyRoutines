package it.matteopinna.myroutines.app.shell

import it.matteopinna.myroutines.app.platform.FileTransfer
import it.matteopinna.myroutines.feature.projects.presentation.ProjectAttachment
import it.matteopinna.myroutines.sync.drive.DriveUploads
import kotlinx.coroutines.CancellationException

/** Asks for a file and puts it in the project's Drive folder. */
internal suspend fun attachProjectFile(
    transfer: FileTransfer,
    drive: DriveUploads,
    projectId: String,
    projectName: String,
): ProjectAttachment =
    try {
        if (!drive.connected()) {
            ProjectAttachment.NotConnected
        } else {
            val file = transfer.openDocument()
            val content = file?.content
            when {
                file == null -> {
                    ProjectAttachment.Cancelled
                }

                content == null -> {
                    ProjectAttachment.TooLarge
                }

                else -> {
                    ProjectAttachment.Uploaded(
                        file.name,
                        drive.uploadToProject(projectId, projectName, file.name, file.mimeType, content),
                    )
                }
            }
        }
    } catch (cancel: CancellationException) {
        throw cancel
    } catch (
        @Suppress("TooGenericExceptionCaught", "SwallowedException") error: Exception,
    ) {
        ProjectAttachment.Failed
    }
