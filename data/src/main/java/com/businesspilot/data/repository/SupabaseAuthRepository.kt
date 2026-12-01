package com.businesspilot.data.repository

import com.businesspilot.data.supabase.supabaseClient
import com.businesspilot.data.sync.SupabaseSyncManager
import com.businesspilot.domain.model.AuthState
import com.businesspilot.domain.model.AuthUser
import com.businesspilot.domain.repository.AuthRepository
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.auth.providers.builtin.IDToken
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.auth.user.UserInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

class SupabaseAuthRepository(
    val supabaseClient: SupabaseClient = com.businesspilot.data.supabase.supabaseClient,
    private val syncManager: SupabaseSyncManager? = null
) : AuthRepository {

    override fun observeAuthState(): Flow<AuthState> {
        return supabaseClient.auth.sessionStatus.map { status ->
            when (status) {
                is SessionStatus.Authenticated -> {
                    val user = supabaseClient.auth.currentUserOrNull()
                    if (user != null) {
                        syncManager?.let { manager ->
                            CoroutineScope(Dispatchers.IO).launch {
                                manager.pullAllFromRemote()
                            }
                        }
                        AuthState.Authenticated(user.toAuthUser())
                    } else {
                        AuthState.Unauthenticated
                    }
                }
                is SessionStatus.Initializing -> AuthState.Loading
                else -> AuthState.Unauthenticated
            }
        }
    }

    override suspend fun getCurrentUser(): AuthUser? {
        val user = supabaseClient.auth.currentUserOrNull() ?: return null
        return user.toAuthUser()
    }

    override suspend fun signInWithGoogleIdToken(idToken: String, rawNonce: String?): Result<AuthUser> {
        return runCatching {
            supabaseClient.auth.signInWith(IDToken) {
                provider = Google
                this.idToken = idToken
                nonce = rawNonce
            }
            val user = supabaseClient.auth.currentUserOrNull()
                ?: throw IllegalStateException("Google sign-in completed but user details null.")
            user.toAuthUser()
        }
    }

    override suspend fun signOut(): Result<Unit> {
        return runCatching {
            supabaseClient.auth.signOut()
            syncManager?.clearLocalData()
            Unit
        }
    }

    private fun UserInfo.toAuthUser(): AuthUser {
        val metadata = userMetadata
        val fullName = metadata?.get("full_name")?.jsonPrimitive?.contentOrNull
            ?: metadata?.get("name")?.jsonPrimitive?.contentOrNull
        val avatarUrl = metadata?.get("avatar_url")?.jsonPrimitive?.contentOrNull
            ?: metadata?.get("picture")?.jsonPrimitive?.contentOrNull

        return AuthUser(
            id = id,
            email = email,
            displayName = fullName,
            avatarUrl = avatarUrl
        )
    }
}
