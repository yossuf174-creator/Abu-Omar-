package com.example.ui.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import android.util.Patterns
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

sealed interface AuthUiState {
    data object Idle : AuthUiState
    data object Loading : AuthUiState
    data class Authenticated(val user: FirebaseUser) : AuthUiState
    data class Error(val message: String) : AuthUiState
}

sealed interface PasswordResetState {
    data object Idle : PasswordResetState
    data object Sending : PasswordResetState
    data class Success(val email: String) : PasswordResetState
    data class Error(val message: String) : PasswordResetState
}

class AuthViewModel(
    private val auth: FirebaseAuth = Firebase.auth
) : ViewModel() {

    private val _uiState = MutableStateFlow<AuthUiState>(
        auth.currentUser?.let { AuthUiState.Authenticated(it) } ?: AuthUiState.Idle
    )
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private val _passwordResetState = MutableStateFlow<PasswordResetState>(PasswordResetState.Idle)
    val passwordResetState: StateFlow<PasswordResetState> = _passwordResetState.asStateFlow()

    private var hasAttemptedSilentSignIn = false

    val currentUser: FirebaseUser?
        get() = auth.currentUser

    fun authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            val activeUser = firebaseAuth.currentUser
            if (activeUser != null) {
                _uiState.value = AuthUiState.Authenticated(activeUser)
            } else if (_uiState.value is AuthUiState.Authenticated) {
                _uiState.value = AuthUiState.Idle
            }
            trySend(activeUser)
        }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    /**
     * Silently attempts one-tap sign-in for previously authorized accounts on app launch.
     */
    fun attemptAutoSignIn(context: Context) {
        if (hasAttemptedSilentSignIn || auth.currentUser != null) return
        hasAttemptedSilentSignIn = true

        viewModelScope.launch {
            try {
                val serverClientId = context.getString(R.string.default_web_client_id)
                if (serverClientId.isBlank()) return@launch

                val credentialManager = CredentialManager.create(context)
                val googleIdOption = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(true)
                    .setServerClientId(serverClientId)
                    .setAutoSelectEnabled(true)
                    .build()

                val request = GetCredentialRequest.Builder()
                    .addCredentialOption(googleIdOption)
                    .build()

                val credentialContext = context.findActivity() ?: context
                val response = credentialManager.getCredential(
                    request = request,
                    context = credentialContext
                )
                handleCredentialResponse(response.credential, silent = true)
            } catch (_: NoCredentialException) {
                // No saved credential yet; remain Idle quietly
            } catch (_: GetCredentialCancellationException) {
                // Ignored silently on startup
            } catch (e: Exception) {
                Log.d("AuthViewModel", "Silent auto sign-in skipped: ${e.message}")
            }
        }
    }

    /**
     * Interactive Google Sign-In supporting both existing sign-in and new account creation/selection.
     */
    fun signInWithGoogle(context: Context) {
        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            try {
                val serverClientId = context.getString(R.string.default_web_client_id)
                val credentialManager = CredentialManager.create(context)

                val signInWithGoogleOption = GetSignInWithGoogleOption.Builder(serverClientId)
                    .build()

                val request = GetCredentialRequest.Builder()
                    .addCredentialOption(signInWithGoogleOption)
                    .build()

                val credentialContext = context.findActivity() ?: context
                val response = credentialManager.getCredential(
                    request = request,
                    context = credentialContext
                )

                handleCredentialResponse(response.credential, silent = false)
            } catch (e: GetCredentialCancellationException) {
                Log.w("AuthViewModel", "User cancelled Google Sign-In flow", e)
                _uiState.value = AuthUiState.Idle
            } catch (e: NoCredentialException) {
                Log.w("AuthViewModel", "No Google credentials found on device", e)
                _uiState.value = AuthUiState.Error(
                    "لا يوجد حساب Google متاح على هذا الجهاز؛ يرجى إضافة حساب Google في إعدادات الهاتف ثم إعادة المحاولة"
                )
            } catch (e: GetCredentialException) {
                Log.e("AuthViewModel", "Credential Manager Google Sign-In error: ${e.type}", e)
                val msg = when {
                    e.message?.contains("network", ignoreCase = true) == true ->
                        "تعذر الاتصال بخدمات Google، يرجى التحقق من اتصال الإنترنت"
                    else -> e.localizedMessage ?: "تعذر إكمال تسجيل الدخول عبر Google"
                }
                _uiState.value = AuthUiState.Error(msg)
            } catch (e: Exception) {
                Log.e("AuthViewModel", "Google Sign-In failed", e)
                val msg = when {
                    e is FirebaseNetworkException -> "لا يوجد اتصال بالإنترنت، يرجى التحقق من الشبكة والمحاولة مجدداً"
                    e.message?.contains("No credentials available", ignoreCase = true) == true ->
                        "يرجى إضافة حساب Google على الجهاز أولاً ثم إعادة المحاولة"
                    else -> e.localizedMessage ?: "فشل تسجيل الدخول بواسطة Google"
                }
                _uiState.value = AuthUiState.Error(msg)
            }
        }
    }

    private fun Context.findActivity(): Activity? {
        var ctx = this
        while (ctx is ContextWrapper) {
            if (ctx is Activity) return ctx
            ctx = ctx.baseContext
        }
        return null
    }

    private suspend fun handleCredentialResponse(credential: androidx.credentials.Credential, silent: Boolean) {
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
            val authCredential = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
            val authResult = auth.signInWithCredential(authCredential).await()
            val user = authResult.user
            if (user != null) {
                _uiState.value = AuthUiState.Authenticated(user)
            } else if (!silent) {
                _uiState.value = AuthUiState.Error("فشل تسجيل الدخول: لا توجد بيانات مستخدم")
            }
        } else if (!silent) {
            _uiState.value = AuthUiState.Error("نوع الاعتماد غير مدعوم")
        }
    }

    /**
     * Sends a Firebase password-reset email for recovery of registered accounts.
     */
    fun sendPasswordResetEmail(email: String) {
        val cleanEmail = email.trim()
        val validationError = validateResetEmail(cleanEmail)
        if (validationError != null) {
            _passwordResetState.value = PasswordResetState.Error(validationError)
            return
        }

        viewModelScope.launch {
            _passwordResetState.value = PasswordResetState.Sending
            try {
                auth.sendPasswordResetEmail(cleanEmail).await()
                _passwordResetState.value = PasswordResetState.Success(cleanEmail)
            } catch (e: Exception) {
                Log.e("AuthViewModel", "Password reset email failed", e)
                _passwordResetState.value = PasswordResetState.Error(mapAuthErrorToArabic(e))
            }
        }
    }

    fun resetPasswordDialogState() {
        _passwordResetState.value = PasswordResetState.Idle
    }

    fun clearAuthError() {
        if (_uiState.value is AuthUiState.Error) {
            _uiState.value = AuthUiState.Idle
        }
    }

    fun signOut(context: Context? = null) {
        viewModelScope.launch {
            auth.signOut()
            _uiState.value = AuthUiState.Idle
            if (context != null) {
                withContext(NonCancellable) {
                    try {
                        CredentialManager.create(context)
                            .clearCredentialState(ClearCredentialStateRequest())
                    } catch (e: Exception) {
                        Log.w("AuthViewModel", "Credential state clear skipped: ${e.message}")
                    }
                }
            }
        }
    }

    companion object {
        fun validateResetEmail(email: String): String? {
            val trimmed = email.trim()
            if (trimmed.isEmpty()) {
                return "يرجى إدخال عنوان البريد الإلكتروني أولاً"
            }
            val looksValid = Patterns.EMAIL_ADDRESS?.matcher(trimmed)?.matches()
                ?: (trimmed.contains("@") && trimmed.contains(".") && !trimmed.contains(" "))
            if (!looksValid) {
                return "صيغة البريد الإلكتروني غير صحيحة"
            }
            return null
        }

        fun mapAuthErrorToArabic(e: Throwable): String {
            return when (e) {
                is FirebaseAuthInvalidUserException ->
                    "لا يوجد حساب مسجل بكلمة مرور لهذا البريد؛ يمكنك الدخول مباشرة عبر Google"
                is FirebaseAuthInvalidCredentialsException ->
                    "صيغة البريد الإلكتروني غير صحيحة"
                is FirebaseNetworkException ->
                    "لا يوجد اتصال بالإنترنت، يرجى المحاولة لاحقاً"
                is FirebaseAuthException -> when (e.errorCode) {
                    "ERROR_TOO_MANY_REQUESTS" -> "تم إرسال طلبات كثيرة مؤقتاً، يرجى الانتظار قليلاً ثم المحاولة"
                    else -> e.localizedMessage ?: "تعذر إرسال رابط الاستعادة"
                }
                else -> e.localizedMessage ?: "تعذر إتمام العملية، يرجى المحاولة مرة أخرى"
            }
        }
    }
}
