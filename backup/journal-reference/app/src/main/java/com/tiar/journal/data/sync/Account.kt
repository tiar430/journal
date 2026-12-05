package com.tiar.journal.data.sync

import android.app.Activity
import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.FirebaseException
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.tiar.journal.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.tasks.await

// Who is signed in. Google proves the account, Firebase gives it one user id on every phone.
class Account(private val context: Context) {
    data class User(val id: String, val email: String?)

    private val signedIn by lazy { MutableStateFlow(current()) }
    val user: StateFlow<User?> get() = signedIn

    // Opens the Google account sheet. Returns a message when it went wrong, null otherwise.
    suspend fun signIn(activity: Activity): String? {
        val option = GetSignInWithGoogleOption.Builder(context.getString(R.string.default_web_client_id)).build()
        val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
        return try {
            val credential = CredentialManager.create(activity).getCredential(activity, request).credential
            if (credential !is CustomCredential || credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                return "That account is not a Google account."
            }
            val token = GoogleIdTokenCredential.createFrom(credential.data).idToken
            Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
            signedIn.value = current()
            null
        } catch (e: GetCredentialCancellationException) {
            null
        } catch (e: GetCredentialException) {
            e.message ?: "Google sign-in failed."
        } catch (e: GoogleIdTokenParsingException) {
            "Google sent an answer the app could not read."
        } catch (e: FirebaseException) {
            e.message ?: "Firebase refused the sign-in."
        }
    }

    suspend fun signOut() {
        Firebase.auth.signOut()
        // Forget the chosen account, so the next sign-in asks again.
        CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
        signedIn.value = null
    }

    private fun current() = Firebase.auth.currentUser?.let { User(it.uid, it.email) }
}
