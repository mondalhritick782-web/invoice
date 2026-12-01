package com.businesspilot.domain.repository

import com.businesspilot.domain.model.AuthState
import com.businesspilot.domain.model.AuthUser
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    fun observeAuthState(): Flow<AuthState>
    suspend fun getCurrentUser(): AuthUser?
    suspend fun signInWithGoogleIdToken(idToken: String, rawNonce: String? = null): Result<AuthUser>
    suspend fun signOut(): Result<Unit>
}
