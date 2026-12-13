package com.example.data.firebase

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.example.model.UserProfileDoc
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

sealed interface AuthSessionState {
  data object Loading : AuthSessionState

  data object SignedOut : AuthSessionState

  data class OfflineGuest(
    val displayName: String = "Offline Reader",
  ) : AuthSessionState

  data class SignedIn(
    val uid: String,
    val email: String,
    val displayName: String,
    val photoUrl: String,
    val isEmailVerified: Boolean,
    val isAdmin: Boolean,
    val userStatus: String,
  ) : AuthSessionState
}

tailrec fun Context?.findActivity(): Activity? =
  when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
  }

class AuthRepository(private val appContext: Context) {

  companion object {
    private const val TAG = "AuthRepository"
  }

  private val auth: FirebaseAuth = FirebaseClient.auth()
  private val db = FirebaseClient.firestore(appContext)
  private val credentialManager = CredentialManager.create(appContext)

  fun currentUser(): FirebaseUser? = auth.currentUser

  fun observeAuthUser(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
      trySend(firebaseAuth.currentUser)
    }
    auth.addAuthStateListener(listener)
    trySend(auth.currentUser)
    awaitClose { auth.removeAuthStateListener(listener) }
  }

  suspend fun checkAdminPrivilege(user: FirebaseUser, fallbackCachedIsAdmin: Boolean = false): Boolean =
    withContext(Dispatchers.IO) {
      val bootstrapped =
        user.isEmailVerified &&
          user.email?.equals(FirebaseClient.BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true) == true
      if (bootstrapped) {
        try {
          withTimeoutOrNull(4000L) {
            db.collection("admins")
              .document(user.uid)
              .set(
                mapOf(
                  "uid" to user.uid,
                  "email" to (user.email ?: FirebaseClient.BOOTSTRAPPED_ADMIN_EMAIL),
                  "displayName" to (user.displayName ?: "Admin"),
                  "grantedBy" to "system_bootstrap",
                  "createdAt" to FieldValue.serverTimestamp(),
                ),
                SetOptions.merge(),
              )
              .awaitResult()
          }
        } catch (e: Exception) {
          Log.w(TAG, "Bootstrap admin doc sync skipped: ${e.message}")
        }
        return@withContext true
      }

      try {
        val doc = withTimeoutOrNull(4500L) { db.collection("admins").document(user.uid).get().awaitResult() }
        doc?.exists() ?: fallbackCachedIsAdmin
      } catch (e: Exception) {
        Log.w(TAG, "Admin doc lookup failed: ${e.message}")
        fallbackCachedIsAdmin
      }
    }

  suspend fun ensureUserProfileSynced(user: FirebaseUser, preferredLang: String): UserProfileDoc? =
    withContext(Dispatchers.IO) {
      try {
        val docRef = db.collection("users").document(user.uid)
        val snap = withTimeoutOrNull(4500L) { docRef.get().awaitResult() } ?: return@withContext null
        val isBootstrapped =
          user.isEmailVerified &&
            user.email?.equals(FirebaseClient.BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true) == true

        if (!snap.exists()) {
          val initialRole = if (isBootstrapped) "admin" else "user"
          val data =
            mapOf(
              "uid" to user.uid,
              "email" to (user.email ?: ""),
              "displayName" to (user.displayName?.ifBlank { null } ?: "Reader"),
              "photoUrl" to (user.photoUrl?.toString() ?: ""),
              "role" to initialRole,
              "status" to "active",
              "preferredLanguage" to preferredLang,
              "createdAt" to FieldValue.serverTimestamp(),
              "lastLoginAt" to FieldValue.serverTimestamp(),
            )
          withTimeoutOrNull(4000L) { docRef.set(data).awaitResult() }
          UserProfileDoc(
            docId = user.uid,
            uid = user.uid,
            email = user.email ?: "",
            displayName = user.displayName?.ifBlank { null } ?: "Reader",
            photoUrl = user.photoUrl?.toString() ?: "",
            role = initialRole,
            status = "active",
            preferredLanguage = preferredLang,
          )
        } else {
          val existing = snap.toObject(UserProfileDoc::class.java)
          val updateData =
            mapOf(
              "displayName" to
                (user.displayName?.ifBlank { null } ?: existing?.displayName ?: "Reader"),
              "photoUrl" to (user.photoUrl?.toString() ?: existing?.photoUrl ?: ""),
              "preferredLanguage" to preferredLang,
              "lastLoginAt" to FieldValue.serverTimestamp(),
            )
          withTimeoutOrNull(4000L) { docRef.update(updateData).awaitResult() }
          existing
        }
      } catch (e: Exception) {
        Log.e(TAG, "Failed syncing user profile", e)
        null
      }
    }

  suspend fun updateDisplayName(newName: String): Result<String> =
    withContext(Dispatchers.IO) {
      val trimmed = newName.trim()
      if (trimmed.isBlank()) {
        return@withContext Result.failure(IllegalArgumentException("Name cannot be empty."))
      }
      val user = auth.currentUser
      if (user != null) {
        runCatching {
          withTimeoutOrNull(4500L) {
            user
              .updateProfile(UserProfileChangeRequest.Builder().setDisplayName(trimmed).build())
              .awaitResult()
          }
          withTimeoutOrNull(4500L) {
            db.collection("users")
              .document(user.uid)
              .set(mapOf("displayName" to trimmed), SetOptions.merge())
              .awaitResult()
          }
        }
      }
      Result.success(trimmed)
    }

  suspend fun attemptAutoSignIn(): Result<FirebaseUser?> =
    withContext(Dispatchers.Main) {
      val current = auth.currentUser
      if (current != null) return@withContext Result.success(current)

      val webClientId = appContext.getString(R.string.default_web_client_id)
      val activity = appContext.findActivity()
      if (activity == null) return@withContext Result.success(null)

      try {
        val option =
          GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(webClientId)
            .setAutoSelectEnabled(true)
            .build()
        val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
        val result = credentialManager.getCredential(request = request, context = activity)
        val credential = GoogleIdTokenCredential.createFrom(result.credential.data)
        val authResult =
          auth.signInWithCredential(GoogleAuthProvider.getCredential(credential.idToken, null)).awaitResult()
        Result.success(authResult.user)
      } catch (_: NoCredentialException) {
        Result.success(null)
      } catch (_: GetCredentialCancellationException) {
        Result.success(null)
      } catch (e: Exception) {
        Log.w(TAG, "Silent auto sign-in unavailable: ${e.message}")
        Result.success(null)
      }
    }

  suspend fun signInWithGoogle(activityContext: Context): Result<FirebaseUser> {
    val activity = activityContext.findActivity()
      ?: return Result.failure(IllegalStateException("Activity context required for Google Sign-In"))
    return try {
      val webClientId = appContext.getString(R.string.default_web_client_id)
      val option = GetSignInWithGoogleOption.Builder(webClientId).build()
      val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
      val result = credentialManager.getCredential(request = request, context = activity)
      val credential = GoogleIdTokenCredential.createFrom(result.credential.data)
      val authResult =
        auth
          .signInWithCredential(GoogleAuthProvider.getCredential(credential.idToken, null))
          .awaitResult()
      val user = authResult.user
        ?: return Result.failure(IllegalStateException("Google Sign-In completed without user account"))
      Result.success(user)
    } catch (e: GetCredentialCancellationException) {
      Log.w(TAG, "Google Sign-In cancelled or configuration mismatch", e)
      Result.failure(
        IllegalStateException("Sign-in was cancelled. Please select a Google account to continue.")
      )
    } catch (e: Exception) {
      Log.e(TAG, "Google Sign-In failed", e)
      Result.failure(Exception(FirebaseClient.mapExceptionMessage(e, "Google Sign-In")))
    }
  }

  suspend fun signOut() {
    withContext(NonCancellable) {
      try {
        auth.signOut()
      } catch (e: Exception) {
        Log.w(TAG, "Firebase signOut error: ${e.message}")
      }
      try {
        credentialManager.clearCredentialState(ClearCredentialStateRequest())
      } catch (e: Exception) {
        Log.w(TAG, "Credential state clear error: ${e.message}")
      }
    }
  }
}
