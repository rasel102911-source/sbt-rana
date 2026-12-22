package com.example.data.cloud

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

/**
 * Logs structured Firestore error diagnostics (auth context, operation, path)
 * without crashing the app.
 */
fun handleFirestoreError(
    error: Exception,
    operationType: OperationType,
    path: String,
) {
    val currentUser = runCatching { Firebase.auth.currentUser }.getOrNull()
    val payload = JSONObject().apply {
        put("error", error.message ?: error.toString())
        put("operationType", operationType.value)
        put("path", path)
        put(
            "authInfo",
            JSONObject().apply {
                put("userId", currentUser?.uid ?: JSONObject.NULL)
                put("email", currentUser?.email ?: JSONObject.NULL)
                put("emailVerified", currentUser?.isEmailVerified ?: false)
                put("isAnonymous", currentUser?.isAnonymous ?: false)
                val providerArray = JSONArray()
                currentUser?.providerData?.forEach { info ->
                    providerArray.put(
                        JSONObject().apply {
                            put("providerId", info.providerId)
                            put("email", info.email ?: JSONObject.NULL)
                        },
                    )
                }
                put("providerInfo", providerArray)
            },
        )
    }
    Log.e("FirestoreError", payload.toString(), error)
}
