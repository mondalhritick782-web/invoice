package com.businesspilot.domain.repository

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

interface SyncRepository {
    val isSyncing: StateFlow<Boolean>
    val lastSyncedEpochMillis: StateFlow<Long?>
    val lastSyncError: StateFlow<String?>
    val hasCompletedInitialProfileSync: StateFlow<Boolean>
    suspend fun sync(): Result<Unit>
}

class FakeSyncRepository : SyncRepository {
    override val isSyncing: StateFlow<Boolean> = MutableStateFlow(false)
    override val lastSyncedEpochMillis: StateFlow<Long?> = MutableStateFlow(null)
    override val lastSyncError: StateFlow<String?> = MutableStateFlow(null)
    override val hasCompletedInitialProfileSync: StateFlow<Boolean> = MutableStateFlow(true)
    override suspend fun sync(): Result<Unit> = Result.success(Unit)
}
