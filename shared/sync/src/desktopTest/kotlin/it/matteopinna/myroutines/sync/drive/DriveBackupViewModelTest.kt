package it.matteopinna.myroutines.sync.drive

import it.matteopinna.myroutines.sync.auth.SignInCancelled
import it.matteopinna.myroutines.sync.presentation.DriveBackupViewModel
import it.matteopinna.myroutines.sync.resources.Res
import it.matteopinna.myroutines.sync.resources.drive_upload_failed
import it.matteopinna.myroutines.sync.resources.drive_uploaded
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class DriveBackupViewModelTest {
    private val api = FakeDrive()
    private val drive = testDriveBackups(api)

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private val viewModel by lazy { DriveBackupViewModel(drive) }

    private suspend fun connected(): Boolean = drive.observe().first().connected

    private suspend fun pendingMessage() = withTimeoutOrNull(MESSAGE_WAIT_MS) { viewModel.messages.messages.first() }

    @Test
    fun grantingConsentConnects() =
        runTest {
            viewModel.connect {}

            assertTrue(connected())
            assertNull(pendingMessage())
        }

    @Test
    fun closingTheConsentScreenSaysNothing() =
        runTest {
            viewModel.connect { throw SignInCancelled() }

            assertFalse(connected())
            assertNull(pendingMessage())
            assertFalse(viewModel.busy.value)
        }

    @Test
    fun disconnectingForgetsTheListedFiles() =
        runTest {
            viewModel.connect {}
            viewModel.showFiles()
            assertNotNull(viewModel.files.value)

            viewModel.disconnect()

            assertFalse(connected())
            assertNull(viewModel.files.value)
        }

    @Test
    fun anUploadRefreshesTheListOnlyWhenItIsShown() =
        runTest {
            viewModel.uploadNow()
            assertNull(viewModel.files.value)
            assertEquals(Res.string.drive_uploaded, pendingMessage()?.text)

            viewModel.showFiles()
            viewModel.uploadNow()

            assertEquals(2, viewModel.files.value?.size)
        }

    @Test
    fun restoreHandsOverTheDownloadedBytes() =
        runTest {
            val file = drive.upload()
            var received: ByteArray? = null

            viewModel.restore(file) { received = it }

            assertContentEquals(BACKUP_JSON.encodeToByteArray(), received)
        }

    @Test
    fun aSecondRequestIsIgnoredWhileOneIsRunning() =
        runTest {
            val gate = CompletableDeferred<Unit>()
            api.uploadGate = gate

            viewModel.uploadNow()
            assertTrue(viewModel.busy.value)
            viewModel.uploadNow()
            gate.complete(Unit)

            assertFalse(viewModel.busy.value)
            assertEquals(1, api.files.size)
        }

    @Test
    fun aFailedUploadIsReportedAndFreesTheScreen() =
        runTest {
            api.uploadFailure = IllegalStateException("boom")

            viewModel.uploadNow()

            assertEquals(Res.string.drive_upload_failed, pendingMessage()?.text)
            assertFalse(viewModel.busy.value)
        }

    @Test
    fun aCancelledUploadSaysNothing() =
        runTest {
            api.uploadFailure = CancellationException("closed")

            viewModel.uploadNow()

            assertNull(pendingMessage())
            assertFalse(viewModel.busy.value)
        }

    private companion object {
        const val MESSAGE_WAIT_MS = 1_000L
    }
}
