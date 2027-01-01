package com.onepiece.ai.auth

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AuthViewModel(private val repository: AuthRepository) : ViewModel() {
    private val _state = MutableStateFlow(
        AuthUiState(
            isAuthenticated = repository.currentUserEmail() != null,
            userEmail = repository.currentUserEmail()
        )
    )
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    fun onEmailChanged(value: String) = _state.update {
        it.copy(email = value, errorMessage = null, successMessage = null)
    }

    fun onPasswordChanged(value: String) = _state.update {
        it.copy(password = value, errorMessage = null, successMessage = null)
    }

    fun toggleMode() = _state.update {
        it.copy(isRegisterMode = !it.isRegisterMode, errorMessage = null, successMessage = null)
    }

    fun signInOrRegister() {
        val current = _state.value
        val email = current.email.trim()
        val password = current.password
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            _state.update { it.copy(errorMessage = "Enter a valid email address.") }
            return
        }
        if (password.length < 8) {
            _state.update { it.copy(errorMessage = "Password must be at least 8 characters.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
            runCatching {
                if (current.isRegisterMode) repository.register(email, password)
                else repository.signIn(email, password)
            }.onSuccess {
                _state.update {
                    it.copy(
                        isLoading = false,
                        isAuthenticated = true,
                        userEmail = repository.currentUserEmail(),
                        password = "",
                        successMessage = if (current.isRegisterMode) "Account created successfully." else "Signed in successfully."
                    )
                }
            }.onFailure { error ->
                _state.update {
                    it.copy(isLoading = false, errorMessage = friendlyMessage(error))
                }
            }
        }
    }

    fun resetPassword() {
        val email = _state.value.email.trim()
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            _state.update { it.copy(errorMessage = "Enter your email address first.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
            runCatching { repository.sendPasswordReset(email) }
                .onSuccess {
                    _state.update { it.copy(isLoading = false, successMessage = "Password reset email sent.") }
                }
                .onFailure { error ->
                    _state.update { it.copy(isLoading = false, errorMessage = friendlyMessage(error)) }
                }
        }
    }

    fun signOut() {
        repository.signOut()
        _state.update {
            it.copy(isAuthenticated = false, userEmail = null, password = "", successMessage = null)
        }
    }

    private fun friendlyMessage(error: Throwable): String {
        val message = error.message.orEmpty()
        val code = (error as? FirebaseAuthException)?.errorCode.orEmpty()

        return when {
            message.contains("Firebase is not configured", ignoreCase = true) ->
                "Firebase setup is incomplete. Add app/google-services.json and enable Email/Password in Firebase Console."
            error is FirebaseNetworkException || message.contains("network", ignoreCase = true) ->
                "Network error. Check your internet connection and try again."
            code.contains("INVALID_EMAIL") ->
                "That email address is not valid. Check it and try again."
            code.contains("EMAIL_ALREADY_IN_USE") ->
                "An account already exists with this email. Sign in instead."
            code.contains("WEAK_PASSWORD") ->
                "Choose a stronger password with at least 8 characters."
            code.contains("USER_DISABLED") ->
                "This account has been disabled. Contact the app administrator."
            code.contains("TOO_MANY_REQUESTS") ->
                "Too many attempts. Please wait a while before trying again."
            code.contains("USER_NOT_FOUND") || code.contains("WRONG_PASSWORD") ||
                code.contains("INVALID_CREDENTIAL") ->
                "Email or password is incorrect. Check your details and try again."
            else -> "Authentication failed. Check your details and try again."
        }
    }

    class Factory(private val repository: AuthRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(AuthViewModel::class.java)) {
                return AuthViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
