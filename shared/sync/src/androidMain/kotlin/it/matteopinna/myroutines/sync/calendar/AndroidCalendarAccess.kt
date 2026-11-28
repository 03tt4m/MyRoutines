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
import it.matteopinna.myroutines.sync.remote.CloudException
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Calendar access on Android through Google Identity Services (ADR 0008): once the user granted the scopes,
 * Play services hands out fresh access tokens without UI. No refresh token is stored on the device.
 */
internal class AndroidCalendarTokens(
    context: Context,
) : CalendarTokens {
    private val client: AuthorizationClient = Identity.getAuthorizationClient(context.applicationContext)

    override val available: Boolean = true

    override suspend fun accessToken(): String {
        val result = authorize(client)
        if (result.hasResolution()) throw CloudException.SignedOut("Calendar consent needed")
        return result.accessToken ?: throw CloudException.SignedOut("No access token")
    }

    override suspend fun invalidate(token: String) {
        runCatching { client.clearToken(ClearTokenRequest.builder().setToken(token).build()).await() }
    }

    override suspend fun revoke() {
        val account = runCatching { authorize(client).toGoogleSignInAccount()?.account }.getOrNull() ?: return
        client
            .revokeAccess(
                RevokeAccessRequest
                    .builder()
                    .setAccount(account)
                    .setScopes(calendarScopes())
                    .build(),
            ).await()
    }
}

internal fun calendarScopes(): List<Scope> = CALENDAR_SCOPES.map(::Scope)

internal fun calendarRequest(): AuthorizationRequest =
    AuthorizationRequest.builder().setRequestedScopes(calendarScopes()).build()

internal suspend fun authorize(client: AuthorizationClient): AuthorizationResult =
    try {
        client.authorize(calendarRequest()).await()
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
