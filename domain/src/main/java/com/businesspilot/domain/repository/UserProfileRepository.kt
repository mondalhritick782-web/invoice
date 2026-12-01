package com.businesspilot.domain.repository

import com.businesspilot.domain.model.UserProfile
import kotlinx.coroutines.flow.Flow

interface UserProfileRepository {
    fun observeProfile(): Flow<UserProfile?>
    suspend fun saveProfile(profile: UserProfile): Result<Unit>
    suspend fun fetchRemoteProfile(): Result<UserProfile?>
    suspend fun clearProfile(): Result<Unit>
}
