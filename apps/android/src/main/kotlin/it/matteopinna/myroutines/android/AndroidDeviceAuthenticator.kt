package it.matteopinna.myroutines.android

import android.app.Activity
import android.app.KeyguardManager
import android.hardware.biometrics.BiometricManager.Authenticators
import android.hardware.biometrics.BiometricPrompt
import android.os.CancellationSignal
import it.matteopinna.myroutines.core.lock.AuthResult
import it.matteopinna.myroutines.core.lock.DeviceAuthenticator
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/** The system prompt: fingerprint or face, with the screen lock code as the other way in. */
class AndroidDeviceAuthenticator(
    private val activity: Activity,
) : DeviceAuthenticator {
    override suspend fun authenticate(reason: String): AuthResult {
        if (!activity.getSystemService(KeyguardManager::class.java).isDeviceSecure) return AuthResult.UNAVAILABLE
        return suspendCancellableCoroutine { continuation ->
            val cancellation = CancellationSignal()
            continuation.invokeOnCancellation { cancellation.cancel() }
            val callback =
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                        if (continuation.isActive) continuation.resume(AuthResult.SUCCESS)
                    }

                    // A single wrong finger keeps the prompt open; only an error closes it.
                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                        if (continuation.isActive) continuation.resume(resultOf(errorCode))
                    }
                }
            BiometricPrompt
                .Builder(activity)
                .setTitle(reason)
                .setAllowedAuthenticators(Authenticators.BIOMETRIC_WEAK or Authenticators.DEVICE_CREDENTIAL)
                .build()
                .authenticate(cancellation, activity.mainExecutor, callback)
        }
    }

    private fun resultOf(errorCode: Int): AuthResult =
        when (errorCode) {
            BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED,
            BiometricPrompt.BIOMETRIC_ERROR_CANCELED,
            -> AuthResult.CANCELLED

            else -> AuthResult.ERROR
        }
}
