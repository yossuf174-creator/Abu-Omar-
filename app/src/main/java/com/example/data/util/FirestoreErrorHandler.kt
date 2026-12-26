package com.example.data.util

import android.util.Log
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestoreException
import org.json.JSONObject

enum class OperationType {
    CREATE,
    UPDATE,
    DELETE,
    LIST,
    GET,
    WRITE
}

object FirestoreErrorHandler {

    private const val TAG = "FirestoreError"

    fun unwrapFirestoreException(e: Throwable): Throwable {
        var current: Throwable? = e
        while (current != null) {
            if (current is FirebaseFirestoreException) return current
            current = current.cause
        }
        return e
    }

    fun handleFirestoreError(
        exception: Throwable,
        operationType: OperationType,
        path: String,
        auth: FirebaseAuth? = null
    ) {
        val unwrapped = unwrapFirestoreException(exception)
        val user = try {
            auth?.currentUser
        } catch (_: Exception) {
            null
        }

        val payload = JSONObject().apply {
            put("error", unwrapped.message ?: exception.localizedMessage ?: "Unknown Firestore error")
            put("operationType", operationType.name.lowercase())
            put("path", path)
            put("code", (unwrapped as? FirebaseFirestoreException)?.code?.name ?: "UNKNOWN")
            put("authInfo", JSONObject().apply {
                put("userId", user?.uid ?: JSONObject.NULL)
                put("email", user?.email ?: JSONObject.NULL)
                put("emailVerified", user?.isEmailVerified ?: false)
            })
        }
        Log.e(TAG, "Firestore Error: $payload", unwrapped)
    }

    fun toArabicErrorMessage(exception: Throwable, fallback: String = "حدث خطأ غير متوقع، يرجى المحاولة مرة أخرى"): String {
        val unwrapped = unwrapFirestoreException(exception)
        return when {
            unwrapped is FirebaseFirestoreException -> when (unwrapped.code) {
                FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                    "ليس لديك صلاحية تنفيذ هذا الإجراء"
                FirebaseFirestoreException.Code.UNAVAILABLE,
                FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ->
                    "تعذر الاتصال بالخادم، تحقق من اتصال الإنترنت وحاول مجدداً"
                FirebaseFirestoreException.Code.UNAUTHENTICATED ->
                    "يرجى تسجيل الدخول للمتابعة"
                FirebaseFirestoreException.Code.INVALID_ARGUMENT ->
                    "البيانات المدخلة غير صالحة"
                FirebaseFirestoreException.Code.NOT_FOUND ->
                    "العنصر المطلوب غير موجود"
                else -> unwrapped.localizedMessage ?: fallback
            }
            unwrapped is FirebaseNetworkException ->
                "لا يوجد اتصال بالإنترنت، يرجى التحقق من الشبكة"
            unwrapped is IllegalStateException ->
                "يرجى تسجيل الدخول للمتابعة"
            unwrapped is IllegalArgumentException ->
                unwrapped.localizedMessage ?: "البيانات المدخلة غير صالحة"
            else -> unwrapped.localizedMessage?.takeIf { it.isNotBlank() } ?: fallback
        }
    }
}
