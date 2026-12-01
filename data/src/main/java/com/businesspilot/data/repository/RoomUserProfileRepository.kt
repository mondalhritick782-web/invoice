package com.businesspilot.data.repository

import com.businesspilot.data.db.dao.UserProfileDao
import com.businesspilot.data.dto.toDomain
import com.businesspilot.data.dto.toEntity
import com.businesspilot.data.sync.SupabaseSyncManager
import com.businesspilot.domain.model.UserProfile
import com.businesspilot.domain.repository.SettingsRepository
import com.businesspilot.domain.repository.UserProfileRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class RoomUserProfileRepository(
    private val userProfileDao: UserProfileDao,
    private val settingsRepository: SettingsRepository,
    private val syncManager: SupabaseSyncManager? = null
) : UserProfileRepository {

    override fun observeProfile(): Flow<UserProfile?> {
        return userProfileDao.observeProfile().map { entity ->
            entity?.toDomain()
        }
    }

    override suspend fun saveProfile(profile: UserProfile): Result<Unit> = withContext(Dispatchers.IO) {
        return@withContext try {
            val entity = profile.toEntity()
            userProfileDao.upsertProfile(entity)

            // Keep SettingsRepository aligned with business profile
            val currentSettings = settingsRepository.observeSettings().firstOrNull()
            if (currentSettings != null) {
                val updatedSettings = currentSettings.copy(
                    businessName = profile.businessName,
                    senderName = if (profile.fullName.isNotBlank()) profile.fullName else currentSettings.senderName,
                    defaultCurrencySymbol = if (profile.defaultCurrency.isNotBlank()) profile.defaultCurrency else currentSettings.defaultCurrencySymbol
                )
                settingsRepository.updateSettings(updatedSettings)
            }

            syncManager?.pushUserProfileUpsert(entity)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun fetchRemoteProfile(): Result<UserProfile?> = withContext(Dispatchers.IO) {
        return@withContext try {
            val local = userProfileDao.getProfile()?.toDomain()
            Result.success(local)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun clearProfile(): Result<Unit> = withContext(Dispatchers.IO) {
        return@withContext try {
            userProfileDao.deleteProfile()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
