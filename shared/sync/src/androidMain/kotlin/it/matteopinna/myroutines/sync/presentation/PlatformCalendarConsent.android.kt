package it.matteopinna.myroutines.sync.presentation

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import it.matteopinna.myroutines.core.i18n.AppLanguage
import it.matteopinna.myroutines.sync.auth.AppNotRegistered
import it.matteopinna.myroutines.sync.auth.ScopesNotGranted
import it.matteopinna.myroutines.sync.auth.SignInCancelled
import it.matteopinna.myroutines.sync.auth.SignInFailed
import it.matteopinna.myroutines.sync.calendar.CALENDAR_SCOPES
import it.matteopinna.myroutines.sync.calendar.CalendarConsent
import it.matteopinna.myroutines.sync.calendar.authorize
import it.matteopinna.myroutines.sync.drive.DRIVE_SCOPES
import it.matteopinna.myroutines.sync.drive.DriveConsent
import it.matteopinna.myroutines.sync.remote.CloudException
import it.matteopinna.myroutines.sync.tasks.TASKS_SCOPES
import it.matteopinna.myroutines.sync.tasks.TasksConsent
import kotlinx.coroutines.CompletableDeferred

@Composable
internal actual fun rememberCalendarConsent(): CalendarConsent {
    val grant = rememberGoogleConsent(CALENDAR_SCOPES)
    return remember(grant) { CalendarConsent { grant() } }
}

@Composable
actual fun rememberDriveConsent(): DriveConsent {
    val grant = rememberGoogleConsent(DRIVE_SCOPES)
    return remember(grant) { DriveConsent { grant() } }
}

@Composable
internal actual fun rememberTasksConsent(): TasksConsent {
    val grant = rememberGoogleConsent(TASKS_SCOPES)
    return remember(grant) { TasksConsent { grant() } }
}

/** Play services consent for [scopes]: nothing is shown when they are already granted. */
@Composable
@Suppress("ThrowsCount") // Each failure of the provider becomes its own error.
private fun rememberGoogleConsent(scopes: List<String>): suspend () -> Unit {
    val context = LocalContext.current
    val waiting = remember { arrayOfNulls<CompletableDeferred<ActivityResult>>(1) }
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
            waiting[0]?.complete(result)
        }
    return remember(context, launcher) {
        val grant: suspend () -> Unit = consent@{
            val client = Identity.getAuthorizationClient(context)
            val first = authorize(client, scopes)
            val intent = first.pendingIntent
            if (!first.hasResolution() || intent == null) return@consent
            val reply = CompletableDeferred<ActivityResult>()
            waiting[0] = reply
            launcher.launch(IntentSenderRequest.Builder(intent.intentSender).build())
            val result = reply.await()
            // Google may close its screen right after the account choice with an error inside the result, for
            // example an app whose signature is not registered: read it instead of taking it for a cancel.
            val data = result.data ?: throw SignInCancelled()
            val granted =
                try {
                    client.getAuthorizationResultFromIntent(data)
                } catch (error: ApiException) {
                    throw when (error.statusCode) {
                        CommonStatusCodes.CANCELED -> SignInCancelled()
                        CommonStatusCodes.DEVELOPER_ERROR -> AppNotRegistered(error)
                        CommonStatusCodes.NETWORK_ERROR -> CloudException.Offline(error)
                        else -> SignInFailed(error.message ?: "errore ${error.statusCode}", error)
                    }
                }
            if (result.resultCode != Activity.RESULT_OK && granted.accessToken == null) throw SignInCancelled()
            if (granted.accessToken ==
                null
            ) {
                throw SignInFailed(
                    AppLanguage.current().pick(
                        "Google non ha concesso l'accesso",
                        "Google did not grant access",
                        "Google no ha concedido el acceso",
                    ),
                )
            }
            if (!granted.grantedScopes.containsAll(scopes)) throw ScopesNotGranted()
        }
        grant
    }
}
