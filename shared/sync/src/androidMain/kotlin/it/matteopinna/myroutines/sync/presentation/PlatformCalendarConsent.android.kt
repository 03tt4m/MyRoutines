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
import it.matteopinna.myroutines.sync.auth.SignInCancelled
import it.matteopinna.myroutines.sync.auth.SignInFailed
import it.matteopinna.myroutines.sync.calendar.CalendarConsent
import it.matteopinna.myroutines.sync.calendar.authorize
import kotlinx.coroutines.CompletableDeferred

@Composable
internal actual fun rememberCalendarConsent(): CalendarConsent {
    val context = LocalContext.current
    val waiting = remember { arrayOfNulls<CompletableDeferred<ActivityResult>>(1) }
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
            waiting[0]?.complete(result)
        }
    return remember(context, launcher) {
        CalendarConsent {
            val client = Identity.getAuthorizationClient(context)
            val first = authorize(client)
            val intent = first.pendingIntent
            if (!first.hasResolution() || intent == null) return@CalendarConsent
            val reply = CompletableDeferred<ActivityResult>()
            waiting[0] = reply
            launcher.launch(IntentSenderRequest.Builder(intent.intentSender).build())
            val result = reply.await()
            if (result.resultCode != Activity.RESULT_OK) throw SignInCancelled()
            val granted =
                try {
                    client.getAuthorizationResultFromIntent(result.data)
                } catch (error: ApiException) {
                    throw SignInFailed(error.message ?: "errore ${error.statusCode}", error)
                }
            if (granted.accessToken == null) throw SignInFailed("Google non ha concesso l'accesso")
        }
    }
}
