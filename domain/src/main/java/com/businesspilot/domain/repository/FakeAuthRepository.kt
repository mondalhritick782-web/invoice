package com.businesspilot.domain.repository

import com.businesspilot.domain.model.AuthState
import com.businesspilot.domain.model.AuthUser
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class FakeAuthRepository(
    initialState: AuthState = AuthState.Unauthenticated
) : AuthRepository {

    private val _authState = MutableStateFlow(initialState)

    override fun observeAuthState(): Flow<AuthState> = _authState.asStateFlow()

    fun setAuthState(state: AuthState) {
        _authState.value = state
    }

    override suspend fun getCurrentUser(): AuthUser? {
        return when (val state = _authState.value) {
            is AuthState.Authenticated -> state.user
            else -> null
        }
    }

    override suspend fun signInWithGoogleIdToken(idToken: String, rawNonce: String?): Result<AuthUser> {
        if (idToken == "error_token") {
            return Result.failure(Exception("Google Sign-In failed."))
        }
        val user = AuthUser(
            id = "user_google_123",
            email = "google.user@example.com",
            displayName = "Google User",
            avatarUrl = null
        )
        _authState.value = AuthState.Authenticated(user)
        return Result.success(user)
    }

    override suspend fun signOut(): Result<Unit> {
        _authState.value = AuthState.Unauthenticated
        return Result.success(Unit)
    }
}
