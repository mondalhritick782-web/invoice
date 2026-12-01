package com.businesspilot.domain.repository

import com.businesspilot.domain.model.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class FakeUserProfileRepository(
    initialProfile: UserProfile? = null
) : UserProfileRepository {

    private val _profile = MutableStateFlow(initialProfile)

    override fun observeProfile(): Flow<UserProfile?> = _profile.asStateFlow()

    override suspend fun saveProfile(profile: UserProfile): Result<Unit> {
        _profile.value = profile
        return Result.success(Unit)
    }

    override suspend fun fetchRemoteProfile(): Result<UserProfile?> {
        return Result.success(_profile.value)
    }

    override suspend fun clearProfile(): Result<Unit> {
        _profile.value = null
        return Result.success(Unit)
    }
}
