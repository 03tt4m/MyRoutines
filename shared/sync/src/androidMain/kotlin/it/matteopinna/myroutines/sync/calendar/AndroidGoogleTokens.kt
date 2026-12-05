package it.matteopinna.myroutines.sync.calendar

import android.content.Context
import com.google.android.gms.auth.api.identity.AuthorizationClient
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.ClearTokenRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.auth.api.identity.RevokeAccessRequest
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.common.api.Scope
import com.google.android.gms.tasks.Task
import it.matteopinna.myroutines.sync.auth.AppNotRegistered
import it.matteopinna.myroutines.sync.drive.DriveTokens
import it.matteopinna.myroutines.sync.remote.CloudException
import it.matteopinna.myroutines.sync.tasks.TasksTokens
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Google access on Android through Google Identity Services, for one set of [scopes] (Calendar, ADR 0008;
 * Drive, ADR 0015; Tasks, ADR 0016): once the user granted them, Play services hands out fresh access tokens without UI. No
 * refresh token is stored on the device.
 */
internal class AndroidGoogleTokens(
    context: Context,
    private val scopes: List<String> = CALENDAR_SCOPES,
) : CalendarTokens,
    DriveTokens,
    TasksTokens {
    private val client: AuthorizationClient = Identity.getAuthorizationClient(context.applicationContext)

    override val available: Boolean = true

    override suspend fun accessToken(): String {
        val result = authorize(client, scopes)
        if (result.hasResolution()) throw CloudException.SignedOut("Google consent needed")
        return result.accessToken ?: throw CloudException.SignedOut("No access token")
    }

    override suspend fun invalidate(token: String) {
        runCatching { client.clearToken(ClearTokenRequest.builder().setToken(token).build()).await() }
    }

    override suspend fun revoke() {
        val account = runCatching { authorize(client, scopes).toGoogleSignInAccount()?.account }.getOrNull() ?: return
        client
            .revokeAccess(
                RevokeAccessRequest
                    .builder()
                    .setAccount(account)
                    .setScopes(scopes.map(::Scope))
                    .build(),
            ).await()
    }
}

internal suspend fun authorize(client: AuthorizationClient, scopes: List<String>): AuthorizationResult =
    try {
        client.authorize(AuthorizationRequest.builder().setRequestedScopes(scopes.map(::Scope)).build()).await()
    } catch (error: ApiException) {
        throw when (error.statusCode) {
            CommonStatusCodes.NETWORK_ERROR -> CloudException.Offline(error)
            CommonStatusCodes.DEVELOPER_ERROR -> AppNotRegistered(error)
            else -> CloudException.Server(error.statusCode, error.message.orEmpty())
        }
    }

internal suspend fun <T> Task<T>.await(): T =
    suspendCancellableCoroutine { continuation ->
        addOnSuccessListener { continuation.resume(it) }
        addOnFailureListener { continuation.resumeWithException(it) }
        addOnCanceledListener { continuation.cancel() }
    }
