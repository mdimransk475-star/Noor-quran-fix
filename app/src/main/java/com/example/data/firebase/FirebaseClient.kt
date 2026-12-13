package com.example.data.firebase

import android.content.Context
import android.util.Log
import com.example.R
import com.google.android.gms.tasks.Task
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

object FirebaseClient {

  private const val TAG = "FirebaseClient"
  const val BOOTSTRAPPED_ADMIN_EMAIL = "jeetrock475@gmail.com"

  @Volatile private var firestoreInstance: FirebaseFirestore? = null
  @Volatile private var storageInstance: FirebaseStorage? = null

  fun ensureInitialized(context: Context) {
    if (FirebaseApp.getApps(context).isEmpty()) {
      runCatching { FirebaseApp.initializeApp(context) }
        .onFailure { Log.w(TAG, "FirebaseApp.initializeApp deferred or failed: ${it.message}") }
    }
  }

  fun auth(): FirebaseAuth = Firebase.auth

  fun firestore(context: Context): FirebaseFirestore {
    ensureInitialized(context)
    return firestoreInstance
      ?: synchronized(this) {
        firestoreInstance
          ?: run {
            val dbId = context.getString(R.string.firestore_database_id)
            FirebaseFirestore.getInstance(dbId).apply {
              firestoreSettings =
                FirebaseFirestoreSettings.Builder()
                  .setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
                  .build()
              firestoreInstance = this
            }
          }
      }
  }

  fun storage(context: Context): FirebaseStorage {
    ensureInitialized(context)
    return storageInstance
      ?: synchronized(this) {
        storageInstance
          ?: run {
            val bucketResId =
              context.resources.getIdentifier("google_storage_bucket", "string", context.packageName)
            val bucket =
              if (bucketResId != 0) context.getString(bucketResId).trim()
              else ""
            val instance =
              if (bucket.isNotBlank()) {
                val gsUrl = if (bucket.startsWith("gs://")) bucket else "gs://$bucket"
                FirebaseStorage.getInstance(gsUrl)
              } else {
                FirebaseStorage.getInstance()
              }
            instance.apply {
              maxUploadRetryTimeMillis = 30_000L
              maxDownloadRetryTimeMillis = 30_000L
              storageInstance = this
            }
          }
      }
  }

  fun mapExceptionMessage(e: Throwable, action: String): String {
    Log.e(TAG, "Firebase failure during $action", e)
    return when (e) {
      is FirebaseFirestoreException -> {
        when (e.code) {
          FirebaseFirestoreException.Code.PERMISSION_DENIED ->
            "Permission denied ($action). Admin access or valid account permission is required."
          FirebaseFirestoreException.Code.UNAUTHENTICATED ->
            "Please sign in with Google to continue ($action)."
          FirebaseFirestoreException.Code.UNAVAILABLE ->
            "Cloud service temporarily unavailable. Offline cache active."
          FirebaseFirestoreException.Code.FAILED_PRECONDITION ->
            "Database configuration mismatch during $action."
          else -> e.localizedMessage ?: "Cloud error during $action"
        }
      }
      is StorageException -> {
        when (e.errorCode) {
          StorageException.ERROR_BUCKET_NOT_FOUND,
          StorageException.ERROR_PROJECT_NOT_FOUND ->
            "Firebase Storage bucket is not active on this project. Enable Storage in Firebase Console or paste a direct HTTPS URL instead."
          StorageException.ERROR_NOT_AUTHORIZED ->
            "Storage permission denied ($action). Deploy storage.rules and verify Admin role."
          StorageException.ERROR_NOT_AUTHENTICATED ->
            "Please sign in with Google before uploading files ($action)."
          StorageException.ERROR_QUOTA_EXCEEDED ->
            "Firebase Storage quota exceeded. Use an external direct HTTPS URL instead."
          StorageException.ERROR_CANCELED ->
            "Upload was cancelled ($action)."
          else -> {
            val msg = e.localizedMessage.orEmpty()
            if (e.httpResultCode == 404 || msg.contains("404")) {
              "Firebase Storage is not provisioned on this Firebase plan yet (HTTP 404). Enable Storage in Firebase Console or use a direct HTTPS URL."
            } else {
              msg.ifBlank { "Storage error during $action" }
            }
          }
        }
      }
      else -> e.localizedMessage ?: "Operation failed during $action"
    }
  }
}

suspend fun <T> Task<T>.awaitResult(): T =
  suspendCancellableCoroutine { continuation ->
    addOnSuccessListener { result ->
      if (continuation.isActive) {
        continuation.resume(result)
      }
    }
    addOnFailureListener { exception ->
      if (continuation.isActive) {
        continuation.resumeWithException(exception)
      }
    }
    addOnCanceledListener { continuation.cancel() }
  }
