package it.matteopinna.myroutines.core.logging

import kotlinx.coroutines.CoroutineExceptionHandler

/**
 * For the scopes that live outside a screen (supervisors, receivers, widgets): a failure is written to the
 * log, which the user can export from Diagnostics, instead of closing the app.
 */
fun Logger.failureHandler(tag: String): CoroutineExceptionHandler =
    CoroutineExceptionHandler { _, error -> error(tag, "Background work failed", error) }
