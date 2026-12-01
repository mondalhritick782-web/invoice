package com.businesspilot.feature.auth

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.businesspilot.domain.model.AuthState
import com.businesspilot.domain.repository.AuthRepository
import com.businesspilot.domain.repository.FakeAuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AuthViewModel(
    private val authRepository: AuthRepository = FakeAuthRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    init {
        observeAuthState()
    }

    private fun observeAuthState() {
        viewModelScope.launch {
            authRepository.observeAuthState().collect { state ->
                _uiState.update { it.copy(authState = state) }
            }
        }
    }

    fun onGoogleSignInStarted() {
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
    }

    fun onGoogleIdTokenReceived(idToken: String, rawNonce: String? = null) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = authRepository.signInWithGoogleIdToken(idToken, rawNonce)
            result.fold(
                onSuccess = { user ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = null,
                            successMessage = "Signed in as ${user.displayName ?: user.email ?: "Google User"}"
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.message ?: "Google Sign-In failed."
                        )
                    }
                }
            )
        }
    }

    fun onGoogleSignInError(error: Throwable) {
        val rawMessage = error.message ?: ""
        val message = when {
            error is androidx.credentials.exceptions.GetCredentialCancellationException ->
                "Sign-in was cancelled."
            error is androidx.credentials.exceptions.NoCredentialException ->
                "No Google account found on device."
            rawMessage.contains("28444") || rawMessage.contains("Developer console is not set up correctly") ->
                "Google Cloud Console setup error (28444): Add Android OAuth Client ID with package name 'com.businesspilot.myapplication' & SHA-1 fingerprint."
            else ->
                rawMessage.ifBlank { "Google Sign-In failed." }
        }
        _uiState.update {
            it.copy(
                isLoading = false,
                errorMessage = message
            )
        }
    }

    fun signOut(context: Context? = null) {
        viewModelScope.launch {
            context?.let { GoogleCredentialHelper.clearCredentialState(it) }
            authRepository.signOut()
            _uiState.update { AuthUiState(authState = AuthState.Unauthenticated) }
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, successMessage = null) }
    }

    class Factory(
        private val authRepository: AuthRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AuthViewModel(authRepository) as T
        }
    }
}
