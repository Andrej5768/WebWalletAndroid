package org.andrewdev.webwallet.core.ui

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import timber.log.Timber

/** What asking Google for an account ended with. */
sealed interface GoogleIdTokenResult {
    data class Token(val idToken: String) : GoogleIdTokenResult

    data object Cancelled : GoogleIdTokenResult

    data class Failed(val message: String?) : GoogleIdTokenResult
}

/**
 * Whether a "cancelled" answer is Google's own refusal and not the person closing the screen. Play services report
 * both with the same status, and a refusal comes after the account was chosen ("Account reauth failed"): taken
 * for a cancel, it leaves the person on the sign-in screen with no word of what happened.
 */
internal fun isGoogleRefusal(message: String?): Boolean = message?.contains("reauth", ignoreCase = true) == true

/**
 * Asks Credential Manager for a Google account and returns its ID token (docs/03 §3.7). [serverClientId] is the
 * backend's web client, so the token's audience is the one the backend checks. Needs an activity context.
 *
 * The request is the one meant for a "Continue with Google" button: it opens Google's own account screen, which
 * also offers to add an account. The bottom-sheet request (`GetGoogleIdOption`) fails outright on a phone without
 * a Google account and after a few dismissals.
 */
suspend fun requestGoogleIdToken(context: Context, serverClientId: String): GoogleIdTokenResult {
    val option = GetSignInWithGoogleOption.Builder(serverClientId).build()
    val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
    return try {
        val credential = CredentialManager.create(context).getCredential(context, request).credential
        val isGoogleId = credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        if (credential is CustomCredential && isGoogleId) {
            GoogleIdTokenResult.Token(GoogleIdTokenCredential.createFrom(credential.data).idToken)
        } else {
            GoogleIdTokenResult.Failed(null)
        }
    } catch (e: GetCredentialCancellationException) {
        if (isGoogleRefusal(e.message)) {
            Timber.w(e, "Google refused the sign-in")
            GoogleIdTokenResult.Failed(e.message)
        } else {
            Timber.d(e, "Google sign-in cancelled")
            GoogleIdTokenResult.Cancelled
        }
    } catch (e: GetCredentialException) {
        Timber.w(e, "Google sign-in failed")
        GoogleIdTokenResult.Failed(e.message)
    }
}
