package com.businesspilot.data.repository

import com.businesspilot.data.BuildConfig
import com.businesspilot.domain.model.AuthState
import com.businesspilot.domain.model.AuthUser
import com.businesspilot.domain.repository.AuthRepository
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.createSupabaseClient
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class SupabaseAuthRepository(
    val supabaseClient: SupabaseClient = createSupabaseClient(
        supabaseUrl = BuildConfig.SUPABASE_URL,
        supabaseKey = BuildConfig.SUPABASE_PUBLISHABLE_KEY
    ) {
        install(Auth)
    }
) : AuthRepository {

    override fun observeAuthState(): Flow<AuthState> {
        return supabaseClient.auth.sessionStatus.map { status ->
            when (status) {
                is SessionStatus.Authenticated -> {
                    val user = supabaseClient.auth.currentUserOrNull()
                    val authUser = AuthUser(
                        id = user?.id ?: "",
                        email = user?.email
                    )
                    AuthState.Authenticated(authUser)
                }
                is SessionStatus.Initializing -> AuthState.Loading
                else -> AuthState.Unauthenticated
            }
        }
    }

    override suspend fun getCurrentUser(): AuthUser? {
        val user = supabaseClient.auth.currentUserOrNull() ?: return null
        return AuthUser(
            id = user.id,
            email = user.email
        )
    }

    override suspend fun signInWithEmail(email: String, password: String): Result<AuthUser> {
        return runCatching {
            supabaseClient.auth.signInWith(Email) {
                this.email = email
                this.password = password
            }
            val user = supabaseClient.auth.currentUserOrNull()
                ?: throw IllegalStateException("User signed in but user details null.")
            AuthUser(id = user.id, email = user.email)
        }
    }

    override suspend fun signUpWithEmail(email: String, password: String): Result<AuthUser> {
        return runCatching {
            supabaseClient.auth.signUpWith(Email) {
                this.email = email
                this.password = password
            }
            val user = supabaseClient.auth.currentUserOrNull()
            AuthUser(
                id = user?.id ?: "unconfirmed",
                email = user?.email ?: email
            )
        }
    }

    override suspend fun sendPasswordResetEmail(email: String): Result<Unit> {
        return runCatching {
            supabaseClient.auth.resetPasswordForEmail(email)
        }
    }

    override suspend fun signOut(): Result<Unit> {
        return runCatching {
            supabaseClient.auth.signOut()
        }
    }
}
