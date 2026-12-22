package com.example.ui.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

sealed interface GoogleSignInResult {
    data class Success(val uid: String, val email: String?, val displayName: String?) : GoogleSignInResult
    data object Cancelled : GoogleSignInResult
    data class Error(val messageBnEn: String) : GoogleSignInResult
}

/**
 * Recursively unwraps Hilt/Compose ContextWrappers to obtain the host [Activity]
 * required by Jetpack [CredentialManager].
 */
tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Attempts silent/returning-user Google Sign-In on launch using [GetGoogleIdOption].
 * Returns `null` when no saved credential is available so the UI stays calmly on AuthScreen.
 */
suspend fun attemptAutoSignIn(context: Context): GoogleSignInResult? {
    if (Firebase.auth.currentUser != null) {
        val user = Firebase.auth.currentUser!!
        return GoogleSignInResult.Success(user.uid, user.email, user.displayName)
    }
    val activity = context.findActivity() ?: return null
    val serverClientId = runCatching { context.getString(R.string.default_web_client_id) }
        .getOrNull()
        ?.takeIf { it.isNotBlank() }
        ?: return null

    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(serverClientId)
        .setAutoSelectEnabled(true)
        .build()

    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()

    return executeGoogleCredentialRequest(activity, request, isSilent = true)
}

/**
 * Starts the interactive Google Sign-In sheet using [GetSignInWithGoogleOption].
 */
suspend fun signInWithGoogleInteractive(context: Context): GoogleSignInResult {
    val activity = context.findActivity()
        ?: return GoogleSignInResult.Error("অ্যাক্টিভিটি পাওয়া যায়নি — অ্যাপটি পুনরায় চালু করুন।")

    val serverClientId = runCatching { context.getString(R.string.default_web_client_id) }
        .getOrNull()
        ?.takeIf { it.isNotBlank() }
        ?: return GoogleSignInResult.Error("Google Sign-In কনফিগারেশন (default_web_client_id) অনুপস্থিত।")

    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId)
        .build()

    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()

    return executeGoogleCredentialRequest(activity, request, isSilent = false)
        ?: GoogleSignInResult.Cancelled
}

private suspend fun executeGoogleCredentialRequest(
    activity: Activity,
    request: GetCredentialRequest,
    isSilent: Boolean,
): GoogleSignInResult? {
    val credentialManager = CredentialManager.create(activity)
    return try {
        val response = credentialManager.getCredential(
            request = request,
            context = activity,
        )
        val credential = response.credential
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
            val firebaseCredential = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
            val authResult = Firebase.auth.signInWithCredential(firebaseCredential).await()
            val user = authResult.user
                ?: return GoogleSignInResult.Error("সাইন-ইন সম্পন্ন করা যায়নি, আবার চেষ্টা করুন।")
            GoogleSignInResult.Success(
                uid = user.uid,
                email = user.email,
                displayName = user.displayName,
            )
        } else {
            GoogleSignInResult.Error("অসমর্থিত ক্রেডেনশিয়াল ধরন।")
        }
    } catch (e: GetCredentialCancellationException) {
        Log.w("Auth", "Google sign-in cancelled by user", e)
        if (isSilent) null else GoogleSignInResult.Cancelled
    } catch (e: NoCredentialException) {
        Log.w("Auth", "No Google credential available on device", e)
        if (isSilent) null else GoogleSignInResult.Error(
            "এই ডিভাইসে কোনো Google অ্যাকাউন্ট পাওয়া যায়নি। সেটিংস থেকে Google অ্যাকাউন্ট যোগ করুন।",
        )
    } catch (e: GetCredentialException) {
        Log.e("Auth", "CredentialManager failed", e)
        if (isSilent) null else GoogleSignInResult.Error("Google সাইন-ইন ব্যর্থ হয়েছে: ${e.message ?: "Unknown error"}")
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e("Auth", "Firebase auth sign-in failed", e)
        if (isSilent) null else GoogleSignInResult.Error("লগইনে সমস্যা হয়েছে: ${e.message ?: "Please retry"}")
    }
}

/**
 * Signs out from Firebase Auth and clears CredentialManager state safely inside [NonCancellable].
 */
suspend fun signOutGoogleAccount(
    context: Context,
    onBeforeSignOut: suspend () -> Unit = {},
) {
    withContext(NonCancellable) {
        runCatching { onBeforeSignOut() }
        runCatching { Firebase.auth.signOut() }
        runCatching {
            CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
        }
    }
}
