package com.example.data.remote

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.FirebaseException
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType {
    CREATE,
    UPDATE,
    DELETE,
    LIST,
    GET,
    WRITE
}

fun handleFirestoreError(
    exception: Throwable,
    operationType: OperationType,
    path: String
) {
    val currentUser = runCatching { Firebase.auth.currentUser }.getOrNull()
    val providerInfo = JSONArray().apply {
        currentUser?.providerData?.forEach { profile ->
            put(
                JSONObject().apply {
                    put("providerId", profile.providerId)
                    put("displayName", profile.displayName)
                    put("email", profile.email)
                    put("photoUrl", profile.photoUrl?.toString())
                }
            )
        }
    }

    val errorPayload = JSONObject().apply {
        put("error", exception.message ?: exception.toString())
        put("operationType", operationType.name.lowercase())
        put("path", path)
        put(
            "authInfo",
            JSONObject().apply {
                put("userId", currentUser?.uid)
                put("email", currentUser?.email)
                put("emailVerified", currentUser?.isEmailVerified)
                put("isAnonymous", currentUser?.isAnonymous)
                put("tenantId", currentUser?.tenantId)
                put("providerInfo", providerInfo)
            }
        )
    }

    Log.e("FirestoreError", "Firestore Error: $errorPayload", exception)
}

fun friendlyFirestoreErrorMessage(exception: Throwable): String {
    val fsCode = (exception as? FirebaseFirestoreException)?.code
    return when {
        fsCode == FirebaseFirestoreException.Code.PERMISSION_DENIED ->
            "Permission denied — make sure you joined this room or host enabled open control."
        fsCode == FirebaseFirestoreException.Code.NOT_FOUND ->
            "Room not found — double-check the Room Code."
        fsCode == FirebaseFirestoreException.Code.UNAVAILABLE ||
            exception.message?.contains("offline", ignoreCase = true) == true ->
            "Network unavailable — check internet connection for live group sync."
        exception is FirebaseException ->
            exception.localizedMessage ?: "Sync error occurred."
        else ->
            exception.localizedMessage ?: "Could not sync room right now."
    }
}
