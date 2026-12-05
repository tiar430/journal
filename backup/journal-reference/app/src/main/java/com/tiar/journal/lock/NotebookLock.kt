package com.tiar.journal.lock

import android.app.Activity
import android.content.Context
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricManager.Authenticators.BIOMETRIC_STRONG
import android.hardware.biometrics.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import android.hardware.biometrics.BiometricPrompt
import android.os.CancellationSignal
import androidx.compose.runtime.mutableStateSetOf
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

// Remembers which locked notebooks you opened, and closes them again
// after the app has been away for a minute.
class NotebookLock(private val context: Context) {
    // A Compose state set, so screens redraw when a notebook opens or closes.
    private val unlocked = mutableStateSetOf<String>()
    private var leftAt = 0L
    private var prompting = false

    // The fingerprint or screen lock question. A var only so tests can answer it.
    var prompt: suspend (Activity, String) -> Boolean = ::showPrompt

    fun isOpen(notebookId: String) = notebookId in unlocked

    // False when the phone has no screen lock, so there is nothing to unlock with.
    fun available(): Boolean =
        context.getSystemService(BiometricManager::class.java)
            .canAuthenticate(ALLOWED) == BiometricManager.BIOMETRIC_SUCCESS

    // Asks for your fingerprint or screen lock. True when you passed.
    suspend fun confirm(activity: Activity, notebookId: String, title: String): Boolean {
        prompting = true
        val passed = try {
            prompt(activity, title)
        } finally {
            prompting = false
        }
        if (passed) unlocked += notebookId
        return passed
    }

    fun onLeave(now: Long) {
        // The PIN screen of the prompt also sends the app to the background. That does not count.
        if (!prompting) leftAt = now
    }

    fun onReturn(now: Long) {
        if (leftAt > 0 && now - leftAt >= RELOCK_AFTER_MS) unlocked.clear()
        leftAt = 0
    }

    private suspend fun showPrompt(activity: Activity, title: String): Boolean =
        suspendCancellableCoroutine { continuation ->
            val signal = CancellationSignal()
            val prompt = BiometricPrompt.Builder(activity)
                .setTitle(title)
                .setSubtitle("Use your fingerprint or screen lock")
                .setAllowedAuthenticators(ALLOWED)
                .build()
            prompt.authenticate(
                signal,
                activity.mainExecutor,
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                        if (continuation.isActive) continuation.resume(true)
                    }

                    // Cancel, too many tries or no screen lock. A wrong finger only shakes the prompt.
                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                        if (continuation.isActive) continuation.resume(false)
                    }
                },
            )
            // Leaving the screen while the prompt is open closes the prompt.
            continuation.invokeOnCancellation { signal.cancel() }
        }

    private companion object {
        // Class 3 fingerprint, or your PIN, pattern or password as the fallback.
        const val ALLOWED = BIOMETRIC_STRONG or DEVICE_CREDENTIAL
        const val RELOCK_AFTER_MS = 60_000L
    }
}
