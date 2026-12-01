package it.matteopinna.myroutines.sync.presentation

import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.sync.auth.AppNotRegistered
import it.matteopinna.myroutines.sync.auth.ScopesNotGranted
import it.matteopinna.myroutines.sync.calendar.CALENDAR_SCOPE_MISSING
import it.matteopinna.myroutines.sync.remote.CloudException
import it.matteopinna.myroutines.sync.resources.Res
import it.matteopinna.myroutines.sync.resources.calendar_error_api_disabled
import it.matteopinna.myroutines.sync.resources.calendar_error_scopes
import it.matteopinna.myroutines.sync.resources.google_error_app_not_registered
import it.matteopinna.myroutines.sync.resources.google_error_offline
import org.jetbrains.compose.resources.StringResource

/**
 * What to tell the user when connecting to Google fails: the known causes get a sentence that says what to do,
 * the others [fallback] with Google's own words.
 */
internal fun googleFailure(
    error: Exception,
    fallback: StringResource,
    scopesMissing: StringResource = Res.string.calendar_error_scopes,
    apiDisabled: StringResource = Res.string.calendar_error_api_disabled,
): UserMessage {
    val detail = error.message.orEmpty()
    val known =
        when {
            error is AppNotRegistered -> {
                Res.string.google_error_app_not_registered
            }

            error is ScopesNotGranted -> {
                scopesMissing
            }

            error is CloudException.Offline -> {
                Res.string.google_error_offline
            }

            error is CloudException.SignedOut && CALENDAR_SCOPE_MISSING.any { it in detail } -> {
                scopesMissing
            }

            error is CloudException.Server && API_DISABLED.any { it in detail } -> {
                apiDisabled
            }

            else -> {
                null
            }
        }
    return known?.let { UserMessage(it) }
        ?: UserMessage(fallback, listOf(detail.ifBlank { error::class.simpleName.orEmpty() }))
}

/** Google's reasons for an API not enabled in the project ("has not been used in project ... or it is disabled"). */
private val API_DISABLED = listOf("SERVICE_DISABLED", "accessNotConfigured")
